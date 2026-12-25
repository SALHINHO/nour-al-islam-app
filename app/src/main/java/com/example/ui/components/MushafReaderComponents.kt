package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AlafasyOfflineLibraryState
import com.example.audio.AudioPlayerState
import com.example.data.local.QuranLineSpacing
import com.example.data.model.ALAFASY_RECITER_ID
import com.example.data.model.AyahDisplayItem
import com.example.data.model.BookmarkedAyah
import com.example.data.model.LastReadProgress
import com.example.data.model.ReciterOption
import com.example.data.model.SurahContent
import com.example.data.model.SurahDownloadStatus
import com.example.data.model.SurahSummary
import com.example.data.model.formatAyahOrnament
import com.example.data.model.normalizeArabicForSearch
import com.example.data.model.toArabicDigits
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MushafDayAccent
import com.example.ui.theme.MushafDayBackdrop
import com.example.ui.theme.MushafDayGold
import com.example.ui.theme.MushafDayPagePaper
import com.example.ui.theme.MushafDaySecondaryText
import com.example.ui.theme.MushafDayText
import com.example.ui.theme.MushafDayTopBar
import com.example.ui.theme.MushafNightBackdrop
import com.example.ui.theme.MushafNightGold
import com.example.ui.theme.MushafNightInnerBorder
import com.example.ui.theme.MushafNightPagePaper
import com.example.ui.theme.MushafNightSecondaryText
import com.example.ui.theme.MushafNightText
import com.example.ui.theme.MushafNightTopBar
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.QuranVerseTextStyle
import com.example.ui.theme.SurahNameTextStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val AYAH_TAG = "AYAH"

private data class MushafPageGroup(
    val pageNumber: Int,
    val juzNumber: Int,
    val ayahs: List<AyahDisplayItem>
)

