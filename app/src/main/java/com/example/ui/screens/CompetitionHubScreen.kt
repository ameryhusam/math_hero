package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.GameMode
import com.example.ui.HomeUiState
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.DelayAmber
import com.example.ui.theme.EmeraldFast
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.RoyalSapphire
import java.util.Locale

@Composable
fun CompetitionHubScreen(
    state: HomeUiState,
    onStartWrittenMode: (GameMode, Int?) -> Unit,
    onStartOralChallenge: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTrack by remember { mutableIntStateOf(0) } // 0 = All, 1 = Oral, 2 = Written, 3 = Final
    var showRulesExpanded by remember { mutableStateOf(false) }

    val passedCount = listOf(
        GameMode.ORAL_STAGE_1,
        GameMode.ORAL_STAGE_2,
        GameMode.ORAL_STAGE_3,
        GameMode.STAGE_1,
        GameMode.STAGE_2,
        GameMode.STAGE_3,
        GameMode.ORAL_CHALLENGE,
    ).count { it in state.passedStages }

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
                    .widthIn(max = 640.dp)
                    .testTag("competition_hub_screen"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Competition Arena Banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(MidnightSapphire, DeepIndigo, RoyalSapphire)))
                            .padding(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(28.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "ساحة مسابقة فيثاغورث",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                                Surface(
                                    color = ChampionshipGold.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = "$passedCount / 7 مجتاز",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ChampionshipGold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Text(
                                text = "تدرّج من الاختبار الشفهي السريع إلى التحدي الكتابي ثم التسميع النهائي لـ 5 جداول متتابعة!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                    }
                }

                // Track Filter Chips (so kids don't scroll endlessly)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            0 to "الكل",
                            1 to "الشفهي",
                            2 to "الكتابي",
                            3 to "النهائي",
                        ).forEach { (idx, label) ->
                            FilterChip(
                                selected = selectedTrack == idx,
                                onClick = { selectedTrack = idx },
                                label = { Text(label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("comp_filter_$idx"),
                            )
                        }
                    }
                }

                // Expandable Competition Announcement & Paper-vs-Oral Equivalency
                item {
                    CompetitionRulesNoticeCard(
                        expanded = showRulesExpanded,
                        passThresholdPercent = state.passThresholdPercent,
                        state = state,
                        onToggle = { showRulesExpanded = !showRulesExpanded },
                    )
                }

                // Phase 1: Oral-First Speed Stages
                if (selectedTrack == 0 || selectedTrack == 1) {
                    item {
                        CompetitionSectionHeader(
                            icon = Icons.Rounded.Mic,
                            title = "أولاً: الاختبار الشفهي السريع (انطق الإجابة)",
                        )
                    }
                    item {
                        val eq1 = state.readinessReport.stageEquivalents.getOrNull(0)
                        val eq2 = state.readinessReport.stageEquivalents.getOrNull(1)
                        val eq3 = state.readinessReport.stageEquivalents.getOrNull(2)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CompetitionStageCard(
                                title = "الاختبار الشفهي 1: ${state.stage1Questions} مسألة",
                                description = String.format(
                                    Locale.US,
                                    "هدف السرعة المكافئ للورقي: %dث (≤ %.1f ث/مسألة)",
                                    eq1?.oralTargetTotalSeconds ?: 52,
                                    eq1?.oralTargetPerQuestionSec ?: 5.2f,
                                ),
                                badgeText = "شفهي ${state.stage1Questions}",
                                isPassed = GameMode.ORAL_STAGE_1 in state.passedStages,
                                bestScoreText = bestScoreTextFor(state, GameMode.ORAL_STAGE_1),
                                accentColor = RoyalSapphire,
                                testTag = "start_oral_stage_1_button",
                                onClick = { onStartWrittenMode(GameMode.ORAL_STAGE_1, null) },
                            )
                            CompetitionStageCard(
                                title = "الاختبار الشفهي 2: ${state.stage2Questions} مسألة",
                                description = String.format(
                                    Locale.US,
                                    "هدف السرعة المكافئ للورقي: %dث (≤ %.1f ث/مسألة)",
                                    eq2?.oralTargetTotalSeconds ?: 44,
                                    eq2?.oralTargetPerQuestionSec ?: 2.2f,
                                ),
                                badgeText = "شفهي ${state.stage2Questions}",
                                isPassed = GameMode.ORAL_STAGE_2 in state.passedStages,
                                bestScoreText = bestScoreTextFor(state, GameMode.ORAL_STAGE_2),
                                accentColor = DelayAmber,
                                testTag = "start_oral_stage_2_button",
                                onClick = { onStartWrittenMode(GameMode.ORAL_STAGE_2, null) },
                            )
                            CompetitionStageCard(
                                title = "الاختبار الشفهي 3: ${state.stage3Questions} مسألة",
                                description = String.format(
                                    Locale.US,
                                    "هدف السرعة المكافئ للورقي: %dث (≤ %.1f ث/مسألة)",
                                    eq3?.oralTargetTotalSeconds ?: 36,
                                    eq3?.oralTargetPerQuestionSec ?: 1.2f,
                                ),
                                badgeText = "شفهي ${state.stage3Questions}",
                                isPassed = GameMode.ORAL_STAGE_3 in state.passedStages,
                                bestScoreText = bestScoreTextFor(state, GameMode.ORAL_STAGE_3),
                                accentColor = EmeraldFast,
                                testTag = "start_oral_stage_3_button",
                                onClick = { onStartWrittenMode(GameMode.ORAL_STAGE_3, null) },
                            )
                        }
                    }
                }

                // Phase 2: Written Speed Stages (Built-in Arabic Keypad & 10-per-page sheet)
                if (selectedTrack == 0 || selectedTrack == 2) {
                    item {
                        CompetitionSectionHeader(
                            icon = Icons.Rounded.Speed,
                            title = "ثانياً: التحدي الكتابي السريع (لوحة الأرقام العربية)",
                        )
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CompetitionStageCard(
                                title = "المرحلة الأولى: ${state.stage1Questions} مسائل",
                                description = "حل ${state.stage1Questions} مسائل خلال ${state.stage1Seconds} ثانية",
                                badgeText = "${state.stage1Questions} / ${state.stage1Seconds}ث",
                                isPassed = GameMode.STAGE_1 in state.passedStages,
                                bestScoreText = bestScoreTextFor(state, GameMode.STAGE_1),
                                accentColor = RoyalSapphire,
                                testTag = "start_stage_1_button",
                                onClick = { onStartWrittenMode(GameMode.STAGE_1, null) },
                            )
                            CompetitionStageCard(
                                title = "المرحلة الثانية: ${state.stage2Questions} مسألة",
                                description = "حل ${state.stage2Questions} مسألة خلال ${state.stage2Seconds} ثانية",
                                badgeText = "${state.stage2Questions} / ${state.stage2Seconds}ث",
                                isPassed = GameMode.STAGE_2 in state.passedStages,
                                bestScoreText = bestScoreTextFor(state, GameMode.STAGE_2),
                                accentColor = DelayAmber,
                                testTag = "start_stage_2_button",
                                onClick = { onStartWrittenMode(GameMode.STAGE_2, null) },
                            )
                            CompetitionStageCard(
                                title = "المرحلة الثالثة: ${state.stage3Questions} مسألة",
                                description = "حل ${state.stage3Questions} مسألة خلال ${state.stage3Seconds} ثانية",
                                badgeText = "${state.stage3Questions} / ${state.stage3Seconds}ث",
                                isPassed = GameMode.STAGE_3 in state.passedStages,
                                bestScoreText = bestScoreTextFor(state, GameMode.STAGE_3),
                                accentColor = EmeraldFast,
                                testTag = "start_stage_3_button",
                                onClick = { onStartWrittenMode(GameMode.STAGE_3, null) },
                            )
                        }
                    }
                }

                // Phase 3: Final Oral Challenge (5 consecutive tables in 60s)
                if (selectedTrack == 0 || selectedTrack == 3) {
                    item {
                        CompetitionSectionHeader(
                            icon = Icons.Rounded.EmojiEvents,
                            title = "ثالثاً: التحدي الشفهي النهائي (5 جداول متتابعة)",
                        )
                    }
                    item {
                        FinalOralCard(
                            allWrittenPassed = state.allWrittenStagesPassed,
                            oralPassed = GameMode.ORAL_CHALLENGE in state.passedStages,
                            onStartOral = onStartOralChallenge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompetitionSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun CompetitionStageCard(
    title: String,
    description: String,
    badgeText: String,
    isPassed: Boolean,
    bestScoreText: String?,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (isPassed) 1.5.dp else 1.dp,
            color = if (isPassed) EmeraldFast else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (isPassed) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "مجتاز", tint = EmeraldFast, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (bestScoreText != null) {
                    Text(text = bestScoreText, style = MaterialTheme.typography.labelMedium, color = accentColor)
                }
            }
            Spacer(Modifier.width(10.dp))
            Surface(
                color = accentColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun FinalOralCard(
    allWrittenPassed: Boolean,
    oralPassed: Boolean,
    onStartOral: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onStartOral)
            .testTag("start_oral_button"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, if (oralPassed) EmeraldFast else ChampionshipGold),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ChampionshipGold.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = Color(0xFFB45309))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.oral_mode_title), style = MaterialTheme.typography.titleMedium)
                    if (oralPassed) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "مجتاز", tint = EmeraldFast, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = "طريقتان: التسميع الصوتي السريع أو تقييم المعلم المباشر خلال 60 ثانية",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = if (allWrittenPassed) {
                        "✓ متأهل رسمياً بعد اجتياز المراحل الكتابية الثلاث"
                    } else {
                        "متاح للتدريب الآن (التأهل الرسمي بعد اجتياز المراحل الكتابية)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (allWrittenPassed) EmeraldFast else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CompetitionRulesNoticeCard(
    expanded: Boolean,
    passThresholdPercent: Int,
    state: HomeUiState,
    onToggle: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag("competition_rules_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        ),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.competition_rules_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "إخفاء الشروط" else "عرض الشروط",
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.competition_announcement_body),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "• معادلة وقت الكتابة الورقية (هامش ${state.readinessReport.handwritingMarginSec} ث/مسألة):",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    state.readinessReport.stageEquivalents.forEach { eq ->
                        Text(
                            text = String.format(
                                Locale.US,
                                "  - %d مسألة في %dث ورقياً ⇐ إنجازها شفهياً خلال %dث (%.1f ث/مسألة)",
                                eq.questionCount,
                                eq.paperSeconds,
                                eq.oralTargetTotalSeconds,
                                eq.oralTargetPerQuestionSec,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Text(
                        text = "• حد التأهل في كل مرحلة: $passThresholdPercent% على الأقل.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

private fun bestScoreTextFor(state: HomeUiState, mode: GameMode): String? {
    val best = state.sessionResults
        .filter { it.mode == mode }
        .maxByOrNull { it.correctCount * 100 - it.wrongCount }
        ?: return null
    return String.format(
        Locale.US,
        "أفضل نتيجة: %d صحيح (%d%%) • %.1fث/مسألة",
        best.correctCount,
        best.accuracyPercent,
        best.avgTimeSec,
    )
}
