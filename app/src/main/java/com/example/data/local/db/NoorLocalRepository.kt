package com.example.data.local.db

import android.content.Context
import com.example.data.model.SrsGrade
import com.example.data.model.SrsItemType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

import kotlin.math.ceil

data class KidsBadge(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlocked: Boolean
)

data class KhatmaDailyPlan(
    val targetDays: Int,
    val currentPage: Int,
    val remainingPages: Int,
    val pagesPerDay: Int,
    val ayahsPerDay: Int,
    val juzPerDayFormatted: String,
    val progressFraction: Float,
    val estimatedDaysRemaining: Int
)

/**
 * Repository wrapping Room DAOs for Spaced Repetition (SRS), Kids Memorization streaks/badges,
 * and per-reciter offline download states.
 */
class NoorLocalRepository(private val db: NoorIslamDatabase) {

    val allSrsItems: Flow<List<SrsItemEntity>> = db.srsDao().observeAll()

    val kidsStats: Flow<KidsHifzStatsEntity> = db.kidsHifzDao().observeStats()
        .map { it ?: KidsHifzStatsEntity() }

    val kidsMasteryMap: Flow<Map<String, KidsAyahMasteryEntity>> = db.kidsHifzDao().observeMastery()
        .map { list -> list.associateBy { it.key } }

    val reciterDownloadStates: Flow<Map<String, ReciterDownloadStateEntity>> =
        db.reciterDownloadDao().observeAll()
            .map { list -> list.associateBy { it.reciterId } }

    val allFavorites: Flow<List<FavoriteItemEntity>> = db.favoriteDao().observeAll()

    val favoriteItemKeys: Flow<Set<String>> = allFavorites
        .map { list -> list.map { it.itemKey }.toSet() }

