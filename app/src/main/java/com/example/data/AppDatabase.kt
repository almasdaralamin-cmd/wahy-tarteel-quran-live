package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val pageNumber: Int,
    val isLastRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reflections")
data class ReflectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val ayahSnippet: String,
    val noteText: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recitation_errors")
data class RecitationErrorEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val wordText: String,
    val spokenText: String,
    val errorType: String, // "خطأ" or "تردد/تلميح"
    val timestamp: Long = System.currentTimeMillis(),
    val resolved: Boolean = false
)

@Entity(tableName = "wird_goals")
data class WirdGoalEntity(
    @PrimaryKey val goalType: String, // "new_hifz" or "review"
    val title: String,
    val targetPages: Int,
    val completedPages: Int,
    val targetSurahRange: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_stats")
data class DailyStatEntity(
    @PrimaryKey val dayKey: String, // yyyy-MM-dd
    val labelAr: String,
    val pagesCompleted: Int,
    val correctFirstTry: Int,
    val mistakesCount: Int,
    val hintsCount: Int
)

@Entity(tableName = "cached_pages", primaryKeys = ["pageNumber", "riwayahId"])
data class CachedPageEntity(
    val pageNumber: Int,
    val riwayahId: String,
    val jsonContent: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_tafsir", primaryKeys = ["tafsirId", "surahNumber", "ayahNumber"])
data class CachedTafsirEntity(
    val tafsirId: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val text: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloaded_items")
data class DownloadedItemEntity(
    @PrimaryKey val itemKey: String, // e.g., "mushaf_hafs_madinah", "tafsir_muyassar", "audio_husary_1"
    val category: String, // "mushaf", "tafsir", "audio"
    val title: String,
    val progressPercent: Int,
    val sizeMb: Int,
    val isComplete: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY isLastRead DESC, createdAt DESC")
    fun getAll(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE isLastRead = 1")
    suspend fun clearLastRead()

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface ReflectionDao {
    @Query("SELECT * FROM reflections ORDER BY createdAt DESC")
    fun getAll(): Flow<List<ReflectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ReflectionEntity)

    @Query("DELETE FROM reflections WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface RecitationErrorDao {
    @Query("SELECT * FROM recitation_errors ORDER BY timestamp DESC")
    fun getAll(): Flow<List<RecitationErrorEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RecitationErrorEntity)

    @Query("UPDATE recitation_errors SET resolved = 1 WHERE id = :id")
    suspend fun markResolved(id: Int)

    @Query("DELETE FROM recitation_errors WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM recitation_errors")
    suspend fun clearAll()
}

@Dao
interface WirdDao {
    @Query("SELECT * FROM wird_goals")
    fun getGoals(): Flow<List<WirdGoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: WirdGoalEntity)

    @Query("SELECT * FROM daily_stats ORDER BY dayKey ASC")
    fun getDailyStats(): Flow<List<DailyStatEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStat(stat: DailyStatEntity)
}

@Dao
interface CacheDao {
    @Query("SELECT * FROM cached_pages WHERE pageNumber = :page AND riwayahId = :riwayahId LIMIT 1")
    suspend fun getCachedPage(page: Int, riwayahId: String): CachedPageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCachedPage(entity: CachedPageEntity)

    @Query("SELECT COUNT(*) FROM cached_pages WHERE riwayahId = :riwayahId")
    suspend fun countCachedPages(riwayahId: String): Int

    @Query("SELECT * FROM cached_tafsir WHERE tafsirId = :tafsirId AND surahNumber = :surah AND ayahNumber = :ayah LIMIT 1")
    suspend fun getCachedTafsir(tafsirId: String, surah: Int, ayah: Int): CachedTafsirEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCachedTafsir(entity: CachedTafsirEntity)

    @Query("SELECT * FROM downloaded_items ORDER BY updatedAt DESC")
    fun getDownloadedItems(): Flow<List<DownloadedItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownloadedItem(item: DownloadedItemEntity)

    @Query("DELETE FROM downloaded_items WHERE itemKey = :key")
    suspend fun deleteDownloadedItem(key: String)
}

@Database(
    entities = [
        BookmarkEntity::class,
        ReflectionEntity::class,
        RecitationErrorEntity::class,
        WirdGoalEntity::class,
        DailyStatEntity::class,
        CachedPageEntity::class,
        CachedTafsirEntity::class,
        DownloadedItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun reflectionDao(): ReflectionDao
    abstract fun recitationErrorDao(): RecitationErrorDao
    abstract fun wirdDao(): WirdDao
    abstract fun cacheDao(): CacheDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wahy_tarteel_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
