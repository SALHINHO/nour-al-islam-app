package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmiriFontFamily
import com.example.util.ShareCardContent
import com.example.util.ShareCardGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ShareCardPreviewDialog(
    content: ShareCardContent,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var isExporting by remember { mutableStateOf(false) }

    val cardBg = Brush.linearGradient(
        listOf(
            Color(0xFF0A0C0B),
            Color(0xFF141815),
            Color(0xFF080909)
        )
    )
    val gold = Color(0xFFD9B86A)
    val ivory = Color(0xFFF8F3E6)
    val mutedGold = Color(0xFFC4B696)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "بطاقة مشاركة جاهزة",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, gold),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_card_preview_surface")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(cardBg)
                            .padding(16.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.8.dp, gold.copy(alpha = 0.55f)),
                            color = Color.Transparent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = content.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = gold,
                                    textAlign = TextAlign.Center
                                )
                                HorizontalDivider(
                                    modifier = Modifier.fillMaxWidth(0.45f),
                                    color = gold.copy(alpha = 0.5f)
                                )
                                Text(
                                    text = content.mainText,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 19.sp,
                                        lineHeight = 32.sp
                                    ),
                                    color = ivory,
                                    textAlign = TextAlign.Center
                                )
                                if (content.noteText.isNotBlank()) {
                                    HorizontalDivider(
                                        modifier = Modifier.fillMaxWidth(0.3f),
                                        color = gold.copy(alpha = 0.35f)
                                    )
                                    Text(
                                        text = content.noteText,
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                                        color = mutedGold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (content.source.isNotBlank()) {
                                    Text(
                                        text = content.source,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = gold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "✦ نور الإسلام ✦",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mutedGold.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (!isExporting) {
                                isExporting = true
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        ShareCardGenerator.exportAndShareCard(context, content)
                                    }
                                    isExporting = false
                                    if (result.isSuccess) {
                                        onShowMessage("تم تجهيز بطاقة الصورة للمشاركة")
                                    } else {
                                        onShowMessage("تعذر تصدير الصورة حالياً. يمكنك نسخ النص بدلاً من ذلك.")
                                    }
                                }
                            }
                        },
                        enabled = !isExporting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_card_export_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isExporting) "جاري التصدير..." else "مشاركة الصورة")
                    }

                    OutlinedButton(
                        onClick = {
                            val text = buildString {
                                append(content.mainText)
                                if (content.noteText.isNotBlank()) {
                                    append("\n\n")
                                    append(content.noteText)
                                }
                                if (content.source.isNotBlank()) {
                                    append("\n(${content.source})")
                                }
                            }
                            clipboard.setText(AnnotatedString(text))
                            onShowMessage("تم نسخ النص إلى الحافظة")
                        },
                        modifier = Modifier.testTag("share_card_copy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "نسخ النص",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )
}
