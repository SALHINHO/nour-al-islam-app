package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AlafasyOfflineLibraryState
import com.example.audio.AudioPlayerState
import com.example.data.local.QuranLineSpacing
import com.example.data.model.ALAFASY_RECITER_ID
import com.example.data.model.HAFS_RIWAYAH_LABEL
import com.example.data.model.AyahDisplayItem
import com.example.data.model.AyahSearchResult
import com.example.data.model.BookmarkedAyah
import com.example.data.model.LastKidsProgress
import com.example.data.model.KhatmaPlan
import com.example.data.model.KhatmaPlannerCalculator
import com.example.data.model.LastReadProgress
import com.example.data.model.PresetCity
import com.example.data.model.ReciterOption
import com.example.data.model.SurahContent
import com.example.data.model.SurahDownloadStatus
import com.example.data.model.SurahSummary
import com.example.data.model.formatAyahOrnament
import com.example.data.model.toArabicDigits
import com.example.ui.MainViewModel
import com.example.ui.PrayerUiState
import com.example.ui.QuranUiState
import com.example.ui.components.BookmarksStrip
import com.example.ui.components.ContinueReadingCard
import com.example.ui.components.IslamicHeroHeader
import com.example.ui.components.KhatmaQuickEntryBanner
import com.example.ui.components.PrayerTimesCard
import com.example.ui.components.StatusSpinner
import com.example.ui.components.SurahListSkeleton
import com.example.ui.components.SurahReaderView
import com.example.ui.theme.QuranVerseTextStyle
import com.example.ui.theme.SurahNameTextStyle

private val FEATURED_SURAH_SHORTCUTS = listOf(
    1 to "الفاتحة",
    2 to "البقرة",
    18 to "الكهف",
    36 to "يس",
    55 to "الرحمن",
    67 to "الملك",
    112 to "الإخلاص"
)

