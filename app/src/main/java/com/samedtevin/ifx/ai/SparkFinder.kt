package com.samedtevin.ifx.ai

import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import com.samedtevin.ifx.home.ui.localizedTitle
import java.text.Normalizer

/**
 * The Sparks that somebody can mean by [name], as it was said: in the language of the app or in
 * English, incomplete, or with an ending ("Toplantı Uyarısı'nı"). More than one if it fits several
 * equally well, so that nothing happens to the wrong one.
 */
internal fun findSparks(name: String, sparks: List<SparkRoutineItem>, language: AppLanguage): List<SparkRoutineItem> {
    val wanted = plainWords(name)
    if (wanted.isEmpty()) return emptyList()
    val scores = sparks.associateWith { spark ->
        maxOf(similarity(wanted, plainWords(spark.localizedTitle(language))), similarity(wanted, plainWords(spark.title)))
    }
    val best = scores.values.maxOrNull() ?: return emptyList()
    return if (best < 0.5f) emptyList() else sparks.filter { scores[it] == best }
}

/** 1 for the same words, 0 for nothing in common. */
private fun similarity(wanted: List<String>, title: List<String>): Float {
    if (title.isEmpty()) return 0f
    if (wanted == title) return 1f
    val a = wanted.joinToString(" ")
    val b = title.joinToString(" ")
    if (minOf(a.length, b.length) >= 3 && (a in b || b in a)) return 0.9f
    val found = title.count { word -> wanted.any { it.isSameWordAs(word) } }
    return 0.8f * found / maxOf(title.size, wanted.size)
}

/** Endings may differ. */
private fun String.isSameWordAs(other: String): Boolean {
    val common = commonPrefixWith(other).length
    return this == other || common >= 4 && common >= minOf(length, other.length) - 1
}

private fun plainWords(text: String): List<String> {
    val words = Normalizer.normalize(text.replace('ı', 'i'), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.isNotEmpty() }
    return words.filterNot { it.startsWith("spark") }.ifEmpty { words }
}
