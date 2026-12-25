package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerAlertSettings
import com.example.data.model.PrayerCalculationConfig
import com.example.data.model.PrayerTimeEntry
import com.example.data.remote.OfflinePrayerCalculator
import com.example.data.remote.PrayerRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar
import java.util.TimeZone

data class ScheduledPrayerAlarm(
    val prayerKey: String,
    val arabicName: String,
    val time24: String,
    val cityName: String,
    val triggerAtMillis: Long,
    val requestCode: Int
)

data class PrayerNotificationContent(
    val prayerKey: String,
    val title: String,
    val shortText: String,
    val expandedBody: String,
    val hadithText: String
)

object PrayerNotificationScheduler {

    const val CHANNEL_ID = "prayer_times_channel"
    const val CHANNEL_NO_VIBRATE_ID = "prayer_times_no_vibrate_channel"
    const val CHANNEL_SILENT_ID = "prayer_times_silent_channel"
    const val CHANNEL_PRE_PRAYER_ID = "pre_prayer_alert_channel"
    private const val LEGACY_CHANNEL_PRE_PRAYER_ID = "pre_prayer_quiet_channel"
    const val CHANNEL_FRIDAY_KAHF_ID = "friday_kahf_channel"
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_PRAYER_TIME = "extra_prayer_time"
    const val EXTRA_CITY_NAME = "extra_city_name"
    const val EXTRA_IS_PRE_REMINDER = "extra_is_pre_reminder"
    const val EXTRA_REMINDER_MINUTES = "extra_reminder_minutes"
    const val EXTRA_ADHAN_TRIGGER_MILLIS = "extra_adhan_trigger_millis"
    const val EXTRA_IS_FRIDAY_KAHF = "extra_is_friday_kahf"

    private const val FRIDAY_KAHF_REQUEST_CODE = 2201
    private const val FRIDAY_KAHF_NOTIFICATION_ID = 3201
    private val scheduleMutex = Mutex()

    private val PRAYER_REQUEST_CODES = mapOf(
        "Fajr" to 2001,
        "Dhuhr" to 2002,
        "Asr" to 2003,
        "Maghrib" to 2004,
        "Isha" to 2005
    )

    private val PRE_PRAYER_REQUEST_CODES = mapOf(
        "Fajr" to 2101,
        "Dhuhr" to 2102,
        "Asr" to 2103,
        "Maghrib" to 2104,
        "Isha" to 2105
    )

    private val PRAYER_NOTIFICATION_IDS = mapOf(
        "Fajr" to 3001,
        "Dhuhr" to 3002,
        "Asr" to 3003,
        "Maghrib" to 3004,
        "Isha" to 3005
    )

    private val PRE_PRAYER_NOTIFICATION_IDS = mapOf(
        "Fajr" to 3101,
        "Dhuhr" to 3102,
        "Asr" to 3103,
        "Maghrib" to 3104,
        "Isha" to 3105
    )

    private val PRAYER_HADITHS = mapOf(
        "Fajr" to "قال رسول الله (صلى الله عليه وسلم): «مَن صَلَّى الصُّبْحَ في جَماعةٍ فَهو في ذِمَّةِ اللهِ» (رواه مسلم).",
        "Dhuhr" to "قال رسول الله (صلى الله عليه وسلم) في وقت الظهر: «إِنَّهَا سَاعَةٌ تُفْتَحُ فِيهَا أَبْوَابُ السَّمَاءِ، فَأُحِبُّ أَنْ يَصْعَدَ لِي فِيهَا عَمَلٌ صَالِحٌ» (رواه الترمذي).",
        "Asr" to "قال رسول الله (صلى الله عليه وسلم): «مَن تَرَكَ صَلَاةَ العَصْرِ فَقَدْ حَبِطَ عَمَلُهُ» (رواه البخاري).",
        "Maghrib" to "قال رسول الله (صلى الله عليه وسلم): «لَا تَزَالُ أُمَّتِي بِخَيْرٍ -أَوْ عَلَى الْفِطْرَةِ- مَا لَمْ يُؤَخِّرُوا الْمَغْرِبَ إِلَى أَنْ تَشْتَبِكَ النُّجُومُ» (رواه أبو داود وأحمد).",
        "Isha" to "قال رسول الله (صلى الله عليه وسلم): «مَنْ صَلَّى الْعِشَاءَ فِي جَمَاعَةٍ فَكَأَنَّمَا قَامَ نِصْفَ اللَّيْلِ» (رواه مسلم)."
    )

