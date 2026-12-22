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
    val backtracked: Boolean = false,
    val hadSkipError: Boolean = false
)

/**
 * Zero-Lag real-time recitation matcher:
 * - Uses ArabicFuzzyMatcher (70% Levenshtein + Uthmani/standard normalization + Huruf Muqatta'at).
 * - Immediately reveals the current word on the FIRST matching partial/final result (zero-lag).
 * - 5-word lookahead window: short words (<= 2 letters like "قُل", "هُوَ") skipped when the next
 *   word is spoken are auto-revealed cleanly without false mistakes.
 * - Longer skipped words mark a mistake, emit a missed event, and trigger a subtle haptic alert.
 * - Smart Backtrack: repeating 2+ consecutive words from earlier in the current ayah rewinds
 *   smoothly without logging any errors.
 */
class RealTimeRecitationTracker(
    initialWords: List<RecitationWordState>,
    val windowSize: Int = DEFAULT_WINDOW_SIZE,
    val requiredStablePartials: Int = DEFAULT_REQUIRED_STABLE_PARTIALS
) {
    companion object {
        const val DEFAULT_WINDOW_SIZE = 5
        const val DEFAULT_REQUIRED_STABLE_PARTIALS = 1 // Zero-Lag instant reveal
    }

    private val words: MutableList<RecitationWordState> = initialWords.toMutableList()
    var cursorIndex: Int = 0
        private set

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

    private fun trySmartBacktrackInCurrentAyah(
        unconsumed: List<String>,
        spokenTokens: List<String>,
        prefixOffset: Int
    ): RecitationStepUpdate? {
        if (cursorIndex <= 0 || cursorIndex >= words.size || unconsumed.size < 2) return null

        val currentAyah = words[cursorIndex].ayahNumber
        val currentSurah = words[cursorIndex].surahNumber
        val ayahStart = (cursorIndex - 1 downTo 0)
            .takeWhile { words[it].ayahNumber == currentAyah && words[it].surahNumber == currentSurah }
            .lastOrNull() ?: return null

        if (cursorIndex - ayahStart < 2) return null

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
        val matchedThisPartial = linkedMapOf<Int, Int>() // wordIdx -> token end offset (exclusive)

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

        // Smart Backtrack if nothing in the forward 5-word window matched
        if (matchedThisPartial.isEmpty()) {
            trySmartBacktrackInCurrentAyah(unconsumed, spokenTokens, prefixOffset)?.let { return it }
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

        val confirmedIndices = mutableListOf<Int>()
        val missedEvents = mutableListOf<MissedWordEvent>()
        var newlyRevealed = 0
        var feedback = ""
        var consumeEndInScan = 0
        var hadSkipError = false

        for ((matchIdx, tokenEnd) in matchedThisPartial) {
            if (matchIdx < cursorIndex) continue
            // Handle any skipped gap before matchIdx (short words auto-reveal silently;
            // non-short skipped words flag a mistake + emit a silent haptic alert).
            if (matchIdx > cursorIndex) {
                for (skipIdx in cursorIndex until matchIdx) {
                    val sw = words[skipIdx]
                    if (ArabicFuzzyMatcher.isShortWord(sw.word)) {
                        words[skipIdx] = sw.copy(revealed = true)
                        confirmedIndices.add(skipIdx)
                        newlyRevealed++
                        correctFirstTryCount++
                    } else {
                        words[skipIdx] = sw.copy(revealed = true, hadMistake = true)
                        newlyRevealed++
                        mistakesCount++
                        hadSkipError = true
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
                }
                cursorIndex = matchIdx
            }
            val mw = words[cursorIndex]
            words[cursorIndex] = mw.copy(revealed = true)
            confirmedIndices.add(cursorIndex)
            newlyRevealed++
            correctFirstTryCount++
            consumeEndInScan = maxOf(consumeEndInScan, tokenEnd)
            cursorIndex++
        }
        if (hadSkipError) {
            feedback = "تم تجاوز كلمة — أُضيفت إلى مراجعة أخطائي"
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
            completed = cursorIndex >= words.size,
            hadSkipError = hadSkipError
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
        cursorIndex++
        return RecitationStepUpdate(
            words = currentWords(),
            cursorIndex = cursorIndex,
            newlyRevealedCount = 1,
            newlyConfirmedIndices = listOf(target.globalIndex),
            missedEvents = listOf(missed),
            feedback = "",
            completed = cursorIndex >= words.size
        )
    }

    fun revealCurrentForSimulation(): RecitationStepUpdate {
        if (cursorIndex >= words.size) {
            return RecitationStepUpdate(currentWords(), cursorIndex, 0, emptyList(), emptyList(), "", true)
        }
        return onPartialResult(words[cursorIndex].word)
    }
}
