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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AchievementBadge
import com.example.domain.AppUserMode
import com.example.domain.DailyProgressRecord
import com.example.domain.formatMultiplicationEquation
import com.example.ui.HomeUiState
import com.example.ui.components.MathHeroMascot
import com.example.ui.components.TableMasteryVisualizationCard
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DelayAmber
import com.example.ui.theme.EmeraldFast
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.AppContentWidth
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressDashboardScreen(
    state: HomeUiState,
    onFocusTableClick: (Int) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val report = state.readinessReport
    val today = state.todayProgress ?: DailyProgressRecord(dateKey = "اليوم")
    val minTable = if (state.excludeTableOneInTraining) 2 else 1
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Mastery & Speed, 1 = Daily Progress & Badges
    var selectedTable by remember(state.weakestTable) {
        mutableIntStateOf(state.weakestTable?.table ?: minTable)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.statusBars),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = AppContentWidth.standard)
                    .testTag("progress_dashboard_screen"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MathHeroMascot(size = 48.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "خريطة الإتقان والنتائج",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Surface(
                            color = RoyalSapphire.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clickable(onClick = onOpenHistory)
                                .testTag("open_history_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = RoyalSapphire, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("السجل (${state.sessionResults.size})", style = MaterialTheme.typography.labelLarge, color = RoyalSapphire)
                            }
                        }
                    }
                }

                // Segmented Sub-View Switcher (Eliminates long scrolling)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedSection == 0,
                            onClick = { selectedSection = 0 },
                            label = { Text("خريطة الإتقان والسرعة") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mastery_subtab_chart"),
                        )
                        FilterChip(
                            selected = selectedSection == 1,
                            onClick = { selectedSection = 1 },
                            label = { Text("التقدّم اليومي والشارات") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mastery_subtab_progress"),
                        )
                    }
                }

                if (selectedSection == 0) {
                    item {
                        TableMasteryVisualizationCard(
                            summaries = state.tableSummaries,
                            selectedTable = selectedTable,
                            excludeTableOne = state.excludeTableOneInTraining,
                            onSelectTable = { selectedTable = it },
                            onTrainTable = onFocusTableClick,
                        )
                    }
                }

                if (selectedSection == 0) {
                    // "Did the app help me?" Kid-friendly Speed Impact Card
                    item {
                    val improved = report.overallSpeedImprovementPercent
                    val bannerColors = if (improved > 0) {
                        listOf(Color(0xFF065F46), EmeraldFast)
                    } else {
                        listOf(MidnightSapphire, RoyalSapphire)
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_impact_card"),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(bannerColors))
                                .padding(16.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = ChampionshipGold)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "هل ساعدني التطبيق؟",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                    if (improved != 0) {
                                        Surface(
                                            color = ChampionshipGold,
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Text(
                                                text = if (improved > 0) "أسرع +$improved% ⚡" else "$improved%",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MidnightSapphire,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = report.appImpactVerdict,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
                }

                // Teacher / Supervisor Diagnostic Card when AppUserMode.TEACHER is active
                if (state.userMode == AppUserMode.TEACHER) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("teacher_diagnostic_summary_card"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, RoyalSapphire.copy(alpha = 0.45f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.School, contentDescription = null, tint = RoyalSapphire)
                                        Spacer(Modifier.width(6.dp))
                                        Text("تقرير المعلم / المشرف", style = MaterialTheme.typography.titleMedium)
                                    }
                                    TextButton(onClick = onOpenSettings) {
                                        Text("إعدادات المسابقة")
                                    }
                                }
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "متوسط السرعة الشفهية: %.2fث • المكافئ الورقي (+%.1fث): %.2fث/مسألة • حد التأهل: %d%%",
                                        report.oralAvgSec,
                                        report.handwritingMarginSec,
                                        report.effectivePaperAvgSec,
                                        state.passThresholdPercent,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = if (report.recommendedFocusTables.isNotEmpty()) {
                                        "الجداول التي تستدعي تدخلاً فورياً: ${report.recommendedFocusTables.joinToString(" ، ")}"
                                    } else {
                                        "لا توجد جداول متعثرة مرصودة حتى الآن."
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (report.recommendedFocusTables.isNotEmpty()) DelayAmber else EmeraldFast,
                                )
                            }
                        }
                    }
                }

                if (selectedSection == 1) {
                    // Kid-friendly Readiness & Stars Card
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("readiness_report_card"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, ChampionshipGold.copy(alpha = 0.55f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Star, contentDescription = null, tint = DelayAmber)
                                        Spacer(Modifier.width(6.dp))
                                        Text("نجومك وجاهزيتك للتحدي", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Surface(
                                        color = EmeraldFast.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text(
                                            text = report.readinessSummaryLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldFast,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }

                                Text(
                                    text = report.personalizedMessage,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.testTag("personalized_motivation_text"),
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    HeroMetricBox("نجوم الإنجاز ⭐", "${report.achievementPercent}%", RoyalSapphire, Modifier.weight(1f))
                                    HeroMetricBox("جاهزية التحدي 🚀", "${report.competitionReadinessPercent}%", DelayAmber, Modifier.weight(1f))
                                    HeroMetricBox("فرصة الكأس 🏆", "${report.winProbabilityPercent}%", EmeraldFast, Modifier.weight(1f))
                                }

                                if (report.recommendedFocusTables.isNotEmpty()) {
                                    Text(
                                        text = "جداول سأساعدك في تسريعها الآن:",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = RoyalSapphire,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        report.recommendedFocusTables.forEach { table ->
                                            AssistChip(
                                                onClick = { onFocusTableClick(table) },
                                                label = { Text("درّبني على جدول $table") },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                },
                                                modifier = Modifier.testTag("focus_table_chip_$table"),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedSection == 1) {
                    // Daily Progress Tracker (نسبة التقدم اليومي)
                    item {
                        Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_progress_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = RoyalSapphire, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تقدّمك اليومي (هدف اليوم: ٢٠ مسألة)", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    text = "${today.dailyGoalProgressPercent}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = EmeraldFast,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }

                            LinearProgressIndicator(
                                progress = { today.dailyGoalProgressPercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp)),
                                color = EmeraldFast,
                            )

                            Text(
                                text = String.format(
                                    Locale.US,
                                    "اليوم: حللت %d مسألة • الدقة %d%% • متوسط سرعتك %.1f ث",
                                    today.questionsAnswered,
                                    today.accuracyPercent,
                                    today.avgTimeSec,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            if (state.dailyProgress.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(state.dailyProgress.take(7), key = { it.dateKey }) { day ->
                                        Surface(
                                            color = if (day.dailyGoalProgressPercent >= 100) {
                                                EmeraldFast.copy(alpha = 0.14f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (day.dailyGoalProgressPercent >= 100) EmeraldFast else MaterialTheme.colorScheme.outline,
                                            ),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Text(day.dateKey.takeLast(5), style = MaterialTheme.typography.labelSmall)
                                                Text(
                                                    "${day.dailyGoalProgressPercent}%",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = RoyalSapphire,
                                                    fontWeight = FontWeight.ExtraBold,
                                                )
                                                Text(
                                                    "${day.questionsAnswered} مسألة • ${day.accuracyPercent}%",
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
                }
                }

                if (selectedSection == 0) {
                    // Per-Question & Per-Table Speed Improvement Breakdown
                    item {
                        Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("speed_improvement_breakdown_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = DelayAmber)
                                Spacer(Modifier.width(6.dp))
                                Text("تحسّن سرعتك في كل جدول وكل مسألة", style = MaterialTheme.typography.titleMedium)
                            }

                            if (report.topImprovedFacts.isNotEmpty()) {
                                Text(
                                    text = "مسائل أصبحت أسرع فيها ⚡:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldFast,
                                )
                                report.topImprovedFacts.forEach { fact ->
                                    Surface(
                                        color = EmeraldFast.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = formatMultiplicationEquation(
                                                    fact.a,
                                                    fact.b,
                                                    arabicNumeralsEnabled = state.arabicNumeralsEnabled,
                                                    showEquals = false,
                                                ),
                                                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr),
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                            Text(
                                                text = String.format(
                                                    Locale.US,
                                                    "من %.1fث ⬅ %.1fث (أسرع %d%%)",
                                                    fact.firstTimeSec,
                                                    fact.latestTimeSec,
                                                    fact.improvementPercent,
                                                ),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = EmeraldFast,
                                            )
                                        }
                                    }
                                }
                            }

                            val practicedTables = state.tableSummaries.filter { it.table >= minTable && it.attempts > 0 }
                            if (practicedTables.isEmpty()) {
                                Text(
                                    text = "أكمل جولة تدريب أو تحدّي ليظهر هنا قياس تحسن سرعتك في كل جدول.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                practicedTables.forEach { table ->
                                    val imp = table.speedImprovementPercent
                                    val impColor = when {
                                        imp > 0 -> EmeraldFast
                                        imp < 0 -> CrimsonError
                                        else -> RoyalSapphire
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onFocusTableClick(table.table) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("جدول ${table.table}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(64.dp))
                                        Text(
                                            text = if (table.baselineAvgTimeMs > 0L) {
                                                String.format(
                                                    Locale.US,
                                                    "%.1fث ⬅ %.1fث",
                                                    table.baselineAvgTimeMs / 1000f,
                                                    table.latestAvgTimeMs / 1000f,
                                                )
                                            } else {
                                                String.format(Locale.US, "المتوسط %.1fث", table.avgTimeSec)
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Surface(
                                            color = impColor.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(8.dp),
                                        ) {
                                            Text(
                                                text = when {
                                                    imp > 0 -> "+$imp% أسرع"
                                                    imp < 0 -> "$imp%"
                                                    else -> "ثابت"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = impColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                    item {
                        TextButton(
                            onClick = onOpenAnalytics,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_full_analytics_button"),
                        ) {
                            Text("عرض تفاصيل المسائل وطرق الحفظ الكاملة (١–١٢)")
                        }
                    }
                }

                if (selectedSection == 1) {
                    // Achievement Badges Strip
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "شارات الأبطال (${state.earnedBadges.size} / ${AchievementBadge.entries.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AchievementBadge.entries, key = { it.id }) { badge ->
                                val isEarned = badge in state.earnedBadges
                                Surface(
                                    color = if (isEarned) ChampionshipGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isEarned) ChampionshipGold else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier
                                        .width(120.dp)
                                        .alpha(if (isEarned) 1f else 0.55f),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(badge.emoji, fontSize = 24.sp)
                                        Text(
                                            text = badge.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (isEarned) "حصلت عليها ✓" else "تنتظرك",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isEarned) EmeraldFast else MaterialTheme.colorScheme.onSurfaceVariant,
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
}

@Composable
private fun HeroMetricBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.1f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
