package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.domain.MemoryTricksEngine
import com.example.domain.MultiplicationQuestion
import com.example.domain.SessionAttempt
import com.example.domain.SpeedTier
import com.example.domain.formatMultiplicationEquation
import com.example.domain.toArabicDigits
import com.example.speech.VoiceAnswerManager
import com.example.speech.VoiceUiState
import com.example.ui.AnswerFeedback
import com.example.ui.WrittenGameUiState
import com.example.ui.components.MathHeroMascot
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DelayAmber
import com.example.ui.theme.EmeraldFast
import com.example.ui.theme.RoyalSapphire
import java.util.Locale

private val vibrantKeypadColors = listOf(
    Color(0xFF1E40AF),
    Color(0xFF0F766E),
    Color(0xFF6D28D9),
)

@Composable
fun WrittenGameScreen(
    state: WrittenGameUiState,
    delayThresholdMs: Long,
    arabicNumeralsEnabled: Boolean,
    continuousVoiceEnabled: Boolean,
    onDigitClick: (Char) -> Unit,
    onBackspaceClick: () -> Unit,
    onClearClick: () -> Unit,
    onSubmitClick: () -> Unit,
    onVoiceAnswer: (Int) -> Unit,
    onSelectSlotInPage: (Int) -> Unit,
    onToggleHint: () -> Unit,
    onContinueAfterTrick: () -> Unit,
    onFinishEarly: () -> Unit,
    onExitGame: () -> Unit,
    onNavigateToResult: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val voiceManager = remember(context) { VoiceAnswerManager(context) }
    val voiceState by voiceManager.voiceState.collectAsState()
    val voiceLang by voiceManager.language.collectAsState()
    var permissionRationaleVisible by remember { mutableStateOf(false) }

    val useContinuousVoice = state.mode.isOralFirstTrack || continuousVoiceEnabled
    // Written practice always shows the full 10-question page; oral-first tracks remain one-at-a-time.
    val showTenPerPageSheet = !state.mode.isOralFirstTrack && state.pageQuestions.isNotEmpty()

    DisposableEffect(Unit) {
        onDispose {
            voiceManager.destroy()
        }
    }

    // Trigger crisp haptic & instant feedback pulse on every answer
    LaunchedEffect(state.feedbackPulseId) {
        if (state.feedbackPulseId > 0L) {
            haptic.performHapticFeedback(
                if (state.lastFeedback?.isCorrect == true) {
                    HapticFeedbackType.TextHandleMove
                } else {
                    HapticFeedbackType.LongPress
                }
            )
        }
    }

    LaunchedEffect(state.isFinished) {
        if (state.isFinished) {
            voiceManager.stopListening()
            onNavigateToResult()
        }
    }

    LaunchedEffect(state.currentQuestion) {
        if (!state.isFinished) {
            voiceManager.updateExpectedAnswer(state.currentQuestion.answer)
        }
    }

    LaunchedEffect(state.mode) {
        if (state.mode.isOralFirstTrack && !state.isFinished) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                voiceManager.startListening(
                    expectedAnswer = state.currentQuestion.answer,
                    continuous = true,
                ) { spoken, _ ->
                    onVoiceAnswer(spoken)
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            permissionRationaleVisible = false
            voiceManager.startListening(
                expectedAnswer = state.currentQuestion.answer,
                continuous = useContinuousVoice,
            ) { spoken, _ ->
                onVoiceAnswer(spoken)
            }
        } else {
            permissionRationaleVisible = true
        }
    }

    BackHandler {
        voiceManager.stopListening()
        onExitGame()
    }

    val liveSec = state.liveQuestionElapsedMs / 1000f
    val liveTier = SpeedTier.classify(state.liveQuestionElapsedMs, delayThresholdMs)
    val liveTimerColor = when (liveTier) {
        SpeedTier.LIGHTNING -> EmeraldFast
        SpeedTier.FAST -> RoyalSapphire
        SpeedTier.DELAYED -> DelayAmber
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
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Top Arena Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            voiceManager.stopListening()
                            onExitGame()
                        },
                        modifier = Modifier.testTag("game_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MathHeroMascot(size = 30.dp)
                            Text(
                                text = if (state.focusTable != null) {
                                    "تدريب جدول ${displayDigits(state.focusTable.toString())}"
                                } else {
                                    state.mode.arabicTitle
                                },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (state.targetQuestions != null) {
                                    "السؤال ${displayDigits(minOf(state.questionIndex + 1, state.targetQuestions).toString())} / ${displayDigits(state.targetQuestions.toString())}"
                                } else {
                                    "المجاب: ${displayDigits(state.questionIndex.toString())}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "✓ ${state.correctCount}",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldFast,
                            )
                            Text(
                                text = "✗ ${state.wrongCount}",
                                style = MaterialTheme.typography.labelLarge,
                                color = CrimsonError,
                            )
                        }
                    }

                    if (state.remainingSeconds != null) {
                        val rem = state.remainingSeconds
                        val timerColor = when {
                            rem <= 10 -> CrimsonError
                            rem <= 20 -> DelayAmber
                            else -> RoyalSapphire
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (state.attempts.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        voiceManager.stopListening()
                                        onFinishEarly()
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("finish_timed_early_button"),
                                ) {
                                    Text("إنهاء", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Surface(
                                color = timerColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, timerColor),
                                modifier = Modifier.testTag("countdown_timer_badge"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Timer, contentDescription = "الوقت المتبقي", tint = timerColor, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${rem}ث",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = timerColor,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                        }
                    } else {
                        TextButton(
                            onClick = {
                                voiceManager.stopListening()
                                onFinishEarly()
                            },
                            modifier = Modifier.testTag("finish_practice_button"),
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إنهاء")
                        }
                    }
                }

                // Stage Progress Bar
                state.targetQuestions?.let { target ->
                    LinearProgressIndicator(
                        progress = { (state.questionIndex.toFloat() / target).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    )
                }

                // Paper-Equivalent Target Strip
                if (state.paperEquivalentTargetSeconds != null && state.targetQuestions != null) {
                    val perQTarget = state.paperEquivalentTargetSeconds.toFloat() / state.targetQuestions.coerceAtLeast(1)
                    Surface(
                        color = ChampionshipGold.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Rounded.EditNote, contentDescription = null, tint = DelayAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "هدف الورقي المكافئ: %dث (≤ %.1f ث/مسألة)",
                                    state.paperEquivalentTargetSeconds,
                                    perQTarget,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Gamification & Live Stopwatch Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = ChampionshipGold.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = DelayAmber, modifier = Modifier.size(16.dp))
                                Text("+${state.sessionXp} XP", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        if (state.streak >= 2) {
                            Surface(
                                color = EmeraldFast.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFEA580C), modifier = Modifier.size(16.dp))
                                    Text("تتابع ×${state.streak}", style = MaterialTheme.typography.labelLarge, color = EmeraldFast)
                                }
                            }
                        }
                    }

                    Surface(
                        color = liveTimerColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f ث • %s", liveSec, liveTier.arabicLabel),
                            style = MaterialTheme.typography.labelLarge,
                            color = liveTimerColor,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("question_speed_stopwatch"),
                        )
                    }
                }

                // Fail-safe result banner when finished OR Trick Pause Overlay OR Game Area
                val pausedFeedback = state.lastFeedback?.takeIf { it.requiresAcknowledge }
                if (state.isFinished && state.result != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("written_finished_fallback_card"),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, ChampionshipGold),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "اكتملت الجولة! الدقة ${state.result.accuracyPercent}%",
                                style = MaterialTheme.typography.headlineSmall,
                                color = RoyalSapphire,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "الصحيح: ${state.result.correctCount} • الخطأ: ${state.result.wrongCount}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = onNavigateToResult,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("written_show_result_button"),
                            ) {
                                Text("عرض النتيجة الكاملة")
                            }
                        }
                    }
                } else if (pausedFeedback != null) {
                    MemoryTrickFeedbackCard(
                        feedback = pausedFeedback,
                        arabicNumeralsEnabled = arabicNumeralsEnabled,
                        onContinue = onContinueAfterTrick,
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                    )
                } else {
                    // Ultra-brief celebratory/correction status flash
                    AnimatedVisibility(
                        visible = state.lastFeedback != null,
                        enter = fadeIn(tween(70)) + scaleIn(tween(70), initialScale = 0.96f),
                        exit = fadeOut(tween(70)),
                    ) {
                        state.lastFeedback?.let { fb ->
                            val bgColor = if (fb.isCorrect) EmeraldFast else CrimsonError
                            Surface(
                                color = bgColor.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, bgColor.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (fb.isCorrect) {
                                        String.format(
                                            Locale.US,
                                            "✓ \u2066%s × %s = %s\u2069 (%.1f ث • %s)",
                                            displayDigits(fb.question.a.toString()),
                                            displayDigits(fb.question.b.toString()),
                                            displayDigits(fb.question.answer.toString()),
                                            fb.responseTimeSec,
                                            fb.speedTier.arabicLabel,
                                        )
                                    } else {
                                        "✗ \u2066${displayDigits(fb.question.a.toString())} × ${displayDigits(fb.question.b.toString())}\u2069 — إجابة غير صحيحة"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = bgColor,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(6.dp),
                                )
                            }
                        }
                    }

                    if (showTenPerPageSheet) {
                        // 10 QUESTIONS PER PAGE FAST SHEET (2x5 colorful grid)
                        TenQuestionsSheet(
                            pageQuestions = state.pageQuestions,
                            pageAttempts = state.pageAttempts,
                            activeSlotInPage = state.activeSlotInPage,
                            currentInput = state.currentInput,
                            pageNumber = state.pageNumber,
                            arabicNumeralsEnabled = arabicNumeralsEnabled,
                            onSelectSlot = onSelectSlotInPage,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        // Single-Question Crisp Focus Card (Oral-First or Single-Item mode)
                        AnimatedContent(
                            targetState = state.currentQuestion to state.questionIndex,
                            transitionSpec = {
                                (fadeIn(tween(80)) + scaleIn(tween(80), initialScale = 0.96f))
                                    .togetherWith(fadeOut(tween(60)))
                            },
                            label = "question_transition",
                            modifier = Modifier.weight(1f),
                        ) { (q, _) ->
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(24.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                    border = BorderStroke(1.5.dp, RoyalSapphire.copy(alpha = 0.35f)),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 20.dp, horizontal = 14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        if (!state.mode.isTimedChallengeStage) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(8.dp),
                                            ) {
                                                Text(
                                                    text = q.reason.arabicBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                        }

                                        // Keep arithmetic token order exactly as written: a × b = answer.
                                        // LTR here controls only equation placement; the surrounding screen remains RTL.
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.testTag("question_equation_text"),
                                            ) {
                                                Text(
                                                    text = if (arabicNumeralsEnabled) toArabicDigits(q.a.toString()) else q.a.toString(),
                                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp, textDirection = TextDirection.Ltr),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text("×", style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp), color = MaterialTheme.colorScheme.onSurface)
                                                Text(
                                                    text = if (arabicNumeralsEnabled) toArabicDigits(q.b.toString()) else q.b.toString(),
                                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp, textDirection = TextDirection.Ltr),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text("=", style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp), color = MaterialTheme.colorScheme.onSurface)
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                                    shape = RoundedCornerShape(14.dp),
                                                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                                                ) {
                                                    Text(
                                                        text = if (state.currentInput.isEmpty()) "؟" else displayDigits(state.currentInput),
                                                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp, textDirection = TextDirection.Ltr),
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp).testTag("answer_input_box"),
                                                    )
                                                }
                                            }
                                        }

                                        if (!state.mode.isTimedChallengeStage) {
                                            TextButton(
                                                onClick = onToggleHint,
                                                modifier = Modifier.testTag("in_game_hint_button"),
                                            ) {
                                                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(stringResource(R.string.btn_trick))
                                            }
                                            AnimatedVisibility(visible = state.showHintInGame) {
                                                val trick = remember(q) { MemoryTricksEngine.getTrick(q.a, q.b) }
                                                Surface(
                                                    color = ChampionshipGold.copy(alpha = 0.16f),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Column(modifier = Modifier.padding(10.dp)) {
                                                        Text(trick.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                                        Text(trick.explanation, style = MaterialTheme.typography.bodyMedium)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Voice Recognition Bar
                    VoiceControlRow(
                        voiceState = voiceState,
                        languageLabel = voiceLang.label,
                        isOralFirst = state.mode.isOralFirstTrack,
                        permissionRationaleVisible = permissionRationaleVisible,
                        onMicClick = {
                            if (voiceState is VoiceUiState.Listening) {
                                voiceManager.stopListening()
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    permissionRationaleVisible = false
                                    voiceManager.startListening(
                                        expectedAnswer = state.currentQuestion.answer,
                                        continuous = useContinuousVoice,
                                    ) { spoken, _ ->
                                        onVoiceAnswer(spoken)
                                    }
                                } else {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        onToggleLanguage = { voiceManager.toggleLanguage() },
                    )

                    // Custom Built-In Arabic Numeral Keypad (0 reliance on phone keyboard)
                    ArabicNumericKeypad(
                        arabicNumeralsEnabled = arabicNumeralsEnabled,
                        onDigitClick = { digit ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDigitClick(digit)
                        },
                        onClearClick = onClearClick,
                        onBackspaceClick = onBackspaceClick,
                        onSubmitClick = onSubmitClick,
                        submitEnabled = state.currentInput.isNotEmpty(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TenQuestionsSheet(
    pageQuestions: List<MultiplicationQuestion>,
    pageAttempts: Map<Int, SessionAttempt>,
    activeSlotInPage: Int,
    currentInput: String,
    pageNumber: Int,
    arabicNumeralsEnabled: Boolean,
    onSelectSlot: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val display: (String) -> String = { s ->
        if (arabicNumeralsEnabled) toArabicDigits(s) else s
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ten_questions_sheet"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, RoyalSapphire.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ورقة الصفحة ${display(pageNumber.toString())} (${display(pageQuestions.size.toString())} مسائل)",
                    style = MaterialTheme.typography.labelLarge,
                    color = RoyalSapphire,
                )
                Text(
                    text = "اضغط أي مسألة أو اكتب مباشرة",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // 5 rows × 2 columns = 10 questions at once
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat((pageQuestions.size + 1) / 2) { rowIndex ->
                    val rowStart = rowIndex * 2
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        for (col in 0..1) {
                            val slotIndex = rowStart + col
                            if (slotIndex < pageQuestions.size) {
                                val q = pageQuestions[slotIndex]
                                val attempt = pageAttempts[slotIndex]
                                val isActive = slotIndex == activeSlotInPage && attempt == null
                                val bgColor by animateColorAsState(
                                    targetValue = when {
                                        attempt != null && attempt.isCorrect -> EmeraldFast.copy(alpha = 0.14f)
                                        attempt != null && !attempt.isCorrect -> CrimsonError.copy(alpha = 0.14f)
                                        isActive -> ChampionshipGold.copy(alpha = 0.22f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    },
                                    animationSpec = tween(90),
                                    label = "slot_bg",
                                )
                                val borderColor = when {
                                    attempt != null && attempt.isCorrect -> EmeraldFast
                                    attempt != null && !attempt.isCorrect -> CrimsonError
                                    isActive -> RoyalSapphire
                                    else -> MaterialTheme.colorScheme.outline
                                }

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clickable(enabled = attempt == null) { onSelectSlot(slotIndex) }
                                        .testTag("sheet_slot_$slotIndex"),
                                    color = bgColor,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(if (isActive) 2.5.dp else 1.dp, borderColor),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        val globalNum = (pageNumber - 1) * 10 + slotIndex + 1
                                        Text(
                                            text = "${display(globalNum.toString())}.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Text(
                                                    text = display(q.a.toString()),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, textDirection = TextDirection.Ltr),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text("×", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 17.sp))
                                                Text(
                                                    text = display(q.b.toString()),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, textDirection = TextDirection.Ltr),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text("=", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 17.sp))
                                                val ansText = when {
                                                    attempt != null -> display((attempt.userAnswer ?: 0).toString())
                                                    isActive && currentInput.isNotEmpty() -> display(currentInput)
                                                    isActive -> "؟"
                                                    else -> "__"
                                                }
                                                Text(
                                                    text = ansText,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, textDirection = TextDirection.Ltr),
                                                    color = when {
                                                        attempt != null && attempt.isCorrect -> EmeraldFast
                                                        attempt != null -> CrimsonError
                                                        isActive -> RoyalSapphire
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = if (isActive) Modifier.testTag("answer_input_box") else Modifier,
                                                )
                                            }
                                        }
                                        if (attempt != null) {
                                            Text(
                                                text = if (attempt.isCorrect) "✓" else "✗",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (attempt.isCorrect) EmeraldFast else CrimsonError,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        } else {
                                            Spacer(Modifier.width(10.dp))
                                        }
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceControlRow(
    voiceState: VoiceUiState,
    languageLabel: String,
    isOralFirst: Boolean,
    permissionRationaleVisible: Boolean,
    onMicClick: () -> Unit,
    onToggleLanguage: () -> Unit,
) {
    val isListening = voiceState is VoiceUiState.Listening
    Surface(
        color = if (isListening) EmeraldFast.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = if (isOralFirst) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = onMicClick,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (isListening) EmeraldFast else MaterialTheme.colorScheme.primary)
                            .testTag("voice_mic_button"),
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = "إجابة صوتية",
                            tint = Color.White,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    val statusText = when (voiceState) {
                        VoiceUiState.Idle -> if (isOralFirst) {
                            "انطق المسألة والإجابة أو الناتج مباشرة"
                        } else {
                            stringResource(R.string.voice_hint_idle)
                        }
                        is VoiceUiState.Listening -> if (voiceState.partialText.isNotBlank()) {
                            "سمعت: ${voiceState.partialText}"
                        } else {
                            stringResource(R.string.voice_hint_listening)
                        }
                        is VoiceUiState.Recognized -> "تم التعرف: ${voiceState.number}"
                        is VoiceUiState.Error -> voiceState.message
                        is VoiceUiState.Unavailable -> voiceState.message
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                OutlinedButton(
                    onClick = onToggleLanguage,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("voice_lang_toggle"),
                ) {
                    Text(languageLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
            if (permissionRationaleVisible) {
                Text(
                    text = stringResource(R.string.voice_permission_rationale),
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonError,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun ArabicNumericKeypad(
    arabicNumeralsEnabled: Boolean,
    onDigitClick: (Char) -> Unit,
    onClearClick: () -> Unit,
    onBackspaceClick: () -> Unit,
    onSubmitClick: () -> Unit,
    submitEnabled: Boolean,
) {
    val rows = listOf(
        listOf('1', '2', '3'),
        listOf('4', '5', '6'),
        listOf('7', '8', '9'),
    )
    val labelForDigit: (Char) -> String = { d ->
        if (arabicNumeralsEnabled) toArabicDigits(d.toString()) else d.toString()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEachIndexed { rowIdx, rowDigits ->
                val accent = vibrantKeypadColors[rowIdx % vibrantKeypadColors.size]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rowDigits.forEach { digit ->
                        FilledTonalButton(
                            onClick = { onDigitClick(digit) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("keypad_$digit"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = accent.copy(alpha = 0.14f),
                                contentColor = accent,
                            ),
                        ) {
                            Text(
                                text = labelForDigit(digit),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = onClearClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("keypad_clear"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(stringResource(R.string.btn_clear), fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    onClick = { onDigitClick('0') },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("keypad_0"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = RoyalSapphire.copy(alpha = 0.14f),
                        contentColor = RoyalSapphire,
                    ),
                ) {
                    Text(
                        text = labelForDigit('0'),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                    )
                }
                OutlinedButton(
                    onClick = onBackspaceClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("keypad_backspace"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "حذف رقم")
                }
            }
            Button(
                onClick = onSubmitClick,
                enabled = submitEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("keypad_submit"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldFast,
                    contentColor = Color.White,
                ),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.btn_submit),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

@Composable
private fun MemoryTrickFeedbackCard(
    feedback: AnswerFeedback,
    arabicNumeralsEnabled: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isWrong = !feedback.isCorrect
    val borderColor = if (isWrong) CrimsonError else DelayAmber
    val display: (Int) -> String = { n ->
        if (arabicNumeralsEnabled) toArabicDigits(n.toString()) else n.toString()
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(2.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (isWrong) {
                    "إجابة غير صحيحة — لنتعلّم طريقة حفظها!"
                } else {
                    String.format(
                        Locale.US,
                        "صحيح! لكن استغرقت %.1f ثانية — لنسرّع تذكّرها!",
                        feedback.responseTimeSec,
                    )
                },
                style = MaterialTheme.typography.titleMedium,
                color = borderColor,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(RoyalSapphire.copy(alpha = 0.14f), ChampionshipGold.copy(alpha = 0.18f))
                        )
                    ),
            ) {
                Text(
                    text = formatMultiplicationEquation(
                        feedback.question.a,
                        feedback.question.b,
                        result = display(feedback.question.answer),
                        arabicNumeralsEnabled = arabicNumeralsEnabled,
                    ),
                    style = MaterialTheme.typography.displayMedium.copy(textDirection = TextDirection.Ltr),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                )
            }

            Surface(
                color = ChampionshipGold.copy(alpha = 0.14f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = DelayAmber)
                        Spacer(Modifier.width(6.dp))
                        Text(feedback.trick.title, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(feedback.trick.explanation, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        feedback.trick.visualStep,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("continue_after_trick_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(stringResource(R.string.btn_next_question), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
