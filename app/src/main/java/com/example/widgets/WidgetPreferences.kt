package com.example.widgets

import android.content.Context

enum class WidgetThemeStyle(
    val storageKey: String,
    val arabicLabel: String
) {
    DARK("dark", "داكن"),
    TRANSPARENT("transparent", "شفاف"),
    LIGHT("light", "فاتح"),
    ISLAMIC_PATTERN("islamic_pattern", "زخرفة إسلامية");

    companion object {
        fun fromKey(key: String?): WidgetThemeStyle =
            entries.firstOrNull { it.storageKey == key } ?: DARK
    }
}

enum class WidgetFontScale(
    val storageKey: String,
    val arabicLabel: String,
    val multiplier: Float
) {
    SMALL("small", "صغير", 0.88f),
    MEDIUM("medium", "متوسط", 1.0f),
    LARGE("large", "كبير", 1.14f);

    companion object {
        fun fromKey(key: String?): WidgetFontScale =
            entries.firstOrNull { it.storageKey == key } ?: MEDIUM
    }
}

data class WidgetCustomization(
    val theme: WidgetThemeStyle = WidgetThemeStyle.DARK,
    val fontScale: WidgetFontScale = WidgetFontScale.MEDIUM
)

object WidgetPreferences {
    private const val PREFS_NAME = "noor_widget_prefs"
    private const val KEY_THEME = "widget_theme_style"
    private const val KEY_FONT_SCALE = "widget_font_scale"
    private const val KEY_TASBIH_COUNT = "widget_tasbih_count"
    private const val KEY_TASBIH_INDEX = "widget_tasbih_index"
    private const val KEY_ADHKAR_INDEX = "widget_adhkar_index"
    private const val KEY_ADHKAR_PERIOD = "widget_adhkar_period"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getCustomization(context: Context): WidgetCustomization {
        val p = prefs(context)
        return WidgetCustomization(
            theme = WidgetThemeStyle.fromKey(p.getString(KEY_THEME, WidgetThemeStyle.DARK.storageKey)),
            fontScale = WidgetFontScale.fromKey(p.getString(KEY_FONT_SCALE, WidgetFontScale.MEDIUM.storageKey))
        )
    }

    fun setTheme(context: Context, theme: WidgetThemeStyle) {
        prefs(context).edit().putString(KEY_THEME, theme.storageKey).apply()
    }

    fun setFontScale(context: Context, scale: WidgetFontScale) {
        prefs(context).edit().putString(KEY_FONT_SCALE, scale.storageKey).apply()
    }

    fun getTasbihCount(context: Context): Int = prefs(context).getInt(KEY_TASBIH_COUNT, 0)

    fun incrementTasbihCount(context: Context): Int {
        val next = getTasbihCount(context) + 1
        prefs(context).edit().putInt(KEY_TASBIH_COUNT, next).apply()
        return next
    }

    fun resetTasbihCount(context: Context) {
        prefs(context).edit().putInt(KEY_TASBIH_COUNT, 0).apply()
    }

    fun getTasbihPhraseIndex(context: Context, poolSize: Int): Int {
        if (poolSize <= 0) return 0
        return prefs(context).getInt(KEY_TASBIH_INDEX, 0).mod(poolSize)
    }

    fun cycleTasbihPhrase(context: Context, poolSize: Int): Int {
        if (poolSize <= 0) return 0
        val next = (getTasbihPhraseIndex(context, poolSize) + 1).mod(poolSize)
        prefs(context).edit()
            .putInt(KEY_TASBIH_INDEX, next)
            .putInt(KEY_TASBIH_COUNT, 0)
            .apply()
        return next
    }

    fun getAdhkarIndex(context: Context, currentPeriodKey: String, poolSize: Int): Int {
        if (poolSize <= 0) return 0
        val p = prefs(context)
        val savedPeriod = p.getString(KEY_ADHKAR_PERIOD, null)
        if (savedPeriod != currentPeriodKey) {
            p.edit()
                .putString(KEY_ADHKAR_PERIOD, currentPeriodKey)
                .putInt(KEY_ADHKAR_INDEX, 0)
                .apply()
            return 0
        }
        return p.getInt(KEY_ADHKAR_INDEX, 0).mod(poolSize)
    }

    fun stepAdhkarIndex(context: Context, currentPeriodKey: String, delta: Int, poolSize: Int): Int {
        if (poolSize <= 0) return 0
        val current = getAdhkarIndex(context, currentPeriodKey, poolSize)
        val next = (current + delta).mod(poolSize)
        prefs(context).edit()
            .putString(KEY_ADHKAR_PERIOD, currentPeriodKey)
            .putInt(KEY_ADHKAR_INDEX, next)
            .apply()
        return next
    }
}