    suspend fun toggleFavorite(
        itemKey: String,
        itemType: String,
        title: String,
        content: String,
        source: String,
        referenceNumber: Int = 0
    ): Boolean {
        val existing = db.favoriteDao().getByKey(itemKey)
        return if (existing != null) {
            db.favoriteDao().deleteByKey(itemKey)
            false
        } else {
            db.favoriteDao().upsert(
                FavoriteItemEntity(
                    itemKey = itemKey,
                    itemType = itemType,
                    title = title,
                    content = content,
                    source = source,
                    referenceNumber = referenceNumber,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            true
        }
    }

    suspend fun removeFavorite(itemKey: String) {
        db.favoriteDao().deleteByKey(itemKey)
    }

    suspend fun addOrUpdateSrsItem(
        itemType: SrsItemType,
        title: String,
        content: String,
        source: String,
        surahNumber: Int = 0,
        ayahNumber: Int = 0,
        hadithNumber: Int = 0
    ): Boolean {
        val key = when (itemType) {
            SrsItemType.AYAH -> "ayah:$surahNumber:$ayahNumber"
            SrsItemType.HADITH -> "hadith:$hadithNumber"
        }
        val existing = db.srsDao().getByKey(key)
        if (existing != null) {
            // Already enrolled — keep existing review schedule
            return false
        }
        db.srsDao().upsert(
            SrsItemEntity(
                itemKey = key,
                itemType = itemType.name,
                title = title,
                content = content,
                source = source,
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                hadithNumber = hadithNumber,
                repetitions = 0,
                intervalDays = 0,
                easeFactor = 2.5f,
                nextReviewAtMillis = System.currentTimeMillis(),
                lastReviewedAtMillis = 0L
            )
        )
        return true
    }

    suspend fun reviewSrsItem(itemKey: String, grade: SrsGrade, nowMillis: Long = System.currentTimeMillis()) {
        val current = db.srsDao().getByKey(itemKey) ?: return
        val updated = computeNextSrsState(current, grade, nowMillis)
        db.srsDao().upsert(updated)
    }

    suspend fun removeSrsItem(itemKey: String) {
        db.srsDao().deleteByKey(itemKey)
    }

    private val kidsPracticeMutex = kotlinx.coroutines.sync.Mutex()

    suspend fun recordKidsPracticeSession(
        surahNumber: Int,
        ayahNumber: Int,
        starsEarned: Int = 1,
        nowMillis: Long = System.currentTimeMillis()
    ): KidsHifzStatsEntity = kidsPracticeMutex.lock().let {
        try {
            val todayKey = dateKey(nowMillis)
            val yesterdayKey = dateKey(nowMillis - 24L * 60L * 60L * 1000L)

            val masteryKey = "$surahNumber:$ayahNumber"
            val prevMastery = db.kidsHifzDao().getMasteryOnce(masteryKey)
            val alreadyEarnedStar = (prevMastery?.stars ?: 0) >= 1
            val awardedStars = if (alreadyEarnedStar) 0 else starsEarned.coerceIn(1, 1)

            val current = db.kidsHifzDao().getStatsOnce() ?: KidsHifzStatsEntity()
            val newStreak = when (current.lastPracticeDateKey) {
                todayKey -> current.streakDays.coerceAtLeast(1)
                yesterdayKey -> current.streakDays + 1
                else -> 1
            }
            val newStars = current.totalStars + awardedStars
            val newReps = current.totalRepetitionsCompleted + 1

            val badges = computeBadges(newStreak, newStars, newReps)
                .filter { it.unlocked }
                .joinToString(",") { it.id }

            val updated = current.copy(
                streakDays = newStreak,
                totalStars = newStars,
                totalRepetitionsCompleted = newReps,
                lastPracticeDateKey = todayKey,
                earnedBadgesCsv = badges
            )
            db.kidsHifzDao().upsertStats(updated)

            db.kidsHifzDao().upsertMastery(
                KidsAyahMasteryEntity(
                    key = masteryKey,
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    practiceCount = (prevMastery?.practiceCount ?: 0) + 1,
                    stars = if (alreadyEarnedStar) prevMastery!!.stars else 1,
                    lastPracticedMillis = nowMillis
                )
            )
            updated
        } finally {
            kidsPracticeMutex.unlock()
        }
    }

    suspend fun upsertReciterDownloadState(state: ReciterDownloadStateEntity) {
        db.reciterDownloadDao().upsert(state)
    }

    suspend fun getReciterDownloadState(reciterId: String): ReciterDownloadStateEntity? {
        return db.reciterDownloadDao().getByReciter(reciterId)
    }

    companion object {
        fun getInstance(context: Context): NoorLocalRepository {
            return NoorLocalRepository(NoorIslamDatabase.getInstance(context))
        }

        private fun dateKey(millis: Long): String {
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        }

        /**
         * Lightweight SM-2 spaced repetition calculation.
         */
        fun computeNextSrsState(
            item: SrsItemEntity,
            grade: SrsGrade,
            nowMillis: Long
        ): SrsItemEntity {
            val dayMs = 24L * 60L * 60L * 1000L
            return when (grade) {
                SrsGrade.HARD -> {
                    val nextEase = (item.easeFactor - 0.15f).coerceAtLeast(1.3f)
                    item.copy(
                        repetitions = 0,
                        intervalDays = 1,
                        easeFactor = nextEase,
                        nextReviewAtMillis = nowMillis + dayMs,
                        lastReviewedAtMillis = nowMillis
                    )
                }
                SrsGrade.GOOD -> {
                    val nextReps = item.repetitions + 1
                    val nextInterval = when (nextReps) {
                        1 -> 1
                        2 -> 3
                        else -> (item.intervalDays * item.easeFactor).toInt().coerceAtLeast(4)
                    }
                    item.copy(
                        repetitions = nextReps,
                        intervalDays = nextInterval,
                        easeFactor = item.easeFactor,
                        nextReviewAtMillis = nowMillis + nextInterval * dayMs,
                        lastReviewedAtMillis = nowMillis
                    )
                }
                SrsGrade.EASY -> {
                    val nextReps = item.repetitions + 1
                    val nextEase = (item.easeFactor + 0.15f).coerceAtMost(3.0f)
                    val nextInterval = when (nextReps) {
                        1 -> 3
                        2 -> 7
                        else -> (item.intervalDays * nextEase * 1.2f).toInt().coerceAtLeast(8)
                    }
                    item.copy(
                        repetitions = nextReps,
                        intervalDays = nextInterval,
                        easeFactor = nextEase,
                        nextReviewAtMillis = nowMillis + nextInterval * dayMs,
                        lastReviewedAtMillis = nowMillis
                    )
                }
            }
        }

        fun computeBadges(streakDays: Int, totalStars: Int, totalReps: Int): List<KidsBadge> = listOf(
            KidsBadge("first_star", "النجمة الأولى", "أتممت أول جلسة حفظ", totalStars >= 1),
            KidsBadge("streak_3", "المثابر", "٣ أيام متتالية من الحفظ", streakDays >= 3),
            KidsBadge("stars_15", "نجم التلاوة", "جمعت ١٥ نجمة", totalStars >= 15),
            KidsBadge("reps_25", "إتقان التكرار", "٢٥ جلسة تكرار ومراجعة", totalReps >= 25),
            KidsBadge("streak_7", "تاج الحفظ", "٧ أيام متتالية من الحفظ", streakDays >= 7)
        )

        /**
         * Calculates daily Quran Khatma reading targets from total 604 pages / 6236 ayahs / 30 juz.
         */
        fun computeKhatmaPlan(targetDays: Int, currentPage: Int): KhatmaDailyPlan {
            val safeDays = targetDays.coerceIn(3, 365)
            val safePage = currentPage.coerceIn(0, 604)
            val remainingPages = (604 - safePage).coerceAtLeast(0)
            val pagesPerDay = ceil(604.0 / safeDays).toInt().coerceAtLeast(1)
            val ayahsPerDay = ceil(6236.0 / safeDays).toInt().coerceAtLeast(1)
            val juzPerDay = 30.0 / safeDays
            val juzFormatted = String.format(Locale.US, "%.1f", juzPerDay)
            val progressFraction = (safePage.toFloat() / 604f).coerceIn(0f, 1f)
            val estDaysRemaining = if (remainingPages == 0) 0 else ceil(remainingPages.toDouble() / pagesPerDay).toInt()
            return KhatmaDailyPlan(
                targetDays = safeDays,
                currentPage = safePage,
                remainingPages = remainingPages,
                pagesPerDay = pagesPerDay,
                ayahsPerDay = ayahsPerDay,
                juzPerDayFormatted = juzFormatted,
                progressFraction = progressFraction,
                estimatedDaysRemaining = estDaysRemaining
            )
        }
    }
}
