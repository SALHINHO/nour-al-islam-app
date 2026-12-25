package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.KhatmaDailyMode
import com.example.data.model.KhatmaPlan
import com.example.data.model.KhatmaPlanSummary
import com.example.data.model.KhatmaPlannerCalculator
import com.example.data.model.toArabicDigits

@Composable
fun KhatmaQuickEntryBanner(
    plan: KhatmaPlan,
    summary: KhatmaPlanSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.primaryContainer
    val surface = MaterialTheme.colorScheme.surface

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag("quick_tool_khatma_planner"),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.42f)),
        color = surface
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            container.copy(alpha = 0.36f),
                            surface,
                            container.copy(alpha = 0.14f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(48.dp)
                ) {
                    val trackColor = primary.copy(alpha = 0.18f)
                    Canvas(modifier = Modifier.size(48.dp)) {
                        val strokePx = 4.5.dp.toPx()
                        val inset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = primary,
                            startAngle = -90f,
                            sweepAngle = 360f * summary.progressFraction,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "${summary.progressPercent.toArabicDigits()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = primary
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "خطة ختمة القرآن الكريم",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = primary
                    )
                    Text(
                        text = "الورد اليومي: ${summary.dailyPages.toArabicDigits()} صفحة • ص ${summary.todayTargetFromPage.toArabicDigits()}–${summary.todayTargetToPage.toArabicDigits()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (summary.isKhatmaComplete) {
                            "اكتملت الختمة — اضغط لبدء ختمة جديدة"
                        } else {
                            "الإنجاز المتوقع: ${summary.expectedCompletionDateLabel}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (summary.isCompletedToday) "مُنجز ✓" else "خطة",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun KhatmaHeroProgressCard(
    plan: KhatmaPlan,
    summary: KhatmaPlanSummary
) {
    val primary = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.primaryContainer
    val surface = MaterialTheme.colorScheme.surface

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("khatma_hero_progress_card"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.45f)),
        tonalElevation = 4.dp,
        color = surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            container.copy(alpha = 0.38f),
                            surface,
                            container.copy(alpha = 0.14f)
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Progress Ring
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(104.dp)
                ) {
                    val trackColor = primary.copy(alpha = 0.16f)
                    Canvas(modifier = Modifier.size(104.dp)) {
                        val strokePx = 9.dp.toPx()
                        val inset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = primary,
                            startAngle = -90f,
                            sweepAngle = 360f * summary.progressFraction,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${summary.progressPercent.toArabicDigits()}%",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = primary
                        )
                        Text(
                            text = "مكتمل",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = plan.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = primary
                    )
                    Text(
                        text = "صفحة ${summary.currentPage.toArabicDigits()} من ٦٠٤",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "الجزء ${summary.currentJuz.toArabicDigits()} من ٣٠ • متبقٍ ${summary.remainingPages.toArabicDigits()} صفحة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "بدأت في: ${summary.startDateLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Expected Completion Date Banner
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("khatma_expected_date_card"),
                shape = RoundedCornerShape(16.dp),
                color = primary.copy(alpha = 0.12f),
                border = BorderStroke(0.8.dp, primary.copy(alpha = 0.35f))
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
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "تاريخ الإنجاز المتوقع",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = summary.expectedCompletionDateLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = primary,
                                modifier = Modifier.testTag("khatma_expected_date_text")
                            )
                        }
                    }

                    if (!summary.isKhatmaComplete) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = "${summary.daysRemaining.toArabicDigits()} يوم",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Stats Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                KhatmaMetricPill(
                    icon = Icons.Filled.LocalFireDepartment,
                    value = "${plan.streakDays.toArabicDigits()} يوم",
                    label = "متتالية"
                )
                KhatmaMetricPill(
                    icon = Icons.Filled.EventAvailable,
                    value = plan.completedDaysCount.toArabicDigits(),
                    label = "أيام منجزة"
                )
                KhatmaMetricPill(
                    icon = Icons.Filled.EmojiEvents,
                    value = plan.completedKhatmasCount.toArabicDigits(),
                    label = "ختمات مكتملة"
                )
            }
        }
    }
}

