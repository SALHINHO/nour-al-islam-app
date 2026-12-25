package com.example.data.remote

import com.example.data.model.PrayerCalculationConfig
import com.example.data.model.PrayerSchedule
import com.example.data.model.PrayerTimeEntry
import com.example.data.model.PresetCity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * 100% Offline PrayerRepository backed by OfflinePrayerCalculator.
 */
class PrayerRepository {

    val presetCities = listOf(
        // الحرمين والخليج
        PresetCity("مكة المكرمة", 21.4225, 39.8262, "Asia/Riyadh"),
        PresetCity("المدينة المنورة", 24.4672, 39.6111, "Asia/Riyadh"),
        PresetCity("الرياض", 24.7136, 46.6753, "Asia/Riyadh"),
        PresetCity("جدة", 21.4858, 39.1925, "Asia/Riyadh"),
        PresetCity("الدمام", 26.4207, 50.0888, "Asia/Riyadh"),
        PresetCity("أبها", 18.2164, 42.5053, "Asia/Riyadh"),
        PresetCity("دبي", 25.2048, 55.2708, "Asia/Dubai"),
        PresetCity("أبوظبي", 24.4539, 54.3773, "Asia/Dubai"),
        PresetCity("الشارقة", 25.3463, 55.4209, "Asia/Dubai"),
        PresetCity("الدوحة", 25.2854, 51.5310, "Asia/Qatar"),
        PresetCity("الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        PresetCity("المنامة", 26.2285, 50.5860, "Asia/Bahrain"),
        PresetCity("مسقط", 23.5880, 58.3829, "Asia/Muscat"),
        PresetCity("صنعاء", 15.3694, 44.1910, "Asia/Aden"),
        PresetCity("عدن", 12.7855, 45.0187, "Asia/Aden"),
        // بلاد الشام والعراق
        PresetCity("القدس الشريف", 31.7683, 35.2137, "Asia/Jerusalem"),
        PresetCity("غزة", 31.5017, 34.4668, "Asia/Gaza"),
        PresetCity("عمّان", 31.9454, 35.9284, "Asia/Amman"),
        PresetCity("دمشق", 33.5138, 36.2765, "Asia/Damascus"),
        PresetCity("حلب", 36.2021, 37.1343, "Asia/Damascus"),
        PresetCity("بيروت", 33.8938, 35.5018, "Asia/Beirut"),
        PresetCity("بغداد", 33.3152, 44.3661, "Asia/Baghdad"),
        PresetCity("البصرة", 30.5085, 47.7804, "Asia/Baghdad"),
        PresetCity("أربيل", 36.1911, 44.0092, "Asia/Baghdad"),
        // مصر وشمال أفريقيا والسودان
        PresetCity("القاهرة", 30.0444, 31.2357, "Africa/Cairo"),
        PresetCity("الإسكندرية", 31.2001, 29.9187, "Africa/Cairo"),
        PresetCity("المنصورة", 31.0409, 31.3785, "Africa/Cairo"),
        PresetCity("الخرطوم", 15.5007, 32.5599, "Africa/Khartoum"),
        PresetCity("طرابلس", 32.8872, 13.1913, "Africa/Tripoli"),
        PresetCity("تونس", 36.8065, 10.1815, "Africa/Tunis"),
        PresetCity("الجزائر", 36.7538, 3.0588, "Africa/Algiers"),
        PresetCity("الرباط", 34.0209, -6.8416, "Africa/Casablanca"),
        PresetCity("الدار البيضاء", 33.5731, -7.5898, "Africa/Casablanca"),
        PresetCity("مراكش", 31.6295, -7.9811, "Africa/Casablanca"),
        // تركيا وآسيا وأوروبا وأمريكا
        PresetCity("إسطنبول", 41.0082, 28.9784, "Europe/Istanbul"),
        PresetCity("أنقرة", 39.9334, 32.8597, "Europe/Istanbul"),
        PresetCity("كوالالمبور", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        PresetCity("جاكرتا", -6.2088, 106.8456, "Asia/Jakarta"),
        PresetCity("كراتشي", 24.8607, 67.0011, "Asia/Karachi"),
        PresetCity("لندن", 51.5072, -0.1276, "Europe/London"),
        PresetCity("باريس", 48.8566, 2.3522, "Europe/Paris"),
        PresetCity("برلين", 52.5200, 13.4050, "Europe/Berlin"),
        PresetCity("نيويورك", 40.7128, -74.0060, "America/New_York"),
        PresetCity("تورنتو", 43.6532, -79.3832, "America/Toronto"),
        PresetCity("سيدني", -33.8688, 151.2093, "Australia/Sydney")
    )

    fun getOfflinePrayerSchedule(
        latitude: Double,
        longitude: Double,
        cityName: String,
        timeZoneId: String,
        config: PrayerCalculationConfig = PrayerCalculationConfig(),
        isGpsLocation: Boolean = false
    ): PrayerSchedule {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val cal = Calendar.getInstance(tz)
        val entries = OfflinePrayerCalculator.calculateDayPrayers(
            calendar = cal,
            latitude = latitude,
            longitude = longitude,
            timeZoneId = timeZoneId,
            config = config
        )
        val hijri = OfflinePrayerCalculator.formatOfflineHijriDate(cal, config.hijriDayOffset)
        val gregorianFormat = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("ar")).apply {
            timeZone = tz
        }

        return PrayerSchedule(
            cityName = cityName,
            hijriDateFormatted = hijri,
            gregorianReadable = gregorianFormat.format(cal.time),
            entries = entries,
            latitude = latitude,
            longitude = longitude,
            timeZoneId = timeZoneId,
            resolvedMethodLabel = config.resolvedMethodDisplayLabel(latitude, longitude),
            isGpsLocation = isGpsLocation
        )
    }

    data class NextPrayerCountdown(
        val nextPrayer: PrayerTimeEntry,
        val remainingSeconds: Long
    )

    fun computeNextPrayer(
        schedule: PrayerSchedule,
        nowMillis: Long = System.currentTimeMillis(),
        config: PrayerCalculationConfig = PrayerCalculationConfig()
    ): NextPrayerCountdown? {
        val prayers = schedule.entries.filter { !it.isSunrise }
        if (prayers.isEmpty()) return null

        val tz = TimeZone.getTimeZone(schedule.timeZoneId)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val nowSecondsOfDay =
            cal.get(Calendar.HOUR_OF_DAY) * 3600L +
                cal.get(Calendar.MINUTE) * 60L +
                cal.get(Calendar.SECOND)

        for (entry in prayers) {
            val targetSeconds = entry.hour * 3600L + entry.minute * 60L
            if (targetSeconds > nowSecondsOfDay) {
                return NextPrayerCountdown(entry, targetSeconds - nowSecondsOfDay)
            }
        }

        // Tomorrow's Fajr
        val tomorrowCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrowFajr = OfflinePrayerCalculator.calculateDayPrayers(
            calendar = tomorrowCal,
            latitude = schedule.latitude,
            longitude = schedule.longitude,
            timeZoneId = schedule.timeZoneId,
            config = config
        ).firstOrNull { it.key == "Fajr" } ?: prayers.first()

        val fajrSeconds = tomorrowFajr.hour * 3600L + tomorrowFajr.minute * 60L
        val secondsUntilTomorrowFajr = (24L * 3600L - nowSecondsOfDay) + fajrSeconds
        return NextPrayerCountdown(tomorrowFajr, secondsUntilTomorrowFajr)
    }
}
