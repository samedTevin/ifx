package com.samedtevin.ifx.engine

/**
 * What a step does is written in front of its text, such as "[Notebook] Özeti kaydet",
 * because the text itself can be in any language.
 */
object SparkStepTag {
    const val NOTIFICATION = "[Notification]"
    const val NOTEBOOK = "[Notebook]"
    const val CALENDAR = "[Calendar]"

    const val RULES = "Every action is one step that does one thing, and starts with exactly one of the tags $NOTIFICATION, $NOTEBOOK or $CALENDAR. " +
        "Never translate the tag. After $NOTIFICATION write only what the user should read when it arrives, for example " +
        "\"$NOTIFICATION Time to drink water\", and never an order such as \"Send a notification\"."

    private val calendarWords = Regex("takvim|kalender|calendário|calendrier|l['’]agenda|календар|カレンダー|تقويم")
    private val notebookWords = Regex(
        "not defter|deftere|defterin|\\bnot (al|olarak|kaydet|ekle|tut)\\b|notiz|cuaderno|una nota|uma nota|carnet|une note|taccuino|quaderno|caderno|блокнот|заметк|ノート|メモ|دفتر|ملاحظة"
    )
    private val notificationWords = Regex(
        "notif|remind|bildirim|hatırlat|benachrichtig|erinner|recordatorio|recuérda|rappel|promemoria|ricorda|lembr|уведомлен|напомин|напомн|通知|リマイン|إشعار|تذكير"
    )

    fun of(action: String): String? =
        listOf(NOTIFICATION, NOTEBOOK, CALENDAR).firstOrNull { action.trimStart().startsWith(it, ignoreCase = true) }

    fun strip(action: String): String = action.trim().let { text -> of(text)?.let { text.substring(it.length).trim() } ?: text }

    /** For a step that ifx AI wrote without a tag. The engine knows the English words by itself. */
    fun tagged(action: String): List<String> {
        val text = action.lowercase()
        if (of(action) != null || "calendar" in text || "notebook" in text) return listOf(action)
        val tags = listOfNotNull(CALENDAR.takeIf { calendarWords in text }, NOTEBOOK.takeIf { notebookWords in text })
            .ifEmpty { listOfNotNull(NOTIFICATION.takeIf { notificationWords in text }) }
        return if (tags.isEmpty()) listOf(action) else tags.map { "$it $action" }
    }

    private operator fun String.contains(words: Regex): Boolean = words.containsMatchIn(this)

    // "Send a smart notification" in the languages of the app
    private val orderWords = setOf(
        "send", "show", "push", "give", "create", "me", "a", "an", "the", "smart", "notification", "notifications", "reminder", "alert",
        "akıllı", "bir", "bana", "bildirim", "bildirimi", "hatırlatma", "hatırlatıcı", "hatırlatması", "gönder", "ver", "göster", "oluştur",
        "eine", "einen", "die", "smarte", "intelligente", "benachrichtigung", "erinnerung", "mitteilung", "senden", "sende", "schicken", "anzeigen",
        "enviar", "envía", "envia", "mostrar", "una", "un", "la", "notificación", "recordatorio", "inteligente", "aviso",
        "envoyer", "envoie", "afficher", "une", "rappel", "intelligent",
        "invia", "inviare", "mostra", "notifica", "promemoria",
        "envie", "uma", "um", "notificação", "lembrete",
        "отправить", "отправь", "показать", "умное", "уведомление", "напоминание",
        "إرسال", "أرسل", "عرض", "إشعار", "إشعارًا", "تذكير", "تذكيرًا", "ذكي", "ذكيًا"
    )
    private val japaneseOrder = Regex("(スマート)?(通知|リマインダー)を(送信|送る|送ります|表示)(する|します)?。?")

    /** Whether [text] only tells the app to send something, and not what. */
    fun isOnlyAnOrder(text: String): Boolean =
        japaneseOrder.matches(text.trim()) || text.lowercase().split(Regex("[\\s.!:]+")).filter { it.isNotEmpty() }.all { it in orderWords }
}
