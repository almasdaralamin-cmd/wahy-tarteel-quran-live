package com.example

import com.example.audio.ArabicFuzzyMatcher
import com.example.audio.AudioRecitationPlayer
import com.example.audio.RealTimeRecitationTracker
import com.example.data.QalunAyahMapper
import com.example.data.QuranCatalogData
import com.example.data.RecitationWordState
import com.example.data.Riwayah
import com.example.data.WordMeaning
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying:
 * 1. Zero-Lag instant reveal on the FIRST partial/final result (requiredStablePartials = 1).
 * 2. Uthmani-to-standard mapping for all 19 canonical spellings + dagger alef + NFD hamza.
 * 3. Full Huruf Muqatta'at spoken-form conversion (single-token & multi-token).
 * 4. 70% Levenshtein fuzzy threshold.
 * 5. 5-word lookahead window: short words ("قُلْ", "هُوَ") auto-reveal cleanly with 0 errors;
 *    skipped non-short words emit missedEvents + hadSkipError = true.
 * 6. Smart Backtrack within current ayah without logging errors.
 * 7. Full simulated partial-result timing tests using exact unaltered word sequences from
 *    digital-khatt-v2.db for Al-Fatiha (1), An-Nas (114), Al-Baqarah (2:1-5), and Qaf (50:1-4).
 * 8. Qalun 'an Nafi' An-Naml 27:30 basmallah isolation, continuous repeat constant, catalog, and word meanings.
 */
class RecitationEngineUnitTest {

    // Exact unaltered non-marker words from app/src/main/assets/digital-khatt-v2.db
    private val alFatihaWords = listOf(
        "بِسْمِ", "ٱللَّهِ", "ٱلرَّحْمَٰنِ", "ٱلرَّحِيمِ",
        "ٱلْحَمْدُ", "لِلَّهِ", "رَبِّ", "ٱلْعَٰلَمِينَ",
        "ٱلرَّحْمَٰنِ", "ٱلرَّحِيمِ",
        "مَٰلِكِ", "يَوْمِ", "ٱلدِّينِ",
        "إِيَّاكَ", "نَعْبُدُ", "وَإِيَّاكَ", "نَسْتَعِينُ",
        "ٱهْدِنَا", "ٱلصِّرَٰطَ", "ٱلْمُسْتَقِيمَ",
        "صِرَٰطَ", "ٱلَّذِينَ", "أَنْعَمْتَ", "عَلَيْهِمْ", "غَيْرِ", "ٱلْمَغْضُوبِ", "عَلَيْهِمْ", "وَلَا", "ٱلضَّآلِّينَ"
    )

    private val anNasAyahs = listOf(
        1 to "قُلْ", 1 to "أَعُوذُ", 1 to "بِرَبِّ", 1 to "ٱلنَّاسِ",
        2 to "مَلِكِ", 2 to "ٱلنَّاسِ",
        3 to "إِلَٰهِ", 3 to "ٱلنَّاسِ",
        4 to "مِن", 4 to "شَرِّ", 4 to "ٱلْوَسْوَاسِ", 4 to "ٱلْخَنَّاسِ",
        5 to "ٱلَّذِي", 5 to "يُوَسْوِسُ", 5 to "فِي", 5 to "صُدُورِ", 5 to "ٱلنَّاسِ",
        6 to "مِنَ", 6 to "ٱلْجِنَّةِ", 6 to "وَٱلنَّاسِ"
    )

    private val alBaqarahAyahs1To5 = listOf(
        1 to "الٓمٓ",
        2 to "ذَٰلِكَ", 2 to "ٱلْكِتَٰبُ", 2 to "لَا", 2 to "رَيْبَۛ", 2 to "فِيهِۛ", 2 to "هُدࣰى", 2 to "لِّلْمُتَّقِينَ",
        3 to "ٱلَّذِينَ", 3 to "يُؤْمِنُونَ", 3 to "بِٱلْغَيْبِ", 3 to "وَيُقِيمُونَ", 3 to "ٱلصَّلَوٰةَ", 3 to "وَمِمَّا", 3 to "رَزَقْنَٰهُمْ", 3 to "يُنفِقُونَ",
        4 to "وَٱلَّذِينَ", 4 to "يُؤْمِنُونَ", 4 to "بِمَآ", 4 to "أُنزِلَ", 4 to "إِلَيْكَ", 4 to "وَمَآ", 4 to "أُنزِلَ", 4 to "مِن", 4 to "قَبْلِكَ", 4 to "وَبِٱلْـَٔاخِرَةِ", 4 to "هُمْ", 4 to "يُوقِنُونَ",
        5 to "أُو۟لَٰٓئِكَ", 5 to "عَلَىٰ", 5 to "هُدࣰى", 5 to "مِّن", 5 to "رَّبِّهِمْۖ", 5 to "وَأُو۟لَٰٓئِكَ", 5 to "هُمُ", 5 to "ٱلْمُفْلِحُونَ"
    )

