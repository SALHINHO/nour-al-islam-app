package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Accessibility equivalent of aria-busy="true" for Compose regions.
 * Announces busy state politely to TalkBack while data arrives and clears once complete.
 */
fun Modifier.busyRegion(
    isBusy: Boolean,
    statusLabel: String = "جاري التحميل"
): Modifier = this.semantics {
    if (isBusy) {
        liveRegion = LiveRegionMode.Polite
        stateDescription = statusLabel
    }
}

@Composable
private fun rememberSkeletonAlpha(): Float {
    val transition = rememberInfiniteTransition(label = "skeletonPulse")
    val alpha by transition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonAlpha"
    )
    return alpha
}

@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
    cornerRadius: Dp = 8.dp
) {
    val pulse = rememberSkeletonAlpha()
    Box(
        modifier = modifier
            .height(height)
            .alpha(pulse)
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    )
}

/**
 * Geometry-preserving skeleton matching SurahDirectoryCard layout while surahs load.
 */
@Composable
fun SurahListSkeleton(count: Int = 6) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .busyRegion(isBusy = true, statusLabel = "جاري تحميل قائمة السور")
            .testTag("surah_list_skeleton"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(count) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .rotate(45f)
                                    .alpha(rememberSkeletonAlpha())
                                    .background(
                                        MaterialTheme.colorScheme.surfaceContainerHighest,
                                        RoundedCornerShape(8.dp)
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SkeletonBlock(modifier = Modifier.fillMaxWidth(0.45f), height = 16.dp)
                            SkeletonBlock(modifier = Modifier.fillMaxWidth(0.65f), height = 12.dp)
                        }
                    }
                    SkeletonBlock(modifier = Modifier.width(48.dp), height = 24.dp, cornerRadius = 10.dp)
                }
            }
        }
    }
}

/**
 * Geometry-preserving skeleton matching Tafsir verse + commentary card layout.
 */
@Composable
fun TafsirCardSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .busyRegion(isBusy = true, statusLabel = "جاري تحميل التفسير")
            .testTag("tafsir_card_skeleton"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.35f), height = 14.dp)
                SkeletonBlock(modifier = Modifier.fillMaxWidth(), height = 22.dp)
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.82f), height = 22.dp)
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.42f), height = 15.dp)
                SkeletonBlock(modifier = Modifier.fillMaxWidth(), height = 14.dp)
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.95f), height = 14.dp)
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.76f), height = 14.dp)
            }
        }
    }
}

/**
 * Geometry-preserving skeleton lines matching Fatwa answer bubble before first chunk arrives.
 */
@Composable
fun FatwaAnswerSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .busyRegion(isBusy = true, statusLabel = "جاري صياغة الإجابة الشرعية")
            .testTag("fatwa_answer_skeleton"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SkeletonBlock(modifier = Modifier.fillMaxWidth(0.96f), height = 13.dp)
        SkeletonBlock(modifier = Modifier.fillMaxWidth(0.88f), height = 13.dp)
        SkeletonBlock(modifier = Modifier.fillMaxWidth(0.64f), height = 13.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 4.dp)
        ) {
            StatusSpinner(
                label = "جاري صياغة الإجابة الشرعية...",
                size = 14.dp
            )
            Text(
                text = "جاري صياغة الإجابة الشرعية...",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Accessible indeterminate spinner (Compose equivalent of spinner with role="status").
 */
@Composable
fun StatusSpinner(
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    CircularProgressIndicator(
        modifier = modifier
            .size(size)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
        strokeWidth = 2.dp,
        color = MaterialTheme.colorScheme.primary
    )
}
