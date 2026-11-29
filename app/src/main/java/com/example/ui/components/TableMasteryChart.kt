package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.PatternStatus
import com.example.domain.TableSummary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DelayAmber
import com.example.ui.theme.EmeraldFast
import com.example.ui.theme.RoyalSapphire

/**
 * Custom Canvas bar chart + per-table mastery progress bars for tables 2–12 (or 1–12),
 * helping the student immediately visualize which tables are mastered vs need practice.
 */
@Composable
fun TableMasteryVisualizationCard(
    summaries: List<TableSummary>,
    selectedTable: Int,
    excludeTableOne: Boolean,
    onSelectTable: (Int) -> Unit,
    onTrainTable: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayedSummaries = remember(summaries, excludeTableOne) {
        summaries.filter { !excludeTableOne || it.table >= 2 }
    }
    var showAllBarsList by remember { mutableStateOf(true) }
    val needPracticeTables = remember(displayedSummaries) {
        displayedSummaries.filter { it.masteryPercent < 80 }
            .sortedBy { it.masteryPercent }
            .take(3)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("table_mastery_chart"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = RoyalSapphire,
                    )
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text(
                            text = if (excludeTableOne) {
                                "نسبة إتقان كل جدول (٢–١٢)"
                            } else {
                                "نسبة إتقان كل جدول (١–١٢)"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "الخط المتقطع يمثل هدف الإتقان (٨٠٪) — اضغط أي جدول لاختياره",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(
                    onClick = { showAllBarsList = !showAllBarsList },
                    modifier = Modifier.testTag("toggle_mastery_bars_button"),
                ) {
                    Text(if (showAllBarsList) "إخفاء التفاصيل" else "عرض الأشرطة")
                }
            }

            // Custom Canvas vertical mastery chart
            MasteryCanvasBarChart(
                summaries = displayedSummaries,
                selectedTable = selectedTable,
                onSelectTable = onSelectTable,
            )

            // Color legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                LegendDot(color = EmeraldFast, label = "متقن ٨٠٪+")
                LegendDot(color = RoyalSapphire, label = "جيد ٥٠–٧٩٪")
                LegendDot(color = DelayAmber, label = "بطيء ٢٥–٤٩٪")
                LegendDot(color = CrimsonError, label = "يحتاج تدريب")
            }

            // Quick focus pills for lowest mastery tables
            if (needPracticeTables.isNotEmpty()) {
                Surface(
                    color = DelayAmber.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val weakest = needPracticeTables.first()
                        Text(
                            text = "أولوية التدريب: جدول ${weakest.table} (${weakest.masteryPercent}٪)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            color = RoyalSapphire,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clickable { onTrainTable(weakest.table) }
                                .testTag("chart_train_weakest_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "تدريب الجدول",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = "درّبني",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            // Detailed horizontal progress bars per table
            if (showAllBarsList) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    displayedSummaries.forEach { summary ->
                        val unseenColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        val barColor = masteryColor(summary, unseenColor)
                        val isSelected = summary.table == selectedTable
                        val animatedProgress by animateFloatAsState(
                            targetValue = (summary.masteryPercent / 100f).coerceIn(0f, 1f),
                            animationSpec = tween(durationMillis = 350),
                            label = "mastery_bar_${summary.table}",
                        )
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectTable(summary.table) }
                                .testTag("mastery_row_${summary.table}"),
                            color = if (isSelected) {
                                barColor.copy(alpha = 0.12f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = if (isSelected) BorderStroke(1.5.dp, barColor) else null,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "جدول ${summary.table}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(64.dp),
                                )
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp)),
                                    color = barColor,
                                    trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                )
                                Text(
                                    text = "${summary.masteryPercent}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = barColor,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.width(42.dp),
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
fun CompactMasteryMiniChart(
    summaries: List<TableSummary>,
    excludeTableOne: Boolean,
    onOpenAnalytics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayed = remember(summaries, excludeTableOne) {
        summaries.filter { !excludeTableOne || it.table >= 2 }
    }
    val masteredCount = displayed.count { it.masteryPercent >= 80 }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onOpenAnalytics() }
            .testTag("home_mastery_mini_chart"),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = RoyalSapphire,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "خريطة إتقان الجداول ($masteredCount/${displayed.size} متقن)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "التفاصيل ←",
                    style = MaterialTheme.typography.labelMedium,
                    color = RoyalSapphire,
                    fontWeight = FontWeight.Bold,
                )
            }
            MasteryCanvasBarChart(
                summaries = displayed,
                selectedTable = null,
                onSelectTable = { onOpenAnalytics() },
                chartHeightDp = 76,
            )
        }
    }
}

@Composable
private fun MasteryCanvasBarChart(
    summaries: List<TableSummary>,
    selectedTable: Int?,
    onSelectTable: (Int) -> Unit,
    chartHeightDp: Int = 128,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val targetLineColor = EmeraldFast.copy(alpha = 0.7f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val unseenColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeightDp.dp)
                    .padding(horizontal = 4.dp),
            ) {
                val count = summaries.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.58f).coerceAtLeast(10f)
                val bottomY = size.height
                val corner = CornerRadius(barWidth / 3f, barWidth / 3f)

                // Horizontal reference grid lines (25%, 50%, 100%)
                listOf(0.25f, 0.50f, 1.0f).forEach { level ->
                    val y = bottomY * (1f - level)
                    drawLine(
                        color = gridColor.copy(alpha = 0.45f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                // 80% Mastery goal dashed line
                val goalY = bottomY * (1f - 0.80f)
                drawLine(
                    color = targetLineColor,
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                )

                summaries.forEachIndexed { index, summary ->
                    val left = index * slotWidth + (slotWidth - barWidth) / 2f
                    // Background track
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, bottomY),
                        cornerRadius = corner,
                    )

                    val fraction = (summary.masteryPercent / 100f).coerceIn(0f, 1f)
                    val visualFraction = if (summary.attempts > 0) fraction.coerceAtLeast(0.08f) else 0.04f
                    val barHeight = bottomY * visualFraction
                    val barTop = bottomY - barHeight
                    val barColor = masteryColor(summary, unseenColor)

                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(left, barTop),
                        size = Size(barWidth, barHeight),
                        cornerRadius = corner,
                    )

                    if (selectedTable == summary.table) {
                        drawRoundRect(
                            color = barColor.copy(alpha = 0.28f),
                            topLeft = Offset(left - 3.dp.toPx(), 0f),
                            size = Size(barWidth + 6.dp.toPx(), bottomY),
                            cornerRadius = corner,
                        )
                    }
                }
            }

            // Tappable X-axis table labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                summaries.forEach { summary ->
                    val isSelected = selectedTable == summary.table
                    val labelColor = if (isSelected) {
                        masteryColor(summary, unseenColor)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectTable(summary.table) }
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "×${summary.table}",
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                            color = labelColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun masteryColor(summary: TableSummary, unseenColor: Color): Color = when {
    summary.attempts == 0 || summary.status == PatternStatus.UNSEEN -> unseenColor
    summary.masteryPercent >= 80 && summary.status != PatternStatus.NEEDS_WORK -> EmeraldFast
    summary.masteryPercent >= 50 -> RoyalSapphire
    summary.masteryPercent >= 25 || summary.status == PatternStatus.DELAYED -> DelayAmber
    else -> CrimsonError
}
