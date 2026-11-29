package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppUserMode
import com.example.domain.GameMode
import com.example.ui.HomeUiState
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.DelayAmber
import com.example.ui.theme.EmeraldFast
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.AppContentWidth
import java.util.Locale

@Composable
fun HomeScreen(
    state: HomeUiState,
    onStudentNameChange: (String) -> Unit,
    onUserModeChange: (AppUserMode) -> Unit,
    onStartWrittenMode: (GameMode, Int?) -> Unit,
    onStartOralChallenge: () -> Unit,
    onStartBalloonGame: () -> Unit,
    onOpenTraining: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 0 = Oral-First Stages (10/20/30), 1 = Written Stages (10/20/30), 2 = Final 5-Table Oral
    var selectedTrack by remember { mutableIntStateOf(0) }
    var showRulesExpanded by remember { mutableStateOf(false) }

    val report = state.readinessReport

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
                    .widthIn(max = AppContentWidth.wide)
                    .testTag("home_start_screen"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // 1. Compact Hero Header + History + Settings
                item {
                    CompactMainMenuHeader(
                        state = state,
                        readinessPercent = report.competitionReadinessPercent,
                        onOpenHistory = onOpenHistory,
                        onOpenSettings = onOpenSettings,
                    )
                }

                // 2. Student Name & Dual Mode Bar (Student vs Teacher/Supervisor)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = state.studentName,
                            onValueChange = onStudentNameChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("student_name_input"),
                            label = { Text(stringResource(R.string.student_name_label)) },
                            placeholder = { Text(stringResource(R.string.student_name_placeholder)) },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_mode_selector_card"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = state.userMode == AppUserMode.STUDENT,
                                onClick = { onUserModeChange(AppUserMode.STUDENT) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(AppUserMode.STUDENT.arabicTitle, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mode_student_chip"),
                            )
                            FilterChip(
                                selected = state.userMode == AppUserMode.TEACHER,
                                onClick = { onUserModeChange(AppUserMode.TEACHER) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(AppUserMode.TEACHER.arabicTitle, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mode_teacher_chip"),
                            )
                        }
                    }
                }

                // 3. Student-first dashboard: four clear, icon-led learning destinations.
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "اختر طريقة التدريب",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            QuickModeActionCard(
                                title = "التدريب الشفوي",
                                subtitle = "أجب بصوتك",
                                icon = Icons.Rounded.Mic,
                                gradient = listOf(Color(0xFF075985), Color(0xFF2563EB)),
                                testTag = "quick_oral_training_button",
                                onClick = { onStartWrittenMode(GameMode.ORAL_STAGE_1, null) },
                                modifier = Modifier.weight(1f),
                            )
                            QuickModeActionCard(
                                title = "التدريب الكتابي",
                                subtitle = "حلّ واكتب الإجابة",
                                icon = Icons.Rounded.Bolt,
                                gradient = listOf(Color(0xFF065F46), Color(0xFF10B981)),
                                testTag = "quick_written_training_button",
                                onClick = { onStartWrittenMode(GameMode.STAGE_1, null) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            QuickModeActionCard(
                                title = "تسميع ٥ جداول",
                                subtitle = "تحدّي التسميع الصوتي",
                                icon = Icons.Rounded.EmojiEvents,
                                gradient = listOf(Color(0xFFB45309), Color(0xFFF59E0B)),
                                testTag = "quick_five_tables_button",
                                onClick = onStartOralChallenge,
                                modifier = Modifier.weight(1f),
                            )
                            QuickModeActionCard(
                                title = "لعبة البالونات",
                                subtitle = "تعلّم والعب",
                                icon = Icons.Rounded.Celebration,
                                gradient = listOf(Color(0xFF6D28D9), Color(0xFF9333EA)),
                                testTag = "quick_balloon_button",
                                onClick = onStartBalloonGame,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenTraining)
                                .testTag("quick_training_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("التدريب الذكي المخصص", fontWeight = FontWeight.Bold)
                                    Text(
                                        if (state.weakestTable != null) "تقوية جدول ${state.weakestTable.table}" else "تدريب تكيفي للجداول ٢–١٢",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(Icons.Rounded.ExpandMore, contentDescription = null)
                            }
                        }
                    }
                }

                // 4. Segmented Competition Track Switcher (eliminates long scrolling)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            0 to "الشفهي ١٠–٣٠",
                            1 to "الكتابي ١٠–٣٠",
                            2 to "النهائي ٥ جداول",
                        ).forEach { (idx, label) ->
                            FilterChip(
                                selected = selectedTrack == idx,
                                onClick = { selectedTrack = idx },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("comp_filter_$idx"),
                            )
                        }
                    }
                }

                // 5. Immediate Competition Levels for the Active Track
                item {
                    when (selectedTrack) {
                        0 -> {
                            val eq1 = report.stageEquivalents.getOrNull(0)
                            val eq2 = report.stageEquivalents.getOrNull(1)
                            val eq3 = report.stageEquivalents.getOrNull(2)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PathwayStageTile(
                                    title = "الاختبار الشفهي 1: ${state.stage1Questions} مسألة",
                                    subtitle = String.format(
                                        Locale.US,
                                        "هدف السرعة المكافئ: %dث (≤ %.1f ث/مسألة)",
                                        eq1?.oralTargetTotalSeconds ?: 52,
                                        eq1?.oralTargetPerQuestionSec ?: 5.2f,
                                    ),
                                    badge = "شفهي ${state.stage1Questions}",
                                    isPassed = GameMode.ORAL_STAGE_1 in state.passedStages,
                                    accent = RoyalSapphire,
                                    testTag = "start_oral_stage_1_button",
                                    onClick = { onStartWrittenMode(GameMode.ORAL_STAGE_1, null) },
                                )
                                PathwayStageTile(
                                    title = "الاختبار الشفهي 2: ${state.stage2Questions} مسألة",
                                    subtitle = String.format(
                                        Locale.US,
                                        "هدف السرعة المكافئ: %dث (≤ %.1f ث/مسألة)",
                                        eq2?.oralTargetTotalSeconds ?: 44,
                                        eq2?.oralTargetPerQuestionSec ?: 2.2f,
                                    ),
                                    badge = "شفهي ${state.stage2Questions}",
                                    isPassed = GameMode.ORAL_STAGE_2 in state.passedStages,
                                    accent = DelayAmber,
                                    testTag = "start_oral_stage_2_button",
                                    onClick = { onStartWrittenMode(GameMode.ORAL_STAGE_2, null) },
                                )
                                PathwayStageTile(
                                    title = "الاختبار الشفهي 3: ${state.stage3Questions} مسألة",
                                    subtitle = String.format(
                                        Locale.US,
                                        "هدف السرعة المكافئ: %dث (≤ %.1f ث/مسألة)",
                                        eq3?.oralTargetTotalSeconds ?: 36,
                                        eq3?.oralTargetPerQuestionSec ?: 1.2f,
                                    ),
                                    badge = "شفهي ${state.stage3Questions}",
                                    isPassed = GameMode.ORAL_STAGE_3 in state.passedStages,
                                    accent = EmeraldFast,
                                    testTag = "start_oral_stage_3_button",
                                    onClick = { onStartWrittenMode(GameMode.ORAL_STAGE_3, null) },
                                )
                            }
                        }

                        1 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PathwayStageTile(
                                    title = "المرحلة الأولى: ${state.stage1Questions} مسائل",
                                    subtitle = "تحدي السرعة الكتابي خلال ${state.stage1Seconds} ثانية",
                                    badge = "${state.stage1Questions} / ${state.stage1Seconds}ث",
                                    isPassed = GameMode.STAGE_1 in state.passedStages,
                                    accent = RoyalSapphire,
                                    testTag = "start_stage_1_button",
                                    onClick = { onStartWrittenMode(GameMode.STAGE_1, null) },
                                )
                                PathwayStageTile(
                                    title = "المرحلة الثانية: ${state.stage2Questions} مسألة",
                                    subtitle = "تحدي السرعة الكتابي خلال ${state.stage2Seconds} ثانية",
                                    badge = "${state.stage2Questions} / ${state.stage2Seconds}ث",
                                    isPassed = GameMode.STAGE_2 in state.passedStages,
                                    accent = DelayAmber,
                                    testTag = "start_stage_2_button",
                                    onClick = { onStartWrittenMode(GameMode.STAGE_2, null) },
                                )
                                PathwayStageTile(
                                    title = "المرحلة الثالثة: ${state.stage3Questions} مسألة",
                                    subtitle = "تحدي السرعة الكتابي خلال ${state.stage3Seconds} ثانية",
                                    badge = "${state.stage3Questions} / ${state.stage3Seconds}ث",
                                    isPassed = GameMode.STAGE_3 in state.passedStages,
                                    accent = EmeraldFast,
                                    testTag = "start_stage_3_button",
                                    onClick = { onStartWrittenMode(GameMode.STAGE_3, null) },
                                )
                            }
                        }

                        else -> {
                            val oralPassed = GameMode.ORAL_CHALLENGE in state.passedStages
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onStartOralChallenge)
                                    .testTag("start_oral_button"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(ChampionshipGold.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = Color(0xFFB45309))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(stringResource(R.string.oral_mode_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            if (oralPassed) {
                                                Spacer(Modifier.width(6.dp))
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = "مجتاز", tint = EmeraldFast, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Text(
                                            text = "تسميع 5 جداول متتابعة خلال 60 ثانية",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = if (state.allWrittenStagesPassed) {
                                                "✓ متأهل رسمياً بعد اجتياز المراحل الكتابية الثلاث"
                                            } else {
                                                "متاح للتدريب الآن (التأهل الرسمي بعد اجتياز المراحل الكتابية)"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (state.allWrittenStagesPassed) EmeraldFast else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Collapsible Competition Rules & Paper-vs-Oral Equivalency
                item {
                    CollapsibleRulesCard(
                        expanded = showRulesExpanded,
                        state = state,
                        onToggle = { showRulesExpanded = !showRulesExpanded },
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactMainMenuHeader(
    state: HomeUiState,
    readinessPercent: Int,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val rank = state.knightRank
    val nextXp = rank.nextXp
    val progress = if (nextXp != null) {
        ((state.totalXp - rank.minXp).toFloat() / (nextXp - rank.minXp).coerceAtLeast(1)).coerceIn(0f, 1f)
    } else 1f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(MidnightSapphire, DeepIndigo, RoyalSapphire)))
            .padding(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_pythagoras_logo),
                        contentDescription = "شعار مسابقة فيثاغورث",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ChampionshipGold.copy(alpha = 0.2f)),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "مسابقة فيثاغورث",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "${rank.title} • جاهزية $readinessPercent%",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampionshipGold,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.testTag("open_history_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.nav_history),
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.nav_settings),
                            tint = Color.White,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = ChampionshipGold,
                    trackColor = Color.White.copy(alpha = 0.22f),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(15.dp))
                    Text("${state.totalXp} XP", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun QuickModeActionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    gradient: List<Color>,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradient))
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                color = Color.White.copy(alpha = 0.16f),
                shape = CircleShape,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.padding(9.dp).size(28.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PathwayStageTile(
    title: String,
    subtitle: String,
    badge: String,
    isPassed: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isPassed) 1.5.dp else 1.dp,
            color = if (isPassed) EmeraldFast else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (isPassed) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "مجتاز", tint = EmeraldFast, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun CollapsibleRulesCard(
    expanded: Boolean,
    state: HomeUiState,
    onToggle: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag("competition_rules_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.competition_rules_title),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "إخفاء الشروط" else "عرض الشروط",
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.competition_announcement_body),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    state.readinessReport.stageEquivalents.forEach { eq ->
                        Text(
                            text = String.format(
                                Locale.US,
                                "• %d مسألة في %dث ورقياً ⇐ %dث شفهياً (%.1f ث/مسألة)",
                                eq.questionCount,
                                eq.paperSeconds,
                                eq.oralTargetTotalSeconds,
                                eq.oralTargetPerQuestionSec,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Text(
                        text = "• حد التأهل في كل مرحلة: ${state.passThresholdPercent}% على الأقل.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}
