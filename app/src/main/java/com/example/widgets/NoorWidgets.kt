package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.PrayerCalculationConfig
import com.example.data.model.toArabicDigits
import com.example.data.remote.PrayerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

object WidgetDeepLinks {
    const val EXTRA_WIDGET_ACTION = "noor_widget_action"
    const val EXTRA_SURAH_NUMBER = "noor_widget_surah"
    const val EXTRA_AYAH_NUMBER = "noor_widget_ayah"
    const val EXTRA_HADITH_NUMBER = "noor_widget_hadith"
    const val EXTRA_SHARE_TITLE = "noor_widget_share_title"
    const val EXTRA_SHARE_TEXT = "noor_widget_share_text"
    const val EXTRA_SHARE_SOURCE = "noor_widget_share_source"

    const val ACTION_OPEN_QURAN = "open_quran"
    const val ACTION_OPEN_HADITH = "open_hadith"
    const val ACTION_OPEN_ADHKAR = "open_adhkar"
    const val ACTION_SHARE_AYAH = "share_ayah"
}

data class WidgetPrayerSnapshot(
    val hijriDate: String,
    val nextPrayerName: String,
    val nextPrayerTime: String,
    val fajr: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val dailyWird: String,
    val cityName: String = "مكة المكرمة",
    val dailyDhikr: String = WidgetContentProvider.TASBIH_PHRASES.first(),
    val lastReadSurah: String = "سورة الفاتحة",
    val lastReadPage: Int = 1,
    val khatmaPercent: Int = 0,
    val nextPrayerKey: String = "Fajr",
    val remainingSeconds: Long = 3600L,
    val prayerProgressFraction: Float = 0.45f,
    val hijriParts: HijriParts = HijriParts(1, 1, "محرم", 1448, "السبت"),
    val gregorianShort: String = "٢٣ ديسمبر ٢٠٢٦",
    val ayah: WidgetAyah = WidgetContentProvider.DAILY_AYAHS.first(),
    val hadith: WidgetHadith = WidgetContentProvider.DAILY_HADITHS.first(),
    val sunnah: WidgetSunnah = WidgetContentProvider.SUNNAH_CARDS.first(),
    val fasting: FastingReminderInfo = FastingReminderInfo("الأيام البيض", "١٣ • ١٤ • ١٥ هـ", "صيام ثلاثة أيام من كل شهر كصيام الدهر.", false),
    val juzLabel: String = "الجزء الأول",
    val lastReadSurahNumber: Int = 1,
    val lastReadAyahNumber: Int = 1,
    val fajrHour: Int = 5,
    val asrHour: Int = 15,
    val maghribHour: Int = 18
)

object NoorWidgetUpdater {

    fun fallbackSnapshot(): WidgetPrayerSnapshot {
        val now = Calendar.getInstance()
        val hijri = WidgetContentProvider.getHijriParts(now)
        val ayah = WidgetContentProvider.ayahOfDay(now)
        return WidgetPrayerSnapshot(
            hijriDate = "${hijri.weekdayAr} ${hijri.day.toArabicDigits()} ${hijri.monthName}",
            nextPrayerName = "الفجر",
            nextPrayerTime = "--:--",
            fajr = "--:--",
            dhuhr = "--:--",
            asr = "--:--",
            maghrib = "--:--",
            isha = "--:--",
            dailyWird = "${ayah.text} • ${ayah.surahName} ${ayah.ayahNumber.toArabicDigits()}",
            cityName = "مكة المكرمة",
            dailyDhikr = WidgetContentProvider.TASBIH_PHRASES.first(),
            lastReadSurah = "سورة الفاتحة",
            lastReadPage = 1,
            khatmaPercent = 0,
            hijriParts = hijri,
            gregorianShort = WidgetContentProvider.getGregorianShort(now),
            ayah = ayah,
            hadith = WidgetContentProvider.hadithOfDay(now),
            sunnah = WidgetContentProvider.sunnahOfDay(now),
            fasting = WidgetContentProvider.computeFastingReminder(now),
            juzLabel = WidgetContentProvider.juzLabelForPage(1)
        )
    }

