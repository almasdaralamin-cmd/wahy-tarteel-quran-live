package com.example.audio

import com.example.data.AyahWord
import com.example.data.TajweedRule
import kotlin.math.min

/**
 * Arabic text normalization, Huruf Muqatta'at spoken-form mapping,
 * flexible Levenshtein fuzzy matching (75% threshold), and Tajweed rule inference.
 */
object ArabicFuzzyMatcher {

    const val FUZZY_MATCH_THRESHOLD = 0.75f

    private val diacriticsRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val nonArabicWordRegex = Regex("[^\\u0621-\\u064A\\s]")
    private val tajweedTagRegex = Regex("<tajweed\\s+class=([a-zA-Z0-9_]+)>([^<]+)</tajweed>")

    /**
     * Canonical mapping for spoken Huruf Muqatta'at (الحروف المقطعة) emitted as full letter names
     * or compact forms by speech recognition.
     */
    private val muqattaatSingleTokenMap: Map<String, String> = mapOf(
        "قاف" to "ق",
        "ق" to "ق",
        "صاد" to "ص",
        "ص" to "ص",
        "نون" to "ن",
        "ن" to "ن",
        "طه" to "طه",
        "طاها" to "طه",
        "طس" to "طس",
        "طاسين" to "طس",
        "يس" to "يس",
        "ياسين" to "يس",
        "حم" to "حم",
        "حاميم" to "حم",
        "الم" to "الم",
        "الفلامميم" to "الم",
        "المص" to "المص",
        "الفلامميمصاد" to "المص",
        "الر" to "الر",
        "الفلامرا" to "الر",
        "الفلامراء" to "الر",
        "المر" to "المر",
        "الفلامميمرا" to "المر",
        "الفلامميمراء" to "المر",
        "كهيعص" to "كهيعص",
        "كافهايااعينصاد" to "كهيعص",
        "كافهاءياءعينصاد" to "كهيعص",
        "طسم" to "طسم",
        "طاسينميم" to "طسم",
        "عسق" to "عسق",
        "عينسينقاف" to "عسق"
    )

    /**
     * Multi-token spoken sequences ordered longest-first so Android STT outputs
     * like "الف لام ميم صاد" collapse cleanly into "المص".
     */
    private val muqattaatMultiTokenRules: List<Pair<List<String>, String>> = listOf(
        listOf("كاف", "ها", "يا", "عين", "صاد") to "كهيعص",
        listOf("كاف", "هاء", "ياء", "عين", "صاد") to "كهيعص",
        listOf("الف", "لام", "ميم", "صاد") to "المص",
        listOf("الف", "لام", "ميم", "را") to "المر",
        listOf("الف", "لام", "ميم", "راء") to "المر",
        listOf("الف", "لام", "ميم") to "الم",
        listOf("الف", "لام", "را") to "الر",
        listOf("الف", "لام", "راء") to "الر",
        listOf("طا", "سين", "ميم") to "طسم",
        listOf("عين", "سين", "قاف") to "عسق",
        listOf("طا", "سين") to "طس",
        listOf("طا", "ها") to "طه",
        listOf("طا", "هاء") to "طه",
        listOf("يا", "سين") to "يس",
        listOf("حا", "ميم") to "حم",
        listOf("حاء", "ميم") to "حم"
    )

    private fun normalizeBase(input: String): String {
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
            .replace("ء", "")
            .replace(nonArabicWordRegex, "")
            .trim()
    }

    fun normalize(input: String): String {
        val base = normalizeBase(input)
        return muqattaatSingleTokenMap[base] ?: base
    }