@Composable
private fun KhatmaMetricPill(
    icon: ImageVector,
    value: String,
    label: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun KhatmaTodayWirdCard(
    plan: KhatmaPlan,
    summary: KhatmaPlanSummary,
    onCompleteToday: () -> Unit,
    onPageChange: (Int) -> Unit,
    onContinueReading: () -> Unit,
    onStartNewKhatma: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ورد اليوم",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = primary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (summary.isCompletedToday || summary.isKhatmaComplete) {
                        primary.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Text(
                        text = when {
                            summary.isKhatmaComplete -> "ختمة مكتملة ✓"
                            summary.isCompletedToday -> "تم الإنجاز ✓"
                            else -> "الجزء ${summary.todayTargetJuz.toArabicDigits()}"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (summary.isCompletedToday || summary.isKhatmaComplete) {
                            primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (summary.isKhatmaComplete) {
                            "أتممت قراءة المصحف الشريف كاملاً (٦٠٤ صفحة)"
                        } else {
                            "من صفحة ${summary.todayTargetFromPage.toArabicDigits()} إلى صفحة ${summary.todayTargetToPage.toArabicDigits()}"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("khatma_today_wird_range")
                    )
                    Text(
                        text = "${summary.dailyPages.toArabicDigits()} صفحة • نحو ${summary.dailyAyahs.toArabicDigits()} آية • ${summary.dailyJuzFormatted} جزء يومياً",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (plan.divideByPrayers && !summary.isKhatmaComplete) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "توزيع الورد بعد الصلوات الخمس:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        summary.prayerSplit.forEach { (prayerLabel, pagesCount) ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = prayerLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${pagesCount.toArabicDigits()} ص",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Primary action
            if (summary.isKhatmaComplete) {
                Button(
                    onClick = onStartNewKhatma,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("khatma_start_new_button")
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("بدء ختمة جديدة")
                }
            } else {
                Button(
                    onClick = onCompleteToday,
                    enabled = !summary.isCompletedToday,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("khatma_complete_today_wird_button")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (summary.isCompletedToday) "تم إنجاز ورد اليوم ✓" else "إتمام ورد اليوم"
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Fine current page adjuster
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تحديث الصفحة يدوياً:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onPageChange((summary.currentPage - 1).coerceAtLeast(1)) },
                        modifier = Modifier.testTag("khatma_planner_page_minus")
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "إنقاص الصفحة")
                    }
                    Text(
                        text = "${summary.currentPage.toArabicDigits()} / ٦٠٤",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = primary,
                        modifier = Modifier.testTag("khatma_planner_page_text")
                    )
                    IconButton(
                        onClick = { onPageChange((summary.currentPage + 1).coerceAtMost(KhatmaPlannerCalculator.TOTAL_PAGES)) },
                        modifier = Modifier.testTag("khatma_planner_page_plus")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "زيادة الصفحة")
                    }
                }
            }

            OutlinedButton(
                onClick = onContinueReading,
                border = BorderStroke(1.dp, primary.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("khatma_planner_continue_reading_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("متابعة القراءة في المصحف")
            }
        }
    }
}

@Composable
fun KhatmaGoalConfigCard(
    plan: KhatmaPlan,
    summary: KhatmaPlanSummary,
    onSelectMode: (KhatmaDailyMode) -> Unit,
    onSelectTargetDays: (Int) -> Unit,
    onSelectCustomDailyPages: (Int) -> Unit,
    onToggleDivideByPrayers: (Boolean) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "تحديد الورد اليومي والمدة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KhatmaDailyMode.entries.forEach { mode ->
                    val selected = summary.mode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMode(mode) },
                        label = {
                            Text(
                                text = mode.arabicLabel,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("khatma_mode_${mode.name}")
                    )
                }
            }

            if (summary.mode == KhatmaDailyMode.BY_DURATION) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(7, 15, 30, 60, 90).forEach { days ->
                        val selected = plan.targetDays == days
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTargetDays(days) },
                            label = { Text("${days.toArabicDigits()} يوم") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("khatma_plan_days_$days")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مدة الختمة المخصصة:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onSelectTargetDays((plan.targetDays - 1).coerceAtLeast(3)) },
                            modifier = Modifier.testTag("khatma_days_minus")
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "إنقاص الأيام")
                        }
                        Text(
                            text = "${plan.targetDays.toArabicDigits()} يوماً",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = primary
                        )
                        IconButton(
                            onClick = { onSelectTargetDays((plan.targetDays + 1).coerceAtMost(365)) },
                            modifier = Modifier.testTag("khatma_days_plus")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "زيادة الأيام")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        5 to "ربع جزء (٥ ص)",
                        10 to "نصف جزء (١٠ ص)",
                        20 to "جزء (٢٠ ص)",
                        40 to "جزءان (٤٠ ص)"
                    ).forEach { (pages, label) ->
                        val selected = plan.customDailyPages == pages
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCustomDailyPages(pages) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("khatma_daily_preset_$pages")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "عدد الصفحات يومياً:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onSelectCustomDailyPages((plan.customDailyPages - 1).coerceAtLeast(1)) },
                            modifier = Modifier.testTag("khatma_daily_pages_minus")
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "إنقاص الصفحات")
                        }
                        Text(
                            text = "${plan.customDailyPages.toArabicDigits()} صفحة",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = primary
                        )
                        IconButton(
                            onClick = { onSelectCustomDailyPages((plan.customDailyPages + 1).coerceAtMost(100)) },
                            modifier = Modifier.testTag("khatma_daily_pages_plus")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "زيادة الصفحات")
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "توزيع الورد بعد الصلوات الخمس",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "تقسيم تلقائي مريح لصفحات اليوم على الفروض",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = plan.divideByPrayers,
                    onCheckedChange = onToggleDivideByPrayers,
                    modifier = Modifier.testTag("khatma_divide_prayers_switch")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KhatmaJuzTrackerCard(
    summary: KhatmaPlanSummary,
    onSelectJuz: (Int) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تتبع الأجزاء الثلاثين",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = primary
                )
                Text(
                    text = "اضغط على أي جزء للانتقال إليه",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 5
            ) {
                for (juz in 1..KhatmaPlannerCalculator.TOTAL_JUZ) {
                    val isDone = summary.isKhatmaComplete || juz < summary.currentJuz
                    val isCurrent = !summary.isKhatmaComplete && juz == summary.currentJuz
                    Surface(
                        onClick = { onSelectJuz(juz) },
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isDone -> primary
                            isCurrent -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = if (isCurrent) BorderStroke(1.5.dp, primary) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("khatma_juz_chip_$juz")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = juz.toArabicDigits(),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    isDone -> MaterialTheme.colorScheme.onPrimary
                                    isCurrent -> primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