    private val alIkhlasWords = listOf(
        "قُلْ", "هُوَ", "ٱللَّهُ", "أَحَدٌ",
        "ٱللَّهُ", "ٱلصَّمَدُ",
        "لَمْ", "يَلِدْ", "وَلَمْ", "يُولَدْ",
        "وَلَمْ", "يَكُن", "لَّهُۥ", "كُفُوًا", "أَحَدُۢ"
    )

    // Surah Qaf (50) ayahs 1–4 exact unaltered non-marker words from digital-khatt-v2.db
    private val qafAyahs1To4 = listOf(
        1 to "قٓۚ", 1 to "وَٱلْقُرْءَانِ", 1 to "ٱلْمَجِيدِ",
        2 to "بَلْ", 2 to "عَجِبُوٓا۟", 2 to "أَن", 2 to "جَآءَهُم", 2 to "مُّنذِرࣱ", 2 to "مِّنْهُمْ", 2 to "فَقَالَ", 2 to "ٱلْكَٰفِرُونَ", 2 to "هَٰذَا", 2 to "شَيْءٌ", 2 to "عَجِيبٌ",
        3 to "أَءِذَا", 3 to "مِتْنَا", 3 to "وَكُنَّا", 3 to "تُرَابࣰاۖ", 3 to "ذَٰلِكَ", 3 to "رَجْعُۢ", 3 to "بَعِيدࣱ",
        4 to "قَدْ", 4 to "عَلِمْنَا", 4 to "مَا", 4 to "تَنقُصُ", 4 to "ٱلْأَرْضُ", 4 to "مِنْهُمْۖ", 4 to "وَعِندَنَا", 4 to "كِتَٰبٌ", 4 to "حَفِيظُۢ"
    )

    private fun toWordStates(surah: Int, words: List<String>, ayahNumber: Int = 1): List<RecitationWordState> {
        return words.mapIndexed { idx, w ->
            RecitationWordState(
                word = w,
                normalized = ArabicFuzzyMatcher.normalize(w),
                ayahNumber = ayahNumber,
                surahNumber = surah,
                globalIndex = idx,
                revealed = false
            )
        }
    }

    private fun toAyahWordStates(surah: Int, pairs: List<Pair<Int, String>>): List<RecitationWordState> {
        return pairs.mapIndexed { idx, (ayah, w) ->
            RecitationWordState(
                word = w,
                normalized = ArabicFuzzyMatcher.normalize(w),
                ayahNumber = ayah,
                surahNumber = surah,
                globalIndex = idx,
                revealed = false
            )
        }
    }

    private fun runZeroLagPartialStreamTest(
        surahName: String,
        states: List<RecitationWordState>,
        spokenPlain: List<String>
    ): Double {
        val tracker = RealTimeRecitationTracker(states)
        assertEquals(1, tracker.requiredStablePartials)
        var revealedOnTime = 0

        for (i in states.indices) {
            val cumulative = spokenPlain.take(i + 1).joinToString(" ")
            val firstStep = tracker.onPartialResult(cumulative)
            if (firstStep.words[i].revealed && firstStep.cursorIndex == i + 1) {
                revealedOnTime++
            }
        }

        val percentage = (revealedOnTime.toDouble() / states.size.toDouble()) * 100.0
        println("[$surahName] Zero-Lag revealed on 1st partial: $revealedOnTime/${states.size} (${String.format("%.1f", percentage)}%) | mistakes=${tracker.mistakesCount}")
        assertEquals(0, tracker.mistakesCount)
        assertEquals(states.size, tracker.cursorIndex)
        return percentage
    }

