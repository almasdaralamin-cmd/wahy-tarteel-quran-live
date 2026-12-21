package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SpeechEngineState(
    val isListening: Boolean = false,
    val isAvailable: Boolean = true,
    val partialText: String = "",
    val finalText: String = "",
    val activeMode: ProxyConfig.EngineMode = ProxyConfig.resolveEngineMode(),
    val errorMessage: String? = null
)

/**
 * Hybrid automatic Arabic speech recognition engine:
 * 1) Default (when ProxyConfig.RECITATION_ENDPOINT is blank): uses Android's built-in
 *    SpeechRecognizer (ar-SA) with a continuous listening loop forwarding partial and final
 *    results live into ArabicFuzzyMatcher — zero API keys or manual setup required.
 * 2) When ProxyConfig.RECITATION_ENDPOINT is configured: routes automatically through it.
 */
class SpeechRecitationEngine(private val context: Context) {
    private var recognizer: SpeechRecognizer? = null
    private var keepRestarting: Boolean = false
    private var activePreferOffline: Boolean = true
    private var onRecognizedWords: ((String, Boolean) -> Unit)? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val restartRunnable = Runnable {
        if (keepRestarting) {
            launchRecognizerIntent(activePreferOffline)
        }
    }

    private val _state = MutableStateFlow(
        SpeechEngineState(
            isAvailable = SpeechRecognizer.isRecognitionAvailable(context),
            activeMode = ProxyConfig.resolveEngineMode()
        )
    )
    val state: StateFlow<SpeechEngineState> = _state.asStateFlow()

    fun startListening(
        continuous: Boolean,
        preferOffline: Boolean = true,
        onWords: (text: String, isFinal: Boolean) -> Unit
    ) {
        val mode = ProxyConfig.resolveEngineMode()
        keepRestarting = continuous
        activePreferOffline = preferOffline
        onRecognizedWords = onWords

        _state.value = _state.value.copy(activeMode = mode, errorMessage = null)

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = _state.value.copy(
                isAvailable = false,
                isListening = false,
                errorMessage = "خدمة التعرف الصوتي غير متوفرة على هذا الجهاز. يمكنك استخدام زر «نطق الكلمة التالية (محاكاة)» للمعاينة."
            )
            return
        }

        mainHandler.post {
            if (recognizer == null) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(createListener())
                }
            }
            launchRecognizerIntent(preferOffline)
        }
    }

    private fun launchRecognizerIntent(preferOffline: Boolean) {
        mainHandler.removeCallbacks(restartRunnable)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            if (preferOffline) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
        _state.value = _state.value.copy(isListening = true, errorMessage = null)
        runCatching {
            recognizer?.startListening(intent)
        }.onFailure { err ->
            _state.value = _state.value.copy(
                isListening = false,
                errorMessage = "تعذر تشغيل الميكروفون تلقائياً: ${err.localizedMessage ?: "خطأ غير معروف"}"
            )
            keepRestarting = false
        }
    }

    private fun scheduleRestart(delayMs: Long = 220L) {
        if (!keepRestarting) return
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.postDelayed(restartRunnable, delayMs)
    }

    private fun dispatchRecognizedText(rawText: String, isFinal: Boolean) {
        if (ProxyConfig.isUsingLocalRecognizer()) {
            onRecognizedWords?.invoke(rawText, isFinal)
        } else {
            // Optional remote proxy forwarding off the main thread when ProxyConfig.RECITATION_ENDPOINT is set
            Thread {
                val normalizedText = forwardToProxyIfConfigured(rawText)
                mainHandler.post { onRecognizedWords?.invoke(normalizedText, isFinal) }
            }.start()
        }
    }

    private fun forwardToProxyIfConfigured(transcript: String): String {
        val endpoint = ProxyConfig.RECITATION_ENDPOINT.trim()
        if (endpoint.isEmpty()) return transcript
        return runCatching {
            val payload = JSONObject().put("text", transcript).put("language", "ar-SA").toString()
            val req = Request.Builder()
                .url(endpoint)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return transcript
                val body = resp.body?.string().orEmpty()
                JSONObject(body).optString("text").ifBlank { transcript }
            }
        }.getOrDefault(transcript)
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
            // Seamless restart on normal silence/no-match/busy in continuous recitation mode
            if (keepRestarting && (
                    error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                        error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                    )
            ) {
                val delay = if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 450L else 220L
                scheduleRestart(delay)
                return
            }

            val msg = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "تعذر التقاط الصوت من الميكروفون."
                SpeechRecognizer.ERROR_NO_MATCH -> "لم يُسمع صوت واضح، حاول القراءة بصوت أوضح."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "انتهت مهلة الانتظار الصوتية."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يرجى السماح بصلاحية الميكروفون لتفعيل التسميع الصوتي."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "تأكد من الاتصال أو فعّل حزمة اللغة العربية دون إنترنت."
                else -> "حدث خلل مؤقت في محرك الصوت ($error)."
            }
            keepRestarting = false
            _state.value = _state.value.copy(isListening = false, errorMessage = msg)
        }

        override fun onResults(results: Bundle?) {
            val best = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            if (best.isNotBlank()) {
                _state.value = _state.value.copy(finalText = best, partialText = best)
                dispatchRecognizedText(best, true)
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
                _state.value = _state.value.copy(partialText = best)
                dispatchRecognizedText(best, false)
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
