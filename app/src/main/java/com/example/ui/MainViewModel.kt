package com.example.ui

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.location.Geocoder
import android.location.LocationManager
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AlafasyOfflineLibraryState
import com.example.audio.AudioPlayerState
import com.example.audio.QuranAudioPlayer
import com.example.audio.ReciterDownloadWorker
import com.example.data.local.QuranLineSpacing
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.db.FavoriteItemEntity
import com.example.data.local.db.KidsAyahMasteryEntity
import com.example.data.local.db.KidsHifzStatsEntity
import com.example.data.local.db.NoorLocalRepository
import com.example.data.local.db.ReciterDownloadStateEntity
import com.example.data.local.db.SrsItemEntity
import com.example.notifications.PrayerNotificationScheduler
import com.example.util.ShareCardContent
import com.example.data.model.AVAILABLE_RECITERS
import com.example.data.model.AyahDisplayItem
import com.example.data.model.AyahSearchResult
import com.example.data.model.BookmarkedAyah
import com.example.data.model.FatwaMessage
import com.example.data.model.HAFS_RIWAYAH_LABEL
import com.example.data.model.HadithCategory
import com.example.data.model.HadithCollection
import com.example.data.model.HadithItem
import com.example.data.model.KhatmaDailyMode
import com.example.data.model.KhatmaPlan
import com.example.data.model.KhatmaPlannerCalculator
import com.example.data.model.LastHadithProgress
import com.example.data.model.LastKidsProgress
import com.example.data.model.LastReadProgress
import com.example.data.model.PrayerAlertSettings
import com.example.data.model.PrayerCalculationConfig
import com.example.data.model.PrayerSchedule
import com.example.data.model.PresetCity
import com.example.data.model.ReciterOption
import com.example.data.model.ReciterStorageStats
import com.example.data.model.SrsGrade
import com.example.data.model.SrsItemType
import com.example.data.model.SurahContent
import com.example.data.model.SurahDownloadStatus
import com.example.data.model.SurahSummary
import com.example.data.model.TOTAL_QURAN_AYAHS
import com.example.data.model.normalizeArabicForSearch
import com.example.data.model.toArabicDigits
import com.example.data.remote.FatwaAiRepository
import com.example.data.remote.HadithRepository
import com.example.data.remote.PrayerRepository
import com.example.data.remote.QuranRepository
import com.example.widgets.NoorWidgetUpdater
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.coroutines.resume

enum class MainTab(val route: String, val arabicLabel: String) {
    QURAN("quran", "القرآن الكريم"),
    TAFSIR("tafsir", "التفسير"),
    HADITH("hadith", "الحديث الشريف"),
    FATWA("fatwa", "اسأل عن فتوى")
}

data class QuranUiState(
    val surahs: List<SurahSummary> = emptyList(),
    val searchQuery: String = "",
    val ayahSearchResults: List<AyahSearchResult> = emptyList(),
    val isSearchingAyahs: Boolean = false,
    val isLoadingList: Boolean = true,
    val listError: String? = null,
    val selectedSurah: SurahContent? = null,
    val inSurahSearchQuery: String = "",
    val isLoadingDetail: Boolean = false,
    val detailError: String? = null,
    val scrollTargetAyah: Int? = null,
    val isPagePinned: Boolean = false
)

data class TafsirUiState(
    val selectedSurahNumber: Int = 1,
    val selectedAyahNumber: Int = 1,
    val surahContent: SurahContent? = null,
    val searchQuery: String = "",
    val searchResults: List<AyahSearchResult> = emptyList(),
    val isSearching: Boolean = false,
    val isLoading: Boolean = true,
    val error: String? = null
)

data class HadithUiState(
    val selectedCollection: HadithCollection = HadithCollection.NAWAWI,
    val downloadedCollections: Set<HadithCollection> = setOf(HadithCollection.NAWAWI),
    val allHadiths: List<HadithItem> = emptyList(),
    val hadithOfTheDay: HadithItem? = null,
    val selectedCategory: HadithCategory = HadithCategory.ALL,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val isDownloadingCollection: Boolean = false,
    val downloadProgressBytes: Long = 0L,
    val downloadTotalBytes: Long = -1L,
    val downloadError: String? = null,
    val cachedSizeBytes: Long = 0L
)

data class PrayerUiState(
    val schedule: PrayerSchedule? = null,
    val nextPrayerName: String = "",
    val nextPrayerTime: String = "",
    val countdownFormatted: String = "--:--:--",
    val isLoading: Boolean = true,
    val isLocating: Boolean = false,
    val error: String? = null
)

