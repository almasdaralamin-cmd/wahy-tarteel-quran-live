package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Strictly HTTPS-only URL builders and external browser launcher.
 * Disallows cleartext HTTP, WebView, javascript:, and file:// URIs.
 */
object SafeUrls {

    fun buildEveryAyahUrl(folder: String, surahNumber: Int, ayahNumber: Int, isQalun: Boolean = false): String {
        val mappedAyah = if (isQalun) {
            QalunAyahMapper.qalunToHafsAyahNumber(surahNumber, ayahNumber)
        } else {
            ayahNumber
        }
        val surahStr = surahNumber.coerceIn(1, 114).toString().padStart(3, '0')
        val ayahStr = mappedAyah.coerceAtLeast(1).toString().padStart(3, '0')
        return "https://everyayah.com/data/$folder/${surahStr}${ayahStr}.mp3"
    }

    fun isVerifiedHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase()
        val host = parsed.host
        return scheme == "https" && !host.isNullOrBlank() && !host.contains(" ")
    }

    fun openInExternalBrowser(context: Context, rawUrl: String): Boolean {
        if (!isVerifiedHttpsUrl(rawUrl)) return false
        val uri = Uri.parse(rawUrl.trim())
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
