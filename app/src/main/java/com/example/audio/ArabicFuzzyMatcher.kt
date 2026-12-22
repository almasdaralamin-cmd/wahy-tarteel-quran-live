package com.example.audio

import com.example.data.AyahWord
import com.example.data.TajweedRule
import kotlin.math.min

/**
 * Arabic text normalization reconciling Uthmani script with standard Arabic spelling,
 * full Huruf Muqatta'at spoken-form conversion, and 70% Levenshtein fuzzy matching.
 */
object ArabicFuzzyMatcher {

    const val FUZZY_MATCH_THRESHOLD = 0.70f

    // Strips dagger alef (\u0670), standard diacritics (\u064B-\u065F), Quranic annotation marks
    // (\u06D6-\u06ED), tatweel (\u0640), and superscript marks (\u0610-\u061A).
    private val diacriticsRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val nonArabicWordRegex = Regex("[^\\u0621-\\u064A\\s]")
    private val tajweedTagRegex = Regex("<tajweed\\s+class=([a-zA-Z0-9_]+)>([^<]+)</tajweed>")

    /**
     * Explicit Uthmani-to-standard spelling dictionary (after diacritic/hamza stripping)
     * so words with omitted/substituted alefs match speech recognition output accurately.
     */
    private val uthmaniToStandardMap: Map<String, String> = mapOf(
        "صلوه" to "صلاه",
        "زكوه" to "زكاه",
        "حيوه" to "حياه",
        "ربوا" to "ربا",
        "مشكوه" to "مشكاه",
        "نجوه" to "نجاه",
        "غدوه" to "غداه",
        "الرحمان" to "الرحمن",
        "العلمين" to "العالمين",
        "السموت" to "السماوات",
        "الكتب" to "الكتاب",
        "اسحق" to "اسحاق",
        "اسمعيل" to "اسماعيل",
        "ابرهم" to "ابراهيم",
        "سليمن" to "سليمان",
        "لقمن" to "لقمان",
        "هرون" to "هارون",
        "قرءان" to "قران",
        "لاف" to "ايلاف",
        "الصلوه" to "الصلاه",
        "الزكوه" to "الزكاه",
        "الحيوه" to "الحياه",
        "الربوا" to "الربا",
        "المشكوه" to "المشكاه",
        "النجوه" to "النجاه",
        "الغدوه" to "الغداه",
        "القرءان" to "القران"
    )

    private val commonPrefixes = listOf("وبال", "وال", "فال", "بال", "كال", "لل", "ال", "و", "ف", "ب", "ل", "ك")

    /**
     * Canonical mapping for spoken Huruf Muqatta'at (single token).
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
     * Multi-token spoken sequences ordered longest-first so Android speech recognition outputs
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

    private fun canonicalizeUthmani(token: String): String {
        uthmaniToStandardMap[token]?.let { return it }
        for (prefix in commonPrefixes) {
            if (token.startsWith(prefix) && token.length > prefix.length + 2) {
                val stem = token.removePrefix(prefix)
                uthmaniToStandardMap[stem]?.let { return prefix + it }
            }
        }
        return token
    }

    fun normalize(input: String): String {
        val base = normalizeBase(input)
        val muqattaat = muqattaatSingleTokenMap[base]
        if (muqattaat != null) return muqattaat
        return canonicalizeUthmani(base)
    }

    /**
     * Splits raw spoken text, normalizes Arabic letters & Uthmani spellings, and collapses
     * spoken Huruf Muqatta'at (multi-word forms first, then single-word forms).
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
                result.add(muqattaatSingleTokenMap[single] ?: canonicalizeUthmani(single))
                i++
            }
        }
        return result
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
        val base = normalizeBase(input.replace("\u0670", "ا"))
        return muqattaatSingleTokenMap[base] ?: canonicalizeUthmani(base)
    }

    /**
     * Zero-lag Arabic phonetic matching with 70% Levenshtein threshold,
     * Uthmani-to-standard mapping (صلوه->صلاه، العلمين->العالمين، الكتب->الكتاب، إلخ),
     * dagger-alef compatibility, and Huruf Muqatta'at conversion.
     */
    fun isMatch(expectedRaw: String, spokenRaw: String): Boolean {
        val a = normalize(expectedRaw)
        val b = normalize(spokenRaw)
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true

        val aExp = normalizeExpandedDaggerAlef(expectedRaw)
        val bExp = normalizeExpandedDaggerAlef(spokenRaw)
        if (aExp == b || a == bExp || aExp == bExp) return true

        if (minOf(a.length, b.length) == 1 && minOf(aExp.length, bExp.length) == 1) {
            return false
        }
        return similarity(a, b) >= FUZZY_MATCH_THRESHOLD ||
            similarity(aExp, bExp) >= FUZZY_MATCH_THRESHOLD
    }

    fun isShortWord(raw: String): Boolean {
        return normalize(raw).length <= 2
    }

    fun firstLetterDisplay(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val firstBase = trimmed.firstOrNull { ch ->
            ch in '\u0621'..'\u064A' || ch == 'ٱ'
        } ?: return trimmed.take(1)
        return when (firstBase) {
            'ٱ', 'أ', 'إ', 'آ' -> "ا"
            else -> firstBase.toString()
        }
    }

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
