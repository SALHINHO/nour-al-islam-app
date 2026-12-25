package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.Toast
import com.example.R
import com.example.data.model.toArabicDigits
import java.util.Calendar

object InteractiveWidgetUpdater {
    const val ACTION_COPY_AYAH = "com.example.widgets.ACTION_COPY_AYAH"
    const val ACTION_TASBIH_TAP = "com.example.widgets.ACTION_TASBIH_TAP"
    const val ACTION_TASBIH_RESET = "com.example.widgets.ACTION_TASBIH_RESET"
    const val ACTION_TASBIH_NEXT_PHRASE = "com.example.widgets.ACTION_TASBIH_NEXT_PHRASE"
    const val ACTION_ADHKAR_PREV = "com.example.widgets.ACTION_ADHKAR_PREV"
    const val ACTION_ADHKAR_NEXT = "com.example.widgets.ACTION_ADHKAR_NEXT"

    private fun broadcastPendingIntent(
        context: Context,
        cls: Class<out AppWidgetProvider>,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, cls).apply { this.action = action }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun updateAyahOfDayWidget(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        data: WidgetPrayerSnapshot
    ) {
        runCatching {
            val cust = WidgetPreferences.getCustomization(context)
            val p = WidgetVisualRenderer.paletteFor(cust.theme)
            val refLabel = "سورة ${data.ayah.surahName} • ${data.ayah.ayahNumber.toArabicDigits()}"
            val views = RemoteViews(context.packageName, R.layout.widget_ayah_of_day).apply {
                NoorWidgetUpdater.applyThemeSurface(this, R.id.ayah_widget_root, R.id.ayah_widget_pattern, cust.theme)
                setTextViewText(R.id.ayah_widget_ref, refLabel)
                setTextViewText(R.id.ayah_widget_text, data.ayah.text)
                setTextColor(R.id.ayah_widget_badge, p.accent)
                setTextColor(R.id.ayah_widget_ref, p.secondaryText)
                setTextColor(R.id.ayah_widget_text, p.primaryText)
                setTextColor(R.id.ayah_widget_copy_btn, p.primaryText)
                setTextColor(R.id.ayah_widget_share_btn, p.accent)
                NoorWidgetUpdater.setScaledText(this, R.id.ayah_widget_text, 17f, cust.fontScale)

                setOnClickPendingIntent(
                    R.id.ayah_widget_root,
                    NoorWidgetUpdater.openAppPendingIntent(context, 5100) {
                        putExtra(WidgetDeepLinks.EXTRA_WIDGET_ACTION, WidgetDeepLinks.ACTION_OPEN_QURAN)
                        putExtra(WidgetDeepLinks.EXTRA_SURAH_NUMBER, data.ayah.surahNumber)
                        putExtra(WidgetDeepLinks.EXTRA_AYAH_NUMBER, data.ayah.ayahNumber)
                    }
                )
                setOnClickPendingIntent(
                    R.id.ayah_widget_copy_btn,
                    broadcastPendingIntent(context, NoorAyahOfDayWidgetProvider::class.java, ACTION_COPY_AYAH, 5101)
                )
                setOnClickPendingIntent(
                    R.id.ayah_widget_share_btn,
                    NoorWidgetUpdater.openAppPendingIntent(context, 5102) {
                        putExtra(WidgetDeepLinks.EXTRA_WIDGET_ACTION, WidgetDeepLinks.ACTION_SHARE_AYAH)
                        putExtra(WidgetDeepLinks.EXTRA_SHARE_TITLE, "آية اليوم")
                        putExtra(WidgetDeepLinks.EXTRA_SHARE_TEXT, data.ayah.text)
                        putExtra(WidgetDeepLinks.EXTRA_SHARE_SOURCE, refLabel)
                    }
                )
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    fun updateInteractiveTasbihWidget(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        @Suppress("UNUSED_PARAMETER") data: WidgetPrayerSnapshot
    ) {
        runCatching {
            val cust = WidgetPreferences.getCustomization(context)
            val p = WidgetVisualRenderer.paletteFor(cust.theme)
            val count = WidgetPreferences.getTasbihCount(context)
            val phraseIdx = WidgetPreferences.getTasbihPhraseIndex(context, WidgetContentProvider.TASBIH_PHRASES.size)
            val phrase = WidgetContentProvider.TASBIH_PHRASES[phraseIdx]

            val views = RemoteViews(context.packageName, R.layout.widget_interactive_tasbih).apply {
                NoorWidgetUpdater.applyThemeSurface(this, R.id.tasbih_widget_root, R.id.tasbih_widget_pattern, cust.theme)
                setTextViewText(R.id.tasbih_widget_phrase, phrase)
                setTextViewText(R.id.tasbih_widget_count, count.toArabicDigits())
                setTextColor(R.id.tasbih_widget_phrase, p.primaryText)
                setTextColor(R.id.tasbih_widget_count, p.accent)
                setTextColor(R.id.tasbih_widget_hint, p.secondaryText)
                setTextColor(R.id.tasbih_widget_next_phrase_btn, p.accent)
                setTextColor(R.id.tasbih_widget_reset_btn, p.primaryText)
                NoorWidgetUpdater.setScaledText(this, R.id.tasbih_widget_count, 32f, cust.fontScale)

                val tapIntent = broadcastPendingIntent(
                    context,
                    NoorInteractiveTasbihWidgetProvider::class.java,
                    ACTION_TASBIH_TAP,
                    5201
                )
                setOnClickPendingIntent(R.id.tasbih_widget_tap_area, tapIntent)
                setOnClickPendingIntent(
                    R.id.tasbih_widget_reset_btn,
                    broadcastPendingIntent(
                        context,
                        NoorInteractiveTasbihWidgetProvider::class.java,
                        ACTION_TASBIH_RESET,
                        5202
                    )
                )
                setOnClickPendingIntent(
                    R.id.tasbih_widget_next_phrase_btn,
                    broadcastPendingIntent(
                        context,
                        NoorInteractiveTasbihWidgetProvider::class.java,
                        ACTION_TASBIH_NEXT_PHRASE,
                        5203
                    )
                )
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    fun updateSmartAdhkarWidget(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        data: WidgetPrayerSnapshot
    ) {
        runCatching {
            val cust = WidgetPreferences.getCustomization(context)
            val p = WidgetVisualRenderer.paletteFor(cust.theme)
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val period = WidgetContentProvider.smartAdhkarPeriod(
                hourOfDay = hour,
                fajrHour = data.fajrHour,
                asrHour = data.asrHour,
                maghribHour = data.maghribHour
            )
            val pool = WidgetContentProvider.adhkarItemsForPeriod(period)
            val idx = WidgetPreferences.getAdhkarIndex(context, period.key, pool.size)
            val currentText = pool[idx]

            val views = RemoteViews(context.packageName, R.layout.widget_smart_adhkar).apply {
                NoorWidgetUpdater.applyThemeSurface(this, R.id.smart_adhkar_widget_root, R.id.smart_adhkar_pattern, cust.theme)
                setTextViewText(R.id.smart_adhkar_badge, period.label)
                setTextViewText(R.id.smart_adhkar_counter, "${(idx + 1).toArabicDigits()} / ${pool.size.toArabicDigits()}")
                setTextViewText(R.id.smart_adhkar_text, currentText)
                setTextColor(R.id.smart_adhkar_badge, p.accent)
                setTextColor(R.id.smart_adhkar_counter, p.secondaryText)
                setTextColor(R.id.smart_adhkar_text, p.primaryText)
                setTextColor(R.id.smart_adhkar_prev_btn, p.primaryText)
                setTextColor(R.id.smart_adhkar_next_btn, p.accent)
                setTextColor(R.id.smart_adhkar_open_btn, p.secondaryText)
                NoorWidgetUpdater.setScaledText(this, R.id.smart_adhkar_text, 13f, cust.fontScale)

                setOnClickPendingIntent(
                    R.id.smart_adhkar_prev_btn,
                    broadcastPendingIntent(
                        context,
                        NoorSmartAdhkarWidgetProvider::class.java,
                        ACTION_ADHKAR_PREV,
                        5301
                    )
                )
                setOnClickPendingIntent(
                    R.id.smart_adhkar_next_btn,
                    broadcastPendingIntent(
                        context,
                        NoorSmartAdhkarWidgetProvider::class.java,
                        ACTION_ADHKAR_NEXT,
                        5302
                    )
                )
                setOnClickPendingIntent(
                    R.id.smart_adhkar_open_btn,
                    NoorWidgetUpdater.openAppPendingIntent(context, 5303) {
                        putExtra(WidgetDeepLinks.EXTRA_WIDGET_ACTION, WidgetDeepLinks.ACTION_OPEN_ADHKAR)
                    }
                )
                setOnClickPendingIntent(
                    R.id.smart_adhkar_text,
                    NoorWidgetUpdater.openAppPendingIntent(context, 5304) {
                        putExtra(WidgetDeepLinks.EXTRA_WIDGET_ACTION, WidgetDeepLinks.ACTION_OPEN_ADHKAR)
                    }
                )
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}

class NoorAyahOfDayWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        launchSafeWidgetUpdate(context, appWidgetManager, appWidgetIds, InteractiveWidgetUpdater::updateAyahOfDayWidget)

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == InteractiveWidgetUpdater.ACTION_COPY_AYAH) {
            runCatching {
                val ayah = WidgetContentProvider.ayahOfDay()
                val text = "${ayah.text}\n— سورة ${ayah.surahName} (${ayah.ayahNumber.toArabicDigits()})"
                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cb?.setPrimaryClip(ClipData.newPlainText("آية اليوم", text))
                Toast.makeText(context, "تم نسخ الآية", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

class NoorInteractiveTasbihWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        launchSafeWidgetUpdate(context, appWidgetManager, appWidgetIds, InteractiveWidgetUpdater::updateInteractiveTasbihWidget)

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val handled = when (intent.action) {
            InteractiveWidgetUpdater.ACTION_TASBIH_TAP -> {
                WidgetPreferences.incrementTasbihCount(context)
                true
            }
            InteractiveWidgetUpdater.ACTION_TASBIH_RESET -> {
                WidgetPreferences.resetTasbihCount(context)
                true
            }
            InteractiveWidgetUpdater.ACTION_TASBIH_NEXT_PHRASE -> {
                WidgetPreferences.cycleTasbihPhrase(context, WidgetContentProvider.TASBIH_PHRASES.size)
                true
            }
            else -> false
        }
        if (handled) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(ComponentName(context, NoorInteractiveTasbihWidgetProvider::class.java))
                val fallback = NoorWidgetUpdater.fallbackSnapshot()
                ids.forEach { id -> InteractiveWidgetUpdater.updateInteractiveTasbihWidget(context, manager, id, fallback) }
            }
        }
    }
}

class NoorSmartAdhkarWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        launchSafeWidgetUpdate(context, appWidgetManager, appWidgetIds, InteractiveWidgetUpdater::updateSmartAdhkarWidget)

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val delta = when (intent.action) {
            InteractiveWidgetUpdater.ACTION_ADHKAR_NEXT -> 1
            InteractiveWidgetUpdater.ACTION_ADHKAR_PREV -> -1
            else -> 0
        }
        if (delta != 0) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val period = WidgetContentProvider.smartAdhkarPeriod(hour)
            val pool = WidgetContentProvider.adhkarItemsForPeriod(period)
            WidgetPreferences.stepAdhkarIndex(context, period.key, delta, pool.size)
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, NoorSmartAdhkarWidgetProvider::class.java))
            launchSafeWidgetUpdate(context, manager, ids, InteractiveWidgetUpdater::updateSmartAdhkarWidget)
        }
    }
}
