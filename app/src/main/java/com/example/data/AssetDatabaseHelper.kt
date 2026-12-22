package com.example.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.FileOutputStream

enum class MushafLineType {
    SURAH_NAME,
    BASMALLAH,
    AYAH
}

data class MushafWord(
    val id: Int,
    val location: String,
    val surah: Int,
    val ayah: Int,
    val wordNumber: Int,
    val text: String,
    val isAyahMarker: Boolean
)

data class MushafLine(
    val lineNumber: Int,
    val lineType: MushafLineType,
    val isCentered: Boolean,
    val words: List<MushafWord>,
    val surahNumber: Int?
)

data class MushafPageLayout(
    val pageNumber: Int,
    val lines: List<MushafLine>,
    val ayahs: List<AyahItem>,
    val juzNumber: Int,
    val hizbNumber: Int,
    val quarterNumber: Int
)

data class TafsirLookupResult(
    val bookId: String,
    val bookTitle: String,
    val referenceName: String,
    val fromAyahKey: String,
    val toAyahKey: String,
    val text: String
)

/**
 * Copies bundled official SQLite databases from app/src/main/assets/ into
 * context.getDatabasePath(...) on first launch and reads them read-only with
 * parameterized queries. Never modifies Quranic text.
 */
class AssetDatabaseHelper(private val context: Context) {

    companion object {
        const val DB_LAYOUT = "digital-khatt-15-lines.db"
        const val DB_WORDS = "digital-khatt-v2.db"
        const val DB_TAFSIR_MUYASSAR = "ar-tafsir-muyassar.db"
        const val DB_TAFSIR_MUKHTASAR = "arabic-al-mukhtasar-in-interpreting-the-noble-quran.db"
        const val FONT_ASSET_NAME = "DigitalKhattQuranicV1.otf"

        const val REF_MUYASSAR = "التفسير الميسر — مجمع الملك فهد لطباعة المصحف الشريف"
        const val REF_MUKHTASAR = "المختصر في تفسير القرآن الكريم — مركز تفسير للدراسات القرآنية"

        @Volatile
        private var instance: AssetDatabaseHelper? = null

        fun getInstance(context: Context): AssetDatabaseHelper {
            return instance ?: synchronized(this) {
                instance ?: AssetDatabaseHelper(context.applicationContext).also { instance = it }
            }
        }

        private val htmlTagRegex = Regex("<[^>]+>")
        private val whitespaceRegex = Regex("[ \\t\\x0B\\f\\r]+")
        private val multiNewlineRegex = Regex("\\n{3,}")

        fun cleanTafsirHtml(raw: String): String {
            return raw
                .replace(Regex("<h[1-6][^>]*>"), "\n\n")
                .replace(Regex("</h[1-6]>"), "\n")
                .replace(Regex("<p[^>]*>"), "\n")
                .replace("</p>", "\n")
                .replace(Regex("<br\\s*/?>"), "\n")
                .replace(htmlTagRegex, "")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .lines()
                .joinToString("\n") { it.replace(whitespaceRegex, " ").trim() }
                .replace(multiNewlineRegex, "\n\n")
                .trim()
        }
    }

    private val lock = Any()
    private val openDatabases = mutableMapOf<String, SQLiteDatabase>()

    private fun ensureCopied(dbName: String): File {
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        val assetLength = runCatching {
            context.assets.openFd(dbName).use { it.length }
        }.getOrElse { -1L }

        val needsCopy = !dbFile.exists() ||
            dbFile.length() == 0L ||
            (assetLength > 0L && dbFile.length() != assetLength)

        if (needsCopy) {
            val tmpFile = File(dbFile.parentFile, "$dbName.tmp")
            context.assets.open(dbName).use { input ->
                FileOutputStream(tmpFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                    output.flush()
                }
            }
            if (dbFile.exists()) {
                dbFile.delete()
            }
            if (!tmpFile.renameTo(dbFile)) {
                tmpFile.copyTo(dbFile, overwrite = true)
                tmpFile.delete()
            }
        }
        return dbFile
    }

