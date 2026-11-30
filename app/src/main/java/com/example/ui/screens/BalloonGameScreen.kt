package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.PythagorasRepository
import com.example.domain.formatMultiplicationEquation
import com.example.domain.toArabicDigits
import com.example.speech.VoiceAnswerManager
import com.example.speech.VoiceUiState
import com.example.ui.BalloonGameUiState
import com.example.ui.BalloonItem
import com.example.ui.PopEffect
import com.example.ui.WrongBalloonFeedback
import com.example.ui.components.MathHeroMascot
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DelayAmber
import com.example.ui.theme.EmeraldFast
import com.example.ui.theme.RoyalSapphire
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val balloonPalette = listOf(
    Color(0xFFEF4444),
    Color(0xFF2563EB),
    Color(0xFF059669),
    Color(0xFFD97706),
    Color(0xFF7C3AED),
)

@Composable
fun BalloonGameScreen(
    state: BalloonGameUiState,
    arabicNumeralsEnabled: Boolean,
    onVoiceAnswer: (Int) -> Unit,
    onUpdateBalloonCount: (Int) -> Unit,
    onFinishEarly: () -> Unit,
    onExit: () -> Unit,
    onNavigateToResult: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val voiceManager = remember(context) { VoiceAnswerManager(context) }
    val voiceState by voiceManager.voiceState.collectAsState()
    val voiceLang by voiceManager.language.collectAsState()
    var permissionDenied by remember { mutableStateOf(false) }
    var userPausedMic by remember { mutableStateOf(false) }
    var showBalloonCountMenu by remember { mutableStateOf(false) }

    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 85) }.getOrNull()
    }

    val expectedAnswers = remember(state.balloons) {
        state.balloons.map { it.question.answer }.toSet()
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceManager.destroy()
            runCatching { toneGenerator?.release() }
        }
    }

    // The spoken result is matched against every currently visible balloon in the ViewModel
    // AND passed to VoiceAnswerManager for instant partial-result detection.
    val startVoiceLoop = remember(voiceManager, onVoiceAnswer) {
        { targets: Set<Int> ->
            voiceManager.startListening(
                expectedAnswers = targets,
                continuous = true,
            ) { spoken, _ ->
                onVoiceAnswer(spoken)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            permissionDenied = false
            userPausedMic = false
            startVoiceLoop(expectedAnswers)
        } else {
            permissionDenied = true
        }
    }

    // Auto-start continuous voice listening immediately when entering Balloon Pop
    LaunchedEffect(Unit) {
        if (!state.isFinished) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                permissionDenied = false
                startVoiceLoop(expectedAnswers)
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    // Keep VoiceAnswerManager synced with every visible balloon's answer for instant partial matching
    LaunchedEffect(expectedAnswers, state.isFinished) {
        if (!state.isFinished) {
            voiceManager.updateExpectedAnswers(expectedAnswers)
        }
    }

    // Auto-pause on ON_PAUSE and auto-resume continuous voice on ON_RESUME
    DisposableEffect(lifecycleOwner, state.isFinished, userPausedMic) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> voiceManager.stopListening()
                Lifecycle.Event.ON_RESUME -> {
                    if (!state.isFinished && !userPausedMic) {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            permissionDenied = false
                            startVoiceLoop(expectedAnswers)
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Pop haptic + acoustic feedback on every balloon pop / wrong spoken answer
    LaunchedEffect(state.lastPopEffect?.id) {
        val effect = state.lastPopEffect ?: return@LaunchedEffect
        if (effect.isCorrect) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 110) }
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 130) }
        }
    }

    LaunchedEffect(state.isFinished) {
        if (state.isFinished) {
            voiceManager.stopListening()
            onNavigateToResult()
        }
    }

    BackHandler {
        voiceManager.stopListening()
        onExit()
    }

    val displayDigits: (String) -> String = { s ->
        if (arabicNumeralsEnabled) toArabicDigits(s) else s
    }

    val totalAnswered = state.correctCount + state.wrongCount
    val accuracyPct = if (totalAnswered > 0) (state.correctCount * 100) / totalAnswered else 100

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0F2952),
                            Color(0xFF1D4ED8),
                            Color(0xFFDBEAFE),
                        )
                    )
                )
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Top HUD
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            voiceManager.stopListening()
                            onExit()
                        },
                        modifier = Modifier.testTag("balloon_back_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                            tint = Color.White,
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MathHeroMascot(size = 32.dp)
                        Text(
                            text = "🎈 بالونات التحدي الصوتي",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "✓ ${displayDigits(state.correctCount.toString())}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF6EE7B7),
                            )
                            Text(
                                text = "✗ ${displayDigits(state.wrongCount.toString())}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFFCA5A5),
                            )
                            Text(
                                text = "دقة ${displayDigits(accuracyPct.toString())}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                            )
                            Text(
                                text = String.format(Locale.US, "سرعة %.1f×", state.speedMultiplier),
                                style = MaterialTheme.typography.labelMedium,
                                color = ChampionshipGold,
                            )
                        }
                    }

                    val timerColor = when {
                        state.remainingSeconds <= 10 -> Color(0xFFFCA5A5)
                        state.remainingSeconds <= 20 -> ChampionshipGold
                        else -> Color.White
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = timerColor, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${displayDigits(state.remainingSeconds.toString())}ث",
                                style = MaterialTheme.typography.labelLarge,
                                color = timerColor,
                            )
                        }
                    }
                }

                // Streak, XP & Quick Balloon-Count Selector Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
                                Text("+${state.sessionXp} XP", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }

                        Box {
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .clickable { showBalloonCountMenu = true }
                                    .testTag("balloon_count_quick_chip"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "🎈 ×${displayDigits(state.maxVisibleBalloons.toString())}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Icon(
                                        Icons.Rounded.ArrowDropDown,
                                        contentDescription = "تغيير عدد البالونات",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showBalloonCountMenu,
                                onDismissRequest = { showBalloonCountMenu = false },
                            ) {
                                (PythagorasRepository.MIN_BALLOON_MAX_COUNT..
                                    PythagorasRepository.MAX_BALLOON_MAX_COUNT).forEach { count ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (count == 1) {
                                                    "بالونة واحدة (${displayDigits("1")})"
                                                } else {
                                                    "${displayDigits(count.toString())} بالونات دفعة واحدة"
                                                },
                                                fontWeight = if (count == state.maxVisibleBalloons) FontWeight.Bold else FontWeight.Normal,
                                            )
                                        },
                                        onClick = {
                                            onUpdateBalloonCount(count)
                                            showBalloonCountMenu = false
                                        },
                                    )
                                }
                            }
                        }

                        if (state.streak >= 2) {
                            Surface(
                                color = EmeraldFast.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Text("تتابع ×${displayDigits(state.streak.toString())}", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }
                            }
                        }
                    }

                    TextButton(
                        onClick = {
                            voiceManager.stopListening()
                            onFinishEarly()
                        },
                        modifier = Modifier.testTag("balloon_finish_button"),
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إنهاء", color = Color.White)
                    }
                }

                // Sky Balloon Canvas Area (LTR coordinates so Compose offsets match Canvas pixels)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF1E3A8A).copy(alpha = 0.38f),
                                        Color(0xFF93C5FD).copy(alpha = 0.25f),
                                    )
                                )
                            )
                            .testTag("balloon_sky_arena"),
                    ) {
                        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
                        val heightPx = with(LocalDensity.current) { maxHeight.toPx() }
                        val (balloonWidthDp, balloonHeightDp, equationFontSize) = when {
                            state.maxVisibleBalloons >= 5 -> Triple(76.dp, 102.dp, 16.sp)
                            state.maxVisibleBalloons == 4 -> Triple(88.dp, 114.dp, 18.sp)
                            else -> Triple(108.dp, 132.dp, 22.sp)
                        }
                        val balloonWidthPx = with(LocalDensity.current) { balloonWidthDp.toPx() }
                        val balloonHeightPx = with(LocalDensity.current) { balloonHeightDp.toPx() }

                        val activeId = state.activeBalloon?.id

                        state.balloons.forEach { balloon ->
                            val isFocused = balloon.id == activeId
                            val swayPx = sin(balloon.yProgress * 10f + balloon.id) * 6f
                            val xPx = (balloon.xFraction * widthPx - balloonWidthPx / 2f + swayPx)
                                .coerceIn(6f, (widthPx - balloonWidthPx - 6f).coerceAtLeast(6f))
                            val yPx = ((1f - balloon.yProgress) * (heightPx - balloonHeightPx))
                                .coerceIn(0f, (heightPx - balloonHeightPx).coerceAtLeast(0f))

                            val wrongForThisBalloon = state.lastWrongFeedback?.takeIf { it.balloonId == balloon.id }

                            BalloonNode(
                                balloon = balloon,
                                isFocused = isFocused,
                                isUrgent = balloon.yProgress > 0.72f,
                                wrongFeedback = wrongForThisBalloon,
                                arabicNumerals = arabicNumeralsEnabled,
                                fontSize = equationFontSize,
                                modifier = Modifier
                                    .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                                    .size(balloonWidthDp, balloonHeightDp),
                            )
                        }

                        // Render all recent pop explosions concurrently so rapid consecutive hits never cut off
                        state.activePopEffects.filter { it.isCorrect }.forEach { effect ->
                            val ex = (effect.xFraction * widthPx).coerceIn(56f, (widthPx - 56f).coerceAtLeast(56f))
                            val ey = ((1f - effect.yProgress) * (heightPx - balloonHeightPx) + balloonHeightPx * 0.38f)
                                .coerceIn(56f, (heightPx - 56f).coerceAtLeast(56f))
                            PopBurstOverlay(
                                effect = effect,
                                arabicNumerals = arabicNumeralsEnabled,
                                centerX = ex,
                                centerY = ey,
                                arenaWidthPx = widthPx,
                            )
                        }

                        if (state.isFinished && state.result != null) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.96f),
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(2.dp, ChampionshipGold),
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(16.dp)
                                        .testTag("balloon_finished_fallback_card"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text("انتهت جولة البالونات!", style = MaterialTheme.typography.titleLarge, color = RoyalSapphire)
                                        Text(
                                            text = "الصحيح: ${displayDigits(state.result.correctCount.toString())} • الدقة: ${displayDigits(state.result.accuracyPercent.toString())}%",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Button(onClick = onNavigateToResult) {
                                            Text("عرض النتيجة الكاملة")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Brief Trick Reminder when missed or wrong
                AnimatedVisibility(visible = state.lastTrickHint != null) {
                    state.lastTrickHint?.let { hint ->
                        Surface(
                            color = DelayAmber.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "💡 تذكّر: $hint",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                    }
                }

                // Voice-Only Control Dock (Continuous Voice + Live Heard Number Confirmation)
                VoiceOnlyBalloonDock(
                    visibleBalloonCount = state.balloons.size,
                    arabicNumerals = arabicNumeralsEnabled,
                    voiceState = voiceState,
                    lastPopEffect = state.lastPopEffect,
                    lastWrongFeedback = state.lastWrongFeedback,
                    languageLabel = voiceLang.label,
                    permissionDenied = permissionDenied,
                    userPausedMic = userPausedMic,
                    onToggleMic = {
                        if (voiceState is VoiceUiState.Listening) {
                            userPausedMic = true
                            voiceManager.stopListening()
                        } else {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                permissionDenied = false
                                userPausedMic = false
                                startVoiceLoop(expectedAnswers)
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    onToggleLanguage = { voiceManager.toggleLanguage() },
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                )
            }
        }
    }
}

@Composable
private fun VoiceOnlyBalloonDock(
    visibleBalloonCount: Int,
    arabicNumerals: Boolean,
    voiceState: VoiceUiState,
    lastPopEffect: PopEffect?,
    lastWrongFeedback: WrongBalloonFeedback?,
    languageLabel: String,
    permissionDenied: Boolean,
    userPausedMic: Boolean,
    onToggleMic: () -> Unit,
    onToggleLanguage: () -> Unit,
    onRequestPermission: () -> Unit,
) {
    val displayDigits: (String) -> String = { s ->
        if (arabicNumerals) toArabicDigits(s) else s
    }
    val isListening = voiceState is VoiceUiState.Listening ||
        voiceState is VoiceUiState.Recognized ||
        (!userPausedMic && voiceState is VoiceUiState.Error)
    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (voiceState is VoiceUiState.Listening) 1.14f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    Surface(
        color = Color.White.copy(alpha = 0.96f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            width = 2.dp,
            color = when {
                voiceState is VoiceUiState.Recognized -> EmeraldFast
                lastWrongFeedback != null && lastPopEffect?.isCorrect == false -> CrimsonError
                isListening -> EmeraldFast
                else -> RoyalSapphire
            },
        ),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("balloon_voice_dock"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = if (visibleBalloonCount > 0) {
                            "انطق ناتج أي بالونة"
                        } else {
                            "استعد للبالونة التالية…"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = RoyalSapphire,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.testTag("balloon_active_question"),
                    )
                    if (!userPausedMic && !permissionDenied && voiceState !is VoiceUiState.Unavailable) {
                        Surface(
                            color = EmeraldFast.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "استماع مستمر",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldFast,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onToggleLanguage,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("balloon_voice_lang_toggle"),
                ) {
                    Text(languageLabel, style = MaterialTheme.typography.labelLarge)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconButton(
                    onClick = onToggleMic,
                    modifier = Modifier
                        .size(54.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(if (isListening) EmeraldFast else RoyalSapphire)
                        .testTag("balloon_voice_button"),
                ) {
                    Icon(
                        imageVector = when {
                            isListening -> Icons.Rounded.GraphicEq
                            voiceState is VoiceUiState.Idle -> Icons.Rounded.Mic
                            else -> Icons.Rounded.MicOff
                        },
                        contentDescription = "تحدث لتفجير البالونة",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    val partialNum = (voiceState as? VoiceUiState.Listening)?.parsedNumber
                    val (statusText, statusColor) = when {
                        permissionDenied ->
                            "يرجى منح إذن الميكروفون لتفجير البالونات بالصوت" to CrimsonError
                        voiceState is VoiceUiState.Recognized ->
                            "💥 صحيح! سمعت ${displayDigits(voiceState.number.toString())} — انفجرت البالونة!" to EmeraldFast
                        voiceState is VoiceUiState.Listening -> {
                            val heard = voiceState.partialText
                            when {
                                partialNum != null ->
                                    "🎙️ سمعت: ${displayDigits(partialNum.toString())} («$heard»)" to RoyalSapphire
                                heard.isNotBlank() ->
                                    "🎙️ سمعت: «$heard»" to EmeraldFast
                                lastPopEffect?.isCorrect == false && lastWrongFeedback != null ->
                                    "✗ سمعت ${displayDigits(lastWrongFeedback.spokenNumber.toString())} — ليست إجابة ظاهرة" to CrimsonError
                                else ->
                                    "🎙️ الميكروفون جاهز باستمرار — انطق الناتج فوراً…" to EmeraldFast
                            }
                        }
                        voiceState is VoiceUiState.Unavailable -> voiceState.message to CrimsonError
                        voiceState is VoiceUiState.Error -> voiceState.message to DelayAmber
                        else -> "اضغط الميكروفون لتفعيل الاستجابة الصوتية المستمرة" to Color(0xFF1E293B)
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                    )
                    Text(
                        text = "تنفجر البالونة فور نطق الناتج الصحيح دون أي تأخير",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF64748B),
                    )
                }
            }

            if (permissionDenied) {
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("balloon_grant_mic_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSapphire),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("منح إذن الميكروفون الآن")
                }
            }
        }
    }
}

@Composable
private fun BalloonNode(
    balloon: BalloonItem,
    isFocused: Boolean,
    isUrgent: Boolean,
    wrongFeedback: WrongBalloonFeedback?,
    arabicNumerals: Boolean,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val baseColor = balloonPalette[balloon.colorIndex % balloonPalette.size]
    val displayDigits: (String) -> String = { s ->
        if (arabicNumerals) toArabicDigits(s) else s
    }

    // Spawn pop-in scale animation
    val spawnScale = remember(balloon.id) { Animatable(0.65f) }
    LaunchedEffect(balloon.id) {
        spawnScale.animateTo(1f, animationSpec = tween(220, easing = FastOutSlowInEasing))
    }

    // Wrong spoken number shake + flash animation directly on the balloon
    val shakeOffset = remember(wrongFeedback?.id) { Animatable(0f) }
    val wrongOverlayAlpha = remember(wrongFeedback?.id) { Animatable(0f) }
    LaunchedEffect(wrongFeedback?.id) {
        if (wrongFeedback != null) {
            wrongOverlayAlpha.snapTo(1f)
            shakeOffset.snapTo(0f)
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 420
                    -14f at 70
                    14f at 140
                    -10f at 210
                    10f at 280
                    -5f at 350
                },
            )
            wrongOverlayAlpha.animateTo(0f, animationSpec = tween(700))
        }
    }

    val isShowingWrong = wrongFeedback != null && wrongOverlayAlpha.value > 0.05f

    Box(
        modifier = modifier
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .scale(spawnScale.value),
        contentAlignment = Alignment.TopCenter,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val ovalHeight = h * 0.76f

            // Wavy string
            val stringPath = Path().apply {
                moveTo(w / 2f, ovalHeight + 4f)
                quadraticTo(w * 0.38f, h * 0.88f, w * 0.55f, h)
            }
            drawPath(
                path = stringPath,
                color = Color.White.copy(alpha = 0.85f),
                style = Stroke(width = 3f),
            )

            // Balloon knot
            val knotPath = Path().apply {
                moveTo(w * 0.44f, ovalHeight)
                lineTo(w * 0.56f, ovalHeight)
                lineTo(w * 0.50f, ovalHeight + 8f)
                close()
            }
            drawPath(path = knotPath, color = baseColor)

            // Balloon body
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(baseColor.copy(alpha = 0.85f), baseColor),
                    center = Offset(w * 0.35f, ovalHeight * 0.32f),
                    radius = w * 0.8f,
                ),
                size = androidx.compose.ui.geometry.Size(w, ovalHeight),
            )

            // Highlight / Urgency / Wrong feedback ring directly on balloon
            when {
                isShowingWrong -> {
                    drawOval(
                        color = CrimsonError.copy(alpha = wrongOverlayAlpha.value),
                        size = androidx.compose.ui.geometry.Size(w, ovalHeight),
                        style = Stroke(width = 8f),
                    )
                }
                isUrgent -> {
                    drawOval(
                        color = Color(0xFFFCA5A5),
                        size = androidx.compose.ui.geometry.Size(w, ovalHeight),
                        style = Stroke(width = 7f),
                    )
                }
                isFocused -> {
                    drawOval(
                        color = ChampionshipGold,
                        size = androidx.compose.ui.geometry.Size(w, ovalHeight),
                        style = Stroke(width = 5f),
                    )
                }
            }

            // Gloss shine
            drawOval(
                color = Color.White.copy(alpha = 0.34f),
                topLeft = Offset(w * 0.2f, ovalHeight * 0.14f),
                size = androidx.compose.ui.geometry.Size(w * 0.22f, ovalHeight * 0.28f),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.76f),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = formatMultiplicationEquation(
                    balloon.question.a,
                    balloon.question.b,
                    result = null,
                    arabicNumeralsEnabled = arabicNumerals,
                    showEquals = false,
                ),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = fontSize,
                    textDirection = TextDirection.Rtl,
                ),
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
            )
        }

        // Heard wrong-number badge directly on the balloon
        if (isShowingWrong && wrongFeedback != null) {
            Surface(
                color = CrimsonError,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.5.dp, Color.White),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .alpha(wrongOverlayAlpha.value)
                    .testTag("balloon_wrong_badge_${balloon.id}"),
            ) {
                Text(
                    text = "✗ ${displayDigits(wrongFeedback.spokenNumber.toString())}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun PopBurstOverlay(
    effect: PopEffect,
    arabicNumerals: Boolean,
    centerX: Float,
    centerY: Float,
    arenaWidthPx: Float,
) {
    val progress = remember(effect.id) { Animatable(0f) }
    LaunchedEffect(effect.id) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 680))
    }

    val displayDigits: (String) -> String = { s ->
        if (arabicNumerals) toArabicDigits(s) else s
    }

    val p = progress.value
    if (p < 0.99f) {
        val balloonColor = balloonPalette[effect.colorIndex % balloonPalette.size]
        val primaryBurst = if (effect.isCorrect) ChampionshipGold else CrimsonError
        val secondaryBurst = if (effect.isCorrect) EmeraldFast else DelayAmber
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = 28f + p * 125f
                val alpha = (1f - p).coerceIn(0f, 1f)

                // Central flash
                if (p < 0.35f) {
                    val flashAlpha = ((0.35f - p) / 0.35f) * 0.7f
                    drawCircle(
                        color = Color.White.copy(alpha = flashAlpha),
                        radius = 36f + p * 70f,
                        center = Offset(centerX, centerY),
                    )
                }

                // 16 exploding confetti particles
                for (i in 0 until 16) {
                    val angle = (i * 22.5) * Math.PI / 180.0
                    val dist = radius * when (i % 3) {
                        0 -> 1.05f
                        1 -> 0.78f
                        else -> 0.56f
                    }
                    val px = centerX + (cos(angle) * dist).toFloat()
                    val py = centerY + (sin(angle) * dist).toFloat()
                    val particleColor = when (i % 3) {
                        0 -> primaryBurst
                        1 -> secondaryBurst
                        else -> balloonColor
                    }
                    drawCircle(
                        color = particleColor.copy(alpha = alpha),
                        radius = (13f - p * 6f).coerceAtLeast(3f),
                        center = Offset(px, py),
                    )
                }

                // Double shockwave rings
                drawCircle(
                    color = primaryBurst.copy(alpha = alpha * 0.85f),
                    radius = radius * 0.82f,
                    center = Offset(centerX, centerY),
                    style = Stroke(width = (8f * alpha).coerceAtLeast(2f)),
                )
                drawCircle(
                    color = balloonColor.copy(alpha = alpha * 0.65f),
                    radius = radius * 0.54f,
                    center = Offset(centerX, centerY),
                    style = Stroke(width = (5f * alpha).coerceAtLeast(1.5f)),
                )
            }

            val badgeHalfWidthPx = with(LocalDensity.current) { 64.dp.toPx() }
            val maxBadgeLeftPx = (arenaWidthPx - badgeHalfWidthPx * 2f - 8f).coerceAtLeast(8f)
            val labelOffsetX = (centerX - badgeHalfWidthPx).coerceIn(8f, maxBadgeLeftPx).roundToInt()
            val labelOffsetY = (centerY - p * 64f - 28f).coerceAtLeast(8f).roundToInt()
            val badgeScale = if (p < 0.2f) 0.7f + (p / 0.2f) * 0.45f else 1.15f - ((p - 0.2f) * 0.15f)
            val badgeText = if (effect.recognizedAnswer != null) {
                "✓ ${displayDigits(effect.recognizedAnswer.toString())} • +${displayDigits(effect.xpGain.toString())} XP 💥"
            } else {
                effect.label
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Surface(
                    color = if (effect.isCorrect) EmeraldFast else CrimsonError,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, ChampionshipGold),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .offset { IntOffset(labelOffsetX, labelOffsetY) }
                        .scale(badgeScale)
                        .alpha((1.15f - p).coerceIn(0f, 1f)),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}