private data class ReadingSanctuaryPalette(
    val backdrop: Color,
    val pagePaper: Color,
    val topBar: Color,
    val verseText: Color,
    val secondaryText: Color,
    val accent: Color,
    val gold: Color,
    val innerBorder: Color,
    val outerBorder: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahReaderView(
    surah: SurahContent?,
    allSurahs: List<SurahSummary>,
    inSurahSearchQuery: String,
    currentReciter: ReciterOption,
    downloadStatus: SurahDownloadStatus,
    alafasyLibraryState: AlafasyOfflineLibraryState,
    isMushafMode: Boolean,
    autoNextSurah: Boolean,
    lineSpacing: QuranLineSpacing,
    isReadingNightMode: Boolean,
    isPagePinned: Boolean,
    isLoading: Boolean,
    error: String?,
    scrollTargetAyah: Int?,
    bookmarks: List<BookmarkedAyah>,
    lastRead: LastReadProgress?,
    audioState: AudioPlayerState,
    onToggleMushafMode: () -> Unit,
    onCycleLineSpacing: () -> Unit,
    onToggleReadingNightMode: () -> Unit,
    onSetPagePinned: (Boolean) -> Unit,
    onBack: () -> Unit,
    onInSurahSearchChange: (String) -> Unit,
    onOpenReciterPicker: () -> Unit,
    onDownloadOffline: () -> Unit,
    onPauseDownload: () -> Unit,
    onPauseAlafasySync: () -> Unit,
    onResumeAlafasySync: () -> Unit,
    onAdvanceToNextSurah: () -> Unit,
    onRetry: () -> Unit,
    onClearScrollTarget: () -> Unit,
    onToggleBookmark: (Int, String, AyahDisplayItem) -> Unit,
    onMarkLastRead: (Int, String, AyahDisplayItem) -> Unit,
    onPlayAyah: (SurahContent, AyahDisplayItem) -> Unit,
    onOpenTafsir: (Int, Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()

    // Keep screen awake during pinned distraction-free recitation
    DisposableEffect(isPagePinned) {
        val previousKeepScreenOn = view.keepScreenOn
        if (isPagePinned) {
            view.keepScreenOn = true
        }
        onDispose {
            view.keepScreenOn = previousKeepScreenOn
        }
    }

    // Pressing system Back while pinned unpins first instead of abruptly exiting
    BackHandler(enabled = isPagePinned) {
        onSetPagePinned(false)
        onShowMessage("تم فك تثبيت الصفحة")
    }

    // Smooth dedicated Reading Night/Day sanctuary palette
    val backdropColor by animateColorAsState(
        targetValue = if (isReadingNightMode) MushafNightBackdrop else MushafDayBackdrop,
        label = "mushafBackdrop"
    )
    val pagePaperColor by animateColorAsState(
        targetValue = if (isReadingNightMode) MushafNightPagePaper else MushafDayPagePaper,
        label = "mushafPaper"
    )
    val topBarColor by animateColorAsState(
        targetValue = if (isReadingNightMode) MushafNightTopBar else MushafDayTopBar,
        label = "mushafTopBar"
    )
    val verseTextColor by animateColorAsState(
        targetValue = if (isReadingNightMode) MushafNightText else MushafDayText,
        label = "mushafText"
    )
    val secondaryTextColor by animateColorAsState(
        targetValue = if (isReadingNightMode) MushafNightSecondaryText else MushafDaySecondaryText,
        label = "mushafSecondaryText"
    )
    val accentColor by animateColorAsState(
        targetValue = if (isReadingNightMode) MushafNightGold else MushafDayAccent,
        label = "mushafAccent"
    )
    val goldColor by animateColorAsState(
        targetValue = if (isReadingNightMode) MushafNightGold else MushafDayGold,
        label = "mushafGold"
    )
    val innerBorderColor by animateColorAsState(
        targetValue = if (isReadingNightMode) MushafNightInnerBorder else MushafDayAccent.copy(alpha = 0.25f),
        label = "mushafInnerBorder"
    )

    val palette = ReadingSanctuaryPalette(
        backdrop = backdropColor,
        pagePaper = pagePaperColor,
        topBar = topBarColor,
        verseText = verseTextColor,
        secondaryText = secondaryTextColor,
        accent = accentColor,
        gold = goldColor,
        innerBorder = innerBorderColor,
        outerBorder = goldColor.copy(alpha = if (isReadingNightMode) 0.45f else 0.72f)
    )

    val animatedFontSize by animateFloatAsState(
        targetValue = lineSpacing.fontSizeSp,
        label = "quranFontSize"
    )
    val animatedLineHeight by animateFloatAsState(
        targetValue = lineSpacing.lineHeightSp,
        label = "quranLineHeight"
    )

    var showInSurahSearchBar by remember(surah?.summary?.number) {
        mutableStateOf(inSurahSearchQuery.isNotBlank())
    }
    val inSurahSearchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(showInSurahSearchBar) {
        if (showInSurahSearchBar) {
            runCatching { inSurahSearchFocusRequester.requestFocus() }
        }
    }
    var inspectedAyah by remember(surah?.summary?.number) {
        mutableStateOf<AyahDisplayItem?>(null)
    }
    var userScrolledInSurah by remember(surah?.summary?.number) { mutableStateOf(false) }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            userScrolledInSurah = true
        }
    }

    val displayedAyahs = remember(surah, inSurahSearchQuery) {
        val all = surah?.ayahs.orEmpty()
        val clean = normalizeArabicForSearch(inSurahSearchQuery)
        if (clean.isBlank()) all
        else {
            val tokens = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
            all.filter { ayah ->
                val norm = normalizeArabicForSearch(ayah.uthmaniText)
                tokens.all { norm.contains(it) } || ayah.numberInSurah.toString() == clean
            }
        }
    }

    val mushafPages = remember(displayedAyahs) {
        displayedAyahs
            .groupBy { it.page }
            .entries
            .sortedBy { it.key }
            .map { (pageNum, pageAyahs) ->
                MushafPageGroup(
                    pageNumber = pageNum,
                    juzNumber = pageAyahs.firstOrNull()?.juz ?: 1,
                    ayahs = pageAyahs
                )
            }
    }

    val initialPagerIndex = remember(surah?.summary?.number, scrollTargetAyah, mushafPages.size) {
        if (scrollTargetAyah != null && mushafPages.isNotEmpty()) {
            mushafPages.indexOfFirst { group ->
                group.ayahs.any { it.numberInSurah == scrollTargetAyah }
            }.coerceAtLeast(0)
        } else {
            0
        }
    }

    val pagerState = rememberPagerState(
        initialPage = initialPagerIndex,
        pageCount = { mushafPages.size.coerceAtLeast(1) }
    )

    val usePagedMushafView = isMushafMode && inSurahSearchQuery.isBlank() && mushafPages.isNotEmpty()
    val currentVisiblePageGroup = mushafPages.getOrNull(pagerState.currentPage)
        ?: mushafPages.firstOrNull()

    // Scroll to target ayah cleanly when opening from bookmark, last read, or search
    LaunchedEffect(surah?.summary?.number, scrollTargetAyah, usePagedMushafView, mushafPages.size) {
        if (surah != null && scrollTargetAyah != null && inSurahSearchQuery.isBlank()) {
            if (usePagedMushafView) {
                val pageIdx = mushafPages.indexOfFirst { group ->
                    group.ayahs.any { it.numberInSurah == scrollTargetAyah }
                }
                if (pageIdx >= 0) {
                    if (pagerState.currentPage != pageIdx) {
                        pagerState.scrollToPage(pageIdx)
                    }
                    onClearScrollTarget()
                }
            } else {
                val ayahIdx = surah.ayahs.indexOfFirst { it.numberInSurah == scrollTargetAyah }
                if (ayahIdx >= 0) {
                    val headerOffset = if (showInSurahSearchBar) 2 else 1
                    listState.animateScrollToItem(ayahIdx + headerOffset)
                    onClearScrollTarget()
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.backdrop)
    ) {
        // Minimal Distraction-Free Banner when Page is Pinned
        AnimatedVisibility(
            visible = isPagePinned,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                color = palette.topBar,
                border = BorderStroke(0.6.dp, palette.gold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pinned_mode_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = palette.gold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val activePageNum = currentVisiblePageGroup?.pageNumber
                            ?: surah?.ayahs?.firstOrNull()?.page
                            ?: 1
                        Text(
                            text = "الصفحة مثبتة • ص ${activePageNum.toArabicDigits()} • وضع التركيز",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.verseText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            onSetPagePinned(false)
                            onShowMessage("تم فك تثبيت الصفحة")
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("unpin_page_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فك التثبيت", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Full Sanctuary Header & Reading Controls (collapses cleanly when pinned)
        AnimatedVisibility(
            visible = !isPagePinned,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                color = palette.topBar,
                tonalElevation = 2.dp,
                border = BorderStroke(0.6.dp, palette.gold.copy(alpha = 0.30f))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("surah_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back_action),
                                    tint = palette.accent
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = surah?.summary?.name ?: "جاري التحميل...",
                                    style = SurahNameTextStyle,
                                    color = palette.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (surah != null) {
                                    val displayJuz = currentVisiblePageGroup?.juzNumber
                                        ?: surah.ayahs.firstOrNull()?.juz ?: 1
                                    val displayPage = currentVisiblePageGroup?.pageNumber
                                        ?: surah.ayahs.firstOrNull()?.page ?: 1
                                    Text(
                                        text = "حفص • ${surah.summary.revelationTypeArabic} • ${surah.summary.numberOfAyahs.toArabicDigits()} آية • جزء ${displayJuz.toArabicDigits()} • ص ${displayPage.toArabicDigits()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val nextOpen = !showInSurahSearchBar
                                    showInSurahSearchBar = nextOpen
                                    if (!nextOpen && inSurahSearchQuery.isNotEmpty()) {
                                        onInSurahSearchChange("")
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("toggle_in_surah_search")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "بحث في السورة",
                                    tint = if (showInSurahSearchBar || inSurahSearchQuery.isNotBlank()) {
                                        palette.accent
                                    } else {
                                        palette.secondaryText
                                    }
                                )
                            }

                            IconButton(
                                onClick = {
                                    onToggleMushafMode()
                                    onShowMessage(
                                        if (!isMushafMode) "وضع المصحف المتصل"
                                        else "وضع الآيات المفصلة"
                                    )
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("toggle_mushaf_mode_button")
                            ) {
                                Icon(
                                    imageVector = if (isMushafMode) Icons.Filled.ViewAgenda else Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = if (isMushafMode) "عرض الآيات مفصلة" else "وضع المصحف المتصل",
                                    tint = palette.accent
                                )
                            }

                            if (surah != null && surah.ayahs.isNotEmpty()) {
                                FilledTonalButton(
                                    onClick = { onPlayAyah(surah, surah.ayahs.first()) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("play_surah_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "استماع للسورة",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تلاوة", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    // In-Surah Search Bar (works in BOTH continuous Mushaf mode and detailed cards mode)
                    AnimatedVisibility(
                        visible = showInSurahSearchBar && !isPagePinned && surah != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        if (surah != null) {
                            OutlinedTextField(
                                value = inSurahSearchQuery,
                                onValueChange = onInSurahSearchChange,
                                placeholder = {
                                    Text(
                                        text = "ابحث داخل ${surah.summary.name} بالكلمات أو رقم الآية...",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = palette.accent
                                    )
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            if (inSurahSearchQuery.isNotEmpty()) {
                                                onInSurahSearchChange("")
                                            } else {
                                                showInSurahSearchBar = false
                                            }
                                        },
                                        modifier = Modifier.testTag("close_in_surah_search")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Clear,
                                            contentDescription = if (inSurahSearchQuery.isNotEmpty()) "مسح البحث" else "إغلاق البحث"
                                        )
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .focusRequester(inSurahSearchFocusRequester)
                                    .testTag("in_surah_search_input")
                            )
                        }
                    }

                    // Integrated Reading Sanctuary Control Bar: Line Spacing | Dedicated Night Mode | Pin Page
                    if (surah != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    val next = lineSpacing.next()
                                    onCycleLineSpacing()
                                    onShowMessage("تباعد السطور: ${next.arabicLabel}")
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = palette.pagePaper,
                                border = BorderStroke(0.8.dp, palette.gold.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("line_spacing_toggle_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.UnfoldMore,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "تباعد: ${lineSpacing.arabicLabel}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.verseText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    val nextMode = !isReadingNightMode
                                    onToggleReadingNightMode()
                                    onShowMessage(
                                        if (nextMode) "تم تفعيل الوضع الليلي للقراءة"
                                        else "تم تفعيل الوضع النهاري للقراءة"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isReadingNightMode) {
                                    palette.gold.copy(alpha = 0.16f)
                                } else {
                                    palette.pagePaper
                                },
                                border = BorderStroke(
                                    width = if (isReadingNightMode) 1.dp else 0.8.dp,
                                    color = if (isReadingNightMode) palette.gold else palette.gold.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reading_night_mode_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isReadingNightMode) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isReadingNightMode) "ليلي" else "نهاري",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.verseText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    onSetPagePinned(true)
                                    onShowMessage("تم تثبيت الصفحة لمنع التشتت أثناء التلاوة")
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = palette.pagePaper,
                                border = BorderStroke(0.8.dp, palette.accent.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pin_page_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PushPin,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "تثبيت الصفحة",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.verseText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Compact Reciter & Offline Status Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onOpenReciterPicker,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RecordVoiceOver,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = palette.accent
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = currentReciter.arabicName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.verseText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            when (downloadStatus) {
                                is SurahDownloadStatus.Downloaded -> {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.accent.copy(alpha = 0.14f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = palette.accent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "محمّلة وجاهزة",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.accent
                                            )
                                        }
                                    }
                                }

                                is SurahDownloadStatus.Downloading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(15.dp),
                                            strokeWidth = 2.dp,
                                            color = palette.accent
                                        )
                                        Text(
                                            text = "${downloadStatus.completed.toArabicDigits()}/${downloadStatus.total.toArabicDigits()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.verseText
                                        )
                                        OutlinedButton(
                                            onClick = onPauseDownload,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("pause_surah_download_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Pause,
                                                contentDescription = "إيقاف التحميل",
                                                modifier = Modifier.size(15.dp),
                                                tint = palette.accent
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "إيقاف",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.verseText
                                            )
                                        }
                                    }
                                }

                                is SurahDownloadStatus.Paused -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${downloadStatus.completed.toArabicDigits()}/${downloadStatus.total.toArabicDigits()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.secondaryText
                                        )
                                        FilledTonalButton(
                                            onClick = onDownloadOffline,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("resume_surah_download_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "استئناف التحميل",
                                                modifier = Modifier.size(15.dp),
                                                tint = palette.accent
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "استئناف التحميل",
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                SurahDownloadStatus.NotDownloaded -> {
                                    if (currentReciter.id == ALAFASY_RECITER_ID && alafasyLibraryState.isSyncing) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(13.dp),
                                                strokeWidth = 2.dp,
                                                color = palette.accent
                                            )
                                            Text(
                                                text = "${alafasyLibraryState.downloadedSurahs.toArabicDigits()}/${alafasyLibraryState.totalSurahs.toArabicDigits()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.accent
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    onPauseAlafasySync()
                                                    onShowMessage("تم إيقاف تحميل العفاسي مؤقتاً")
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.testTag("pause_alafasy_sync_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Pause,
                                                    contentDescription = "إيقاف التحميل",
                                                    modifier = Modifier.size(15.dp),
                                                    tint = palette.accent
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "إيقاف",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = palette.verseText
                                                )
                                            }
                                        }
                                    } else if (currentReciter.id == ALAFASY_RECITER_ID && alafasyLibraryState.isPaused) {
                                        FilledTonalButton(
                                            onClick = {
                                                onResumeAlafasySync()
                                                onShowMessage("تم استئناف تحميل العفاسي")
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("resume_alafasy_sync_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "استئناف التحميل",
                                                modifier = Modifier.size(15.dp),
                                                tint = palette.accent
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "استئناف التحميل",
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = onDownloadOffline,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("download_surah_offline_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CloudDownload,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                                tint = palette.accent
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "تحميل السورة",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.verseText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.accent)
                }
            }

            error != null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onRetry) {
                            Text(stringResource(R.string.retry_action))
                        }
                    }
                }
            }

            surah != null -> {
                if (usePagedMushafView) {
                    // Page-by-Page Authentic Mushaf Reading Sanctuary
                    Column(modifier = Modifier.fillMaxSize()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            HorizontalPager(
                                state = pagerState,
                                userScrollEnabled = !isPagePinned,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("mushaf_horizontal_pager")
                            ) { pageIndex ->
                                val pageGroup = mushafPages[pageIndex]
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState()),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .widthIn(max = 720.dp)
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (pageIndex == 0) {
                                            SurahMushafTitleHeader(
                                                surah = surah,
                                                showBismillah = surah.summary.number != 1 && surah.summary.number != 9,
                                                isPagePinned = isPagePinned,
                                                palette = palette
                                            )
                                        }

                                        MushafPageCard(
                                            surah = surah,
                                            pageGroup = pageGroup,
                                            bookmarks = bookmarks,
                                            lastRead = lastRead,
                                            audioState = audioState,
                                            palette = palette,
                                            fontSizeSp = animatedFontSize,
                                            lineHeightSp = animatedLineHeight,
                                            letterSpacingSp = lineSpacing.letterSpacingSp,
                                            isPagePinned = isPagePinned,
                                            onAyahTapped = { ayah ->
                                                if (!isPagePinned) {
                                                    inspectedAyah = ayah
                                                }
                                            }
                                        )

                                        if (pageIndex == mushafPages.lastIndex && surah.summary.number < 114 && !isPagePinned) {
                                            val nextSurahName = allSurahs.find { it.number == surah.summary.number + 1 }?.name
                                                ?: "السورة التالية"
                                            AutoNextSurahFooterCard(
                                                currentSurahNumber = surah.summary.number,
                                                currentSurahName = surah.summary.name,
                                                nextSurahName = nextSurahName,
                                                autoNextSurahEnabled = autoNextSurah,
                                                hasScrolledToEnd = false,
                                                onAdvanceToNextSurah = onAdvanceToNextSurah
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(16.dp))
                                    }
                                }
                            }
                        }

                        // Subtle Page Turn Footer when multi-page & NOT pinned
                        AnimatedVisibility(
                            visible = !isPagePinned && mushafPages.size > 1,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Surface(
                                color = palette.topBar,
                                border = BorderStroke(0.5.dp, palette.gold.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = {
                                            val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                                            coroutineScope.launch { pagerState.animateScrollToPage(prev) }
                                        },
                                        enabled = pagerState.currentPage > 0,
                                        modifier = Modifier.testTag("prev_mushaf_page_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("الصفحة السابقة", style = MaterialTheme.typography.labelMedium)
                                    }

                                    Text(
                                        text = "صفحة ${(pagerState.currentPage + 1).toArabicDigits()} من ${mushafPages.size.toArabicDigits()}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accent,
                                        modifier = Modifier.testTag("mushaf_page_counter")
                                    )

                                    TextButton(
                                        onClick = {
                                            val next = (pagerState.currentPage + 1).coerceAtMost(mushafPages.lastIndex)
                                            coroutineScope.launch { pagerState.animateScrollToPage(next) }
                                        },
                                        enabled = pagerState.currentPage < mushafPages.lastIndex,
                                        modifier = Modifier.testTag("next_mushaf_page_button")
                                    ) {
                                        Text("الصفحة التالية", style = MaterialTheme.typography.labelMedium)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Detailed Cards Mode or In-Surah Search Results
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(key = "surah_plaque_${surah.summary.number}") {
                            SurahMushafTitleHeader(
                                surah = surah,
                                showBismillah = surah.summary.number != 1 &&
                                    surah.summary.number != 9 &&
                                    inSurahSearchQuery.isBlank(),
                                isPagePinned = isPagePinned,
                                palette = palette
                            )
                        }

                        if (displayedAyahs.isEmpty()) {
                            item(key = "empty_search_in_surah") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "لم يتم العثور على آية مطابقة داخل هذه السورة",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.secondaryText
                                    )
                                }
                            }
                        } else {
                            items(displayedAyahs, key = { it.globalNumber }) { ayah ->
                                val isBookmarked = bookmarks.any {
                                    it.surahNumber == surah.summary.number && it.ayahNumber == ayah.numberInSurah
                                }
                                val isLastReadHere = lastRead?.surahNumber == surah.summary.number &&
                                    lastRead.ayahNumber == ayah.numberInSurah
                                val isPlayingHere = audioState.isVisible &&
                                    audioState.surahNumber == surah.summary.number &&
                                    audioState.ayahNumber == ayah.numberInSurah

                                DetailedAyahCard(
                                    surah = surah,
                                    ayah = ayah,
                                    isBookmarked = isBookmarked,
                                    isLastReadHere = isLastReadHere,
                                    isPlayingHere = isPlayingHere,
                                    palette = palette,
                                    fontSizeSp = animatedFontSize,
                                    lineHeightSp = animatedLineHeight,
                                    letterSpacingSp = lineSpacing.letterSpacingSp,
                                    onPlay = { onPlayAyah(surah, ayah) },
                                    onToggleBookmark = {
                                        onToggleBookmark(surah.summary.number, surah.summary.name, ayah)
                                        onShowMessage(
                                            if (isBookmarked) "تمت إزالة الإشارة المرجعية"
                                            else "تم حفظ الآية في الإشارات المرجعية"
                                        )
                                    },
                                    onCopy = {
                                        val full = "${ayah.displayUthmaniText(surah.summary.number)} ${formatAyahOrnament(ayah.numberInSurah)}\n[${surah.summary.name}]"
                                        clipboard.setText(AnnotatedString(full))
                                        onShowMessage("تم نسخ الآية الكريمة")
                                    },
                                    onShare = {
                                        val full = "${ayah.displayUthmaniText(surah.summary.number)} ${formatAyahOrnament(ayah.numberInSurah)}\n[${surah.summary.name}]"
                                        shareArabicText(context, surah.summary.name, full)
                                    },
                                    onMarkLastRead = {
                                        onMarkLastRead(surah.summary.number, surah.summary.name, ayah)
                                        onShowMessage("تم حفظ موضع القراءة عند الآية ${ayah.numberInSurah.toArabicDigits()}")
                                    },
                                    onOpenTafsir = { onOpenTafsir(surah.summary.number, ayah.numberInSurah) }
                                )
                            }
                        }

                        if (surah.summary.number < 114 && inSurahSearchQuery.isBlank() && !isPagePinned) {
                            item(key = "end_of_surah_footer_${surah.summary.number}") {
                                val nextSurahName = allSurahs.find { it.number == surah.summary.number + 1 }?.name
                                    ?: "السورة التالية"
                                AutoNextSurahFooterCard(
                                    currentSurahNumber = surah.summary.number,
                                    currentSurahName = surah.summary.name,
                                    nextSurahName = nextSurahName,
                                    autoNextSurahEnabled = autoNextSurah,
                                    hasScrolledToEnd = userScrolledInSurah,
                                    onAdvanceToNextSurah = onAdvanceToNextSurah
                                )
                            }
                        }

                        item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    val selectedInspectAyah = inspectedAyah
    if (surah != null && selectedInspectAyah != null && !isPagePinned) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isBookmarked = bookmarks.any {
            it.surahNumber == surah.summary.number && it.ayahNumber == selectedInspectAyah.numberInSurah
        }
        ModalBottomSheet(
            onDismissRequest = { inspectedAyah = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AyahInspectBottomSheetContent(
                surah = surah,
                ayah = selectedInspectAyah,
                isBookmarked = isBookmarked,
                onPlay = {
                    onPlayAyah(surah, selectedInspectAyah)
                    inspectedAyah = null
                },
                onToggleBookmark = {
                    onToggleBookmark(surah.summary.number, surah.summary.name, selectedInspectAyah)
                    onShowMessage(
                        if (isBookmarked) "تمت إزالة الإشارة المرجعية"
                        else "تم حفظ الآية في الإشارات المرجعية"
                    )
                },
                onMarkLastRead = {
                    onMarkLastRead(surah.summary.number, surah.summary.name, selectedInspectAyah)
                    onShowMessage("تم حفظ موضع القراءة عند الآية ${selectedInspectAyah.numberInSurah.toArabicDigits()}")
                    inspectedAyah = null
                },
                onOpenTafsir = {
                    onOpenTafsir(surah.summary.number, selectedInspectAyah.numberInSurah)
                    inspectedAyah = null
                },
                onCopy = {
                    val full = "${selectedInspectAyah.displayUthmaniText(surah.summary.number)} ${formatAyahOrnament(selectedInspectAyah.numberInSurah)}\n[${surah.summary.name}]"
                    clipboard.setText(AnnotatedString(full))
                    onShowMessage("تم نسخ الآية الكريمة")
                    inspectedAyah = null
                },
                onShare = {
                    val full = "${selectedInspectAyah.displayUthmaniText(surah.summary.number)} ${formatAyahOrnament(selectedInspectAyah.numberInSurah)}\n[${surah.summary.name}]"
                    shareArabicText(context, surah.summary.name, full)
                    inspectedAyah = null
                }
            )
        }
    }
}

@Composable
private fun SurahMushafTitleHeader(
    surah: SurahContent,
    showBismillah: Boolean,
    isPagePinned: Boolean,
    palette: ReadingSanctuaryPalette
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = palette.pagePaper,
            border = BorderStroke(1.2.dp, palette.gold.copy(alpha = 0.72f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
                    .border(
                        width = 0.7.dp,
                        color = palette.innerBorder,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = surah.summary.revelationTypeArabic,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = surah.summary.name,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = AmiriFontFamily,
                                fontSize = 28.sp
                            ),
                            color = palette.accent,
                            textAlign = TextAlign.Center
                        )
                        if (!isPagePinned) {
                            Text(
                                text = "اضغط على أي آية للتلاوة أو التفسير",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryText
                            )
                        }
                    }
                    Text(
                        text = "${surah.summary.numberOfAyahs.toArabicDigits()} آية",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent
                    )
                }
            }
        }

        if (showBismillah) {
            Text(
                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                style = QuranVerseTextStyle.copy(
                    fontFamily = AmiriQuranFontFamily,
                    fontSize = 28.sp,
                    lineHeight = 52.sp
                ),
                color = palette.accent,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun MushafPageCard(
    surah: SurahContent,
    pageGroup: MushafPageGroup,
    bookmarks: List<BookmarkedAyah>,
    lastRead: LastReadProgress?,
    audioState: AudioPlayerState,
    palette: ReadingSanctuaryPalette,
    fontSizeSp: Float,
    lineHeightSp: Float,
    letterSpacingSp: Float,
    isPagePinned: Boolean,
    onAyahTapped: (AyahDisplayItem) -> Unit
) {
    val playingHighlightColor = palette.accent.copy(alpha = 0.22f)
    val lastReadHighlightColor = palette.gold.copy(alpha = 0.14f)

    val annotatedPage = remember(
        pageGroup,
        bookmarks,
        lastRead,
        audioState.isVisible,
        audioState.surahNumber,
        audioState.ayahNumber,
        palette.gold,
        palette.accent
    ) {
        buildAnnotatedString {
            pageGroup.ayahs.forEachIndexed { idx, ayah ->
                val isPlayingHere = audioState.isVisible &&
                    audioState.surahNumber == surah.summary.number &&
                    audioState.ayahNumber == ayah.numberInSurah
                val isBookmarked = bookmarks.any {
                    it.surahNumber == surah.summary.number && it.ayahNumber == ayah.numberInSurah
                }
                val isLastReadHere = lastRead?.surahNumber == surah.summary.number &&
                    lastRead.ayahNumber == ayah.numberInSurah

                pushStringAnnotation(tag = AYAH_TAG, annotation = ayah.numberInSurah.toString())

                val verseText = ayah.displayUthmaniText(surah.summary.number)
                val highlightBg = when {
                    isPlayingHere -> playingHighlightColor
                    isLastReadHere -> lastReadHighlightColor
                    else -> null
                }

                if (highlightBg != null) {
                    withStyle(SpanStyle(background = highlightBg)) {
                        append(verseText)
                    }
                } else {
                    append(verseText)
                }

                append("  ")
                withStyle(
                    SpanStyle(
                        color = if (isBookmarked || isPlayingHere) palette.gold else palette.accent
                    )
                ) {
                    append(formatAyahOrnament(ayah.numberInSurah))
                }
                pop()

                if (idx < pageGroup.ayahs.lastIndex) {
                    append("   ")
                }
            }
        }
    }

    var textLayoutResult by remember(annotatedPage) { mutableStateOf<TextLayoutResult?>(null) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mushaf_page_card_${pageGroup.pageNumber}"),
        shape = RoundedCornerShape(20.dp),
        color = palette.pagePaper,
        tonalElevation = 2.dp,
        border = BorderStroke(1.3.dp, palette.outerBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp)
                .border(0.75.dp, palette.innerBorder, RoundedCornerShape(15.dp))
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            // Mushaf Running Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الجزء ${pageGroup.juzNumber.toArabicDigits()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent
                )
                Text(
                    text = surah.summary.name,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = AmiriFontFamily),
                    color = palette.secondaryText
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = palette.gold.copy(alpha = 0.35f)
            )

            // Continuous Flowing RTL Quranic Text with Generous Line Spacing
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                val baseInteractionModifier = if (isPagePinned) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .pointerInput(pageGroup, annotatedPage) {
                            detectTapGestures { offset ->
                                val layout = textLayoutResult ?: return@detectTapGestures
                                val charOffset = layout.getOffsetForPosition(offset)
                                val hit = annotatedPage
                                    .getStringAnnotations(AYAH_TAG, charOffset, charOffset)
                                    .firstOrNull()
                                    ?: annotatedPage
                                        .getStringAnnotations(
                                            AYAH_TAG,
                                            (charOffset - 1).coerceAtLeast(0),
                                            charOffset
                                        )
                                        .firstOrNull()
                                val ayahNum = hit?.item?.toIntOrNull()
                                val tapped = pageGroup.ayahs.find { it.numberInSurah == ayahNum }
                                    ?: pageGroup.ayahs.firstOrNull()
                                if (tapped != null) {
                                    onAyahTapped(tapped)
                                }
                            }
                        }
                }

                Text(
                    text = annotatedPage,
                    style = QuranVerseTextStyle.copy(
                        fontFamily = AmiriQuranFontFamily,
                        fontSize = fontSizeSp.sp,
                        lineHeight = lineHeightSp.sp,
                        letterSpacing = letterSpacingSp.sp,
                        textAlign = TextAlign.Justify
                    ),
                    color = palette.verseText,
                    onTextLayout = { textLayoutResult = it },
                    modifier = baseInteractionModifier.testTag("mushaf_page_text_${pageGroup.pageNumber}")
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 14.dp, bottom = 10.dp),
                color = palette.gold.copy(alpha = 0.30f)
            )

            // Mushaf Page Footer Medallion
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.topBar,
                    border = BorderStroke(0.8.dp, palette.gold.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = pageGroup.pageNumber.toArabicDigits(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyahInspectBottomSheetContent(
    surah: SurahContent,
    ayah: AyahDisplayItem,
    isBookmarked: Boolean,
    onPlay: () -> Unit,
    onToggleBookmark: () -> Unit,
    onMarkLastRead: () -> Unit,
    onOpenTafsir: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${surah.summary.name} • الآية ${ayah.numberInSurah.toArabicDigits()}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "جزء ${ayah.juz.toArabicDigits()} • ص ${ayah.page.toArabicDigits()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
            border = BorderStroke(0.8.dp, MetallicGold.copy(alpha = 0.5f))
        ) {
            Text(
                text = "${ayah.displayUthmaniText(surah.summary.number)} ${formatAyahOrnament(ayah.numberInSurah)}",
                style = QuranVerseTextStyle.copy(
                    fontFamily = AmiriQuranFontFamily,
                    fontSize = 22.sp,
                    lineHeight = 46.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            )
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(onClick = onPlay) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("تلاوة من هنا")
            }

            OutlinedButton(onClick = onMarkLastRead) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("توقف هنا")
            }

            OutlinedButton(onClick = onToggleBookmark) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isBookmarked) "إزالة الإشارة" else "إشارة مرجعية")
            }

            OutlinedButton(onClick = onCopy) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.copy_action))
            }

            OutlinedButton(onClick = onShare) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.share_action))
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "التفسير الميسر",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(onClick = onOpenTafsir) {
                Icon(Icons.Filled.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("فتح في التفسير")
            }
        }

        Text(
            text = ayah.tafsirText,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 24.dp)
        )
    }
}

@Composable
private fun DetailedAyahCard(
    surah: SurahContent,
    ayah: AyahDisplayItem,
    isBookmarked: Boolean,
    isLastReadHere: Boolean,
    isPlayingHere: Boolean,
    palette: ReadingSanctuaryPalette,
    fontSizeSp: Float,
    lineHeightSp: Float,
    letterSpacingSp: Float,
    onPlay: () -> Unit,
    onToggleBookmark: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onMarkLastRead: () -> Unit,
    onOpenTafsir: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (isPlayingHere || isBookmarked) 1.5.dp else 0.8.dp,
            color = if (isPlayingHere || isBookmarked) palette.gold else palette.innerBorder
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isPlayingHere) {
                palette.accent.copy(alpha = 0.14f)
            } else {
                palette.pagePaper
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.topBar
                ) {
                    Text(
                        text = "آية ${ayah.numberInSurah.toArabicDigits()} • جزء ${ayah.juz.toArabicDigits()} • ص ${ayah.page.toArabicDigits()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (isLastReadHere) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "آخر قراءة",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val verseAnnotated = buildAnnotatedString {
                append(ayah.displayUthmaniText(surah.summary.number))
                append(" ")
                withStyle(SpanStyle(color = palette.accent)) {
                    append(formatAyahOrnament(ayah.numberInSurah))
                }
            }

            Text(
                text = verseAnnotated,
                style = QuranVerseTextStyle.copy(
                    fontFamily = AmiriQuranFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = lineHeightSp.sp,
                    letterSpacing = letterSpacingSp.sp
                ),
                color = palette.verseText,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onPlay, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "استماع للآية",
                            tint = palette.accent
                        )
                    }

                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("bookmark_ayah_${ayah.numberInSurah}")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "إشارة مرجعية",
                            tint = if (isBookmarked) palette.gold else palette.secondaryText
                        )
                    }

                    IconButton(onClick = onCopy, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.copy_action),
                            tint = palette.secondaryText
                        )
                    }

                    IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.share_action),
                            tint = palette.secondaryText
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onMarkLastRead) {
                        Text("توقف هنا", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                    }

                    TextButton(onClick = onOpenTafsir) {
                        Icon(
                            imageVector = Icons.Filled.AutoStories,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("التفسير", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                    }
                }
            }
        }
    }
}

