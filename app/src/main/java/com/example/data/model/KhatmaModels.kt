package com.example.data.model

import com.squareup.moshi.JsonClass
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil

enum class KhatmaDailyMode(val arabicLabel: String) {
    BY_DURATION("حسب المدة"),
    BY_DAILY_PAGES("حسب الورد اليومي");

    companion object {
        fun fromName(raw: String?): KhatmaDailyMode =
            entries.firstOrNull { it.name == raw } ?: BY_DURATION
    }
}

@JsonClass(generateAdapter = true)
data class KhatmaPlan(
    val title: String = "ختمة التلاوة اليومية",
    val targetDays: Int = 30,
    val startPage: Int = 1,
    val currentPage: Int = 1,
    val startDateMillis: Long = System.currentTimeMillis(),
    val dailyMode: String = KhatmaDailyMode.BY_DURATION.name,
    val customDailyPages: Int = 20,
    val divideByPrayers: Boolean = true,
    val completedDaysCount: Int = 0,
    val streakDays: Int = 0,
    val completedTodayDateKey: String = "",
    val lastCompletedDateKey: String = "",
    val completedKhatmasCount: Int = 0
)

data class KhatmaPlanSummary(
    val mode: KhatmaDailyMode,
    val currentPage: Int,
    val currentJuz: Int,
    val remainingPages: Int,
    val progressFraction: Float,
    val progressPercent: Int,
    val dailyPages: Int,
    val dailyAyahs: Int,
    val dailyJuzFormatted: String,
    val todayTargetFromPage: Int,
    val todayTargetToPage: Int,
    val todayTargetJuz: Int,
    val daysRemaining: Int,
    val expectedCompletionMillis: Long,
    val expectedCompletionDateLabel: String,
    val startDateLabel: String,
    val isCompletedToday: Boolean,
    val isKhatmaComplete: Boolean,
    val prayerSplit: List<Pair<String, Int>>
)

object KhatmaPlannerCalculator {
    const val TOTAL_PAGES = 604
    const val TOTAL_AYAHS = 6236
    const val TOTAL_JUZ = 30
    const val DAY_MS = 86_400_000L

    val JUZ_START_PAGES: IntArray = intArrayOf(
        1, 22, 42, 62, 82, 102, 122, 142, 162, 182,
        202, 222, 242, 262, 282, 302, 322, 342, 362, 382,
        402, 422, 442, 462, 482, 502, 522, 542, 562, 582
    )

    private val PRAYER_LABELS = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")

    fun juzForPage(page: Int): Int {
        val safePage = page.coerceIn(1, TOTAL_PAGES)
        var juz = 1
        for (i in JUZ_START_PAGES.indices) {
            if (safePage >= JUZ_START_PAGES[i]) juz = i + 1 else break
        }
        return juz
    }

    fun startPageForJuz(juz: Int): Int {
        val safeJuz = juz.coerceIn(1, TOTAL_JUZ)
        return JUZ_START_PAGES[safeJuz - 1]
    }

    fun dateKeyFor(millis: Long, tz: TimeZone = TimeZone.getDefault()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        return fmt.format(Date(millis))
    }

    fun yesterdayKey(nowMillis: Long, tz: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return dateKeyFor(cal.timeInMillis, tz)
    }

    fun formatArabicDate(millis: Long, tz: TimeZone = TimeZone.getDefault()): String {
        val arabicLocale = Locale("ar")
        val fmt = SimpleDateFormat("EEEE، d MMMM yyyy", arabicLocale).apply { timeZone = tz }
        return fmt.format(Date(millis))
    }

    fun computePrayerSplit(dailyPages: Int): List<Pair<String, Int>> {
        val safeDaily = dailyPages.coerceAtLeast(1)
        val base = safeDaily / 5
        val remainder = safeDaily % 5
        return PRAYER_LABELS.mapIndexed { index, label ->
            label to (base + if (index < remainder) 1 else 0)
        }
    }

