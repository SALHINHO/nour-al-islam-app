package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AVAILABLE_RECITERS
import com.example.data.model.BookmarkedAyah
import com.example.data.model.KhatmaPlan
import com.example.data.model.LastHadithProgress
import com.example.data.model.LastKidsProgress
import com.example.data.model.LastReadProgress
import com.example.data.model.PrayerAlertSettings
import com.example.data.model.PrayerCalculationConfig
import com.example.data.remote.NetworkModule
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.TimeZone

private val Context.noorDataStore: DataStore<Preferences> by preferencesDataStore(name = "noor_islam_prefs")

data class SavedLocationInfo(
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    val isGpsLocation: Boolean = false
)

enum class QuranLineSpacing(
    val level: Int,
    val arabicLabel: String,
    val fontSizeSp: Float,
    val lineHeightSp: Float,
    val letterSpacingSp: Float
) {
    BALANCED(0, "معتدل", 23f, 50f, 0.15f),
    COMFORTABLE(1, "مريح", 24f, 58f, 0.30f),
    SPACIOUS(2, "واسع", 25f, 68f, 0.45f);

    fun next(): QuranLineSpacing = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromLevel(level: Int): QuranLineSpacing =
            entries.find { it.level == level } ?: COMFORTABLE
    }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val LAST_READ_JSON = stringPreferencesKey("last_read_progress_json")
        val BOOKMARKS_JSON = stringPreferencesKey("bookmarks_list_json")
        val SAVED_CITY = stringPreferencesKey("saved_city_name")
        val SAVED_LAT = doublePreferencesKey("saved_latitude")
        val SAVED_LON = doublePreferencesKey("saved_longitude")
        val SAVED_TZ = stringPreferencesKey("saved_timezone_id")
        val SELECTED_RECITER = stringPreferencesKey("selected_reciter_id")
        val AUTO_NEXT_SURAH = booleanPreferencesKey("auto_next_surah")
        val APP_NOTIFICATIONS_ENABLED = booleanPreferencesKey("app_notifications_enabled")
        val NOTIFICATION_PROMPT_COMPLETED = booleanPreferencesKey("notification_prompt_completed")
        val MUSHAF_CONTINUOUS_MODE = booleanPreferencesKey("mushaf_continuous_mode")
        val QURAN_LINE_SPACING_LEVEL = intPreferencesKey("quran_line_spacing_level")
        val QURAN_READING_NIGHT_MODE = booleanPreferencesKey("quran_reading_night_mode")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
        val PRE_PRAYER_REMINDER_MIN = intPreferencesKey("pre_prayer_reminder_minutes")
        val LAST_HADITH_JSON = stringPreferencesKey("last_hadith_progress_json")
        val LAST_KIDS_JSON = stringPreferencesKey("last_kids_progress_json")
        val TASBIH_HAPTIC_ENABLED = booleanPreferencesKey("tasbih_haptic_enabled")
        val SAVED_IS_GPS = booleanPreferencesKey("saved_is_gps_location")
        val PRAYER_CALC_CONFIG_JSON = stringPreferencesKey("prayer_calc_config_json")
        val PRAYER_ALERT_SETTINGS_JSON = stringPreferencesKey("prayer_alert_settings_json")
        val FRIDAY_KAHF_ALERT_ENABLED = booleanPreferencesKey("friday_kahf_alert_enabled")
        val KHATMA_TARGET_DAYS = intPreferencesKey("khatma_target_days")
        val LAST_READ_PAGE = intPreferencesKey("last_read_page")
        val FAVORITE_ADHKAR_IDS = stringSetPreferencesKey("favorite_adhkar_ids")
        val HIFZ_GUIDE_DISMISSED = booleanPreferencesKey("hifz_guide_dismissed")
        val KHATMA_PLAN_JSON = stringPreferencesKey("khatma_plan_json")
    }

    private val lastReadAdapter = NetworkModule.moshi.adapter(LastReadProgress::class.java)
    private val lastHadithAdapter = NetworkModule.moshi.adapter(LastHadithProgress::class.java)
    private val lastKidsAdapter = NetworkModule.moshi.adapter(LastKidsProgress::class.java)
    private val prayerCalcAdapter = NetworkModule.moshi.adapter(PrayerCalculationConfig::class.java)
    private val prayerAlertAdapter = NetworkModule.moshi.adapter(PrayerAlertSettings::class.java)
    private val khatmaPlanAdapter = NetworkModule.moshi.adapter(KhatmaPlan::class.java)
    private val bookmarksAdapter = NetworkModule.moshi.adapter<List<BookmarkedAyah>>(
        Types.newParameterizedType(List::class.java, BookmarkedAyah::class.java)
    )

    val isDarkMode: Flow<Boolean> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE] ?: true
    }

    val lastReadProgress: Flow<LastReadProgress?> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.LAST_READ_JSON]?.let { json ->
            runCatching { lastReadAdapter.fromJson(json) }.getOrNull()
        }
    }

    val bookmarks: Flow<List<BookmarkedAyah>> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.BOOKMARKS_JSON]?.let { json ->
            runCatching { bookmarksAdapter.fromJson(json) }.getOrNull()
        } ?: emptyList()
    }

    val savedLocation: Flow<SavedLocationInfo?> = context.noorDataStore.data.map { prefs ->
        val city = prefs[Keys.SAVED_CITY]
        val lat = prefs[Keys.SAVED_LAT]
        val lon = prefs[Keys.SAVED_LON]
        val tz = prefs[Keys.SAVED_TZ] ?: TimeZone.getDefault().id
        val isGps = prefs[Keys.SAVED_IS_GPS] ?: false
        if (city != null && lat != null && lon != null) {
            SavedLocationInfo(city, lat, lon, tz, isGps)
        } else null
    }

    val prayerCalcConfig: Flow<PrayerCalculationConfig> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.PRAYER_CALC_CONFIG_JSON]?.let { json ->
            runCatching { prayerCalcAdapter.fromJson(json) }.getOrNull()
        } ?: PrayerCalculationConfig()
    }

    val prayerAlertSettings: Flow<PrayerAlertSettings> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.PRAYER_ALERT_SETTINGS_JSON]?.let { json ->
            runCatching { prayerAlertAdapter.fromJson(json) }.getOrNull()
        } ?: PrayerAlertSettings()
    }

    val selectedReciterId: Flow<String> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.SELECTED_RECITER] ?: AVAILABLE_RECITERS.first().id
    }

    val autoNextSurah: Flow<Boolean> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.AUTO_NEXT_SURAH] ?: true
    }

    val appNotificationsEnabled: Flow<Boolean> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.APP_NOTIFICATIONS_ENABLED] ?: true
    }

    val notificationPromptCompleted: Flow<Boolean> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.NOTIFICATION_PROMPT_COMPLETED] ?: false
    }

    val isMushafMode: Flow<Boolean> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.MUSHAF_CONTINUOUS_MODE] ?: true
    }

    val quranLineSpacing: Flow<QuranLineSpacing> = context.noorDataStore.data.map { prefs ->
        QuranLineSpacing.fromLevel(prefs[Keys.QURAN_LINE_SPACING_LEVEL] ?: QuranLineSpacing.COMFORTABLE.level)
    }

    val isQuranReadingNightMode: Flow<Boolean> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.QURAN_READING_NIGHT_MODE] ?: true
    }

    val wifiOnlyDownloads: Flow<Boolean> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: true
    }

    val prePrayerReminderMinutes: Flow<Int> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.PRE_PRAYER_REMINDER_MIN] ?: 5
    }

    val lastHadithProgress: Flow<LastHadithProgress?> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.LAST_HADITH_JSON]?.let { json ->
            runCatching { lastHadithAdapter.fromJson(json) }.getOrNull()
        }
    }

    val lastKidsProgress: Flow<LastKidsProgress?> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.LAST_KIDS_JSON]?.let { json ->
            runCatching { lastKidsAdapter.fromJson(json) }.getOrNull()
        }
    }

    val tasbihHapticEnabled: Flow<Boolean> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.TASBIH_HAPTIC_ENABLED] ?: true
    }

    val fridayKahfAlertEnabled: Flow<Boolean> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.FRIDAY_KAHF_ALERT_ENABLED] ?: true
    }

    val khatmaTargetDays: Flow<Int> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.KHATMA_TARGET_DAYS] ?: 30
    }

    val lastReadPage: Flow<Int> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.LAST_READ_PAGE] ?: 1
    }

    val favoriteAdhkarIds: Flow<Set<String>> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_ADHKAR_IDS] ?: emptySet()
    }

    val hifzGuideDismissed: Flow<Boolean> = context.noorDataStore.data.map { prefs ->
        prefs[Keys.HIFZ_GUIDE_DISMISSED] ?: false
    }

    val khatmaPlan: Flow<KhatmaPlan> = context.noorDataStore.data.map { prefs ->
        val fallbackDays = prefs[Keys.KHATMA_TARGET_DAYS] ?: 30
        val fallbackPage = prefs[Keys.LAST_READ_PAGE] ?: 1
        prefs[Keys.KHATMA_PLAN_JSON]?.let { json ->
            runCatching { khatmaPlanAdapter.fromJson(json) }.getOrNull()
        }?.copy(
            currentPage = fallbackPage.coerceIn(1, 604)
        ) ?: KhatmaPlan(
            targetDays = fallbackDays.coerceIn(3, 365),
            currentPage = fallbackPage.coerceIn(1, 604)
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun setSelectedReciter(reciterId: String) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.SELECTED_RECITER] = reciterId
        }
    }

    suspend fun setAutoNextSurah(enabled: Boolean) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.AUTO_NEXT_SURAH] = enabled
        }
    }

    suspend fun setAppNotificationsEnabled(enabled: Boolean) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.APP_NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setNotificationPromptCompleted(completed: Boolean) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATION_PROMPT_COMPLETED] = completed
        }
    }

    suspend fun setMushafMode(enabled: Boolean) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.MUSHAF_CONTINUOUS_MODE] = enabled
        }
    }

    suspend fun setQuranLineSpacing(spacing: QuranLineSpacing) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.QURAN_LINE_SPACING_LEVEL] = spacing.level
        }
    }

    suspend fun setQuranReadingNightMode(enabled: Boolean) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.QURAN_READING_NIGHT_MODE] = enabled
        }
    }

    suspend fun saveLastRead(
        surahNumber: Int,
        surahName: String,
        ayahNumber: Int,
        ayahSnippet: String
    ) {
        val progress = LastReadProgress(
            surahNumber = surahNumber,
            surahName = surahName,
            ayahNumber = ayahNumber,
            ayahSnippet = ayahSnippet.take(90),
            updatedAtMillis = System.currentTimeMillis()
        )
        context.noorDataStore.edit { prefs ->
            prefs[Keys.LAST_READ_JSON] = lastReadAdapter.toJson(progress)
        }
    }

    suspend fun toggleBookmark(
        surahNumber: Int,
        surahName: String,
        ayahNumber: Int,
        ayahSnippet: String
    ): Boolean {
        var isNowBookmarked = false
        context.noorDataStore.edit { prefs ->
            val current = prefs[Keys.BOOKMARKS_JSON]?.let { json ->
                runCatching { bookmarksAdapter.fromJson(json) }.getOrNull()
            }?.toMutableList() ?: mutableListOf()

            val existingIndex = current.indexOfFirst {
                it.surahNumber == surahNumber && it.ayahNumber == ayahNumber
            }
            if (existingIndex >= 0) {
                current.removeAt(existingIndex)
                isNowBookmarked = false
            } else {
                current.add(
                    0,
                    BookmarkedAyah(
                        surahNumber = surahNumber,
                        surahName = surahName,
                        ayahNumber = ayahNumber,
                        ayahSnippet = ayahSnippet.take(100),
                        savedAtMillis = System.currentTimeMillis()
                    )
                )
                isNowBookmarked = true
            }
            prefs[Keys.BOOKMARKS_JSON] = bookmarksAdapter.toJson(current)
        }
        return isNowBookmarked
    }

    suspend fun saveLocation(
        cityName: String,
        latitude: Double,
        longitude: Double,
        timeZoneId: String,
        isGpsLocation: Boolean = false
    ) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.SAVED_CITY] = cityName
            prefs[Keys.SAVED_LAT] = latitude
            prefs[Keys.SAVED_LON] = longitude
            prefs[Keys.SAVED_TZ] = timeZoneId
            prefs[Keys.SAVED_IS_GPS] = isGpsLocation
        }
    }

    suspend fun savePrayerCalcConfig(config: PrayerCalculationConfig) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.PRAYER_CALC_CONFIG_JSON] = prayerCalcAdapter.toJson(config)
        }
    }

    suspend fun savePrayerAlertSettings(settings: PrayerAlertSettings) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.PRAYER_ALERT_SETTINGS_JSON] = prayerAlertAdapter.toJson(settings)
        }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.WIFI_ONLY_DOWNLOADS] = enabled
        }
    }

    suspend fun setPrePrayerReminderMinutes(minutes: Int) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.PRE_PRAYER_REMINDER_MIN] = minutes.coerceIn(0, 30)
        }
    }

    suspend fun setTasbihHapticEnabled(enabled: Boolean) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.TASBIH_HAPTIC_ENABLED] = enabled
        }
    }

    suspend fun saveLastHadith(hadithNumber: Int, snippet: String) {
        val progress = LastHadithProgress(
            hadithNumber = hadithNumber,
            hadithSnippet = snippet.take(90),
            updatedAtMillis = System.currentTimeMillis()
        )
        context.noorDataStore.edit { prefs ->
            prefs[Keys.LAST_HADITH_JSON] = lastHadithAdapter.toJson(progress)
        }
    }

    suspend fun saveLastKidsProgress(
        surahNumber: Int,
        surahName: String,
        ayahNumber: Int,
        chunkIndex: Int
    ) {
        val progress = LastKidsProgress(
            surahNumber = surahNumber,
            surahName = surahName,
            ayahNumber = ayahNumber,
            chunkIndex = chunkIndex,
            updatedAtMillis = System.currentTimeMillis()
        )
        context.noorDataStore.edit { prefs ->
            prefs[Keys.LAST_KIDS_JSON] = lastKidsAdapter.toJson(progress)
        }
    }

    suspend fun setFridayKahfAlertEnabled(enabled: Boolean) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.FRIDAY_KAHF_ALERT_ENABLED] = enabled
        }
    }

    suspend fun setKhatmaTargetDays(days: Int) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.KHATMA_TARGET_DAYS] = days.coerceIn(3, 365)
        }
    }

    suspend fun saveLastReadPage(page: Int) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.LAST_READ_PAGE] = page.coerceIn(1, 604)
        }
    }

    suspend fun toggleFavoriteAdhkar(dhikrId: String): Boolean {
        var added = false
        context.noorDataStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITE_ADHKAR_IDS] ?: emptySet()).toMutableSet()
            if (current.contains(dhikrId)) {
                current.remove(dhikrId)
                added = false
            } else {
                current.add(dhikrId)
                added = true
            }
            prefs[Keys.FAVORITE_ADHKAR_IDS] = current
        }
        return added
    }

    suspend fun setHifzGuideDismissed(dismissed: Boolean) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.HIFZ_GUIDE_DISMISSED] = dismissed
        }
    }

    suspend fun saveKhatmaPlan(plan: KhatmaPlan) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.KHATMA_PLAN_JSON] = khatmaPlanAdapter.toJson(plan)
            prefs[Keys.KHATMA_TARGET_DAYS] = plan.targetDays.coerceIn(3, 365)
            prefs[Keys.LAST_READ_PAGE] = plan.currentPage.coerceIn(1, 604)
        }
    }
}
