package com.example.data.remote

import android.os.Build
import com.example.data.model.HighLatitudeRule
import com.example.data.model.PrayerCalculationConfig
import com.example.data.model.PrayerTimeEntry
import com.example.data.model.toArabicDigits
import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure Kotlin 100% offline astronomical prayer times & Hijri date calculator.
 * Supports multiple global calculation authorities, Asr madhab (Shafi'i/Hanafi),
 * high-latitude rules, Ramadan Isha adjustment, per-prayer minute offsets, and Hijri adjustment.
 */
object OfflinePrayerCalculator {

    private val HIJRI_MONTHS_AR = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val ARABIC_WEEKDAYS = mapOf(
        Calendar.SATURDAY to "السبت",
        Calendar.SUNDAY to "الأحد",
        Calendar.MONDAY to "الإثنين",
        Calendar.TUESDAY to "الثلاثاء",
        Calendar.WEDNESDAY to "الأربعاء",
        Calendar.THURSDAY to "الخميس",
        Calendar.FRIDAY to "الجمعة"
    )

    fun calculateDayPrayers(
        calendar: Calendar,
        latitude: Double,
        longitude: Double,
        timeZoneId: String,
        config: PrayerCalculationConfig = PrayerCalculationConfig()
    ): List<PrayerTimeEntry> {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val localCal = (calendar.clone() as Calendar).apply { timeZone = tz }

        val year = localCal.get(Calendar.YEAR)
        val month = localCal.get(Calendar.MONTH) + 1
        val day = localCal.get(Calendar.DAY_OF_MONTH)
        val tzHours = tz.getOffset(localCal.timeInMillis) / 3600000.0

        val effectiveMethod = config.resolvedMethod(latitude, longitude)
        val fajrAngle = effectiveMethod.fajrAngle
        val ishaAngle = effectiveMethod.ishaAngle
        val fixedIshaMin = if (
            effectiveMethod.ramadanIshaFixedMinutes != null &&
            isHijriRamadan(localCal, config.hijriDayOffset)
        ) {
            effectiveMethod.ramadanIshaFixedMinutes
        } else {
            effectiveMethod.ishaFixedMinutes
        }
        val asrShadowFactor = config.asrMadhab.shadowFactor

        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)

        var fajr = 5.0
        var sunrise = 6.0
        var dhuhr = 12.0
        var asr = 15.0
        var sunset = 18.0
        var isha = 19.5

        // Two-pass iterative refinement for high precision
        repeat(2) {
            val tFajr = fajr / 24.0
            val tSunrise = sunrise / 24.0
            val tDhuhr = dhuhr / 24.0
            val tAsr = asr / 24.0
            val tSunset = sunset / 24.0
            val tIsha = isha / 24.0

            dhuhr = computeMidDay(jd + tDhuhr)
            sunrise = dhuhr - computeHourAngle(jd + tSunrise, 0.833, latitude)
            sunset = dhuhr + computeHourAngle(jd + tSunset, 0.833, latitude)
            asr = dhuhr + computeAsrTime(jd + tAsr, asrShadowFactor, latitude)

            val nightDuration = fixHour((sunrise + 24.0) - sunset)

            val fajrOffset = computeAngleOffsetOrHighLat(
                jd = jd + tFajr,
                angle = fajrAngle,
                lat = latitude,
                nightHours = nightDuration,
                rule = config.highLatitudeRule
            )
            fajr = dhuhr - fajrOffset

            isha = if (fixedIshaMin != null) {
                sunset + fixedIshaMin / 60.0
            } else {
                val ishaOffset = computeAngleOffsetOrHighLat(
                    jd = jd + tIsha,
                    angle = ishaAngle ?: 17.0,
                    lat = latitude,
                    nightHours = nightDuration,
                    rule = config.highLatitudeRule
                )
                dhuhr + ishaOffset
            }

            // Guarantee high-latitude sanity bounds relative to sunrise/sunset
            val maxNightPortion = nightPortion(fajrAngle, config.highLatitudeRule) * nightDuration
            if (fixHour(sunrise - fajr) > maxNightPortion && nightDuration > 0.1) {
                fajr = sunrise - maxNightPortion
            }
            if (fixedIshaMin == null && ishaAngle != null) {
                val maxIshaPortion = nightPortion(ishaAngle, config.highLatitudeRule) * nightDuration
                if (fixHour(isha - sunset) > maxIshaPortion && nightDuration > 0.1) {
                    isha = sunset + maxIshaPortion
                }
            }
        }

        val adjust = tzHours - longitude / 15.0
        val fajrLocal = fixHour(fajr + adjust)
        val sunriseLocal = fixHour(sunrise + adjust)
        val dhuhrLocal = fixHour(dhuhr + adjust)
        val asrLocal = fixHour(asr + adjust)
        val maghribLocal = fixHour(sunset + adjust)
        val ishaLocal = fixHour(isha + adjust)

        return listOf(
            toEntry("Fajr", "الفجر", fajrLocal, isSunrise = false, minuteOffset = config.offsetFor("Fajr")),
            toEntry("Sunrise", "الشروق", sunriseLocal, isSunrise = true, minuteOffset = config.offsetFor("Sunrise")),
            toEntry("Dhuhr", "الظهر", dhuhrLocal, isSunrise = false, minuteOffset = config.offsetFor("Dhuhr")),
            toEntry("Asr", "العصر", asrLocal, isSunrise = false, minuteOffset = config.offsetFor("Asr")),
            toEntry("Maghrib", "المغرب", maghribLocal, isSunrise = false, minuteOffset = config.offsetFor("Maghrib")),
            toEntry("Isha", "العشاء", ishaLocal, isSunrise = false, minuteOffset = config.offsetFor("Isha"))
        )
    }

    private fun isHijriRamadan(calendar: Calendar, dayOffset: Int): Boolean {
        val adjusted = (calendar.clone() as Calendar).apply {
            if (dayOffset != 0) add(Calendar.DAY_OF_YEAR, dayOffset.coerceIn(-2, 2))
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return runCatching {
                val hijrah = HijrahChronology.INSTANCE.date(
                    java.time.LocalDate.of(
                        adjusted.get(Calendar.YEAR),
                        adjusted.get(Calendar.MONTH) + 1,
                        adjusted.get(Calendar.DAY_OF_MONTH)
                    )
                )
                hijrah.get(ChronoField.MONTH_OF_YEAR) == 9
            }.getOrDefault(false)
        }
        return false
    }

    fun formatOfflineHijriDate(calendar: Calendar, dayOffset: Int = 0): String {
        val weekday = ARABIC_WEEKDAYS[calendar.get(Calendar.DAY_OF_WEEK)].orEmpty()
        val adjusted = (calendar.clone() as Calendar).apply {
            if (dayOffset != 0) add(Calendar.DAY_OF_YEAR, dayOffset.coerceIn(-2, 2))
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return try {
                val hijrah = HijrahChronology.INSTANCE.date(
                    java.time.LocalDate.of(
                        adjusted.get(Calendar.YEAR),
                        adjusted.get(Calendar.MONTH) + 1,
                        adjusted.get(Calendar.DAY_OF_MONTH)
                    )
                )
                val day = hijrah.get(ChronoField.DAY_OF_MONTH)
                val month = hijrah.get(ChronoField.MONTH_OF_YEAR)
                val year = hijrah.get(ChronoField.YEAR)
                val monthName = HIJRI_MONTHS_AR.getOrElse(month - 1) { "" }
                "$weekday ${day.toArabicDigits()} $monthName ${year.toArabicDigits()} هـ".trim()
            } catch (_: Exception) {
                fallbackHijri(adjusted, weekday)
            }
        }
        return fallbackHijri(adjusted, weekday)
    }

    private fun fallbackHijri(calendar: Calendar, weekday: String): String {
        val y = calendar.get(Calendar.YEAR)
        val m = calendar.get(Calendar.MONTH) + 1
        val d = calendar.get(Calendar.DAY_OF_MONTH)
        val jd = floor(julianDate(y, m, d)).toLong()
        val l = jd - 1948440L + 10632L
        val n = (l - 1L) / 10631L
        val l2 = l - 10631L * n + 354L
        val j = ((10985L - l2) / 5316L) * ((50L * l2) / 17719L) + (l2 / 5670L) * ((43L * l2) / 15238L)
        val l3 = l2 - ((30L - j) / 15L) * ((17719L * j) / 50L) - (j / 16L) * ((15238L * j) / 43L) + 29L
        val hMonth = ((24L * l3) / 709L).toInt()
        val hDay = (l3 - (709L * hMonth) / 24L).toInt()
        val hYear = (30L * n + j - 30L).toInt()
        val monthName = HIJRI_MONTHS_AR.getOrElse(hMonth - 1) { "" }
        return "$weekday ${hDay.toArabicDigits()} $monthName ${hYear.toArabicDigits()} هـ".trim()
    }

    private fun toEntry(
        key: String,
        arabicName: String,
        decimalHour: Double,
        isSunrise: Boolean,
        minuteOffset: Int = 0
    ): PrayerTimeEntry {
        val baseMinutes = kotlin.math.round(fixHour(decimalHour) * 60.0).toInt() + minuteOffset
        val totalMinutes = ((baseMinutes % (24 * 60)) + (24 * 60)) % (24 * 60)
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        val formatted = String.format(Locale.ENGLISH, "%02d:%02d", h, m)
        return PrayerTimeEntry(
            key = key,
            arabicName = arabicName,
            time24 = formatted,
            hour = h,
            minute = m,
            isSunrise = isSunrise
        )
    }

    private fun nightPortion(angle: Double, rule: HighLatitudeRule): Double = when (rule) {
        HighLatitudeRule.ANGLE_BASED -> angle / 60.0
        HighLatitudeRule.MIDDLE_OF_NIGHT -> 0.5
        HighLatitudeRule.ONE_SEVENTH -> 1.0 / 7.0
    }

    private fun computeAngleOffsetOrHighLat(
        jd: Double,
        angle: Double,
        lat: Double,
        nightHours: Double,
        rule: HighLatitudeRule
    ): Double {
        val (decl, _) = sunPosition(jd)
        val num = -sinDeg(angle) - sinDeg(lat) * sinDeg(decl)
        val den = cosDeg(lat) * cosDeg(decl)
        if (kotlin.math.abs(den) < 1e-9) {
            return nightHours * nightPortion(angle, rule) + computeHourAngle(jd, 0.833, lat)
        }
        val ratio = num / den
        return if (ratio in -1.0..1.0) {
            acosDeg(ratio) / 15.0
        } else {
            val sunsetOffset = computeHourAngle(jd, 0.833, lat)
            sunsetOffset + nightHours * nightPortion(angle, rule)
        }
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        val eqT = q / 15.0 - fixHour(ra)
        val decl = asinDeg(sinDeg(e) * sinDeg(l))
        return decl to eqT
    }

    private fun computeMidDay(jd: Double): Double {
        val (_, eqT) = sunPosition(jd)
        return fixHour(12.0 - eqT)
    }

    private fun computeHourAngle(jd: Double, angle: Double, lat: Double): Double {
        val (decl, _) = sunPosition(jd)
        val num = -sinDeg(angle) - sinDeg(lat) * sinDeg(decl)
        val den = cosDeg(lat) * cosDeg(decl)
        val ratio = (num / den).coerceIn(-1.0, 1.0)
        return acosDeg(ratio) / 15.0
    }

    private fun computeAsrTime(jd: Double, factor: Double, lat: Double): Double {
        val (decl, _) = sunPosition(jd)
        val altitude = atanDeg(1.0 / (factor + tanDeg(kotlin.math.abs(lat - decl))))
        val num = sinDeg(altitude) - sinDeg(lat) * sinDeg(decl)
        val den = cosDeg(lat) * cosDeg(decl)
        val ratio = (num / den).coerceIn(-1.0, 1.0)
        return acosDeg(ratio) / 15.0
    }

    private fun sinDeg(d: Double) = sin(Math.toRadians(d))
    private fun cosDeg(d: Double) = cos(Math.toRadians(d))
    private fun tanDeg(d: Double) = tan(Math.toRadians(d))
    private fun asinDeg(x: Double) = Math.toDegrees(asin(x))
    private fun acosDeg(x: Double) = Math.toDegrees(acos(x))
    private fun atanDeg(x: Double) = Math.toDegrees(atan(x))
    private fun atan2Deg(y: Double, x: Double) = Math.toDegrees(atan2(y, x))

    private fun fixAngle(a: Double): Double {
        val res = a - 360.0 * floor(a / 360.0)
        return if (res < 0) res + 360.0 else res
    }

    private fun fixHour(a: Double): Double {
        val res = a - 24.0 * floor(a / 24.0)
        return if (res < 0) res + 24.0 else res
    }
}