    suspend fun loadSnapshot(context: Context): WidgetPrayerSnapshot = runCatching {
        val prefs = UserPreferencesRepository(context.applicationContext)
        val repo = PrayerRepository()
        val loc = runCatching { prefs.savedLocation.first() }.getOrNull()
        val calcConfig = runCatching { prefs.prayerCalcConfig.first() }
            .getOrDefault(PrayerCalculationConfig())
        val fallback = repo.presetCities.first()
        val resolvedCity = loc?.cityName?.takeIf { it.isNotBlank() } ?: fallback.arabicName
        val schedule = repo.getOfflinePrayerSchedule(
            latitude = loc?.latitude ?: fallback.latitude,
            longitude = loc?.longitude ?: fallback.longitude,
            cityName = resolvedCity,
            timeZoneId = loc?.timeZoneId ?: fallback.timeZoneId,
            config = calcConfig,
            isGpsLocation = loc?.isGpsLocation == true
        )
        val next = repo.computeNextPrayer(schedule, config = calcConfig)
        val byKey = schedule.entries.associateBy { it.key }
        val now = Calendar.getInstance()
        val hijri = WidgetContentProvider.getHijriParts(now, calcConfig.hijriDayOffset)
        val ayah = WidgetContentProvider.ayahOfDay(now)
        val hadith = WidgetContentProvider.hadithOfDay(now)
        val sunnah = WidgetContentProvider.sunnahOfDay(now)
        val fasting = WidgetContentProvider.computeFastingReminder(now, calcConfig.hijriDayOffset)

        val lastRead = runCatching { prefs.lastReadProgress.first() }.getOrNull()
        val page = runCatching { prefs.lastReadPage.first() }.getOrDefault(1).coerceIn(1, 604)
        val percent = ((page * 100f) / 604f).toInt().coerceIn(0, 100)
        val surahLabel = lastRead?.surahName?.takeIf { it.isNotBlank() }?.let { name ->
            if (name.startsWith("سورة")) name else "سورة $name"
        } ?: "سورة الفاتحة"

        val remainingSec = next?.remainingSeconds ?: 3600L
        val typicalWindowSec = 4.5 * 3600.0
        val progressFraction = (1.0 - (remainingSec.toDouble() / typicalWindowSec)).toFloat().coerceIn(0.08f, 0.98f)

        WidgetPrayerSnapshot(
            hijriDate = schedule.hijriDateFormatted.ifBlank { "${hijri.weekdayAr} ${hijri.day.toArabicDigits()} ${hijri.monthName}" },
            nextPrayerName = next?.nextPrayer?.arabicName ?: "الفجر",
            nextPrayerTime = next?.nextPrayer?.time24 ?: "--:--",
            fajr = byKey["Fajr"]?.time24 ?: "--:--",
            dhuhr = byKey["Dhuhr"]?.time24 ?: "--:--",
            asr = byKey["Asr"]?.time24 ?: "--:--",
            maghrib = byKey["Maghrib"]?.time24 ?: "--:--",
            isha = byKey["Isha"]?.time24 ?: "--:--",
            dailyWird = "${ayah.text} • ${ayah.surahName} ${ayah.ayahNumber.toArabicDigits()}",
            cityName = resolvedCity,
            dailyDhikr = WidgetContentProvider.TASBIH_PHRASES[now.get(Calendar.DAY_OF_YEAR) % WidgetContentProvider.TASBIH_PHRASES.size],
            lastReadSurah = surahLabel,
            lastReadPage = page,
            khatmaPercent = percent,
            nextPrayerKey = next?.nextPrayer?.key ?: "Fajr",
            remainingSeconds = remainingSec,
            prayerProgressFraction = progressFraction,
            hijriParts = hijri,
            gregorianShort = WidgetContentProvider.getGregorianShort(now),
            ayah = ayah,
            hadith = hadith,
            sunnah = sunnah,
            fasting = fasting,
            juzLabel = WidgetContentProvider.juzLabelForPage(page),
            lastReadSurahNumber = lastRead?.surahNumber ?: 1,
            lastReadAyahNumber = lastRead?.ayahNumber ?: 1,
            fajrHour = byKey["Fajr"]?.hour ?: 5,
            asrHour = byKey["Asr"]?.hour ?: 15,
            maghribHour = byKey["Maghrib"]?.hour ?: 18
        )
    }.getOrElse { fallbackSnapshot() }

