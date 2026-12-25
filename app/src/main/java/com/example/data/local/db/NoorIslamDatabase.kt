package com.example.data.local.db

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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "srs_items")
data class SrsItemEntity(
    @PrimaryKey val itemKey: String,
    val itemType: String, // "AYAH" or "HADITH"
    val title: String,
    val content: String,
    val source: String,
    val surahNumber: Int = 0,
    val ayahNumber: Int = 0,
    val hadithNumber: Int = 0,
    val repetitions: Int = 0,
    val intervalDays: Int = 0,
    val easeFactor: Float = 2.5f,
    val nextReviewAtMillis: Long = System.currentTimeMillis(),
    val lastReviewedAtMillis: Long = 0L
)

@Entity(tableName = "kids_hifz_stats")
data class KidsHifzStatsEntity(
    @PrimaryKey val id: Int = 1,
    val streakDays: Int = 0,
    val totalStars: Int = 0,
    val totalRepetitionsCompleted: Int = 0,
    val lastPracticeDateKey: String = "",
    val earnedBadgesCsv: String = ""
)

@Entity(tableName = "kids_ayah_mastery")
data class KidsAyahMasteryEntity(
    @PrimaryKey val key: String, // "$surah:$ayah"
    val surahNumber: Int,
    val ayahNumber: Int,
    val practiceCount: Int = 0,
    val stars: Int = 0,
    val lastPracticedMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "reciter_download_state")
data class ReciterDownloadStateEntity(
    @PrimaryKey val reciterId: String,
    val downloadedAyahs: Int = 0,
    val downloadedSurahs: Int = 0,
    val sizeBytes: Long = 0L,
    val isDownloading: Boolean = false,
    val isPaused: Boolean = false,
    val waitingForWifi: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_items")
data class FavoriteItemEntity(
    @PrimaryKey val itemKey: String, // "hadith:1" or "fatwa:<id>"
    val itemType: String, // "HADITH" or "FATWA"
    val title: String,
    val content: String,
    val source: String,
    val referenceNumber: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface SrsDao {
    @Query("SELECT * FROM srs_items ORDER BY nextReviewAtMillis ASC")
    fun observeAll(): Flow<List<SrsItemEntity>>

    @Query("SELECT * FROM srs_items WHERE nextReviewAtMillis <= :nowMillis ORDER BY nextReviewAtMillis ASC")
    fun observeDue(nowMillis: Long): Flow<List<SrsItemEntity>>

    @Query("SELECT * FROM srs_items WHERE itemKey = :key LIMIT 1")
    suspend fun getByKey(key: String): SrsItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SrsItemEntity)

    @Query("DELETE FROM srs_items WHERE itemKey = :key")
    suspend fun deleteByKey(key: String)
}

@Dao
interface KidsHifzDao {
    @Query("SELECT * FROM kids_hifz_stats WHERE id = 1 LIMIT 1")
    fun observeStats(): Flow<KidsHifzStatsEntity?>

    @Query("SELECT * FROM kids_hifz_stats WHERE id = 1 LIMIT 1")
    suspend fun getStatsOnce(): KidsHifzStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStats(stats: KidsHifzStatsEntity)

    @Query("SELECT * FROM kids_ayah_mastery")
    fun observeMastery(): Flow<List<KidsAyahMasteryEntity>>

    @Query("SELECT * FROM kids_ayah_mastery WHERE `key` = :key LIMIT 1")
    suspend fun getMasteryOnce(key: String): KidsAyahMasteryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMastery(item: KidsAyahMasteryEntity)
}

@Dao
interface ReciterDownloadDao {
    @Query("SELECT * FROM reciter_download_state")
    fun observeAll(): Flow<List<ReciterDownloadStateEntity>>

    @Query("SELECT * FROM reciter_download_state WHERE reciterId = :reciterId LIMIT 1")
    suspend fun getByReciter(reciterId: String): ReciterDownloadStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: ReciterDownloadStateEntity)
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorite_items ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<FavoriteItemEntity>>

    @Query("SELECT * FROM favorite_items WHERE itemType = :type ORDER BY createdAtMillis DESC")
    fun observeByType(type: String): Flow<List<FavoriteItemEntity>>

    @Query("SELECT * FROM favorite_items WHERE itemKey = :key LIMIT 1")
    suspend fun getByKey(key: String): FavoriteItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FavoriteItemEntity)

    @Query("DELETE FROM favorite_items WHERE itemKey = :key")
    suspend fun deleteByKey(key: String)
}

@Database(
    entities = [
        SrsItemEntity::class,
        KidsHifzStatsEntity::class,
        KidsAyahMasteryEntity::class,
        ReciterDownloadStateEntity::class,
        FavoriteItemEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class NoorIslamDatabase : RoomDatabase() {
    abstract fun srsDao(): SrsDao
    abstract fun kidsHifzDao(): KidsHifzDao
    abstract fun reciterDownloadDao(): ReciterDownloadDao
    abstract fun favoriteDao(): FavoriteDao

    companion object {
        @Volatile
        private var INSTANCE: NoorIslamDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `favorite_items` (
                        `itemKey` TEXT NOT NULL,
                        `itemType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `referenceNumber` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`itemKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): NoorIslamDatabase {
            val appCtx = context.applicationContext
            val current = INSTANCE
            if (current != null) return current
            return synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    appCtx,
                    NoorIslamDatabase::class.java,
                    "noor_islam.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