    @Test
    fun alFatiha_zeroLagReveal_revealsOnFirstPartial() {
        val spokenPlain = listOf(
            "بسم", "الله", "الرحمن", "الرحيم",
            "الحمد", "لله", "رب", "العالمين",
            "الرحمن", "الرحيم",
            "مالك", "يوم", "الدين",
            "اياك", "نعبد", "واياك", "نستعين",
            "اهدنا", "الصراط", "المستقيم",
            "صراط", "الذين", "انعمت", "عليهم", "غير", "المغضوب", "عليهم", "ولا", "الضالين"
        )
        val pct = runZeroLagPartialStreamTest("Al-Fatiha (1)", toWordStates(1, alFatihaWords), spokenPlain)
        assertEquals(100.0, pct, 0.001)
    }

    @Test
    fun anNas_zeroLagReveal_revealsOnFirstPartial() {
        val spokenPlain = listOf(
            "قل", "اعوذ", "برب", "الناس",
            "ملك", "الناس",
            "اله", "الناس",
            "من", "شر", "الوسواس", "الخناس",
            "الذي", "يوسوس", "في", "صدور", "الناس",
            "من", "الجنة", "والناس"
        )
        val pct = runZeroLagPartialStreamTest("An-Nas (114)", toAyahWordStates(114, anNasAyahs), spokenPlain)
        assertEquals(100.0, pct, 0.001)
    }

    @Test
    fun alBaqarah_zeroLagReveal_withMuqattaatAndUthmaniSpellings() {
        val spokenPlain = listOf(
            "الف لام ميم",
            "ذلك", "الكتاب", "لا", "ريب", "فيه", "هدى", "للمتقين",
            "الذين", "يؤمنون", "بالغيب", "ويقيمون", "الصلاة", "ومما", "رزقناهم", "ينفقون",
            "والذين", "يؤمنون", "بما", "انزل", "اليك", "وما", "انزل", "من", "قبلك", "وبالآخرة", "هم", "يوقنون",
            "اولئك", "على", "هدى", "من", "ربهم", "واولئك", "هم", "المفلحون"
        )
        val pct = runZeroLagPartialStreamTest("Al-Baqarah (2:1-5)", toAyahWordStates(2, alBaqarahAyahs1To5), spokenPlain)
        assertEquals(100.0, pct, 0.001)
    }

    @Test
    fun surahQaf_zeroLagReveal_withSpokenMuqattaatQaf() {
        val spokenPlain = listOf(
            "قاف", "والقران", "المجيد",
            "بل", "عجبوا", "ان", "جاءهم", "منذر", "منهم", "فقال", "الكافرون", "هذا", "شيء", "عجيب",
            "اذا", "متنا", "وكنا", "ترابا", "ذلك", "رجع", "بعيد",
            "قد", "علمنا", "ما", "تنقص", "الارض", "منهم", "وعندنا", "كتاب", "حفيظ"
        )
        val pct = runZeroLagPartialStreamTest("Surah Qaf (50:1-4)", toAyahWordStates(50, qafAyahs1To4), spokenPlain)
        assertEquals(100.0, pct, 0.001)
    }

    @Test
    fun fuzzyMatcher_matchesAll19CanonicalUthmaniMappings() {
        val pairs = listOf(
            "صلوه" to "صلاة",
            "زكوه" to "زكاة",
            "حيوه" to "حياة",
            "ربوا" to "ربا",
            "مشكوه" to "مشكاة",
            "نجوه" to "نجاة",
            "غدوه" to "غداة",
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
            "قرءان" to "قرآن",
            "لاف" to "ايلاف"
        )
        pairs.forEach { (uthmani, standard) ->
            assertTrue(
                "Expected '$uthmani' to match '$standard'",
                ArabicFuzzyMatcher.isMatch(uthmani, standard)
            )
        }
        assertEquals("ق", ArabicFuzzyMatcher.firstLetterDisplay("قُلْ"))
        assertEquals("ا", ArabicFuzzyMatcher.firstLetterDisplay("ٱلْحَمْدُ"))
    }

