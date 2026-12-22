package com.example.audio

import com.example.data.RecitationWordState

data class MissedWordEvent(
    val globalIndex: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val expectedWord: String,
    val spokenText: String,
    val errorType: String
)

data class RecitationStepUpdate(
    val words: List<RecitationWordState>,
    val cursorIndex: Int,
    val newlyRevealedCount: Int,
    val newlyConfirmedIndices: List<Int>,
    val missedEvents: List<MissedWordEvent>,
    val feedback: String,
    val completed: Boolean,
    val backtracked: Boolean = false
)

/**
 * Pure Kotlin real-time recitation matcher:
 * - Uses ArabicFuzzyMatcher (75% Levenshtein, diacritic/hamza normalization, Huruf Muqatta'at).
 * - 5-word lookahead window from current cursor ([cursorIndex, cursorIndex + 4]).
 * - Reveals a word when EITHER:
 *     (a) it matches across 2 consecutive partial results, OR
 *     (b) 2 consecutive words starting at cursorIndex match together inside the same partial
 *         (allowing swift reveal of short words like "قُل" and "هُوَ").
 * - Consumed-prefix tracking prevents cumulative ASR partials from re-matching confirmed tokens
 *   against future repeated words.
 * - Smart Backtrack: when the reciter repeats from the start (or earlier word) of the current ayah,
 *   the cursor smoothly rewinds within that ayah without logging false errors.
 */
