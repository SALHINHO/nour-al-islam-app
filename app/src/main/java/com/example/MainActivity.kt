package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainTab
import com.example.ui.MainViewModel
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.components.NotificationOnboardingDialog
import com.example.ui.components.ShareCardPreviewDialog
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.DhikrTasbihScreen
import com.example.ui.screens.FatwaScreen
import com.example.ui.screens.HadithScreen
import com.example.ui.screens.KhatmaFavoritesScreen
import com.example.ui.screens.KhatmaPlannerScreen
import com.example.ui.screens.KidsHifzScreen
import com.example.ui.screens.PrayerSettingsScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SrsReviewScreen
import com.example.ui.screens.StorageManagementScreen
import com.example.ui.screens.TafsirScreen
import com.example.ui.screens.WidgetStudioScreen
import com.example.ui.theme.NoorIslamTheme
import com.example.widgets.WidgetDeepLinks
import com.example.widgets.WidgetMidnightScheduler
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val pendingWidgetIntent = androidx.compose.runtime.mutableStateOf<android.content.Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        // STEP 1.5: Ensure battery-friendly midnight widget updates are scheduled
        WidgetMidnightScheduler.ensureScheduled(this)
        if (intent?.hasExtra(WidgetDeepLinks.EXTRA_WIDGET_ACTION) == true) {
            pendingWidgetIntent.value = intent
        }

        // STEP 2: Enable Edge-to-Edge and render UI
        enableEdgeToEdge()
        setContent {
            NoorIslamApp(
                pendingWidgetIntent = pendingWidgetIntent.value,
                onConsumeWidgetIntent = { pendingWidgetIntent.value = null }
            )
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasExtra(WidgetDeepLinks.EXTRA_WIDGET_ACTION)) {
            pendingWidgetIntent.value = intent
        }
    }
}

