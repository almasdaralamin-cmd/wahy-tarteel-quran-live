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
    val tajweedEnabled: Boolean = false,
    val riwayahId: String = Riwayah.HAFS_1421.id,
    val reciterId: String = "husary",
    val fontScale: Float = 1.0f,
    val lastPage: Int = 1,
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
        val SELECTED_TAFSIR_ID = stringPreferencesKey("selected_tafsir_id")
    }

    val userPrefs: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        val rawRiwayah = prefs[Keys.RIWAYAH_ID] ?: Riwayah.HAFS_1421.id
        val safeRiwayah = Riwayah.entries.firstOrNull { it.id == rawRiwayah } ?: Riwayah.HAFS_1421
        val rawReciter = prefs[Keys.RECITER_ID] ?: safeRiwayah.defaultReciterId
        val safeReciter = QuranCatalogData.allReciters.firstOrNull { it.id == rawReciter }?.id
            ?: safeRiwayah.defaultReciterId
        val rawTafsir = prefs[Keys.SELECTED_TAFSIR_ID] ?: "muyassar"
        val safeTafsir = if (rawTafsir == "mukhtasar") "mukhtasar" else "muyassar"

        UserPrefs(
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            tajweedEnabled = prefs[Keys.TAJWEED_ENABLED] ?: false,
            riwayahId = safeRiwayah.id,
            reciterId = safeReciter,
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            lastPage = (prefs[Keys.LAST_PAGE] ?: 1).coerceIn(1, 604),
            selectedTafsirId = safeTafsir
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
        val safe = QuranCatalogData.allReciters.firstOrNull { it.id == reciterId }?.id ?: "husary"
        context.dataStore.edit { it[Keys.RECITER_ID] = safe }
    }

    suspend fun setFontScale(scale: Float) {
        context.dataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    }

    suspend fun setLastPage(page: Int) {
        context.dataStore.edit { it[Keys.LAST_PAGE] = page.coerceIn(1, 604) }
    }

    suspend fun setSelectedTafsir(id: String) {
        val safe = if (id == "mukhtasar") "mukhtasar" else "muyassar"
        context.dataStore.edit { it[Keys.SELECTED_TAFSIR_ID] = safe }
    }
}