    fun computeSummary(
        plan: KhatmaPlan,
        nowMillis: Long = System.currentTimeMillis(),
        tz: TimeZone = TimeZone.getDefault()
    ): KhatmaPlanSummary {
        val mode = KhatmaDailyMode.fromName(plan.dailyMode)
        val safePage = plan.currentPage.coerceIn(0, TOTAL_PAGES)
        val displayCurrentPage = safePage.coerceIn(1, TOTAL_PAGES)
        val isFreshUnstarted = safePage <= 1 && plan.completedDaysCount == 0 && plan.completedTodayDateKey.isEmpty()
        val effectivePagesRead = if (isFreshUnstarted) 0 else safePage
        val remainingPages = (TOTAL_PAGES - effectivePagesRead).coerceAtLeast(0)
        val safeDays = plan.targetDays.coerceIn(3, 365)

        val dailyPages = when (mode) {
            KhatmaDailyMode.BY_DURATION -> ceil(TOTAL_PAGES.toDouble() / safeDays).toInt().coerceAtLeast(1)
            KhatmaDailyMode.BY_DAILY_PAGES -> plan.customDailyPages.coerceIn(1, 100)
        }

        val dailyAyahs = ceil(dailyPages * (TOTAL_AYAHS.toDouble() / TOTAL_PAGES.toDouble()))
            .toInt()
            .coerceAtLeast(1)
        val dailyJuz = (dailyPages.toDouble() / 20.0).coerceAtMost(30.0)
        val dailyJuzFormatted = String.format(Locale.US, "%.1f", dailyJuz).let { raw ->
            buildString(raw.length) {
                raw.forEach { ch ->
                    when {
                        ch in '0'..'9' -> append((ch - '0').toArabicDigits())
                        ch == '.' -> append('٫')
                        else -> append(ch)
                    }
                }
            }
        }

        val progressFraction = (effectivePagesRead.toFloat() / TOTAL_PAGES.toFloat()).coerceIn(0f, 1f)
        val progressPercent = (progressFraction * 100f).toInt().coerceIn(0, 100)

        val isKhatmaComplete = remainingPages == 0
        val daysRemaining = if (isKhatmaComplete) 0 else ceil(remainingPages.toDouble() / dailyPages).toInt()
        val expectedMillis = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, daysRemaining)
        }.timeInMillis

        val todayKey = dateKeyFor(nowMillis, tz)
        val isCompletedToday = plan.completedTodayDateKey == todayKey

        val todayFrom = if (isKhatmaComplete) {
            TOTAL_PAGES
        } else {
            (effectivePagesRead + if (isCompletedToday) 0 else 1).coerceIn(1, TOTAL_PAGES)
        }
        val todayTo = if (isKhatmaComplete) {
            TOTAL_PAGES
        } else {
            (todayFrom + dailyPages - 1).coerceAtMost(TOTAL_PAGES)
        }

        return KhatmaPlanSummary(
            mode = mode,
            currentPage = displayCurrentPage,
            currentJuz = juzForPage(displayCurrentPage),
            remainingPages = remainingPages,
            progressFraction = progressFraction,
            progressPercent = progressPercent,
            dailyPages = dailyPages,
            dailyAyahs = dailyAyahs,
            dailyJuzFormatted = dailyJuzFormatted,
            todayTargetFromPage = todayFrom,
            todayTargetToPage = todayTo,
            todayTargetJuz = juzForPage(todayFrom),
            daysRemaining = daysRemaining,
            expectedCompletionMillis = expectedMillis,
            expectedCompletionDateLabel = if (isKhatmaComplete) {
                "اكتملت الختمة المباركة"
            } else {
                formatArabicDate(expectedMillis, tz)
            },
            startDateLabel = formatArabicDate(plan.startDateMillis, tz),
            isCompletedToday = isCompletedToday,
            isKhatmaComplete = isKhatmaComplete,
            prayerSplit = computePrayerSplit(dailyPages)
        )
    }

    fun markTodayWirdCompleted(
        plan: KhatmaPlan,
        nowMillis: Long = System.currentTimeMillis(),
        tz: TimeZone = TimeZone.getDefault()
    ): KhatmaPlan {
        val summary = computeSummary(plan, nowMillis, tz)
        val todayKey = dateKeyFor(nowMillis, tz)
        if (plan.completedTodayDateKey == todayKey || summary.isKhatmaComplete) {
            return plan
        }

        val yestKey = yesterdayKey(nowMillis, tz)
        val newStreak = if (plan.lastCompletedDateKey == yestKey) {
            plan.streakDays + 1
        } else {
            1
        }
        val nextPage = summary.todayTargetToPage.coerceIn(1, TOTAL_PAGES)
        val finishedNow = nextPage >= TOTAL_PAGES

        return plan.copy(
            currentPage = nextPage,
            completedTodayDateKey = todayKey,
            lastCompletedDateKey = todayKey,
            completedDaysCount = plan.completedDaysCount + 1,
            streakDays = newStreak,
            completedKhatmasCount = if (finishedNow) plan.completedKhatmasCount + 1 else plan.completedKhatmasCount
        )
    }

    fun startNewKhatma(
        plan: KhatmaPlan,
        countCurrentAsCompleted: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): KhatmaPlan {
        val totalCompleted = if (countCurrentAsCompleted) {
            plan.completedKhatmasCount + 1
        } else {
            plan.completedKhatmasCount
        }
        return plan.copy(
            startPage = 1,
            currentPage = 1,
            startDateMillis = nowMillis,
            completedTodayDateKey = "",
            completedDaysCount = 0,
            completedKhatmasCount = totalCompleted
        )
    }
}
