package com.example.audio

import com.example.data.AyahWord
import com.example.data.TajweedRule
import kotlin.math.min

/**
 * Arabic text normalization, Levenshtein fuzzy matching, jump-resync algorithm,
 * and Tajweed segment parser with word-count alignment check.
 */
object ArabicFuzzyMatcher {

    private val diacriticsRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val nonArabicWordRegex = Regex("[^\\u0621-\\u064A\\s]")
    private val tajweedTagRegex = Regex("<tajweed\\s+class=([a-zA-Z0-9_]+)>([^<]+)</tajweed>")

    fun normalize(input: String): String {
        return input
            .replace(diacriticsRegex, "")
            .replace("ٱ", "ا")
            .replace("أ", "ا")
            .replace("إ", "ا")
            .replace("آ", "ا")
            .replace("ة", "ه")
            .replace("ى", "ي")
            .replace("ؤ", "و")
            .replace("ئ", "ي")
            .replace(nonArabicWordRegex, "")
            .trim()
    }

    fun splitWords(text: String): List<String> {
        return text.trim().split(Regex("\\s+")).filter { it.isNotBlank() && it !in listOf("ۖ", "ۗ", "ۘ", "ۙ", "ۚ", "ۛ", "ۜ", "۩") }
    }

    fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)

        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            for (j in 0..b.length) prev[j] = curr[j]
        }
        return prev[b.length]
    }

    fun similarity(expectedRaw: String, spokenRaw: String): Float {
        val a = normalize(expectedRaw)
        val b = normalize(spokenRaw)
        if (a.isEmpty() || b.isEmpty()) return 0f
        if (a == b) return 1f
        val maxLen = maxOf(a.length, b.length)
        return 1f - (levenshtein(a, b).toFloat() / maxLen.toFloat())
    }

    /**
     * Checks if a spoken word matches the expected word (tolerant to minor STT spelling drift).
     */
    fun isMatch(expectedRaw: String, spokenRaw: String): Boolean {
        val a = normalize(expectedRaw)
        val b = normalize(spokenRaw)
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        // Common Uthmani/Imla'i length variants (e.g., الرحمن / الرحمان, ذلك / ذالك)
        if (a.length <= 2) return a == b
        val threshold = if (a.length <= 4) 0.72f else 0.70f
        return similarity(a, b) >= threshold
    }

    /**
     * Parses Quran.com API v4 Tajweed HTML with word-count alignment guard to prevent color shifting.
     * Falls back cleanly to rule-based phonetic Tajweed tagging when offline or misaligned.
     */
    fun buildTajweedWords(textUthmani: String, tajweedHtml: String?): List<AyahWord> {
        val plainWords = splitWords(textUthmani)
        if (!tajweedHtml.isNullOrBlank()) {
            val parsedWords = parseTajweedHtmlToWords(tajweedHtml)
            if (parsedWords.size == plainWords.size && parsedWords.isNotEmpty()) {
                return plainWords.mapIndexed { idx, plain ->
                    AyahWord(
                        text = plain,
                        normalized = normalize(plain),
                        tajweedRule = parsedWords[idx]
                    )
                }
            }
        }
        return plainWords.map { word ->
            AyahWord(
                text = word,
                normalized = normalize(word),
                tajweedRule = inferTajweedRule(word)
            )
        }
    }

    private fun parseTajweedHtmlToWords(html: String): List<TajweedRule> {
        val cleaned = html.replace(Regex("<span class=end>.*?</span>"), "").trim()
        val tokens = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
        return tokens.map { token ->
            val match = tajweedTagRegex.find(token)
            val cls = match?.groupValues?.getOrNull(1)?.lowercase().orEmpty()
            when {
                cls.contains("madda") -> TajweedRule.MADD
                cls.contains("ghunnah") || cls.contains("idgham") || cls.contains("ikhfa") || cls.contains("iqlab") -> TajweedRule.GHUNNAH
                cls.contains("qalaqah") -> TajweedRule.QALQALAH
                cls.contains("silent") || cls.contains("ham_wasl") || cls.contains("laam_shamsiyah") -> TajweedRule.SILENT
                else -> TajweedRule.NORMAL
            }
        }
    }

    private fun inferTajweedRule(word: String): TajweedRule {
        val norm = normalize(word)
        return when {
            word.contains('\u0653') -> TajweedRule.MADD // Maddah sign
            word.contains("نّ") || word.contains("مّ") || word.contains("نْ") && (norm.contains("من") || norm.contains("ان")) -> TajweedRule.GHUNNAH
            word.contains("قْ") || word.contains("طْ") || word.contains("بْ") || word.contains("جْ") || word.contains("دْ") -> TajweedRule.QALQALAH
            word.startsWith("ٱ") -> TajweedRule.SILENT
            norm.endsWith("ون") || norm.endsWith("ين") -> TajweedRule.MADD
            else -> TajweedRule.NORMAL
        }
    }
}