class RealTimeRecitationTracker(
    initialWords: List<RecitationWordState>,
    val windowSize: Int = DEFAULT_WINDOW_SIZE,
    val requiredStablePartials: Int = DEFAULT_REQUIRED_STABLE_PARTIALS
) {
    companion object {
        const val DEFAULT_WINDOW_SIZE = 5
        const val DEFAULT_REQUIRED_STABLE_PARTIALS = 2
    }

    private val words: MutableList<RecitationWordState> = initialWords.toMutableList()
    var cursorIndex: Int = 0
        private set

    private val consecutiveHits = mutableMapOf<Int, Int>()
    private val matchedTokenOffset = mutableMapOf<Int, Int>()
    private val recordedForgetfulnessIndices = mutableSetOf<Int>()

    private var consumedPrefix: List<String> = emptyList()

    var correctFirstTryCount: Int = 0
        private set
    var mistakesCount: Int = 0
        private set

    fun currentWords(): List<RecitationWordState> = words.toList()

    private fun resolveUnconsumedTokens(spokenTokens: List<String>): Pair<Int, List<String>> {
        if (consumedPrefix.isEmpty()) {
            return 0 to spokenTokens
        }
        if (spokenTokens.size >= consumedPrefix.size) {
            val checkLen = consumedPrefix.size
            val tailWindow = minOf(checkLen, 4)
            var matches = 0
            for (k in (checkLen - tailWindow) until checkLen) {
                if (ArabicFuzzyMatcher.isMatch(consumedPrefix[k], spokenTokens[k])) {
                    matches++
                }
            }
            if (matches >= maxOf(1, (tailWindow + 1) / 2)) {
                return consumedPrefix.size to spokenTokens.drop(consumedPrefix.size)
            }
        }
        consumedPrefix = emptyList()
        return 0 to spokenTokens
    }

    private fun trySmartBacktrackInCurrentAyah(unconsumed: List<String>, rawPartial: String, spokenTokens: List<String>, prefixOffset: Int): RecitationStepUpdate? {
        if (cursorIndex <= 0 || cursorIndex >= words.size || unconsumed.size < 2) return null

        val currentAyah = words[cursorIndex].ayahNumber
        val currentSurah = words[cursorIndex].surahNumber
        val ayahStart = (cursorIndex - 1 downTo 0)
            .takeWhile { words[it].ayahNumber == currentAyah && words[it].surahNumber == currentSurah }
            .lastOrNull() ?: return null

        if (cursorIndex - ayahStart < 2) return null

        // Check if unconsumed tokens match >= 2 consecutive words starting from ayahStart (or earlier in current ayah)
        for (startIdx in ayahStart until cursorIndex) {
            if (startIdx + 1 >= cursorIndex) continue
            val firstMatches = ArabicFuzzyMatcher.isMatch(words[startIdx].word, unconsumed[0])
            val secondMatches = ArabicFuzzyMatcher.isMatch(words[startIdx + 1].word, unconsumed[1])
            if (firstMatches && secondMatches) {
                var matchedLen = 2
                while (startIdx + matchedLen < words.size &&
                    matchedLen < unconsumed.size &&
                    ArabicFuzzyMatcher.isMatch(words[startIdx + matchedLen].word, unconsumed[matchedLen])
                ) {
                    matchedLen++
                }
                val newCursor = (startIdx + matchedLen).coerceAtMost(words.size)
                for (k in startIdx until newCursor) {
                    words[k] = words[k].copy(revealed = true)
                }
                consecutiveHits.clear()
                matchedTokenOffset.clear()
                cursorIndex = newCursor
                val newConsumedLen = (prefixOffset + matchedLen).coerceAtMost(spokenTokens.size)
                consumedPrefix = spokenTokens.take(newConsumedLen)
                return RecitationStepUpdate(
                    words = currentWords(),
                    cursorIndex = cursorIndex,
                    newlyRevealedCount = 0,
                    newlyConfirmedIndices = emptyList(),
                    missedEvents = emptyList(),
                    feedback = "إعادة ذكية للآية",
                    completed = cursorIndex >= words.size,
                    backtracked = true
                )
            }
        }
        return null
    }

    fun onPartialResult(rawPartial: String): RecitationStepUpdate {
        val spokenTokens = ArabicFuzzyMatcher.normalizeSpokenTokens(rawPartial)

        if (spokenTokens.isEmpty() || cursorIndex >= words.size) {
            return RecitationStepUpdate(
                words = currentWords(),
                cursorIndex = cursorIndex,
                newlyRevealedCount = 0,
                newlyConfirmedIndices = emptyList(),
                missedEvents = emptyList(),
                feedback = "",
                completed = cursorIndex >= words.size
            )
        }

        val (prefixOffset, unconsumed) = resolveUnconsumedTokens(spokenTokens)
        if (unconsumed.isEmpty()) {
            return RecitationStepUpdate(
                words = currentWords(),
                cursorIndex = cursorIndex,
                newlyRevealedCount = 0,
                newlyConfirmedIndices = emptyList(),
                missedEvents = emptyList(),
                feedback = "",
                completed = cursorIndex >= words.size
            )
        }

        val windowEnd = minOf(words.size, cursorIndex + windowSize)
        val scanTokens = unconsumed.take(windowSize + 2)
        val matchedThisPartial = linkedMapOf<Int, Int>()

        // Sequential one-to-one alignment from start of unconsumed tokens onto [cursorIndex, windowEnd)
        var tokenPos = 0
        for (idx in cursorIndex until windowEnd) {
            val expected = words[idx].word
            var foundAt = -1
            for (t in tokenPos until scanTokens.size) {
                if (ArabicFuzzyMatcher.isMatch(expected, scanTokens[t])) {
                    foundAt = t
                    break
                }
            }
            if (foundAt != -1) {
                matchedThisPartial[idx] = foundAt + 1
                tokenPos = foundAt + 1
            }
        }

        // Smart Backtrack: if nothing in the forward 5-word window matched, check if reciter repeated current ayah
        if (matchedThisPartial.isEmpty()) {
            trySmartBacktrackInCurrentAyah(unconsumed, rawPartial, spokenTokens, prefixOffset)?.let { return it }
        }

        // Update consecutive stability counters strictly inside the current 5-word window
        val activeWindowIndices = (cursorIndex until windowEnd).toSet()
        consecutiveHits.keys.retainAll(activeWindowIndices)
        matchedTokenOffset.keys.retainAll(activeWindowIndices)

        for (idx in activeWindowIndices) {
            val endOffset = matchedThisPartial[idx]
            if (endOffset != null) {
                consecutiveHits[idx] = (consecutiveHits[idx] ?: 0) + 1
                matchedTokenOffset[idx] = endOffset
            } else {
                consecutiveHits[idx] = 0
                matchedTokenOffset.remove(idx)
            }
        }

        val confirmedIndices = mutableListOf<Int>()
        val missedEvents = mutableListOf<MissedWordEvent>()
        var newlyRevealed = 0
        var feedback = ""
        var consumeEndInScan = 0

        val cursorPairMatched = cursorIndex + 1 < windowEnd &&
            matchedThisPartial.containsKey(cursorIndex) &&
            matchedThisPartial.containsKey(cursorIndex + 1)

        if ((consecutiveHits[cursorIndex] ?: 0) >= requiredStablePartials || cursorPairMatched) {
            while (cursorIndex < windowEnd) {
                val isStable = (consecutiveHits[cursorIndex] ?: 0) >= requiredStablePartials
                val partOfConsecutivePair = cursorPairMatched &&
                    matchedThisPartial.containsKey(cursorIndex) &&
                    (cursorIndex == confirmedIndices.firstOrNull()?.plus(1) || confirmedIndices.isEmpty() ||
                        matchedThisPartial.containsKey(cursorIndex - 1))
                if (!isStable && !partOfConsecutivePair) break

                val w = words[cursorIndex]
                words[cursorIndex] = w.copy(revealed = true)
                confirmedIndices.add(cursorIndex)
                newlyRevealed++
                correctFirstTryCount++
                consumeEndInScan = maxOf(consumeEndInScan, matchedTokenOffset[cursorIndex] ?: 0)
                consecutiveHits.remove(cursorIndex)
                matchedTokenOffset.remove(cursorIndex)
                feedback = "مطابقة مؤكدة"
                cursorIndex++
            }
        } else {
            val stabilizedAhead = ((cursorIndex + 1) until windowEnd).firstOrNull { idx ->
                (consecutiveHits[idx] ?: 0) >= requiredStablePartials
            }
            if (stabilizedAhead != null) {
                for (skipIdx in cursorIndex until stabilizedAhead) {
                    val sw = words[skipIdx]
                    words[skipIdx] = sw.copy(revealed = true, hadMistake = true)
                    newlyRevealed++
                    mistakesCount++
                    consecutiveHits.remove(skipIdx)
                    matchedTokenOffset.remove(skipIdx)
                    missedEvents.add(
                        MissedWordEvent(
                            globalIndex = sw.globalIndex,
                            surahNumber = sw.surahNumber,
                            ayahNumber = sw.ayahNumber,
                            expectedWord = sw.word,
                            spokenText = rawPartial,
                            errorType = "تخطي / نسيان"
                        )
                    )
                }
                val hitWord = words[stabilizedAhead]
                words[stabilizedAhead] = hitWord.copy(revealed = true)
                confirmedIndices.add(stabilizedAhead)
                newlyRevealed++
                correctFirstTryCount++
                consumeEndInScan = maxOf(consumeEndInScan, matchedTokenOffset[stabilizedAhead] ?: 0)
                consecutiveHits.remove(stabilizedAhead)
                matchedTokenOffset.remove(stabilizedAhead)
                cursorIndex = stabilizedAhead + 1
                feedback = "تمت إعادة المزامنة"
            } else if (matchedThisPartial.isNotEmpty()) {
                feedback = "جارٍ التحقق..."
            }
        }

        if (consumeEndInScan > 0) {
            val newConsumedLen = (prefixOffset + consumeEndInScan).coerceAtMost(spokenTokens.size)
            consumedPrefix = spokenTokens.take(newConsumedLen)
        }

        return RecitationStepUpdate(
            words = currentWords(),
            cursorIndex = cursorIndex,
            newlyRevealedCount = newlyRevealed,
            newlyConfirmedIndices = confirmedIndices,
            missedEvents = missedEvents,
            feedback = feedback,
            completed = cursorIndex >= words.size
        )
    }

    fun onSilenceForgetfulness(): MissedWordEvent? {
        if (cursorIndex >= words.size) return null
        if (!recordedForgetfulnessIndices.add(cursorIndex)) return null
        val w = words[cursorIndex]
        if (!w.hadMistake) {
            words[cursorIndex] = w.copy(hadMistake = true)
            mistakesCount++
        }
        return MissedWordEvent(
            globalIndex = w.globalIndex,
            surahNumber = w.surahNumber,
            ayahNumber = w.ayahNumber,
            expectedWord = w.word,
            spokenText = "توقف",
            errorType = "توقف عند موضع نسيان"
        )
    }

    fun revealCurrentAsHint(): RecitationStepUpdate {
        if (cursorIndex >= words.size) {
            return RecitationStepUpdate(currentWords(), cursorIndex, 0, emptyList(), emptyList(), "", true)
        }
        val target = words[cursorIndex]
        words[cursorIndex] = target.copy(revealed = true, hinted = true)
        val missed = MissedWordEvent(
            globalIndex = target.globalIndex,
            surahNumber = target.surahNumber,
            ayahNumber = target.ayahNumber,
            expectedWord = target.word,
            spokenText = "تلميح",
            errorType = "تردد / تلميح"
        )
        consecutiveHits.remove(cursorIndex)
        matchedTokenOffset.remove(cursorIndex)
        cursorIndex++
        return RecitationStepUpdate(
            words = currentWords(),
            cursorIndex = cursorIndex,
            newlyRevealedCount = 1,
            newlyConfirmedIndices = listOf(target.globalIndex),
            missedEvents = listOf(missed),
            feedback = "تم إظهار التلميح",
            completed = cursorIndex >= words.size
        )
    }

    fun revealCurrentForSimulation(): RecitationStepUpdate {
        if (cursorIndex >= words.size) {
            return RecitationStepUpdate(currentWords(), cursorIndex, 0, emptyList(), emptyList(), "", true)
        }
        val wordText = words[cursorIndex].word
        onPartialResult(wordText)
        return onPartialResult(wordText)
    }
}