    private val PRAYER_OPENERS = mapOf(
        "Fajr" to "أشرق يومك بنور الفجر والسكينة",
        "Dhuhr" to "استراحة الروح في منتصف النهار",
        "Asr" to "اغتنم صلاة العصر، فهي الصلاة الوسطى",
        "Maghrib" to "عند غروب الشمس، أقبل على ربك بالذكر والدعاء",
        "Isha" to "اختم يومك بنور الطمأنينة والخشوع"
    )

    private val PRAYER_COLORS = mapOf(
        "Fajr" to 0xFF1D4E5F.toInt(),
        "Dhuhr" to 0xFF8C6D1F.toInt(),
        "Asr" to 0xFF6B5326.toInt(),
        "Maghrib" to 0xFF7B3E2F.toInt(),
        "Isha" to 0xFF163A30.toInt()
    )

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return runCatching { powerManager.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(false)
    }

    fun areNotificationsGranted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun buildPrayerNotificationContent(
        prayerKey: String,
        arabicName: String,
        time24: String,
        cityName: String
    ): PrayerNotificationContent {
        val hadith = PRAYER_HADITHS[prayerKey] ?: PRAYER_HADITHS.getValue("Fajr")
        val opener = PRAYER_OPENERS[prayerKey] ?: "أقبل إلى الصلاة بطمأنينة"
        val title = "حان الآن موعد صلاة $arabicName"
        val shortText = "$opener • (صلى الله عليه وسلم)"
        val expandedBody = buildString {
            append("﴿ حَيَّ عَلَى الصَّلَاةِ • حَيَّ عَلَى الْفَلَاحِ ﴾\n")
            append("$opener\n")
            append("────────────────\n")
            append("(صلى الله عليه وسلم)\n")
            append(hadith)
            append("\n────────────────\n")
            append("📍 $cityName  •  ⏰ الأذان الساعة $time24")
        }
        return PrayerNotificationContent(
            prayerKey = prayerKey,
            title = title,
            shortText = shortText,
            expandedBody = expandedBody,
            hadithText = hadith
        )
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "إشعارات مواقيت الصلاة",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "تنبيهات دخول وقت صلوات الفجر والظهر والعصر والمغرب والعشاء"
                    enableVibration(true)
                    enableLights(true)
                    setSound(soundUri, audioAttrs)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }

            if (manager.getNotificationChannel(CHANNEL_NO_VIBRATE_ID) == null) {
                val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val channel = NotificationChannel(
                    CHANNEL_NO_VIBRATE_ID,
                    "إشعارات الصلاة (بدون اهتزاز)",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "تنبيهات دخول وقت الصلاة بصوت دون اهتزاز"
                    enableVibration(false)
                    enableLights(true)
                    setSound(soundUri, audioAttrs)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }

            if (manager.getNotificationChannel(CHANNEL_SILENT_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_SILENT_ID,
                    "إشعارات الصلاة الصامتة",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "عرض إشعار دخول وقت الصلاة على الشاشة بدون صوت أو اهتزاز"
                    enableVibration(false)
                    setSound(null, null)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }

            runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_PRE_PRAYER_ID) }
            if (manager.getNotificationChannel(CHANNEL_PRE_PRAYER_ID) == null) {
                val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val preChannel = NotificationChannel(
                    CHANNEL_PRE_PRAYER_ID,
                    "تنبيه قبل الأذان",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "تذكير دقيق قبل موعد الأذان للاستعداد للصلاة"
                    enableVibration(true)
                    enableLights(true)
                    setSound(soundUri, audioAttrs)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(preChannel)
            }

            if (manager.getNotificationChannel(CHANNEL_FRIDAY_KAHF_ID) == null) {
                val kahfChannel = NotificationChannel(
                    CHANNEL_FRIDAY_KAHF_ID,
                    "تذكير سورة الكهف يوم الجمعة",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "تذكير أسبوعي بقراءة سورة الكهف والصلاة على النبي يوم الجمعة"
                    enableVibration(true)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(kahfChannel)
            }
        }
    }

    /**
     * Pure calculation of the next occurrence of each of the 5 daily prayers (Fajr..Isha)
     * strictly after [nowMillis] + 5 seconds.
     */
    fun computeUpcomingPrayerAlarms(
        latitude: Double,
        longitude: Double,
        timeZoneId: String,
        cityName: String,
        nowMillis: Long = System.currentTimeMillis(),
        config: PrayerCalculationConfig = PrayerCalculationConfig()
    ): List<ScheduledPrayerAlarm> {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val todayCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }

