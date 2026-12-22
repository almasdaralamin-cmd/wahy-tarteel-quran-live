package com.example

import com.example.audio.ArabicFuzzyMatcher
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
 * 1. Arabic normalization (diacritics, decomposed NFD hamza, dagger alef, ayah markers).
 * 2. Complete Huruf Muqatta'at spoken-form conversion (single-token & multi-token).
 * 3. Flexible 75% Levenshtein matching.
 * 4. 5-word window, 2-consecutive-partial OR 2-consecutive-word confirmation, and Smart Backtrack.
 * 5. Full simulated partial-result timing tests for Al-Fatiha (1), Al-Ikhlas (112), and Surah Qaf (50)
 *    using exact unaltered word sequences from digital-khatt-v2.db.
 * 6. Qalun 'an Nafi' An-Naml 27:30 basmallah isolation & reverse ayah count conversion.
 * 7. Reciter/Riwayah/Tafsir filtering and undocumented word meaning contract.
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

    private fun runPartialStreamRevealTest(
        surahName: String,
        states: List<RecitationWordState>,
        spokenPlain: List<String>
    ): Double {
        val tracker = RealTimeRecitationTracker(states)
        var revealedOnTime = 0

        for (i in states.indices) {
            val cumulative = spokenPlain.take(i + 1).joinToString(" ")
            val firstStep = tracker.onPartialResult(cumulative)
            assertFalse(
                "$surahName word #$i (${states[i].word}) revealed prematurely on 1st partial",
                firstStep.words[i].revealed
            )
            val secondStep = tracker.onPartialResult(cumulative)
            if (secondStep.words[i].revealed && secondStep.cursorIndex == i + 1) {
                revealedOnTime++
            }
        }

        val percentage = (revealedOnTime.toDouble() / states.size.toDouble()) * 100.0
        println("[$surahName] Revealed on time: $revealedOnTime/${states.size} (${String.format("%.1f", percentage)}%) | mistakes=${tracker.mistakesCount}")
        assertEquals(0, tracker.mistakesCount)
        assertEquals(states.size, tracker.cursorIndex)
        return percentage
    }

    @Test
    fun alFatiha_partialResultStreaming_revealsOnTime() {
        val spokenPlain = listOf(
            "بسم", "الله", "الرحمن", "الرحيم",
            "الحمد", "لله", "رب", "العالمين",
            "الرحمن", "الرحيم",
            "مالك", "يوم", "الدين",
            "اياك", "نعبد", "واياك", "نستعين",
            "اهدنا", "الصراط", "المستقيم",
            "صراط", "الذين", "انعمت", "عليهم", "غير", "المغضوب", "عليهم", "ولا", "الضالين"
        )
        val pct = runPartialStreamRevealTest("Al-Fatiha (1)", toWordStates(1, alFatihaWords), spokenPlain)
        assertEquals(100.0, pct, 0.001)
    }

    @Test
    fun alIkhlas_partialResultStreaming_revealsOnTimeWithoutDoubleTrigger() {
        val spokenPlain = listOf(
            "قل", "هو", "الله", "احد",
            "الله", "الصمد",
            "لم", "يلد", "ولم", "يولد",
            "ولم", "يكن", "له", "كفوا", "احد"
        )
        val pct = runPartialStreamRevealTest("Al-Ikhlas (112)", toWordStates(112, alIkhlasWords), spokenPlain)
        assertEquals(100.0, pct, 0.001)
    }

    @Test
    fun alIkhlas_fastPairConfirmation_revealsShortWordsQulHuwa() {
        val tracker = RealTimeRecitationTracker(toWordStates(112, alIkhlasWords))
        // Even on a single partial containing 2 consecutive words "قل هو", both reveal cleanly
        val step = tracker.onPartialResult("قل هو")
        assertTrue(step.words[0].revealed)
        assertTrue(step.words[1].revealed)
        assertEquals(2, step.cursorIndex)
        assertEquals(0, tracker.mistakesCount)
    }

    @Test
    fun surahQaf_partialResultStreaming_withSpokenMuqattaatQaf() {
        val spokenPlain = listOf(
            "قاف", "والقران", "المجيد",
            "بل", "عجبوا", "ان", "جاءهم", "منذر", "منهم", "فقال", "الكافرون", "هذا", "شيء", "عجيب",
            "اذا", "متنا", "وكنا", "ترابا", "ذلك", "رجع", "بعيد",
            "قد", "علمنا", "ما", "تنقص", "الارض", "منهم", "وعندنا", "كتاب", "حفيظ"
        )
        val pct = runPartialStreamRevealTest("Surah Qaf (50:1-4)", toAyahWordStates(50, qafAyahs1To4), spokenPlain)
        assertEquals(100.0, pct, 0.001)
    }

    @Test
    fun tracker_enforcesFiveWordWindow() {
        val tracker = RealTimeRecitationTracker(toWordStates(1, alFatihaWords))
        assertEquals(5, tracker.windowSize)
        // Word index 6 ("رب") is strictly outside the 5-word window [0, 1, 2, 3, 4]
        tracker.onPartialResult("رب")
        val step = tracker.onPartialResult("رب")
        assertEquals(0, step.cursorIndex)
        assertEquals(0, step.newlyRevealedCount)
        assertTrue(step.missedEvents.isEmpty())
    }

    @Test
    fun tracker_smartBacktrack_rewindsWithinCurrentAyahWithoutErrors() {
        val ayah2 = listOf("بل", "عجبوا", "ان", "جاءهم", "منذر", "منهم", "فقال", "الكافرون")
        val tracker = RealTimeRecitationTracker(toWordStates(50, ayah2, ayahNumber = 2))
        // Advance to word index 4 ("منذر")
        tracker.onPartialResult("بل عجبوا ان جاءهم")
        assertEquals(4, tracker.cursorIndex)
        assertEquals(0, tracker.mistakesCount)

        // Reciter restarts ayah 2 from beginning ("بل عجبوا ان")
        val bt = tracker.onPartialResult("بل عجبوا ان")
        assertTrue(bt.backtracked)
        assertEquals(3, bt.cursorIndex)
        assertEquals(0, tracker.mistakesCount)
        assertTrue(bt.missedEvents.isEmpty())
    }

    @Test
    fun tracker_logsMissedWordOnSkipInsideWindowAndOnSilence() {
        val tracker = RealTimeRecitationTracker(toWordStates(112, alIkhlasWords))
        tracker.onPartialResult("هو")
        val skipStep = tracker.onPartialResult("هو")
        assertEquals(2, skipStep.cursorIndex)
        assertEquals(1, skipStep.missedEvents.size)
        assertEquals(alIkhlasWords[0], skipStep.missedEvents.first().expectedWord)
        assertTrue(skipStep.words[0].hadMistake)

        val silence1 = tracker.onSilenceForgetfulness()
        val silence2 = tracker.onSilenceForgetfulness()
        assertNotNull(silence1)
        assertNull(silence2)
        assertEquals(alIkhlasWords[2], silence1?.expectedWord)
    }

    @Test
    fun fuzzyMatcher_convertsAllHurufMuqattaatAndChecks75PercentThreshold() {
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

        // Multi-token spoken collapse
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

        // 75% Levenshtein threshold check
        assertEquals(0.75f, ArabicFuzzyMatcher.FUZZY_MATCH_THRESHOLD, 0.001f)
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
    fun catalog_restrictsRecitersRiwayatTafsirsAndHttpsLinks() {
        assertEquals(listOf(Riwayah.HAFS_1421, Riwayah.QALUN_NAFI), Riwayah.entries)
        assertEquals(listOf("husary", "minshawi", "dukali"), QuranCatalogData.allReciters.map { it.id })
        assertTrue(QuranCatalogData.allReciters.none { it.everyAyahFolder.contains("alafasy", ignoreCase = true) })
        assertEquals(listOf("muyassar", "mukhtasar"), QuranCatalogData.tafsirBooks.map { it.id })
        assertTrue(QuranCatalogData.shamelaBooks.all { it.externalHttpsUrl.startsWith("https://") })
    }

    @Test
    fun wordMeaning_undocumentedHasNoReference() {
        val meaning = WordMeaning.undocumented("ٱلْعَٰلَمِينَ", "العالمين")
        assertEquals("لا يوجد معنى موثق", meaning.meaning)
        assertNull(meaning.source)
    }
}
