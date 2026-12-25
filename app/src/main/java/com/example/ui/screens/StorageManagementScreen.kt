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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.ReciterDownloadWorker
import com.example.data.model.ReciterOption
import com.example.data.model.ReciterStorageStats
import com.example.data.model.TOTAL_QURAN_AYAHS
import com.example.data.model.toArabicDigits

@Composable
fun StorageManagementScreen(
    reciters: List<ReciterOption>,
    statsMap: Map<String, ReciterStorageStats>,
    wifiOnlyDownloads: Boolean,
    onBack: () -> Unit,
    onRefreshStats: () -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onStartOrResumeReciterDownload: (reciterId: String, allowCellular: Boolean) -> Unit,
    onPauseReciterDownload: (reciterId: String) -> Unit,
    onDeleteReciterAudio: (reciterId: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var reciterPendingDelete by remember { mutableStateOf<ReciterOption?>(null) }
    var reciterPendingCellularConfirm by remember { mutableStateOf<ReciterOption?>(null) }

    LaunchedEffect(Unit) {
        onRefreshStats()
    }

    val totalBytesUsed = remember(statsMap) {
        statsMap.values.sumOf { it.sizeBytes }
    }
    val totalMbFormatted = remember(totalBytesUsed) {
        String.format(java.util.Locale.US, "%.1f", totalBytesUsed / (1024.0 * 1024.0))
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
                        .testTag("storage_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back_action),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Storage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "إدارة التخزين والقراء",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("storage_management_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "إجمالي مساحة التلاوات المحفوظة",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${reciters.size.toArabicDigits()} قراء متاحين للتحميل",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "$totalMbFormatted MB",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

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
                                    imageVector = Icons.Filled.Wifi,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "التحميل عبر Wi-Fi فقط (افتراضياً)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "لحماية باقة بيانات الجوال أثناء تنزيل المصحف",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = wifiOnlyDownloads,
                                onCheckedChange = { enabled ->
                                    onToggleWifiOnly(enabled)
                                    onShowMessage(
                                        if (enabled) "تم تفعيل التحميل عبر Wi-Fi فقط"
                                        else "تم السماح بالتحميل عبر بيانات الجوال"
                                    )
                                },
                                modifier = Modifier.testTag("storage_wifi_only_switch")
                            )
                        }
                    }
                }
            }

            items(reciters, key = { it.id }) { reciter ->
                val stats = statsMap[reciter.id] ?: ReciterStorageStats(reciterId = reciter.id)
                val progress = (stats.downloadedAyahs.toFloat() / stats.totalAyahs.coerceAtLeast(1)).coerceIn(0f, 1f)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("storage_reciter_card_${reciter.id}"),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = reciter.arabicName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (reciter.isCalmForKids) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                        ) {
                                            Text(
                                                text = "هادئ للحفظ",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append("${stats.downloadedAyahs} / ${TOTAL_QURAN_AYAHS} آية")
                                        if (stats.sizeBytes > 0L) append(" • ${stats.sizeMbFormatted} MB")
                                        if (reciter.isSurahOnly) append(" • ملفات سور كاملة")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (stats.isComplete) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "مكتمل",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary
                        )

                        val statusText = when {
                            stats.isComplete -> "مكتمل بالكامل (${stats.downloadedSurahs.toArabicDigits()}/١١٤ سورة)"
                            stats.isDownloading -> "جاري التحميل في الخلفية..."
                            stats.waitingForWifi -> "بانتظار شبكة Wi-Fi لاستئناف الناقص"
                            stats.isPaused -> "متوقف مؤقتاً — يمكنك استئناف الناقص"
                            stats.downloadedAyahs > 0 -> "محمّل جزئياً — جاهز للاستئناف"
                            else -> "غير محمّل بالكامل بعد"
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when {
                                stats.isDownloading -> {
                                    OutlinedButton(
                                        onClick = {
                                            onPauseReciterDownload(reciter.id)
                                            onShowMessage("تم إيقاف تحميل ${reciter.arabicName}")
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("storage_pause_${reciter.id}")
                                    ) {
                                        Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("إيقاف مؤقت", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                !stats.isComplete -> {
                                    Button(
                                        onClick = {
                                            val onCellular = ReciterDownloadWorker.isOnCellularOnly(context)
                                            if (onCellular && wifiOnlyDownloads) {
                                                reciterPendingCellularConfirm = reciter
                                            } else {
                                                onStartOrResumeReciterDownload(reciter.id, !wifiOnlyDownloads)
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("storage_download_${reciter.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (stats.downloadedAyahs > 0) Icons.Filled.PlayArrow else Icons.Filled.CloudDownload,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (stats.downloadedAyahs > 0) "استئناف الناقص" else "تحميل",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                                else -> {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }

                            if (stats.sizeBytes > 0L) {
                                OutlinedButton(
                                    onClick = { reciterPendingDelete = reciter },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                    modifier = Modifier.testTag("storage_delete_${reciter.id}")
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("حذف", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    reciterPendingCellularConfirm?.let { reciter ->
        AlertDialog(
            onDismissRequest = { reciterPendingCellularConfirm = null },
            title = { Text("تنبيه بيانات الجوال") },
            text = {
                Text(
                    "أنت متصل حالياً ببيانات الجوال وليس بشبكة Wi-Fi. تحميل تلاوات الشيخ ${reciter.arabicName} قد يستهلك قدراً كبيراً من باقتك. هل تريد المتابعة عبر بيانات الجوال؟"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        reciterPendingCellularConfirm = null
                        onStartOrResumeReciterDownload(reciter.id, true)
                        onShowMessage("بدأ تحميل ${reciter.arabicName} عبر بيانات الجوال")
                    },
                    modifier = Modifier.testTag("confirm_cellular_download_button")
                ) {
                    Text("متابعة بالبيانات")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        reciterPendingCellularConfirm = null
                        onStartOrResumeReciterDownload(reciter.id, false)
                        onShowMessage("سيبدأ التحميل تلقائياً عند الاتصال بـ Wi-Fi")
                    }
                ) {
                    Text("انتظار Wi-Fi")
                }
            }
        )
    }

    reciterPendingDelete?.let { reciter ->
        AlertDialog(
            onDismissRequest = { reciterPendingDelete = null },
            title = { Text("حذف تلاوات الشيخ") },
            text = {
                Text("هل أنت متأكد من حذف الملفات الصوتية المحفوظة للشيخ ${reciter.arabicName} لتوفير مساحة التخزين؟ يمكنك إعادة تحميلها في أي وقت.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        reciterPendingDelete = null
                        onDeleteReciterAudio(reciter.id)
                        onShowMessage("تم حذف صوت الشيخ ${reciter.arabicName}")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_reciter_button")
                ) {
                    Text("حذف الملفات")
                }
            },
            dismissButton = {
                TextButton(onClick = { reciterPendingDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}
