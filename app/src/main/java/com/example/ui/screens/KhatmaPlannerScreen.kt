package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.KhatmaDailyMode
import com.example.data.model.KhatmaPlan
import com.example.data.model.KhatmaPlannerCalculator
import com.example.data.model.toArabicDigits
import com.example.ui.components.KhatmaGoalConfigCard
import com.example.ui.components.KhatmaHeroProgressCard
import com.example.ui.components.KhatmaJuzTrackerCard
import com.example.ui.components.KhatmaTodayWirdCard

@Composable
fun KhatmaPlannerScreen(
    plan: KhatmaPlan,
    onBack: () -> Unit,
    onContinueReading: () -> Unit,
    onSelectMode: (KhatmaDailyMode) -> Unit,
    onSelectTargetDays: (Int) -> Unit,
    onSelectCustomDailyPages: (Int) -> Unit,
    onToggleDivideByPrayers: (Boolean) -> Unit,
    onUpdateCurrentPage: (Int) -> Unit,
    onCompleteTodayWird: () -> Unit,
    onStartNewKhatma: (countAsCompleted: Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onBack() }

    val summary = remember(plan) {
        KhatmaPlannerCalculator.computeSummary(plan)
    }
    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("بدء ختمة جديدة") },
            text = {
                Text(
                    if (summary.isKhatmaComplete) {
                        "تقبّل الله منك! هل تريد بدء ختمة جديدة من الصفحة ١؟"
                    } else {
                        "سيتم إعادة التقدم إلى الصفحة ١ وبدء حساب تاريخ إنجاز جديد من اليوم. هل تريد المتابعة؟"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onStartNewKhatma(false)
                        onShowMessage("تم بدء ختمة جديدة من الصفحة ١")
                    },
                    modifier = Modifier.testTag("khatma_reset_confirm_button")
                ) {
                    Text("بدء ختمة جديدة")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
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
                    modifier = Modifier.testTag("khatma_planner_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back_action),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "خطة الختمة",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "تخطيط الورد اليومي وتاريخ الإنجاز المتوقع",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.testTag("khatma_planner_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = "بدء ختمة جديدة",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("khatma_planner_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                KhatmaHeroProgressCard(plan = plan, summary = summary)
            }

            item {
                KhatmaTodayWirdCard(
                    plan = plan,
                    summary = summary,
                    onCompleteToday = {
                        onCompleteTodayWird()
                        val willFinish = summary.todayTargetToPage >= KhatmaPlannerCalculator.TOTAL_PAGES
                        onShowMessage(
                            if (willFinish) "مبارك! أتممت ختمة القرآن الكريم، تقبّل الله منك"
                            else "تم إتمام ورد اليوم (حتى صفحة ${summary.todayTargetToPage.toArabicDigits()})"
                        )
                    },
                    onPageChange = onUpdateCurrentPage,
                    onContinueReading = onContinueReading,
                    onStartNewKhatma = {
                        onStartNewKhatma(false)
                        onShowMessage("تم بدء ختمة جديدة من الصفحة ١")
                    }
                )
            }

            item {
                KhatmaGoalConfigCard(
                    plan = plan,
                    summary = summary,
                    onSelectMode = onSelectMode,
                    onSelectTargetDays = onSelectTargetDays,
                    onSelectCustomDailyPages = onSelectCustomDailyPages,
                    onToggleDivideByPrayers = onToggleDivideByPrayers
                )
            }

            item {
                KhatmaJuzTrackerCard(
                    summary = summary,
                    onSelectJuz = { juz ->
                        val startPage = KhatmaPlannerCalculator.startPageForJuz(juz)
                        onUpdateCurrentPage(startPage)
                        onShowMessage("تم الانتقال إلى الجزء ${juz.toArabicDigits()} (صفحة ${startPage.toArabicDigits()})")
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(64.dp))
            }
        }
    }
}