        val todayPrayers = OfflinePrayerCalculator.calculateDayPrayers(
            calendar = todayCal,
            latitude = latitude,
            longitude = longitude,
            timeZoneId = timeZoneId,
            config = config
        ).filter { !it.isSunrise }

        val tomorrowPrayers = OfflinePrayerCalculator.calculateDayPrayers(
            calendar = tomorrowCal,
            latitude = latitude,
            longitude = longitude,
            timeZoneId = timeZoneId,
            config = config
        ).filter { !it.isSunrise }

        val results = mutableListOf<ScheduledPrayerAlarm>()
        val minTrigger = nowMillis + 5_000L

        for ((key, requestCode) in PRAYER_REQUEST_CODES) {
            val todayEntry = todayPrayers.firstOrNull { it.key == key }
            val tomorrowEntry = tomorrowPrayers.firstOrNull { it.key == key }

            val todayMillis = todayEntry?.let { entryToMillis(todayCal, it, tz) } ?: Long.MIN_VALUE
            val chosenPair: Pair<PrayerTimeEntry, Long>? = when {
                todayEntry != null && todayMillis > minTrigger -> todayEntry to todayMillis
                tomorrowEntry != null -> tomorrowEntry to entryToMillis(tomorrowCal, tomorrowEntry, tz)
                else -> null
            }

            if (chosenPair != null) {
                val (entry, triggerMillis) = chosenPair
                results.add(
                    ScheduledPrayerAlarm(
                        prayerKey = entry.key,
                        arabicName = entry.arabicName,
                        time24 = entry.time24,
                        cityName = cityName,
                        triggerAtMillis = triggerMillis,
                        requestCode = requestCode
                    )
                )
            }
        }
        return results.sortedBy { it.triggerAtMillis }
    }

    private fun entryToMillis(baseCal: Calendar, entry: PrayerTimeEntry, tz: TimeZone): Long {
        return Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, baseCal.get(Calendar.YEAR))
            set(Calendar.MONTH, baseCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, baseCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, entry.hour)
            set(Calendar.MINUTE, entry.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /**
     * Schedules all 5 upcoming daily prayer alarms. Uses exact allow-while-idle alarms when
     * permitted, and ALWAYS falls back to permission-free [AlarmManager.setAndAllowWhileIdle]
     * (never calling permission-gated setAlarmClock when canScheduleExactAlarms() is false)
     * so prayer notifications are guaranteed to fire on Android 12–16.
     */
    suspend fun scheduleAllPrayers(context: Context): Int = scheduleMutex.withLock {
        val appContext = context.applicationContext
        val prefs = UserPreferencesRepository(appContext)
        val enabled = runCatching { prefs.appNotificationsEnabled.first() }.getOrDefault(true)
        if (!enabled) {
            cancelAllPrayers(appContext)
            cancelFridayKahfReminder(appContext)
            return@withLock 0
        }

        ensureChannel(appContext)

        val fridayKahfEnabled = runCatching { prefs.fridayKahfAlertEnabled.first() }.getOrDefault(true)
        if (fridayKahfEnabled) {
            scheduleFridayKahfReminder(appContext)
        } else {
            cancelFridayKahfReminder(appContext)
        }

        val savedLoc = runCatching { prefs.savedLocation.first() }.getOrNull()
        val calcConfig = runCatching { prefs.prayerCalcConfig.first() }.getOrDefault(PrayerCalculationConfig())
        val alertSettings = runCatching { prefs.prayerAlertSettings.first() }.getOrDefault(PrayerAlertSettings())
        val defaultMakkah = PrayerRepository().presetCities.first()
        val lat = savedLoc?.latitude ?: defaultMakkah.latitude
        val lon = savedLoc?.longitude ?: defaultMakkah.longitude
        val tzId = savedLoc?.timeZoneId ?: defaultMakkah.timeZoneId
        val cityName = savedLoc?.cityName ?: defaultMakkah.arabicName

        val alarms = computeUpcomingPrayerAlarms(
            latitude = lat,
            longitude = lon,
            timeZoneId = tzId,
            cityName = cityName,
            config = calcConfig
        )

        val reminderMinutes = runCatching { prefs.prePrayerReminderMinutes.first() }.getOrDefault(5)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return 0
        val canExact = canScheduleExactAlarms(appContext)
        val nowMillis = System.currentTimeMillis()

        var scheduledCount = 0
        for (alarm in alarms) {
            val pendingIntent = buildAlarmPendingIntent(appContext, alarm, isPreReminder = false, reminderMinutes = 0)
            runCatching { alarmManager.cancel(pendingIntent) }

            val prayerMode = alertSettings.modeFor(alarm.prayerKey)
            if (prayerMode != PrayerAlertMode.OFF) {
                if (scheduleAlarmPrecisely(alarmManager, alarm.triggerAtMillis, pendingIntent, canExact)) {
                    scheduledCount++
                }
            }

            // Pre-prayer reminder (exact alarm when permitted so it fires BEFORE adhan, never after)
            val preRequestCode = PRE_PRAYER_REQUEST_CODES[alarm.prayerKey]
            if (preRequestCode != null) {
                val preIntent = buildAlarmPendingIntent(
                    appContext,
                    alarm.copy(requestCode = preRequestCode),
                    isPreReminder = true,
                    reminderMinutes = reminderMinutes
                )
                runCatching { alarmManager.cancel(preIntent) }
                if (reminderMinutes > 0 && alertSettings.isPreReminderEnabledFor(alarm.prayerKey)) {
                    val preTriggerMillis = alarm.triggerAtMillis - reminderMinutes * 60_000L
                    if (preTriggerMillis > nowMillis + 5_000L) {
                        scheduleAlarmPrecisely(alarmManager, preTriggerMillis, preIntent, canExact)
                    }
                }
            }
        }
        return@withLock scheduledCount
    }

    private fun scheduleAlarmPrecisely(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent,
        canExact: Boolean
    ): Boolean {
        val exactSucceeded = if (canExact) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                true
            }.getOrDefault(false)
        } else {
            false
        }
        if (exactSucceeded) return true
        return runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
            true
        }.getOrDefault(false)
    }

    fun computeNextFridayKahfTriggerMillis(
        nowMillis: Long = System.currentTimeMillis(),
        timeZoneId: String = TimeZone.getDefault().id
    ): Long {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysUntilFriday = (Calendar.FRIDAY - cal.get(Calendar.DAY_OF_WEEK) + 7) % 7
        cal.add(Calendar.DAY_OF_YEAR, daysUntilFriday)
        if (cal.timeInMillis <= nowMillis + 10_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 7)
        }
        return cal.timeInMillis
    }

    fun scheduleFridayKahfReminder(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appContext, PrayerAlarmReceiver::class.java).apply {
            data = Uri.parse("noorislam://friday/kahf")
            putExtra(EXTRA_IS_FRIDAY_KAHF, true)
        }
        val pi = PendingIntent.getBroadcast(
            appContext,
            FRIDAY_KAHF_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { alarmManager.cancel(pi) }
        val triggerAt = computeNextFridayKahfTriggerMillis()
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pi
            )
        }
    }

    fun cancelFridayKahfReminder(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appContext, PrayerAlarmReceiver::class.java).apply {
            data = Uri.parse("noorislam://friday/kahf")
        }
        val pi = PendingIntent.getBroadcast(
            appContext,
            FRIDAY_KAHF_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            runCatching { alarmManager.cancel(pi) }
            pi.cancel()
        }
    }

    fun cancelAllPrayers(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        for ((key, requestCode) in PRAYER_REQUEST_CODES) {
            val intent = Intent(appContext, PrayerAlarmReceiver::class.java).apply {
                data = Uri.parse("noorislam://prayer/$key")
            }
            val pi = PendingIntent.getBroadcast(
                appContext,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
        for ((key, requestCode) in PRE_PRAYER_REQUEST_CODES) {
            val intent = Intent(appContext, PrayerAlarmReceiver::class.java).apply {
                data = Uri.parse("noorislam://pre_prayer/$key")
            }
            val pi = PendingIntent.getBroadcast(
                appContext,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        alarm: ScheduledPrayerAlarm,
        isPreReminder: Boolean,
        reminderMinutes: Int
    ): PendingIntent {
        val scheme = if (isPreReminder) "pre_prayer" else "prayer"
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            data = Uri.parse("noorislam://$scheme/${alarm.prayerKey}")
            putExtra(EXTRA_PRAYER_KEY, alarm.prayerKey)
            putExtra(EXTRA_PRAYER_NAME, alarm.arabicName)
            putExtra(EXTRA_PRAYER_TIME, alarm.time24)
            putExtra(EXTRA_CITY_NAME, alarm.cityName)
            putExtra(EXTRA_IS_PRE_REMINDER, isPreReminder)
            putExtra(EXTRA_REMINDER_MINUTES, reminderMinutes)
            putExtra(EXTRA_ADHAN_TRIGGER_MILLIS, alarm.triggerAtMillis)
        }
        return PendingIntent.getBroadcast(
            context,
            alarm.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun postPrayerNotification(
        context: Context,
        prayerKey: String,
        arabicName: String,
        time24: String,
        cityName: String,
        isSilent: Boolean = false,
        vibrate: Boolean = true
    ): Boolean {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }

        ensureChannel(appContext)

        val content = buildPrayerNotificationContent(
            prayerKey = prayerKey,
            arabicName = arabicName,
            time24 = time24,
            cityName = cityName
        )

        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            appContext,
            3100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val targetChannelId = when {
            isSilent -> CHANNEL_SILENT_ID
            !vibrate -> CHANNEL_NO_VIBRATE_ID
            else -> CHANNEL_ID
        }

        val notification = NotificationCompat.Builder(appContext, targetChannelId)
            .setSmallIcon(R.drawable.ic_prayer_notification)
            .setColor(PRAYER_COLORS[prayerKey] ?: 0xFF0F4C3A.toInt())
            .setContentTitle(content.title)
            .setContentText(content.shortText)
            .setSubText("$cityName • $time24")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle("✦ ${content.title} ✦")
                    .bigText(content.expandedBody)
                    .setSummaryText("نور الإسلام • $cityName • $time24")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (isSilent) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_ALARM)
            .apply {
                if (isSilent) {
                    setSilent(true)
                } else if (vibrate) {
                    setDefaults(NotificationCompat.DEFAULT_ALL)
                } else {
                    setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_LIGHTS)
                }
            }
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        val notifId = PRAYER_NOTIFICATION_IDS[prayerKey] ?: 3010
        manager.notify(notifId, notification)
        return true
    }

    fun postPrePrayerReminder(
        context: Context,
        prayerKey: String,
        arabicName: String,
        time24: String,
        cityName: String,
        minutesBefore: Int
    ): Boolean {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        ensureChannel(appContext)

        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            appContext,
            3200,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val remainingPhrase = when (minutesBefore) {
            1 -> "تبقّت دقيقة واحدة"
            2 -> "تبقّت دقيقتان"
            in 3..10 -> "تبقّت $minutesBefore دقائق"
            else -> "تبقّت $minutesBefore دقيقة"
        }
        val body = "$remainingPhrase على أذان $arabicName ($time24) في $cityName — تهيّأ للوضوء والصلاة."
        val notification = NotificationCompat.Builder(appContext, CHANNEL_PRE_PRAYER_ID)
            .setSmallIcon(R.drawable.ic_prayer_notification)
            .setColor(PRAYER_COLORS[prayerKey] ?: 0xFF2E5A4C.toInt())
            .setContentTitle("اقترب أذان $arabicName")
            .setContentText(body)
            .setSubText("$cityName • $time24")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        manager.notify(PRE_PRAYER_NOTIFICATION_IDS[prayerKey] ?: 3110, notification)
        return true
    }

    fun postFridayKahfNotification(context: Context): Boolean {
        val appContext = context.applicationContext
        if (!areNotificationsGranted(appContext)) return false
        ensureChannel(appContext)

        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            appContext,
            3250,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = "جمعة مباركة! لا تنسَ قراءة سورة الكهف، فهي نور ما بين الجمعتين، وأكثر من الصلاة على النبي (صلى الله عليه وسلم)."
        val notification = NotificationCompat.Builder(appContext, CHANNEL_FRIDAY_KAHF_ID)
            .setSmallIcon(R.drawable.ic_prayer_notification)
            .setColor(0xFF0F4C3A.toInt())
            .setContentTitle("تذكير يوم الجمعة • سورة الكهف")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        manager.notify(FRIDAY_KAHF_NOTIFICATION_ID, notification)
        return true
    }

    fun postTestAdhanNotification(context: Context, cityName: String = "مكة المكرمة"): Boolean {
        val cal = Calendar.getInstance()
        val timeText = String.format(
            java.util.Locale.ENGLISH,
            "%02d:%02d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
        return postPrayerNotification(
            context = context,
            prayerKey = "Dhuhr",
            arabicName = "تجربة الأذان",
            time24 = timeText,
            cityName = cityName,
            isSilent = false,
            vibrate = true
        )
    }
}
