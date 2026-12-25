package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdhkarCategory
import com.example.data.model.DhikrEntry
import com.example.data.model.toArabicDigits
import com.example.ui.theme.AmiriFontFamily

internal fun adhkarCategoryIcon(category: AdhkarCategory): ImageVector = when (category) {
    AdhkarCategory.MORNING -> Icons.Filled.WbSunny
    AdhkarCategory.EVENING -> Icons.Filled.NightsStay
    AdhkarCategory.SLEEP -> Icons.Filled.Bedtime
    AdhkarCategory.WAKING_UP -> Icons.Filled.WbTwilight
    AdhkarCategory.AFTER_PRAYER -> Icons.Filled.Mosque
    AdhkarCategory.MOSQUE_WUDU -> Icons.Filled.WaterDrop
    AdhkarCategory.HOME_FOOD_CLOTHES -> Icons.Filled.Restaurant
    AdhkarCategory.TRAVEL -> Icons.Filled.Flight
    AdhkarCategory.DISTRESS_HEALING -> Icons.Filled.Healing
    AdhkarCategory.QURANIC_DUAS -> Icons.Filled.AutoStories
    AdhkarCategory.PROPHETIC_DUAS -> Icons.AutoMirrored.Filled.MenuBook
    AdhkarCategory.HISN_AL_MUSLIM -> Icons.Filled.Shield
}

