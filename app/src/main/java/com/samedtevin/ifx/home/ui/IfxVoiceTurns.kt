package com.samedtevin.ifx.home.ui

/**
 * Runs something once the assistant has finished talking: what ends the conversation or leaves its
 * screen would otherwise cut the assistant off in the middle of announcing it.
 */
internal class AfterReply {
    private var action: (() -> Unit)? = null
    private var isReplyOver = false
    private var lastActivityMs = 0L

    val isPending: Boolean
        @Synchronized get() = action != null

    /** Replaces what was scheduled before. */
    @Synchronized
    fun schedule(nowMs: Long, action: () -> Unit) {
        this.action = action
        isReplyOver = false
        lastActivityMs = nowMs
    }

    /** More of the reply has arrived. */
    @Synchronized
    fun onReply(nowMs: Long) {
        isReplyOver = false
        lastActivityMs = nowMs
    }

    /** The server has sent everything, although it may not have been heard yet. */
    @Synchronized
    fun onReplyOver(nowMs: Long) {
        isReplyOver = true
        lastActivityMs = nowMs
    }

    /** @return what to do now, or null while there is nothing to do or the assistant is talking. */
    @Synchronized
    fun take(nowMs: Long, isPlayerIdle: Boolean): (() -> Unit)? {
        val due = action ?: return null
        if (!isPlayerIdle) lastActivityMs = nowMs
        if (nowMs - lastActivityMs < if (isReplyOver) PAUSE_MS else GIVE_UP_MS) return null
        action = null
        return due
    }

    private companion object {
        const val PAUSE_MS = 350L

        /** The assistant said nothing, or the server never told that it was finished. */
        const val GIVE_UP_MS = 5_000L
    }
}

/**
 * Decides whether a reply goes on after it was stopped because somebody seemed to talk over it.
 * A cough or a slammed door does that too, but only words mean that the user wants something else.
 */
internal class StoppedReply {
    private var isWaiting = false
    private var waitMs = 0L
    private var stoppedAtMs = 0L
    private var quietSinceMs = 0L
    private var lastWordsMs = Long.MIN_VALUE / 2

    @Synchronized
    fun onStopped(nowMs: Long) {
        // The words can arrive before the server tells that they interrupted the reply.
        if (nowMs - lastWordsMs < JUST_NOW_MS) return
        isWaiting = true
        waitMs = WORDS_ARRIVE_WITHIN_MS
        stoppedAtMs = nowMs
        quietSinceMs = nowMs
    }

    /** The server thinks that somebody spoke, too, but may take seconds to tell what was said. */
    @Synchronized
    fun onHeardByServer(nowMs: Long) {
        waitMs = SERVER_ANSWERS_WITHIN_MS
        quietSinceMs = nowMs
    }

    @Synchronized
    fun onUserWords(nowMs: Long) {
        lastWordsMs = nowMs
        isWaiting = false
    }

    @Synchronized
    fun onNewReply() {
        isWaiting = false
    }

    /**
     * @param isServerReplying more of the stopped reply is still arriving, see [MissedWords].
     * @return true once, if the reply should go on now.
     */
    @Synchronized
    fun shouldResume(nowMs: Long, isHearingVoice: Boolean, isServerReplying: Boolean): Boolean {
        if (!isWaiting) return false
        val isServerBusy = isServerReplying && nowMs - stoppedAtMs < SERVER_FINISHES_WITHIN_MS
        if (isHearingVoice || isServerBusy) quietSinceMs = nowMs
        if (nowMs - quietSinceMs < waitMs) return false
        isWaiting = false
        return true
    }

    private companion object {
        const val JUST_NOW_MS = 1_500L
        const val WORDS_ARRIVE_WITHIN_MS = 2_200L
        const val SERVER_ANSWERS_WITHIN_MS = 5_000L
        const val SERVER_FINISHES_WITHIN_MS = 12_000L
    }
}

/**
 * Notices when Gemini did not react to something that was sent to it. It never hears short words
 * such as "stop" while it is still producing a reply, and now and then it misses others, too.
 */
internal class MissedWords {
    private var isWaiting = false
    private var wasHearingVoice = false
    private var wasServerReplying = false
    private var lastVoiceMs = 0L

