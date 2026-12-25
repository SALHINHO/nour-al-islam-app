package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.HadithChapterSummary
import com.example.data.model.HadithCollection
import com.example.data.model.HadithItem
import com.example.data.model.normalizeArabicForSearch
import com.example.data.model.toArabicDigits
import com.example.ui.theme.HadithBodyTextStyle
import java.util.Locale

fun buildHighlightedHadithText(
    text: String,
    rawQuery: String,
    highlightBackground: Color,
    highlightContent: Color
): AnnotatedString {
    val cleanQuery = normalizeArabicForSearch(rawQuery)
    if (cleanQuery.length < 2 || cleanQuery.all { it.isDigit() }) {
        return AnnotatedString(text)
    }

    // Map each normalized character back to its original character range in `text`
    val normalizedChars = StringBuilder(text.length)
    val origIndexMap = IntArray(text.length)
    val diacriticsRegex = Regex("[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640]")
    var normLen = 0
    for (i in text.indices) {
        val ch = text[i]
        if (diacriticsRegex.matches(ch.toString())) continue
        val mapped = when (ch) {
            '\u0671', 'أ', 'إ', 'آ' -> 'ا'
            'ة' -> 'ه'
            'ى' -> 'ي'
            'ؤ' -> 'و'
            'ئ' -> 'ي'
            else -> ch.lowercaseChar()
        }
        normalizedChars.append(mapped)
        if (normLen < origIndexMap.size) origIndexMap[normLen] = i
        normLen++
    }

    val normalizedText = normalizedChars.toString()
    val normQuery = cleanQuery.lowercase()
    val matches = mutableListOf<IntRange>()
    var start = 0
    while (start < normalizedText.length) {
        val idx = normalizedText.indexOf(normQuery, start)
        if (idx < 0) break
        val origStart = origIndexMap[idx]
        val endNormIdx = (idx + normQuery.length - 1).coerceAtMost(normLen - 1)
        var origEnd = origIndexMap[endNormIdx] + 1
        while (origEnd < text.length && diacriticsRegex.matches(text[origEnd].toString())) {
            origEnd++
        }
        matches.add(origStart until origEnd)
        start = idx + normQuery.length
    }

    if (matches.isEmpty()) return AnnotatedString(text)

    return buildAnnotatedString {
        append(text)
        val style = SpanStyle(
            background = highlightBackground,
            color = highlightContent,
            fontWeight = FontWeight.Bold
        )
        for (range in matches) {
            if (range.first in 0 until text.length && range.last < text.length && range.first <= range.last) {
                addStyle(style, range.first, range.last + 1)
            }
        }
    }
}

