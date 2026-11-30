package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AchievementBadge
import com.example.domain.GameMode
import com.example.domain.MemoryTricksEngine
import com.example.domain.formatMultiplicationEquation
import com.example.domain.toArabicDigits
import com.example.domain.ReadinessReport
import com.example.domain.SessionResult
import com.example.ui.components.MathHeroMascot
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.DelayAmber
import com.example.ui.theme.EmeraldFast
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.AppContentWidth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ResultsScreen(
    latestResult: SessionResult?,
    newlyUnlockedBadges: List<AchievementBadge>,
    readinessReport: ReadinessReport,
    history: List<SessionResult>,
    passThresholdPercent: Int,
    arabicNumeralsEnabled: Boolean,
    onSelectHistoryItem: (SessionResult) -> Unit,
    onTrainDelayedPatterns: () -> Unit,
    onRetryMode: (GameMode) -> Unit,
    onBackHome: () -> Unit,
) {
    val displayedResult = latestResult ?: history.firstOrNull()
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
                            onClick = onBackHome,
                            modifier = Modifier.testTag("results_back_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.btn_back))
                        }
                        Spacer(Modifier.width(4.dp))
                        MathHeroMascot(size = 42.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.nav_history),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }

                // Newly Unlocked Achievement Badges Celebration
                if (newlyUnlockedBadges.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = ChampionshipGold.copy(alpha = 0.2f),
                            ),
                            border = BorderStroke(1.5.dp, ChampionshipGold),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = DelayAmber)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "شارات إنجاز جديدة مفتوحة!",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                newlyUnlockedBadges.forEach { badge ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(badge.emoji, fontSize = 22.sp)
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(badge.title, style = MaterialTheme.typography.titleMedium)
                                            Text(badge.description, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (displayedResult != null) {
                    item {
                        LatestResultHeroCard(
                            result = displayedResult,
                            passThresholdPercent = passThresholdPercent,
                        )
                    }

                    // Readiness & Win Probability Update ("تحسنت يا ...")
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = readinessReport.personalizedMessage,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "نسبة الإنجاز: %d%% • الاستعداد للمسابقة: %d%% • احتمال الفوز: %d%%",
                                        readinessReport.achievementPercent,
                                        readinessReport.competitionReadinessPercent,
                                        readinessReport.winProbabilityPercent,
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                if (readinessReport.recommendedFocusTables.isNotEmpty()) {
                                    Text(
                                        text = "الجداول المقترح التركيز عليها: ${readinessReport.recommendedFocusTables.joinToString(" ، ")}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    if (displayedResult.delayedFacts.isNotEmpty()) {
                        item {
                            Text(
                                text = "أنماط تحتاج تسريعاً وتبسيطاً للحفظ:",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        items(displayedResult.delayedFacts) { fact ->
                            val trick = MemoryTricksEngine.getTrick(fact.a, fact.b)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    1.dp,
                                    if (fact.wasWrong) CrimsonError.copy(alpha = 0.5f) else DelayAmber.copy(alpha = 0.5f),
                                ),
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
                                        Text(
                                            text = formatMultiplicationEquation(
                                                fact.a,
                                                fact.b,
                                                result = if (arabicNumeralsEnabled) {
                                                    toArabicDigits((fact.a * fact.b).toString())
                                                } else {
                                                    (fact.a * fact.b).toString()
                                                },
                                                arabicNumeralsEnabled = arabicNumeralsEnabled,
                                            ),
                                            style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr),
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "%s • %.1f ث",
                                                if (fact.wasWrong) "خطأ" else "بطء",
                                                fact.responseTimeSec,
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (fact.wasWrong) CrimsonError else DelayAmber,
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = DelayAmber, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "${trick.title}: ${trick.explanation}",
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Button(
                                onClick = onTrainDelayedPatterns,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("train_delayed_from_result_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.Psychology, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("درّبني الآن على هذه الأنماط البطيئة")
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onRetryMode(displayedResult.mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("retry_mode_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("إعادة المحاولة")
                            }
                            Button(
                                onClick = onBackHome,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("back_home_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.Home, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("القائمة الرئيسية")
                            }
                        }
                    }
                } else {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("empty_result_hero_card"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(40.dp))
                                Text(
                                    text = "لم تكمل أي جولة بعد",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "ابدأ مرحلة من المسابقة أو البالونات الصوتية لتظهر نتيجتك وتفاصيل سرعتك هنا.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = onBackHome,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("empty_result_start_button"),
                                ) {
                                    Text("ابدأ الآن")
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "سجل النتائج المحفوظة محلياً (${history.size})",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }

                if (history.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Text(
                                text = "لا توجد نتائج مسجلة بعد. ابدأ أي مرحلة وسيتم حفظ نتيجتك تلقائياً هنا حتى بعد إغلاق التطبيق.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(24.dp),
                            )
                        }
                    }
                } else {
                    items(history, key = { it.id }) { item ->
                        HistoryRowCard(
                            item = item,
                            isSelected = item.id == displayedResult?.id,
                            onClick = { onSelectHistoryItem(item) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LatestResultHeroCard(
    result: SessionResult,
    passThresholdPercent: Int,
) {
    val gradientColors = if (result.passed) {
        listOf(MidnightSapphire, DeepIndigo, Color(0xFF065F46))
    } else {
        listOf(MidnightSapphire, DeepIndigo)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(gradientColors), RoundedCornerShape(24.dp))
            .padding(18.dp)
            .testTag("latest_result_card"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = if (result.passed) ChampionshipGold else Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(36.dp),
                )
                Column {
                    Text(
                        text = if (result.passed) "مبروك! اجتزت ${result.mode.arabicTitle}" else "انتهت جولة ${result.mode.arabicTitle}",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                    if (result.studentName.isNotBlank()) {
                        Text(
                            text = "الفارس: ${result.studentName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChampionshipGold,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ResultMetricTile("الدقة", "${result.accuracyPercent}%", Modifier.weight(1f))
                ResultMetricTile("الصحيح", "${result.correctCount}", Modifier.weight(1f))
                ResultMetricTile("الخطأ", "${result.wrongCount}", Modifier.weight(1f))
                ResultMetricTile(
                    "السرعة",
                    String.format(Locale.US, "%.1fث", result.avgTimeSec),
                    Modifier.weight(1f),
                )
            }

            if (result.mode == GameMode.ORAL_CHALLENGE && result.answeredCount > 60 && (result.elapsedTimeSec ?: 0f) > 0f) {
                Text(
                    text = String.format(Locale.US, "معدل الإنجاز: %.1f مسألة/دقيقة", result.answeredCount * 60f / (result.elapsedTimeSec ?: 1f)),
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampionshipGold,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (result.passed) {
                        "✓ مؤهل للمرحلة التالية (الحد المطلوب $passThresholdPercent%)"
                    } else {
                        "الحد المطلوب للتأهل: $passThresholdPercent% من مسائل المرحلة"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (result.passed) Color(0xFF6EE7B7) else Color.White.copy(alpha = 0.85f),
                )
                Surface(
                    color = ChampionshipGold.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
                        Text(
                            text = "+${result.xpEarned} XP",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampionshipGold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultMetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun HistoryRowCard(
    item: SessionResult,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val formatter = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
    val dateStr = formatter.format(Date(item.timestampMs))
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("history_item_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.mode.arabicTitle,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (item.passed) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "متأهل",
                            tint = EmeraldFast,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                if (item.studentName.isNotBlank()) {
                    Text(
                        text = "الطالب: ${item.studentName}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "✓ ${item.correctCount}  ✗ ${item.wrongCount}  •  ${item.accuracyPercent}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = String.format(Locale.US, "%.1fث", item.avgTimeSec),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
