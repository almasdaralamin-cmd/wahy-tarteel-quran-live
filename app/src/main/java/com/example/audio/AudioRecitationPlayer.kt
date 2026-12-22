package com.example.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.data.AudioReciter
import com.example.data.Riwayah
import com.example.data.SafeUrls
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentSurah: Int = 0,
    val currentAyah: Int = 0,
    val repeatStartAyah: Int? = null,
    val repeatEndAyah: Int? = null,
    val repeatCount: Int = 1,
    val remainingRepeats: Int = 0,
    val reciterName: String = "",
    val errorMessage: String? = null
)

class AudioRecitationPlayer {
    private var mediaPlayer: MediaPlayer? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    companion object {
        const val CONTINUOUS_REPEAT = -1
    }

    private var activeReciter: AudioReciter? = null
    private var rangeStart: Int = 1
    private var rangeEnd: Int = 1
    private var repeatsRemaining: Int = 1
    private var isContinuousLoop: Boolean = false

    fun playAyah(
        surahNumber: Int,
        ayahNumber: Int,
        reciter: AudioReciter,
        repeatRangeStart: Int = ayahNumber,
        repeatRangeEnd: Int = ayahNumber,
        repeatCount: Int = 1
    ) {
        stop()
        activeReciter = reciter
        rangeStart = repeatRangeStart.coerceAtMost(repeatRangeEnd)
        rangeEnd = repeatRangeEnd.coerceAtLeast(repeatRangeStart)
        isContinuousLoop = repeatCount == CONTINUOUS_REPEAT
        repeatsRemaining = if (isContinuousLoop) CONTINUOUS_REPEAT else repeatCount.coerceAtLeast(1)

        _state.value = AudioPlaybackState(
            isPlaying = false,
            isBuffering = true,
            currentSurah = surahNumber,
            currentAyah = ayahNumber,
            repeatStartAyah = if (rangeStart != rangeEnd || repeatCount > 1 || isContinuousLoop) rangeStart else null,
            repeatEndAyah = if (rangeStart != rangeEnd || repeatCount > 1 || isContinuousLoop) rangeEnd else null,
            repeatCount = repeatCount,
            remainingRepeats = repeatsRemaining,
            reciterName = reciter.name,
            errorMessage = null
        )

        startStream(surahNumber, ayahNumber, reciter)
    }

    private fun startStream(surahNumber: Int, ayahNumber: Int, reciter: AudioReciter) {
        val isQalun = reciter.riwayah == Riwayah.QALUN_NAFI
        val url = SafeUrls.buildEveryAyahUrl(reciter.everyAyahFolder, surahNumber, ayahNumber, isQalun = isQalun)
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener { player ->
                    player.start()
                    _state.value = _state.value.copy(
                        isPlaying = true,
                        isBuffering = false,
                        currentSurah = surahNumber,
                        currentAyah = ayahNumber,
                        remainingRepeats = repeatsRemaining
                    )
                }
                setOnCompletionListener {
                    handleCompletion(surahNumber, ayahNumber, reciter)
                }
                setOnErrorListener { _, _, _ ->
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = "تعذر تشغيل التلاوة. تأكد من الاتصال بالإنترنت أو اختر قارئاً آخر."
                    )
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = "تعذر بدء تشغيل الصوت."
            )
        }
    }

    private fun handleCompletion(surahNumber: Int, completedAyah: Int, reciter: AudioReciter) {
        releasePlayerOnly()
        when {
            completedAyah < rangeEnd -> {
                startStream(surahNumber, completedAyah + 1, reciter)
            }
            isContinuousLoop -> {
                startStream(surahNumber, rangeStart, reciter)
            }
            repeatsRemaining > 1 -> {
                repeatsRemaining -= 1
                startStream(surahNumber, rangeStart, reciter)
            }
            else -> {
                _state.value = _state.value.copy(isPlaying = false, isBuffering = false, remainingRepeats = 0)
            }
        }
    }

    fun togglePause() {
        val mp = mediaPlayer ?: return
        if (mp.isPlaying) {
            mp.pause()
            _state.value = _state.value.copy(isPlaying = false)
        } else {
            mp.start()
            _state.value = _state.value.copy(isPlaying = true)
        }
    }

    fun stop() {
        releasePlayerOnly()
        _state.value = AudioPlaybackState()
    }

    private fun releasePlayerOnly() {
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }
}
