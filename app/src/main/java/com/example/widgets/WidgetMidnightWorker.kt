package com.example.widgets

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Battery-friendly background scheduler that refreshes all Noor Islam AppWidgets
 * right after midnight (00:01) to roll over daily Ayah, Hadith, Sunnah, Hijri date,
 * and fasting reminders — plus a gentle periodic safety refresh every 3 hours
 * for smart time-of-day Adhkar and prayer countdown arcs.
 */
class WidgetMidnightWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            NoorWidgetUpdater.refreshAllWidgets(applicationContext)
            WidgetMidnightScheduler.scheduleNextMidnightRefresh(applicationContext)
            Result.success()
        } catch (_: Throwable) {
            Result.retry()
        }
    }
}

object WidgetMidnightScheduler {
    private const val MIDNIGHT_WORK_NAME = "noor_widget_midnight_refresh"
    private const val PERIODIC_WORK_NAME = "noor_widget_periodic_refresh"

    fun millisUntilNextMidnight(): Long {
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 1)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (next.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }

    fun scheduleNextMidnightRefresh(context: Context) {
        runCatching {
            val delayMs = millisUntilNextMidnight()
            val request = OneTimeWorkRequestBuilder<WidgetMidnightWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                MIDNIGHT_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }

    fun ensureScheduled(context: Context) {
        runCatching {
            val appCtx = context.applicationContext
            scheduleNextMidnightRefresh(appCtx)
            val periodic = PeriodicWorkRequestBuilder<WidgetMidnightWorker>(3, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(appCtx).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodic
            )
        }
    }
}
