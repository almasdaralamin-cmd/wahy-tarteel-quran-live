package com.example.audio

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SpeechEngineState(
    val isListening: Boolean = false,
    val isAvailable: Boolean = true,
    val isOfflinePreferred: Boolean = true,
    val modeLabel: String = "الاستماع الصوتي المحلي",
    val errorMessage: String? = null
)

/**
 * Local-only Arabic speech recognition engine using Android's built-in SpeechRecognizer
 * with EXTRA_PARTIAL_RESULTS, onPartialResults streaming, automatic EXTRA_PREFER_OFFLINE
 * based on NET_CAPABILITY_VALIDATED, continuous auto-restart on silence, and forgetfulness callbacks.
 */
class SpeechRecitationEngine(private val context: Context) {
    private var recognizer: SpeechRecognizer? = null
    private var keepRestarting: Boolean = false
    private var onRecognizedWords: ((text: String, isFinal: Boolean) -> Unit)? = null
    private var onSilenceDetected: (() -> Unit)? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val restartRunnable = Runnable {
        if (keepRestarting) {
            launchRecognizerIntent()
        }
    }

    private val _state = MutableStateFlow(
        SpeechEngineState(
            isAvailable = SpeechRecognizer.isRecognitionAvailable(context),
            isOfflinePreferred = !hasValidatedInternet()
        )
    )
    val state: StateFlow<SpeechEngineState> = _state.asStateFlow()

    private fun hasValidatedInternet(): Boolean {
        return runCatching {
            val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
            val activeNetwork = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(false)
    }

    fun startListening(
        continuous: Boolean,
        onWords: (text: String, isFinal: Boolean) -> Unit,
        onSilence: (() -> Unit)? = null
    ) {
        keepRestarting = continuous
        onRecognizedWords = onWords
        onSilenceDetected = onSilence

        _state.value = _state.value.copy(errorMessage = null)

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = _state.value.copy(
                isAvailable = false,
                isListening = false,
                errorMessage = "خدمة التعرف الصوتي غير متوفرة على هذا الجهاز حالياً."
            )
            return
        }

        mainHandler.post {
            if (recognizer == null) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(createListener())
                }
            }
            launchRecognizerIntent()
        }
    }

    private fun launchRecognizerIntent() {
        mainHandler.removeCallbacks(restartRunnable)
        val preferOffline = !hasValidatedInternet()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
        }
        _state.value = _state.value.copy(
            isListening = true,
            isOfflinePreferred = preferOffline,
            modeLabel = if (preferOffline) "الاستماع الصوتي (دون إنترنت)" else "الاستماع الصوتي الذكي",
            errorMessage = null
        )
        runCatching {
            recognizer?.startListening(intent)
        }.onFailure {
            _state.value = _state.value.copy(
                isListening = false,
                errorMessage = "تعذر تشغيل الميكروفون. يرجى المحاولة مرة أخرى."
            )
            keepRestarting = false
        }
    }

    private fun scheduleRestart(delayMs: Long = 200L) {
        if (!keepRestarting) return
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.postDelayed(restartRunnable, delayMs)
    }

    private fun createListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = _state.value.copy(isListening = true, errorMessage = null)
        }

        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            if (!keepRestarting) {
                _state.value = _state.value.copy(isListening = false)
            }
        }

        override fun onError(error: Int) {
            if (error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT || error == SpeechRecognizer.ERROR_NO_MATCH) {
                onSilenceDetected?.invoke()
            }
            if (keepRestarting && (
                    error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                        error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                    )
            ) {
                val delay = if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 420L else 200L
                scheduleRestart(delay)
                return
            }

            val msg = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "تعذر التقاط الصوت من الميكروفون."
                SpeechRecognizer.ERROR_NO_MATCH -> "لم يُسمع صوت واضح، حاول القراءة بصوت أوضح."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "انتهت مهلة الانتظار الصوتية."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يرجى السماح بصلاحية الميكروفون لتفعيل التسميع الصوتي."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "تعذر الاتصال بخدمة الصوت، تأكد من تنزيل حزمة اللغة العربية."
                else -> "حدث خلل مؤقت في الاستماع الصوتي."
            }
            keepRestarting = false
            _state.value = _state.value.copy(isListening = false, errorMessage = msg)
        }

        override fun onResults(results: Bundle?) {
            val best = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            if (best.isNotBlank()) {
                onRecognizedWords?.invoke(best, true)
            } else {
                onSilenceDetected?.invoke()
            }
            if (keepRestarting) {
                scheduleRestart(180L)
            } else {
                _state.value = _state.value.copy(isListening = false)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val best = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            if (best.isNotBlank()) {
                onRecognizedWords?.invoke(best, false)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    fun stopListening() {
        keepRestarting = false
        mainHandler.removeCallbacks(restartRunnable)
        _state.value = _state.value.copy(isListening = false)
        mainHandler.post {
            runCatching { recognizer?.stopListening() }
        }
    }

    fun destroy() {
        keepRestarting = false
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.post {
            runCatching { recognizer?.destroy() }
            recognizer = null
        }
    }
}