    private fun getReadableDb(dbName: String): SQLiteDatabase {
        synchronized(lock) {
            val existing = openDatabases[dbName]
            if (existing != null && existing.isOpen) {
                return existing
            }
            val file = ensureCopied(dbName)
            val db = SQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
            )
            openDatabases[dbName] = db
            return db
        }
    }

    fun initializeAllDatabases() {
        listOf(DB_LAYOUT, DB_WORDS, DB_TAFSIR_MUYASSAR, DB_TAFSIR_MUKHTASAR).forEach {
            getReadableDb(it)
        }
    }

    fun loadPageLayout(pageNumber: Int): MushafPageLayout {
        val safePage = pageNumber.coerceIn(1, 604)
        val layoutDb = getReadableDb(DB_LAYOUT)
        val wordsDb = getReadableDb(DB_WORDS)

        val lines = mutableListOf<MushafLine>()
        val allWordsOnPage = mutableListOf<MushafWord>()

        layoutDb.rawQuery(
            """
            SELECT line_number, line_type, is_centered, first_word_id, last_word_id, surah_number
            FROM pages
            WHERE page_number = ?
            ORDER BY line_number ASC
            """.trimIndent(),
            arrayOf(safePage.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val lineNumber = cursor.getInt(0)
                val lineTypeStr = cursor.getString(1).orEmpty().lowercase()
                val isCentered = cursor.getInt(2) == 1
                val firstWordId = cursor.getString(3)?.toIntOrNull()
                val lastWordId = cursor.getString(4)?.toIntOrNull()
                val surahNum = cursor.getString(5)?.toIntOrNull()

                val lineType = when (lineTypeStr) {
                    "surah_name" -> MushafLineType.SURAH_NAME
                    "basmallah" -> MushafLineType.BASMALLAH
                    else -> MushafLineType.AYAH
                }

                val words = if (lineType == MushafLineType.AYAH && firstWordId != null && lastWordId != null) {
                    fetchWordsRange(wordsDb, firstWordId, lastWordId)
                } else {
                    emptyList()
                }
                allWordsOnPage.addAll(words)

                lines.add(
                    MushafLine(
                        lineNumber = lineNumber,
                        lineType = lineType,
                        isCentered = isCentered,
                        words = words,
                        surahNumber = surahNum
                    )
                )
            }
        }

        val juzNum = QuranCatalogData.juzForPage(safePage)
        val hizbNum = QuranCatalogData.hizbForPage(safePage)
        val quarterNum = QuranCatalogData.quarterForPage(safePage)

        val ayahs = allWordsOnPage
            .groupBy { it.surah to it.ayah }
            .map { (key, wordList) ->
                val textOnly = wordList
                    .filterNot { it.isAyahMarker }
                    .joinToString(" ") { it.text }
                AyahItem(
                    surahNumber = key.first,
                    ayahNumber = key.second,
                    textUthmani = textOnly,
                    pageNumber = safePage,
                    juzNumber = juzNum,
                    hizbNumber = hizbNum
                )
            }

        return MushafPageLayout(
            pageNumber = safePage,
            lines = lines,
            ayahs = ayahs,
            juzNumber = juzNum,
            hizbNumber = hizbNum,
            quarterNumber = quarterNum
        )
    }

    private fun fetchWordsRange(
        wordsDb: SQLiteDatabase,
        firstWordId: Int,
        lastWordId: Int
    ): List<MushafWord> {
        val result = mutableListOf<MushafWord>()
        wordsDb.rawQuery(
            """
            SELECT id, location, surah, ayah, word, text
            FROM words
            WHERE id >= ? AND id <= ?
            ORDER BY id ASC
            """.trimIndent(),
            arrayOf(firstWordId.toString(), lastWordId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val text = c.getString(5).orEmpty()
                result.add(
                    MushafWord(
                        id = c.getInt(0),
                        location = c.getString(1).orEmpty(),
                        surah = c.getInt(2),
                        ayah = c.getInt(3),
                        wordNumber = c.getInt(4),
                        text = text,
                        isAyahMarker = text.startsWith('\u06dd')
                    )
                )
            }
        }
        return result
    }

    fun getSurahWords(surah: Int, includeMarkers: Boolean = false): List<MushafWord> {
        val wordsDb = getReadableDb(DB_WORDS)
        val result = mutableListOf<MushafWord>()
        wordsDb.rawQuery(
            """
            SELECT id, location, surah, ayah, word, text
            FROM words
            WHERE surah = ?
            ORDER BY id ASC
            """.trimIndent(),
            arrayOf(surah.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val text = c.getString(5).orEmpty()
                val isMarker = text.startsWith('\u06dd')
                if (includeMarkers || !isMarker) {
                    result.add(
                        MushafWord(
                            id = c.getInt(0),
                            location = c.getString(1).orEmpty(),
                            surah = c.getInt(2),
                            ayah = c.getInt(3),
                            wordNumber = c.getInt(4),
                            text = text,
                            isAyahMarker = isMarker
                        )
                    )
                }
            }
        }
        return result
    }

    fun getAyahWordRangeText(surah: Int, ayah: Int, fromWord: Int, toWord: Int): String {
        val wordsDb = getReadableDb(DB_WORDS)
        val parts = mutableListOf<String>()
        wordsDb.rawQuery(
            """
            SELECT text FROM words
            WHERE surah = ? AND ayah = ? AND word >= ? AND word <= ?
            ORDER BY word ASC
            """.trimIndent(),
            arrayOf(surah.toString(), ayah.toString(), fromWord.toString(), toWord.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val t = c.getString(0).orEmpty()
                if (!t.startsWith('\u06dd')) {
                    parts.add(t)
                }
            }
        }
        return parts.joinToString(" ")
    }

    fun getAyahText(surah: Int, ayah: Int): String {
        val wordsDb = getReadableDb(DB_WORDS)
        val parts = mutableListOf<String>()
        wordsDb.rawQuery(
            """
            SELECT text FROM words
            WHERE surah = ? AND ayah = ?
            ORDER BY word ASC
            """.trimIndent(),
            arrayOf(surah.toString(), ayah.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val t = c.getString(0).orEmpty()
                if (!t.startsWith('\u06dd')) {
                    parts.add(t)
                }
            }
        }
        return parts.joinToString(" ")
    }

    fun getPageForAyah(surah: Int, ayah: Int): Int? {
        val wordsDb = getReadableDb(DB_WORDS)
        val firstWordId = wordsDb.rawQuery(
            "SELECT id FROM words WHERE surah = ? AND ayah = ? ORDER BY word ASC LIMIT 1",
            arrayOf(surah.toString(), ayah.toString())
        ).use { c ->
            if (c.moveToFirst()) c.getInt(0) else null
        } ?: return null

        val layoutDb = getReadableDb(DB_LAYOUT)
        return layoutDb.rawQuery(
            """
            SELECT page_number FROM pages
            WHERE line_type = 'ayah'
              AND CAST(first_word_id AS INTEGER) <= ?
              AND CAST(last_word_id AS INTEGER) >= ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(firstWordId.toString(), firstWordId.toString())
        ).use { c ->
            if (c.moveToFirst()) c.getInt(0) else null
        }
    }

    fun getStartPageForSurah(surah: Int): Int {
        val layoutDb = getReadableDb(DB_LAYOUT)
        return layoutDb.rawQuery(
            "SELECT page_number FROM pages WHERE line_type = 'surah_name' AND surah_number = ? LIMIT 1",
            arrayOf(surah.toString())
        ).use { c ->
            if (c.moveToFirst()) c.getInt(0) else QuranCatalogData.surahByNumber(surah).startPage
        }
    }

    fun searchQuranOffline(normalizedQuery: String, limit: Int = 30): List<AyahItem> {
        if (normalizedQuery.length < 2) return emptyList()
        val wordsDb = getReadableDb(DB_WORDS)
        val matches = mutableListOf<AyahItem>()

        var currentKey: Pair<Int, Int>? = null
        val buffer = mutableListOf<String>()

        fun flushIfMatch() {
            val key = currentKey ?: return
            if (buffer.isEmpty() || matches.size >= limit) return
            val fullText = buffer.joinToString(" ")
            val normText = com.example.audio.ArabicFuzzyMatcher.normalize(fullText)
            if (normText.contains(normalizedQuery)) {
                val page = getPageForAyah(key.first, key.second) ?: 1
                matches.add(
                    AyahItem(
                        surahNumber = key.first,
                        ayahNumber = key.second,
                        textUthmani = fullText,
                        pageNumber = page,
                        juzNumber = QuranCatalogData.juzForPage(page),
                        hizbNumber = QuranCatalogData.hizbForPage(page)
                    )
                )
            }
        }

        wordsDb.rawQuery(
            "SELECT surah, ayah, text FROM words ORDER BY id ASC",
            null
        ).use { c ->
            while (c.moveToNext() && matches.size < limit) {
                val s = c.getInt(0)
                val a = c.getInt(1)
                val t = c.getString(2).orEmpty()
                if (t.startsWith('\u06dd')) continue

                val key = s to a
                if (currentKey != null && currentKey != key) {
                    flushIfMatch()
                    buffer.clear()
                }
                currentKey = key
                buffer.add(t)
            }
            if (matches.size < limit) {
                flushIfMatch()
            }
        }
        return matches
    }

    private data class NormalizedAyahIndexEntry(
        val surah: Int,
        val ayah: Int,
        val rawText: String,
        val normalizedText: String,
        val tokens: List<String>
    )

    @Volatile
    private var ayahSearchIndex: List<NormalizedAyahIndexEntry>? = null

    private fun ensureAyahSearchIndex(): List<NormalizedAyahIndexEntry> {
        ayahSearchIndex?.let { return it }
        synchronized(lock) {
            ayahSearchIndex?.let { return it }
            val wordsDb = getReadableDb(DB_WORDS)
            val built = mutableListOf<NormalizedAyahIndexEntry>()
            var currentKey: Pair<Int, Int>? = null
            val buffer = mutableListOf<String>()

            fun flush() {
                val key = currentKey ?: return
                if (buffer.isEmpty()) return
                val raw = buffer.joinToString(" ")
                val tokens = buffer.map { com.example.audio.ArabicFuzzyMatcher.normalize(it) }.filter { it.isNotEmpty() }
                built.add(
                    NormalizedAyahIndexEntry(
                        surah = key.first,
                        ayah = key.second,
                        rawText = raw,
                        normalizedText = tokens.joinToString(" "),
                        tokens = tokens
                    )
                )
            }

            wordsDb.rawQuery("SELECT surah, ayah, text FROM words ORDER BY id ASC", null).use { c ->
                while (c.moveToNext()) {
                    val s = c.getInt(0)
                    val a = c.getInt(1)
                    val t = c.getString(2).orEmpty()
                    if (t.startsWith('\u06dd')) continue
                    val key = s to a
                    if (currentKey != null && currentKey != key) {
                        flush()
                        buffer.clear()
                    }
                    currentKey = key
                    buffer.add(t)
                }
                flush()
            }
            ayahSearchIndex = built
            return built
        }
    }

    /**
     * Auto-Jump lookup: given 3+ spoken Arabic words from anywhere in the Quran,
     * returns the best-matching AyahItem with its exact page number from the 1421 AH layout DB.
     */
    fun findAyahBySpokenPhrase(rawSpoken: String): AyahItem? {
        val queryTokens = com.example.audio.ArabicFuzzyMatcher.normalizeSpokenTokens(rawSpoken)
        if (queryTokens.size < 3) return null
        val queryPhrase = queryTokens.joinToString(" ")
        val index = ensureAyahSearchIndex()

        // 1. Exact normalized substring match (fastest & highest confidence)
        val exactHit = index.firstOrNull { it.normalizedText.contains(queryPhrase) }
        if (exactHit != null) {
            val page = getPageForAyah(exactHit.surah, exactHit.ayah) ?: 1
            return AyahItem(
                surahNumber = exactHit.surah,
                ayahNumber = exactHit.ayah,
                textUthmani = exactHit.rawText,
                pageNumber = page,
                juzNumber = QuranCatalogData.juzForPage(page),
                hizbNumber = QuranCatalogData.hizbForPage(page)
            )
        }

        // 2. Fuzzy sliding-window match (70% token match ratio across 3+ contiguous words)
        var bestEntry: NormalizedAyahIndexEntry? = null
        var bestScore = 0f
        val qLen = queryTokens.size
        for (entry in index) {
            val tLen = entry.tokens.size
            if (tLen < qLen) continue
            for (start in 0..(tLen - qLen)) {
                var hits = 0
                for (k in 0 until qLen) {
                    if (com.example.audio.ArabicFuzzyMatcher.isMatch(entry.tokens[start + k], queryTokens[k])) {
                        hits++
                    }
                }
                val score = hits.toFloat() / qLen.toFloat()
                if (score > bestScore) {
                    bestScore = score
                    bestEntry = entry
                }
            }
            if (bestScore >= 1f) break
        }
        if (bestEntry == null || bestScore < 0.70f) return null
        val page = getPageForAyah(bestEntry.surah, bestEntry.ayah) ?: 1
        return AyahItem(
            surahNumber = bestEntry.surah,
            ayahNumber = bestEntry.ayah,
            textUthmani = bestEntry.rawText,
            pageNumber = page,
            juzNumber = QuranCatalogData.juzForPage(page),
            hizbNumber = QuranCatalogData.hizbForPage(page)
        )
    }

    fun loadTafsir(tafsirId: String, surah: Int, ayah: Int): TafsirLookupResult? {
        val (dbName, title, refName) = when (tafsirId) {
            "mukhtasar" -> Triple(DB_TAFSIR_MUKHTASAR, "المختصر في التفسير", REF_MUKHTASAR)
            else -> Triple(DB_TAFSIR_MUYASSAR, "التفسير الميسر", REF_MUYASSAR)
        }
        val db = getReadableDb(dbName)
        val ayahKey = "$surah:$ayah"

        fun queryKey(key: String): TafsirLookupResult? {
            return db.rawQuery(
                """
                SELECT ayah_key, group_ayah_key, from_ayah, to_ayah, text
                FROM tafsir
                WHERE ayah_key = ?
                LIMIT 1
                """.trimIndent(),
                arrayOf(key)
            ).use { c ->
                if (!c.moveToFirst()) return@use null
                val groupKey = c.getString(1).orEmpty()
                val fromAyah = c.getString(2).orEmpty().ifBlank { key }
                val toAyah = c.getString(3).orEmpty().ifBlank { key }
                val rawText = c.getString(4).orEmpty()
                if (rawText.isBlank() && groupKey.isNotBlank() && groupKey != key) {
                    return@use queryKey(groupKey)
                }
                val cleaned = cleanTafsirHtml(rawText)
                if (cleaned.isBlank()) return@use null
                TafsirLookupResult(
                    bookId = if (dbName == DB_TAFSIR_MUKHTASAR) "mukhtasar" else "muyassar",
                    bookTitle = title,
                    referenceName = refName,
                    fromAyahKey = fromAyah,
                    toAyahKey = toAyah,
                    text = cleaned
                )
            }
        }

        return queryKey(ayahKey)
    }

    fun closeAll() {
        synchronized(lock) {
            openDatabases.values.forEach { db ->
                runCatching { if (db.isOpen) db.close() }
            }
            openDatabases.clear()
        }
    }
}
