package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdhkarCategory
import com.example.data.model.AdhkarGroup
import com.example.data.model.DhikrEntry
import com.example.data.model.OfflineAdhkarLibrary
import com.example.data.model.toArabicDigits
import com.example.ui.components.shareArabicText

private enum class AdhkarViewMode(val label: String) {
    READING("الأذكار"),
    CATEGORIES("الفئات"),
    FAVORITES("المفضلة")
}

@Composable
fun AdhkarScreen(
    hapticEnabled: Boolean = true,
    favoriteIds: Set<String>? = null,
    onToggleFavorite: ((String) -> Unit)? = null,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current

    var selectedCategory by remember { mutableStateOf(AdhkarCategory.MORNING) }
    var selectedGroup by remember { mutableStateOf<AdhkarGroup?>(null) }
    var viewMode by remember { mutableStateOf(AdhkarViewMode.READING) }
    var searchQuery by remember { mutableStateOf("") }
    var hideCompleted by remember { mutableStateOf(true) }
    val countsMap = remember { mutableStateMapOf<String, Int>() }
    var localFavorites by remember { mutableStateOf(setOf<String>()) }

    val activeFavorites = favoriteIds ?: localFavorites
    val toggleFavoriteAction: (DhikrEntry) -> Unit = { entry ->
        val wasFav = entry.id in activeFavorites
        if (onToggleFavorite != null) {
            onToggleFavorite(entry.id)
        } else {
            localFavorites = if (wasFav) localFavorites - entry.id else localFavorites + entry.id
        }
        onShowMessage(if (wasFav) "تمت الإزالة من المفضلة" else "أُضيف إلى المفضلة ✓")
    }

    val allCategories = AdhkarCategory.entries
    val totalLibraryEntries = OfflineAdhkarLibrary.allEntries.size

    val isSearching = searchQuery.isNotBlank()
    val searchResults = remember(searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else OfflineAdhkarLibrary.search(searchQuery)
    }

    val rawCategoryEntries = remember(selectedCategory) {
        OfflineAdhkarLibrary.entriesFor(selectedCategory)
    }
    val favoriteEntries = remember(activeFavorites) {
        OfflineAdhkarLibrary.favorites(activeFavorites)
    }

    val filteredCategories = remember(selectedGroup) {
        if (selectedGroup == null) allCategories
        else OfflineAdhkarLibrary.categoriesInGroup(selectedGroup!!)
    }

    val completedCount = rawCategoryEntries.count { entry ->
        (countsMap[entry.id] ?: 0) >= entry.targetCount
    }
    val allCompleted = rawCategoryEntries.isNotEmpty() && completedCount == rawCategoryEntries.size

    val handleTapCount: (DhikrEntry) -> Unit = { entry ->
        val cur = countsMap[entry.id] ?: 0
        if (cur < entry.targetCount) {
            val next = cur + 1
            countsMap[entry.id] = next
            if (hapticEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            if (next >= entry.targetCount) {
                onShowMessage("تم إتمام الذكر ✓")
            }
        }
    }

    val handleCopy: (DhikrEntry) -> Unit = { entry ->
        val prefix = if (entry.title.isNotBlank()) "${entry.title}\n" else ""
        val shareText = "$prefix${entry.text}\n\n(${entry.reference}) — تطبيق نور الإسلام"
        clipboard.setText(AnnotatedString(shareText))
        onShowMessage(context.getString(R.string.copied_toast))
    }

    val handleShare: (DhikrEntry) -> Unit = { entry ->
        val prefix = if (entry.title.isNotBlank()) "${entry.title}\n" else ""
        val shareText = "$prefix${entry.text}\n\n${entry.virtue}\n(${entry.reference})\n— تطبيق نور الإسلام"
        shareArabicText(context, shareText, "مشاركة ذكر")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("adhkar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_action),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "الأذكار والأدعية",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${totalLibraryEntries.toArabicDigits()} ذكراً ودعاءً • ${allCategories.size.toArabicDigits()} قسماً",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                IconButton(
                    onClick = { hideCompleted = !hideCompleted },
                    modifier = Modifier.testTag("adhkar_toggle_hide_completed")
                ) {
                    Icon(
                        imageVector = if (hideCompleted) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (hideCompleted) "إظهار الأذكار المكتملة" else "إخفاء الأذكار المكتملة",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Prominent Global Search Bar across ALL categories
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("ابحث في جميع الأذكار والأدعية...") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.testTag("adhkar_search_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "مسح البحث",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("adhkar_search_input")
        )

        Spacer(modifier = Modifier.height(6.dp))

        if (!isSearching) {
            // Segmented capsule tabs
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("adhkar_segmented_tabs")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AdhkarViewMode.entries.forEach { mode ->
                        val isSelected = viewMode == mode
                        val tabLabel = if (mode == AdhkarViewMode.FAVORITES && activeFavorites.isNotEmpty()) {
                            "${mode.label} (${activeFavorites.size.toArabicDigits()})"
                        } else {
                            mode.label
                        }
                        Surface(
                            onClick = { viewMode = mode },
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("adhkar_tab_${mode.name}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tabLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }

        // Main scrollable content
        if (isSearching) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("adhkar_search_results"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "search_summary") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "نتائج البحث في كل الأقسام",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = searchResults.size.toArabicDigits(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                                    .testTag("adhkar_search_count")
                            )
                        }
                    }
                }

                if (searchResults.isEmpty()) {
                    item(key = "empty_search") {
                        AdhkarEmptyState(
                            icon = Icons.Filled.SearchOff,
                            title = "لا توجد نتائج مطابقة",
                            subtitle = "جرّب البحث بكلمة أبسط مثل: الكرسي، الاستغفار، السفر، الشفاء، أو الوالدين.",
                            actionLabel = "مسح البحث",
                            onAction = { searchQuery = "" },
                            testTag = "adhkar_empty_search"
                        )
                    }
                } else {
                    items(searchResults, key = { "search_${it.id}" }) { entry ->
                        val cur = countsMap[entry.id] ?: 0
                        val done = cur >= entry.targetCount
                        DhikrItemCard(
                            entry = entry,
                            currentCount = cur,
                            isDone = done,
                            isFavorite = entry.id in activeFavorites,
                            showCategoryBadge = true,
                            onTapCount = { handleTapCount(entry) },
                            onToggleFavorite = { toggleFavoriteAction(entry) },
                            onResetItem = { countsMap.remove(entry.id) },
                            onCopy = { handleCopy(entry) },
                            onShare = { handleShare(entry) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        } else {
            when (viewMode) {
                AdhkarViewMode.READING -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("adhkar_list"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "reading_category_chips") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                allCategories.forEach { category ->
                                    val selected = category == selectedCategory
                                    FilterChip(
                                        selected = selected,
                                        onClick = { selectedCategory = category },
                                        label = {
                                            Text(
                                                category.arabicLabel,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                                            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                        ),
                                        modifier = Modifier.testTag("adhkar_cat_${category.name}")
                                    )
                                }
                            }
                        }

                        item(key = "reading_progress_card") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = selectedCategory.subtitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "${completedCount.toArabicDigits()} / ${rawCategoryEntries.size.toArabicDigits()}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                                                    .testTag("adhkar_progress_text")
                                            )
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = {
                                            if (rawCategoryEntries.isEmpty()) 0f
                                            else completedCount.toFloat() / rawCategoryEntries.size
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                    )
                                    if (completedCount > 0) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            TextButton(
                                                onClick = {
                                                    rawCategoryEntries.forEach { countsMap.remove(it.id) }
                                                    onShowMessage("تم تصفير عدّادات ${selectedCategory.arabicLabel}")
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.testTag("adhkar_reset_category_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Refresh,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("إعادة القسم", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (allCompleted) {
                            item(key = "completed_banner_${selectedCategory.name}") {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("adhkar_completed_banner"),
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Text(
                                            text = "تقبّل الله طاعتك!",
                                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "أتممت جميع أذكار ${selectedCategory.arabicLabel} بحمد الله.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(onClick = { rawCategoryEntries.forEach { countsMap.remove(it.id) } }) {
                                                Icon(
                                                    imageVector = Icons.Filled.Refresh,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("إعادة القراءة")
                                            }
                                            OutlinedButton(onClick = { hideCompleted = false }) {
                                                Text("عرض الكل")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        items(rawCategoryEntries, key = { it.id }) { entry ->
                            val currentCount = countsMap[entry.id] ?: 0
                            val isDone = currentCount >= entry.targetCount

                            AnimatedVisibility(
                                visible = !(hideCompleted && isDone),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                DhikrItemCard(
                                    entry = entry,
                                    currentCount = currentCount,
                                    isDone = isDone,
                                    isFavorite = entry.id in activeFavorites,
                                    onTapCount = { handleTapCount(entry) },
                                    onToggleFavorite = { toggleFavoriteAction(entry) },
                                    onResetItem = { countsMap.remove(entry.id) },
                                    onCopy = { handleCopy(entry) },
                                    onShare = { handleShare(entry) }
                                )
                            }
                        }

                        item(key = "adhkar_reading_hero_footer") {
                            val currentIdx = allCategories.indexOf(selectedCategory).coerceAtLeast(0)
                            MosqueAdhkarHeroBanner(
                                category = selectedCategory,
                                itemCount = rawCategoryEntries.size,
                                onPrev = {
                                    val prevIdx = (currentIdx - 1 + allCategories.size) % allCategories.size
                                    selectedCategory = allCategories[prevIdx]
                                },
                                onNext = {
                                    val nextIdx = (currentIdx + 1) % allCategories.size
                                    selectedCategory = allCategories[nextIdx]
                                },
                                onStart = { viewMode = AdhkarViewMode.CATEGORIES }
                            )
                        }

                        item { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }

                AdhkarViewMode.CATEGORIES -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("adhkar_categories_browser"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "adhkar_hero_banner") {
                            val currentIdx = allCategories.indexOf(selectedCategory).coerceAtLeast(0)
                            MosqueAdhkarHeroBanner(
                                category = selectedCategory,
                                itemCount = rawCategoryEntries.size,
                                onPrev = {
                                    val prevIdx = (currentIdx - 1 + allCategories.size) % allCategories.size
                                    selectedCategory = allCategories[prevIdx]
                                },
                                onNext = {
                                    val nextIdx = (currentIdx + 1) % allCategories.size
                                    selectedCategory = allCategories[nextIdx]
                                },
                                onStart = { viewMode = AdhkarViewMode.READING }
                            )
                        }

                        // Quick search chips
                        item(key = "quick_search_strip") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "بحث سريع",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OfflineAdhkarLibrary.quickSearchSuggestions.forEach { suggestion ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { searchQuery = suggestion },
                                            label = { Text(suggestion, style = MaterialTheme.typography.labelMedium) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = MaterialTheme.colorScheme.surface,
                                                labelColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = false,
                                                borderColor = MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier.testTag("adhkar_quick_search_$suggestion")
                                        )
                                    }
                                }
                            }
                        }

                        // Group filter chips
                        item(key = "group_filter_strip") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedGroup == null,
                                    onClick = { selectedGroup = null },
                                    label = { Text("الكل (${allCategories.size.toArabicDigits()})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                                AdhkarGroup.entries.forEach { group ->
                                    val isSelected = selectedGroup == group
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedGroup = group },
                                        label = { Text(group.arabicLabel) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.testTag("adhkar_group_${group.name}")
                                    )
                                }
                            }
                        }

                        // Responsive 3-column (or 2-column on very narrow screens) visual grid
                        item(key = "adhkar_category_grid") {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val columns = if (maxWidth < 310.dp) 2 else 3
                                val rows = filteredCategories.chunked(columns)
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    rows.forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            rowItems.forEach { cat ->
                                                val entries = OfflineAdhkarLibrary.entriesFor(cat)
                                                val done = entries.count { (countsMap[it.id] ?: 0) >= it.targetCount }
                                                AdhkarCategoryGridCard(
                                                    category = cat,
                                                    totalCount = entries.size,
                                                    completedCount = done,
                                                    isSelected = cat == selectedCategory,
                                                    onClick = {
                                                        selectedCategory = cat
                                                        viewMode = AdhkarViewMode.READING
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            repeat(columns - rowItems.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "adhkar_all_header") {
                            Text(
                                text = "كل الأذكار والأدعية",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }

                        items(filteredCategories, key = { "summary_${it.name}" }) { cat ->
                            val entries = OfflineAdhkarLibrary.entriesFor(cat)
                            val done = entries.count { (countsMap[it.id] ?: 0) >= it.targetCount }
                            AdhkarCategoryListRow(
                                category = cat,
                                totalCount = entries.size,
                                completedCount = done,
                                isSelected = cat == selectedCategory,
                                onClick = {
                                    selectedCategory = cat
                                    viewMode = AdhkarViewMode.READING
                                }
                            )
                        }

                        item { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }

                AdhkarViewMode.FAVORITES -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("adhkar_favorites_list"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (favoriteEntries.isEmpty()) {
                            item(key = "empty_favorites") {
                                AdhkarEmptyState(
                                    icon = Icons.Filled.Favorite,
                                    title = "المفضلة فارغة حالياً",
                                    subtitle = "اضغط على أيقونة القلب بجانب أي ذكر أو دعاء للوصول السريع إليه في أي وقت.",
                                    actionLabel = "تصفح الفئات",
                                    onAction = { viewMode = AdhkarViewMode.CATEGORIES },
                                    testTag = "adhkar_empty_favorites"
                                )
                            }
                        } else {
                            items(favoriteEntries, key = { "fav_${it.id}" }) { entry ->
                                val cur = countsMap[entry.id] ?: 0
                                val done = cur >= entry.targetCount
                                DhikrItemCard(
                                    entry = entry,
                                    currentCount = cur,
                                    isDone = done,
                                    isFavorite = true,
                                    showCategoryBadge = true,
                                    onTapCount = { handleTapCount(entry) },
                                    onToggleFavorite = { toggleFavoriteAction(entry) },
                                    onResetItem = { countsMap.remove(entry.id) },
                                    onCopy = { handleCopy(entry) },
                                    onShare = { handleShare(entry) }
                                )
                            }
                        }

                        item { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }
}
