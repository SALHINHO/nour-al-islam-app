package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AudioPlayerState
import com.example.data.local.db.KidsBadge
import com.example.data.local.db.KidsHifzStatsEntity
import com.example.data.local.db.NoorLocalRepository
import com.example.data.model.KidsHideLevel
import com.example.data.model.KidsRepeatOption
import com.example.data.model.KidsSegmentMode
import com.example.data.model.LastKidsProgress
import com.example.data.model.ReciterOption
import com.example.data.model.SurahContent
import com.example.data.model.formatAyahOrnament
import com.example.data.model.toArabicDigits
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.QuranVerseTextStyle

private val KIDS_RECOMMENDED_SURAHS = listOf(
    1 to "الفاتحة",
    114 to "الناس",
    113 to "الفلق",
    112 to "الإخلاص",
    111 to "المسد",
    110 to "النصر",
    109 to "الكافرون",
    108 to "الكوثر",
    103 to "العصر",
    102 to "التكاثر",
    97 to "القدر"
)

private val KIDS_SIMPLE_TAFSIR = mapOf(
    "1:1" to "نبدأ كل عمل جميل بذكر الله الرحيم الذي يحبنا ويرزقنا.",
    "1:2" to "نشكر الله تعالى دائماً لأنه رب العالمين وخالق كل شيء.",
    "1:3" to "الله رحيم جداً بعباده ويعطف على الصغير والكبير.",
    "1:4" to "الله هو الملك العادل في يوم القيامة، يحاسب كل إنسان على عمله.",
    "1:5" to "نعبد الله وحده ونطلب منه المساعدة في كل أمورنا.",
    "1:6" to "ندعو الله أن يهدينا دائماً لطريق الخير والصواب.",
    "112:1" to "الله واحد أحد لا شريك له أبداً.",
    "112:2" to "الله قوي غني نحتاج إليه في كل وقت وهو لا يحتاج لأحد.",
    "112:3" to "الله ليس له أولاد ولا أب ولا أم، سبحانه وتعالى.",
    "112:4" to "لا يوجد أحد في الكون يشبه الله أبداً.",
    "113:1" to "أستعيذ وأحتمي بالله رب الصباح الجميل.",
    "114:1" to "أحتمي بالله رب جميع الناس الذي يحفظني من كل شر.",
    "103:1" to "يقسم الله بالوقت لأن وقتنا ثمين ويجب أن نستغله في الخير.",
    "108:1" to "أعطى الله نبيه محمداً ﷺ خيراً كثيراً ونهر الكوثر في الجنة."
)

fun buildKidsFriendlyTafsir(surahNumber: Int, ayahNumber: Int, fallbackTafsir: String): String {
    KIDS_SIMPLE_TAFSIR["$surahNumber:$ayahNumber"]?.let { return it }
    val clean = fallbackTafsir.trim()
    if (clean.isBlank()) return "آية كريمة تذكرنا بعظمة الله ورحمته بنا."
    val firstSentence = clean.split(".", "؛", "\n").firstOrNull()?.trim().orEmpty()
    return if (firstSentence.length in 10..130) {
        "ببساطة: $firstSentence."
    } else {
        "ببساطة: ${clean.take(120)}..."
    }
}