    @Test
    fun tracker_autoRevealsShortWordsWithoutPenalty() {
        val tracker = RealTimeRecitationTracker(toWordStates(112, alIkhlasWords))
        // Skip short words "قُلْ" and "هُوَ" by saying "الله"
        val step = tracker.onPartialResult("الله")
        assertTrue(step.words[0].revealed)
        assertTrue(step.words[1].revealed)
        assertTrue(step.words[2].revealed)
        assertEquals(3, step.cursorIndex)
        assertFalse(step.hadSkipError)
        assertEquals(0, tracker.mistakesCount)
        assertTrue(step.missedEvents.isEmpty())
    }

    @Test
    fun tracker_logsMissedWordAndSilentHapticOnContentWordSkipAndSilence() {
        val tracker = RealTimeRecitationTracker(toWordStates(1, alFatihaWords))
        // Skip non-short word "ٱللَّهِ" (index 1) after "بِسْمِ" (index 0) by saying "بسم الرحمن"
        val skipStep = tracker.onPartialResult("بسم الرحمن")
        assertEquals(3, skipStep.cursorIndex)
        assertTrue(skipStep.hadSkipError)
        assertEquals(1, skipStep.missedEvents.size)
        assertEquals(alFatihaWords[1], skipStep.missedEvents.first().expectedWord)
        assertTrue(skipStep.words[1].hadMistake)

        val silence1 = tracker.onSilenceForgetfulness()
        val silence2 = tracker.onSilenceForgetfulness()
        assertNotNull(silence1)
        assertNull(silence2)
        assertEquals(alFatihaWords[3], silence1?.expectedWord)
    }

    @Test
    fun tracker_enforcesFiveWordWindow() {
        val tracker = RealTimeRecitationTracker(toWordStates(1, alFatihaWords))
        assertEquals(5, tracker.windowSize)
        // Word index 6 ("رب") is strictly outside the 5-word window [0, 1, 2, 3, 4]
        val step = tracker.onPartialResult("رب")
        assertEquals(0, step.cursorIndex)
        assertEquals(0, step.newlyRevealedCount)
        assertTrue(step.missedEvents.isEmpty())
    }

    @Test
    fun tracker_smartBacktrack_rewindsWithinCurrentAyahWithoutErrors() {
        val ayah2 = listOf("بل", "عجبوا", "ان", "جاءهم", "منذر", "منهم", "فقال", "الكافرون")
        val tracker = RealTimeRecitationTracker(toWordStates(50, ayah2, ayahNumber = 2))
        tracker.onPartialResult("بل عجبوا ان جاءهم")
        assertEquals(4, tracker.cursorIndex)
        assertEquals(0, tracker.mistakesCount)

        val bt = tracker.onPartialResult("بل عجبوا ان")
        assertTrue(bt.backtracked)
        assertEquals(3, bt.cursorIndex)
        assertEquals(0, tracker.mistakesCount)
        assertTrue(bt.missedEvents.isEmpty())
    }

