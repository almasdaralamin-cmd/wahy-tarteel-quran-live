package com.example.data

import com.example.audio.ArabicFuzzyMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class QuranRepository(
    private val db: AppDatabase,
    private val assetDb: AssetDatabaseHelper,
    private val mutashabihatRepo: MutashabihatRepository
) {

    val bookmarks: Flow<List<BookmarkEntity>> = db.bookmarkDao().getAll()
    val reflections: Flow<List<ReflectionEntity>> = db.reflectionDao().getAll()
    val recitationErrors: Flow<List<RecitationErrorEntity>> = db.recitationErrorDao().getAll()
    val wirdGoals: Flow<List<WirdGoalEntity>> = db.wirdDao().getGoals()
    val dailyStats: Flow<List<DailyStatEntity>> = db.wirdDao().getDailyStats()
    val downloadedItems: Flow<List<DownloadedItemEntity>> = db.cacheDao().getDownloadedItems()

    suspend fun ensureInitialData() = withContext(Dispatchers.IO) {
        assetDb.initializeAllDatabases()
        mutashabihatRepo.ensureLoaded()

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
            completedPages = 0,
            targetSurahRange = "جزء عمّ (صفحة ٦٠١ - ٦٠٤)"
        )
        db.wirdDao().upsertGoal(defaultNew)
        db.wirdDao().upsertGoal(defaultReview)
    }

    /**
     * Reads strictly from the bundled 1421 AH SQLite databases copied from assets/:
     * - digital-khatt-15-lines.db (pages)
     * - digital-khatt-v2.db (words)
     * Zero dependency on remote Quran text APIs.
     */
    suspend fun loadPage(pageNumber: Int): PageLoadState = withContext(Dispatchers.IO) {
        runCatching {
            val layout = assetDb.loadPageLayout(pageNumber)
            PageLoadState.Success(layout)
        }.getOrElse { err ->
            PageLoadState.Error("تعذر قراءة الصفحة ${pageNumber.toEasternArabicDigits()} من قاعدة البيانات المحلية: ${err.localizedMessage ?: "خطأ غير معروف"}")
        }
    }

    suspend fun getMutashabihatKeysForPage(ayahs: List<AyahItem>): Set<String> = withContext(Dispatchers.IO) {
        mutashabihatRepo.getAyahKeysWithMutashabihatOnPage(ayahs)
    }

    suspend fun getMutashabihatForAyah(surah: Int, ayah: Int): List<IndexedMutashabihaEntry> = withContext(Dispatchers.IO) {
        mutashabihatRepo.getEntriesForAyah(surah, ayah)
    }

    suspend fun searchMutashabihat(query: String, surahFilter: Int?): List<IndexedMutashabihaEntry> = withContext(Dispatchers.IO) {
        mutashabihatRepo.searchEntries(query, surahFilter)
    }

    suspend fun getTotalMutashabihatCount(): Int = withContext(Dispatchers.IO) {
        mutashabihatRepo.getTotalPhraseCount()
    }

    suspend fun loadSurahStartPage(surah: Int): Int = withContext(Dispatchers.IO) {
        assetDb.getStartPageForSurah(surah)
    }

    /**
     * Loads Tafsir strictly from the bundled SQLite databases:
     * - ar-tafsir-muyassar.db
     * - arabic-al-mukhtasar-in-interpreting-the-noble-quran.db
     */
    suspend fun loadTafsir(tafsirBook: TafsirBook, surah: Int, ayah: Int): TafsirLookupResult? = withContext(Dispatchers.IO) {
        assetDb.loadTafsir(tafsirBook.id, surah, ayah)
    }

    suspend fun searchQuran(query: String): List<AyahItem> = withContext(Dispatchers.IO) {
        val norm = ArabicFuzzyMatcher.normalize(query)
        if (norm.length < 2) return@withContext emptyList()
        assetDb.searchQuranOffline(norm, limit = 30)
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
}