fun splitAyahIntoShortChunks(words: List<String>, maxWordsPerChunk: Int = 3): List<List<String>> {
    if (words.isEmpty()) return emptyList()
    return words.chunked(maxWordsPerChunk.coerceAtLeast(2))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KidsHifzScreen(
    surahContent: SurahContent?,
    calmReciters: List<ReciterOption>,
    selectedReciterId: String,
    kidsStats: KidsHifzStatsEntity,
    earnedStarAyahKeys: Set<String> = emptySet(),
    lastKidsProgress: LastKidsProgress?,
    audioState: AudioPlayerState,
    hifzGuideDismissed: Boolean = true,
    onDismissGuideForever: () -> Unit = {},
    onBack: () -> Unit,
    onSelectSurah: (Int, Int) -> Unit,
    onSelectReciter: (String) -> Unit,
    onPlayAyahRepeated: (SurahContent, Int, Int) -> Unit,
    onRecordPracticeSession: (Int, Int, Int) -> Unit,
    onSaveLastKidsPosition: (Int, String, Int, Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onBack() }

    var showGuideDialog by remember(hifzGuideDismissed) { mutableStateOf(!hifzGuideDismissed) }

    val badges: List<KidsBadge> = remember(kidsStats) {
        NoorLocalRepository.computeBadges(
            streakDays = kidsStats.streakDays,
            totalStars = kidsStats.totalStars,
            totalReps = kidsStats.totalRepetitionsCompleted
        )
    }

    var currentAyahIndex by remember(surahContent?.summary?.number) {
        val targetAyah = if (surahContent != null && lastKidsProgress?.surahNumber == surahContent.summary.number) {
            surahContent.ayahs.indexOfFirst { it.numberInSurah == lastKidsProgress.ayahNumber }.coerceAtLeast(0)
        } else 0
        mutableIntStateOf(targetAyah)
    }
    var segmentMode by remember { mutableStateOf(KidsSegmentMode.FULL_AYAH) }
    var currentChunkIndex by remember(surahContent?.summary?.number, currentAyahIndex) {
        mutableIntStateOf(0)
    }
    var repeatOption by remember { mutableStateOf(KidsRepeatOption.THREE) }
    var hideLevel by remember { mutableStateOf(KidsHideLevel.NONE) }
    var temporarilyRevealed by remember(surahContent?.summary?.number, currentAyahIndex, currentChunkIndex, hideLevel) {
        mutableStateOf(false)
    }
    var justClaimedAyahKeys by remember { mutableStateOf(emptySet<String>()) }

    val currentAyah = surahContent?.ayahs?.getOrNull(currentAyahIndex)
    val currentAyahKey = if (surahContent != null && currentAyah != null) {
        "${surahContent.summary.number}:${currentAyah.numberInSurah}"
    } else ""
    val alreadyEarnedStar = currentAyahKey.isNotEmpty() &&
        (currentAyahKey in earnedStarAyahKeys || currentAyahKey in justClaimedAyahKeys)
    val allWords = remember(currentAyah, surahContent?.summary?.number) {
        if (currentAyah == null || surahContent == null) emptyList()
        else currentAyah.displayUthmaniText(surahContent.summary.number)
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
    }
    val chunks = remember(allWords) { splitAyahIntoShortChunks(allWords, maxWordsPerChunk = 3) }
    val activeWords = remember(segmentMode, allWords, chunks, currentChunkIndex) {
        if (segmentMode == KidsSegmentMode.SHORT_CHUNK && chunks.isNotEmpty()) {
            chunks[currentChunkIndex.coerceIn(0, chunks.lastIndex)]
        } else {
            allWords
        }
    }

    LaunchedEffect(surahContent?.summary?.number, currentAyah?.numberInSurah, currentChunkIndex) {
        if (surahContent != null && currentAyah != null) {
            onSaveLastKidsPosition(
                surahContent.summary.number,
                surahContent.summary.name,
                currentAyah.numberInSurah,
                currentChunkIndex
            )
        }
    }

    // Proportional word highlighting synced with MediaPlayer position
    val isCurrentAyahPlaying = audioState.isVisible &&
        surahContent != null &&
        currentAyah != null &&
        audioState.surahNumber == surahContent.summary.number &&
        audioState.ayahNumber == currentAyah.numberInSurah &&
        audioState.durationMs > 0

    val highlightedWordIndex = remember(isCurrentAyahPlaying, audioState.currentPositionMs, audioState.durationMs, allWords.size) {
        if (!isCurrentAyahPlaying || allWords.isEmpty()) -1
        else {
            val fraction = (audioState.currentPositionMs.toFloat() / audioState.durationMs.coerceAtLeast(1)).coerceIn(0f, 0.999f)
            (fraction * allWords.size).toInt().coerceIn(0, allWords.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("kids_hifz_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back_action),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    imageVector = Icons.Filled.AutoStories,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مسار الحفظ",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "خطوات منهجية، استماع وتكرار، وتثبيت متقن",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showGuideDialog = true },
                    modifier = Modifier.testTag("hifz_guide_open_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = "طريقة الحفظ المثلى",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Streak, Stars & Badges Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        KidsStatPill(
                            icon = Icons.Filled.LocalFireDepartment,
                            value = "${kidsStats.streakDays.toArabicDigits()} يوم",
                            label = "أيام متتالية"
                        )
                        KidsStatPill(
                            icon = Icons.Filled.Star,
                            value = kidsStats.totalStars.toArabicDigits(),
                            label = "نجوم الحفظ"
                        )
                        KidsStatPill(
                            icon = Icons.Filled.EmojiEvents,
                            value = "${badges.count { it.unlocked }.toArabicDigits()}/${badges.size.toArabicDigits()}",
                            label = "الشارات"
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        badges.forEach { badge ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (badge.unlocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (badge.unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Text(
                                    text = if (badge.unlocked) "★ ${badge.title}" else "○ ${badge.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (badge.unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Short Surah Picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "اختر السورة للحفظ",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KIDS_RECOMMENDED_SURAHS.forEach { (num, label) ->
                        val selected = surahContent?.summary?.number == num
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectSurah(num, 1) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("kids_surah_chip_$num")
                        )
                    }
                }
            }

            // Calm Reciter Picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "قارئ هادئ ومناسب للحفظ",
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
                    calmReciters.forEach { reciter ->
                        val selected = reciter.id == selectedReciterId
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onSelectReciter(reciter.id)
                                onShowMessage("تم اختيار القارئ ${reciter.arabicName}")
                            },
                            label = { Text(reciter.arabicName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            // Interactive Memorization Card
            if (surahContent != null && currentAyah != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kids_practice_card"),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${surahContent.summary.name} • آية ${currentAyah.numberInSurah.toArabicDigits()}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (alreadyEarnedStar) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        modifier = Modifier.testTag("kids_ayah_star_badge")
                                    ) {
                                        Text(
                                            text = "★ نجمة مكتسبة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (audioState.remainingRepeats > 0 && isCurrentAyahPlaying) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "باقي ${(audioState.remainingRepeats + 1).toArabicDigits()} تكرار",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Segment mode + Hide level
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KidsSegmentMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = segmentMode == mode,
                                    onClick = {
                                        segmentMode = mode
                                        currentChunkIndex = 0
                                    },
                                    label = { Text(mode.arabicLabel) },
                                    modifier = Modifier.testTag("kids_segment_${mode.name}")
                                )
                            }
                        }

                        // Highlighted & Progressive-Hidden Words
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val effectiveHiddenFraction = if (temporarilyRevealed) 0f else hideLevel.hiddenFraction
                                activeWords.forEachIndexed { idx, word ->
                                    val globalWordIdx = if (segmentMode == KidsSegmentMode.SHORT_CHUNK) {
                                        (currentChunkIndex * 3) + idx
                                    } else idx
                                    val isWordHighlighted = globalWordIdx == highlightedWordIndex
                                    val shouldHide = when {
                                        effectiveHiddenFraction >= 1f -> true
                                        effectiveHiddenFraction <= 0f -> false
                                        effectiveHiddenFraction >= 0.6f -> (idx % 5 != 0)
                                        else -> (idx % 3 == 1)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isWordHighlighted) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                        } else {
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.0f)
                                        }
                                    ) {
                                        Text(
                                            text = if (shouldHide) "•••••" else word,
                                            style = QuranVerseTextStyle.copy(
                                                fontFamily = AmiriQuranFontFamily,
                                                fontSize = 27.sp,
                                                lineHeight = 46.sp
                                            ),
                                            color = if (shouldHide) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                            } else if (isWordHighlighted) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (segmentMode == KidsSegmentMode.FULL_AYAH || currentChunkIndex == chunks.lastIndex) {
                                    Text(
                                        text = formatAyahOrnament(currentAyah.numberInSurah),
                                        style = QuranVerseTextStyle.copy(fontSize = 24.sp),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        // Hide level chips + Reveal button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            KidsHideLevel.entries.forEach { lvl ->
                                FilterChip(
                                    selected = hideLevel == lvl,
                                    onClick = {
                                        hideLevel = lvl
                                        temporarilyRevealed = false
                                    },
                                    label = { Text(lvl.arabicLabel) },
                                    modifier = Modifier.testTag("kids_hide_${lvl.level}")
                                )
                            }
                            if (hideLevel != KidsHideLevel.NONE) {
                                FilledTonalButton(
                                    onClick = { temporarilyRevealed = !temporarilyRevealed },
                                    modifier = Modifier.testTag("kids_reveal_button")
                                ) {
                                    Icon(
                                        imageVector = if (temporarilyRevealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (temporarilyRevealed) "إخفاء" else "كشف")
                                }
                            }
                        }

                        // Repeat selector
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Repeat, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            KidsRepeatOption.entries.forEach { opt ->
                                FilterChip(
                                    selected = repeatOption == opt,
                                    onClick = { repeatOption = opt },
                                    label = { Text(opt.arabicLabel) },
                                    modifier = Modifier.testTag("kids_repeat_${opt.name}")
                                )
                            }
                        }

                        // Audio Play / Repeat button
                        Button(
                            onClick = {
                                onPlayAyahRepeated(surahContent, currentAyah.numberInSurah, repeatOption.count)
                                onShowMessage(
                                    if (repeatOption.count > 0) "تكرار الآية ${repeatOption.arabicLabel}"
                                    else "تشغيل المقطع الكامل"
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("kids_play_repeat_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "استماع وتكرار (${repeatOption.arabicLabel})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        // Prev / Next navigation
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (segmentMode == KidsSegmentMode.SHORT_CHUNK && currentChunkIndex > 0) {
                                        currentChunkIndex--
                                    } else if (currentAyahIndex > 0) {
                                        currentAyahIndex--
                                        currentChunkIndex = 0
                                    }
                                },
                                enabled = currentAyahIndex > 0 || currentChunkIndex > 0
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("السابق")
                            }

                            OutlinedButton(
                                onClick = {
                                    if (segmentMode == KidsSegmentMode.SHORT_CHUNK && currentChunkIndex < chunks.lastIndex) {
                                        currentChunkIndex++
                                    } else if (currentAyahIndex < surahContent.ayahs.lastIndex) {
                                        currentAyahIndex++
                                        currentChunkIndex = 0
                                    }
                                },
                                enabled = currentAyahIndex < surahContent.ayahs.lastIndex ||
                                    (segmentMode == KidsSegmentMode.SHORT_CHUNK && currentChunkIndex < chunks.lastIndex)
                            ) {
                                Text("التالي")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }

                        // Complete & Earn Star Button (1 star per ayah)
                        FilledTonalButton(
                            onClick = {
                                if (!alreadyEarnedStar) {
                                    justClaimedAyahKeys = justClaimedAyahKeys + currentAyahKey
                                    onRecordPracticeSession(surahContent.summary.number, currentAyah.numberInSurah, 1)
                                    onShowMessage("أحسنت! أتممت حفظ هذه الآية ونلت نجمتها ⭐")
                                }
                            },
                            enabled = !alreadyEarnedStar,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("kids_earn_star_button")
                        ) {
                            Icon(
                                imageVector = if (alreadyEarnedStar) Icons.Filled.Star else Icons.Filled.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (alreadyEarnedStar) "تم الحصول على نجمة هذه الآية ✓" else "أتممت الحفظ — احصل على نجمة ⭐"
                            )
                        }

                        // Very simple kid-friendly tafsir
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "معنى الآية ببساطة",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = buildKidsFriendlyTafsir(
                                        surahContent.summary.number,
                                        currentAyah.numberInSurah,
                                        currentAyah.tafsirText
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Start
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("جاري تحميل السورة للحفظ...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(72.dp))
        }
    }

    if (showGuideDialog) {
        HifzMethodGuideDialog(
            onStartNow = { showGuideDialog = false },
            onDismissForever = {
                showGuideDialog = false
                onDismissGuideForever()
            }
        )
    }
}

private data class HifzGuideStep(
    val number: Int,
    val title: String,
    val description: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val HIFZ_GUIDE_STEPS = listOf(
    HifzGuideStep(
        number = 1,
        title = "اسمع السورة كاملةً أولاً",
        description = "ابدأ بسماع السورة أو المقطع مرة واحدة وأنت هادئ لتعتاد الإيقاع وتربط المعنى العام.",
        icon = Icons.Filled.Headphones
    ),
    HifzGuideStep(
        number = 2,
        title = "اسمع الآية ٣ مرات مع التتبع",
        description = "شغّل الآية ٣ مرات متتالية وأنت تتبع كلماتها في المصحف وترددها بصوت منخفض.",
        icon = Icons.Filled.Repeat
    ),
    HifzGuideStep(
        number = 3,
        title = "سمّع الآية مرتين غيباً",
        description = "اصرف نظرك عن المصحف أو فعّل «إخفاء الكلمات»، وسمّع الآية مرتين متقنتين بدون أخطاء.",
        icon = Icons.Filled.RecordVoiceOver
    ),
    HifzGuideStep(
        number = 4,
        title = "اربط الآية الجديدة بالسابقة",
        description = "لا تنتقل للآية التالية وحدها؛ اجمع الآيتين معاً واقرأهما متّصلتين ٣ مرات لترسيخ التسلسل.",
        icon = Icons.Filled.Link
    ),
    HifzGuideStep(
        number = 5,
        title = "راجع وطبّق في صلاتك",
        description = "اقرأ ما حفظته اليوم في صلاتك، ثم راجعه غداً وبعد ٣ أيام وأسبوع واضغط زر تثبيت النجمة.",
        icon = Icons.Filled.Schedule
    )
)

@Composable
private fun HifzMethodGuideDialog(
    onStartNow: () -> Unit,
    onDismissForever: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onStartNow,
        modifier = Modifier.testTag("hifz_guide_dialog"),
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.AutoStories,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "دليل خطوات الحفظ المتقن",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "منهج عملي بسيط يساعدك على سرعة الحفظ وقوة الثبات",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HIFZ_GUIDE_STEPS.forEach { step ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = step.number.toArabicDigits(),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = step.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = step.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = step.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TipsAndUpdates,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "نصيحة ذهبية: أفضل وقت للحفظ بعد صلاة الفجر، وقليل دائم خير من كثير منقطع.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onStartNow,
                modifier = Modifier.testTag("hifz_guide_start_button")
            ) {
                Text("ابدأ الحفظ الآن")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissForever,
                modifier = Modifier.testTag("hifz_guide_dont_show_again_button")
            ) {
                Text("لا تُظهر مجدداً")
            }
        }
    )
}

@Composable
private fun KidsStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
