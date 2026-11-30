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
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.domain.toArabicDigits
import com.example.speech.VoiceAnswerManager
import com.example.speech.VoiceUiState
import com.example.ui.BalloonGameUiState
import com.example.ui.BalloonItem
import com.example.ui.PopEffect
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
    onFinishEarly: () -> Unit,
    onExit: () -> Unit,
    onNavigateToResult: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val voiceManager = remember(context) { VoiceAnswerManager(context) }
    val voiceState by voiceManager.voiceState.collectAsState()
    val voiceLang by voiceManager.language.collectAsState()
    var permissionDenied by remember { mutableStateOf(false) }

    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 65) }.getOrNull()
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceManager.destroy()
            runCatching { toneGenerator?.release() }
        }
    }

    // The spoken result is matched against every currently visible balloon in the ViewModel.
    val startVoiceLoop = remember(voiceManager, onVoiceAnswer) {
        {
            voiceManager.startListening(
                expectedAnswer = null,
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
            startVoiceLoop()
        } else {
            permissionDenied = true
        }
    }

    // Auto-start voice-only listening immediately when entering Balloon Pop
    LaunchedEffect(Unit) {
        if (!state.isFinished) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                permissionDenied = false
                startVoiceLoop()
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    // Pop haptic + acoustic feedback on every balloon pop / miss
    LaunchedEffect(state.lastPopEffect?.id) {
        val effect = state.lastPopEffect ?: return@LaunchedEffect
        if (effect.isCorrect) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 90) }
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 120) }
        }
    }

    LaunchedEffect(state.isFinished) {
        if (state.isFinished) {
            voiceManager.stopListening()
            onNavigateToResult()
        }
    }

    LaunchedEffect(state.activeBalloon?.id) {
        if (!state.isFinished) {
            voiceManager.updateExpectedAnswer(null)
        }
    }

    BackHandler {
        voiceManager.stopListening()
        onExit()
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
                                text = "✓ ${state.correctCount}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF6EE7B7),
                            )
                            Text(
                                text = "✗ ${state.wrongCount}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFFCA5A5),
                            )
                            Text(
                                text = "دقة $accuracyPct%",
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
                                text = "${state.remainingSeconds}ث",
                                style = MaterialTheme.typography.labelLarge,
                                color = timerColor,
                            )
                        }
                    }
                }

                // Streak & XP Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    Text("تتابع ×${state.streak}", style = MaterialTheme.typography.labelMedium, color = Color.White)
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

                // Sky Balloon Canvas Area
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF1E3A8A).copy(alpha = 0.35f),
                                    Color(0xFF93C5FD).copy(alpha = 0.25f),
                                )
                            )
                        )
                        .testTag("balloon_sky_arena"),
                ) {
                    val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
                    val heightPx = with(LocalDensity.current) { maxHeight.toPx() }
                    val balloonWidthDp = 112.dp
                    val balloonHeightDp = 136.dp
                    val balloonWidthPx = with(LocalDensity.current) { balloonWidthDp.toPx() }
                    val balloonHeightPx = with(LocalDensity.current) { balloonHeightDp.toPx() }

                    val activeId = state.activeBalloon?.id

                    state.balloons.forEach { balloon ->
                        val isFocused = balloon.id == activeId
                        val xPx = (balloon.xFraction * widthPx - balloonWidthPx / 2f)
                            .coerceIn(8f, (widthPx - balloonWidthPx - 8f).coerceAtLeast(8f))
                        val yPx = ((1f - balloon.yProgress) * (heightPx - balloonHeightPx))
                            .coerceIn(0f, (heightPx - balloonHeightPx).coerceAtLeast(0f))

                        BalloonNode(
                            balloon = balloon,
                            isFocused = isFocused,
                            arabicNumerals = arabicNumeralsEnabled,
                            modifier = Modifier
                                .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                                .size(balloonWidthDp, balloonHeightDp),
                        )
                    }

                    state.lastPopEffect?.let { effect ->
                        val ex = (effect.xFraction * widthPx).coerceIn(52f, widthPx - 52f)
                        val ey = ((1f - effect.yProgress) * (heightPx - balloonHeightPx) + balloonHeightPx / 2f)
                            .coerceIn(52f, heightPx - 52f)
                        PopBurstOverlay(
                            effect = effect,
                            centerX = ex,
                            centerY = ey,
                        )
                    }

                    if (state.isFinished && state.result != null) {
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
                                    text = "الصحيح: ${state.result.correctCount} • الدقة: ${state.result.accuracyPercent}%",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Button(onClick = onNavigateToResult) {
                                    Text("عرض النتيجة الكاملة")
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

                // Voice-Only Control Dock (No typing, no multiple-choice selection)
                VoiceOnlyBalloonDock(
                    activeEquation = if (state.balloons.isNotEmpty()) {
                        "انطق ناتج أي بالونة ظاهرة"
                    } else {
                        null
                    },
                    voiceState = voiceState,
                    languageLabel = voiceLang.label,
                    permissionDenied = permissionDenied,
                    onToggleMic = {
                        if (voiceState is VoiceUiState.Listening) {
                            voiceManager.stopListening()
                        } else {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                permissionDenied = false
                                startVoiceLoop()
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
    activeEquation: String?,
    voiceState: VoiceUiState,
    languageLabel: String,
    permissionDenied: Boolean,
    onToggleMic: () -> Unit,
    onToggleLanguage: () -> Unit,
    onRequestPermission: () -> Unit,
) {
    val isListening = voiceState is VoiceUiState.Listening
    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isListening) 1.14f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    Surface(
        color = Color.White.copy(alpha = 0.96f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            width = 2.dp,
            color = if (isListening) EmeraldFast else RoyalSapphire,
        ),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("balloon_voice_dock"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (activeEquation != null) {
                    Text(
                        text = activeEquation,
                        style = MaterialTheme.typography.titleLarge,
                        color = RoyalSapphire,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.testTag("balloon_active_question"),
                    )
                } else {
                    Text(
                        text = "استعد للبالونة التالية…",
                        style = MaterialTheme.typography.titleMedium,
                        color = RoyalSapphire,
                    )
                }

                OutlinedButton(
                    onClick = onToggleLanguage,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(36.dp)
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
                        .size(56.dp)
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
                        modifier = Modifier.size(28.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            permissionDenied -> "يرجى منح إذن الميكروفون لتفجير البالونات بالصوت"
                            voiceState is VoiceUiState.Listening -> {
                                val heard = voiceState.partialText
                                if (heard.isNotBlank()) "سمعت: «$heard»" else "🎙️ انطق الناتج بصوت واضح لتفجير البالونة…"
                            }
                            voiceState is VoiceUiState.Recognized -> "💥 رائع! سمعت ${voiceState.number}"
                            voiceState is VoiceUiState.Unavailable -> voiceState.message
                            voiceState is VoiceUiState.Error -> voiceState.message
                            else -> "اضغط الميكروفون وانطق ناتج الضرب"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = when {
                            permissionDenied || voiceState is VoiceUiState.Error || voiceState is VoiceUiState.Unavailable -> CrimsonError
                            isListening -> EmeraldFast
                            else -> Color(0xFF1E293B)
                        },
                    )
                    Text(
                        text = "تعتمد هذه اللعبة على النطق الصوتي فقط وتزداد سرعتها مع ارتفاع دقتك",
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
    arabicNumerals: Boolean,
    modifier: Modifier = Modifier,
) {
    val baseColor = balloonPalette[balloon.colorIndex % balloonPalette.size]

    Box(
        modifier = modifier,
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

            // Balloon body
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(baseColor.copy(alpha = 0.85f), baseColor),
                    center = Offset(w * 0.35f, ovalHeight * 0.32f),
                    radius = w * 0.8f,
                ),
                size = androidx.compose.ui.geometry.Size(w, ovalHeight),
            )

            // Highlight ring if currently focused target
            if (isFocused) {
                drawOval(
                    color = ChampionshipGold,
                    size = androidx.compose.ui.geometry.Size(w, ovalHeight),
                    style = Stroke(width = 6f),
                )
            }

            // Gloss shine
            drawOval(
                color = Color.White.copy(alpha = 0.32f),
                topLeft = Offset(w * 0.2f, ovalHeight * 0.14f),
                size = androidx.compose.ui.geometry.Size(w * 0.22f, ovalHeight * 0.28f),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (arabicNumerals) toArabicDigits(balloon.question.a.toString()) else balloon.question.a.toString(),
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 23.sp, textDirection = TextDirection.Ltr),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text("×", style = MaterialTheme.typography.titleLarge.copy(fontSize = 23.sp), color = Color.White, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = if (arabicNumerals) toArabicDigits(balloon.question.b.toString()) else balloon.question.b.toString(),
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 23.sp, textDirection = TextDirection.Ltr),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PopBurstOverlay(
    effect: PopEffect,
    centerX: Float,
    centerY: Float,
) {
    val progress = remember(effect.id) { Animatable(0f) }
    LaunchedEffect(effect.id) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 520))
    }

    val p = progress.value
    if (p < 0.99f) {
        val primaryBurst = if (effect.isCorrect) ChampionshipGold else CrimsonError
        val secondaryBurst = if (effect.isCorrect) EmeraldFast else DelayAmber
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = 26f + p * 105f
                val alpha = (1f - p).coerceIn(0f, 1f)
                for (i in 0 until 12) {
                    val angle = (i * 30.0) * Math.PI / 180.0
                    val dist = radius * if (i % 2 == 0) 1.0f else 0.72f
                    val px = centerX + (cos(angle) * dist).toFloat()
                    val py = centerY + (sin(angle) * dist).toFloat()
                    drawCircle(
                        color = (if (i % 2 == 0) primaryBurst else secondaryBurst).copy(alpha = alpha),
                        radius = (11f - p * 4f).coerceAtLeast(3f),
                        center = Offset(px, py),
                    )
                }
                drawCircle(
                    color = primaryBurst.copy(alpha = alpha * 0.75f),
                    radius = radius * 0.75f,
                    center = Offset(centerX, centerY),
                    style = Stroke(width = 6f),
                )
            }
            val labelOffsetX = with(LocalDensity.current) { centerX.roundToInt() - 56 }
            val labelOffsetY = with(LocalDensity.current) { (centerY - p * 52f).roundToInt() - 28 }
            Surface(
                color = if (effect.isCorrect) EmeraldFast else CrimsonError,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.offset { IntOffset(labelOffsetX, labelOffsetY) },
            ) {
                Text(
                    text = effect.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}