    /**
     * Splits raw spoken text, normalizes Arabic letters & diacritics, and collapses
     * spoken Huruf Muqatta'at (both multi-word and single-word forms).
     */
    fun normalizeSpokenTokens(rawText: String): List<String> {
        val rawTokens = splitWords(rawText)
            .map { normalizeBase(it) }
            .filter { it.isNotEmpty() }

        if (rawTokens.isEmpty()) return emptyList()

        val result = mutableListOf<String>()
        var i = 0
        while (i < rawTokens.size) {
            var matchedRule: Pair<List<String>, String>? = null
            for (rule in muqattaatMultiTokenRules) {
                val pattern = rule.first
                if (i + pattern.size <= rawTokens.size) {
                    var allMatch = true
                    for (j in pattern.indices) {
                        if (rawTokens[i + j] != pattern[j]) {
                            allMatch = false
                            break
                        }
                    }
                    if (allMatch) {
                        matchedRule = rule
                        break
                    }
                }
            }
            if (matchedRule != null) {
                result.add(matchedRule.second)
                i += matchedRule.first.size
            } else {
                val single = rawTokens[i]
                result.add(muqattaatSingleTokenMap[single] ?: single)
                i++
            }
        }
        return result
    }

    fun normalizeMuqattaatToken(token: String): String {
        val norm = normalize(token)
        return muqattaatSingleTokenMap[norm] ?: norm
    }

    fun splitWords(text: String): List<String> {
        return text.trim().split(Regex("\\s+")).filter {
            it.isNotBlank() &&
                !it.startsWith('\u06dd') &&
                it !in listOf("ۖ", "ۗ", "ۘ", "ۙ", "ۚ", "ۛ", "ۜ", "۩")
        }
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

    private fun normalizeExpandedDaggerAlef(input: String): String {
        val expanded = input
            .replace("\u0670", "ا")
            .replace(diacriticsRegex, "")
            .replace("ٱ", "ا")
            .replace("أ", "ا")
            .replace("إ", "ا")
            .replace("آ", "ا")
            .replace("ة", "ه")
            .replace("ى", "ي")
            .replace("ؤ", "و")
            .replace("ئ", "ي")
            .replace("ء", "")
            .replace(nonArabicWordRegex, "")
            .trim()
        return muqattaatSingleTokenMap[expanded] ?: expanded
    }

    /**
     * Flexible Arabic phonetic matching:
     * - Normalizes diacritics, hamza variants, and Huruf Muqatta'at (قاف->ق، صاد->ص، نون->ن، etc.).
     * - Handles Uthmani dagger alef (\u0670) vs Imla'i alef (e.g., مَٰلِكِ/مالك, صِرَٰطَ/صراط).
     * - Uses 75% Levenshtein similarity threshold for words of length >= 3, and exact match
     *   for 1–2 letter tokens (like "قُل" / "هُوَ" / "ق") so short words match accurately.
     */
    fun isMatch(expectedRaw: String, spokenRaw: String): Boolean {
        val a = normalize(expectedRaw)
        val b = normalize(spokenRaw)
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true

        val aExp = normalizeExpandedDaggerAlef(expectedRaw)
        val bExp = normalizeExpandedDaggerAlef(spokenRaw)
        if (aExp == b || a == bExp || aExp == bExp) return true

        if (minOf(a.length, b.length) <= 2 && minOf(aExp.length, bExp.length) <= 2) {
            return false
        }
        return similarity(a, b) >= FUZZY_MATCH_THRESHOLD ||
            similarity(aExp, bExp) >= FUZZY_MATCH_THRESHOLD
    }

    /**
     * Builds Tajweed-annotated word tokens using rule-based phonetic tagging.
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
            word.contains('\u0653') -> TajweedRule.MADD
            word.contains("نّ") || word.contains("مّ") || word.contains("نْ") && (norm.contains("من") || norm.contains("ان")) -> TajweedRule.GHUNNAH
            word.contains("قْ") || word.contains("طْ") || word.contains("بْ") || word.contains("جْ") || word.contains("دْ") -> TajweedRule.QALQALAH
            word.startsWith("ٱ") -> TajweedRule.SILENT
            norm.endsWith("ون") || norm.endsWith("ين") -> TajweedRule.MADD
            else -> TajweedRule.NORMAL
        }
    }
}
