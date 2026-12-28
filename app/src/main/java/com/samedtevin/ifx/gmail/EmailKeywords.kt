package com.samedtevin.ifx.gmail

/**
 * Which emails a Spark waits for. The keyword can be any word: it is searched for as it is.
 * Only "deadline", which the ready-made Spark comes with, also stands for what it is called in the
 * other languages of the app. Without a keyword, every email counts.
 */
internal object EmailKeywords {
    const val DEADLINE = "deadline"

    /** Gmail finds whole words only, so that the usual endings are here as well. */
    private val deadlinePhrases = listOf(
        DEADLINE, "due date", "due by", "due on", "closing date",
        "son teslim", "son teslimi", "teslim tarihi", "son tarih", "son tarihi", "son gün", "son günü", "son başvuru",
        "الموعد النهائي", "آخر موعد", "موعد التسليم", "تاريخ التسليم",
        "Frist", "Abgabefrist", "Abgabetermin", "Abgabeschluss", "Einsendeschluss", "Stichtag",
        "fecha límite", "fecha limite", "fecha de entrega", "plazo de entrega", "el plazo",
        "date limite", "date butoir", "date de remise", "échéance", "à rendre",
        "scadenza", "termine ultimo", "data di consegna", "entro e non oltre",
        "data limite", "data de entrega", "prazo de entrega", "prazo final", "o prazo",
        "дедлайн", "крайний срок", "срок сдачи", "срок подачи",
        "締め切り", "締切", "提出期限", "回答期限"
    )

    fun of(keyword: String): List<String> =
        if (keyword.trim().equals(DEADLINE, ignoreCase = true)) deadlinePhrases else listOf(keyword.trim())

    /** For Gmail, "{a b}" means a or b. */
    fun query(keyword: String): String =
        of(keyword).singleOrNull()?.replace(Regex("^-+|[\"{}()]"), " ")?.trim() ?: of(keyword).joinToString(" ", "{", "}") { if (' ' in it) "\"$it\"" else it }

    fun isIn(text: String, keyword: String): Boolean = of(keyword).any { it.isEmpty() || isWordIn(text, it) }

    /**
     * "Frist" is not in "kurzfristig", but "fatura" is in "faturanız". A short word has to stand alone:
     * "hi" is not in "this" or "history", "exam" is not in "example". Arabic puts "and" or "in" right before a word, and Japanese has no spaces.
     */
    private fun isWordIn(text: String, word: String): Boolean {
        val hasSpaces = word[0] < '\u0600'
        var at = text.indexOf(word, ignoreCase = true)
        while (at >= 0) {
            val startsHere = at == 0 || !text[at - 1].isLetterOrDigit()
            val endsHere = text.getOrNull(at + word.length)?.isLetterOrDigit() != true
            if (!hasSpaces || (startsHere && (word.length > 4 || endsHere))) return true
            at = text.indexOf(word, at + 1, ignoreCase = true)
        }
        return false
    }
}
