package com.example.audio

/**
 * Automatic hybrid recitation engine selector.
 *
 * When [RECITATION_ENDPOINT] is blank (default), the app automatically uses
 * Android's built-in on-device/system SpeechRecognizer (ar-SA) with zero setup
 * and no API keys required. If a proxy URL is configured later, the app switches
 * automatically to the remote proxy endpoint.
 */
object ProxyConfig {
    const val RECITATION_ENDPOINT: String = ""

    enum class EngineMode(val labelAr: String) {
        LOCAL_SPEECH_RECOGNIZER("التعرف الصوتي المدمج (ar-SA) • تلقائي دون مفاتيح"),
        REMOTE_PROXY("خادم التسميع الوسيط (Proxy Endpoint)")
    }

    fun resolveEngineMode(endpoint: String = RECITATION_ENDPOINT): EngineMode {
        return if (endpoint.isBlank()) EngineMode.LOCAL_SPEECH_RECOGNIZER else EngineMode.REMOTE_PROXY
    }

    fun isUsingLocalRecognizer(endpoint: String = RECITATION_ENDPOINT): Boolean {
        return resolveEngineMode(endpoint) == EngineMode.LOCAL_SPEECH_RECOGNIZER
    }
}