@Composable
fun AutoNextSurahFooterCard(
    currentSurahNumber: Int,
    currentSurahName: String,
    nextSurahName: String,
    autoNextSurahEnabled: Boolean,
    hasScrolledToEnd: Boolean,
    onAdvanceToNextSurah: () -> Unit
) {
    var cancelled by remember(currentSurahNumber) { mutableStateOf(false) }
    var progress by remember(currentSurahNumber) { mutableFloatStateOf(0f) }

    val isCountingDown = autoNextSurahEnabled && hasScrolledToEnd && !cancelled

    LaunchedEffect(currentSurahNumber, isCountingDown) {
        if (!isCountingDown) {
            progress = 0f
            return@LaunchedEffect
        }
        val totalSteps = 25
        for (step in 1..totalSteps) {
            delay(100L)
            progress = step / totalSteps.toFloat()
        }
        onAdvanceToNextSurah()
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auto_next_surah_card"),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.AutoMode,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "تمت قراءة $currentSurahName",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (isCountingDown) {
                Text(
                    text = "جاري الانتقال التلقائي إلى $nextSurahName...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Text(
                    text = "السورة التالية: $nextSurahName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onAdvanceToNextSurah,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("next_surah_button")
                ) {
                    Text("الانتقال إلى $nextSurahName")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (isCountingDown) {
                    OutlinedButton(
                        onClick = { cancelled = true },
                        modifier = Modifier.testTag("cancel_auto_next_button")
                    ) {
                        Text("إلغاء")
                    }
                }
            }
        }
    }
}