    /** Anything that shows that the words have arrived. */
    @Synchronized
    fun onServerReaction() {
        isWaiting = false
    }

    /** To be called regularly. @return true once, if the words should be sent again now. */
    @Synchronized
    fun shouldRepeat(nowMs: Long, isHearingVoice: Boolean, isServerReplying: Boolean): Boolean {
        if (isHearingVoice) {
            if (!wasHearingVoice) {
                isWaiting = true
                wasServerReplying = isServerReplying
            }
            wasHearingVoice = true
            lastVoiceMs = nowMs
            return false
        }
        wasHearingVoice = false
        if (!isWaiting || isServerReplying) return false
        if (!wasServerReplying && nowMs - lastVoiceMs < SERVER_REACTS_WITHIN_MS) return false
        isWaiting = false
        return true
    }

    private companion object {
        const val SERVER_REACTS_WITHIN_MS = 3_000L
    }
}

/**
 * Notices replies that break off. Gemini Live now and then declares a reply finished in the middle
 * of a sentence (googleapis/js-genai#707, googleapis/python-genai#2117), stops sending without a
 * word, or writes more than it says. It goes on when it is asked to.
 */
internal class BrokenReply {
    private val text = StringBuilder()
    private var soundMs = 0L
    private var isOver = true
    private var isTurnComplete = false
    private var lastEventMs = 0L
    private var repairs = 0

    /** Whether the reply has ended in a way that needs a second look: see [wordsToGoOnFrom]. */
    val isDoubtful: Boolean
        @Synchronized get() = !isOver && isTurnComplete

    /** @param words as they came from the server: whether a sentence has ended is only visible there. */
    @Synchronized
    fun onReply(nowMs: Long, words: String?, soundMs: Long) {
        if (isOver) {
            text.setLength(0)
            this.soundMs = 0L
        }
        isOver = false
        // The end of an earlier turn can arrive after the first words of the next one.
        isTurnComplete = false
        lastEventMs = nowMs
        words?.let(text::append)
        this.soundMs += soundMs
    }

    /** The user talks, or something else explains why the reply ends here. */
    @Synchronized
    fun onExplained() {
        isOver = true
        repairs = 0
    }

    @Synchronized
    fun onTurnComplete(nowMs: Long) {
        if (isOver) return
        lastEventMs = nowMs
        isTurnComplete = true
        if (saidBeforeTheBreak() == null) onExplained()
    }

    /** To be called regularly. @return the last words that were said, once, if the rest is missing. */
    @Synchronized
    fun wordsToGoOnFrom(nowMs: Long, isPlayerIdle: Boolean): String? {
        if (isOver) return null
        if (!isTurnComplete && !isPlayerIdle) return null
        if (nowMs - lastEventMs < if (isTurnComplete) SECOND_LOOK_MS else STALLED_AFTER_MS) return null
        isOver = true
        val said = saidBeforeTheBreak()
        if (said == null) repairs = 0
        return said?.takeIf { repairs++ < MAX_REPAIRS }?.takeLast(300)
    }

    /** @return null if the reply is complete. */
    private fun saidBeforeTheBreak(): String? {
        val written = text.trim().toString()
        if (written.length < MIN_CHARS) return null
        if (soundMs < written.length * FASTEST_MS_PER_CHAR) {
            val heard = (soundMs / USUAL_MS_PER_CHAR).toInt().coerceAtMost(written.length)
            return written.take(heard).substringBeforeLast(' ', "")
        }
        return written.takeIf { it.trimEnd(*CLOSING).last() !in SENTENCE_ENDS }
    }

    private companion object {
        const val MAX_REPAIRS = 2

        /** Short answers like "You're welcome" are complete without a full stop, too. */
        const val MIN_CHARS = 16
        const val SECOND_LOOK_MS = 700L
        const val STALLED_AFTER_MS = 4_000L

        /** Measured: 50 to 75 ms, far more in Japanese. */
        const val USUAL_MS_PER_CHAR = 60L
        const val FASTEST_MS_PER_CHAR = 30L
        const val SENTENCE_ENDS = ".!?…。！？؟:"
        val CLOSING = charArrayOf('"', '\'', '”', '’', '»', '」', '』', ')', ']', '*', '`', '_', ' ')
    }
}
