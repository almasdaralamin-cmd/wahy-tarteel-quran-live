package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class QuranRepository(private val db: AppDatabase) {

    val bookmarks: Flow<List<BookmarkEntity>> = db.bookmarkDao().getAll()
    val reflections: Flow<List<ReflectionEntity>> = db.reflectionDao().getAll()
    val recitationErrors: Flow<List<RecitationErrorEntity>> = db.recitationErrorDao().getAll()
    val wirdGoals: Flow<List<WirdGoalEntity>> = db.wirdDao().getGoals()
    val dailyStats: Flow<List<DailyStatEntity>> = db.wirdDao().getDailyStats()
    val downloadedItems: Flow<List<DownloadedItemEntity>> = db.cacheDao().getDownloadedItems()

    suspend fun ensureInitialData() = withContext(Dispatchers.IO) {
        // Seed initial default wird goals if missing
        val defaultNew = WirdGoalEntity(
            goalType = "new_hifz",
            title = "ورد الحفظ الجديد",
            targetPages = 1,
            completedPages = 0,
            targetSurahRange = "سورة الملك (١ - ١٠)"
        )
        val defaultReview = WirdGoalEntity(
            goalType = "review",
            title = "ورد المراجعة اليومية",
            targetPages = 4,
            completedPages = 2,
            targetSurahRange = "جزء عمّ (صفحة ٦٠١ - ٦٠٤)"
        )
        db.wirdDao().upsertGoal(defaultNew)
        db.wirdDao().upsertGoal(defaultReview)

        // Seed 7-day rolling chart structure with today ready to update live
        val dayLabels = listOf("السبت", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة")
        val cal = Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        for (i in 6 downTo 0) {
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -i) }
            val key = sdf.format(c.time)
            val labelIdx = (c.get(Calendar.DAY_OF_WEEK) % 7)
            val samplePages = if (i == 0) 2 else listOf(1, 3, 2, 4, 2, 3)[i % 6]
            val sampleCorrect = if (i == 0) 46 else 40 + (i * 4)
            val sampleMistakes = if (i == 0) 2 else (i % 3) + 1
            db.wirdDao().upsertStat(
                DailyStatEntity(
                    dayKey = key,
                    labelAr = dayLabels[labelIdx],
                    pagesCompleted = samplePages,
                    correctFirstTry = sampleCorrect,
                    mistakesCount = sampleMistakes,
                    hintsCount = if (i % 2 == 0) 1 else 0
                )
            )
        }
    }

    /**
     * Offline-First page loader:
     * 1) Checks Room JSON cache first
     * 2) Falls back to bundled offline pages
     * 3) Fetches live from Quran.com API v4 and caches into Room for future offline reading
     */
    suspend fun loadPage(pageNumber: Int, riwayah: Riwayah): PageLoadState = withContext(Dispatchers.IO) {
        val safePage = pageNumber.coerceIn(1, 604)

        // 1. Check Room cache
        db.cacheDao().getCachedPage(safePage, riwayah.id)?.let { cached ->
            val parsed = decodeAyahsJson(cached.jsonContent)
            if (parsed.isNotEmpty()) {
                return@withContext PageLoadState.Success(parsed, isFromCache = true)
            }
        }

        // 2. Check bundled offline pages (instant 0ms offline opening)
        val bundled = QuranContentData.offlinePages[safePage]
        if (bundled != null && bundled.isNotEmpty()) {
            return@withContext PageLoadState.Success(bundled, isFromCache = true)
        }

        // 3. Fetch live from Quran.com API v4 & persist to Room
        try {
            val response = QuranNetworkClient.apiService.getVersesByPage(safePage)
            val mapped = response.verses.mapNotNull { v ->
                val parts = v.verseKey.split(":")
                val surah = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
                val ayah = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                val text = v.textUthmani ?: return@mapNotNull null
                AyahItem(
                    surahNumber = surah,
                    ayahNumber = ayah,
                    textUthmani = text,
                    pageNumber = v.pageNumber,
                    juzNumber = v.juzNumber,
                    hizbNumber = v.hizbNumber,
                    tajweedHtml = v.textUthmaniTajweed
                )
            }
            if (mapped.isNotEmpty()) {
                db.cacheDao().saveCachedPage(
                    CachedPageEntity(
                        pageNumber = safePage,
                        riwayahId = riwayah.id,
                        jsonContent = encodeAyahsJson(mapped)
                    )
                )
                return@withContext PageLoadState.Success(mapped, isFromCache = false)
            }
        } catch (_: Exception) {
            // Fall back to informative offline notice when unreachable
        }

        val info = QuranCatalogData.surahForPage(safePage)
        PageLoadState.Error("هذه الصفحة (سورة ${info.nameArabic} - ص ${safePage.toEasternArabicDigits()}) غير محملة محلياً حالياً. اتصل بالإنترنت لتحميلها وتخزينها دون إنترنت، أو تصفح الصفحات المتوفرة محلياً: ١، ٢، ٤٢، ٥٦٢، ٦٠١-٦٠٤.")
    }

    suspend fun loadTafsir(tafsirBook: TafsirBook, surah: Int, ayah: Int): String = withContext(Dispatchers.IO) {
        // 1. Check Room cache
        db.cacheDao().getCachedTafsir(tafsirBook.id, surah, ayah)?.let {
            return@withContext it.text
        }
        // 2. Check bundled offline tafsir
        QuranContentData.offlineTafsir["${tafsirBook.id}:$surah:$ayah"]?.let {
            return@withContext it
        }
        QuranContentData.offlineTafsir["muyassar:$surah:$ayah"]?.let {
            return@withContext "$it\n\n(معروض من التفسير الميسر المحلي — يمكن تحميل كامل «${tafsirBook.title}» من قسم المكتبة)"
        }
        // 3. Try live Quran.com API v4 tafsir fetch and cache into Room
        try {
            val response = QuranNetworkClient.apiService.getTafsirByAyah(tafsirBook.apiTafsirId, "$surah:$ayah")
            val raw = response.tafsir?.text.orEmpty()
                .replace(Regex("<[^>]+>"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (raw.isNotBlank()) {
                db.cacheDao().saveCachedTafsir(
                    CachedTafsirEntity(tafsirBook.id, surah, ayah, raw)
                )
                return@withContext raw
            }
        } catch (_: Exception) {
            // Offline fallback below
        }
        "لم يتم تحميل تفسير هذه الآية محلياً بعد. اتصل بالإنترنت أو حمّل «${tafsirBook.title}» من المكتبة."
    }

    suspend fun saveLastRead(surahNumber: Int, ayahNumber: Int, pageNumber: Int) = withContext(Dispatchers.IO) {
        val surahName = QuranCatalogData.surahByNumber(surahNumber).nameArabic
        db.bookmarkDao().clearLastRead()
        db.bookmarkDao().insert(
            BookmarkEntity(
                surahNumber = surahNumber,
                surahName = surahName,
                ayahNumber = ayahNumber,
                pageNumber = pageNumber,
                isLastRead = true
            )
        )
    }

    suspend fun toggleBookmark(surahNumber: Int, ayahNumber: Int, pageNumber: Int) = withContext(Dispatchers.IO) {
        val surahName = QuranCatalogData.surahByNumber(surahNumber).nameArabic
        db.bookmarkDao().insert(
            BookmarkEntity(
                surahNumber = surahNumber,
                surahName = surahName,
                ayahNumber = ayahNumber,
                pageNumber = pageNumber,
                isLastRead = false
            )
        )
    }

    suspend fun deleteBookmark(id: Int) = withContext(Dispatchers.IO) {
        db.bookmarkDao().deleteById(id)
    }

    suspend fun saveReflection(surahNumber: Int, ayahNumber: Int, snippet: String, note: String) = withContext(Dispatchers.IO) {
        val surahName = QuranCatalogData.surahByNumber(surahNumber).nameArabic
        db.reflectionDao().insert(
            ReflectionEntity(
                surahNumber = surahNumber,
                surahName = surahName,
                ayahNumber = ayahNumber,
                ayahSnippet = snippet.take(90),
                noteText = note.trim()
            )
        )
    }

    suspend fun deleteReflection(id: Int) = withContext(Dispatchers.IO) {
        db.reflectionDao().deleteById(id)
    }

    suspend fun logRecitationError(
        surahNumber: Int,
        ayahNumber: Int,
        wordText: String,
        spokenText: String,
        errorType: String
    ) = withContext(Dispatchers.IO) {
        val surahName = QuranCatalogData.surahByNumber(surahNumber).nameArabic
        db.recitationErrorDao().insert(
            RecitationErrorEntity(
                surahNumber = surahNumber,
                surahName = surahName,
                ayahNumber = ayahNumber,
                wordText = wordText,
                spokenText = spokenText,
                errorType = errorType
            )
        )
    }

    suspend fun resolveRecitationError(id: Int) = withContext(Dispatchers.IO) {
        db.recitationErrorDao().markResolved(id)
    }

    suspend fun clearRecitationErrors() = withContext(Dispatchers.IO) {
        db.recitationErrorDao().clearAll()
    }

    suspend fun updateWirdGoal(goal: WirdGoalEntity) = withContext(Dispatchers.IO) {
        db.wirdDao().upsertGoal(goal.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun recordSessionCompletion(
        pagesDone: Int,
        correctFirstTry: Int,
        mistakes: Int,
        hints: Int
    ) = withContext(Dispatchers.IO) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayKey = sdf.format(Calendar.getInstance().time)
        val dayLabels = listOf("الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
        val label = dayLabels[Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1]
        db.wirdDao().upsertStat(
            DailyStatEntity(
                dayKey = dayKey,
                labelAr = label,
                pagesCompleted = pagesDone.coerceAtLeast(1),
                correctFirstTry = correctFirstTry,
                mistakesCount = mistakes,
                hintsCount = hints
            )
        )
    }

    suspend fun saveDownloadState(item: DownloadedItemEntity) = withContext(Dispatchers.IO) {
        db.cacheDao().upsertDownloadedItem(item)
    }

    suspend fun removeDownloadItem(itemKey: String) = withContext(Dispatchers.IO) {
        db.cacheDao().deleteDownloadedItem(itemKey)
    }

    private fun encodeAyahsJson(items: List<AyahItem>): String {
        val arr = JSONArray()
        items.forEach { a ->
            val obj = JSONObject()
                .put("s", a.surahNumber)
                .put("a", a.ayahNumber)
                .put("t", a.textUthmani)
                .put("p", a.pageNumber)
                .put("j", a.juzNumber)
                .put("h", a.hizbNumber)
                .put("tj", a.tajweedHtml ?: "")
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeAyahsJson(json: String): List<AyahItem> {
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                AyahItem(
                    surahNumber = obj.getInt("s"),
                    ayahNumber = obj.getInt("a"),
                    textUthmani = obj.getString("t"),
                    pageNumber = obj.getInt("p"),
                    juzNumber = obj.getInt("j"),
                    hizbNumber = obj.getInt("h"),
                    tajweedHtml = obj.optString("tj").takeIf { it.isNotBlank() }
                )
            }
        }.getOrDefault(emptyList())
    }
}