@Composable
fun FeaturedHadithCard(
    featured: HadithItem,
    fontSizeSp: Float,
    onSelectChapter: (Int) -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onAddToSrs: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.primaryContainer
    val surface = MaterialTheme.colorScheme.surface

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.48f)),
        tonalElevation = 4.dp,
        color = surface
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            container.copy(alpha = 0.42f),
                            surface,
                            container.copy(alpha = 0.16f)
                        )
                    )
                )
        ) {
            Icon(
                imageVector = Icons.Filled.FormatQuote,
                contentDescription = null,
                tint = primary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 12.dp, y = (-12).dp)
                    .size(92.dp)
                    .alpha(0.08f)
            )

            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = primary.copy(alpha = 0.18f),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.hadith_of_the_day),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = primary
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = featured.category.arabicLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.verticalGradient(listOf(primary, primary.copy(alpha = 0.18f)))
                            )
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = featured.text,
                        style = HadithBodyTextStyle.copy(
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.8f).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = featured.source,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (featured.bookNumber != null && !featured.bookTitle.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectChapter(featured.bookNumber) }
                        ) {
                            Text(
                                text = featured.bookTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = primary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onCopy,
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("hadith_of_day_copy")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.copy_action), style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onShare,
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("hadith_of_day_share")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.share_action), style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onAddToSrs,
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("hadith_of_day_srs")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("للمراجعة", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun HadithEditorialCard(
    hadith: HadithItem,
    searchQuery: String,
    fontSizeSp: Float,
    isFavorite: Boolean,
    favTestTag: String,
    onSelectChapter: (Int) -> Unit,
    onToggleFavorite: () -> Unit,
    onShareCard: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onAddToSrs: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer

    val highlightedText = remember(hadith.text, searchQuery, primary) {
        buildHighlightedHadithText(
            text = hadith.text,
            rawQuery = searchQuery,
            highlightBackground = primary.copy(alpha = 0.28f),
            highlightContent = primary
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle ornamental header strip with number medallion + chapter + category
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                primaryContainer.copy(alpha = 0.26f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "حديث ${hadith.number.toArabicDigits()}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    if (hadith.bookNumber != null && !hadith.bookTitle.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectChapter(hadith.bookNumber) }
                        ) {
                            Text(
                                text = hadith.bookTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = primaryContainer.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = hadith.category.arabicLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Editorial Hadith Body with delicate start-edge accent rule
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(primary.copy(alpha = 0.45f))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = highlightedText,
                        style = HadithBodyTextStyle.copy(
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.82f).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = hadith.source,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )

            // Balanced action bar with guaranteed 48dp touch targets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag(favTestTag)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(
                    onClick = onShareCard,
                    modifier = Modifier.testTag("hadith_card_share_${hadith.collection.id}_${hadith.number}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = "تصدير كبطاقة صورة",
                        tint = primary,
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(onClick = onAddToSrs) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = "إضافة للمراجعة المتباعدة",
                        tint = primary,
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = stringResource(R.string.copy_action),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = stringResource(R.string.share_action),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithChaptersBottomSheet(
    collection: HadithCollection,
    chapters: List<HadithChapterSummary>,
    selectedBookNumber: Int?,
    onSelectBook: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var chapterQuery by remember { mutableStateOf("") }

    val filteredChapters = remember(chapters, chapterQuery) {
        val clean = normalizeArabicForSearch(chapterQuery)
        if (clean.isBlank()) chapters
        else chapters.filter {
            normalizeArabicForSearch(it.title).contains(clean, ignoreCase = true) ||
                it.bookNumber.toString() == clean ||
                it.bookNumber.toArabicDigits() == clean
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "أبواب وكتب ${collection.arabicLabel}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${chapters.size.toArabicDigits()} كتاباً وباباً للتصفية السريعة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selectedBookNumber != null) {
                    TextButton(
                        onClick = {
                            onSelectBook(null)
                            onDismiss()
                        }
                    ) {
                        Text("عرض الكل")
                    }
                }
            }

            OutlinedTextField(
                value = chapterQuery,
                onValueChange = { chapterQuery = it },
                placeholder = { Text("ابحث في أسماء الأبواب (مثال: الصلاة، الصيام، الأدب)...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (chapterQuery.isNotEmpty()) {
                        IconButton(onClick = { chapterQuery = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hadith_chapters_sheet_search")
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredChapters, key = { it.bookNumber }) { chapter ->
                    val isSelected = chapter.bookNumber == selectedBookNumber
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.2.dp else 0.6.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onSelectBook(chapter.bookNumber)
                                onDismiss()
                            }
                            .testTag("hadith_chapter_item_${chapter.bookNumber}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = chapter.bookNumber.toArabicDigits(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = chapter.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${chapter.count.toArabicDigits()} حديث",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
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

@Composable
fun HadithCollectionDownloadCard(
    collection: HadithCollection,
    isDownloading: Boolean,
    progressBytes: Long,
    totalBytes: Long,
    errorMessage: String?,
    onDownloadClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hadith_download_card_${collection.name}"),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(14.dp)
                        .size(34.dp)
                )
            }

            Text(
                text = "تحميل ${collection.arabicLabel} كاملاً",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = "يحتوي هذا الكتاب على جميع الأحاديث الصحيحة (${collection.approxCountLabel}) مع تصنيف الأبواب والكتب كاملة، وسيتم حفظه مرة واحدة على جهازك للقراءة والبحث السريع بدون إنترنت.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (isDownloading) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (totalBytes > 0L) {
                        val fraction = (progressBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                        val doneMb = String.format(Locale.US, "%.1f", progressBytes / (1024.0 * 1024.0))
                        val totalMb = String.format(Locale.US, "%.1f", totalBytes / (1024.0 * 1024.0))
                        Text(
                            text = "جاري التحميل... $doneMb / $totalMb MB",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                        val doneMb = String.format(Locale.US, "%.1f", progressBytes / (1024.0 * 1024.0))
                        Text(
                            text = if (progressBytes > 0L) "جاري التحميل... $doneMb MB" else "جاري الاتصال بالمصدر...",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else {
                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Button(
                    onClick = onDownloadClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("hadith_download_collection_button")
                ) {
                    Icon(
                        imageVector = if (errorMessage != null) Icons.Filled.Refresh else Icons.Filled.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (errorMessage != null) "إعادة محاولة التحميل" else "تحميل الكتاب الآن",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
