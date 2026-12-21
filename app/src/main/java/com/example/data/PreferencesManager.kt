package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "wahy_tarteel_prefs")

data class UserPrefs(
    val darkMode: Boolean = false,
    val tajweedEnabled: Boolean = true,
    val riwayahId: String = Riwayah.HAFS_MADINAH.id,
    val reciterId: String = "husary",
    val fontScale: Float = 1.0f,
    val lastPage: Int = 1,
    val sttMode: SttEngineMode = SttEngineMode.LOCAL_ANDROID,
    val groqApiKey: String = "",
    val selectedTafsirId: String = "muyassar"
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val TAJWEED_ENABLED = booleanPreferencesKey("tajweed_enabled")
        val RIWAYAH_ID = stringPreferencesKey("riwayah_id")
        val RECITER_ID = stringPreferencesKey("reciter_id")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val LAST_PAGE = intPreferencesKey("last_page")
        val STT_MODE = stringPreferencesKey("stt_mode")
        val GROQ_API_KEY = stringPreferencesKey("groq_api_key")
        val SELECTED_TAFSIR_ID = stringPreferencesKey("selected_tafsir_id")
    }

    val userPrefs: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        val modeStr = prefs[Keys.STT_MODE] ?: SttEngineMode.LOCAL_ANDROID.name
        UserPrefs(
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            tajweedEnabled = prefs[Keys.TAJWEED_ENABLED] ?: true,
            riwayahId = prefs[Keys.RIWAYAH_ID] ?: Riwayah.HAFS_MADINAH.id,
            reciterId = prefs[Keys.RECITER_ID] ?: "husary",
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            lastPage = prefs[Keys.LAST_PAGE] ?: 1,
            sttMode = runCatching { SttEngineMode.valueOf(modeStr) }.getOrDefault(SttEngineMode.LOCAL_ANDROID),
            groqApiKey = prefs[Keys.GROQ_API_KEY].orEmpty(),
            selectedTafsirId = prefs[Keys.SELECTED_TAFSIR_ID] ?: "muyassar"
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setTajweedEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TAJWEED_ENABLED] = enabled }
    }

    suspend fun setRiwayah(riwayah: Riwayah) {
        context.dataStore.edit {
            it[Keys.RIWAYAH_ID] = riwayah.id
            it[Keys.RECITER_ID] = riwayah.defaultReciterId
        }
    }

    suspend fun setReciter(reciterId: String) {
        context.dataStore.edit { it[Keys.RECITER_ID] = reciterId }
    }

    suspend fun setFontScale(scale: Float) {
        context.dataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.8f, 1.5f) }
    }

    suspend fun setLastPage(page: Int) {
        context.dataStore.edit { it[Keys.LAST_PAGE] = page.coerceIn(1, 604) }
    }

    suspend fun setSttMode(mode: SttEngineMode) {
        context.dataStore.edit { it[Keys.STT_MODE] = mode.name }
    }

    suspend fun setGroqApiKey(key: String) {
        context.dataStore.edit { it[Keys.GROQ_API_KEY] = key.trim() }
    }

    suspend fun setSelectedTafsir(id: String) {
        context.dataStore.edit { it[Keys.SELECTED_TAFSIR_ID] = id }
    }
}