@Composable
fun NoorIslamApp(
    viewModel: MainViewModel = viewModel(),
    pendingWidgetIntent: android.content.Intent? = null,
    onConsumeWidgetIntent: () -> Unit = {}
) {
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
    val showStorage by viewModel.showStorage.collectAsStateWithLifecycle()
    val showKidsHifz by viewModel.showKidsHifz.collectAsStateWithLifecycle()
    val showDhikr by viewModel.showDhikr.collectAsStateWithLifecycle()
    val showSrs by viewModel.showSrs.collectAsStateWithLifecycle()
    val showPrayerSettings by viewModel.showPrayerSettings.collectAsStateWithLifecycle()
    val showAdhkar by viewModel.showAdhkar.collectAsStateWithLifecycle()
    val showKhatma by viewModel.showKhatma.collectAsStateWithLifecycle()
    val showKhatmaPlanner by viewModel.showKhatmaPlanner.collectAsStateWithLifecycle()
    val showWidgetStudio by viewModel.showWidgetStudio.collectAsStateWithLifecycle()
    val shareCardContent by viewModel.shareCardContent.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(pendingWidgetIntent) {
        val widgetIntent = pendingWidgetIntent ?: return@LaunchedEffect
        val action = widgetIntent.getStringExtra(WidgetDeepLinks.EXTRA_WIDGET_ACTION)
        if (action != null) {
            viewModel.handleWidgetDeepLink(
                action = action,
                surahNumber = widgetIntent.getIntExtra(WidgetDeepLinks.EXTRA_SURAH_NUMBER, 1),
                ayahNumber = widgetIntent.getIntExtra(WidgetDeepLinks.EXTRA_AYAH_NUMBER, 1),
                shareTitle = widgetIntent.getStringExtra(WidgetDeepLinks.EXTRA_SHARE_TITLE),
                shareText = widgetIntent.getStringExtra(WidgetDeepLinks.EXTRA_SHARE_TEXT),
                shareSource = widgetIntent.getStringExtra(WidgetDeepLinks.EXTRA_SHARE_SOURCE)
            )
        }
        onConsumeWidgetIntent()
    }
    val quranState by viewModel.quranState.collectAsStateWithLifecycle()
    val favoriteAdhkarIds by viewModel.favoriteAdhkarIds.collectAsStateWithLifecycle()
    val tafsirState by viewModel.tafsirState.collectAsStateWithLifecycle()
    val hadithState by viewModel.hadithState.collectAsStateWithLifecycle()
    val prayerState by viewModel.prayerState.collectAsStateWithLifecycle()
    val prayerCalcConfig by viewModel.prayerCalcConfig.collectAsStateWithLifecycle()
    val prayerAlertSettings by viewModel.prayerAlertSettings.collectAsStateWithLifecycle()
    val fatwaState by viewModel.fatwaState.collectAsStateWithLifecycle()
    val lastRead by viewModel.lastReadProgress.collectAsStateWithLifecycle()
    val lastReadPage by viewModel.lastReadPage.collectAsStateWithLifecycle()
    val lastHadith by viewModel.lastHadithProgress.collectAsStateWithLifecycle()
    val lastKids by viewModel.lastKidsProgress.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val selectedReciterId by viewModel.selectedReciterId.collectAsStateWithLifecycle()
    val surahDownloadStatuses by viewModel.surahDownloadStatuses.collectAsStateWithLifecycle()
    val autoNextSurah by viewModel.autoNextSurah.collectAsStateWithLifecycle()
    val appNotificationsEnabled by viewModel.appNotificationsEnabled.collectAsStateWithLifecycle()
    val fridayKahfAlertEnabled by viewModel.fridayKahfAlertEnabled.collectAsStateWithLifecycle()
    val khatmaTargetDays by viewModel.khatmaTargetDays.collectAsStateWithLifecycle()
    val khatmaPlan by viewModel.khatmaPlan.collectAsStateWithLifecycle()
    val notificationPromptCompleted by viewModel.notificationPromptCompleted.collectAsStateWithLifecycle()
    val hifzGuideDismissed by viewModel.hifzGuideDismissed.collectAsStateWithLifecycle()
    val isMushafMode by viewModel.isMushafMode.collectAsStateWithLifecycle()
    val quranLineSpacing by viewModel.quranLineSpacing.collectAsStateWithLifecycle()
    val isQuranReadingNightMode by viewModel.isQuranReadingNightMode.collectAsStateWithLifecycle()
    val wifiOnlyDownloads by viewModel.wifiOnlyDownloads.collectAsStateWithLifecycle()
    val prePrayerReminderMinutes by viewModel.prePrayerReminderMinutes.collectAsStateWithLifecycle()
    val tasbihHapticEnabled by viewModel.tasbihHapticEnabled.collectAsStateWithLifecycle()
    val reciterStorageStatsMap by viewModel.reciterStorageStatsMap.collectAsStateWithLifecycle()
    val kidsStats by viewModel.kidsStats.collectAsStateWithLifecycle()
    val kidsMasteryMap by viewModel.kidsMasteryMap.collectAsStateWithLifecycle()
    val kidsEarnedStarAyahKeys = remember(kidsMasteryMap) {
        kidsMasteryMap.filterValues { it.stars >= 1 }.keys
    }
    val kidsSurahContent by viewModel.kidsSurahContent.collectAsStateWithLifecycle()
    val srsItems by viewModel.srsItems.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val favoriteItemKeys by viewModel.favoriteItemKeys.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val alafasyLibraryState by viewModel.alafasyLibraryState.collectAsStateWithLifecycle()

    val srsDueCount = remember(srsItems) {
        val now = System.currentTimeMillis()
        srsItems.count { it.nextReviewAtMillis <= now }
    }

    val hasAnyOverlay = showSettings || showStorage || showKidsHifz || showDhikr ||
        showSrs || showPrayerSettings || showAdhkar || showKhatma || showKhatmaPlanner || showWidgetStudio

    val isFocusPinnedReading = !hasAnyOverlay &&
        activeTab == MainTab.QURAN &&
        quranState.selectedSurah != null &&
        quranState.isPagePinned

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPrayerNotificationsSchedule()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val showSnackbar: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    NoorIslamTheme(darkTheme = isDarkMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail && !isFocusPinnedReading) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            MiniAudioPlayerBar(
                                audioState = audioState,
                                onTogglePlayPause = viewModel::toggleAudioPlayPause,
                                onPrevAyah = { viewModel.skipAudioAyah(-1) },
                                onNextAyah = { viewModel.skipAudioAyah(1) },
                                onClose = viewModel::stopAudio
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 420.dp),
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                    tonalElevation = 10.dp,
                                    shadowElevation = 16.dp,
                                    border = BorderStroke(
                                        0.75.dp,
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            listOf(
                                                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f),
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                            )
                                        )
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MainTab.entries.forEach { tab ->
                                            val selected = tab == activeTab
                                            val icon = when (tab) {
                                                MainTab.QURAN -> Icons.AutoMirrored.Outlined.MenuBook
                                                MainTab.TAFSIR -> Icons.Outlined.AutoStories
                                                MainTab.HADITH -> Icons.Outlined.FormatQuote
                                                MainTab.FATWA -> Icons.Outlined.Balance
                                            }
                                            val contentTint by androidx.compose.animation.animateColorAsState(
                                                targetValue = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                                },
                                                label = "navContentTint"
                                            )
                                            val iconScale by androidx.compose.animation.core.animateFloatAsState(
                                                targetValue = if (selected) 1.08f else 1.0f,
                                                animationSpec = androidx.compose.animation.core.spring(
                                                    stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                                                ),
                                                label = "navIconScale"
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 52.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable { viewModel.selectTab(tab) }
                                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                                                    .testTag("nav_tab_${tab.route}"),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = tab.arabicLabel,
                                                    tint = contentTint,
                                                    modifier = Modifier
                                                        .size(23.dp)
                                                        .graphicsLayer(
                                                            scaleX = iconScale,
                                                            scaleY = iconScale
                                                        )
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = tab.arabicLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (selected) {
                                                            androidx.compose.ui.text.font.FontWeight.SemiBold
                                                        } else {
                                                            androidx.compose.ui.text.font.FontWeight.Normal
                                                        }
                                                    ),
                                                    color = contentTint,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail && !isFocusPinnedReading) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Spacer(modifier = Modifier.weight(1f))
                            MainTab.entries.forEach { tab ->
                                val selected = tab == activeTab
                                val icon = when (tab) {
                                    MainTab.QURAN -> if (selected) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook
                                    MainTab.TAFSIR -> if (selected) Icons.Filled.AutoStories else Icons.Outlined.AutoStories
                                    MainTab.HADITH -> if (selected) Icons.Filled.FormatQuote else Icons.Outlined.FormatQuote
                                    MainTab.FATWA -> if (selected) Icons.Filled.Balance else Icons.Outlined.Balance
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = tab.arabicLabel
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.arabicLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxSize()
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                if (showStorage) {
                                    StorageManagementScreen(
                                        reciters = viewModel.reciters,
                                        statsMap = reciterStorageStatsMap,
                                        wifiOnlyDownloads = wifiOnlyDownloads,
                                        onBack = viewModel::closeStorageManager,
                                        onRefreshStats = viewModel::refreshAllReciterStorageStats,
                                        onToggleWifiOnly = viewModel::setWifiOnlyDownloads,
                                        onStartOrResumeReciterDownload = { reciterId, allowCellular ->
                                            viewModel.startOrResumeReciterDownload(reciterId, allowCellular, showSnackbar)
                                        },
                                        onPauseReciterDownload = viewModel::pauseReciterDownload,
                                        onDeleteReciterAudio = { reciterId ->
                                            viewModel.deleteReciterAudio(reciterId, showSnackbar)
                                        },
                                        onShowMessage = showSnackbar
                                    )
                                } else if (showKidsHifz) {
                                    KidsHifzScreen(
                                        surahContent = kidsSurahContent,
                                        calmReciters = viewModel.calmKidsReciters,
                                        selectedReciterId = selectedReciterId,
                                        kidsStats = kidsStats,
                                        earnedStarAyahKeys = kidsEarnedStarAyahKeys,
                                        lastKidsProgress = lastKids,
                                        audioState = audioState,
                                        hifzGuideDismissed = hifzGuideDismissed,
                                        onDismissGuideForever = viewModel::dismissHifzGuideForever,
                                        onBack = viewModel::closeKidsHifz,
                                        onSelectSurah = viewModel::loadKidsSurah,
                                        onSelectReciter = viewModel::selectReciter,
                                        onPlayAyahRepeated = viewModel::playKidsAyahRepeated,
                                        onRecordPracticeSession = viewModel::recordKidsPracticeSession,
                                        onSaveLastKidsPosition = viewModel::saveLastKidsProgress,
                                        onShowMessage = showSnackbar
                                    )
                                } else if (showDhikr) {
                                    DhikrTasbihScreen(
                                        hapticEnabled = tasbihHapticEnabled,
                                        onBack = viewModel::closeDhikrTasbih,
                                        onShowMessage = showSnackbar
                                    )
                                } else if (showSrs) {
                                    SrsReviewScreen(
                                        allItems = srsItems,
                                        onBack = viewModel::closeSrsReview,
                                        onGradeItem = viewModel::gradeSrsItem,
                                        onRemoveItem = viewModel::removeSrsItem,
                                        onShowMessage = showSnackbar
                                    )
                                } else if (showPrayerSettings) {
                                    PrayerSettingsScreen(
                                        prayerState = prayerState,
                                        calcConfig = prayerCalcConfig,
                                        alertSettings = prayerAlertSettings,
                                        prePrayerReminderMinutes = prePrayerReminderMinutes,
                                        onBack = viewModel::closePrayerSettings,
                                        onDetectLocation = viewModel::detectCurrentLocationAndLoadPrayers,
                                        onUpdateCalcConfig = viewModel::updatePrayerCalcConfig,
                                        onUpdateAlertSettings = viewModel::updatePrayerAlertSettings,
                                        onSelectPrePrayerReminderMinutes = viewModel::setPrePrayerReminderMinutes,
                                        onShowMessage = showSnackbar
                                    )
                                } else if (showAdhkar) {
                                    AdhkarScreen(
                                        hapticEnabled = tasbihHapticEnabled,
                                        favoriteIds = favoriteAdhkarIds,
                                        onToggleFavorite = viewModel::toggleFavoriteAdhkar,
                                        onBack = viewModel::closeAdhkar,
                                        onShowMessage = showSnackbar
                                    )
                                } else if (showKhatmaPlanner) {
                                    KhatmaPlannerScreen(
                                        plan = khatmaPlan,
                                        onBack = viewModel::closeKhatmaPlanner,
                                        onContinueReading = {
                                            viewModel.closeKhatmaPlanner()
                                            viewModel.continueLastRead()
                                        },
                                        onSelectMode = viewModel::setKhatmaDailyMode,
                                        onSelectTargetDays = viewModel::setKhatmaTargetDays,
                                        onSelectCustomDailyPages = viewModel::setKhatmaCustomDailyPages,
                                        onToggleDivideByPrayers = viewModel::setKhatmaDivideByPrayers,
                                        onUpdateCurrentPage = viewModel::saveLastReadPage,
                                        onCompleteTodayWird = viewModel::completeTodayKhatmaWird,
                                        onStartNewKhatma = viewModel::startNewKhatma,
                                        onShowMessage = showSnackbar
                                    )
                                } else if (showKhatma) {
                                    KhatmaFavoritesScreen(
                                        lastRead = lastRead,
                                        lastReadPage = lastReadPage,
                                        lastKidsProgress = lastKids,
                                        khatmaTargetDays = khatmaTargetDays,
                                        favorites = favorites,
                                        onBack = viewModel::closeKhatma,
                                        onContinueReading = {
                                            viewModel.closeKhatma()
                                            viewModel.continueLastRead()
                                        },
                                        onOpenKidsHifz = viewModel::openKidsHifz,
                                        onOpenKhatmaPlanner = viewModel::openKhatmaPlanner,
                                        onUpdateKhatmaDays = viewModel::setKhatmaTargetDays,
                                        onUpdateCurrentPage = viewModel::saveLastReadPage,
                                        onRemoveFavorite = viewModel::removeFavorite,
                                        onShareCard = viewModel::openShareCard,
                                        onShowMessage = showSnackbar
                                    )
                                } else if (showSettings) {
                                    SettingsScreen(
                                        isDarkMode = isDarkMode,
                                        autoNextSurah = autoNextSurah,
                                        appNotificationsEnabled = appNotificationsEnabled,
                                        fridayKahfAlertEnabled = fridayKahfAlertEnabled,
                                        prePrayerReminderMinutes = prePrayerReminderMinutes,
                                        tasbihHapticEnabled = tasbihHapticEnabled,
                                        isMushafMode = isMushafMode,
                                        lineSpacing = quranLineSpacing,
                                        isReadingNightMode = isQuranReadingNightMode,
                                        alafasyLibraryState = alafasyLibraryState,
                                        reciters = viewModel.reciters,
                                        selectedReciterId = selectedReciterId,
                                        onBack = viewModel::closeSettings,
                                        onToggleTheme = viewModel::toggleTheme,
                                        onToggleAutoNextSurah = viewModel::toggleAutoNextSurah,
                                        onToggleMushafMode = viewModel::toggleMushafMode,
                                        onSelectLineSpacing = viewModel::setQuranLineSpacing,
                                        onToggleReadingNightMode = viewModel::toggleQuranReadingNightMode,
                                        onSetNotificationsEnabled = viewModel::setAppNotificationsEnabled,
                                        onSetFridayKahfAlertEnabled = viewModel::setFridayKahfAlertEnabled,
                                        onSelectPrePrayerReminderMinutes = viewModel::setPrePrayerReminderMinutes,
                                        onToggleTasbihHaptic = { viewModel.setTasbihHapticEnabled(!tasbihHapticEnabled) },
                                        onOpenStorageManager = viewModel::openStorageManager,
                                        onOpenPrayerSettings = viewModel::openPrayerSettings,
                                        onOpenWidgetStudio = viewModel::openWidgetStudio,
                                        onRetryAlafasySync = viewModel::retryAlafasyOfflineSync,
                                        onPauseAlafasySync = viewModel::pauseAlafasyOfflineSync,
                                        onSelectReciter = viewModel::selectReciter,
                                        onShowMessage = showSnackbar
                                    )
                                } else if (showWidgetStudio) {
                                    WidgetStudioScreen(
                                        onBack = viewModel::closeWidgetStudio,
                                        onShowMessage = showSnackbar
                                    )
                                } else {
                                    when (activeTab) {
                                        MainTab.QURAN -> QuranScreen(
                                            quranState = quranState,
                                            prayerState = prayerState,
                                            presetCities = viewModel.presetCities,
                                            reciters = viewModel.reciters,
                                            selectedReciterId = selectedReciterId,
                                            surahDownloadStatuses = surahDownloadStatuses,
                                            alafasyLibraryState = alafasyLibraryState,
                                            isMushafMode = isMushafMode,
                                            autoNextSurah = autoNextSurah,
                                            lineSpacing = quranLineSpacing,
                                            isReadingNightMode = isQuranReadingNightMode,
                                            lastRead = lastRead,
                                            lastKidsProgress = lastKids,
                                            khatmaPlan = khatmaPlan,
                                            srsDueCount = srsDueCount,
                                            bookmarks = bookmarks,
                                            audioState = audioState,
                                            isDarkMode = isDarkMode,
                                            onToggleTheme = viewModel::toggleTheme,
                                            onToggleMushafMode = viewModel::toggleMushafMode,
                                            onCycleLineSpacing = viewModel::cycleQuranLineSpacing,
                                            onToggleReadingNightMode = viewModel::toggleQuranReadingNightMode,
                                            onSetPagePinned = viewModel::setQuranPagePinned,
                                            onRetryAlafasySync = viewModel::retryAlafasyOfflineSync,
                                            onPauseAlafasySync = viewModel::pauseAlafasyOfflineSync,
                                            onOpenSettings = viewModel::openSettings,
                                            onOpenKidsHifz = viewModel::openKidsHifz,
                                            onOpenDhikrTasbih = viewModel::openDhikrTasbih,
                                            onOpenSrsReview = viewModel::openSrsReview,
                                            onOpenStorageManager = viewModel::openStorageManager,
                                            onOpenPrayerSettings = viewModel::openPrayerSettings,
                                            onOpenAdhkar = viewModel::openAdhkar,
                                            onOpenKhatma = viewModel::openKhatma,
                                            onOpenKhatmaPlanner = viewModel::openKhatmaPlanner,
                                            onDetectLocation = viewModel::detectCurrentLocationAndLoadPrayers,
                                            onSelectCity = viewModel::selectPresetCity,
                                            onSelectReciter = viewModel::selectReciter,
                                            onDownloadSurahOffline = { surah ->
                                                viewModel.downloadSurahOffline(surah, showSnackbar)
                                            },
                                            onPauseDownloadSurahOffline = { surah ->
                                                viewModel.pauseSurahDownload(surah, showSnackbar)
                                            },
                                            onSearchChange = viewModel::updateSurahSearch,
                                            onInSurahSearchChange = viewModel::updateInSurahSearch,
                                            onRetrySurahList = viewModel::loadSurahsOffline,
                                            onOpenSurah = { num, ayah -> viewModel.openSurah(num, ayah) },
                                            onAdvanceToNextSurah = { viewModel.advanceToNextSurah(autoPlayFirstAyah = false) },
                                            onCloseSurah = viewModel::closeSurahReader,
                                            onClearScrollTarget = viewModel::clearScrollTarget,
                                            onContinueReading = viewModel::continueLastRead,
                                            onOpenBookmark = viewModel::openBookmark,
                                            onToggleBookmark = viewModel::toggleBookmark,
                                            onMarkLastRead = viewModel::saveLastReadAyah,
                                            onPlayAyah = viewModel::playAyah,
                                            onOpenTafsir = viewModel::openAyahInTafsir,
                                            onShowMessage = showSnackbar
                                        )

                                        MainTab.TAFSIR -> TafsirScreen(
                                            tafsirState = tafsirState,
                                            surahs = quranState.surahs,
                                            onSearchChange = viewModel::updateTafsirSearch,
                                            onSelectSurahAndAyah = { s, a -> viewModel.selectTafsirSurah(s, a) },
                                            onSelectSurah = { num -> viewModel.selectTafsirSurah(num, 1) },
                                            onSelectAyah = viewModel::selectTafsirAyah,
                                            onPlayAyah = { s, a -> viewModel.playAyah(s, a, forceSingleAyah = true) },
                                            onAddAyahToSrs = { surahNum, surahName, ayah ->
                                                viewModel.addAyahToSrs(surahNum, surahName, ayah, showSnackbar)
                                            },
                                            onShareCard = viewModel::openShareCard,
                                            onRetry = {
                                                viewModel.selectTafsirSurah(
                                                    tafsirState.selectedSurahNumber,
                                                    tafsirState.selectedAyahNumber
                                                )
                                            },
                                            onOpenSettings = viewModel::openSettings,
                                            onShowMessage = showSnackbar
                                        )

                                        MainTab.HADITH -> HadithScreen(
                                            hadithState = hadithState,
                                            lastHadithProgress = lastHadith,
                                            favoriteKeys = favoriteItemKeys,
                                            onSelectCollection = viewModel::selectHadithCollection,
                                            onDownloadCollection = {
                                                viewModel.downloadSelectedHadithCollection(showSnackbar)
                                            },
                                            onDeleteCollection = {
                                                viewModel.deleteSelectedHadithCollection(showSnackbar)
                                            },
                                            onSelectCategory = viewModel::selectHadithCategory,
                                            onSearchChange = viewModel::updateHadithSearch,
                                            onHadithInteracted = viewModel::saveLastHadithProgress,
                                            onToggleFavorite = { hadith ->
                                                viewModel.toggleHadithFavorite(hadith, showSnackbar)
                                            },
                                            onShareCard = viewModel::openShareCard,
                                            onAddHadithToSrs = { hadith ->
                                                viewModel.addHadithToSrs(hadith, showSnackbar)
                                            },
                                            onOpenSrsReview = viewModel::openSrsReview,
                                            onOpenSettings = viewModel::openSettings,
                                            onShowMessage = showSnackbar
                                        )

                                        MainTab.FATWA -> FatwaScreen(
                                            fatwaState = fatwaState,
                                            favoriteKeys = favoriteItemKeys,
                                            onInputChange = viewModel::updateFatwaInput,
                                            onSendQuestion = viewModel::sendFatwaQuestion,
                                            onRetryError = viewModel::retryFatwaError,
                                            onToggleFavorite = { msg ->
                                                viewModel.toggleFatwaFavorite(msg, showSnackbar)
                                            },
                                            onClearChat = viewModel::clearFatwaChat,
                                            onOpenSettings = viewModel::openSettings,
                                            onShowMessage = showSnackbar
                                        )
                                    }
                                }
                            }

                            if (useNavigationRail && !isFocusPinnedReading) {
                                MiniAudioPlayerBar(
                                    audioState = audioState,
                                    onTogglePlayPause = viewModel::toggleAudioPlayPause,
                                    onPrevAyah = { viewModel.skipAudioAyah(-1) },
                                    onNextAyah = { viewModel.skipAudioAyah(1) },
                                    onClose = viewModel::stopAudio
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!notificationPromptCompleted) {
            NotificationOnboardingDialog(
                onCompletePrompt = { allowed ->
                    viewModel.completeNotificationPrompt(allowed)
                    showSnackbar(
                        if (allowed) "تم السماح بالإشعارات. يمكنك تعديلها من الإعدادات"
                        else "تم رفض الإشعارات. يمكنك تفعيلها لاحقاً من الإعدادات"
                    )
                }
            )
        }

        shareCardContent?.let { card ->
            ShareCardPreviewDialog(
                content = card,
                onDismiss = viewModel::dismissShareCard,
                onShowMessage = showSnackbar
            )
        }
    }
}
