package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.example.data.local.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult: PendingResult? = goAsync()
        val appContext = context.applicationContext
        val prayerKey = intent.getStringExtra(PrayerNotificationScheduler.EXTRA_PRAYER_KEY) ?: "Fajr"
        val prayerName = intent.getStringExtra(PrayerNotificationScheduler.EXTRA_PRAYER_NAME) ?: "الصلاة"
        val prayerTime = intent.getStringExtra(PrayerNotificationScheduler.EXTRA_PRAYER_TIME) ?: ""
        val cityName = intent.getStringExtra(PrayerNotificationScheduler.EXTRA_CITY_NAME) ?: "مكة المكرمة"
        val isPreReminder = intent.getBooleanExtra(PrayerNotificationScheduler.EXTRA_IS_PRE_REMINDER, false)
        val reminderMinutes = intent.getIntExtra(PrayerNotificationScheduler.EXTRA_REMINDER_MINUTES, 5)
        val adhanAtMillis = intent.getLongExtra(PrayerNotificationScheduler.EXTRA_ADHAN_TRIGGER_MILLIS, 0L)

        val isFridayKahf = intent.getBooleanExtra(PrayerNotificationScheduler.EXTRA_IS_FRIDAY_KAHF, false)

        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = runCatching {
            powerManager?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "NoorIslam:PrayerAlarmWakeLock"
            )?.apply {
                setReferenceCounted(false)
                acquire(15_000L)
            }
        }.getOrNull()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(appContext)
                val enabled = runCatching { prefs.appNotificationsEnabled.first() }.getOrDefault(true)
                val alertSettings = runCatching { prefs.prayerAlertSettings.first() }
                    .getOrDefault(com.example.data.model.PrayerAlertSettings())
                if (enabled) {
                    if (isFridayKahf) {
                        val kahfEnabled = runCatching { prefs.fridayKahfAlertEnabled.first() }.getOrDefault(true)
                        if (kahfEnabled) {
                            PrayerNotificationScheduler.postFridayKahfNotification(appContext)
                            PrayerNotificationScheduler.scheduleFridayKahfReminder(appContext)
                        }
                    } else if (isPreReminder) {
                        val remainingMs = if (adhanAtMillis > 0L) {
                            adhanAtMillis - System.currentTimeMillis()
                        } else {
                            reminderMinutes * 60_000L
                        }
                        if (alertSettings.isPreReminderEnabledFor(prayerKey) && remainingMs > 30_000L) {
                            val accurateMinutes = ((remainingMs + 30_000L) / 60_000L)
                                .toInt()
                                .coerceAtLeast(1)
                            PrayerNotificationScheduler.postPrePrayerReminder(
                                context = appContext,
                                prayerKey = prayerKey,
                                arabicName = prayerName,
                                time24 = prayerTime,
                                cityName = cityName,
                                minutesBefore = accurateMinutes
                            )
                        }
                    } else {
                        val mode = alertSettings.modeFor(prayerKey)
                        if (mode != com.example.data.model.PrayerAlertMode.OFF) {
                            PrayerNotificationScheduler.postPrayerNotification(
                                context = appContext,
                                prayerKey = prayerKey,
                                arabicName = prayerName,
                                time24 = prayerTime,
                                cityName = cityName,
                                isSilent = mode == com.example.data.model.PrayerAlertMode.SILENT,
                                vibrate = alertSettings.vibrateOnAdhan
                            )
                        }
                    }
                }
                val isStalePreReminder = isPreReminder && adhanAtMillis > 0L &&
                    (adhanAtMillis - System.currentTimeMillis()) < -60_000L
                if ((!isPreReminder && !isFridayKahf) || isStalePreReminder) {
                    PrayerNotificationScheduler.scheduleAllPrayers(appContext)
                }
                com.example.widgets.NoorWidgetUpdater.refreshAllWidgets(appContext)
            } finally {
                runCatching {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                }
                pendingResult?.finish()
            }
        }
    }
}
