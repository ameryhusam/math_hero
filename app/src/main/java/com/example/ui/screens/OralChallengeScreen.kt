package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.domain.AppUserMode
import com.example.domain.toArabicDigits
import com.example.speech.VoiceAnswerManager
import com.example.speech.VoiceUiState
import com.example.ui.OralGameUiState
import com.example.ui.components.MathHeroMascot
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DelayAmber
import com.example.ui.theme.EmeraldFast
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OralChallengeScreen(
    state: OralGameUiState,
    userMode: AppUserMode,
    arabicNumeralsEnabled: Boolean,
    onSwitchUserMode: (AppUserMode) -> Unit,
    onSelectStartTable: (Int) -> Unit,
    onStartOral: () -> Unit,
    onTeacherMarkWrong: () -> Unit,
    onVoiceAnswer: (Int) -> Unit,
    onFinishEarly: () -> Unit,
    onExit: () -> Unit,
    onNavigateToResult: () -> Unit,
) {
    val context = LocalContext.current
    val voiceManager = remember(context) { VoiceAnswerManager(context) }
    val voiceState by voiceManager.voiceState.collectAsState()
    val voiceLang by voiceManager.language.collectAsState()
    DisposableEffect(Unit) {
        onDispose { voiceManager.destroy() }
    }

    LaunchedEffect(state.isFinished) {
        if (state.isFinished) {
            voiceManager.cancel()
            onNavigateToResult()
        }
    }

    // Keep one continuous recognizer session for the full oral round. Restarting
    // the recognizer for every fact adds avoidable startup latency.
    LaunchedEffect(state.isRunning, state.isFinished) {
        if (state.isRunning && !state.isFinished) {
            // Do not bias recognition with the expected answer; evaluate the spoken number itself.
            voiceManager.updateExpectedAnswer(null)
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                voiceManager.startListening(expectedAnswer = null, continuous = true) { spoken, _ ->
                    onVoiceAnswer(spoken)
                }
            } else {
                voiceManager.stopListening()
            }
        } else {
            voiceManager.cancel()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            voiceManager.startListening(
                expectedAnswer = null,
                continuous = true,
            ) { spoken, _ ->
                onVoiceAnswer(spoken)
            }
        }
    }

    BackHandler {
        voiceManager.cancel()
        onExit()
    }

    val displayDigits: (String) -> String = { s ->
        if (arabicNumeralsEnabled) toArabicDigits(s) else s
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            voiceManager.cancel()
                            onExit()
                        },
                        modifier = Modifier.testTag("oral_back_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        MathHeroMascot(size = 34.dp)
                        Text(
                            text = "التحدي الشفهي",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (state.isRunning) {
                        val timerColor = when {
                            state.remainingSeconds <= 10 -> CrimsonError
                            state.remainingSeconds <= 20 -> DelayAmber
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            color = timerColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, timerColor),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = timerColor, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${state.remainingSeconds}ث",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = timerColor,
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.width(48.dp))
                    }
                }

                // Dual Mode Switcher Bar (Student Self-Test vs Teacher Evaluation)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = userMode == AppUserMode.STUDENT,
                        onClick = { onSwitchUserMode(AppUserMode.STUDENT) },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("وضع الطالب (تسميع ذاتي)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("oral_mode_student"),
                    )
                    FilterChip(
                        selected = userMode == AppUserMode.TEACHER,
                        onClick = { onSwitchUserMode(AppUserMode.TEACHER) },
                        leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("وضع المعلم (تقييم)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("oral_mode_teacher"),
                    )
                }

                if (state.isFinished && state.result != null) {
                    // Fail-safe result display card in case navigation is delayed
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("oral_finished_fallback_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, ChampionshipGold),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(40.dp))
                            Text("اكتمل التحدي الشفهي!", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "الصحيح: ${state.result.correctCount} • الخطأ: ${state.result.wrongCount} • الدقة: ${state.result.accuracyPercent}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldFast,
                            )
                            Button(
                                onClick = onNavigateToResult,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("oral_show_result_button"),
                            ) {
                                Text("عرض النتيجة الكاملة")
                            }
                        }
                    }
                } else if (!state.isRunning) {
                    // Pre-start selector for 5 consecutive tables
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "اختر نطاق الجداول الخمسة المتتابعة",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = if (userMode == AppUserMode.STUDENT) {
                                    "في وضع الطالب: اختبار صوتي فقط؛ انطق ناتج كل مسألة، وتبقى المسألة حتى تنطق الإجابة الصحيحة."
                                } else {
                                    "في وضع المعلم: استمع لإجابة الطالب، ويمكن تسجيل التردد أو الخطأ دون استخدام لوحة أرقام."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                (1..8).forEach { start ->
                                    FilterChip(
                                        selected = state.startTable == start,
                                        onClick = { onSelectStartTable(start) },
                                        label = { Text("جداول $start – ${start + 4}") },
                                        modifier = Modifier.testTag("oral_range_$start"),
                                    )
                                }
                            }

                            Button(
                                onClick = onStartOral,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("oral_start_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("ابدأ دقيقة التحدي الشفهي (${state.consecutiveTablesLabel})")
                            }
                        }
                    }
                } else {
                    if (state.isBonusRound) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = "مرحلة الأسئلة العشوائية • جميع الجداول من 1 إلى 12",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp),
                            )
                        }
                    } else {
                        // Five consecutive tables are the fixed opening phase.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            (0..4).forEach { offset ->
                                val tableNum = state.startTable + offset
                                val isActive = offset == state.currentTableOffset
                                val isDone = offset < state.currentTableOffset
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    color = when {
                                        isActive -> MaterialTheme.colorScheme.primary
                                        isDone -> EmeraldFast.copy(alpha = 0.2f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = "ج $tableNum",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = when {
                                            isActive -> Color.White
                                            isDone -> EmeraldFast
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (!state.isBonusRound) {
                        LinearProgressIndicator(
                            progress = { (state.completedFacts.toFloat() / state.totalFacts).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (state.isBonusRound) "الإجابات: ${state.completedFacts} • ✓ ${state.correctCount}  ✗ ${state.wrongCount}" else "التقدم: ${state.completedFacts} / ${state.totalFacts} • ✓ ${state.correctCount}  ✗ ${state.wrongCount}",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f ث", state.liveFactElapsedMs / 1000f),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    // Active Oral Question Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp, horizontal = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                color = ChampionshipGold.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    text = "تسميع جدول ${state.currentTable}",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.testTag("oral_equation_text"),
                                ) {
                                    Text(
                                        text = if (arabicNumeralsEnabled) toArabicDigits(state.currentTable.toString()) else state.currentTable.toString(),
                                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp, textDirection = TextDirection.Ltr),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text("×", style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp))
                                    Text(
                                        text = if (arabicNumeralsEnabled) toArabicDigits(state.currentMultiplier.toString()) else state.currentMultiplier.toString(),
                                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp, textDirection = TextDirection.Ltr),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text("=", style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp))
                                    Text(
                                        text = "؟",
                                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }

                            state.lastSpokenFeedback?.let { fb ->
                                Text(
                                    text = fb,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (fb.startsWith("✓")) EmeraldFast else CrimsonError,
                                )
                            }
                        }
                    }

                    // Voice Recognition Controls
                    val isListening = voiceState is VoiceUiState.Listening
                    Surface(
                        color = if (isListening) EmeraldFast.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                IconButton(
                                    onClick = {
                                        if (isListening) {
                                            voiceManager.stopListening()
                                        } else {
                                            val hasPerm = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO,
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (hasPerm) {
                                                voiceManager.startListening(
                                                    expectedAnswer = null,
                                                    continuous = true,
                                                ) { spoken, _ ->
                                                    onVoiceAnswer(spoken)
                                                }
                                            } else {
                                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(if (isListening) EmeraldFast else MaterialTheme.colorScheme.primary)
                                        .testTag("oral_mic_button"),
                                ) {
                                    Icon(
                                        imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                        contentDescription = "استماع صوتي",
                                        tint = Color.White,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = when (voiceState) {
                                        is VoiceUiState.Listening -> "جارٍ الاستماع للتسميع…"
                                        is VoiceUiState.Error -> (voiceState as VoiceUiState.Error).message
                                        is VoiceUiState.Unavailable -> (voiceState as VoiceUiState.Unavailable).message
                                        else -> "انطق ناتج المسألة بصوتك؛ لن تنتقل حتى تجيب إجابة صحيحة"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            OutlinedButton(onClick = { voiceManager.toggleLanguage() }) {
                                Text(voiceLang.label)
                            }
                        }
                    }

                    // Voice-only oral assessment: the student never sees a numeric keypad.
                    if (userMode == AppUserMode.TEACHER) {
                        Button(
                            onClick = {
                                voiceManager.cancel()
                                onTeacherMarkWrong()
                                if (state.isRunning && !state.isFinished) {
                                    voiceManager.startListening(expectedAnswer = null, continuous = true) { spoken, _ ->
                                        onVoiceAnswer(spoken)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("oral_wrong_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("تسجيل تردد / خطأ", style = MaterialTheme.typography.titleMedium)
                        }
                    }

                    TextButton(
                        onClick = {
                            voiceManager.cancel()
                            onFinishEarly()
                        },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("oral_finish_early_button"),
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إنهاء وعرض النتيجة")
                    }
                }
            }
        }
    }
}