    @Test
    fun fuzzyMatcher_convertsAllHurufMuqattaatAndChecks70PercentThreshold() {
        assertEquals("ق", ArabicFuzzyMatcher.normalize("قاف"))
        assertEquals("ص", ArabicFuzzyMatcher.normalize("صاد"))
        assertEquals("ن", ArabicFuzzyMatcher.normalize("نون"))
        assertEquals("طه", ArabicFuzzyMatcher.normalize("طاها"))
        assertEquals("طس", ArabicFuzzyMatcher.normalize("طاسين"))
        assertEquals("يس", ArabicFuzzyMatcher.normalize("ياسين"))
        assertEquals("حم", ArabicFuzzyMatcher.normalize("حاميم"))
        assertEquals("الم", ArabicFuzzyMatcher.normalize("الم"))
        assertEquals("المص", ArabicFuzzyMatcher.normalize("المص"))
        assertEquals("الر", ArabicFuzzyMatcher.normalize("الر"))
        assertEquals("المر", ArabicFuzzyMatcher.normalize("المر"))
        assertEquals("كهيعص", ArabicFuzzyMatcher.normalize("كهيعص"))
        assertEquals("طسم", ArabicFuzzyMatcher.normalize("طسم"))
        assertEquals("عسق", ArabicFuzzyMatcher.normalize("عسق"))

        assertEquals(listOf("الم"), ArabicFuzzyMatcher.normalizeSpokenTokens("الف لام ميم"))
        assertEquals(listOf("المص"), ArabicFuzzyMatcher.normalizeSpokenTokens("الف لام ميم صاد"))
        assertEquals(listOf("الر"), ArabicFuzzyMatcher.normalizeSpokenTokens("الف لام را"))
        assertEquals(listOf("المر"), ArabicFuzzyMatcher.normalizeSpokenTokens("الف لام ميم را"))
        assertEquals(listOf("كهيعص"), ArabicFuzzyMatcher.normalizeSpokenTokens("كاف ها يا عين صاد"))
        assertEquals(listOf("طسم"), ArabicFuzzyMatcher.normalizeSpokenTokens("طا سين ميم"))
        assertEquals(listOf("عسق"), ArabicFuzzyMatcher.normalizeSpokenTokens("عين سين قاف"))
        assertEquals(listOf("طه"), ArabicFuzzyMatcher.normalizeSpokenTokens("طا ها"))
        assertEquals(listOf("طس"), ArabicFuzzyMatcher.normalizeSpokenTokens("طا سين"))
        assertEquals(listOf("يس"), ArabicFuzzyMatcher.normalizeSpokenTokens("يا سين"))
        assertEquals(listOf("حم"), ArabicFuzzyMatcher.normalizeSpokenTokens("حا ميم"))

        assertEquals(0.70f, ArabicFuzzyMatcher.FUZZY_MATCH_THRESHOLD, 0.001f)
        assertTrue(ArabicFuzzyMatcher.isMatch("مَٰلِكِ", "مالك"))
        assertTrue(ArabicFuzzyMatcher.isMatch("قٓۚ", "قاف"))
        assertTrue(ArabicFuzzyMatcher.isMatch("صِرَٰطَ", "صراط"))
        assertTrue(ArabicFuzzyMatcher.isMatch("أَحَدٌ", "احد"))
        assertFalse(ArabicFuzzyMatcher.isMatch("ٱلْحَمْدُ", "السماء"))
    }

    @Test
    fun qalunMapper_isolatesAnNamlBasmallahAndConvertsCounts() {
        val anNaml2730 = listOf("إِنَّهُۥ", "مِن", "سُلَيْمَٰنَ", "وَإِنَّهُۥ", "بِسْمِ", "ٱللَّهِ", "ٱلرَّحْمَٰنِ", "ٱلرَّحِيمِ", "\u06dd٣٠")
        val isolated = QalunAyahMapper.isolateAnNamlBasmallah(27, 30, anNaml2730)
        assertNotNull(isolated)
        assertTrue(isolated!!.basmallahText.startsWith("بِسْمِ"))
        assertFalse(isolated.prefixText.contains("بِسْمِ"))
        assertTrue(QalunAyahMapper.isAnNamlEmbeddedBasmallah(27, 30))

        assertEquals(2, QalunAyahMapper.qalunToHafsAyahNumber(1, 1))
        assertEquals(7, QalunAyahMapper.qalunToHafsAyahNumber(1, 6))
        assertEquals(1, QalunAyahMapper.hafsToQalunAyahNumber(1, 2))
        assertEquals(2, QalunAyahMapper.qalunToHafsAyahNumber(2, 1))
        assertEquals(1, QalunAyahMapper.hafsToQalunAyahNumber(2, 2))
    }

    @Test
    fun catalog_restrictsRecitersRiwayatTafsirsContinuousLoopAndHttpsLinks() {
        assertEquals(listOf(Riwayah.HAFS_1421, Riwayah.QALUN_NAFI), Riwayah.entries)
        assertEquals(listOf("husary", "minshawi", "dukali"), QuranCatalogData.allReciters.map { it.id })
        assertTrue(QuranCatalogData.allReciters.none { it.everyAyahFolder.contains("alafasy", ignoreCase = true) })
        assertEquals(listOf("muyassar", "mukhtasar"), QuranCatalogData.tafsirBooks.map { it.id })
        assertTrue(QuranCatalogData.shamelaBooks.all { it.externalHttpsUrl.startsWith("https://") })
        assertEquals(-1, AudioRecitationPlayer.CONTINUOUS_REPEAT)
    }

    @Test
    fun wordMeaning_undocumentedHasNoReference() {
        val meaning = WordMeaning.undocumented("ٱلْعَٰلَمِينَ", "العالمين")
        assertEquals("لا يوجد معنى موثق", meaning.meaning)
        assertNull(meaning.source)
    }
}
