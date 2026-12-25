package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AlafasyOfflineLibraryState
import com.example.audio.AudioPlayerState
import com.example.audio.QuranAudioPlayer
import androidx.room.Room
import com.example.data.local.QuranLineSpacing
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.db.FavoriteItemEntity
import com.example.data.local.db.NoorIslamDatabase
import com.example.data.model.ALAFASY_RECITER_ID
import com.example.data.model.AVAILABLE_RECITERS
import com.example.data.model.AsrMadhab
import com.example.data.model.AyahDisplayItem
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerAlertSettings
import com.example.data.model.PrayerCalculationConfig
import com.example.data.model.SurahContent
import com.example.data.model.SurahDownloadStatus
import com.example.data.model.SurahSummary
import com.example.data.remote.HadithRepository
import com.example.data.remote.QuranRepository
import com.example.notifications.PrayerAlarmReceiver
import com.example.notifications.PrayerNotificationScheduler
import com.example.ui.PrayerUiState
import com.example.ui.components.SurahReaderView
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.DhikrTasbihScreen
import com.example.ui.screens.KhatmaFavoritesScreen
import com.example.ui.screens.PrayerSettingsScreen
import com.example.ui.screens.StorageManagementScreen
import com.example.util.ShareCardContent
import com.example.util.ShareCardGenerator
import com.example.widgets.NoorWidgetUpdater
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun dismissNotificationOnboardingIfPresent() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("decline_notifications_button").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("decline_notifications_button").assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("force_decline_notifications_button").assertIsDisplayed().performClick()
            composeRule.waitForIdle()
        }
    }

    @Test
    fun prayerNotification_postsDistinctNotificationWithHadithForExactPrayerOnly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancelAll()
        val shadowNm = Shadows.shadowOf(nm)

        val posted = PrayerNotificationScheduler.postPrayerNotification(
            context = app,
            prayerKey = "Asr",
            arabicName = "العصر",
            time24 = "15:17",
            cityName = "مكة المكرمة"
        )
        assertTrue(posted)
        assertEquals(1, shadowNm.allNotifications.size)

        val extras = shadowNm.allNotifications.first().extras
        val title = extras.getString(Notification.EXTRA_TITLE).orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        assertEquals("حان الآن موعد صلاة العصر", title)
        assertTrue(bigText.contains("(صلى الله عليه وسلم)"))
        assertTrue(bigText.contains("حَبِطَ عَمَلُهُ"))
        assertTrue(bigText.contains("15:17"))
    }

    @Test
    fun prayerAlarms_scheduleAllFiveEvenWithoutExactAlarmPermission_andReceiverPostsNotification() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val prefs = UserPreferencesRepository(app)
        prefs.setAppNotificationsEnabled(true)
        prefs.savePrayerAlertSettings(PrayerAlertSettings())
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancelAll()
        val shadowNm = Shadows.shadowOf(nm)

        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAm = Shadows.shadowOf(alarmManager)

        // Even when exact-alarm permission is NOT granted on Android 12–16, all 5 prayers must schedule cleanly
        val scheduledCount = PrayerNotificationScheduler.scheduleAllPrayers(app)
        assertEquals(5, scheduledCount)
        val mainAlarms = shadowAm.scheduledAlarms.filterNot { scheduled ->
            val savedIntent = Shadows.shadowOf(scheduled.operation).savedIntent
            savedIntent.getBooleanExtra(PrayerNotificationScheduler.EXTRA_IS_PRE_REMINDER, false) ||
                savedIntent.getBooleanExtra(PrayerNotificationScheduler.EXTRA_IS_FRIDAY_KAHF, false)
        }
        assertEquals(5, mainAlarms.size)
        val fridayKahfAlarms = shadowAm.scheduledAlarms.filter { scheduled ->
            Shadows.shadowOf(scheduled.operation).savedIntent
                .getBooleanExtra(PrayerNotificationScheduler.EXTRA_IS_FRIDAY_KAHF, false)
        }
        assertEquals(1, fridayKahfAlarms.size)

        val asrAlarm = mainAlarms.firstOrNull { scheduled ->
            val savedIntent = Shadows.shadowOf(scheduled.operation).savedIntent
            savedIntent.getStringExtra(PrayerNotificationScheduler.EXTRA_PRAYER_KEY) == "Asr"
        }
        assertNotNull("Asr alarm PendingIntent should be scheduled", asrAlarm)

        val asrIntent: Intent = Shadows.shadowOf(asrAlarm!!.operation).savedIntent
        PrayerAlarmReceiver().onReceive(app, asrIntent)

        val deadline = System.currentTimeMillis() + 5_000L
        while (shadowNm.allNotifications.isEmpty() && System.currentTimeMillis() < deadline) {
            Thread.sleep(50L)
        }

        assertEquals(1, shadowNm.allNotifications.size)
        val extras = shadowNm.allNotifications.first().extras
        assertEquals("حان الآن موعد صلاة العصر", extras.getString(Notification.EXTRA_TITLE).orEmpty())
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        assertTrue(bigText.contains("(صلى الله عليه وسلم)"))
        assertTrue(bigText.contains("حَبِطَ عَمَلُهُ"))
    }

    @Test
    fun appMetadataAndBundledOfflineAssetsAreComplete() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("نور الإسلام", context.getString(R.string.app_name))

        val quranRepo = QuranRepository(context)
        val surahs = quranRepo.getSurahs()
        assertEquals(114, surahs.size)

        val baqarah = quranRepo.getSurahContent(2)
        assertEquals(286, baqarah.ayahs.size)

        val searchHits = quranRepo.searchAyahsByWords("الله لا اله الا هو الحي القيوم")
        assertTrue("Ayat al-Kursi should match offline word search", searchHits.any {
            it.surahNumber == 2 && it.ayahNumber == 255
        })

        // Bundled Al-Fatihah is immediately ready offline for all reciters, while uncached Surah 2 is NotDownloaded
        val audioPlayer = QuranAudioPlayer.getInstance(context)
        assertEquals(
            SurahDownloadStatus.Downloaded,
            audioPlayer.getSurahDownloadStatus(1, 7, ALAFASY_RECITER_ID)
        )
        assertEquals(
            SurahDownloadStatus.NotDownloaded,
            audioPlayer.getSurahDownloadStatus(2, 286, ALAFASY_RECITER_ID)
        )

        val dosariFatihahAsset = context.assets.openFd("audio/ar.yasseraldossari/1/1.mp3")
        dosariFatihahAsset.use { assertTrue(it.length > 0L) }

        val hadithRepo = HadithRepository(context)
        val hadiths = hadithRepo.getHadiths()
        assertTrue("Bundled Nawawi hadiths should load offline", hadiths.size >= 40)
        assertNotNull(hadithRepo.pickHadithOfTheDay(hadiths))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h800dp-port")
    fun compactPhoneLayout_rendersMushafReaderAndAllTabs() {
        composeRule.setContent {
            NoorIslamApp()
        }
        dismissNotificationOnboardingIfPresent()

        // Scroll to Surah 1 card in LazyColumn once offline Surahs finish loading, then open Mushaf reader
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            runCatching {
                composeRule.onNodeWithTag("quran_home_list").performScrollToNode(hasTestTag("surah_card_1"))
                true
            }.getOrDefault(false)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("surah_card_1").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 12_000L) {
            if (composeRule.onAllNodesWithTag("mushaf_page_card_1").fetchSemanticsNodes().isNotEmpty()) {
                true
            } else {
                // In Robolectric, the first click right after LazyColumn fling/scroll can be absorbed
                runCatching {
                    if (composeRule.onAllNodesWithTag("surah_card_1").fetchSemanticsNodes().isNotEmpty()) {
                        composeRule.onNodeWithTag("surah_card_1").performClick()
                    }
                }
                false
            }
        }
        composeRule.onNodeWithTag("mushaf_page_card_1").assertIsDisplayed()
        composeRule.onNodeWithTag("surah_back_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // All 4 navigation tabs should be visible on phone bottom bar
        composeRule.onNodeWithTag("nav_tab_quran").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_tafsir").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tafsir_word_search_input").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_hadith").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hadith_search_input").assertIsDisplayed()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val network = cm.activeNetwork
        if (network != null) {
            val caps = org.robolectric.shadows.ShadowNetworkCapabilities.newInstance()
            Shadows.shadowOf(caps).addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
            Shadows.shadowOf(cm).setNetworkCapabilities(network, caps)
        }
        composeRule.onNodeWithTag("nav_tab_fatwa").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fatwa_input").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h800dp-port")
    fun mushafSanctuary_supportsLineSpacingNightModeAndPinnedFocusLock() {
        composeRule.setContent {
            NoorIslamApp()
        }
        dismissNotificationOnboardingIfPresent()

        composeRule.waitUntil(timeoutMillis = 10_000L) {
            runCatching {
                composeRule.onNodeWithTag("quran_home_list").performScrollToNode(hasTestTag("surah_card_2"))
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("surah_card_2").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("mushaf_page_card_2").fetchSemanticsNodes().isNotEmpty()
        }

        // Line spacing cycles comfortably (مريح -> واسع -> معتدل)
        composeRule.onNodeWithTag("line_spacing_toggle_button")
            .assertIsDisplayed()
            .assertTextContains("مريح", substring = true)
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("line_spacing_toggle_button")
                    .assertTextContains("واسع", substring = true)
                true
            }.getOrDefault(false)
        }

        // Dedicated Quran reading night mode toggles cleanly (ليلي -> نهاري -> ليلي)
        composeRule.onNodeWithTag("reading_night_mode_button")
            .assertIsDisplayed()
            .assertTextContains("ليلي", substring = true)
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("reading_night_mode_button")
                    .assertTextContains("نهاري", substring = true)
                true
            }.getOrDefault(false)
        }

        // Page pin locks focus: hides bottom navigation & top controls, shows unpin banner
        composeRule.onNodeWithTag("pin_page_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pinned_mode_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("unpin_page_button").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("nav_tab_tafsir").fetchSemanticsNodes().size)

        // Unpin restores controls & navigation bar
        composeRule.onNodeWithTag("unpin_page_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_tafsir").assertIsDisplayed()
        composeRule.onNodeWithTag("pin_page_button").assertIsDisplayed()
        composeRule.onNodeWithTag("surah_back_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1000dp-h800dp-land")
    fun tabletLandscapeLayout_rendersNavigationRailAndSettingsCleanly() {
        composeRule.setContent {
            NoorIslamApp()
        }
        dismissNotificationOnboardingIfPresent()

        // NavigationRail tabs & Settings should display cleanly in tablet landscape
        composeRule.onNodeWithTag("nav_tab_quran").assertIsDisplayed()
        composeRule.onNodeWithTag("open_settings_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_notifications_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_reading_night_mode_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_friday_kahf_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_test_notification_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_diagnostics_card").performScrollTo().assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("test_prayer_notification_button").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("exact_alarm_settings_button").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("يصل عند وقت كل صلاة", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("تنبيهات تلقائية عند دخول", substring = true).fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("developer_contact_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_back_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun downloadPauseAndResume_transitionsStatusAndReaderControlsCleanly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val audioPlayer = QuranAudioPlayer.getInstance(app)

        audioPlayer.pauseAlafasyOfflineSync()
        assertTrue(audioPlayer.alafasyLibraryState.value.isPaused)
        assertFalse(audioPlayer.alafasyLibraryState.value.isSyncing)

        val partialDir = File(app.filesDir, "quran_audio/ar.abdulbasitmurattal/114")
        partialDir.mkdirs()
        try {
            File(partialDir, "1.mp3").writeBytes(ByteArray(300) { 1 })
            File(partialDir, "2.mp3").writeBytes(ByteArray(300) { 2 })
            val status = audioPlayer.getSurahDownloadStatus(114, 6, "ar.abdulbasitmurattal")
            assertEquals(SurahDownloadStatus.Paused(2, 6), status)
        } finally {
            partialDir.deleteRecursively()
        }

        val sampleSurah = SurahContent(
            summary = SurahSummary(114, "سُورَةُ النَّاسِ", "An-Naas", "Mankind", 6, "Meccan"),
            ayahs = listOf(
                AyahDisplayItem(6231, 1, "قُلْ أَعُوذُ بِرَبِّ النَّاسِ", "", "", 30, 604)
            )
        )
        var pausedClicks by mutableIntStateOf(0)
        var resumedClicks by mutableIntStateOf(0)

        composeRule.setContent {
            val isDownloading = pausedClicks == 0
            SurahReaderView(
                surah = sampleSurah,
                allSurahs = listOf(sampleSurah.summary),
                inSurahSearchQuery = "",
                currentReciter = AVAILABLE_RECITERS.first(),
                downloadStatus = if (isDownloading) {
                    SurahDownloadStatus.Downloading(2, 6)
                } else {
                    SurahDownloadStatus.Paused(2, 6)
                },
                alafasyLibraryState = AlafasyOfflineLibraryState(),
                isMushafMode = true,
                autoNextSurah = false,
                lineSpacing = QuranLineSpacing.COMFORTABLE,
                isReadingNightMode = true,
                isPagePinned = false,
                isLoading = false,
                error = null,
                scrollTargetAyah = null,
                bookmarks = emptyList(),
                lastRead = null,
                audioState = AudioPlayerState(),
                onToggleMushafMode = {},
                onCycleLineSpacing = {},
                onToggleReadingNightMode = {},
                onSetPagePinned = {},
                onBack = {},
                onInSurahSearchChange = {},
                onOpenReciterPicker = {},
                onDownloadOffline = { resumedClicks++ },
                onPauseDownload = { pausedClicks++ },
                onPauseAlafasySync = {},
                onResumeAlafasySync = {},
                onAdvanceToNextSurah = {},
                onRetry = {},
                onClearScrollTarget = {},
                onToggleBookmark = { _, _, _ -> },
                onMarkLastRead = { _, _, _ -> },
                onPlayAyah = { _, _ -> },
                onOpenTafsir = { _, _ -> },
                onShowMessage = {}
            )
        }

        composeRule.onNodeWithTag("pause_surah_download_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(1, pausedClicks)

        composeRule.onNodeWithTag("resume_surah_download_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(1, resumedClicks)
    }

    @Test
    fun prePrayerReminderAndWidgetSnapshot_workCleanly() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancelAll()
        val shadowNm = Shadows.shadowOf(nm)

        val posted = PrayerNotificationScheduler.postPrePrayerReminder(
            context = app,
            prayerKey = "Maghrib",
            arabicName = "المغرب",
            time24 = "18:05",
            cityName = "مكة المكرمة",
            minutesBefore = 5
        )
        assertTrue(posted)
        assertEquals(1, shadowNm.allNotifications.size)
        val title = shadowNm.allNotifications.first().extras.getString(Notification.EXTRA_TITLE).orEmpty()
        assertTrue(title.contains("المغرب"))

        val snapshot = NoorWidgetUpdater.loadSnapshot(app)
        assertTrue(snapshot.hijriDate.isNotBlank())
        assertTrue(snapshot.nextPrayerName.isNotBlank())
        assertTrue(snapshot.dailyWird.isNotBlank())
    }

    @Test
    fun storageManagementAndDhikrCounter_renderAndRespondCorrectly() {
        composeRule.setContent {
            StorageManagementScreen(
                reciters = AVAILABLE_RECITERS,
                statsMap = emptyMap(),
                wifiOnlyDownloads = true,
                onBack = {},
                onRefreshStats = {},
                onToggleWifiOnly = {},
                onStartOrResumeReciterDownload = { _, _ -> },
                onPauseReciterDownload = {},
                onDeleteReciterAudio = {},
                onShowMessage = {}
            )
        }
        composeRule.onNodeWithTag("storage_wifi_only_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("storage_management_list")
            .performScrollToNode(hasTestTag("storage_reciter_card_ar.idrisabkar"))
        composeRule.onNodeWithTag("storage_reciter_card_ar.idrisabkar").assertIsDisplayed()
    }

    @Test
    fun dhikrTasbihCounter_incrementsOnTap() {
        composeRule.setContent {
            DhikrTasbihScreen(
                hapticEnabled = false,
                onBack = {},
                onShowMessage = {}
            )
        }
        composeRule.onNodeWithTag("tasbih_count_text", useUnmergedTree = true).assertTextContains("٠", substring = true)
        composeRule.onNodeWithTag("tasbih_tap_circle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_count_text", useUnmergedTree = true).assertTextContains("١", substring = true)
    }

    @Test
    fun prayerSettingsScreen_updatesCalcConfigAndAlertSettings() {
        var lastCalcConfig = PrayerCalculationConfig()
        var lastAlertSettings = PrayerAlertSettings()
        var lastPreReminderMinutes = 5

        composeRule.setContent {
            PrayerSettingsScreen(
                prayerState = PrayerUiState(),
                calcConfig = lastCalcConfig,
                alertSettings = lastAlertSettings,
                prePrayerReminderMinutes = lastPreReminderMinutes,
                onBack = {},
                onDetectLocation = {},
                onUpdateCalcConfig = { lastCalcConfig = it },
                onUpdateAlertSettings = { lastAlertSettings = it },
                onSelectPrePrayerReminderMinutes = { lastPreReminderMinutes = it },
                onShowMessage = {}
            )
        }

        composeRule.onNodeWithTag("asr_madhab_HANAFI").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(AsrMadhab.HANAFI, lastCalcConfig.asrMadhab)

        composeRule.onNodeWithTag("offset_plus_Fajr").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, lastCalcConfig.offsetFor("Fajr"))

        composeRule.onNodeWithTag("prayer_alert_Fajr_SILENT").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(PrayerAlertMode.SILENT, lastAlertSettings.modeFor("Fajr"))
    }

    @Test
    fun prayerNotification_routesSilentAndNoVibrateChannels_andOffModeSkipsAlarm() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancelAll()
        val shadowNm = Shadows.shadowOf(nm)

        assertTrue(
            PrayerNotificationScheduler.postPrayerNotification(
                context = app,
                prayerKey = "Fajr",
                arabicName = "الفجر",
                time24 = "05:00",
                cityName = "مكة المكرمة",
                isSilent = true,
                vibrate = false
            )
        )
        assertEquals(PrayerNotificationScheduler.CHANNEL_SILENT_ID, shadowNm.allNotifications.last().channelId)

        nm.cancelAll()
        assertTrue(
            PrayerNotificationScheduler.postPrayerNotification(
                context = app,
                prayerKey = "Dhuhr",
                arabicName = "الظهر",
                time24 = "12:15",
                cityName = "مكة المكرمة",
                isSilent = false,
                vibrate = false
            )
        )
        assertEquals(PrayerNotificationScheduler.CHANNEL_NO_VIBRATE_ID, shadowNm.allNotifications.last().channelId)

        val prefs = UserPreferencesRepository(app)
        prefs.setAppNotificationsEnabled(true)
        prefs.savePrayerAlertSettings(
            PrayerAlertSettings().withPrayerMode("Isha", PrayerAlertMode.OFF)
        )
        try {
            val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val shadowAm = Shadows.shadowOf(alarmManager)

            val scheduledCount = PrayerNotificationScheduler.scheduleAllPrayers(app)
            assertEquals(4, scheduledCount)
            val mainKeys = shadowAm.scheduledAlarms.mapNotNull { scheduled ->
                val savedIntent = Shadows.shadowOf(scheduled.operation).savedIntent
                if (savedIntent.getBooleanExtra(PrayerNotificationScheduler.EXTRA_IS_PRE_REMINDER, false)) {
                    null
                } else {
                    savedIntent.getStringExtra(PrayerNotificationScheduler.EXTRA_PRAYER_KEY)
                }
            }.toSet()
            assertFalse(mainKeys.contains("Isha"))
            assertEquals(setOf("Fajr", "Dhuhr", "Asr", "Maghrib"), mainKeys)
        } finally {
            prefs.savePrayerAlertSettings(PrayerAlertSettings())
        }
    }

    @Test
    fun adhkarScreen_incrementsCounterAndUpdatesProgress() {
        composeRule.setContent {
            AdhkarScreen(
                hapticEnabled = false,
                onBack = {},
                onShowMessage = {}
            )
        }
        composeRule.onNodeWithTag("adhkar_progress_text").assertTextContains("٠", substring = true)
        composeRule.onNodeWithTag("dhikr_counter_m_1").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adhkar_list").performScrollToNode(hasTestTag("adhkar_progress_text"))
        composeRule.onNodeWithTag("adhkar_progress_text").assertTextContains("١", substring = true)
    }

    @Test
    fun adhkarScreen_globalSearchAndFavoritesAndCategoriesFlow() {
        composeRule.setContent {
            AdhkarScreen(
                hapticEnabled = false,
                onBack = {},
                onShowMessage = {}
            )
        }
        // Toggle favorite on first morning entry
        composeRule.onNodeWithTag("dhikr_fav_m_1").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Switch to Favorites tab and confirm m_1 is listed
        composeRule.onNodeWithTag("adhkar_tab_FAVORITES").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dhikr_card_m_1").assertIsDisplayed()

        // Switch to Categories browser and open Travel
        composeRule.onNodeWithTag("adhkar_tab_CATEGORIES").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adhkar_categories_browser")
            .performScrollToNode(hasTestTag("adhkar_grid_TRAVEL"))
        composeRule.onNodeWithTag("adhkar_grid_TRAVEL").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dhikr_card_tr_1").assertIsDisplayed()

        // Global search across ALL categories
        composeRule.onNodeWithTag("adhkar_search_input").performTextInput("الكرسي")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adhkar_search_results").assertIsDisplayed()
        composeRule.onNodeWithTag("adhkar_search_count").assertIsDisplayed()

        // Clear search restores segmented tabs
        composeRule.onNodeWithTag("adhkar_search_clear").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adhkar_segmented_tabs").assertIsDisplayed()
    }

    @Test
    fun khatmaFavoritesScreen_updatesTargetDaysAndDisplaysDailyPlan() {
        var selectedDays by mutableIntStateOf(30)
        var currentPage by mutableIntStateOf(1)
        val sampleFavorite = FavoriteItemEntity(
            itemKey = "hadith:1",
            itemType = "HADITH",
            title = "الأعمال بالنيات",
            content = "إنما الأعمال بالنيات وإنما لكل امرئ ما نوى",
            source = "الأربعون النووية",
            referenceNumber = 1
        )
        composeRule.setContent {
            KhatmaFavoritesScreen(
                lastRead = null,
                lastReadPage = currentPage,
                lastKidsProgress = null,
                khatmaTargetDays = selectedDays,
                favorites = listOf(sampleFavorite),
                onBack = {},
                onContinueReading = {},
                onOpenKidsHifz = {},
                onUpdateKhatmaDays = { selectedDays = it },
                onUpdateCurrentPage = { currentPage = it },
                onRemoveFavorite = {},
                onShareCard = { _, _, _, _ -> },
                onShowMessage = {}
            )
        }
        composeRule.onNodeWithTag("khatma_days_15").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(15, selectedDays)
        composeRule.onNodeWithTag("khatma_favorites_list")
            .performScrollToNode(hasTestTag("khatma_pages_per_day"))
        composeRule.onNodeWithTag("khatma_pages_per_day").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("٤١ ص", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        composeRule.onNodeWithTag("khatma_favorites_list")
            .performScrollToNode(hasTestTag("favorite_item_hadith:1"))
        composeRule.onNodeWithTag("favorite_item_hadith:1").assertIsDisplayed()
    }

    @Test
    fun shareCardGenerator_fridayKahfNotification_andWidgetFallbackWorkOffline() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancelAll()
        val shadowNm = Shadows.shadowOf(nm)

        val bitmap = ShareCardGenerator.renderCardBitmap(
            context = app,
            content = ShareCardContent(
                title = "آية وتدبر",
                mainText = "﴿إِنَّ مَعَ الْعُسْرِ يُسْرًا﴾",
                noteText = "بشارة بأن الفرج قريب مع كل شدة.",
                source = "سورة الشرح • آية ٦"
            )
        )
        assertEquals(1080, bitmap.width)
        assertEquals(1350, bitmap.height)
        bitmap.recycle()

        val fallback = NoorWidgetUpdater.fallbackSnapshot()
        assertTrue(fallback.hijriDate.isNotBlank())
        assertTrue(fallback.nextPrayerName.isNotBlank())
        assertTrue(fallback.dailyWird.isNotBlank())

        assertTrue(PrayerNotificationScheduler.postFridayKahfNotification(app))
        assertEquals(1, shadowNm.allNotifications.size)
        assertEquals(PrayerNotificationScheduler.CHANNEL_FRIDAY_KAHF_ID, shadowNm.allNotifications.first().channelId)
    }

    @Test
    fun roomFavoriteDao_insertsObservesAndDeletesCleanly() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, NoorIslamDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.favoriteDao()
            val item = FavoriteItemEntity(
                itemKey = "fatwa:42",
                itemType = "FATWA",
                title = "حكم قصر الصلاة",
                content = "يجوز للمسافر قصر الصلاة الرباعية ركعتين.",
                source = "مساعد الفتوى"
            )
            dao.upsert(item)
            val saved = dao.observeAll().first()
            assertEquals(1, saved.size)
            assertEquals("fatwa:42", saved.first().itemKey)

            dao.deleteByKey("fatwa:42")
            assertTrue(dao.observeAll().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun expandedWidgetsAndSkeletonLoaders_renderCleanly() {
        val fallback = NoorWidgetUpdater.fallbackSnapshot()
        assertTrue(fallback.cityName.isNotBlank())
        assertTrue(fallback.dailyDhikr.isNotBlank())
        assertTrue(fallback.lastReadSurah.isNotBlank())
        assertTrue(fallback.lastReadPage in 1..604)
        assertTrue(fallback.khatmaPercent in 0..100)

        composeRule.setContent {
            androidx.compose.foundation.layout.Column {
                com.example.ui.components.SurahListSkeleton(count = 2)
                com.example.ui.components.TafsirCardSkeleton()
                com.example.ui.components.FatwaAnswerSkeleton()
            }
        }
        composeRule.onNodeWithTag("surah_list_skeleton").assertIsDisplayed()
        composeRule.onNodeWithTag("tafsir_card_skeleton").assertIsDisplayed()
        composeRule.onNodeWithTag("fatwa_answer_skeleton").assertIsDisplayed()
    }

    @Test
    fun fatwaScreen_showsOfflineBannerAndRetryButtonWhenDisconnected() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        Shadows.shadowOf(cm).setNetworkCapabilities(cm.activeNetwork, null)
        @Suppress("DEPRECATION")
        Shadows.shadowOf(cm).setActiveNetworkInfo(null)

        composeRule.setContent {
            com.example.ui.screens.FatwaScreen(
                fatwaState = com.example.ui.FatwaUiState(),
                onInputChange = {},
                onSendQuestion = {},
                onRetryError = {},
                onClearChat = {},
                onOpenSettings = {},
                onShowMessage = {}
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fatwa_offline_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("fatwa_offline_retry_button").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("أهلاً بك في مساعد البحث الفقهي", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("fatwa_input").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("مواضيع مقترحة للبدء:", substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun widgetPreferencesAndVisualRenderers_workAcrossAllThemes() {
        val app = ApplicationProvider.getApplicationContext<Application>()

        com.example.widgets.WidgetPreferences.resetTasbihCount(app)
        assertEquals(1, com.example.widgets.WidgetPreferences.incrementTasbihCount(app))
        assertEquals(2, com.example.widgets.WidgetPreferences.incrementTasbihCount(app))
        com.example.widgets.WidgetPreferences.resetTasbihCount(app)
        assertEquals(0, com.example.widgets.WidgetPreferences.getTasbihCount(app))

        val stepped = com.example.widgets.WidgetPreferences.stepAdhkarIndex(app, "morning", 1, 5)
        assertEquals(1, stepped)
        val back = com.example.widgets.WidgetPreferences.stepAdhkarIndex(app, "morning", -1, 5)
        assertEquals(0, back)
        assertEquals(0, com.example.widgets.WidgetPreferences.getAdhkarIndex(app, "evening", 5))

        com.example.widgets.WidgetThemeStyle.entries.forEach { theme ->
            val arc = com.example.widgets.WidgetVisualRenderer.renderCircularPrayerArc(
                context = app, prayerName = "المغرب", remainingText = "02:16", progressFraction = 0.7f, theme = theme
            )
            assertTrue(arc.width > 0 && arc.height > 0)
            arc.recycle()

            val clock = com.example.widgets.WidgetVisualRenderer.renderLuxuryClockHero(
                context = app, timeText = "10:31", arabicDayName = "الجمعة", theme = theme
            )
            assertTrue(clock.width > 0 && clock.height > 0)
            clock.recycle()

            val strip = com.example.widgets.WidgetVisualRenderer.renderPrayerTimelineStrip(
                context = app,
                prayers = listOf(Triple("Fajr", "الفجر", "05:00"), Triple("Maghrib", "المغرب", "17:48")),
                activeKey = "Maghrib",
                theme = theme
            )
            assertTrue(strip.width > 0 && strip.height > 0)
            strip.recycle()

            val medallion = com.example.widgets.WidgetVisualRenderer.renderOrnateDayMedallion(
                context = app,
                day = 13,
                theme = theme
            )
            assertTrue(medallion.width > 0 && medallion.height > 0)
            medallion.recycle()
        }
        assertEquals("﴿ ١٣ ﴾", com.example.widgets.WidgetContentProvider.formatOrnateDay(13))
    }

    @Test
    fun widgetStudioScreen_changesThemeAndFontScale() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        composeRule.setContent {
            com.example.ui.screens.WidgetStudioScreen(
                onBack = {},
                onShowMessage = {}
            )
        }
        composeRule.onNodeWithTag("widget_theme_islamic_pattern").performScrollTo().performClick()
        composeRule.onNodeWithTag("widget_scale_large").performScrollTo().performClick()
        composeRule.waitForIdle()
        val saved = com.example.widgets.WidgetPreferences.getCustomization(app)
        assertEquals(com.example.widgets.WidgetThemeStyle.ISLAMIC_PATTERN, saved.theme)
        assertEquals(com.example.widgets.WidgetFontScale.LARGE, saved.fontScale)
        composeRule.onNodeWithTag("widget_studio_apply_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun kidsHifzRepository_awardsAtMostOneStarPerAyah() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, NoorIslamDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = com.example.data.local.db.NoorLocalRepository(db)

            val first = repo.recordKidsPracticeSession(surahNumber = 112, ayahNumber = 1, starsEarned = 1)
            assertEquals(1, first.totalStars)
            assertEquals(1, first.totalRepetitionsCompleted)

            // Completing the same ayah again must NOT award another star
            val second = repo.recordKidsPracticeSession(surahNumber = 112, ayahNumber = 1, starsEarned = 1)
            assertEquals(1, second.totalStars)
            assertEquals(2, second.totalRepetitionsCompleted)

            val masterySame = repo.kidsMasteryMap.first()["112:1"]
            assertEquals(1, masterySame?.stars)
            assertEquals(2, masterySame?.practiceCount)

            // Completing a DIFFERENT ayah awards a second star
            val third = repo.recordKidsPracticeSession(surahNumber = 112, ayahNumber = 2, starsEarned = 1)
            assertEquals(2, third.totalStars)
            assertEquals(1, repo.kidsMasteryMap.first()["112:2"]?.stars)
        } finally {
            db.close()
        }
    }

    @Test
    fun kidsHifzScreen_disablesEarnStarButtonAfterClaimingAyah() {
        val sampleSurah = com.example.data.model.SurahContent(
            summary = com.example.data.model.SurahSummary(
                number = 112,
                name = "سورة الإخلاص",
                englishName = "Al-Ikhlas",
                englishNameTranslation = "Sincerity",
                numberOfAyahs = 2,
                revelationType = "Meccan"
            ),
            ayahs = listOf(
                com.example.data.model.AyahDisplayItem(
                    globalNumber = 6222,
                    numberInSurah = 1,
                    uthmaniText = "قُلْ هُوَ اللَّهُ أَحَدٌ",
                    tafsirText = "قل يا محمد إن الله واحد لا شريك له.",
                    audioUrl = "",
                    juz = 30,
                    page = 604
                ),
                com.example.data.model.AyahDisplayItem(
                    globalNumber = 6223,
                    numberInSurah = 2,
                    uthmaniText = "اللَّهُ الصَّمَدُ",
                    tafsirText = "الله الذي يُقصد في الحوائج كلها.",
                    audioUrl = "",
                    juz = 30,
                    page = 604
                )
            )
        )
        val recordedCalls = mutableListOf<Pair<Int, Int>>()
        val claimedKeys = androidx.compose.runtime.mutableStateOf(emptySet<String>())

        composeRule.setContent {
            com.example.ui.screens.KidsHifzScreen(
                surahContent = sampleSurah,
                calmReciters = emptyList(),
                selectedReciterId = "",
                kidsStats = com.example.data.local.db.KidsHifzStatsEntity(),
                earnedStarAyahKeys = claimedKeys.value,
                lastKidsProgress = null,
                audioState = com.example.audio.AudioPlayerState(),
                onBack = {},
                onSelectSurah = { _, _ -> },
                onSelectReciter = {},
                onPlayAyahRepeated = { _, _, _ -> },
                onRecordPracticeSession = { s, a, _ ->
                    recordedCalls.add(s to a)
                    claimedKeys.value = claimedKeys.value + "$s:$a"
                },
                onSaveLastKidsPosition = { _, _, _, _ -> },
                onShowMessage = {}
            )
        }

        // First ayah button starts enabled
        composeRule.onNodeWithTag("kids_earn_star_button")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(112 to 1), recordedCalls)
        // Same ayah button is now disabled and badge is visible
        composeRule.onNodeWithTag("kids_earn_star_button")
            .assertIsNotEnabled()
        composeRule.onNodeWithTag("kids_ayah_star_badge")
            .performScrollTo()
            .assertIsDisplayed()

        // Navigate to next ayah -> button is enabled again
        composeRule.onNodeWithText("التالي").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kids_earn_star_button")
            .performScrollTo()
            .assertIsEnabled()
    }

    @Test
    fun hadithRepository_parsesExternalBukhariAndMuslimJsonCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = HadithRepository(context)
        val sampleJson = """
            {
              "metadata": {"name": "Sahih al Bukhari"},
              "hadiths": [
                {
                  "hadithnumber": 1,
                  "arabicnumber": 1,
                  "text": "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى.",
                  "grades": [],
                  "reference": {"book": 1, "hadith": 1}
                },
                {
                  "hadithnumber": 2,
                  "arabicnumber": 2,
                  "text": "أَحْيَانًا يَأْتِينِي مِثْلَ صَلْصَلَةِ الْجَرَسِ",
                  "grades": [],
                  "reference": {"book": 1, "hadith": 2}
                }
              ]
            }
        """.trimIndent()

        val bukhari = repo.parseExternalHadithJson(com.example.data.model.HadithCollection.BUKHARI, sampleJson)
        val muslim = repo.parseExternalHadithJson(com.example.data.model.HadithCollection.MUSLIM, sampleJson)

        assertEquals(2, bukhari.size)
        assertEquals(2, muslim.size)
        assertEquals("hadith:bukhari:1", bukhari.first().favoriteKey())
        assertEquals("hadith:muslim:1", muslim.first().favoriteKey())
        assertEquals(1, bukhari.first().bookNumber)
        assertTrue(bukhari.first().source.contains("صحيح البخاري"))
        assertTrue(muslim.first().source.contains("صحيح مسلم"))
        assertTrue(bukhari.first().id != muslim.first().id)
    }

    @Test
    fun surahReaderView_opensInSurahSearchBarInMushafMode() {
        val sampleSurah = SurahContent(
            summary = SurahSummary(1, "سُورَةُ الْفَاتِحَةِ", "Al-Fatihah", "The Opening", 7, "Meccan"),
            ayahs = listOf(
                AyahDisplayItem(1, 1, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", "", "", 1, 1),
                AyahDisplayItem(2, 2, "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ", "", "", 1, 1)
            )
        )
        var typedQuery by androidx.compose.runtime.mutableStateOf("")

        composeRule.setContent {
            SurahReaderView(
                surah = sampleSurah,
                allSurahs = listOf(sampleSurah.summary),
                inSurahSearchQuery = typedQuery,
                currentReciter = AVAILABLE_RECITERS.first(),
                downloadStatus = SurahDownloadStatus.Downloaded,
                alafasyLibraryState = AlafasyOfflineLibraryState(),
                isMushafMode = true,
                autoNextSurah = false,
                lineSpacing = QuranLineSpacing.COMFORTABLE,
                isReadingNightMode = true,
                isPagePinned = false,
                isLoading = false,
                error = null,
                scrollTargetAyah = null,
                bookmarks = emptyList(),
                lastRead = null,
                audioState = AudioPlayerState(),
                onToggleMushafMode = {},
                onCycleLineSpacing = {},
                onToggleReadingNightMode = {},
                onSetPagePinned = {},
                onBack = {},
                onInSurahSearchChange = { typedQuery = it },
                onOpenReciterPicker = {},
                onDownloadOffline = {},
                onPauseDownload = {},
                onPauseAlafasySync = {},
                onResumeAlafasySync = {},
                onAdvanceToNextSurah = {},
                onRetry = {},
                onClearScrollTarget = {},
                onToggleBookmark = { _, _, _ -> },
                onMarkLastRead = { _, _, _ -> },
                onPlayAyah = { _, _ -> },
                onOpenTafsir = { _, _ -> },
                onShowMessage = {}
            )
        }

        // In-surah search input starts hidden
        assertEquals(0, composeRule.onAllNodesWithTag("in_surah_search_input").fetchSemanticsNodes().size)

        // Tap search icon next to Surah title while in continuous Mushaf mode
        composeRule.onNodeWithTag("toggle_in_surah_search").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("in_surah_search_input").assertIsDisplayed().performTextInput("الحمد")
        composeRule.waitForIdle()
        assertEquals("الحمد", typedQuery)
    }

    @Test
    fun hadithScreen_showsDownloadCardWhenBukhariNotDownloaded() {
        var downloadClicked = false
        composeRule.setContent {
            com.example.ui.screens.HadithScreen(
                hadithState = com.example.ui.HadithUiState(
                    selectedCollection = com.example.data.model.HadithCollection.BUKHARI,
                    downloadedCollections = setOf(com.example.data.model.HadithCollection.NAWAWI),
                    allHadiths = emptyList(),
                    isLoading = false
                ),
                onSelectCollection = {},
                onDownloadCollection = { downloadClicked = true },
                onDeleteCollection = {},
                onSelectCategory = {},
                onSearchChange = {},
                onOpenSettings = {},
                onShowMessage = {}
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hadith_collection_BUKHARI").assertIsDisplayed()
        composeRule.onNodeWithTag("hadith_download_card_BUKHARI").assertIsDisplayed()
        composeRule.onNodeWithTag("hadith_download_collection_button").assertIsDisplayed().performClick()
        assertTrue(downloadClicked)
    }

    @Test
    fun hafsFontAndContinuousReciters_areFullyConfigured() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val quranRepo = QuranRepository(context)
        val fatihah = quranRepo.getSurahContent(1)
        val ayah4 = fatihah.ayahs.first { it.numberInSurah == 4 }.uthmaniText
        assertTrue(
            "Al-Fatihah 1:4 must contain Hafs U+0670 dagger alif in مَٰلِكِ, was: $ayah4",
            ayah4.contains("\u0645\u064E\u0670\u0644\u0650\u0643\u0650")
        )

        val amiriQuranBytes = context.resources.openRawResource(R.font.amiri_quran).use { it.readBytes() }
        assertTrue(
            "amiri_quran.ttf must be full Arabic/Uthmani font (>100KB), was ${amiriQuranBytes.size} bytes",
            amiriQuranBytes.size > 100_000
        )

        assertEquals(13, AVAILABLE_RECITERS.size)
        AVAILABLE_RECITERS.forEach { reciter ->
            val surahUrl = reciter.buildSurahUrl(1)
            assertTrue(
                "Reciter ${reciter.id} must use direct cdn.mp3quran.net HTTPS URL without 301 redirect: $surahUrl",
                surahUrl != null &&
                    surahUrl.startsWith("https://cdn.mp3quran.net/audio/") &&
                    surahUrl.endsWith("/001.mp3")
            )
        }
    }

    @Test
    fun miniAudioPlayerBar_displaysContinuousProgressAndDiscreteAyahLabel() {
        val state = androidx.compose.runtime.mutableStateOf(
            AudioPlayerState(
                isVisible = true,
                surahNumber = 2,
                surahName = "سورة البقرة",
                ayahNumber = 1,
                totalAyahs = 286,
                reciterName = "مشاري راشد العفاسي",
                isPlaying = true,
                isContinuousSurahPlayback = true,
                currentPositionMs = 45_000,
                durationMs = 130_000
            )
        )
        composeRule.setContent {
            com.example.ui.components.MiniAudioPlayerBar(
                audioState = state.value,
                onTogglePlayPause = {},
                onPrevAyah = {},
                onNextAyah = {},
                onClose = {}
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("تلاوة متصلة", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("00:45 / 02:10", substring = true).assertIsDisplayed()

        state.value = state.value.copy(isContinuousSurahPlayback = false, ayahNumber = 2)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("آية ٢", substring = true).assertIsDisplayed()
    }

    @Test
    fun hadithBooks_assignsAuthenticTitlesAndCategories() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = HadithRepository(context)
        val json = """
            {
              "metadata": {"name": "Sahih"},
              "hadiths": [
                {
                  "hadithnumber": 1,
                  "arabicnumber": 1,
                  "text": "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ",
                  "reference": {"book": 1, "hadith": 1}
                },
                {
                  "hadithnumber": 349,
                  "arabicnumber": 349,
                  "text": "فُرِضَتِ الصَّلَاةُ خَمْسِينَ ثُمَّ أُمِرْتُ بِخَمْسٍ",
                  "reference": {"book": 8, "hadith": 1}
                }
              ]
            }
        """.trimIndent()

        val bukhari = repo.parseExternalHadithJson(com.example.data.model.HadithCollection.BUKHARI, json)
        assertEquals("كتاب بدء الوحي", bukhari[0].bookTitle)
        assertEquals(com.example.data.model.HadithCategory.FAITH, bukhari[0].category)
        assertEquals("كتاب الصلاة", bukhari[1].bookTitle)
        assertEquals(com.example.data.model.HadithCategory.WORSHIP, bukhari[1].category)

        val muslim = repo.parseExternalHadithJson(com.example.data.model.HadithCollection.MUSLIM, json)
        assertEquals("كتاب الإيمان", muslim[0].bookTitle)
        assertEquals(com.example.data.model.HadithCategory.FAITH, muslim[0].category)

        val highlighted = com.example.ui.components.buildHighlightedHadithText(
            text = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ",
            rawQuery = "الاعمال",
            highlightBackground = androidx.compose.ui.graphics.Color.Yellow,
            highlightContent = androidx.compose.ui.graphics.Color.Black
        )
        assertTrue(
            "Expected diacritic-insensitive match highlight span",
            highlighted.spanStyles.isNotEmpty()
        )
    }

    @Test
    fun hadithScreen_supportsQuickSearchChipsAndChaptersFiltering() {
        val sampleHadiths = listOf(
            com.example.data.model.HadithItem(
                id = 100_001,
                number = 1,
                text = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى.",
                category = com.example.data.model.HadithCategory.FAITH,
                source = "صحيح البخاري • كتاب بدء الوحي • حديث ١",
                collection = com.example.data.model.HadithCollection.BUKHARI,
                bookNumber = 1,
                bookTitle = "كتاب بدء الوحي"
            ),
            com.example.data.model.HadithItem(
                id = 100_002,
                number = 349,
                text = "الصَّلَاةُ عِمَادُ الدِّينِ وَنُورٌ لِلْمُؤْمِنِ.",
                category = com.example.data.model.HadithCategory.WORSHIP,
                source = "صحيح البخاري • كتاب الصلاة • حديث ٣٤٩",
                collection = com.example.data.model.HadithCollection.BUKHARI,
                bookNumber = 8,
                bookTitle = "كتاب الصلاة"
            )
        )
        var searchQuery by androidx.compose.runtime.mutableStateOf("")
        var selectedCategory by androidx.compose.runtime.mutableStateOf(com.example.data.model.HadithCategory.ALL)

        composeRule.setContent {
            com.example.ui.screens.HadithScreen(
                hadithState = com.example.ui.HadithUiState(
                    selectedCollection = com.example.data.model.HadithCollection.BUKHARI,
                    downloadedCollections = setOf(
                        com.example.data.model.HadithCollection.NAWAWI,
                        com.example.data.model.HadithCollection.BUKHARI
                    ),
                    allHadiths = sampleHadiths,
                    hadithOfTheDay = sampleHadiths.first(),
                    selectedCategory = selectedCategory,
                    searchQuery = searchQuery,
                    isLoading = false
                ),
                onSelectCollection = {},
                onSelectCategory = { selectedCategory = it },
                onSearchChange = { searchQuery = it },
                onOpenSettings = {},
                onShowMessage = {}
            )
        }
        composeRule.waitForIdle()

        // Quick search suggestion chip works
        composeRule.onNodeWithTag("hadith_quick_search_chip_0").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals("النية", searchQuery)

        // Clear search
        composeRule.onNodeWithTag("hadith_search_clear").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals("", searchQuery)

        // Open chapters bottom sheet and select Book 1
        composeRule.onNodeWithTag("hadith_chapters_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hadith_chapter_item_1").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hadith_active_chapter_clear").assertIsDisplayed()
        composeRule.onNodeWithTag("hadith_font_increase").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("hadith_font_decrease").assertIsDisplayed().performClick()
    }

    @Test
    fun hadithEditorialCard_displaysLongHadithInFullWithoutExpandButton() {
        val endingMarker = "وآخر الحديث ظاهر بالكامل دون أي اقتطاع."
        val longText = buildString {
            repeat(10) {
                append("عن أبي هريرة رضي الله عنه قال: قال رسول الله صلى الله عليه وسلم كلاماً جامعاً مباركاً في الخير والبر والإحسان. ")
            }
            append(endingMarker)
        }
        val longHadith = com.example.data.model.HadithItem(
            id = 100_999,
            number = 999,
            text = longText,
            category = com.example.data.model.HadithCategory.ETHICS,
            source = "صحيح البخاري • كتاب الأدب • حديث ٩٩٩",
            collection = com.example.data.model.HadithCollection.BUKHARI,
            bookNumber = 78,
            bookTitle = "كتاب الأدب"
        )

        composeRule.setContent {
            com.example.ui.components.HadithEditorialCard(
                hadith = longHadith,
                searchQuery = "",
                fontSizeSp = 20f,
                isFavorite = false,
                favTestTag = "hadith_fav_bukhari_999",
                onSelectChapter = {},
                onToggleFavorite = {},
                onShareCard = {},
                onCopy = {},
                onShare = {},
                onAddToSrs = {}
            )
        }
        composeRule.waitForIdle()

        assertEquals(0, composeRule.onAllNodesWithText("عرض الحديث كاملاً").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("hadith_expand_toggle_bukhari_999").fetchSemanticsNodes().size)
        composeRule.onNodeWithText(endingMarker, substring = true).assertIsDisplayed()
    }

    @Test
    fun kidsHifzScreen_showsMethodGuideDialogAndRenamesToMasarAlHifz() {
        var dismissForeverCalled = false
        composeRule.setContent {
            com.example.ui.screens.KidsHifzScreen(
                surahContent = null,
                calmReciters = emptyList(),
                selectedReciterId = "",
                kidsStats = com.example.data.local.db.KidsHifzStatsEntity(),
                earnedStarAyahKeys = emptySet(),
                lastKidsProgress = null,
                audioState = com.example.audio.AudioPlayerState(),
                hifzGuideDismissed = false,
                onDismissGuideForever = { dismissForeverCalled = true },
                onBack = {},
                onSelectSurah = { _, _ -> },
                onSelectReciter = {},
                onPlayAyahRepeated = { _, _, _ -> },
                onRecordPracticeSession = { _, _, _ -> },
                onSaveLastKidsPosition = { _, _, _, _ -> },
                onShowMessage = {}
            )
        }
        composeRule.waitForIdle()

        // Guide dialog pops up automatically with user's method steps
        composeRule.onNodeWithTag("hifz_guide_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("دليل خطوات الحفظ المتقن").assertIsDisplayed()
        composeRule.onNodeWithText("اسمع الآية ٣ مرات مع التتبع").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("سمّع الآية مرتين غيباً").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hifz_guide_start_button").performClick()
        composeRule.waitForIdle()

        // Dialog dismissed, header shows new general name (no "حفظ الأطفال")
        assertEquals(0, composeRule.onAllNodesWithTag("hifz_guide_dialog").fetchSemanticsNodes().size)
        composeRule.onNodeWithText("مسار الحفظ").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("حفظ الأطفال", substring = true).fetchSemanticsNodes().size)

        // Reopen guide from top bar and dismiss forever
        composeRule.onNodeWithTag("hifz_guide_open_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hifz_guide_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("hifz_guide_dont_show_again_button").performClick()
        composeRule.waitForIdle()
        assertTrue(dismissForeverCalled)
        assertEquals(0, composeRule.onAllNodesWithTag("hifz_guide_dialog").fetchSemanticsNodes().size)
    }

    @Test
    fun prayerNotifications_schedulesExactFiveMinPreAdhanAndDistinctAdhanNotifications() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val prefs = UserPreferencesRepository(app)
        prefs.setAppNotificationsEnabled(true)
        prefs.setPrePrayerReminderMinutes(5)
        prefs.savePrayerAlertSettings(PrayerAlertSettings())

        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAm = Shadows.shadowOf(alarmManager)
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)

        PrayerNotificationScheduler.scheduleAllPrayers(app)

        val mainAlarms = mutableMapOf<String, Long>()
        val preAlarms = mutableMapOf<String, Pair<Long, Long>>()
        for (scheduled in shadowAm.scheduledAlarms) {
            val savedIntent = Shadows.shadowOf(scheduled.operation).savedIntent
            val key = savedIntent.getStringExtra(PrayerNotificationScheduler.EXTRA_PRAYER_KEY) ?: continue
            val isPre = savedIntent.getBooleanExtra(PrayerNotificationScheduler.EXTRA_IS_PRE_REMINDER, false)
            if (isPre) {
                val adhanRef = savedIntent.getLongExtra(PrayerNotificationScheduler.EXTRA_ADHAN_TRIGGER_MILLIS, 0L)
                preAlarms[key] = scheduled.triggerAtTime to adhanRef
            } else {
                mainAlarms[key] = scheduled.triggerAtTime
            }
        }

        assertEquals(5, mainAlarms.size)
        // Every prayer with pre-reminder scheduled must trigger exactly 5 min BEFORE adhan
        assertTrue("Expected pre-prayer alarms to be scheduled", preAlarms.isNotEmpty())
        preAlarms.forEach { (key, pair) ->
            val (preTrigger, adhanRef) = pair
            val mainTrigger = mainAlarms.getValue(key)
            assertEquals("Pre-reminder should carry exact adhan timestamp for $key", mainTrigger, adhanRef)
            assertEquals(
                "Pre-reminder for $key must fire exactly 5 minutes before adhan",
                5 * 60_000L,
                mainTrigger - preTrigger
            )
        }

        // Pre-prayer channel must be HIGH importance (not silent/low) and post distinct notification from adhan
        nm.cancelAll()
        PrayerNotificationScheduler.ensureChannel(app)
        val preChannel = nm.getNotificationChannel(PrayerNotificationScheduler.CHANNEL_PRE_PRAYER_ID)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, preChannel?.importance)
        assertEquals("pre_prayer_alert_channel", PrayerNotificationScheduler.CHANNEL_PRE_PRAYER_ID)

        assertTrue(
            PrayerNotificationScheduler.postPrePrayerReminder(
                context = app,
                prayerKey = "Dhuhr",
                arabicName = "الظهر",
                time24 = "12:15",
                cityName = "مكة المكرمة",
                minutesBefore = 5
            )
        )
        assertTrue(
            PrayerNotificationScheduler.postPrayerNotification(
                context = app,
                prayerKey = "Dhuhr",
                arabicName = "الظهر",
                time24 = "12:15",
                cityName = "مكة المكرمة"
            )
        )
        assertEquals(
            "Pre-prayer reminder and adhan notification must remain as two distinct notifications",
            2,
            shadowNm.allNotifications.size
        )
    }

    @Test
    fun khatmaPlannerScreen_displaysExpectedDateSwitchesModesAndTracksJuz() {
        val planState = androidx.compose.runtime.mutableStateOf(
            com.example.data.model.KhatmaPlan(
                targetDays = 30,
                currentPage = 1,
                dailyMode = com.example.data.model.KhatmaDailyMode.BY_DURATION.name,
                customDailyPages = 20,
                divideByPrayers = true
            )
        )

        composeRule.setContent {
            com.example.ui.screens.KhatmaPlannerScreen(
                plan = planState.value,
                onBack = {},
                onContinueReading = {},
                onSelectMode = { mode ->
                    planState.value = planState.value.copy(dailyMode = mode.name)
                },
                onSelectTargetDays = { days ->
                    planState.value = planState.value.copy(targetDays = days)
                },
                onSelectCustomDailyPages = { pages ->
                    planState.value = planState.value.copy(customDailyPages = pages)
                },
                onToggleDivideByPrayers = { enabled ->
                    planState.value = planState.value.copy(divideByPrayers = enabled)
                },
                onUpdateCurrentPage = { page ->
                    planState.value = planState.value.copy(currentPage = page)
                },
                onCompleteTodayWird = {
                    planState.value = com.example.data.model.KhatmaPlannerCalculator.markTodayWirdCompleted(planState.value)
                },
                onStartNewKhatma = { countCompleted ->
                    planState.value = com.example.data.model.KhatmaPlannerCalculator.startNewKhatma(
                        planState.value,
                        countCompleted
                    )
                },
                onShowMessage = {}
            )
        }
        composeRule.waitForIdle()

        // Hero expected date & today's wird range are visible
        composeRule.onNodeWithTag("khatma_expected_date_text").assertIsDisplayed()
        composeRule.onNodeWithTag("khatma_planner_list")
            .performScrollToNode(hasTestTag("khatma_today_wird_range"))
        composeRule.onNodeWithTag("khatma_today_wird_range").assertIsDisplayed()

        // Switch mode to BY_DAILY_PAGES and select 10 pages/day preset
        composeRule.onNodeWithTag("khatma_planner_list")
            .performScrollToNode(hasTestTag("khatma_mode_BY_DAILY_PAGES"))
        composeRule.onNodeWithTag("khatma_mode_BY_DAILY_PAGES").performClick()
        composeRule.waitForIdle()
        assertEquals(com.example.data.model.KhatmaDailyMode.BY_DAILY_PAGES.name, planState.value.dailyMode)

        composeRule.onNodeWithTag("khatma_planner_list")
            .performScrollToNode(hasTestTag("khatma_daily_preset_10"))
        composeRule.onNodeWithTag("khatma_daily_preset_10").performClick()
        composeRule.waitForIdle()
        assertEquals(10, planState.value.customDailyPages)

        // Complete today's wird -> advances currentPage to 10 and disables button
        composeRule.onNodeWithTag("khatma_planner_list")
            .performScrollToNode(hasTestTag("khatma_complete_today_wird_button"))
        composeRule.onNodeWithTag("khatma_complete_today_wird_button")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()
        assertEquals(10, planState.value.currentPage)
        assertEquals(1, planState.value.streakDays)
        composeRule.onNodeWithTag("khatma_complete_today_wird_button").assertIsNotEnabled()

        // Tap Juz 2 chip -> jumps to page 22
        composeRule.onNodeWithTag("khatma_planner_list")
            .performScrollToNode(hasTestTag("khatma_juz_chip_2"))
        composeRule.onNodeWithTag("khatma_juz_chip_2").performClick()
        composeRule.waitForIdle()
        assertEquals(22, planState.value.currentPage)
    }
}
