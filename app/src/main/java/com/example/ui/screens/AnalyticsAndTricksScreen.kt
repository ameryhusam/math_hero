package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.MemoryTricksEngine
import com.example.domain.PatternStatus
import com.example.domain.canonicalFactKey
import com.example.domain.formatMultiplicationEquation
import com.example.ui.HomeUiState
import com.example.ui.components.TableMasteryVisualizationCard
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DelayAmber
import com.example.ui.theme.EmeraldFast
import com.example.ui.theme.AppContentWidth
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsAndTricksScreen(
    state: HomeUiState,
    onTrainTable: (Int) -> Unit,
    onBack: () -> Unit,
) {
    var selectedTable by remember {
        mutableIntStateOf(state.weakestTable?.table ?: 7)
    }

    val tableFacts = remember(selectedTable, state.factStats) {
        (1..12).map { b ->
            val stat = state.factStats[canonicalFactKey(selectedTable, b)]
            b to stat
        }
    }

    val tableSummary = state.tableSummaries.firstOrNull { it.table == selectedTable }
    val fastestTable = state.tableSummaries
        .filter { it.attempts > 0 }
        .minByOrNull { it.avgTimeMs }
    val slowestTable = state.tableSummaries
        .filter { it.attempts > 0 }
        .maxByOrNull { it.avgTimeMs }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = AppContentWidth.standard),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("analytics_back_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.btn_back))
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.nav_analytics),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }

                // Fastest vs Slowest Pattern KPI Summary
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PatternKpiCard(
                            title = "أسرع جدول ⚡",
                            value = fastestTable?.let {
                                String.format(Locale.US, "جدول %d (%.1f ث)", it.table, it.avgTimeSec)
                            } ?: "لا توجد بيانات بعد",
                            accent = EmeraldFast,
                            icon = Icons.Rounded.Bolt,
                            modifier = Modifier.weight(1f),
                        )
                        PatternKpiCard(
                            title = "أبطأ نمط 🐢",
                            value = slowestTable?.let {
                                String.format(Locale.US, "جدول %d (%.1f ث)", it.table, it.avgTimeSec)
                            } ?: "لا توجد بيانات بعد",
                            accent = DelayAmber,
                            icon = Icons.Rounded.Warning,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Custom Canvas Bar Chart + Per-Table Mastery Progress Bars
                item {
                    TableMasteryVisualizationCard(
                        summaries = state.tableSummaries,
                        selectedTable = selectedTable,
                        excludeTableOne = state.excludeTableOneInTraining,
                        onSelectTable = { selectedTable = it },
                        onTrainTable = onTrainTable,
                    )
                }

                // 1..12 Interactive Table Grid
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "اختر جدولاً لعرض سرعة التذكر وطرق التبسيط",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            FlowRow(
                                maxItemsInEachRow = 4,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                state.tableSummaries.forEach { summary ->
                                    val color = statusColor(summary.status)
                                    val isSelected = summary.table == selectedTable
                                    Surface(
                                        modifier = Modifier
                                            .width(72.dp)
                                            .clickable { selectedTable = summary.table }
                                            .testTag("table_tile_${summary.table}"),
                                        color = if (isSelected) {
                                            color.copy(alpha = 0.22f)
                                        } else {
                                            color.copy(alpha = 0.08f)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) color else color.copy(alpha = 0.35f),
                                        ),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(
                                                text = "×${summary.table}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = color,
                                            )
                                            Text(
                                                text = if (summary.attempts > 0) {
                                                    String.format(Locale.US, "%.1fث", summary.avgTimeSec)
                                                } else {
                                                    "—"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Selected Table Train CTA
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "تفاصيل جدول $selectedTable (${tableSummary?.status?.arabicLabel ?: "جديد"})",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                if (tableSummary != null && tableSummary.attempts > 0) {
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "الإتقان: %d%% • الدقة: %d%% • المتوسط: %.1f ث • أخطاء: %d",
                                            tableSummary.masteryPercent,
                                            tableSummary.accuracyPercent,
                                            tableSummary.avgTimeSec,
                                            tableSummary.wrongCount,
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                } else {
                                    Text(
                                        text = "اضغط تدريب لاختبار سرعتك في جدول $selectedTable",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { onTrainTable(selectedTable) },
                                modifier = Modifier.testTag("train_selected_table_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("درّبني")
                            }
                        }
                    }
                }

                // Fact-by-fact breakdown + Memory Simplification Tricks
                items(tableFacts, key = { it.first }) { (b, stat) ->
                    val trick = remember(selectedTable, b) {
                        MemoryTricksEngine.getTrick(selectedTable, b)
                    }
                    val status = stat?.status(state.delayThresholdMs) ?: PatternStatus.UNSEEN
                    val accent = statusColor(status)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = formatMultiplicationEquation(
                                            selectedTable,
                                            b,
                                            result = if (state.arabicNumeralsEnabled) {
                                                com.example.domain.toArabicDigits((selectedTable * b).toString())
                                            } else {
                                                (selectedTable * b).toString()
                                            },
                                            arabicNumeralsEnabled = state.arabicNumeralsEnabled,
                                        ),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            textDirection = TextDirection.Rtl,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Surface(
                                    color = accent.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = if (stat != null && stat.attempts > 0) {
                                            String.format(
                                                Locale.US,
                                                "%s • %.1f ث",
                                                status.arabicLabel,
                                                stat.avgTimeSec,
                                            )
                                        } else {
                                            status.arabicLabel
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Surface(
                                color = ChampionshipGold.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        Icons.Rounded.Lightbulb,
                                        contentDescription = null,
                                        tint = DelayAmber,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = trick.title,
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                        Text(
                                            text = "${trick.explanation}\n${trick.visualStep}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
}

@Composable
private fun PatternKpiCard(
    title: String,
    value: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(title, style = MaterialTheme.typography.labelLarge, color = accent)
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Start,
            )
        }
    }
}

@Composable
private fun statusColor(status: PatternStatus): Color = when (status) {
    PatternStatus.MASTERED -> EmeraldFast
    PatternStatus.FAST -> MaterialTheme.colorScheme.primary
    PatternStatus.DELAYED -> DelayAmber
    PatternStatus.NEEDS_WORK -> CrimsonError
    PatternStatus.UNSEEN -> MaterialTheme.colorScheme.onSurfaceVariant
}