@Composable
internal fun MosqueAdhkarHeroBanner(
    category: AdhkarCategory,
    itemCount: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onStart: () -> Unit
) {
    val skyColors = when (category) {
        AdhkarCategory.MORNING -> listOf(Color(0xFFF6C667), Color(0xFFFCE29E), Color(0xFF8768C7))
        AdhkarCategory.EVENING -> listOf(Color(0xFF43326E), Color(0xFF8B5FBF), Color(0xFFEC9F77))
        AdhkarCategory.SLEEP -> listOf(Color(0xFF1A162D), Color(0xFF2D254D), Color(0xFF4A3D7A))
        AdhkarCategory.WAKING_UP -> listOf(Color(0xFF5D468A), Color(0xFFE9A87C), Color(0xFFFCE2A6))
        AdhkarCategory.AFTER_PRAYER -> listOf(Color(0xFF2F284E), Color(0xFF5D4B9E), Color(0xFF9C89DC))
        AdhkarCategory.MOSQUE_WUDU -> listOf(Color(0xFF22334E), Color(0xFF4C6EA0), Color(0xFF8A7CC9))
        AdhkarCategory.HOME_FOOD_CLOTHES -> listOf(Color(0xFF332946), Color(0xFF6B538F), Color(0xFFD8A878))
        AdhkarCategory.TRAVEL -> listOf(Color(0xFF202A44), Color(0xFF4C5F94), Color(0xFF9F8CE0))
        AdhkarCategory.DISTRESS_HEALING -> listOf(Color(0xFF24243E), Color(0xFF524482), Color(0xFF8D78C9))
        AdhkarCategory.QURANIC_DUAS -> listOf(Color(0xFF1E2B3E), Color(0xFF46568A), Color(0xFFB49CE8))
        AdhkarCategory.PROPHETIC_DUAS -> listOf(Color(0xFF2E2244), Color(0xFF624999), Color(0xFFAC96EB))
        AdhkarCategory.HISN_AL_MUSLIM -> listOf(Color(0xFF231F36), Color(0xFF493D73), Color(0xFF7D6BC2))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(152.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onStart)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(brush = Brush.verticalGradient(colors = skyColors))
            drawCircle(
                color = Color(0xFFFFF3C4).copy(alpha = if (category == AdhkarCategory.SLEEP) 0.25f else 0.48f),
                radius = size.height * 0.42f,
                center = Offset(size.width * 0.46f, size.height * 0.44f)
            )
            val backHill = Path().apply {
                moveTo(0f, size.height * 0.72f)
                quadraticTo(size.width * 0.28f, size.height * 0.50f, size.width * 0.56f, size.height * 0.68f)
                quadraticTo(size.width * 0.80f, size.height * 0.54f, size.width, size.height * 0.66f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(backHill, color = Color(0xFF3E3460).copy(alpha = 0.55f))

            val domeCenterX = size.width * 0.48f
            val baseY = size.height * 0.70f
            val mosqueColor = Color(0xFF28213E).copy(alpha = 0.86f)
            drawCircle(
                color = mosqueColor,
                radius = size.height * 0.16f,
                center = Offset(domeCenterX, baseY - size.height * 0.02f)
            )
            drawRect(
                color = mosqueColor,
                topLeft = Offset(domeCenterX - size.height * 0.22f, baseY - size.height * 0.02f),
                size = Size(size.height * 0.44f, size.height * 0.16f)
            )
            drawRect(
                color = mosqueColor,
                topLeft = Offset(domeCenterX + size.height * 0.24f, baseY - size.height * 0.34f),
                size = Size(size.height * 0.06f, size.height * 0.46f)
            )

            val frontHill = Path().apply {
                moveTo(0f, size.height * 0.82f)
                quadraticTo(size.width * 0.35f, size.height * 0.64f, size.width * 0.70f, size.height * 0.80f)
                quadraticTo(size.width * 0.88f, size.height * 0.73f, size.width, size.height * 0.82f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(frontHill, color = Color(0xFF1D1A2B).copy(alpha = 0.72f))

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0xD612101A))
                )
            )
        }

        // Count pill at top-start
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.Black.copy(alpha = 0.38f),
            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.22f)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        ) {
            Text(
                text = "${itemCount.toArabicDigits()} ذكراً",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        IconButton(
            onClick = onPrev,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 4.dp)
                .size(48.dp)
        ) {
            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.36f)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "القسم السابق",
                    tint = Color.White,
                    modifier = Modifier.padding(4.dp)
                )
            }
        }
        IconButton(
            onClick = onNext,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 4.dp)
                .size(48.dp)
        ) {
            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.36f)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "القسم التالي",
                    tint = Color.White,
                    modifier = Modifier.padding(4.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.arabicLabel,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = category.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFE6E1F2),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                onClick = onStart,
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF1F1C2C).copy(alpha = 0.90f),
                border = BorderStroke(0.8.dp, Color(0xFFBBA8FA).copy(alpha = 0.72f))
            ) {
                Text(
                    text = "ابدأ",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFE0D5FF),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
internal fun AdhkarCategoryGridCard(
    category: AdhkarCategory,
    totalCount: Int,
    completedCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAllDone = totalCount > 0 && completedCount == totalCount
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isSelected || isAllDone) 1.1.dp else 0.7.dp,
            color = when {
                isSelected -> MaterialTheme.colorScheme.primary
                isAllDone -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier.testTag("adhkar_grid_${category.name}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = adhkarCategoryIcon(category),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Text(
                text = category.arabicLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isAllDone) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            ) {
                Text(
                    text = if (completedCount > 0) {
                        "${completedCount.toArabicDigits()} / ${totalCount.toArabicDigits()}"
                    } else {
                        totalCount.toArabicDigits()
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isAllDone) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
internal fun AdhkarCategoryListRow(
    category: AdhkarCategory,
    totalCount: Int,
    completedCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 1.1.dp else 0.6.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("adhkar_row_${category.name}")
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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = adhkarCategoryIcon(category),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.arabicLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = category.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = if (completedCount > 0) {
                        "${completedCount.toArabicDigits()}/${totalCount.toArabicDigits()}"
                    } else {
                        totalCount.toArabicDigits()
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
internal fun DhikrItemCard(
    entry: DhikrEntry,
    currentCount: Int,
    isDone: Boolean,
    isFavorite: Boolean,
    showCategoryBadge: Boolean = false,
    onTapCount: () -> Unit,
    onToggleFavorite: () -> Unit,
    onResetItem: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val remaining = (entry.targetCount - currentCount).coerceAtLeast(0)
    val fraction = (currentCount.toFloat() / entry.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dhikr_card_${entry.id}"),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (isDone) 1.2.dp else 0.7.dp,
            color = if (isDone) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isDone, onClick = onTapCount)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (entry.title.isNotBlank()) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (showCategoryBadge) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                        ) {
                            Text(
                                text = entry.category.arabicLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("dhikr_fav_${entry.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = entry.text,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = AmiriFontFamily,
                    fontSize = 19.sp,
                    lineHeight = 31.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Start
            )

            if (entry.virtue.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = entry.virtue,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.reference,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("dhikr_copy_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "نسخ الذكر",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("dhikr_share_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "مشاركة الذكر",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    if (currentCount > 0) {
                        IconButton(onClick = onResetItem) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "تصفير العدّاد",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(2.dp))

                    Surface(
                        onClick = { if (!isDone) onTapCount() },
                        shape = CircleShape,
                        color = if (isDone) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("dhikr_counter_${entry.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "مكتمل",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else {
                                Text(
                                    text = remaining.toArabicDigits(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdhkarEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
