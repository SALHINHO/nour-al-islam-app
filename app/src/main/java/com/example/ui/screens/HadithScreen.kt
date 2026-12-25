package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HADITH_QUICK_SEARCH_SUGGESTIONS
import com.example.data.model.HadithBooks
import com.example.data.model.HadithCategory
import com.example.data.model.HadithCollection
import com.example.data.model.HadithItem
import com.example.data.model.LastHadithProgress
import com.example.data.model.normalizeArabicForSearch
import com.example.data.model.toArabicDigits
import com.example.ui.HadithUiState
import com.example.ui.components.FeaturedHadithCard
import com.example.ui.components.HadithChaptersBottomSheet
import com.example.ui.components.HadithCollectionDownloadCard
import com.example.ui.components.HadithEditorialCard
import com.example.ui.components.SurahListSkeleton
import com.example.ui.components.shareArabicText
import java.util.Locale

private const val HADITH_PAGE_SIZE = 40
private const val HADITH_MIN_FONT_SP = 16f
private const val HADITH_MAX_FONT_SP = 26f
private const val HADITH_DEFAULT_FONT_SP = 20f
private const val HADITH_FONT_STEP_SP = 2f

private data class IndexedHadith(
    val item: HadithItem,
    val normalizedText: String,
    val normalizedBookTitle: String,
    val normalizedSource: String
)

