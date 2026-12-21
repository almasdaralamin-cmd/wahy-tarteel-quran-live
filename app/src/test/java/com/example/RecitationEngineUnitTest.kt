package com.example

import com.example.audio.ArabicFuzzyMatcher
import com.example.audio.ProxyConfig
import com.example.data.QuranContentData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying automatic zero-config recitation engine selection,
 * Arabic fuzzy matching (Levenshtein + normalization), and scholarly data integrity.
 */
class RecitationEngineUnitTest {

    @Test
    fun proxyConfig_defaultsToLocalAndroidSpeechRecognizer() {
        assertEquals("", ProxyConfig.RECITATION_ENDPOINT)
        assertEquals(
            ProxyConfig.EngineMode.LOCAL_SPEECH_RECOGNIZER,
            ProxyConfig.resolveEngineMode()
        )
        assertTrue(ProxyConfig.isUsingLocalRecognizer())
    }

    @Test
    fun proxyConfig_whitespaceEndpointUsesLocalRecognizer() {
        assertEquals(
            ProxyConfig.EngineMode.LOCAL_SPEECH_RECOGNIZER,
            ProxyConfig.resolveEngineMode("   ")
        )
        assertTrue(ProxyConfig.isUsingLocalRecognizer("   "))
    }

    @Test
    fun proxyConfig_nonBlankEndpointSwitchesToRemoteProxy() {
        val url = "https://proxy.example.com/recite"
        assertEquals(
            ProxyConfig.EngineMode.REMOTE_PROXY,
            ProxyConfig.resolveEngineMode(url)
        )
        assertFalse(ProxyConfig.isUsingLocalRecognizer(url))
    }

    @Test
    fun fuzzyMatcher_normalizesDiacriticsAndLetterVariants() {
        assertEquals("بسم", ArabicFuzzyMatcher.normalize("بِسْمِ"))
        assertEquals("الرحمن", ArabicFuzzyMatcher.normalize("ٱلرَّحْمَٰنِ"))
        assertEquals("ايمان", ArabicFuzzyMatcher.normalize("إِيمَانٌ"))
        assertEquals("الصلاه", ArabicFuzzyMatcher.normalize("الصَّلَاةَ"))
        assertEquals("هدي", ArabicFuzzyMatcher.normalize("هُدًى"))
    }

    @Test
    fun fuzzyMatcher_splitsWordsAndIgnoresPauseMarks() {
        val words = ArabicFuzzyMatcher.splitWords("ذَٰلِكَ الْكِتَابُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ")
        assertEquals(7, words.size)
        assertFalse(words.contains("ۛ"))
    }

    @Test
    fun fuzzyMatcher_matchesExactAndCloseArabicWords() {
        assertTrue(ArabicFuzzyMatcher.isMatch("الرَّحْمَٰنِ", "الرحمن"))
        assertTrue(ArabicFuzzyMatcher.isMatch("الْعَالَمِينَ", "العالمين"))
        assertTrue(ArabicFuzzyMatcher.isMatch("نَسْتَعِينُ", "نستعين"))
        assertTrue(ArabicFuzzyMatcher.isMatch("الْمُسْتَقِيمَ", "المستقيم"))
        assertFalse(ArabicFuzzyMatcher.isMatch("الْحَمْدُ", "السماء"))
        assertFalse(ArabicFuzzyMatcher.isMatch("لَا", "مَا"))
    }

    @Test
    fun fuzzyMatcher_levenshteinAndSimilarityWorkCorrectly() {
        assertEquals(0, ArabicFuzzyMatcher.levenshtein("الله", "الله"))
        assertEquals(1, ArabicFuzzyMatcher.levenshtein("ملك", "مالك"))
        assertTrue(ArabicFuzzyMatcher.similarity("مَالِكِ", "ملك") >= 0.7f)
        assertEquals(0f, ArabicFuzzyMatcher.similarity("", "بسم"), 0.001f)
    }

    @Test
    fun scholarlyCards_haveDocumentedReferences() {
        val mindMap = QuranContentData.getMindMap(1)
        assertTrue(mindMap.referenceSource.isNotBlank())

        val fatihaMutashabihat = QuranContentData.findMutashabihatForSurah(1)
        assertTrue(fatihaMutashabihat.isNotEmpty())
        assertTrue(fatihaMutashabihat.all { it.referenceSource.isNotBlank() })

        val allMutashabihat = QuranContentData.mutashabihatEntries
        assertTrue(allMutashabihat.all { it.referenceSource.isNotBlank() })
    }
}