@Composable
fun QuranScreen(
    quranState: QuranUiState,
    prayerState: PrayerUiState,
    presetCities: List<PresetCity>,
    reciters: List<ReciterOption>,
    selectedReciterId: String,
    surahDownloadStatuses: Map<String, SurahDownloadStatus>,
    alafasyLibraryState: AlafasyOfflineLibraryState,
    isMushafMode: Boolean,
    autoNextSurah: Boolean,
    lineSpacing: QuranLineSpacing,
    isReadingNightMode: Boolean,
    lastRead: LastReadProgress?,
    lastKidsProgress: LastKidsProgress? = null,
    khatmaPlan: KhatmaPlan = KhatmaPlan(),
    srsDueCount: Int = 0,
    bookmarks: List<BookmarkedAyah>,
    audioState: AudioPlayerState,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
    onToggleMushafMode: () -> Unit,
    onCycleLineSpacing: () -> Unit,
    onToggleReadingNightMode: () -> Unit,
    onSetPagePinned: (Boolean) -> Unit,
    onRetryAlafasySync: () -> Unit,
    onPauseAlafasySync: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenKidsHifz: () -> Unit = {},
    onOpenDhikrTasbih: () -> Unit = {},
    onOpenSrsReview: () -> Unit = {},
    onOpenStorageManager: () -> Unit = {},
    onOpenPrayerSettings: () -> Unit = {},
    onOpenAdhkar: () -> Unit = {},
    onOpenKhatma: () -> Unit = {},
    onOpenKhatmaPlanner: () -> Unit = onOpenKhatma,
    onDetectLocation: () -> Unit,
    onSelectCity: (PresetCity) -> Unit,
    onSelectReciter: (String) -> Unit,
    onDownloadSurahOffline: (SurahContent) -> Unit,
    onPauseDownloadSurahOffline: (SurahContent) -> Unit,
    onSearchChange: (String) -> Unit,
    onInSurahSearchChange: (String) -> Unit,
    onRetrySurahList: () -> Unit,
    onOpenSurah: (Int, Int?) -> Unit,
    onAdvanceToNextSurah: () -> Unit,
    onCloseSurah: () -> Unit,
    onClearScrollTarget: () -> Unit,
    onContinueReading: () -> Unit,
    onOpenBookmark: (BookmarkedAyah) -> Unit,
    onToggleBookmark: (Int, String, AyahDisplayItem) -> Unit,
    onMarkLastRead: (Int, String, AyahDisplayItem) -> Unit,
    onPlayAyah: (SurahContent, AyahDisplayItem) -> Unit,
    onOpenTafsir: (Int, Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var showReciterDialog by remember { mutableStateOf(false) }

    if (quranState.selectedSurah != null || quranState.isLoadingDetail || quranState.detailError != null) {
        BackHandler { onCloseSurah() }
        val surahNum = quranState.selectedSurah?.summary?.number ?: 0
        val downloadStatus = surahDownloadStatuses["$selectedReciterId:$surahNum"]
            ?: SurahDownloadStatus.NotDownloaded
        val currentReciter = reciters.find { it.id == selectedReciterId } ?: reciters.first()

        SurahReaderView(
            surah = quranState.selectedSurah,
            allSurahs = quranState.surahs,
            inSurahSearchQuery = quranState.inSurahSearchQuery,
            currentReciter = currentReciter,
            downloadStatus = downloadStatus,
            alafasyLibraryState = alafasyLibraryState,
            isMushafMode = isMushafMode,
            autoNextSurah = autoNextSurah,
            lineSpacing = lineSpacing,
            isReadingNightMode = isReadingNightMode,
            isPagePinned = quranState.isPagePinned,
            isLoading = quranState.isLoadingDetail,
            error = quranState.detailError,
            scrollTargetAyah = quranState.scrollTargetAyah,
            bookmarks = bookmarks,
            lastRead = lastRead,
            audioState = audioState,
            onToggleMushafMode = onToggleMushafMode,
            onCycleLineSpacing = onCycleLineSpacing,
            onToggleReadingNightMode = onToggleReadingNightMode,
            onSetPagePinned = onSetPagePinned,
            onBack = onCloseSurah,
            onInSurahSearchChange = onInSurahSearchChange,
            onOpenReciterPicker = { showReciterDialog = true },
            onDownloadOffline = { quranState.selectedSurah?.let(onDownloadSurahOffline) },
            onPauseDownload = { quranState.selectedSurah?.let(onPauseDownloadSurahOffline) },
            onPauseAlafasySync = onPauseAlafasySync,
            onResumeAlafasySync = onRetryAlafasySync,
            onAdvanceToNextSurah = onAdvanceToNextSurah,
            onRetry = {
                val num = quranState.selectedSurah?.summary?.number ?: 1
                onOpenSurah(num, quranState.scrollTargetAyah)
            },
            onClearScrollTarget = onClearScrollTarget,
            onToggleBookmark = onToggleBookmark,
            onMarkLastRead = onMarkLastRead,
            onPlayAyah = onPlayAyah,
            onOpenTafsir = onOpenTafsir,
            onShowMessage = onShowMessage
        )
    } else {
        val filteredSurahs = remember(quranState.surahs, quranState.searchQuery) {
            MainViewModel.filterSurahs(quranState.surahs, quranState.searchQuery)
        }
        val currentReciter = reciters.find { it.id == selectedReciterId } ?: reciters.first()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .testTag("quran_home_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                IslamicHeroHeader(
                    hijriDate = prayerState.schedule?.hijriDateFormatted.orEmpty(),
                    isDarkMode = isDarkMode,
                    onToggleTheme = onToggleTheme,
                    onOpenSettings = onOpenSettings
                )
            }

            item {
                PrayerTimesCard(
                    prayerState = prayerState,
                    presetCities = presetCities,
                    onDetectLocation = onDetectLocation,
                    onSelectCity = onSelectCity,
                    onOpenPrayerSettings = onOpenPrayerSettings
                )
            }

            item {
                ContinueReadingCard(
                    lastRead = lastRead,
                    onContinueReading = onContinueReading,
                    onStartAlFatihah = { onOpenSurah(1, 1) }
                )
            }

            // Quick Tools Strip: Kids Hifz, Post-Prayer Dhikr/Tasbih, SRS Review, Offline Storage
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickToolCard(
                            icon = Icons.Filled.AutoStories,
                            title = "مسار الحفظ",
                            subtitle = lastKidsProgress?.let {
                                "${it.surahName} • آية ${it.ayahNumber.toArabicDigits()}"
                            } ?: "خطوات وتكرار وتثبيت",
                            onClick = onOpenKidsHifz,
                            testTag = "quick_tool_kids_hifz",
                            modifier = Modifier.weight(1f)
                        )
                        QuickToolCard(
                            icon = Icons.Filled.SelfImprovement,
                            title = "أذكار وتسبيح",
                            subtitle = "مؤقت بعد الصلاة وعدّاد",
                            onClick = onOpenDhikrTasbih,
                            testTag = "quick_tool_dhikr_tasbih",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickToolCard(
                            icon = Icons.Filled.Psychology,
                            title = "المراجعة الذكية",
                            subtitle = if (srsDueCount > 0) {
                                "${srsDueCount.toArabicDigits()} مستحق الآن"
                            } else {
                                "آيات وأحاديث متباعدة"
                            },
                            highlightBadge = srsDueCount > 0,
                            onClick = onOpenSrsReview,
                            testTag = "quick_tool_srs_review",
                            modifier = Modifier.weight(1f)
                        )
                        QuickToolCard(
                            icon = Icons.Filled.Storage,
                            title = "إدارة التحميل",
                            subtitle = "حفص • ${reciters.size.toArabicDigits()} قراء",
                            onClick = onOpenStorageManager,
                            testTag = "quick_tool_storage_manager",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickToolCard(
                            icon = Icons.Filled.AutoStories,
                            title = "الأذكار وحصن المسلم",
                            subtitle = "صباح، مساء، نوم، أدعية",
                            onClick = onOpenAdhkar,
                            testTag = "quick_tool_adhkar",
                            modifier = Modifier.weight(1f)
                        )
                        QuickToolCard(
                            icon = Icons.Filled.Bookmark,
                            title = "الختمة والمفضلة",
                            subtitle = "حاسبة ورد يومي ومحفوظات",
                            onClick = onOpenKhatma,
                            testTag = "quick_tool_khatma",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    val khatmaSummary = remember(khatmaPlan) {
                        KhatmaPlannerCalculator.computeSummary(khatmaPlan)
                    }
                    KhatmaQuickEntryBanner(
                        plan = khatmaPlan,
                        summary = khatmaSummary,
                        onClick = onOpenKhatmaPlanner
                    )
                }
            }

            // Reciter Selector & Al-Afasy Offline Library Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showReciterDialog = true }
                        .testTag("reciter_selector_card"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "القارئ المختار للتلاوة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = currentReciter.arabicName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                text = "تغيير القارئ",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (currentReciter.id == ALAFASY_RECITER_ID && !alafasyLibraryState.isComplete) {
                            val progress = (alafasyLibraryState.downloadedAyahs.toFloat() /
                                alafasyLibraryState.totalAyahs.coerceAtLeast(1)).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when {
                                        alafasyLibraryState.isPaused ->
                                            "تم إيقاف التحميل مؤقتاً (${alafasyLibraryState.downloadedSurahs.toArabicDigits()}/${alafasyLibraryState.totalSurahs.toArabicDigits()} سورة)"
                                        alafasyLibraryState.waitingForNetwork ->
                                            "بانتظار الإنترنت لإتمام تحميل العفاسي كاملاً (${alafasyLibraryState.downloadedSurahs.toArabicDigits()}/${alafasyLibraryState.totalSurahs.toArabicDigits()} سورة)"
                                        else ->
                                            "جاري تجهيز مصحف العفاسي كاملاً (${alafasyLibraryState.downloadedSurahs.toArabicDigits()}/${alafasyLibraryState.totalSurahs.toArabicDigits()} سورة)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                if (alafasyLibraryState.isSyncing) {
                                    TextButton(
                                        onClick = {
                                            onPauseAlafasySync()
                                            onShowMessage("تم إيقاف تحميل العفاسي مؤقتاً")
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("quran_pause_alafasy_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Pause,
                                            contentDescription = "إيقاف التحميل",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("إيقاف التحميل", style = MaterialTheme.typography.labelSmall)
                                    }
                                } else {
                                    TextButton(
                                        onClick = {
                                            onRetryAlafasySync()
                                            onShowMessage("تم استئناف تحميل العفاسي")
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("quran_resume_alafasy_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "استئناف التحميل",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("استئناف التحميل", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        } else if (currentReciter.id == ALAFASY_RECITER_ID && alafasyLibraryState.isComplete) {
                            Text(
                                text = "تلاوة الشيخ مشاري العفاسي الكاملة جاهزة للاستماع (١١٤ سورة)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (bookmarks.isNotEmpty()) {
                item {
                    BookmarksStrip(
                        bookmarks = bookmarks,
                        onOpenBookmark = onOpenBookmark
                    )
                }
            }

            // Quick-access revered Surahs strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "وصول سريع للسور المباركة",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FEATURED_SURAH_SHORTCUTS.forEach { (surahNum, label) ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenSurah(surahNum, 1) }
                                    .testTag("featured_surah_$surahNum"),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "فهرس السور (${quranState.surahs.size.toArabicDigits()} سورة)",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    OutlinedTextField(
                        value = quranState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = "ابحث عن السورة أو أي آية بالكلمات...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (quranState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = "مسح البحث"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("surah_search_input")
                    )
                }
            }

            // Ayah word search results across the entire Quran (Offline)
            if (quranState.isSearchingAyahs) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("جاري البحث في آيات القرآن الكريم...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else if (quranState.ayahSearchResults.isNotEmpty()) {
                item {
                    Text(
                        text = "نتائج الآيات (${quranState.ayahSearchResults.size.toArabicDigits()}):",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(
                    quranState.ayahSearchResults,
                    key = { "ayah_hit_${it.globalNumber}" }
                ) { hit ->
                    AyahWordSearchResultCard(
                        hit = hit,
                        onClick = { onOpenSurah(hit.surahNumber, hit.ayahNumber) }
                    )
                }
            }

            when {
                quranState.isLoadingList -> {
                    item {
                        SurahListSkeleton(count = 6)
                    }
                }

                quranState.listError != null -> {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = quranState.listError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(onClick = onRetrySurahList) {
                                    Text(stringResource(R.string.retry_action))
                                }
                            }
                        }
                    }
                }

                filteredSurahs.isEmpty() && quranState.ayahSearchResults.isEmpty() -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "لم يتم العثور على سورة أو آية مطابقة للبحث",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                filteredSurahs.isNotEmpty() -> {
                    if (quranState.ayahSearchResults.isNotEmpty()) {
                        item {
                            Text(
                                text = "السور المطابقة:",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    items(filteredSurahs, key = { it.number }) { surah ->
                        SurahDirectoryCard(
                            surah = surah,
                            onClick = { onOpenSurah(surah.number, null) }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showReciterDialog) {
        AlertDialog(
            onDismissRequest = { showReciterDialog = false },
            title = {
                Column {
                    Text("اختر القارئ", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = HAFS_RIWAYAH_LABEL,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    reciters.forEach { reciter ->
                        val isSelected = reciter.id == selectedReciterId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectReciter(reciter.id)
                                    showReciterDialog = false
                                    onShowMessage("تم اختيار القارئ ${reciter.arabicName}")
                                },
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = reciter.arabicName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (reciter.id == ALAFASY_RECITER_ID) {
                                            "تلاوة كاملة جاهزة (${alafasyLibraryState.downloadedSurahs.toArabicDigits()}/${alafasyLibraryState.totalSurahs.toArabicDigits()} سورة)"
                                        } else {
                                            "يُحفظ تلقائياً على جهازك بعد أول استماع"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReciterDialog = false }) {
                    Text("إغلاق")
                }
            }
        )
    }
}

@Composable
private fun AyahWordSearchResultCard(
    hit: AyahSearchResult,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("ayah_search_hit_${hit.globalNumber}"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${hit.surahName} • آية ${hit.ayahNumber.toArabicDigits()}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "انتقال للآية",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${hit.uthmaniText} ${formatAyahOrnament(hit.ayahNumber)}",
                style = QuranVerseTextStyle.copy(fontSize = 20.sp, lineHeight = 38.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SurahDirectoryCard(
    surah: SurahSummary,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("surah_card_${surah.number}"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .rotate(45f)
                            .background(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                RoundedCornerShape(6.dp)
                            )
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary,
                                RoundedCornerShape(6.dp)
                            )
                    )
                    Text(
                        text = surah.number.toArabicDigits(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = surah.name,
                        style = SurahNameTextStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${surah.revelationTypeArabic} • ${surah.numberOfAyahs.toArabicDigits()} آية",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Icon(
                imageVector = Icons.Filled.PlayCircle,
                contentDescription = "فتح السورة",
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun QuickToolCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    highlightBadge: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (highlightBadge) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (highlightBadge) 1.2.dp else 0.8.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = if (highlightBadge) 0.7f else 0.28f)
        ),
        modifier = modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        RoundedCornerShape(11.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (highlightBadge) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

