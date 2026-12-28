package com.samedtevin.ifx.home.ui

import java.io.ByteArrayOutputStream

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
        // This is the answer to those words: they do not explain why it stops.
        lastWordsMs = Long.MIN_VALUE / 2
    }

    /**
     * @param isServerReplying more of the stopped reply is still arriving.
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
        const val SERVER_ANSWERS_WITHIN_MS = 2_500L

        /** Not longer, as a long reply would stay silent for as long as it is being written. */
        const val SERVER_FINISHES_WITHIN_MS = 2_000L
    }
}

/**
 * Notices replies that break off. Gemini Live now and then declares a reply finished in the middle
 * of a sentence (googleapis/js-genai#707, googleapis/python-genai#2117), stops sending without a
 * word, or writes more than it says. It also throws the rest of a reply away as soon as it believes
 * to hear the user, even if that was only a noise or its own echo. It goes on when it is asked to.
 */
internal class BrokenReply {
    private val text = StringBuilder()
    private var soundMs = 0L
    private var isOver = true
    private var isTurnComplete = false
    private var lastEventMs = 0L
    private var repairs = 0

    /** Somebody seems to be talking: whether the reply goes on is not known yet. */
    private var isStopped = false

    /** Everything that belongs to the reply has been sent. */
    private var isGenerated = false

    /** The server threw the rest of the reply away. */
    private var isCut = false

    /** The server dropped the rest of the reply, and nothing explains that so far. */
    val isRestMissing: Boolean
        @Synchronized get() = !isOver && isCut

    /** Whether the reply has ended in a way that needs a second look: see [wordsToGoOnFrom]. */
    val isDoubtful: Boolean
        @Synchronized get() = !isOver && isTurnComplete

