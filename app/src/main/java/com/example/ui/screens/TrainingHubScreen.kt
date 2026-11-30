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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.GameMode
import com.example.domain.PatternStatus
import com.example.ui.HomeUiState
import com.example.ui.components.MathHeroMascot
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
fun TrainingHubScreen(
    state: HomeUiState,
    onStartBalloonGame: () -> Unit,
    onStartAdaptive: (Int?) -> Unit,
    onStartPractice: () -> Unit,
    onOpenAnalytics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val weakest = state.weakestTable
    val minTable = if (state.excludeTableOneInTraining) 2 else 1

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
                    .testTag("training_hub_screen"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MathHeroMascot(size = 54.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "مختبر البالونات والمدرب الذكي",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = if (state.excludeTableOneInTraining) {
                                    "يركّز التدريب الآن على الجداول المهمة (٢ إلى ١٢)"
                                } else {
                                    "يشمل جميع الجداول (١ إلى ١٢)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Voice Balloon Pop Banner
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onStartBalloonGame)
                            .testTag("start_balloon_game_button"),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF1D4ED8), Color(0xFF7C3AED))
                                    )
                                )
                                .padding(18.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Celebration, contentDescription = null, tint = ChampionshipGold)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "🎈 لعبة البالونات الصوتية الذكية",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                    val countPhrase = when (state.balloonMaxCount) {
                                        1 -> "بالونة واحدة في كل مرة"
                                        2 -> "بالونتان معاً"
                                        else -> "${state.balloonMaxCount} بالونات معاً"
                                    }
                                    Text(
                                        text = "انطق الإجابة بصوتك لتفجير البالونة فوراً! يظهر $countPhrase وتزداد السرعة مع دقتك.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.92f),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Surface(
                                    color = ChampionshipGold,
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(
                                        text = "انطق والعب",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MidnightSapphire,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Kid-friendly Smart Adaptive Trainer Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "مدربك الذكي (يقوّي نقاط ضعفك)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "يعيد لك المسائل التي أخطأت فيها أو ترددت بها ويشرح لك طريقة حفظ سهلة!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            if (weakest != null) {
                                Surface(
                                    color = DelayAmber.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = DelayAmber, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "مهمتك الآن: تسريع جدول %d (إتقانه %d%% • سرعته %.1fث)",
                                                weakest.table,
                                                weakest.masteryPercent,
                                                weakest.avgTimeSec,
                                            ),
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { onStartAdaptive(weakest?.table) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("start_adaptive_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (weakest != null) "درّبني على جدول ${weakest.table}" else "ابدأ المدرب الذكي",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (weakest != null) {
                                    OutlinedButton(
                                        onClick = { onStartAdaptive(null) },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("start_general_adaptive_button"),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text("كل الجداول")
                                    }
                                }
                            }
                        }
                    }
                }

                // Direct Table Picker (2..12) for quick focused practice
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "تحدّ جدولاً محدداً مع حيل التبسيط",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Surface(
                                    color = RoyalSapphire.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .clickable(onClick = onOpenAnalytics)
                                        .testTag("training_open_tricks_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = DelayAmber, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("طرق الحفظ", style = MaterialTheme.typography.labelMedium, color = RoyalSapphire)
                                    }
                                }
                            }
                            FlowRow(
                                maxItemsInEachRow = 4,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                state.tableSummaries.filter { it.table >= minTable }.forEach { summary ->
                                    val color = when {
                                        summary.masteryPercent >= 80 -> EmeraldFast
                                        summary.status == PatternStatus.NEEDS_WORK -> CrimsonError
                                        summary.status == PatternStatus.DELAYED -> DelayAmber
                                        summary.attempts > 0 -> RoyalSapphire
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .width(72.dp)
                                            .clickable { onStartAdaptive(summary.table) }
                                            .testTag("train_table_chip_${summary.table}"),
                                        color = color.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(
                                                text = "×${summary.table}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = color,
                                            )
                                            Text(
                                                text = "${summary.masteryPercent}%",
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

                // Free Open Practice
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onStartPractice)
                            .testTag("start_practice_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.practice_mode_title), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = stringResource(R.string.practice_mode_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    text = "مفتوح ∞",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
