package uz.ovozdaftar.app.domain.search

import java.text.Normalizer
import java.util.Locale

/** Builds escaped FTS4 prefix queries and adds Uzbek Latin/Cyrillic alternatives. */
object SearchIndexQueryBuilder {
    private val tokenPattern = Regex("[\\p{L}\\p{N}]+(?:ʻ[\\p{L}\\p{N}]+)*")
    private val oApostrophePattern = Regex("o['’‘`´ʻʼ]")
    private val gApostrophePattern = Regex("g['’‘`´ʻʼ]")

    fun build(rawQuery: String): String? {
        val query = canonicalizeUzbekApostrophes(normalizeDiacritics(rawQuery).lowercase(Locale.ROOT))
        val terms = tokenPattern.findAll(query)
            .map { it.value }
            .filter { term -> term.any { it.isLetter() } }
            .toList()

        val clauses = terms.mapNotNull { term ->
            val variants = ScriptSearchNormalizer.variants(term)
                .map(::safeToken)
                .flatMap { token -> listOf(token, token.replace("ʻ", "")) }
                .filter(String::isNotBlank)
                .distinct()
            variants.takeIf { it.isNotEmpty() }
                ?.joinToString(" OR ") { "\"$it\"*" }
                ?.let { "($it)" }
        }.toMutableList()

        val digits = query.mapNotNull { char ->
            Character.digit(char, 10).takeIf { it >= 0 }
        }.joinToString("")
        if (digits.length >= MINIMUM_PHONE_QUERY_DIGITS) {
            clauses += "phoneSearch:\"$digits\"*"
        }
        return clauses.takeIf { it.isNotEmpty() }?.joinToString(" AND ")
    }

    private fun safeToken(value: String): String = value.filter { it.isLetterOrDigit() || it == 'ʻ' }

    private fun canonicalizeUzbekApostrophes(value: String): String = value
        .replace(oApostrophePattern, "oʻ")
        .replace(gApostrophePattern, "gʻ")

    private fun normalizeDiacritics(value: String): String {
        val decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
        val normalized = buildString(decomposed.length) {
            var previousBaseIsCyrillic = false
            decomposed.forEach { char ->
                if (Character.getType(char) == Character.NON_SPACING_MARK.toInt()) {
                    // Keep canonical marks on Cyrillic letters such as й, ё, and ў for transliteration.
                    if (previousBaseIsCyrillic) append(char)
                } else {
                    append(char)
                    previousBaseIsCyrillic = Character.UnicodeScript.of(char.code) == Character.UnicodeScript.CYRILLIC
                }
            }
        }
        return Normalizer.normalize(normalized, Normalizer.Form.NFC)
    }

    private object ScriptSearchNormalizer {
        private val latinToCyrillic = mapOf(
            "o'" to "ў", "oʻ" to "ў", "o’" to "ў", "o`" to "ў",
            "g'" to "ғ", "gʻ" to "ғ", "g’" to "ғ", "g`" to "ғ",
            "sh" to "ш", "ch" to "ч", "yo" to "ё", "yu" to "ю", "ya" to "я", "ng" to "нг",
            "a" to "а", "b" to "б", "d" to "д", "e" to "е", "f" to "ф", "g" to "г",
            "h" to "ҳ", "i" to "и", "j" to "ж", "k" to "к", "l" to "л", "m" to "м",
            "n" to "н", "o" to "о", "p" to "п", "q" to "қ", "r" to "р", "s" to "с",
            "t" to "т", "u" to "у", "v" to "в", "x" to "х", "y" to "й", "z" to "з",
        )
        private val cyrillicToLatin = mapOf(
            "ў" to "oʻ", "ғ" to "gʻ", "қ" to "q", "ҳ" to "h", "й" to "y", "ё" to "yo",
            "ю" to "yu", "я" to "ya", "ш" to "sh", "ч" to "ch", "ж" to "j", "э" to "e",
            "е" to "e", "х" to "x", "ц" to "ts", "а" to "a", "б" to "b", "в" to "v",
            "г" to "g", "д" to "d", "з" to "z", "и" to "i", "к" to "k", "л" to "l",
            "м" to "m", "н" to "n", "о" to "o", "п" to "p", "р" to "r", "с" to "s",
            "т" to "t", "у" to "u", "ф" to "f", "ы" to "i", "ь" to "", "ъ" to "",
        )

        fun variants(term: String): List<String> = listOf(
            term,
            transliterate(term, latinToCyrillic),
            transliterate(term, cyrillicToLatin),
        ).filter(String::isNotBlank)

        private fun transliterate(source: String, mapping: Map<String, String>): String {
            val keys = mapping.keys.sortedByDescending(String::length)
            val result = StringBuilder(source.length)
            var index = 0
            while (index < source.length) {
                val match = keys.firstOrNull { key -> source.startsWith(key, index) }
                if (match == null) {
                    result.append(source[index])
                    index++
                } else {
                    result.append(mapping.getValue(match))
                    index += match.length
                }
            }
            return result.toString()
        }
    }

    private const val MINIMUM_PHONE_QUERY_DIGITS = 3
}
