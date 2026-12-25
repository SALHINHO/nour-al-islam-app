package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.widgets.NoorWidgetUpdater
import com.example.widgets.WidgetContentProvider
import com.example.widgets.WidgetFontScale
import com.example.widgets.WidgetMidnightScheduler
import com.example.widgets.WidgetPreferences
import com.example.widgets.WidgetThemeStyle
import com.example.widgets.WidgetVisualRenderer
import kotlinx.coroutines.launch

@Composable
fun WidgetStudioScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val initial = remember { WidgetPreferences.getCustomization(context) }
    var selectedTheme by remember { mutableStateOf(initial.theme) }
    var selectedScale by remember { mutableStateOf(initial.fontScale) }
    var isRefreshing by remember { mutableStateOf(false) }

    val palette = remember(selectedTheme) { WidgetVisualRenderer.paletteFor(selectedTheme) }
    val cardBg = remember(selectedTheme) {
        when (selectedTheme) {
            WidgetThemeStyle.DARK -> Color(0xFF1A1920)
            WidgetThemeStyle.TRANSPARENT -> Color(0x551A1924)
            WidgetThemeStyle.LIGHT -> Color(0xFFF3EFFB)
            WidgetThemeStyle.ISLAMIC_PATTERN -> Color(0xFF181425)
        }
    }
    val cardBorder = Color(palette.accent).copy(alpha = 0.42f)

    val clockPreview = remember(selectedTheme) {
        WidgetVisualRenderer.renderLuxuryClockHero(
            context = context,
            timeText = "10:31",
            arabicDayName = "الجمعة",
            theme = selectedTheme
        ).asImageBitmap()
    }
    val arcPreview = remember(selectedTheme) {
        WidgetVisualRenderer.renderCircularPrayerArc(
            context = context,
            prayerName = "المغرب",
            remainingText = "02:16",
            progressFraction = 0.68f,
            theme = selectedTheme
        ).asImageBitmap()
    }
    val timelinePreview = remember(selectedTheme) {
        WidgetVisualRenderer.renderPrayerTimelineStrip(
            context = context,
            prayers = listOf(
                Triple("Fajr", "الفجر", "04:55"),
                Triple("Dhuhr", "الظهر", "12:12"),
                Triple("Asr", "العصر", "15:24"),
                Triple("Maghrib", "المغرب", "17:48"),
                Triple("Isha", "العشاء", "19:18")
            ),
            activeKey = "Maghrib",
            theme = selectedTheme
        ).asImageBitmap()
    }
    val patternPreview = remember(selectedTheme) {
        if (selectedTheme == WidgetThemeStyle.ISLAMIC_PATTERN) {
            WidgetVisualRenderer.renderIslamicPatternBitmap(theme = selectedTheme).asImageBitmap()
        } else null
    }

    val sampleAyah = remember { WidgetContentProvider.ayahOfDay() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("widget_studio_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("widget_studio_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع"
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "استوديو الويدجت",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "خصص المظهر وحجم الخط لجميع ويدجت الشاشة الرئيسية",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Filled.Widgets,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }

        // Theme selector
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "خلفية الويدجت",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WidgetThemeStyle.entries.forEach { theme ->
                        val active = theme == selectedTheme
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedTheme = theme
                                    WidgetPreferences.setTheme(context, theme)
                                    scope.launch { NoorWidgetUpdater.refreshAllWidgets(context) }
                                }
                                .testTag("widget_theme_${theme.storageKey}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = theme.arabicLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "حجم الخط داخل الويدجت",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WidgetFontScale.entries.forEach { scale ->
                        val active = scale == selectedScale
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedScale = scale
                                    WidgetPreferences.setFontScale(context, scale)
                                    scope.launch { NoorWidgetUpdater.refreshAllWidgets(context) }
                                }
                                .testTag("widget_scale_${scale.storageKey}")
                        ) {
                            Text(
                                text = scale.arabicLabel,
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Live preview section
        Text(
            text = "معاينة حية للتصاميم",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Luxury Clock Preview
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                patternPreview?.let {
                    Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        bitmap = clockPreview,
                        contentDescription = "معاينة ساعة اليوم",
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentScale = ContentScale.Fit
                    )
                    Text(
                        text = "١٣ رجب ١٤٤٨  |  ٢٣ ديسمبر ٢٠٢٦",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(palette.secondaryText)
                    )
                }
            }
        }

        // Circular Prayer Ring + Ayah Preview
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(156.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    patternPreview?.let {
                        Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                    Image(
                        bitmap = arcPreview,
                        contentDescription = "معاينة حلقة الصلاة القادمة",
                        modifier = Modifier
                            .size(132.dp)
                            .padding(6.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(156.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    patternPreview?.let {
                        Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "آية اليوم",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(palette.accent),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = sampleAyah.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = MaterialTheme.typography.bodyMedium.fontSize * selectedScale.multiplier
                            ),
                            color = Color(palette.primaryText),
                            textAlign = TextAlign.Center,
                            maxLines = 3
                        )
                        Text(
                            text = "سورة ${sampleAyah.surahName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(palette.secondaryText)
                        )
                    }
                }
            }
        }

        // Timeline strip preview
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                patternPreview?.let {
                    Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
                Image(
                    bitmap = timelinePreview,
                    contentDescription = "معاينة شريط الصلوات",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        // Catalog list of all available widgets
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "الويدجت المتوفرة على الشاشة الرئيسية (١٤ ويدجت)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "اضغط مطولاً على الشاشة الرئيسية ثم اختر «أدوات / Widgets» لإضافة:\n" +
                        "• القرآن: آية اليوم (نسخ ومشاركة)، الورد اليومي، شريط إنجاز الختمة\n" +
                        "• الحديث: حديث اليوم المختصر مع الشرح، سُنة مهجورة ونصيحة\n" +
                        "• الذكر التفاعلي: المسبحة التفاعلية، أذكار الصباح والمساء الذكية\n" +
                        "• المواقيت والساعة: ساعة اليوم، حلقة الصلاة القادمة، شريط الصلوات، تذكير الصيام، شاشة القفل",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight * 1.35f
                )
            }
        }

        Button(
            onClick = {
                isRefreshing = true
                WidgetPreferences.setTheme(context, selectedTheme)
                WidgetPreferences.setFontScale(context, selectedScale)
                WidgetMidnightScheduler.ensureScheduled(context)
                scope.launch {
                    NoorWidgetUpdater.refreshAllWidgets(context)
                    isRefreshing = false
                    onShowMessage("تم تطبيق التصميم وتحديث كل الويدجت")
                }
            },
            enabled = !isRefreshing,
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(vertical = 14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("widget_studio_apply_button")
        ) {
            Icon(imageVector = Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isRefreshing) "جارٍ التحديث..." else "تطبيق وتحديث كل الويدجت الآن",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
    }
}