    /** @param words as they came from the server: whether a sentence has ended is only visible there. */
    @Synchronized
    fun onReply(nowMs: Long, words: String?, soundMs: Long) {
        if (isOver || isCut) {
            text.setLength(0)
            this.soundMs = 0L
            isStopped = false
            isGenerated = false
            isCut = false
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

    /** The reply fell silent, because somebody seems to talk over it. */
    @Synchronized
    fun onStopped() {
        isStopped = true
    }

    @Synchronized
    fun onGenerated() {
        isGenerated = true
    }

    /** The server heard somebody and stopped replying. */
    @Synchronized
    fun onCutByServer() {
        isStopped = true
        isCut = !isGenerated
    }

    /** Nobody said anything: what has arrived of the reply goes on. */
    @Synchronized
    fun onResumed(nowMs: Long) {
        isStopped = false
        if (isOver || !isCut) return
        isTurnComplete = true
        lastEventMs = nowMs
    }

    @Synchronized
    fun onTurnComplete(nowMs: Long) {
        if (isOver || isCut) return
        lastEventMs = nowMs
        isTurnComplete = true
        if (saidBeforeTheBreak() == null) onExplained()
    }

    /** To be called regularly. @return the last words that were said, once, if the rest is missing. */
    @Synchronized
    fun wordsToGoOnFrom(nowMs: Long, isPlayerIdle: Boolean): String? {
        if (isOver || isStopped) return null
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
        if (written.length < MIN_CHARS && !isCut) return null
        if (soundMs < written.length * FASTEST_MS_PER_CHAR) {
            val heard = (soundMs / USUAL_MS_PER_CHAR).toInt().coerceAtMost(written.length)
            return written.take(heard).substringBeforeLast(' ', "")
        }
        return written.takeIf { isCut || it.trimEnd(*CLOSING).last() !in SENTENCE_ENDS || LIST_NUMBER.containsMatchIn(it) }
    }

    private companion object {
        /** In a noisy place, a long reply can be cut several times. */
        const val MAX_REPAIRS = 4

        /** Short answers like "You're welcome" are complete without a full stop, too. */
        const val MIN_CHARS = 16
        const val SECOND_LOOK_MS = 700L
        const val STALLED_AFTER_MS = 4_000L

        /** Measured: 50 to 75 ms, far more in Japanese. */
        const val USUAL_MS_PER_CHAR = 60L
        const val FASTEST_MS_PER_CHAR = 30L
        const val SENTENCE_ENDS = ".!?…。！？؟"

        /** "Here is how: 1." */
        val LIST_NUMBER = Regex("""(^|\s)\d{1,2}\.$""")
        val CLOSING = charArrayOf('"', '\'', '”', '’', '»', '」', '』', ')', ']', '*', '`', '_', ' ')
    }
}

/**
 * What the user says, from the moment they start talking until they are done. The transcript of
 * Gemini Live often has wrong words or even the wrong language, so it only serves if the recording
 * could not be written down properly.
 */
internal class SpokenTurns {
    class Turn(val id: String) {
        internal val sound = ByteArrayOutputStream()
        internal val liveWords = StringBuilder()
        internal var isOver = false
        internal var isWrittenDown = false

        /** What Gemini Live made of it is the best there is. */
        var hasFailed = false
            internal set
    }

    private var latest: Turn? = null

    /** How often the user has said something. */
    var count = 0
        private set

    @Synchronized
    fun begin() {
        count++
        latest = Turn("live_u_${System.currentTimeMillis()}_$count")
    }

    @Synchronized
    fun onSound(pcm: ByteArray) {
        latest?.sound?.let { if (it.size() <= MAX_BYTES) it.write(pcm) }
    }

    /** @return what was said, once, or null if nobody was talking. */
    @Synchronized
    fun end(): Turn? = latest?.takeIf { !it.isOver }?.also { it.isOver = true }

    /** The recording, or null if it is too long to be written down in one go. */
    @Synchronized
    fun recordingOf(turn: Turn): ByteArray? = turn.sound.takeIf { it.size() <= MAX_BYTES }?.toByteArray()

    /** @return the turn they belong to, or null if its words are known already. */
    @Synchronized
    fun onLiveWords(words: String): Turn? {
        val turn = latest?.takeIf { !it.isWrittenDown } ?: return null
        turn.liveWords.append(words)
        return turn
    }

    /** @param words null if they could not be found out. @return what to show. */
    @Synchronized
    fun onWrittenDown(turn: Turn, words: String?): String {
        turn.isWrittenDown = words != null
        turn.hasFailed = words == null
        turn.sound.reset()
        return words ?: turn.liveWords.toString().trim()
    }

    @Synchronized
    fun isLatest(turn: Turn) = turn === latest

    private companion object {
        /** One minute. */
        const val MAX_BYTES = 60 * 32_000
    }
}

/**
 * What the user dictates into a text field. Tapping the microphone again adds to what is there already, or
 * replaces it if they [startOver]. That can be changed at any time, so nothing they said gets lost.
 */
internal data class DictatedPrompt(
    /** What was there before the microphone was tapped the last time. */
    val before: String = "",
    val spoken: String = "",
    val startOver: Boolean = false
) {
    /** Typed text stays as it is, also the space at its end: the next word follows it. */
    val text: String get() = if (startOver || before.isBlank()) spoken else join(before, spoken)

    /** Whether there is something to choose: older words and a newer recording. */
    val hasChoice: Boolean get() = before.isNotBlank()

    fun onMicrophone() = DictatedPrompt(before = text)

    /** @param isLate they belong to the recording before the current one. */
    fun onWords(words: String, isLate: Boolean = false) =
        if (isLate) copy(before = join(before, words)) else copy(spoken = join(spoken, words))

    fun onTyped(newText: String) = if (startOver) copy(spoken = newText) else DictatedPrompt(before = "", spoken = newText)

    private fun join(first: String, second: String) = "${first.trimEnd()} ${second.trim()}".trim()
}

/** What was said in a chat, for the instructions of a new session: Gemini Live itself remembers nothing. */
internal class LiveConversation(earlier: List<Triple<String, Boolean, String>> = emptyList()) {
    /** @param turnId of the user, or null for the assistant. */
    private class Part(val turnId: String?, var text: String, val isEarlier: Boolean = false)

    private val parts = ArrayDeque<Part>()

    init {
        earlier.filter { it.third.isNotBlank() }.takeLast(MAX_PARTS)
            .forEach { (id, isUser, text) -> parts.addLast(Part(id.takeIf { isUser }, text, isEarlier = true)) }
    }

    val isEmpty: Boolean @Synchronized get() = parts.isEmpty()

    @Synchronized
    fun addReply(text: String) {
        if (text.isEmpty()) return
        if (parts.isEmpty() || parts.last().let { it.turnId != null || it.isEarlier }) add(Part(null, ""))
        parts.last().text += text
    }

    @Synchronized
    fun setUserWords(turnId: String, text: String) {
        val known = parts.lastOrNull { it.turnId == turnId }
        if (known != null) known.text = text else add(Part(turnId, text))
    }

    private fun add(part: Part) {
        parts.addLast(part)
        while (parts.size > MAX_PARTS) parts.removeFirst()
    }

    @Synchronized
    fun lastAssistantWords(): String = parts.lastOrNull { it.turnId == null }?.text?.trim()?.takeLast(300).orEmpty()

    @Synchronized
    fun transcript(): String = parts.filter { it.text.isNotBlank() }.joinToString("\n") {
        (if (it.turnId != null) "User: " else "You: ") + it.text.trim().take(600)
    }

    private companion object {
        const val MAX_PARTS = 16
    }
}

/** Nothing is deleted by voice before the user has said something after being asked about it. */
internal class DeleteConfirmation {
    private val askedAtTurn = HashMap<String, Int>()

    /** @param turn how often the user has said something so far. @return whether it may be deleted now. */
    @Synchronized
    fun isConfirmed(id: String, turn: Int): Boolean {
        val asked = askedAtTurn.remove(id)
        if (asked != null && turn - asked in 1..ANSWERED_WITHIN_TURNS) return true
        askedAtTurn[id] = turn
        return false
    }

    /** The turns are counted from the start again. */
    @Synchronized
    fun clear() = askedAtTurn.clear()

    private companion object {
        /** A cough may come before the answer. */
        const val ANSWERED_WITHIN_TURNS = 2
    }
}

/** How transcripts spell the name of the app, which they do not know. "if x" can mean something else. */
private val MISHEARD_NAME = Regex("""(?<![\p{L}\p{N}])(?:[Hh]?[AaEeIıİi][.-]?[Ff][.-]?[IıİiEe]?(?:[Kk][Ss]|[Xx])|[Ff][Xx])(?![\p{L}\p{N}])""")

internal fun withOwnName(transcript: String): String = MISHEARD_NAME.replace(transcript, "ifx")
