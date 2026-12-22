package com.example.data

import android.content.Context
import org.json.JSONObject

data class IndexedMutashabihaOccurrence(
    val ayahKey: String,
    val surah: Int,
    val ayah: Int,
    val surahName: String,
    val pageNumber: Int,
    val fromWord: Int,
    val toWord: Int,
    val excerptText: String
)

data class IndexedMutashabihaEntry(
    val phraseId: Int,
    val sourceAyahKey: String,
    val sourceSurah: Int,
    val sourceAyah: Int,
    val sourceSurahName: String,
    val sourcePage: Int,
    val sourceExcerpt: String,
    val occurrences: List<IndexedMutashabihaOccurrence>,
    val totalSurahs: Int,
    val totalAyahs: Int,
    val totalCount: Int,
    val referenceSource: String = MutashabihatRepository.REFERENCE_NAME
)

/**
 * Loads verbal similarities exclusively from the official bundled files:
 * - app/src/main/assets/phrases.json
 * - app/src/main/assets/phrase_verses.json
 * Joins each entry against digital-khatt-v2.db and digital-khatt-15-lines.db
 * so displayed excerpts and page/ayah numbers are 100% authentic and unaltered.
 */
class MutashabihatRepository(
    private val context: Context,
    private val dbHelper: AssetDatabaseHelper
) {
    companion object {
        const val FILE_PHRASES = "phrases.json"
        const val FILE_PHRASE_VERSES = "phrase_verses.json"
        const val REFERENCE_NAME = "فهرس المتشابهات اللفظية الموثّق"
    }

    private data class RawOccurrence(val ayahKey: String, val from: Int, val to: Int)
    private data class RawPhrase(
        val phraseId: Int,
        val surahs: Int,
        val ayahs: Int,
        val count: Int,
        val sourceKey: String,
        val sourceFrom: Int,
        val sourceTo: Int,
        val occurrences: List<RawOccurrence>
    )

    private val lock = Any()
    @Volatile
    private var loaded = false
    private var ayahToPhraseIds: Map<String, List<Int>> = emptyMap()
    private var phrasesById: Map<Int, RawPhrase> = emptyMap()
    private var surahToPhraseIds: Map<Int, Set<Int>> = emptyMap()

    fun ensureLoaded() {
        if (loaded) return
        synchronized(lock) {
            if (loaded) return
            val pvJsonStr = context.assets.open(FILE_PHRASE_VERSES).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val pvObj = JSONObject(pvJsonStr)
            val pvMap = mutableMapOf<String, List<Int>>()
            val sMap = mutableMapOf<Int, MutableSet<Int>>()
            val pvKeys = pvObj.keys()
            while (pvKeys.hasNext()) {
                val key = pvKeys.next()
                val arr = pvObj.optJSONArray(key) ?: continue
                val ids = (0 until arr.length()).map { arr.getInt(it) }
                if (ids.isNotEmpty()) {
                    pvMap[key] = ids
                    val surah = key.substringBefore(':').toIntOrNull()
                    if (surah != null) {
                        sMap.getOrPut(surah) { linkedSetOf() }.addAll(ids)
                    }
                }
            }

            val pJsonStr = context.assets.open(FILE_PHRASES).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val pObj = JSONObject(pJsonStr)
            val pMap = mutableMapOf<Int, RawPhrase>()
            val pKeys = pObj.keys()
            while (pKeys.hasNext()) {
                val idStr = pKeys.next()
                val id = idStr.toIntOrNull() ?: continue
                val obj = pObj.optJSONObject(idStr) ?: continue
                val srcObj = obj.optJSONObject("source") ?: continue
                val srcKey = srcObj.optString("key")
                val srcFrom = srcObj.optInt("from", 1)
                val srcTo = srcObj.optInt("to", srcFrom)
                val ayahObj = obj.optJSONObject("ayah")
                val occList = mutableListOf<RawOccurrence>()
                if (ayahObj != null) {
                    val aKeys = ayahObj.keys()
                    while (aKeys.hasNext()) {
                        val aKey = aKeys.next()
                        val ranges = ayahObj.optJSONArray(aKey) ?: continue
                        val firstRange = ranges.optJSONArray(0) ?: continue
                        val f = firstRange.optInt(0, 1)
                        val t = firstRange.optInt(1, f)
                        occList.add(RawOccurrence(aKey, f, t))
                        val occSurah = aKey.substringBefore(':').toIntOrNull()
                        if (occSurah != null) {
                            sMap.getOrPut(occSurah) { linkedSetOf() }.add(id)
                        }
                    }
                }
                pMap[id] = RawPhrase(
                    phraseId = id,
                    surahs = obj.optInt("surahs", 0),
                    ayahs = obj.optInt("ayahs", occList.size),
                    count = obj.optInt("count", occList.size),
                    sourceKey = srcKey,
                    sourceFrom = srcFrom,
                    sourceTo = srcTo,
                    occurrences = occList
                )
            }

            ayahToPhraseIds = pvMap
            phrasesById = pMap
            surahToPhraseIds = sMap
            loaded = true
        }
    }

    fun getTotalPhraseCount(): Int {
        ensureLoaded()
        return phrasesById.size
    }

    fun getAyahKeysWithMutashabihatOnPage(ayahs: List<AyahItem>): Set<String> {
        ensureLoaded()
        return ayahs.mapNotNull { a ->
            val key = "${a.surahNumber}:${a.ayahNumber}"
            if (ayahToPhraseIds.containsKey(key)) key else null
        }.toSet()
    }

    fun hasMutashabihat(surah: Int, ayah: Int): Boolean {
        ensureLoaded()
        return ayahToPhraseIds.containsKey("$surah:$ayah")
    }

    fun getEntriesForAyah(surah: Int, ayah: Int): List<IndexedMutashabihaEntry> {
        ensureLoaded()
        val ids = ayahToPhraseIds["$surah:$ayah"] ?: return emptyList()
        return ids.mapNotNull { resolvePhrase(it, excludeAyahKey = "$surah:$ayah", maxOccurrences = 20) }
    }

    fun getEntriesForSurah(surah: Int, limit: Int = 30): List<IndexedMutashabihaEntry> {
        ensureLoaded()
        val ids = surahToPhraseIds[surah] ?: return emptyList()
        return ids
            .mapNotNull { phrasesById[it] }
            .sortedByDescending { it.count }
            .take(limit)
            .mapNotNull { resolvePhrase(it.phraseId, excludeAyahKey = null, maxOccurrences = 12) }
    }

    fun getAllEntries(limit: Int = 60): List<IndexedMutashabihaEntry> {
        ensureLoaded()
        return phrasesById.values
            .sortedByDescending { it.count }
            .take(limit)
            .mapNotNull { resolvePhrase(it.phraseId, excludeAyahKey = null, maxOccurrences = 10) }
    }

    fun searchEntries(query: String, surahFilter: Int?, limit: Int = 40): List<IndexedMutashabihaEntry> {
        ensureLoaded()
        val candidates = if (surahFilter != null) {
            (surahToPhraseIds[surahFilter] ?: emptySet()).mapNotNull { phrasesById[it] }
        } else {
            phrasesById.values.toList()
        }
        val normQuery = com.example.audio.ArabicFuzzyMatcher.normalize(query)
        if (normQuery.isBlank()) {
            return candidates
                .sortedByDescending { it.count }
                .take(limit)
                .mapNotNull { resolvePhrase(it.phraseId, excludeAyahKey = null, maxOccurrences = 10) }
        }

        val results = mutableListOf<IndexedMutashabihaEntry>()
        for (raw in candidates.sortedByDescending { it.count }) {
            if (results.size >= limit) break
            val resolved = resolvePhrase(raw.phraseId, excludeAyahKey = null, maxOccurrences = 10) ?: continue
            val hit = com.example.audio.ArabicFuzzyMatcher.normalize(resolved.sourceExcerpt).contains(normQuery) ||
                com.example.audio.ArabicFuzzyMatcher.normalize(resolved.sourceSurahName).contains(normQuery) ||
                resolved.sourceAyahKey == query.trim() ||
                resolved.occurrences.any {
                    com.example.audio.ArabicFuzzyMatcher.normalize(it.surahName).contains(normQuery) ||
                        it.ayahKey == query.trim()
                }
            if (hit) results.add(resolved)
        }
        return results
    }

    private fun resolvePhrase(
        phraseId: Int,
        excludeAyahKey: String?,
        maxOccurrences: Int
    ): IndexedMutashabihaEntry? {
        val raw = phrasesById[phraseId] ?: return null
        val srcParts = raw.sourceKey.split(':')
        val srcSurah = srcParts.getOrNull(0)?.toIntOrNull() ?: return null
        val srcAyah = srcParts.getOrNull(1)?.toIntOrNull() ?: return null
        val srcPage = dbHelper.getPageForAyah(srcSurah, srcAyah) ?: return null
        val srcExcerpt = dbHelper.getAyahWordRangeText(srcSurah, srcAyah, raw.sourceFrom, raw.sourceTo)
        if (srcExcerpt.isBlank()) return null

        val resolvedOccurrences = raw.occurrences
            .filter { excludeAyahKey == null || it.ayahKey != excludeAyahKey }
            .sortedBy { occ ->
                val parts = occ.ayahKey.split(':')
                (parts.getOrNull(0)?.toIntOrNull() ?: 999) * 1000 + (parts.getOrNull(1)?.toIntOrNull() ?: 999)
            }
            .take(maxOccurrences)
            .mapNotNull { occ ->
                val parts = occ.ayahKey.split(':')
                val s = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
                val a = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                val pg = dbHelper.getPageForAyah(s, a) ?: return@mapNotNull null
                val excerpt = dbHelper.getAyahWordRangeText(s, a, occ.from, occ.to)
                if (excerpt.isBlank()) return@mapNotNull null
                IndexedMutashabihaOccurrence(
                    ayahKey = occ.ayahKey,
                    surah = s,
                    ayah = a,
                    surahName = QuranCatalogData.surahByNumber(s).nameArabic,
                    pageNumber = pg,
                    fromWord = occ.from,
                    toWord = occ.to,
                    excerptText = excerpt
                )
            }

        return IndexedMutashabihaEntry(
            phraseId = raw.phraseId,
            sourceAyahKey = raw.sourceKey,
            sourceSurah = srcSurah,
            sourceAyah = srcAyah,
            sourceSurahName = QuranCatalogData.surahByNumber(srcSurah).nameArabic,
            sourcePage = srcPage,
            sourceExcerpt = srcExcerpt,
            occurrences = resolvedOccurrences,
            totalSurahs = raw.surahs,
            totalAyahs = raw.ayahs,
            totalCount = raw.count
        )
    }
}