data class FatwaUiState(
    val messages: List<FatwaMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val inputDraft: String = ""
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = UserPreferencesRepository(application.applicationContext)
    private val localRepo = NoorLocalRepository.getInstance(application.applicationContext)
    private val quranRepo = QuranRepository(application.applicationContext)
    private val prayerRepo = PrayerRepository()
    private val hadithRepo = HadithRepository(application.applicationContext)
    private val fatwaRepo = FatwaAiRepository(application.applicationContext)
    private val audioPlayer = QuranAudioPlayer.getInstance(application.applicationContext)

    val isDarkMode: StateFlow<Boolean> = prefsRepo.isDarkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val lastReadProgress: StateFlow<LastReadProgress?> = prefsRepo.lastReadProgress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val bookmarks: StateFlow<List<BookmarkedAyah>> = prefsRepo.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteAdhkarIds: StateFlow<Set<String>> = prefsRepo.favoriteAdhkarIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val selectedReciterId: StateFlow<String> = prefsRepo.selectedReciterId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AVAILABLE_RECITERS.first().id)

    val autoNextSurah: StateFlow<Boolean> = prefsRepo.autoNextSurah
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val appNotificationsEnabled: StateFlow<Boolean> = prefsRepo.appNotificationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val notificationPromptCompleted: StateFlow<Boolean> = prefsRepo.notificationPromptCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val hifzGuideDismissed: StateFlow<Boolean> = prefsRepo.hifzGuideDismissed
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val isMushafMode: StateFlow<Boolean> = prefsRepo.isMushafMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val quranLineSpacing: StateFlow<QuranLineSpacing> = prefsRepo.quranLineSpacing
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QuranLineSpacing.COMFORTABLE)

    val isQuranReadingNightMode: StateFlow<Boolean> = prefsRepo.isQuranReadingNightMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val wifiOnlyDownloads: StateFlow<Boolean> = prefsRepo.wifiOnlyDownloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val prePrayerReminderMinutes: StateFlow<Int> = prefsRepo.prePrayerReminderMinutes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 5)

    val prayerCalcConfig: StateFlow<PrayerCalculationConfig> = prefsRepo.prayerCalcConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PrayerCalculationConfig())

    val prayerAlertSettings: StateFlow<PrayerAlertSettings> = prefsRepo.prayerAlertSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PrayerAlertSettings())

    val lastHadithProgress: StateFlow<LastHadithProgress?> = prefsRepo.lastHadithProgress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val lastKidsProgress: StateFlow<LastKidsProgress?> = prefsRepo.lastKidsProgress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val tasbihHapticEnabled: StateFlow<Boolean> = prefsRepo.tasbihHapticEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val fridayKahfAlertEnabled: StateFlow<Boolean> = prefsRepo.fridayKahfAlertEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val khatmaPlan: StateFlow<KhatmaPlan> = prefsRepo.khatmaPlan
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KhatmaPlan())

    val khatmaTargetDays: StateFlow<Int> = prefsRepo.khatmaTargetDays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 30)

    val lastReadPage: StateFlow<Int> = prefsRepo.lastReadPage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1)

    val favorites: StateFlow<List<FavoriteItemEntity>> = localRepo.allFavorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteItemKeys: StateFlow<Set<String>> = localRepo.favoriteItemKeys
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val srsItems: StateFlow<List<SrsItemEntity>> = localRepo.allSrsItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val kidsStats: StateFlow<KidsHifzStatsEntity> = localRepo.kidsStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KidsHifzStatsEntity())

    val kidsMasteryMap: StateFlow<Map<String, KidsAyahMasteryEntity>> = localRepo.kidsMasteryMap
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val reciterDownloadStates: StateFlow<Map<String, ReciterDownloadStateEntity>> =
        localRepo.reciterDownloadStates
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _reciterStorageStatsMap = MutableStateFlow<Map<String, ReciterStorageStats>>(emptyMap())
    val reciterStorageStatsMap: StateFlow<Map<String, ReciterStorageStats>> =
        _reciterStorageStatsMap.asStateFlow()

    private val _kidsSurahContent = MutableStateFlow<SurahContent?>(null)
    val kidsSurahContent: StateFlow<SurahContent?> = _kidsSurahContent.asStateFlow()

    val audioState: StateFlow<AudioPlayerState> = audioPlayer.state
    val alafasyLibraryState: StateFlow<AlafasyOfflineLibraryState> = audioPlayer.alafasyLibraryState

    private val _surahDownloadStatuses = MutableStateFlow<Map<String, SurahDownloadStatus>>(emptyMap())
    val surahDownloadStatuses: StateFlow<Map<String, SurahDownloadStatus>> = _surahDownloadStatuses.asStateFlow()

    private val _activeTab = MutableStateFlow(MainTab.QURAN)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _showStorage = MutableStateFlow(false)
    val showStorage: StateFlow<Boolean> = _showStorage.asStateFlow()

    private val _showKidsHifz = MutableStateFlow(false)
    val showKidsHifz: StateFlow<Boolean> = _showKidsHifz.asStateFlow()

    private val _showDhikr = MutableStateFlow(false)
    val showDhikr: StateFlow<Boolean> = _showDhikr.asStateFlow()

    private val _showSrs = MutableStateFlow(false)
    val showSrs: StateFlow<Boolean> = _showSrs.asStateFlow()

    private val _showPrayerSettings = MutableStateFlow(false)
    val showPrayerSettings: StateFlow<Boolean> = _showPrayerSettings.asStateFlow()

    private val _showAdhkar = MutableStateFlow(false)
    val showAdhkar: StateFlow<Boolean> = _showAdhkar.asStateFlow()

    private val _showKhatma = MutableStateFlow(false)
    val showKhatma: StateFlow<Boolean> = _showKhatma.asStateFlow()

    private val _showKhatmaPlanner = MutableStateFlow(false)
    val showKhatmaPlanner: StateFlow<Boolean> = _showKhatmaPlanner.asStateFlow()

    private val _showWidgetStudio = MutableStateFlow(false)
    val showWidgetStudio: StateFlow<Boolean> = _showWidgetStudio.asStateFlow()

    private val _shareCardContent = MutableStateFlow<ShareCardContent?>(null)
    val shareCardContent: StateFlow<ShareCardContent?> = _shareCardContent.asStateFlow()

    private val _quranState = MutableStateFlow(QuranUiState())
    val quranState: StateFlow<QuranUiState> = _quranState.asStateFlow()

    private val _tafsirState = MutableStateFlow(TafsirUiState())
    val tafsirState: StateFlow<TafsirUiState> = _tafsirState.asStateFlow()

    private val _hadithState = MutableStateFlow(HadithUiState())
    val hadithState: StateFlow<HadithUiState> = _hadithState.asStateFlow()

    private val _prayerState = MutableStateFlow(PrayerUiState())
    val prayerState: StateFlow<PrayerUiState> = _prayerState.asStateFlow()

    private val _fatwaState = MutableStateFlow(FatwaUiState())
    val fatwaState: StateFlow<FatwaUiState> = _fatwaState.asStateFlow()

    private val fatwaHistory = mutableListOf<Content>()
    val presetCities: List<PresetCity> = prayerRepo.presetCities
    val reciters: List<ReciterOption> = AVAILABLE_RECITERS.filter {
        it.riwayah == HAFS_RIWAYAH_LABEL
    }
    val calmKidsReciters: List<ReciterOption> = reciters.filter {
        it.isCalmForKids && !it.isSurahOnly
    }.ifEmpty { reciters.filter { !it.isSurahOnly } }

    private var quranSearchJob: Job? = null
    private var tafsirSearchJob: Job? = null
    private var downloadJob: Job? = null
    private var hadithDownloadJob: Job? = null

    init {
        loadSurahsOffline()
        loadInitialTafsirOffline()
        loadHadithsOffline()
        loadInitialPrayerTimesOffline()
        startPrayerCountdownTicker()
        observeAudioBackgroundTransitions()
        observeReciterDownloadStates()
        audioPlayer.ensureAlafasyFullOfflineSync()
    }

    private fun observeReciterDownloadStates() {
        viewModelScope.launch {
            reciterDownloadStates.collect { dbMap ->
                if (dbMap.isEmpty()) return@collect
                _reciterStorageStatsMap.update { existing ->
                    val merged = existing.toMutableMap()
                    dbMap.forEach { (reciterId, entity) ->
                        val base = merged[reciterId] ?: ReciterStorageStats(
                            reciterId = reciterId,
                            downloadedAyahs = entity.downloadedAyahs,
                            totalAyahs = TOTAL_QURAN_AYAHS,
                            downloadedSurahs = entity.downloadedSurahs,
                            totalSurahs = 114,
                            sizeBytes = entity.sizeBytes,
                            isComplete = entity.downloadedAyahs >= TOTAL_QURAN_AYAHS
                        )
                        merged[reciterId] = base.copy(
                            downloadedAyahs = maxOf(base.downloadedAyahs, entity.downloadedAyahs),
                            downloadedSurahs = maxOf(base.downloadedSurahs, entity.downloadedSurahs),
                            sizeBytes = maxOf(base.sizeBytes, entity.sizeBytes),
                            isComplete = maxOf(base.downloadedAyahs, entity.downloadedAyahs) >= base.totalAyahs,
                            isDownloading = entity.isDownloading,
                            isPaused = entity.isPaused,
                            waitingForWifi = entity.waitingForWifi
                        )
                    }
                    merged
                }
            }
        }
    }

    private fun observeAudioBackgroundTransitions() {
        viewModelScope.launch {
            prefsRepo.autoNextSurah.collect { enabled ->
                audioPlayer.setAutoNextSurahEnabled(enabled)
            }
        }
        viewModelScope.launch {
            prefsRepo.isMushafMode.collect { mushafMode ->
                audioPlayer.setContinuousMushafMode(mushafMode)
            }
        }
        audioPlayer.setOnSurahOfflineUpdatedListener { reciterId, surahNumber, status ->
            val key = statusKey(reciterId, surahNumber)
            _surahDownloadStatuses.update { it + (key to status) }
        }
        audioPlayer.setOnSurahChangedListener { nextSurah ->
            if (_quranState.value.selectedSurah != null) {
                _quranState.update {
                    it.copy(
                        selectedSurah = nextSurah,
                        scrollTargetAyah = 1
                    )
                }
                refreshSurahDownloadStatus(
                    nextSurah.summary.number,
                    nextSurah.summary.numberOfAyahs,
                    selectedReciterId.value
                )
            }
        }
    }

    private fun clearOverlays() {
        _showSettings.value = false
        _showStorage.value = false
        _showKidsHifz.value = false
        _showDhikr.value = false
        _showSrs.value = false
        _showPrayerSettings.value = false
        _showAdhkar.value = false
        _showKhatma.value = false
        _showKhatmaPlanner.value = false
        _showWidgetStudio.value = false
    }

    fun selectTab(tab: MainTab) {
        clearOverlays()
        if (tab != MainTab.QURAN) {
            _quranState.update { it.copy(isPagePinned = false) }
        }
        _activeTab.value = tab
    }

    fun openSettings() {
        _quranState.update { it.copy(isPagePinned = false) }
        clearOverlays()
        _showSettings.value = true
    }

    fun closeSettings() {
        _showSettings.value = false
    }

    fun openPrayerSettings() {
        _quranState.update { it.copy(isPagePinned = false) }
        clearOverlays()
        _showPrayerSettings.value = true
    }

    fun closePrayerSettings() {
        _showPrayerSettings.value = false
    }

    fun openAdhkar() {
        _quranState.update { it.copy(isPagePinned = false) }
        clearOverlays()
        _showAdhkar.value = true
    }

    fun closeAdhkar() {
        _showAdhkar.value = false
    }

    fun toggleFavoriteAdhkar(dhikrId: String) {
        viewModelScope.launch {
            prefsRepo.toggleFavoriteAdhkar(dhikrId)
        }
    }

    fun openKhatma() {
        _quranState.update { it.copy(isPagePinned = false) }
        clearOverlays()
        _showKhatma.value = true
    }

    fun closeKhatma() {
        _showKhatma.value = false
    }

    fun openKhatmaPlanner() {
        _quranState.update { it.copy(isPagePinned = false) }
        clearOverlays()
        _showKhatmaPlanner.value = true
    }

    fun closeKhatmaPlanner() {
        _showKhatmaPlanner.value = false
    }

    fun openWidgetStudio() {
        _quranState.update { it.copy(isPagePinned = false) }
        clearOverlays()
        _showWidgetStudio.value = true
    }

    fun closeWidgetStudio() {
        _showWidgetStudio.value = false
    }

    fun handleWidgetDeepLink(
        action: String?,
        surahNumber: Int = 1,
        ayahNumber: Int = 1,
        shareTitle: String? = null,
        shareText: String? = null,
        shareSource: String? = null
    ) {
        when (action) {
            com.example.widgets.WidgetDeepLinks.ACTION_OPEN_QURAN -> {
                selectTab(MainTab.QURAN)
                openSurah(surahNumber.coerceIn(1, 114), ayahNumber.coerceAtLeast(1))
            }
            com.example.widgets.WidgetDeepLinks.ACTION_OPEN_HADITH -> {
                selectTab(MainTab.HADITH)
            }
            com.example.widgets.WidgetDeepLinks.ACTION_OPEN_ADHKAR -> {
                openAdhkar()
            }
            com.example.widgets.WidgetDeepLinks.ACTION_SHARE_AYAH -> {
                if (!shareText.isNullOrBlank()) {
                    openShareCard(
                        title = shareTitle ?: "آية اليوم",
                        mainText = shareText,
                        source = shareSource.orEmpty()
                    )
                }
            }
        }
    }

    fun openShareCard(title: String, mainText: String, noteText: String = "", source: String = "") {
        _shareCardContent.value = ShareCardContent(title, mainText, noteText, source)
    }

    fun dismissShareCard() {
        _shareCardContent.value = null
    }

    fun setFridayKahfAlertEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setFridayKahfAlertEnabled(enabled)
            PrayerNotificationScheduler.scheduleAllPrayers(getApplication())
        }
    }

    fun setKhatmaTargetDays(days: Int) {
        viewModelScope.launch {
            val safeDays = days.coerceIn(3, 365)
            val current = prefsRepo.khatmaPlan.first()
            prefsRepo.saveKhatmaPlan(current.copy(targetDays = safeDays))
        }
    }

    fun saveLastReadPage(page: Int) {
        viewModelScope.launch {
            val safePage = page.coerceIn(1, KhatmaPlannerCalculator.TOTAL_PAGES)
            val current = prefsRepo.khatmaPlan.first()
            prefsRepo.saveKhatmaPlan(current.copy(currentPage = safePage))
        }
    }

    fun setKhatmaDailyMode(mode: KhatmaDailyMode) {
        viewModelScope.launch {
            val current = prefsRepo.khatmaPlan.first()
            prefsRepo.saveKhatmaPlan(current.copy(dailyMode = mode.name))
        }
    }

    fun setKhatmaCustomDailyPages(pages: Int) {
        viewModelScope.launch {
            val current = prefsRepo.khatmaPlan.first()
            prefsRepo.saveKhatmaPlan(current.copy(customDailyPages = pages.coerceIn(1, 100)))
        }
    }

    fun setKhatmaDivideByPrayers(enabled: Boolean) {
        viewModelScope.launch {
            val current = prefsRepo.khatmaPlan.first()
            prefsRepo.saveKhatmaPlan(current.copy(divideByPrayers = enabled))
        }
    }

    fun completeTodayKhatmaWird() {
        viewModelScope.launch {
            val current = prefsRepo.khatmaPlan.first()
            val updated = KhatmaPlannerCalculator.markTodayWirdCompleted(current)
            prefsRepo.saveKhatmaPlan(updated)
        }
    }

    fun startNewKhatma(countCurrentAsCompleted: Boolean) {
        viewModelScope.launch {
            val current = prefsRepo.khatmaPlan.first()
            val updated = KhatmaPlannerCalculator.startNewKhatma(current, countCurrentAsCompleted)
            prefsRepo.saveKhatmaPlan(updated)
        }
    }

    fun toggleHadithFavorite(hadith: HadithItem, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            val saved = localRepo.toggleFavorite(
                itemKey = hadith.favoriteKey(),
                itemType = "HADITH",
                title = "${hadith.collection.shortLabel} • حديث ${hadith.number.toArabicDigits()}",
                content = hadith.text,
                source = hadith.source,
                referenceNumber = hadith.number
            )
            onFeedback(if (saved) "تم حفظ الحديث في المفضلة" else "تمت إزالة الحديث من المفضلة")
        }
    }

    fun toggleFatwaFavorite(message: FatwaMessage, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            val saved = localRepo.toggleFavorite(
                itemKey = "fatwa:${message.id}",
                itemType = "FATWA",
                title = "فتوى محفوظة",
                content = message.text,
                source = "مساعد الفتوى الشرعية • نور الإسلام"
            )
            onFeedback(if (saved) "تم حفظ الفتوى في المفضلة" else "تمت إزالة الفتوى من المفضلة")
        }
    }

    fun removeFavorite(itemKey: String) {
        viewModelScope.launch {
            localRepo.removeFavorite(itemKey)
        }
    }

    fun updatePrayerCalcConfig(config: PrayerCalculationConfig) {
        viewModelScope.launch {
            prefsRepo.savePrayerCalcConfig(config)
            val saved = prefsRepo.savedLocation.first()
            val schedule = _prayerState.value.schedule
            val lat = saved?.latitude ?: schedule?.latitude ?: presetCities.first().latitude
            val lon = saved?.longitude ?: schedule?.longitude ?: presetCities.first().longitude
            val city = saved?.cityName ?: schedule?.cityName ?: presetCities.first().arabicName
            val tz = saved?.timeZoneId ?: schedule?.timeZoneId ?: presetCities.first().timeZoneId
            val isGps = saved?.isGpsLocation ?: schedule?.isGpsLocation ?: false
            computeOfflinePrayerTimes(lat, lon, city, tz, config = config, isGpsLocation = isGps)
            val appCtx = getApplication<Application>().applicationContext
            PrayerNotificationScheduler.scheduleAllPrayers(appCtx)
            NoorWidgetUpdater.refreshAllWidgets(appCtx)
        }
    }

    fun updatePrayerAlertSettings(settings: PrayerAlertSettings) {
        viewModelScope.launch {
            prefsRepo.savePrayerAlertSettings(settings)
            PrayerNotificationScheduler.scheduleAllPrayers(getApplication<Application>().applicationContext)
        }
    }

    fun openStorageManager() {
        _quranState.update { it.copy(isPagePinned = false) }
        clearOverlays()
        _showStorage.value = true
        refreshAllReciterStorageStats()
    }

    fun closeStorageManager() {
        _showStorage.value = false
    }

    fun openKidsHifz() {
        _quranState.update { it.copy(isPagePinned = false) }
        clearOverlays()
        _showKidsHifz.value = true
        val last = lastKidsProgress.value
        val targetSurah = last?.surahNumber ?: 1
        val targetAyah = last?.ayahNumber ?: 1
        loadKidsSurah(targetSurah, targetAyah)
    }

    fun closeKidsHifz() {
        _showKidsHifz.value = false
    }

    fun openDhikrTasbih() {
        _quranState.update { it.copy(isPagePinned = false) }
        clearOverlays()
        _showDhikr.value = true
    }

    fun closeDhikrTasbih() {
        _showDhikr.value = false
    }

    fun openSrsReview() {
        _quranState.update { it.copy(isPagePinned = false) }
        clearOverlays()
        _showSrs.value = true
    }

    fun closeSrsReview() {
        _showSrs.value = false
    }

    fun setWifiOnlyDownloads(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setWifiOnlyDownloads(enabled)
        }
    }

    fun setPrePrayerReminderMinutes(minutes: Int) {
        viewModelScope.launch {
            prefsRepo.setPrePrayerReminderMinutes(minutes)
            PrayerNotificationScheduler.scheduleAllPrayers(getApplication<Application>().applicationContext)
        }
    }

    fun setTasbihHapticEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setTasbihHapticEnabled(enabled)
        }
    }

    fun refreshAllReciterStorageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            val summaries = runCatching { quranRepo.getSurahs() }.getOrDefault(emptyList())
            if (summaries.isEmpty()) return@launch
            val dbStates = reciterDownloadStates.value
            val updated = AVAILABLE_RECITERS.associate { reciter ->
                val disk = audioPlayer.computeReciterStorageStats(reciter.id, summaries)
                val db = dbStates[reciter.id]
                reciter.id to disk.copy(
                    isDownloading = db?.isDownloading == true,
                    isPaused = db?.isPaused == true,
                    waitingForWifi = db?.waitingForWifi == true
                )
            }
            _reciterStorageStatsMap.value = updated
        }
    }

    fun startOrResumeReciterDownload(
        reciterId: String,
        allowCellular: Boolean,
        onResultMessage: (String) -> Unit = {}
    ) {
        val appCtx = getApplication<Application>().applicationContext
        if (!audioPlayer.isNetworkAvailable()) {
            viewModelScope.launch {
                val current = _reciterStorageStatsMap.value[reciterId]
                withContext(Dispatchers.IO) {
                    localRepo.upsertReciterDownloadState(
                        ReciterDownloadStateEntity(
                            reciterId = reciterId,
                            downloadedAyahs = current?.downloadedAyahs ?: 0,
                            downloadedSurahs = current?.downloadedSurahs ?: 0,
                            sizeBytes = current?.sizeBytes ?: 0L,
                            isDownloading = true,
                            isPaused = false,
                            waitingForWifi = false,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                    refreshAllReciterStorageStats()
                }
                kotlinx.coroutines.delay(1_200L)
                withContext(Dispatchers.IO) {
                    localRepo.upsertReciterDownloadState(
                        ReciterDownloadStateEntity(
                            reciterId = reciterId,
                            downloadedAyahs = current?.downloadedAyahs ?: 0,
                            downloadedSurahs = current?.downloadedSurahs ?: 0,
                            sizeBytes = current?.sizeBytes ?: 0L,
                            isDownloading = false,
                            isPaused = true,
                            waitingForWifi = false,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                    refreshAllReciterStorageStats()
                }
                onResultMessage("لا يوجد اتصال بالإنترنت")
            }
            return
        }
        ReciterDownloadWorker.enqueueDownload(appCtx, reciterId, allowCellular)
        val reciterName = reciters.find { it.id == reciterId }?.arabicName ?: ""
        onResultMessage(
            if (reciterName.isNotBlank()) "بدأ تحميل $reciterName في الخلفية"
            else "بدأ التحميل في الخلفية"
        )
        viewModelScope.launch(Dispatchers.IO) {
            val current = _reciterStorageStatsMap.value[reciterId]
            val waiting = !allowCellular && ReciterDownloadWorker.isOnCellularOnly(appCtx)
            localRepo.upsertReciterDownloadState(
                ReciterDownloadStateEntity(
                    reciterId = reciterId,
                    downloadedAyahs = current?.downloadedAyahs ?: 0,
                    downloadedSurahs = current?.downloadedSurahs ?: 0,
                    sizeBytes = current?.sizeBytes ?: 0L,
                    isDownloading = !waiting,
                    isPaused = false,
                    waitingForWifi = waiting,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            refreshAllReciterStorageStats()
        }
    }

    fun pauseReciterDownload(reciterId: String) {
        val appCtx = getApplication<Application>().applicationContext
        ReciterDownloadWorker.pauseDownload(appCtx, reciterId)
        viewModelScope.launch(Dispatchers.IO) {
            val current = _reciterStorageStatsMap.value[reciterId]
            localRepo.upsertReciterDownloadState(
                ReciterDownloadStateEntity(
                    reciterId = reciterId,
                    downloadedAyahs = current?.downloadedAyahs ?: 0,
                    downloadedSurahs = current?.downloadedSurahs ?: 0,
                    sizeBytes = current?.sizeBytes ?: 0L,
                    isDownloading = false,
                    isPaused = true,
                    waitingForWifi = false,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            refreshAllReciterStorageStats()
        }
    }

    fun deleteReciterAudio(reciterId: String, onMessage: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val freedBytes = audioPlayer.deleteReciterAudio(reciterId)
            localRepo.upsertReciterDownloadState(
                ReciterDownloadStateEntity(
                    reciterId = reciterId,
                    downloadedAyahs = 0,
                    downloadedSurahs = 0,
                    sizeBytes = 0L,
                    isDownloading = false,
                    isPaused = false,
                    waitingForWifi = false,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            refreshAllReciterStorageStats()
            val mb = freedBytes / (1024.0 * 1024.0)
            withContext(Dispatchers.Main) {
                val formatted = String.format(Locale.US, "%.1f", mb)
                onMessage("تم حذف ملفات القارئ وتوفير $formatted ميجابايت")
            }
        }
    }

    fun loadKidsSurah(surahNumber: Int, ayahNumber: Int = 1) {
        viewModelScope.launch {
            runCatching {
                val reciterId = calmKidsReciters.find { it.id == selectedReciterId.value }?.id
                    ?: calmKidsReciters.first().id
                val content = quranRepo.getSurahContent(surahNumber, reciterId)
                _kidsSurahContent.value = content
                prefsRepo.saveLastKidsProgress(
                    surahNumber = content.summary.number,
                    surahName = content.summary.name,
                    ayahNumber = ayahNumber.coerceIn(1, content.ayahs.size.coerceAtLeast(1)),
                    chunkIndex = 0
                )
            }
        }
    }

    fun playKidsAyahRepeated(surah: SurahContent, ayahNumber: Int, repeatTotal: Int) {
        val reciterId = calmKidsReciters.find { it.id == selectedReciterId.value }?.id
            ?: calmKidsReciters.first().id
        audioPlayer.playAyahWithRepeat(
            surah = surah,
            ayahNumber = ayahNumber,
            reciterId = reciterId,
            repeatTotal = repeatTotal,
            onAllRepeatsDone = {
                recordKidsPracticeSession(surah.summary.number, ayahNumber, starsEarned = 1)
            }
        )
    }

    fun recordKidsPracticeSession(surahNumber: Int, ayahNumber: Int, starsEarned: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            localRepo.recordKidsPracticeSession(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                starsEarned = starsEarned
            )
        }
    }

    fun saveLastKidsProgress(surahNumber: Int, surahName: String, ayahNumber: Int, chunkIndex: Int) {
        viewModelScope.launch {
            prefsRepo.saveLastKidsProgress(surahNumber, surahName, ayahNumber, chunkIndex)
        }
    }

    fun saveLastHadithProgress(hadith: HadithItem) {
        viewModelScope.launch {
            prefsRepo.saveLastHadith(hadith.number, hadith.text)
        }
    }

    fun addHadithToSrs(hadith: HadithItem, onMessage: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val added = localRepo.addOrUpdateSrsItem(
                itemType = SrsItemType.HADITH,
                title = "${hadith.collection.shortLabel} • حديث ${hadith.number.toArabicDigits()}",
                content = hadith.text,
                source = hadith.source,
                hadithNumber = hadith.number
            )
            withContext(Dispatchers.Main) {
                onMessage(
                    if (added) "تمت إضافة الحديث إلى جدول المراجعة المتباعدة"
                    else "الحديث مضاف بالفعل إلى جدول المراجعة"
                )
            }
        }
    }

    fun addAyahToSrs(surahNumber: Int, surahName: String, ayah: AyahDisplayItem, onMessage: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val added = localRepo.addOrUpdateSrsItem(
                itemType = SrsItemType.AYAH,
                title = "$surahName • آية ${ayah.numberInSurah.toArabicDigits()}",
                content = ayah.uthmaniText,
                source = "القرآن الكريم - $surahName",
                surahNumber = surahNumber,
                ayahNumber = ayah.numberInSurah
            )
            withContext(Dispatchers.Main) {
                onMessage(
                    if (added) "تمت إضافة الآية إلى جدول المراجعة المتباعدة"
                    else "الآية مضافة بالفعل إلى جدول المراجعة"
                )
            }
        }
    }

    fun gradeSrsItem(itemKey: String, grade: SrsGrade) {
        viewModelScope.launch(Dispatchers.IO) {
            localRepo.reviewSrsItem(itemKey, grade)
        }
    }

    fun removeSrsItem(itemKey: String) {
        viewModelScope.launch(Dispatchers.IO) {
            localRepo.removeSrsItem(itemKey)
        }
    }

    fun toggleTheme() {
        viewModelScope.launch {
            prefsRepo.setDarkMode(!isDarkMode.value)
        }
    }

    fun toggleAutoNextSurah() {
        viewModelScope.launch {
            val next = !autoNextSurah.value
            prefsRepo.setAutoNextSurah(next)
            audioPlayer.setAutoNextSurahEnabled(next)
        }
    }

    fun setAppNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAppNotificationsEnabled(enabled)
            val appCtx = getApplication<Application>().applicationContext
            if (enabled) {
                PrayerNotificationScheduler.scheduleAllPrayers(appCtx)
            } else {
                PrayerNotificationScheduler.cancelAllPrayers(appCtx)
            }
        }
    }

    fun completeNotificationPrompt(allowed: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAppNotificationsEnabled(allowed)
            prefsRepo.setNotificationPromptCompleted(true)
            val appCtx = getApplication<Application>().applicationContext
            if (allowed) {
                PrayerNotificationScheduler.scheduleAllPrayers(appCtx)
            } else {
                PrayerNotificationScheduler.cancelAllPrayers(appCtx)
            }
        }
    }

    fun dismissHifzGuideForever() {
        viewModelScope.launch {
            prefsRepo.setHifzGuideDismissed(true)
        }
    }

    fun refreshPrayerNotificationsSchedule() {
        viewModelScope.launch {
            val appCtx = getApplication<Application>().applicationContext
            PrayerNotificationScheduler.scheduleAllPrayers(appCtx)
            NoorWidgetUpdater.refreshAllWidgets(appCtx)
        }
    }

    fun toggleMushafMode() {
        viewModelScope.launch {
            val next = !isMushafMode.value
            prefsRepo.setMushafMode(next)
            audioPlayer.setContinuousMushafMode(next)
        }
    }

    fun setQuranLineSpacing(spacing: QuranLineSpacing) {
        viewModelScope.launch {
            prefsRepo.setQuranLineSpacing(spacing)
        }
    }

    fun cycleQuranLineSpacing() {
        val next = quranLineSpacing.value.next()
        setQuranLineSpacing(next)
    }

    fun toggleQuranReadingNightMode() {
        viewModelScope.launch {
            prefsRepo.setQuranReadingNightMode(!isQuranReadingNightMode.value)
        }
    }

    fun setQuranPagePinned(pinned: Boolean) {
        _quranState.update { it.copy(isPagePinned = pinned) }
    }

    fun toggleQuranPagePinned() {
        _quranState.update { it.copy(isPagePinned = !it.isPagePinned) }
    }

    fun retryAlafasyOfflineSync() {
        audioPlayer.resumeAlafasyOfflineSync()
    }

    fun pauseAlafasyOfflineSync() {
        audioPlayer.pauseAlafasyOfflineSync()
    }

    fun selectReciter(reciterId: String) {
        viewModelScope.launch {
            prefsRepo.setSelectedReciter(reciterId)
            _quranState.value.selectedSurah?.let { surah ->
                refreshSurahDownloadStatus(surah.summary.number, surah.summary.numberOfAyahs, reciterId)
            }
        }
    }

    // --- Quran Tab (100% Offline Text & Word Search) ---

    fun loadSurahsOffline() {
        viewModelScope.launch {
            _quranState.update { it.copy(isLoadingList = true, listError = null) }
            try {
                val list = quranRepo.getSurahs()
                _quranState.update { it.copy(surahs = list, isLoadingList = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "Failed to load offline Surahs", e)
                _quranState.update {
                    it.copy(isLoadingList = false, listError = "تعذر قراءة بيانات المصحف المحلية.")
                }
            }
        }
    }

    fun updateSurahSearch(query: String) {
        _quranState.update { it.copy(searchQuery = query) }
        quranSearchJob?.cancel()
        val clean = normalizeArabicForSearch(query)
        if (clean.length < 2) {
            _quranState.update { it.copy(ayahSearchResults = emptyList(), isSearchingAyahs = false) }
            return
        }
        quranSearchJob = viewModelScope.launch {
            _quranState.update { it.copy(isSearchingAyahs = true) }
            delay(150L)
            val hits = quranRepo.searchAyahsByWords(query, includeTafsir = false, limit = 60)
            _quranState.update { it.copy(ayahSearchResults = hits, isSearchingAyahs = false) }
        }
    }

    fun updateInSurahSearch(query: String) {
        _quranState.update { it.copy(inSurahSearchQuery = query) }
    }

    fun openSurah(
        surahNumber: Int,
        scrollToAyah: Int? = null,
        autoPlayFirstAyah: Boolean = false
    ) {
        viewModelScope.launch {
            _quranState.update {
                it.copy(
                    isLoadingDetail = true,
                    detailError = null,
                    inSurahSearchQuery = "",
                    scrollTargetAyah = scrollToAyah
                )
            }
            try {
                val reciterId = selectedReciterId.value
                val content = quranRepo.getSurahContent(surahNumber, reciterId)
                _quranState.update {
                    it.copy(
                        selectedSurah = content,
                        isLoadingDetail = false,
                        scrollTargetAyah = scrollToAyah
                    )
                }
                refreshSurahDownloadStatus(content.summary.number, content.summary.numberOfAyahs, reciterId)

                val initialAyah = content.ayahs.find { it.numberInSurah == (scrollToAyah ?: 1) }
                    ?: content.ayahs.firstOrNull()
                if (initialAyah != null) {
                    prefsRepo.saveLastRead(
                        surahNumber = content.summary.number,
                        surahName = content.summary.name,
                        ayahNumber = initialAyah.numberInSurah,
                        ayahSnippet = initialAyah.uthmaniText
                    )
                    if (autoPlayFirstAyah) {
                        playAyah(content, initialAyah)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "Failed to load surah $surahNumber", e)
                _quranState.update {
                    it.copy(isLoadingDetail = false, detailError = "تعذر فتح السورة.")
                }
            }
        }
    }

    fun advanceToNextSurah(autoPlayFirstAyah: Boolean = false) {
        val current = _quranState.value.selectedSurah ?: return
        val nextNum = current.summary.number + 1
        if (nextNum <= 114) {
            openSurah(
                surahNumber = nextNum,
                scrollToAyah = 1,
                autoPlayFirstAyah = autoPlayFirstAyah
            )
        }
    }

    fun closeSurahReader() {
        _quranState.update {
            it.copy(
                selectedSurah = null,
                detailError = null,
                scrollTargetAyah = null,
                inSurahSearchQuery = "",
                isPagePinned = false
            )
        }
    }

    fun clearScrollTarget() {
        _quranState.update { it.copy(scrollTargetAyah = null) }
    }

    fun continueLastRead() {
        val progress = lastReadProgress.value ?: return
        _activeTab.value = MainTab.QURAN
        openSurah(progress.surahNumber, scrollToAyah = progress.ayahNumber)
    }

    fun saveLastReadAyah(surahNumber: Int, surahName: String, ayah: AyahDisplayItem) {
        viewModelScope.launch {
            prefsRepo.saveLastRead(
                surahNumber = surahNumber,
                surahName = surahName,
                ayahNumber = ayah.numberInSurah,
                ayahSnippet = ayah.uthmaniText
            )
            if (ayah.page in 1..604) {
                prefsRepo.saveLastReadPage(ayah.page)
            }
        }
    }

    fun toggleBookmark(surahNumber: Int, surahName: String, ayah: AyahDisplayItem) {
        viewModelScope.launch {
            prefsRepo.toggleBookmark(
                surahNumber = surahNumber,
                surahName = surahName,
                ayahNumber = ayah.numberInSurah,
                ayahSnippet = ayah.uthmaniText
            )
            prefsRepo.saveLastRead(
                surahNumber = surahNumber,
                surahName = surahName,
                ayahNumber = ayah.numberInSurah,
                ayahSnippet = ayah.uthmaniText
            )
        }
    }

    fun openBookmark(bookmark: BookmarkedAyah) {
        _activeTab.value = MainTab.QURAN
        openSurah(bookmark.surahNumber, scrollToAyah = bookmark.ayahNumber)
    }

    // --- Offline Audio Download & Playback ---

    fun statusKey(reciterId: String, surahNumber: Int): String = "$reciterId:$surahNumber"

    private fun refreshSurahDownloadStatus(surahNumber: Int, totalAyahs: Int, reciterId: String) {
        val key = statusKey(reciterId, surahNumber)
        val current = _surahDownloadStatuses.value[key]
        if (current is SurahDownloadStatus.Downloading) return
        val status = audioPlayer.getSurahDownloadStatus(surahNumber, totalAyahs, reciterId)
        _surahDownloadStatuses.update { it + (key to status) }
    }

    fun downloadSurahOffline(surah: SurahContent, onResultMessage: (String) -> Unit) {
        val reciterId = selectedReciterId.value
        val reciter = reciters.find { it.id == reciterId } ?: reciters.first()
        val key = statusKey(reciter.id, surah.summary.number)

        downloadJob?.cancel()
        val initialCompleted = audioPlayer.countDownloadedAyahs(
            surah.summary.number,
            surah.ayahs.size,
            reciter.id
        )
        downloadJob = viewModelScope.launch {
            _surahDownloadStatuses.update {
                it + (key to SurahDownloadStatus.Downloading(initialCompleted, surah.ayahs.size))
            }
            try {
                val result = audioPlayer.downloadSurahOffline(surah, reciter) { completed, total ->
                    _surahDownloadStatuses.update {
                        it + (key to SurahDownloadStatus.Downloading(completed, total))
                    }
                }
                if (result.isSuccess) {
                    _surahDownloadStatuses.update { it + (key to SurahDownloadStatus.Downloaded) }
                    onResultMessage("تم حفظ تلاوة ${surah.summary.name} على جهازك")
                } else {
                    val done = audioPlayer.countDownloadedAyahs(
                        surah.summary.number,
                        surah.ayahs.size,
                        reciter.id
                    )
                    val fallbackStatus = if (done > 0) {
                        SurahDownloadStatus.Paused(done, surah.ayahs.size)
                    } else {
                        SurahDownloadStatus.NotDownloaded
                    }
                    _surahDownloadStatuses.update { it + (key to fallbackStatus) }
                    onResultMessage(result.exceptionOrNull()?.message ?: "تعذر التحميل حالياً.")
                }
            } catch (e: CancellationException) {
                val done = audioPlayer.countDownloadedAyahs(
                    surah.summary.number,
                    surah.ayahs.size,
                    reciter.id
                )
                val pausedStatus = if (done > 0) {
                    SurahDownloadStatus.Paused(done, surah.ayahs.size)
                } else {
                    SurahDownloadStatus.NotDownloaded
                }
                _surahDownloadStatuses.update { it + (key to pausedStatus) }
                throw e
            }
        }
    }

    fun pauseSurahDownload(surah: SurahContent, onResultMessage: (String) -> Unit) {
        val reciterId = selectedReciterId.value
        val key = statusKey(reciterId, surah.summary.number)
        downloadJob?.cancel()
        downloadJob = null
        val done = audioPlayer.countDownloadedAyahs(
            surah.summary.number,
            surah.ayahs.size,
            reciterId
        )
        _surahDownloadStatuses.update {
            it + (key to SurahDownloadStatus.Paused(done, surah.ayahs.size))
        }
        onResultMessage("تم إيقاف التحميل مؤقتاً")
    }

    fun playAyah(surah: SurahContent, ayah: AyahDisplayItem, forceSingleAyah: Boolean = false) {
        val reciterId = selectedReciterId.value
        audioPlayer.playSurahAyah(
            surah = surah,
            ayahNumber = ayah.numberInSurah,
            reciterId = reciterId,
            autoNextSurah = if (forceSingleAyah) false else autoNextSurah.value,
            continuousMushaf = if (forceSingleAyah) false else isMushafMode.value
        )
        refreshSurahDownloadStatus(surah.summary.number, surah.summary.numberOfAyahs, reciterId)
    }

    fun toggleAudioPlayPause() {
        audioPlayer.togglePlayPause()
    }

    fun skipAudioAyah(delta: Int) {
        audioPlayer.skipAyah(delta)
    }

    fun stopAudio() {
        audioPlayer.stopAndHide()
    }

    // --- Tafsir Tab (100% Offline + Word Search) ---

    private fun loadInitialTafsirOffline() {
        selectTafsirSurah(1, 1)
    }

    fun openAyahInTafsir(surahNumber: Int, ayahNumber: Int) {
        _activeTab.value = MainTab.TAFSIR
        selectTafsirSurah(surahNumber, ayahNumber)
    }

    fun updateTafsirSearch(query: String) {
        _tafsirState.update { it.copy(searchQuery = query) }
        tafsirSearchJob?.cancel()
        val clean = normalizeArabicForSearch(query)
        if (clean.length < 2) {
            _tafsirState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        tafsirSearchJob = viewModelScope.launch {
            _tafsirState.update { it.copy(isSearching = true) }
            delay(150L)
            val hits = quranRepo.searchAyahsByWords(query, includeTafsir = true, limit = 60)
            _tafsirState.update { it.copy(searchResults = hits, isSearching = false) }
        }
    }

    fun selectTafsirSurah(surahNumber: Int, ayahNumber: Int = 1) {
        viewModelScope.launch {
            val existing = _tafsirState.value.surahContent
            if (existing != null && existing.summary.number == surahNumber) {
                val clamped = ayahNumber.coerceIn(1, existing.ayahs.size.coerceAtLeast(1))
                _tafsirState.update {
                    it.copy(selectedSurahNumber = surahNumber, selectedAyahNumber = clamped)
                }
                return@launch
            }
            _tafsirState.update {
                it.copy(
                    selectedSurahNumber = surahNumber,
                    selectedAyahNumber = ayahNumber,
                    isLoading = true,
                    error = null
                )
            }
            try {
                val content = quranRepo.getSurahContent(surahNumber, selectedReciterId.value)
                val clamped = ayahNumber.coerceIn(1, content.ayahs.size.coerceAtLeast(1))
                _tafsirState.update {
                    it.copy(
                        surahContent = content,
                        selectedAyahNumber = clamped,
                        isLoading = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "Failed to load offline tafsir", e)
                _tafsirState.update {
                    it.copy(isLoading = false, error = "تعذر تحميل التفسير المحلي.")
                }
            }
        }
    }

    fun selectTafsirAyah(ayahNumber: Int) {
        val total = _tafsirState.value.surahContent?.ayahs?.size ?: 1
        _tafsirState.update {
            it.copy(selectedAyahNumber = ayahNumber.coerceIn(1, total))
        }
    }

    // --- Hadith Tab (Bundled Nawawi + Full Downloadable Bukhari & Muslim) ---

    fun loadHadithsOffline() {
        viewModelScope.launch {
            _hadithState.update {
                it.copy(
                    isLoading = true,
                    downloadedCollections = hadithRepo.getDownloadedCollections()
                )
            }
            val collection = _hadithState.value.selectedCollection
            val list = hadithRepo.loadCollection(collection)
            _hadithState.update {
                it.copy(
                    allHadiths = list,
                    hadithOfTheDay = hadithRepo.pickHadithOfTheDay(list),
                    downloadedCollections = hadithRepo.getDownloadedCollections(),
                    cachedSizeBytes = hadithRepo.getCollectionFileSizeBytes(collection),
                    isLoading = false,
                    downloadError = null
                )
            }
        }
    }

    fun selectHadithCollection(collection: HadithCollection) {
        if (_hadithState.value.selectedCollection == collection && !_hadithState.value.isLoading) {
            return
        }
        viewModelScope.launch {
            _hadithState.update {
                it.copy(
                    selectedCollection = collection,
                    selectedCategory = HadithCategory.ALL,
                    searchQuery = "",
                    allHadiths = emptyList(),
                    hadithOfTheDay = null,
                    isLoading = true,
                    downloadError = null,
                    cachedSizeBytes = hadithRepo.getCollectionFileSizeBytes(collection),
                    downloadedCollections = hadithRepo.getDownloadedCollections()
                )
            }
            val list = hadithRepo.loadCollection(collection)
            if (_hadithState.value.selectedCollection == collection) {
                _hadithState.update {
                    it.copy(
                        allHadiths = list,
                        hadithOfTheDay = hadithRepo.pickHadithOfTheDay(list),
                        cachedSizeBytes = hadithRepo.getCollectionFileSizeBytes(collection),
                        downloadedCollections = hadithRepo.getDownloadedCollections(),
                        isLoading = false
                    )
                }
            }
        }
    }

    fun downloadSelectedHadithCollection(onMessage: (String) -> Unit = {}) {
        val collection = _hadithState.value.selectedCollection
        if (collection == HadithCollection.NAWAWI || _hadithState.value.isDownloadingCollection) return

        hadithDownloadJob?.cancel()
        hadithDownloadJob = viewModelScope.launch {
            _hadithState.update {
                it.copy(
                    isDownloadingCollection = true,
                    downloadProgressBytes = 0L,
                    downloadTotalBytes = -1L,
                    downloadError = null
                )
            }
            val result = hadithRepo.downloadCollection(collection) { downloaded, total ->
                _hadithState.update { state ->
                    if (state.selectedCollection == collection) {
                        state.copy(
                            downloadProgressBytes = downloaded,
                            downloadTotalBytes = total
                        )
                    } else state
                }
            }
            val downloadedSet = hadithRepo.getDownloadedCollections()
            result.fold(
                onSuccess = { list ->
                    _hadithState.update { state ->
                        if (state.selectedCollection == collection) {
                            state.copy(
                                allHadiths = list,
                                hadithOfTheDay = hadithRepo.pickHadithOfTheDay(list),
                                downloadedCollections = downloadedSet,
                                cachedSizeBytes = hadithRepo.getCollectionFileSizeBytes(collection),
                                isDownloadingCollection = false,
                                downloadError = null
                            )
                        } else {
                            state.copy(
                                downloadedCollections = downloadedSet,
                                isDownloadingCollection = false
                            )
                        }
                    }
                    onMessage("تم تحميل ${collection.arabicLabel} (${list.size.toArabicDigits()} حديث) وحفظه على جهازك")
                },
                onFailure = { error ->
                    val errMsg = error.message?.takeIf { it.isNotBlank() }
                        ?: "تعذر تحميل ${collection.arabicLabel}. يرجى التحقق من الإنترنت وإعادة المحاولة."
                    _hadithState.update { state ->
                        state.copy(
                            isDownloadingCollection = false,
                            downloadedCollections = downloadedSet,
                            downloadError = errMsg
                        )
                    }
                    onMessage(errMsg)
                }
            )
        }
    }

    fun deleteSelectedHadithCollection(onMessage: (String) -> Unit = {}) {
        val collection = _hadithState.value.selectedCollection
        if (collection == HadithCollection.NAWAWI || _hadithState.value.isDownloadingCollection) return

        viewModelScope.launch(Dispatchers.IO) {
            hadithRepo.deleteCollection(collection)
            val downloadedSet = hadithRepo.getDownloadedCollections()
            withContext(Dispatchers.Main) {
                _hadithState.update { state ->
                    if (state.selectedCollection == collection) {
                        state.copy(
                            allHadiths = emptyList(),
                            hadithOfTheDay = null,
                            downloadedCollections = downloadedSet,
                            cachedSizeBytes = 0L,
                            downloadError = null,
                            searchQuery = "",
                            selectedCategory = HadithCategory.ALL
                        )
                    } else {
                        state.copy(downloadedCollections = downloadedSet)
                    }
                }
                onMessage("تم حذف نسخة ${collection.arabicLabel} المحفوظة من الجهاز")
            }
        }
    }

    fun selectHadithCategory(category: HadithCategory) {
        _hadithState.update { it.copy(selectedCategory = category) }
    }

    fun updateHadithSearch(query: String) {
        _hadithState.update { it.copy(searchQuery = query) }
    }

    // --- Prayer Times (100% Offline Astronomical Calculation) ---

    private fun loadInitialPrayerTimesOffline() {
        viewModelScope.launch {
            val saved = prefsRepo.savedLocation.first()
            val config = prefsRepo.prayerCalcConfig.first()
            if (saved != null) {
                computeOfflinePrayerTimes(
                    saved.latitude,
                    saved.longitude,
                    saved.cityName,
                    saved.timeZoneId,
                    config = config,
                    isGpsLocation = saved.isGpsLocation
                )
            } else {
                val makkah = presetCities.first()
                prefsRepo.saveLocation(makkah.arabicName, makkah.latitude, makkah.longitude, makkah.timeZoneId, isGpsLocation = false)
                computeOfflinePrayerTimes(
                    makkah.latitude,
                    makkah.longitude,
                    makkah.arabicName,
                    makkah.timeZoneId,
                    config = config,
                    isGpsLocation = false
                )
            }
            val appCtx = getApplication<Application>().applicationContext
            PrayerNotificationScheduler.scheduleAllPrayers(appCtx)
            NoorWidgetUpdater.refreshAllWidgets(appCtx)
        }
    }

    fun selectPresetCity(city: PresetCity) {
        viewModelScope.launch {
            val config = prefsRepo.prayerCalcConfig.first()
            prefsRepo.saveLocation(city.arabicName, city.latitude, city.longitude, city.timeZoneId, isGpsLocation = false)
            computeOfflinePrayerTimes(
                city.latitude,
                city.longitude,
                city.arabicName,
                city.timeZoneId,
                config = config,
                isGpsLocation = false
            )
            val appCtx = getApplication<Application>().applicationContext
            PrayerNotificationScheduler.scheduleAllPrayers(appCtx)
            NoorWidgetUpdater.refreshAllWidgets(appCtx)
        }
    }

    @SuppressLint("MissingPermission")
    fun detectCurrentLocationAndLoadPrayers() {
        val context = getApplication<Application>().applicationContext
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val gpsEnabled = locationManager?.let {
            runCatching {
                it.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    it.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }.getOrDefault(true)
        } ?: true

        if (!gpsEnabled) {
            _prayerState.update {
                it.copy(
                    isLocating = false,
                    error = "خدمات الموقع معطّلة على الجهاز. فعّل GPS أو اختر المدينة يدوياً."
                )
            }
            return
        }

        _prayerState.update { it.copy(isLocating = true, error = null) }
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val highCts = CancellationTokenSource()

        fun fallbackToSystemLocationManager() {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val systemLoc = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            ).mapNotNull { provider ->
                runCatching {
                    @Suppress("MissingPermission")
                    lm?.getLastKnownLocation(provider)
                }.getOrNull()
            }.maxByOrNull { it.time }

            if (systemLoc != null) {
                applyDetectedLocation(systemLoc.latitude, systemLoc.longitude)
            } else {
                _prayerState.update {
                    it.copy(
                        isLocating = false,
                        error = "تعذر تحديد الإحداثيات تلقائياً. تأكد من تفعيل الموقع بدقة عالية أو اختر المدينة من القائمة."
                    )
                }
            }
        }

        fun fallbackToLastLocation() {
            fusedClient.lastLocation.addOnSuccessListener { lastLoc ->
                if (lastLoc != null) {
                    applyDetectedLocation(lastLoc.latitude, lastLoc.longitude)
                } else {
                    fallbackToSystemLocationManager()
                }
            }.addOnFailureListener {
                fallbackToSystemLocationManager()
            }
        }

        fun fallbackToBalanced() {
            val balancedCts = CancellationTokenSource()
            fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, balancedCts.token)
                .addOnSuccessListener { loc ->
                    if (loc != null) applyDetectedLocation(loc.latitude, loc.longitude)
                    else fallbackToLastLocation()
                }
                .addOnFailureListener { fallbackToLastLocation() }
        }

        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, highCts.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    applyDetectedLocation(location.latitude, location.longitude)
                } else {
                    fallbackToBalanced()
                }
            }
            .addOnFailureListener {
                fallbackToBalanced()
            }
    }

    private fun applyDetectedLocation(lat: Double, lon: Double) {
        viewModelScope.launch {
            val cityName = resolveArabicCityName(lat, lon)
            val tzId = TimeZone.getDefault().id
            val config = prefsRepo.prayerCalcConfig.first()
            prefsRepo.saveLocation(cityName, lat, lon, tzId, isGpsLocation = true)
            _prayerState.update { it.copy(isLocating = false, error = null) }
            computeOfflinePrayerTimes(lat, lon, cityName, tzId, config = config, isGpsLocation = true)
            val appCtx = getApplication<Application>().applicationContext
            PrayerNotificationScheduler.scheduleAllPrayers(appCtx)
            NoorWidgetUpdater.refreshAllWidgets(appCtx)
        }
    }

    private suspend fun resolveArabicCityName(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(getApplication(), Locale.forLanguageTag("ar"))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lon, 1) { addresses ->
                        val addr = addresses.firstOrNull()
                        val label = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
                            ?: addr?.countryName ?: "موقعي الحالي"
                        if (cont.isActive) cont.resume(label)
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(lat, lon, 1)
                val addr = addresses?.firstOrNull()
                addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: addr?.countryName ?: "موقعي الحالي"
            }
        } catch (_: Exception) {
            "موقعي الحالي"
        }
    }

    fun computeOfflinePrayerTimes(
        latitude: Double,
        longitude: Double,
        cityName: String,
        timeZoneId: String,
        config: PrayerCalculationConfig = prayerCalcConfig.value,
        isGpsLocation: Boolean = _prayerState.value.schedule?.isGpsLocation ?: false
    ) {
        val schedule = prayerRepo.getOfflinePrayerSchedule(
            latitude = latitude,
            longitude = longitude,
            cityName = cityName,
            timeZoneId = timeZoneId,
            config = config,
            isGpsLocation = isGpsLocation
        )
        _prayerState.update { it.copy(schedule = schedule, isLoading = false, error = null) }
        refreshCountdown(config)
    }

    private fun startPrayerCountdownTicker() {
        viewModelScope.launch {
            while (true) {
                refreshCountdown()
                delay(1000L)
            }
        }
    }

    private fun refreshCountdown(config: PrayerCalculationConfig = prayerCalcConfig.value) {
        val schedule = _prayerState.value.schedule ?: return
        val next = prayerRepo.computeNextPrayer(schedule, config = config) ?: return
        val totalSecs = next.remainingSeconds.coerceAtLeast(0L)
        val hours = totalSecs / 3600
        val mins = (totalSecs % 3600) / 60
        val secs = totalSecs % 60
        val formatted = String.format(
            Locale.ENGLISH,
            "%02d:%02d:%02d",
            hours,
            mins,
            secs
        ).map { ch ->
            if (ch in '0'..'9') (ch - '0').toArabicDigits() else ch.toString()
        }.joinToString("")

        _prayerState.update {
            it.copy(
                nextPrayerName = next.nextPrayer.arabicName,
                nextPrayerTime = next.nextPrayer.time24,
                countdownFormatted = formatted
            )
        }
    }

    // --- AI Fatwa Assistant (Online Only, 100% Free Tier) ---

    fun updateFatwaInput(text: String) {
        _fatwaState.update { it.copy(inputDraft = text) }
    }

    fun sendFatwaQuestion(questionText: String? = null) {
        val prompt = (questionText ?: _fatwaState.value.inputDraft).trim()
        if (prompt.isBlank() || _fatwaState.value.isGenerating) return

        val userMsg = FatwaMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = prompt
        )
        val aiMsgId = UUID.randomUUID().toString()
        val placeholderAiMsg = FatwaMessage(
            id = aiMsgId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        _fatwaState.update {
            it.copy(
                messages = it.messages + userMsg + placeholderAiMsg,
                isGenerating = true,
                inputDraft = if (questionText == null) "" else it.inputDraft
            )
        }

        runFatwaInference(aiMsgId = aiMsgId, prompt = prompt)
    }

    fun retryFatwaError(errorMessageId: String) {
        if (_fatwaState.value.isGenerating) return
        val msgs = _fatwaState.value.messages
        val errorIdx = msgs.indexOfFirst { it.id == errorMessageId }
        if (errorIdx <= 0) return
        val previousUserPrompt = msgs.subList(0, errorIdx).lastOrNull { it.isUser }?.text ?: return

        _fatwaState.update { state ->
            state.copy(
                isGenerating = true,
                messages = state.messages.map { msg ->
                    if (msg.id == errorMessageId) {
                        msg.copy(text = "", isStreaming = true, isError = false)
                    } else msg
                }
            )
        }
        runFatwaInference(aiMsgId = errorMessageId, prompt = previousUserPrompt)
    }

    private fun runFatwaInference(aiMsgId: String, prompt: String) {
        viewModelScope.launch {
            try {
                val result = fatwaRepo.askFatwaStream(
                    history = fatwaHistory.toList(),
                    question = prompt,
                    onUpdate = { update ->
                        _fatwaState.update { state ->
                            state.copy(
                                messages = state.messages.map { msg ->
                                    if (msg.id == aiMsgId) {
                                        msg.copy(
                                            text = update.accumulatedText,
                                            isStreaming = true,
                                            isError = false
                                        )
                                    } else msg
                                }
                            )
                        }
                    }
                )

                if (result.accumulatedText.isNotBlank()) {
                    fatwaHistory.add(content("user") { text(prompt) })
                    fatwaHistory.add(content("model") { text(result.accumulatedText) })
                    _fatwaState.update { state ->
                        state.copy(
                            isGenerating = false,
                            messages = state.messages.map { msg ->
                                if (msg.id == aiMsgId) {
                                    msg.copy(
                                        text = result.accumulatedText,
                                        isStreaming = false,
                                        isError = false
                                    )
                                } else msg
                            }
                        )
                    }
                } else {
                    markFatwaError(aiMsgId, "لم يتم استلام إجابة من المساعد الذكي. يرجى إعادة المحاولة.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                markFatwaError(aiMsgId, FatwaAiRepository.toArabicUserMessage(e))
            }
        }
    }

    private fun markFatwaError(aiMsgId: String, errorText: String) {
        _fatwaState.update { state ->
            state.copy(
                isGenerating = false,
                messages = state.messages.map { msg ->
                    if (msg.id == aiMsgId) {
                        msg.copy(
                            text = errorText,
                            isStreaming = false,
                            isError = true
                        )
                    } else msg
                }
            )
        }
    }

    fun clearFatwaChat() {
        fatwaHistory.clear()
        _fatwaState.update { FatwaUiState() }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.setOnSurahChangedListener(null)
        audioPlayer.setOnSurahOfflineUpdatedListener(null)
    }

    companion object {
        fun filterSurahs(surahs: List<SurahSummary>, query: String): List<SurahSummary> {
            val clean = normalizeArabicForSearch(query)
            if (clean.isBlank()) return surahs
            val numQuery = clean.replace('٠', '0').replace('١', '1').replace('٢', '2')
                .replace('٣', '3').replace('٤', '4').replace('٥', '5')
                .replace('٦', '6').replace('٧', '7').replace('٨', '8')
                .replace('٩', '9').toIntOrNull()

            return surahs.filter { surah ->
                (numQuery != null && surah.number == numQuery) ||
                    normalizeArabicForSearch(surah.name).contains(clean, ignoreCase = true) ||
                    surah.englishName.contains(query.trim(), ignoreCase = true)
            }
        }
    }
}