    internal fun openAppPendingIntent(
        context: Context,
        requestCode: Int,
        configureIntent: (Intent.() -> Unit)? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            configureIntent?.invoke(this)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun applyThemeSurface(
        views: RemoteViews,
        rootId: Int,
        patternViewId: Int?,
        theme: WidgetThemeStyle
    ) {
        val palette = WidgetVisualRenderer.paletteFor(theme)
        views.setInt(rootId, "setBackgroundResource", palette.bgDrawableRes)
        if (patternViewId != null) {
            if (theme == WidgetThemeStyle.ISLAMIC_PATTERN) {
                views.setViewVisibility(patternViewId, View.VISIBLE)
                views.setImageViewBitmap(
                    patternViewId,
                    WidgetVisualRenderer.renderIslamicPatternBitmap(theme = theme)
                )
            } else {
                views.setViewVisibility(patternViewId, View.GONE)
            }
        }
    }

    internal fun setScaledText(views: RemoteViews, viewId: Int, baseSp: Float, scale: WidgetFontScale) {
        views.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_SP, baseSp * scale.multiplier)
    }

    fun updateLockWidget(context: Context, manager: AppWidgetManager, widgetId: Int, data: WidgetPrayerSnapshot) {
        runCatching {
            val cust = WidgetPreferences.getCustomization(context)
            val p = WidgetVisualRenderer.paletteFor(cust.theme)
            val views = RemoteViews(context.packageName, R.layout.widget_lock_screen).apply {
                setTextViewText(R.id.lock_widget_hijri, WidgetContentProvider.formatOrnateHijriDate(data.hijriParts))
                setTextViewText(R.id.lock_widget_prayer_name, data.nextPrayerName)
                setTextViewText(R.id.lock_widget_prayer_time, data.nextPrayerTime)
                setTextColor(R.id.lock_widget_hijri, p.accentSecondary)
                setTextColor(R.id.lock_widget_prayer_name, p.primaryText)
                setTextColor(R.id.lock_widget_prayer_time, p.primaryText)
                setOnClickPendingIntent(R.id.lock_widget_root, openAppPendingIntent(context, 4100))
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    fun updateHomeWidget(context: Context, manager: AppWidgetManager, widgetId: Int, data: WidgetPrayerSnapshot) {
        runCatching {
            val cust = WidgetPreferences.getCustomization(context)
            val p = WidgetVisualRenderer.paletteFor(cust.theme)
            val views = RemoteViews(context.packageName, R.layout.widget_home_screen).apply {
                setInt(R.id.home_widget_root, "setBackgroundResource", p.bgDrawableRes)
                setTextViewText(R.id.home_widget_hijri, WidgetContentProvider.formatOrnateHijriDate(data.hijriParts))
                setTextViewText(R.id.home_widget_next_badge, "${data.nextPrayerName}: ${data.nextPrayerTime}")
                setTextViewText(R.id.hw_fajr, data.fajr)
                setTextViewText(R.id.hw_dhuhr, data.dhuhr)
                setTextViewText(R.id.hw_asr, data.asr)
                setTextViewText(R.id.hw_maghrib, data.maghrib)
                setTextViewText(R.id.hw_isha, data.isha)
                setTextViewText(R.id.home_widget_wird, data.dailyWird)
                setTextColor(R.id.home_widget_hijri, p.accent)
                setTextColor(R.id.home_widget_next_badge, p.primaryText)
                setTextColor(R.id.home_widget_wird, p.secondaryText)
                setOnClickPendingIntent(R.id.home_widget_root, openAppPendingIntent(context, 4200))
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    fun updateNextPrayerWidget(context: Context, manager: AppWidgetManager, widgetId: Int, data: WidgetPrayerSnapshot) {
        runCatching {
            val cust = WidgetPreferences.getCustomization(context)
            val p = WidgetVisualRenderer.paletteFor(cust.theme)
            val remText = WidgetContentProvider.formatRemainingArabic(data.remainingSeconds)
            val arcBitmap = WidgetVisualRenderer.renderCircularPrayerArc(
                context = context,
                prayerName = data.nextPrayerName,
                remainingText = remText,
                progressFraction = data.prayerProgressFraction,
                theme = cust.theme
            )
            val dayMedallion = WidgetVisualRenderer.renderOrnateDayMedallion(
                context = context,
                day = data.hijriParts.day,
                theme = cust.theme
            )
            val views = RemoteViews(context.packageName, R.layout.widget_next_prayer).apply {
                applyThemeSurface(this, R.id.next_prayer_widget_root, R.id.np_widget_pattern, cust.theme)
                setImageViewBitmap(R.id.np_widget_arc_image, arcBitmap)
                setImageViewBitmap(R.id.np_widget_day_badge, dayMedallion)
                setTextViewText(R.id.np_widget_hijri_year, data.hijriParts.year.toArabicDigits())
                setTextViewText(R.id.np_widget_hijri_month, data.hijriParts.monthName)
                setTextViewText(R.id.np_widget_city, data.cityName)
                setTextViewText(R.id.np_widget_greg_date, data.gregorianShort)
                setTextViewText(R.id.np_grid_fajr, "الفجر ${data.fajr}")
                setTextViewText(R.id.np_grid_dhuhr, "الظهر ${data.dhuhr}")
                setTextViewText(R.id.np_grid_asr, "العصر ${data.asr}")
                setTextViewText(R.id.np_grid_maghrib, "المغرب ${data.maghrib}")
                setTextViewText(R.id.np_grid_isha, "العشاء ${data.isha}")
                setTextViewText(R.id.np_grid_next_time, "${data.nextPrayerName} ${data.nextPrayerTime}")

                setTextColor(R.id.np_widget_hijri_year, p.secondaryText)
                setTextColor(R.id.np_widget_hijri_month, p.accentSecondary)
                setTextColor(R.id.np_widget_city, p.secondaryText)
                setTextColor(R.id.np_widget_greg_date, p.primaryText)
                val gridIds = mapOf(
                    "Fajr" to R.id.np_grid_fajr,
                    "Dhuhr" to R.id.np_grid_dhuhr,
                    "Asr" to R.id.np_grid_asr,
                    "Maghrib" to R.id.np_grid_maghrib,
                    "Isha" to R.id.np_grid_isha
                )
                gridIds.forEach { (key, id) ->
                    setTextColor(id, if (key == data.nextPrayerKey) p.accent else p.secondaryText)
                }
                setTextColor(R.id.np_grid_next_time, p.primaryText)
                setOnClickPendingIntent(R.id.next_prayer_widget_root, openAppPendingIntent(context, 4300))
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    fun updateCompactBarWidget(context: Context, manager: AppWidgetManager, widgetId: Int, data: WidgetPrayerSnapshot) {
        runCatching {
            val cust = WidgetPreferences.getCustomization(context)
            val prayers = listOf(
                Triple("Fajr", "الفجر", data.fajr),
                Triple("Dhuhr", "الظهر", data.dhuhr),
                Triple("Asr", "العصر", data.asr),
                Triple("Maghrib", "المغرب", data.maghrib),
                Triple("Isha", "العشاء", data.isha)
            )
            val strip = WidgetVisualRenderer.renderPrayerTimelineStrip(
                context = context,
                prayers = prayers,
                activeKey = data.nextPrayerKey,
                theme = cust.theme
            )
            val views = RemoteViews(context.packageName, R.layout.widget_compact_bar).apply {
                applyThemeSurface(this, R.id.compact_bar_widget_root, R.id.compact_bar_pattern, cust.theme)
                setImageViewBitmap(R.id.compact_bar_timeline_image, strip)
                setOnClickPendingIntent(R.id.compact_bar_widget_root, openAppPendingIntent(context, 4400))
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    fun updateLuxuryClockWidget(context: Context, manager: AppWidgetManager, widgetId: Int, data: WidgetPrayerSnapshot) {
        runCatching {
            val cust = WidgetPreferences.getCustomization(context)
            val p = WidgetVisualRenderer.paletteFor(cust.theme)
            val now = Calendar.getInstance()
            val hhmm = String.format(Locale.ENGLISH, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
            val heroBitmap = WidgetVisualRenderer.renderLuxuryClockHero(
                context = context,
                timeText = hhmm,
                arabicDayName = data.hijriParts.weekdayAr,
                theme = cust.theme,
                hijriDayNumber = data.hijriParts.day
            )
            val compactRem = WidgetContentProvider.formatRemainingCompactArabic(data.remainingSeconds)
            val views = RemoteViews(context.packageName, R.layout.widget_luxury_clock).apply {
                applyThemeSurface(this, R.id.luxury_clock_widget_root, R.id.luxury_clock_pattern, cust.theme)
                setImageViewBitmap(R.id.luxury_clock_hero_image, heroBitmap)
                setTextViewText(R.id.luxury_clock_next_prayer, "${data.nextPrayerName} ${data.nextPrayerTime} • بعد $compactRem")
                setTextViewText(
                    R.id.luxury_clock_dates,
                    "${WidgetContentProvider.formatOrnateDay(data.hijriParts.day)} ${data.hijriParts.monthName} ${data.hijriParts.year.toArabicDigits()}  |  ${data.gregorianShort}"
                )
                setTextColor(R.id.luxury_clock_next_prayer, p.primaryText)
                setTextColor(R.id.luxury_clock_dates, p.accentSecondary)
                setOnClickPendingIntent(R.id.luxury_clock_widget_root, openAppPendingIntent(context, 4450))
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    fun updateDailyDhikrWidget(context: Context, manager: AppWidgetManager, widgetId: Int, data: WidgetPrayerSnapshot) {
        runCatching {
            val cust = WidgetPreferences.getCustomization(context)
            val p = WidgetVisualRenderer.paletteFor(cust.theme)
            val views = RemoteViews(context.packageName, R.layout.widget_daily_dhikr).apply {
                setInt(R.id.daily_dhikr_widget_root, "setBackgroundResource", p.bgDrawableRes)
                setTextViewText(R.id.dd_widget_hijri, WidgetContentProvider.formatOrnateHijriDate(data.hijriParts))
                setTextViewText(R.id.dd_widget_dhikr, data.dailyDhikr)
                setTextViewText(R.id.dd_widget_wird, data.dailyWird)
                setTextColor(R.id.dd_widget_hijri, p.secondaryText)
                setTextColor(R.id.dd_widget_dhikr, p.primaryText)
                setTextColor(R.id.dd_widget_wird, p.accent)
                setScaledText(this, R.id.dd_widget_dhikr, 13f, cust.fontScale)
                setOnClickPendingIntent(R.id.daily_dhikr_widget_root, openAppPendingIntent(context, 4500))
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    fun updateKhatmaWidget(context: Context, manager: AppWidgetManager, widgetId: Int, data: WidgetPrayerSnapshot) {
        runCatching {
            val cust = WidgetPreferences.getCustomization(context)
            val p = WidgetVisualRenderer.paletteFor(cust.theme)
            val views = RemoteViews(context.packageName, R.layout.widget_khatma_progress).apply {
                applyThemeSurface(this, R.id.khatma_widget_root, R.id.kp_widget_pattern, cust.theme)
                setTextViewText(R.id.kp_widget_percent, "${data.khatmaPercent.toArabicDigits()}٪")
                setTextViewText(R.id.kp_widget_surah, "إنجاز الختمة • ${data.juzLabel}")
                setProgressBar(R.id.kp_widget_progress, 100, data.khatmaPercent, false)
                setTextViewText(R.id.kp_widget_page, "صفحة ${data.lastReadPage.toArabicDigits()} من ٦٠٤ • ${data.lastReadSurah}")
                setTextColor(R.id.kp_widget_surah, p.primaryText)
                setTextColor(R.id.kp_widget_percent, p.accent)
                setTextColor(R.id.kp_widget_page, p.secondaryText)
                setOnClickPendingIntent(
                    R.id.khatma_widget_root,
                    openAppPendingIntent(context, 4600) {
                        putExtra(WidgetDeepLinks.EXTRA_WIDGET_ACTION, WidgetDeepLinks.ACTION_OPEN_QURAN)
                        putExtra(WidgetDeepLinks.EXTRA_SURAH_NUMBER, data.lastReadSurahNumber)
                        putExtra(WidgetDeepLinks.EXTRA_AYAH_NUMBER, data.lastReadAyahNumber)
                    }
                )
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    fun updateDailyWirdWidget(context: Context, manager: AppWidgetManager, widgetId: Int, data: WidgetPrayerSnapshot) {
        runCatching {
            val cust = WidgetPreferences.getCustomization(context)
            val p = WidgetVisualRenderer.paletteFor(cust.theme)
            val views = RemoteViews(context.packageName, R.layout.widget_daily_wird).apply {
                applyThemeSurface(this, R.id.wird_widget_root, R.id.wird_widget_pattern, cust.theme)
                setTextViewText(R.id.wird_widget_surah, data.lastReadSurah)
                setTextViewText(R.id.wird_widget_detail, "صفحة ${data.lastReadPage.toArabicDigits()} • ${data.juzLabel}")
                setTextColor(R.id.wird_widget_badge, p.accent)
                setTextColor(R.id.wird_widget_surah, p.primaryText)
                setTextColor(R.id.wird_widget_detail, p.secondaryText)
                setTextColor(R.id.wird_widget_continue_btn, p.primaryText)
                setScaledText(this, R.id.wird_widget_surah, 15f, cust.fontScale)
                val openLastRead = openAppPendingIntent(context, 4700) {
                    putExtra(WidgetDeepLinks.EXTRA_WIDGET_ACTION, WidgetDeepLinks.ACTION_OPEN_QURAN)
                    putExtra(WidgetDeepLinks.EXTRA_SURAH_NUMBER, data.lastReadSurahNumber)
                    putExtra(WidgetDeepLinks.EXTRA_AYAH_NUMBER, data.lastReadAyahNumber)
                }
                setOnClickPendingIntent(R.id.wird_widget_root, openLastRead)
                setOnClickPendingIntent(R.id.wird_widget_continue_btn, openLastRead)
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    fun updateHadithOfDayWidget(context: Context, manager: AppWidgetManager, widgetId: Int, data: WidgetPrayerSnapshot) {
        runCatching {
            val cust = WidgetPreferences.getCustomization(context)
            val p = WidgetVisualRenderer.paletteFor(cust.theme)
            val views = RemoteViews(context.packageName, R.layout.widget_hadith_of_day).apply {
                applyThemeSurface(this, R.id.hadith_widget_root, R.id.hadith_widget_pattern, cust.theme)
                setTextViewText(R.id.hadith_widget_text, data.hadith.text)
                setTextViewText(R.id.hadith_widget_narrator, "الراوي: ${data.hadith.narrator}")
                setTextViewText(R.id.hadith_widget_grade, data.hadith.grade)
                setTextColor(R.id.hadith_widget_badge, p.accent)
                setTextColor(R.id.hadith_widget_grade, p.accent)
                setTextColor(R.id.hadith_widget_text, p.primaryText)
                setTextColor(R.id.hadith_widget_narrator, p.secondaryText)
                setTextColor(R.id.hadith_widget_explain_btn, p.primaryText)
                setScaledText(this, R.id.hadith_widget_text, 13f, cust.fontScale)
                val openHadith = openAppPendingIntent(context, 4800) {
                    putExtra(WidgetDeepLinks.EXTRA_WIDGET_ACTION, WidgetDeepLinks.ACTION_OPEN_HADITH)
                    putExtra(WidgetDeepLinks.EXTRA_HADITH_NUMBER, data.hadith.number)
                }
                setOnClickPendingIntent(R.id.hadith_widget_root, openHadith)
                setOnClickPendingIntent(R.id.hadith_widget_explain_btn, openHadith)
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    fun updateSunnahCardWidget(context: Context, manager: AppWidgetManager, widgetId: Int, data: WidgetPrayerSnapshot) {
        runCatching {
            val cust = WidgetPreferences.getCustomization(context)
            val p = WidgetVisualRenderer.paletteFor(cust.theme)
            val views = RemoteViews(context.packageName, R.layout.widget_sunnah_card).apply {
                applyThemeSurface(this, R.id.sunnah_widget_root, R.id.sunnah_widget_pattern, cust.theme)
                setTextViewText(R.id.sunnah_widget_title, data.sunnah.title)
                setTextViewText(R.id.sunnah_widget_body, data.sunnah.body)
                setTextViewText(R.id.sunnah_widget_virtue, data.sunnah.virtue)
                setTextColor(R.id.sunnah_widget_badge, p.accent)
                setTextColor(R.id.sunnah_widget_title, p.primaryText)
                setTextColor(R.id.sunnah_widget_body, p.secondaryText)
                setTextColor(R.id.sunnah_widget_virtue, p.accent)
                setScaledText(this, R.id.sunnah_widget_body, 11f, cust.fontScale)
                setOnClickPendingIntent(
                    R.id.sunnah_widget_root,
                    openAppPendingIntent(context, 4900) {
                        putExtra(WidgetDeepLinks.EXTRA_WIDGET_ACTION, WidgetDeepLinks.ACTION_OPEN_HADITH)
                    }
                )
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    fun updateFastingReminderWidget(context: Context, manager: AppWidgetManager, widgetId: Int, data: WidgetPrayerSnapshot) {
        runCatching {
            val cust = WidgetPreferences.getCustomization(context)
            val p = WidgetVisualRenderer.paletteFor(cust.theme)
            val views = RemoteViews(context.packageName, R.layout.widget_fasting_reminder).apply {
                applyThemeSurface(this, R.id.fasting_widget_root, R.id.fasting_widget_pattern, cust.theme)
                setTextViewText(R.id.fasting_widget_title, data.fasting.title)
                setTextViewText(R.id.fasting_widget_subtitle, data.fasting.subtitle)
                setTextViewText(R.id.fasting_widget_virtue, data.fasting.virtue)
                setTextColor(R.id.fasting_widget_badge, p.accent)
                setTextColor(R.id.fasting_widget_title, p.primaryText)
                setTextColor(R.id.fasting_widget_subtitle, p.accent)
                setTextColor(R.id.fasting_widget_virtue, p.secondaryText)
                setScaledText(this, R.id.fasting_widget_title, 13f, cust.fontScale)
                setOnClickPendingIntent(R.id.fasting_widget_root, openAppPendingIntent(context, 4950))
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    suspend fun refreshAllWidgets(context: Context) {
        runCatching {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx) ?: return
            val snapshot = loadSnapshot(appCtx)

            val dispatch: List<Pair<Class<out AppWidgetProvider>, (Context, AppWidgetManager, Int, WidgetPrayerSnapshot) -> Unit>> = listOf(
                NoorLockScreenWidgetProvider::class.java to ::updateLockWidget,
                NoorHomeWidgetProvider::class.java to ::updateHomeWidget,
                NoorNextPrayerWidgetProvider::class.java to ::updateNextPrayerWidget,
                NoorCompactPrayerBarWidgetProvider::class.java to ::updateCompactBarWidget,
                NoorLuxuryClockWidgetProvider::class.java to ::updateLuxuryClockWidget,
                NoorDailyDhikrWidgetProvider::class.java to ::updateDailyDhikrWidget,
                NoorKhatmaProgressWidgetProvider::class.java to ::updateKhatmaWidget,
                NoorDailyWirdWidgetProvider::class.java to ::updateDailyWirdWidget,
                NoorHadithOfDayWidgetProvider::class.java to ::updateHadithOfDayWidget,
                NoorSunnahCardWidgetProvider::class.java to ::updateSunnahCardWidget,
                NoorFastingReminderWidgetProvider::class.java to ::updateFastingReminderWidget,
                NoorAyahOfDayWidgetProvider::class.java to InteractiveWidgetUpdater::updateAyahOfDayWidget,
                NoorInteractiveTasbihWidgetProvider::class.java to InteractiveWidgetUpdater::updateInteractiveTasbihWidget,
                NoorSmartAdhkarWidgetProvider::class.java to InteractiveWidgetUpdater::updateSmartAdhkarWidget
            )
            dispatch.forEach { (cls, fn) ->
                manager.getAppWidgetIds(ComponentName(appCtx, cls))
                    .forEach { id -> fn(appCtx, manager, id, snapshot) }
            }
        }
    }
}

internal fun AppWidgetProvider.launchSafeWidgetUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
    updater: (Context, AppWidgetManager, Int, WidgetPrayerSnapshot) -> Unit
) {
    WidgetMidnightScheduler.ensureScheduled(context)
    val pending = goAsync()
    val appCtx = context.applicationContext
    CoroutineScope(Dispatchers.IO).launch {
        try {
            val snapshot = NoorWidgetUpdater.loadSnapshot(appCtx)
            appWidgetIds.forEach { id -> updater(appCtx, appWidgetManager, id, snapshot) }
        } catch (_: Throwable) {
            // Safe guard against OEM/Android version RemoteViews quirks
        } finally {
            pending?.finish()
        }
    }
}

class NoorLockScreenWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        launchSafeWidgetUpdate(context, appWidgetManager, appWidgetIds, NoorWidgetUpdater::updateLockWidget)
}

class NoorHomeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        launchSafeWidgetUpdate(context, appWidgetManager, appWidgetIds, NoorWidgetUpdater::updateHomeWidget)
}

class NoorNextPrayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        launchSafeWidgetUpdate(context, appWidgetManager, appWidgetIds, NoorWidgetUpdater::updateNextPrayerWidget)
}

class NoorCompactPrayerBarWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        launchSafeWidgetUpdate(context, appWidgetManager, appWidgetIds, NoorWidgetUpdater::updateCompactBarWidget)
}

class NoorLuxuryClockWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        launchSafeWidgetUpdate(context, appWidgetManager, appWidgetIds, NoorWidgetUpdater::updateLuxuryClockWidget)
}

class NoorDailyDhikrWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        launchSafeWidgetUpdate(context, appWidgetManager, appWidgetIds, NoorWidgetUpdater::updateDailyDhikrWidget)
}

class NoorKhatmaProgressWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        launchSafeWidgetUpdate(context, appWidgetManager, appWidgetIds, NoorWidgetUpdater::updateKhatmaWidget)
}

class NoorDailyWirdWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        launchSafeWidgetUpdate(context, appWidgetManager, appWidgetIds, NoorWidgetUpdater::updateDailyWirdWidget)
}

class NoorHadithOfDayWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        launchSafeWidgetUpdate(context, appWidgetManager, appWidgetIds, NoorWidgetUpdater::updateHadithOfDayWidget)
}

class NoorSunnahCardWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        launchSafeWidgetUpdate(context, appWidgetManager, appWidgetIds, NoorWidgetUpdater::updateSunnahCardWidget)
}

class NoorFastingReminderWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        launchSafeWidgetUpdate(context, appWidgetManager, appWidgetIds, NoorWidgetUpdater::updateFastingReminderWidget)
}