@Composable
fun HadithScreen(
    hadithState: HadithUiState,
    lastHadithProgress: LastHadithProgress? = null,
    favoriteKeys: Set<String> = emptySet(),
    onSelectCollection: (HadithCollection) -> Unit = {},
    onDownloadCollection: () -> Unit = {},
    onDeleteCollection: () -> Unit = {},
    onSelectCategory: (HadithCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onHadithInteracted: (HadithItem) -> Unit = {},
    onToggleFavorite: (HadithItem) -> Unit = {},
    onShareCard: (title: String, body: String, note: String, source: String) -> Unit = { _, _, _, _ -> },
    onAddHadithToSrs: (HadithItem) -> Unit = {},
    onOpenSrsReview: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val selectedCollection = hadithState.selectedCollection

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showChaptersSheet by remember(selectedCollection) { mutableStateOf(false) }
    var selectedBookNumber by remember(selectedCollection) { mutableStateOf<Int?>(null) }
    var fontSizeSp by remember { mutableFloatStateOf(HADITH_DEFAULT_FONT_SP) }

    val isCollectionAvailable = hadithState.allHadiths.isNotEmpty() ||
        selectedCollection in hadithState.downloadedCollections

    val indexedHadiths = remember(hadithState.allHadiths) {
        hadithState.allHadiths.map { item ->
            IndexedHadith(
                item = item,
                normalizedText = normalizeArabicForSearch(item.text),
                normalizedBookTitle = normalizeArabicForSearch(item.bookTitle.orEmpty()),
                normalizedSource = normalizeArabicForSearch(item.source)
            )
        }
    }

    val chapters = remember(hadithState.allHadiths) {
        HadithBooks.buildChapterList(hadithState.allHadiths)
    }

    val selectedChapterTitle = remember(chapters, selectedBookNumber, selectedCollection) {
        if (selectedBookNumber == null) null
        else chapters.firstOrNull { it.bookNumber == selectedBookNumber }?.title
            ?: HadithBooks.bookTitleArabic(selectedCollection, selectedBookNumber)
            ?: "كتاب ${selectedBookNumber!!.toArabicDigits()}"
    }

    // Scope counts by active chapter so category chips always reflect real matches
    val chapterScopedHadiths = remember(indexedHadiths, selectedBookNumber) {
        if (selectedBookNumber == null) indexedHadiths
        else indexedHadiths.filter { it.item.bookNumber == selectedBookNumber }
    }

    val categoryCounts = remember(chapterScopedHadiths) {
        val counts = LinkedHashMap<HadithCategory, Int>()
        counts[HadithCategory.ALL] = chapterScopedHadiths.size
        for (entry in chapterScopedHadiths) {
            val cat = entry.item.category
            counts[cat] = (counts[cat] ?: 0) + 1
        }
        counts
    }

    val visibleCategories = remember(categoryCounts, hadithState.selectedCategory) {
        HadithCategory.entries.filter { cat ->
            cat == HadithCategory.ALL ||
                cat == hadithState.selectedCategory ||
                (categoryCounts[cat] ?: 0) > 0
        }
    }

    val filteredHadiths = remember(
        chapterScopedHadiths,
        hadithState.selectedCategory,
        hadithState.searchQuery
    ) {
        val cleanQuery = normalizeArabicForSearch(hadithState.searchQuery)
        val rawDigits = hadithState.searchQuery.trim()
        chapterScopedHadiths.asSequence()
            .filter { entry ->
                val categoryMatch = hadithState.selectedCategory == HadithCategory.ALL ||
                    entry.item.category == hadithState.selectedCategory
                if (!categoryMatch) return@filter false
                if (cleanQuery.isBlank()) return@filter true

                val item = entry.item
                entry.normalizedText.contains(cleanQuery, ignoreCase = true) ||
                    entry.normalizedBookTitle.contains(cleanQuery, ignoreCase = true) ||
                    entry.normalizedSource.contains(cleanQuery, ignoreCase = true) ||
                    item.number.toString() == rawDigits ||
                    item.number.toArabicDigits() == rawDigits
            }
            .map { it.item }
            .toList()
    }

    var visibleLimit by remember(
        selectedCollection,
        hadithState.selectedCategory,
        selectedBookNumber,
        hadithState.searchQuery
    ) {
        mutableIntStateOf(HADITH_PAGE_SIZE)
    }

    val displayedHadiths = remember(filteredHadiths, visibleLimit) {
        if (filteredHadiths.size <= visibleLimit) filteredHadiths
        else filteredHadiths.take(visibleLimit)
    }

    val isFilteringActive = hadithState.searchQuery.isNotBlank() ||
        selectedBookNumber != null ||
        hadithState.selectedCategory != HadithCategory.ALL

    val onFilterByChapter: (Int) -> Unit = { bookNum ->
        selectedBookNumber = bookNum
        if (hadithState.selectedCategory != HadithCategory.ALL) {
            onSelectCategory(HadithCategory.ALL)
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف النسخة المحفوظة") },
            text = {
                Text("هل تريد حذف ملفات ${selectedCollection.arabicLabel} المحفوظة على الجهاز؟ يمكنك إعادة تحميلها لاحقاً.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteCollection()
                    }
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showChaptersSheet && chapters.isNotEmpty()) {
        HadithChaptersBottomSheet(
            collection = selectedCollection,
            chapters = chapters,
            selectedBookNumber = selectedBookNumber,
            onSelectBook = { bookNum ->
                selectedBookNumber = bookNum
                if (bookNum != null && hadithState.selectedCategory != HadithCategory.ALL) {
                    onSelectCategory(HadithCategory.ALL)
                }
            },
            onDismiss = { showChaptersSheet = false }
        )
    }

    val headerSubtitle = remember(
        selectedCollection,
        hadithState.allHadiths.size,
        chapters.size,
        hadithState.cachedSizeBytes
    ) {
        if (hadithState.allHadiths.isNotEmpty()) {
            val countText = "${hadithState.allHadiths.size.toArabicDigits()} حديثاً"
            val chapterPart = if (chapters.isNotEmpty()) " • ${chapters.size.toArabicDigits()} باباً" else ""
            if (hadithState.cachedSizeBytes > 0L) {
                val mb = String.format(Locale.US, "%.1f", hadithState.cachedSizeBytes / (1024.0 * 1024.0))
                "${selectedCollection.arabicLabel} • $countText$chapterPart ($mb MB)"
            } else {
                "${selectedCollection.arabicLabel} • $countText$chapterPart"
            }
        } else {
            selectedCollection.arabicLabel
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FormatQuote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.tab_hadith),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = headerSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedCollection != HadithCollection.NAWAWI &&
                        selectedCollection in hadithState.downloadedCollections &&
                        !hadithState.isDownloadingCollection
                    ) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("hadith_delete_collection_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "حذف النسخة المحفوظة",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "الإعدادات",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Collection Switcher (Nawawi / Sahih al-Bukhari / Sahih Muslim)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HadithCollection.entries.forEach { collection ->
                    val selected = collection == selectedCollection
                    val downloaded = collection in hadithState.downloadedCollections
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCollection(collection) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (downloaded) Icons.Filled.CheckCircle else Icons.Filled.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = collection.arabicLabel,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("hadith_collection_${collection.name}")
                    )
                }
            }
        }

        // Auto-saved Last Hadith Continue Card
        if (lastHadithProgress != null && hadithState.allHadiths.isNotEmpty() && !isFilteringActive) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "آخر موضع • حديث رقم ${lastHadithProgress.hadithNumber.toArabicDigits()}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = lastHadithProgress.hadithSnippet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                selectedBookNumber = null
                                onSelectCategory(HadithCategory.ALL)
                                onSearchChange(lastHadithProgress.hadithNumber.toString())
                            }
                        ) {
                            Text("متابعة")
                        }
                        IconButton(onClick = onOpenSrsReview) {
                            Icon(
                                imageVector = Icons.Filled.Psychology,
                                contentDescription = "فتح المراجعة المتباعدة",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Download Card for Bukhari / Muslim when not yet downloaded
        if (!hadithState.isLoading && !isCollectionAvailable && selectedCollection != HadithCollection.NAWAWI) {
            item {
                HadithCollectionDownloadCard(
                    collection = selectedCollection,
                    isDownloading = hadithState.isDownloadingCollection,
                    progressBytes = hadithState.downloadProgressBytes,
                    totalBytes = hadithState.downloadTotalBytes,
                    errorMessage = hadithState.downloadError,
                    onDownloadClick = onDownloadCollection
                )
            }
        }

        // Quick Search, Suggestions, Chapters & Category Filters
        if (hadithState.allHadiths.isNotEmpty() || hadithState.isLoading) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = hadithState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text(stringResource(R.string.search_hadith_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (hadithState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier.testTag("hadith_search_clear")
                                ) {
                                    Icon(Icons.Filled.Clear, contentDescription = "مسح البحث")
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
                            .testTag("hadith_search_input")
                    )

                    // Quick search suggestion chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "بحث سريع:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 2.dp)
                        )
                        HADITH_QUICK_SEARCH_SUGGESTIONS.forEachIndexed { index, term ->
                            val isActive = hadithState.searchQuery.trim() == term
                            FilterChip(
                                selected = isActive,
                                onClick = {
                                    onSearchChange(if (isActive) "" else term)
                                },
                                label = {
                                    Text(
                                        text = term,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("hadith_quick_search_chip_$index")
                            )
                        }
                    }

                    // Chapters button + active chapter indicator + font size controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (chapters.isNotEmpty()) {
                                AssistChip(
                                    onClick = { showChaptersSheet = true },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "تصفح الأبواب (${chapters.size.toArabicDigits()})",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                                        labelColor = MaterialTheme.colorScheme.primary,
                                        leadingIconContentColor = MaterialTheme.colorScheme.primary
                                    ),
                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                    modifier = Modifier.testTag("hadith_chapters_button")
                                )
                            }

                            if (selectedBookNumber != null && selectedChapterTitle != null) {
                                FilterChip(
                                    selected = true,
                                    onClick = { selectedBookNumber = null },
                                    label = {
                                        Text(
                                            text = selectedChapterTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Clear,
                                            contentDescription = "إلغاء تصفية الباب",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("hadith_active_chapter_clear")
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    fontSizeSp = (fontSizeSp - HADITH_FONT_STEP_SP)
                                        .coerceAtLeast(HADITH_MIN_FONT_SP)
                                },
                                enabled = fontSizeSp > HADITH_MIN_FONT_SP,
                                modifier = Modifier.testTag("hadith_font_decrease")
                            ) {
                                Text(
                                    text = "أ-",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (fontSizeSp > HADITH_MIN_FONT_SP) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    }
                                )
                            }
                            IconButton(
                                onClick = {
                                    fontSizeSp = (fontSizeSp + HADITH_FONT_STEP_SP)
                                        .coerceAtMost(HADITH_MAX_FONT_SP)
                                },
                                enabled = fontSizeSp < HADITH_MAX_FONT_SP,
                                modifier = Modifier.testTag("hadith_font_increase")
                            ) {
                                Text(
                                    text = "أ+",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (fontSizeSp < HADITH_MAX_FONT_SP) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    }
                                )
                            }
                        }
                    }

                    // Topic category filter chips with live Arabic counts
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        visibleCategories.forEach { category ->
                            val selected = category == hadithState.selectedCategory
                            val count = categoryCounts[category] ?: 0
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectCategory(category) },
                                label = {
                                    Text(
                                        text = if (count > 0) {
                                            "${category.arabicLabel} (${count.toArabicDigits()})"
                                        } else {
                                            category.arabicLabel
                                        },
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("hadith_category_${category.name}")
                            )
                        }
                    }

                    if (hadithState.allHadiths.isNotEmpty() && (isFilteringActive || filteredHadiths.size > HADITH_PAGE_SIZE)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.testTag("hadith_result_count")
                        ) {
                            Text(
                                text = when {
                                    filteredHadiths.isEmpty() -> "لا توجد نتائج مطابقة"
                                    filteredHadiths.size > displayedHadiths.size ->
                                        "عرض ${displayedHadiths.size.toArabicDigits()} من أصل ${filteredHadiths.size.toArabicDigits()} حديث"
                                    else ->
                                        "${filteredHadiths.size.toArabicDigits()} نتيجة مطابقة"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Featured Hadith of the Day (hidden while actively filtering so results appear immediately)
        val featured = hadithState.hadithOfTheDay
        if (featured != null && !isFilteringActive) {
            item {
                FeaturedHadithCard(
                    featured = featured,
                    fontSizeSp = fontSizeSp,
                    onSelectChapter = onFilterByChapter,
                    onCopy = {
                        onHadithInteracted(featured)
                        clipboard.setText(AnnotatedString("${featured.text}\n[${featured.source}]"))
                        onShowMessage("تم نسخ حديث اليوم")
                    },
                    onShare = {
                        onHadithInteracted(featured)
                        shareArabicText(
                            context,
                            "حديث اليوم",
                            "${featured.text}\n\n${featured.source}"
                        )
                    },
                    onAddToSrs = {
                        onHadithInteracted(featured)
                        onAddHadithToSrs(featured)
                    }
                )
            }
        }

        if (hadithState.isLoading) {
            item {
                SurahListSkeleton(count = 4)
            }
        } else if (hadithState.allHadiths.isNotEmpty() && filteredHadiths.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "لا توجد أحاديث مطابقة لهذا التصنيف أو البحث",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "جرّب كلمة أخرى بدون تشكيل أو ابحث برقم الحديث أو تصفّح الأبواب.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = {
                                onSearchChange("")
                                selectedBookNumber = null
                                onSelectCategory(HadithCategory.ALL)
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("hadith_clear_filters_button")
                        ) {
                            Text("مسح الفلاتر")
                        }
                    }
                }
            }
        } else if (displayedHadiths.isNotEmpty()) {
            items(displayedHadiths, key = { it.id }) { hadith ->
                val isFav = favoriteKeys.contains(hadith.favoriteKey())
                val favTag = if (hadith.collection == HadithCollection.NAWAWI) {
                    "hadith_fav_${hadith.number}"
                } else {
                    "hadith_fav_${hadith.collection.id}_${hadith.number}"
                }
                HadithEditorialCard(
                    hadith = hadith,
                    searchQuery = hadithState.searchQuery,
                    fontSizeSp = fontSizeSp,
                    isFavorite = isFav,
                    favTestTag = favTag,
                    onSelectChapter = onFilterByChapter,
                    onToggleFavorite = {
                        onHadithInteracted(hadith)
                        onToggleFavorite(hadith)
                    },
                    onShareCard = {
                        onHadithInteracted(hadith)
                        onShareCard(
                            "${hadith.collection.shortLabel} • حديث ${hadith.number.toArabicDigits()}",
                            hadith.text,
                            "",
                            hadith.source
                        )
                    },
                    onCopy = {
                        onHadithInteracted(hadith)
                        clipboard.setText(AnnotatedString("${hadith.text}\n[${hadith.source}]"))
                        onShowMessage("تم نسخ الحديث الشريف")
                    },
                    onShare = {
                        onHadithInteracted(hadith)
                        shareArabicText(context, hadith.source, "${hadith.text}\n\n${hadith.source}")
                    },
                    onAddToSrs = {
                        onHadithInteracted(hadith)
                        onAddHadithToSrs(hadith)
                    }
                )
            }

            if (filteredHadiths.size > displayedHadiths.size) {
                val remaining = filteredHadiths.size - displayedHadiths.size
                item {
                    OutlinedButton(
                        onClick = { visibleLimit += HADITH_PAGE_SIZE },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("hadith_load_more_button")
                    ) {
                        Text(
                            text = "عرض المزيد (${minOf(HADITH_PAGE_SIZE, remaining).toArabicDigits()} حديثاً إضافياً)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}
