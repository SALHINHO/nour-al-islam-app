package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.AlafasyOfflineLibraryState
import com.example.data.local.QuranLineSpacing
import com.example.data.model.ALAFASY_RECITER_ID
import com.example.data.model.ReciterOption
import com.example.data.model.toArabicDigits
import com.example.notifications.PrayerNotificationScheduler

private const val DEVELOPER_INSTAGRAM_HANDLE = "bit_by_bit_tech1"
private const val DEVELOPER_INSTAGRAM_URL =
    "https://www.instagram.com/bit_by_bit_tech1?jplx=MTl0dW83NTVyOWl6OQ=="

@Composable
fun SettingsScreen(
    isDarkMode: Boolean,
    autoNextSurah: Boolean,
    appNotificationsEnabled: Boolean,
    fridayKahfAlertEnabled: Boolean = true,
    prePrayerReminderMinutes: Int = 5,
    tasbihHapticEnabled: Boolean = true,
    isMushafMode: Boolean,
    lineSpacing: QuranLineSpacing,
    isReadingNightMode: Boolean,
    alafasyLibraryState: AlafasyOfflineLibraryState,
    reciters: List<ReciterOption>,
    selectedReciterId: String,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleAutoNextSurah: () -> Unit,
    onToggleMushafMode: () -> Unit,
    onSelectLineSpacing: (QuranLineSpacing) -> Unit,
    onToggleReadingNightMode: () -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetFridayKahfAlertEnabled: (Boolean) -> Unit = {},
    onSelectPrePrayerReminderMinutes: (Int) -> Unit = {},
    onToggleTasbihHaptic: () -> Unit = {},
    onOpenStorageManager: () -> Unit = {},
    onOpenPrayerSettings: () -> Unit = {},
    onOpenWidgetStudio: () -> Unit = {},
    onRetryAlafasySync: () -> Unit,
    onPauseAlafasySync: () -> Unit,
    onSelectReciter: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showReciterDialog by remember { mutableStateOf(false) }

    val currentReciter = reciters.find { it.id == selectedReciterId } ?: reciters.first()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetNotificationsEnabled(true)
            onShowMessage("تم تفعيل إشعارات التطبيق")
        } else {
            onSetNotificationsEnabled(false)
            onShowMessage("تم رفض إذن الإشعارات من النظام")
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
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back_action),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "إعدادات التطبيق",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Quran & Offline Reading
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "إعدادات المصحف والتلاوة",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        title = "وضع المصحف المتصل",
                        subtitle = "عرض صفحات القرآن الكريم بنص متصل على غرار المصحف الشريف مع الضغط على أي آية للتفسير أو التلاوة",
                        checked = isMushafMode,
                        onCheckedChange = {
                            onToggleMushafMode()
                            onShowMessage(
                                if (!isMushafMode) "تم تفعيل وضع المصحف المتصل"
                                else "تم التبديل إلى عرض الآيات المفصلة"
                            )
                        },
                        switchTestTag = "settings_mushaf_mode_switch"
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    SettingsSwitchRow(
                        icon = Icons.Filled.AutoMode,
                        title = "الانتقال التلقائي بين السور",
                        subtitle = "الانتقال تلقائياً إلى السورة التالية عند إتمام قراءة أو سماع السورة الحالية",
                        checked = autoNextSurah,
                        onCheckedChange = {
                            onToggleAutoNextSurah()
                            onShowMessage(
                                if (!autoNextSurah) "تم تفعيل الانتقال التلقائي بين السور"
                                else "تم إيقاف الانتقال التلقائي بين السور"
                            )
                        },
                        switchTestTag = "settings_auto_next_surah_switch"
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    SettingsSwitchRow(
                        icon = Icons.Filled.DarkMode,
                        title = "الوضع الليلي المخصص لقراءة القرآن",
                        subtitle = "خلفية داكنة هادئة وحبر عاجي مريح للعين داخل واجهة قراءة المصحف",
                        checked = isReadingNightMode,
                        onCheckedChange = {
                            onToggleReadingNightMode()
                            onShowMessage(
                                if (!isReadingNightMode) "تم تفعيل الوضع الليلي لقراءة القرآن"
                                else "تم تفعيل الوضع النهاري لقراءة القرآن"
                            )
                        },
                        switchTestTag = "settings_reading_night_mode_switch"
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.UnfoldMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "تباعد الأسطر في المصحف",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "اختر المسافة الرأسية بين أسطر الآيات لتسهيل القراءة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuranLineSpacing.entries.forEach { spacing ->
                                val selected = spacing == lineSpacing
                                Surface(
                                    onClick = {
                                        onSelectLineSpacing(spacing)
                                        onShowMessage("تباعد السطور: ${spacing.arabicLabel}")
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    border = if (selected) null else BorderStroke(
                                        0.8.dp,
                                        MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_line_spacing_${spacing.level}")
                                ) {
                                    Text(
                                        text = spacing.arabicLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showReciterDialog = true }
                            .padding(vertical = 6.dp)
                            .testTag("settings_reciter_row"),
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
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "القارئ المختار",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = currentReciter.arabicName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = "تغيير",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenStorageManager() }
                            .padding(vertical = 8.dp)
                            .testTag("settings_storage_manager_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "إدارة التخزين وتحميل القراء (${reciters.size.toArabicDigits()} قارئاً)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "عداد الآيات المحمّلة، Wi-Fi افتراضياً، وحذف الصوتيات",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "فتح",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val progressFraction = (alafasyLibraryState.downloadedAyahs.toFloat() /
                            alafasyLibraryState.totalAyahs.coerceAtLeast(1)).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "تلاوة الشيخ مشاري العفاسي الكاملة",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (alafasyLibraryState.isComplete) {
                                    "مكتملة ١١٤/١١٤"
                                } else {
                                    "${alafasyLibraryState.downloadedSurahs.toArabicDigits()}/${alafasyLibraryState.totalSurahs.toArabicDigits()} سورة"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = when {
                                alafasyLibraryState.isComplete ->
                                    "جميع سور وآيات القرآن الكريم بصوت الشيخ مشاري العفاسي متاحة وجاهزة. باقي القراء تُحفظ آياتهم تلقائياً بعد أول استماع."
                                alafasyLibraryState.isSyncing ->
                                    "جاري تحميل تلاوة الشيخ مشاري العفاسي تلقائياً في الخلفية (${alafasyLibraryState.downloadedAyahs.toArabicDigits()} من ${alafasyLibraryState.totalAyahs.toArabicDigits()} آية)..."
                                alafasyLibraryState.isPaused ->
                                    "تم إيقاف تحميل تلاوة الشيخ مشاري العفاسي مؤقتاً (${alafasyLibraryState.downloadedAyahs.toArabicDigits()} من ${alafasyLibraryState.totalAyahs.toArabicDigits()} آية)."
                                alafasyLibraryState.waitingForNetwork ->
                                    "بانتظار توفر الاتصال لاستكمال تحميل باقي سور الشيخ مشاري العفاسي."
                                else ->
                                    "يتم حفظ تلاوة الشيخ مشاري العفاسي كاملة تلقائياً للاستماع في أي وقت."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!alafasyLibraryState.isComplete) {
                            if (alafasyLibraryState.isSyncing) {
                                OutlinedButton(
                                    onClick = {
                                        onPauseAlafasySync()
                                        onShowMessage("تم إيقاف تحميل العفاسي مؤقتاً")
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("settings_pause_alafasy_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Pause,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("إيقاف التحميل", style = MaterialTheme.typography.labelMedium)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        onRetryAlafasySync()
                                        onShowMessage("تم استئناف تحميل العفاسي")
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("settings_resume_alafasy_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("استئناف التحميل", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // Section 2: Notifications & Theme
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "الإشعارات والمظهر",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    SettingsSwitchRow(
                        icon = Icons.Filled.Notifications,
                        title = "إشعارات مواقيت الصلاة",
                        subtitle = null,
                        checked = appNotificationsEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    onSetNotificationsEnabled(true)
                                    onShowMessage("تم تفعيل إشعارات مواقيت الصلاة")
                                } else {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                onSetNotificationsEnabled(enable)
                                onShowMessage(
                                    if (enable) "تم تفعيل إشعارات مواقيت الصلاة"
                                    else "تم إلغاء إشعارات مواقيت الصلاة"
                                )
                            }
                        },
                        switchTestTag = "settings_notifications_switch"
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "تنبيه هادئ قبل الصلاة",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "تذكير صامت للاستعداد قبل دخول وقت الأذان",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                0 to "إيقاف",
                                5 to "٥ دقائق",
                                10 to "١٠ دقائق"
                            ).forEach { (minutes, label) ->
                                val selected = prePrayerReminderMinutes == minutes
                                Surface(
                                    onClick = {
                                        onSelectPrePrayerReminderMinutes(minutes)
                                        onShowMessage(
                                            if (minutes == 0) "تم إيقاف التنبيه المسبق"
                                            else "سيصلك تنبيه هادئ قبل الصلاة بـ $label"
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    border = if (selected) null else BorderStroke(
                                        0.8.dp,
                                        MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_pre_prayer_${minutes}m")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenPrayerSettings() }
                            .padding(vertical = 8.dp)
                            .testTag("settings_prayer_settings_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "حساب مواقيت الصلاة والتنبيهات",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "طريقة الحساب، المذهب، تصحيح الدقائق، وتخصيص كل صلاة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "فتح",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenWidgetStudio() }
                            .padding(vertical = 8.dp)
                            .testTag("settings_widget_studio_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "استوديو الويدجت والتخصيص",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "الخلفيات، الخط، ساعة اليوم، المسبحة التفاعلية، وأذكار اليوم",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "فتح",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        title = "تنبيه سورة الكهف يوم الجمعة",
                        subtitle = "تذكير أسبوعي كل جمعة الساعة ٩ صباحاً",
                        checked = fridayKahfAlertEnabled,
                        onCheckedChange = { enable ->
                            onSetFridayKahfAlertEnabled(enable)
                            onShowMessage(
                                if (enable) "تم تفعيل تنبيه سورة الكهف يوم الجمعة"
                                else "تم إيقاف تنبيه سورة الكهف"
                            )
                        },
                        switchTestTag = "settings_friday_kahf_switch"
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    OutlinedButton(
                        onClick = {
                            if (!PrayerNotificationScheduler.areNotificationsGranted(context) &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val posted = PrayerNotificationScheduler.postTestAdhanNotification(context)
                                onShowMessage(
                                    if (posted) "تم إرسال إشعار تجريبي للتحقق من الصوت والتنبيه"
                                    else "تعذر إرسال الإشعار. يرجى تفعيل صلاحية الإشعارات."
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_test_notification_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("اختبار الإشعار / الأذان")
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    val notifGranted = PrayerNotificationScheduler.areNotificationsGranted(context)
                    val exactGranted = PrayerNotificationScheduler.canScheduleExactAlarms(context)
                    val batteryIgnored = PrayerNotificationScheduler.isIgnoringBatteryOptimizations(context)

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_diagnostics_card"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "فحص سريع للصلاحيات والبطارية",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            DiagnosticStatusRow(
                                label = "صلاحية الإشعارات",
                                ok = notifGranted,
                                actionLabel = if (notifGranted) "مفعّل" else "تفعيل",
                                onAction = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        runCatching {
                                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                            }
                                            context.startActivity(intent)
                                        }.onFailure {
                                            onShowMessage("تعذر فتح إعدادات الإشعارات")
                                        }
                                    }
                                },
                                testTag = "diag_notif_row"
                            )
                            DiagnosticStatusRow(
                                label = "التنبيهات الدقيقة للأذان",
                                ok = exactGranted,
                                actionLabel = if (exactGranted) "مفعّل" else "ضبط",
                                onAction = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        runCatching {
                                            val intent = Intent(
                                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                                Uri.parse("package:${context.packageName}")
                                            )
                                            context.startActivity(intent)
                                        }.onFailure {
                                            onShowMessage("تعذر فتح إعدادات التنبيهات الدقيقة")
                                        }
                                    }
                                },
                                testTag = "diag_exact_alarm_row"
                            )
                            DiagnosticStatusRow(
                                label = "استثناء توفير البطارية",
                                ok = batteryIgnored,
                                actionLabel = if (batteryIgnored) "مفعّل" else "إعدادات",
                                onAction = {
                                    runCatching {
                                        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                        context.startActivity(intent)
                                    }.onFailure {
                                        onShowMessage("تعذر فتح إعدادات البطارية")
                                    }
                                },
                                testTag = "diag_battery_row"
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    SettingsSwitchRow(
                        icon = Icons.Filled.Vibration,
                        title = "اهتزاز خفيف عند التسبيح",
                        subtitle = "استجابة لمسية هادئة مع كل ضغطة في عدّاد التسبيح",
                        checked = tasbihHapticEnabled,
                        onCheckedChange = { onToggleTasbihHaptic() },
                        switchTestTag = "settings_tasbih_haptic_switch"
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    SettingsSwitchRow(
                        icon = Icons.Filled.DarkMode,
                        title = "الوضع الليلي",
                        subtitle = "مظهر زمردي داكن مريح للقراءة الليلية",
                        checked = isDarkMode,
                        onCheckedChange = { onToggleTheme() },
                        switchTestTag = "settings_dark_mode_switch"
                    )
                }
            }

            // Section 3: Contact Developer & Instagram
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("developer_contact_card"),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "التواصل مع المطور",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = "للاقتراحات، الملاحظات، أو الإبلاغ عن أي مشكلة يمكنك التواصل مباشرة عبر حساب المطور على إنستغرام:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "حساب إنستغرام",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "@$DEVELOPER_INSTAGRAM_HANDLE",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(DEVELOPER_INSTAGRAM_HANDLE))
                                    onShowMessage("تم نسخ اسم الحساب: $DEVELOPER_INSTAGRAM_HANDLE")
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("copy_instagram_handle_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "نسخ اسم حساب إنستغرام",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val opened = runCatching {
                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(DEVELOPER_INSTAGRAM_URL)
                                    )
                                    context.startActivity(intent)
                                }.isSuccess
                                if (!opened) {
                                    onShowMessage("تعذر فتح الرابط. الحساب: @$DEVELOPER_INSTAGRAM_HANDLE")
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("instagram_contact_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "فتح حساب إنستغرام",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(DEVELOPER_INSTAGRAM_URL))
                                onShowMessage("تم نسخ رابط حساب المطور")
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text("نسخ الرابط", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(72.dp))
        }
    }

    if (showReciterDialog) {
        AlertDialog(
            onDismissRequest = { showReciterDialog = false },
            title = {
                Column {
                    Text("اختر القارئ", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = com.example.data.model.HAFS_RIWAYAH_LABEL,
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
                                            "تلاوة كاملة جاهزة (${alafasyLibraryState.downloadedSurahs.toArabicDigits()}/${alafasyLibraryState.totalSurahs.toArabicDigits()} سورة جاهزة)"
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
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(switchTestTag)
        )
    }
}

@Composable
private fun DiagnosticStatusRow(
    label: String,
    ok: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = if (ok) "مفعّل" else "يحتاج ضبط",
                tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        TextButton(
            onClick = onAction,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
    }
}
