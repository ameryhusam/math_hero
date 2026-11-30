package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.AchievementBadge
import com.example.domain.GameMode
import com.example.domain.SessionResult
import com.example.ui.BalloonGameUiState
import com.example.ui.HomeUiState
import com.example.ui.OralGameUiState
import com.example.ui.PythagorasViewModel
import com.example.ui.WrittenGameUiState
import com.example.ui.screens.AnalyticsAndTricksScreen
import com.example.ui.screens.BalloonGameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OralChallengeScreen
import com.example.ui.screens.ProgressDashboardScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TrainingHubScreen
import com.example.ui.screens.WrittenGameScreen
import com.example.ui.theme.PythagorasTheme

typealias GameViewModel = PythagorasViewModel

const val ROUTE_PATHWAYS = "pathways"
const val ROUTE_TRAINING = "training"
const val ROUTE_MASTERY = "mastery"
const val ROUTE_WRITTEN_GAME = "written_game"
const val ROUTE_ORAL_GAME = "oral_game"
const val ROUTE_BALLOON_GAME = "balloon_game"
const val ROUTE_ANALYTICS = "analytics"
const val ROUTE_RESULTS = "results"
const val ROUTE_SETTINGS = "settings"

private data class TopLevelTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String,
)

private val TopLevelTabs = listOf(
    TopLevelTab(
        route = ROUTE_PATHWAYS,
        label = "المسارات",
        icon = Icons.Rounded.EmojiEvents,
        testTag = "nav_tab_pathways",
    ),
    TopLevelTab(
        route = ROUTE_TRAINING,
        label = "التدريب",
        icon = Icons.Rounded.SportsEsports,
        testTag = "nav_tab_training",
    ),
    TopLevelTab(
        route = ROUTE_MASTERY,
        label = "الإتقان",
        icon = Icons.Rounded.Insights,
        testTag = "nav_tab_mastery",
    ),
)

private val TopLevelRoutes = TopLevelTabs.map { it.route }.toSet()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PythagorasTheme {
                PythagorasApp()
            }
        }
    }
}

@Composable
fun PythagorasApp(
    viewModel: GameViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in TopLevelRoutes

    val homeState by viewModel.homeState.collectAsState()
    val writtenState by viewModel.writtenState.collectAsState()
    val oralState by viewModel.oralState.collectAsState()
    val balloonState by viewModel.balloonState.collectAsState()
    val latestResult by viewModel.latestResult.collectAsState()
    val newlyUnlockedBadges by viewModel.newlyUnlockedBadges.collectAsState()

    val navigateToTab: (String) -> Unit = { targetRoute ->
        viewModel.refreshHomeState()
        navController.navigate(targetRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val startWrittenOrOralStage: (GameMode, Int?) -> Unit = { mode, focusTable ->
        viewModel.startWrittenGame(mode = mode, focusTable = focusTable)
        navController.navigate(ROUTE_WRITTEN_GAME) {
            launchSingleTop = true
        }
    }

    val startBalloon: () -> Unit = {
        viewModel.startBalloonGame()
        navController.navigate(ROUTE_BALLOON_GAME) {
            launchSingleTop = true
        }
    }

    val startFinalOral: () -> Unit = {
        val minStart = if (homeState.excludeTableOneInTraining) 2 else 1
        val suggestedStart = (homeState.weakestTable?.table ?: minStart).coerceIn(1, 8)
        viewModel.prepareOralChallenge(suggestedStart)
        navController.navigate(ROUTE_ORAL_GAME) {
            launchSingleTop = true
        }
    }

    val openAnalytics: () -> Unit = {
        viewModel.refreshHomeState()
        navController.navigate(ROUTE_ANALYTICS) {
            launchSingleTop = true
        }
    }

    val openHistory: () -> Unit = {
        viewModel.openHistoryResults()
        navController.navigate(ROUTE_RESULTS) {
            launchSingleTop = true
        }
    }

    val openSettings: () -> Unit = {
        navController.navigate(ROUTE_SETTINGS) {
            launchSingleTop = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Scaffold(
                contentWindowInsets = WindowInsets(0),
                bottomBar = {
                    if (showTopLevelNav && !isExpanded) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                        ) {
                            TopLevelTabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentRoute == tab.route,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .then(
                            if (showTopLevelNav && isExpanded) {
                                Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            } else {
                                Modifier
                            }
                        ),
                ) {
                    if (showTopLevelNav && isExpanded) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            TopLevelTabs.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentRoute == tab.route,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        PythagorasNavHost(
                            navController = navController,
                            viewModel = viewModel,
                            homeState = homeState,
                            writtenState = writtenState,
                            oralState = oralState,
                            balloonState = balloonState,
                            latestResult = latestResult,
                            newlyUnlockedBadges = newlyUnlockedBadges,
                            onNavigateToTab = navigateToTab,
                            onStartWrittenMode = startWrittenOrOralStage,
                            onStartBalloonGame = startBalloon,
                            onStartOralChallenge = startFinalOral,
                            onOpenAnalytics = openAnalytics,
                            onOpenHistory = openHistory,
                            onOpenSettings = openSettings,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PythagorasNavHost(
    navController: NavHostController,
    viewModel: GameViewModel,
    homeState: HomeUiState,
    writtenState: WrittenGameUiState,
    oralState: OralGameUiState,
    balloonState: BalloonGameUiState,
    latestResult: SessionResult?,
    newlyUnlockedBadges: List<AchievementBadge>,
    onNavigateToTab: (String) -> Unit,
    onStartWrittenMode: (GameMode, Int?) -> Unit,
    onStartBalloonGame: () -> Unit,
    onStartOralChallenge: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = ROUTE_PATHWAYS,
    ) {
        // Tab 1: Pathways (Main Menu + Immediate Competition Levels + Training/Balloon Launchers)
        composable(ROUTE_PATHWAYS) {
            HomeScreen(
                state = homeState,
                onStudentNameChange = viewModel::updateStudentName,
                onUserModeChange = viewModel::updateUserMode,
                onStartWrittenMode = onStartWrittenMode,
                onStartOralChallenge = onStartOralChallenge,
                onStartBalloonGame = onStartBalloonGame,
                onOpenTraining = { onNavigateToTab(ROUTE_TRAINING) },
                onOpenHistory = onOpenHistory,
                onOpenSettings = onOpenSettings,
            )
        }

        // Tab 2: Training & Voice Balloon Pop
        composable(ROUTE_TRAINING) {
            TrainingHubScreen(
                state = homeState,
                onStartBalloonGame = onStartBalloonGame,
                onStartAdaptive = { focusTable ->
                    onStartWrittenMode(GameMode.ADAPTIVE_TRAINING, focusTable)
                },
                onStartPractice = {
                    onStartWrittenMode(GameMode.PRACTICE, null)
                },
                onOpenAnalytics = onOpenAnalytics,
            )
        }

        // Tab 3: Mastery Map, Daily Progress & Results Summary
        composable(ROUTE_MASTERY) {
            ProgressDashboardScreen(
                state = homeState,
                onFocusTableClick = { table ->
                    onStartWrittenMode(GameMode.ADAPTIVE_TRAINING, table)
                },
                onOpenAnalytics = onOpenAnalytics,
                onOpenHistory = onOpenHistory,
                onOpenSettings = onOpenSettings,
            )
        }

        composable(ROUTE_WRITTEN_GAME) {
            WrittenGameScreen(
                state = writtenState,
                delayThresholdMs = homeState.delayThresholdMs,
                arabicNumeralsEnabled = homeState.arabicNumeralsEnabled,
                continuousVoiceEnabled = homeState.continuousVoiceEnabled,
                tenPerPageEnabled = homeState.tenPerPageEnabled,
                onDigitClick = viewModel::appendDigit,
                onBackspaceClick = viewModel::backspaceDigit,
                onClearClick = viewModel::clearDigits,
                onSubmitClick = { viewModel.submitWrittenAnswer(usedVoice = false) },
                onVoiceAnswer = viewModel::submitVoiceAnswer,
                onSelectSlotInPage = viewModel::selectSlotInPage,
                onToggleHint = viewModel::toggleInGameHint,
                onContinueAfterTrick = viewModel::continueAfterTrick,
                onFinishEarly = viewModel::finishWrittenGame,
                onExitGame = {
                    viewModel.stopAllTimers()
                    navController.popBackStack()
                },
                onNavigateToResult = {
                    if (navController.currentDestination?.route == ROUTE_WRITTEN_GAME) {
                        navController.navigate(ROUTE_RESULTS) {
                            popUpTo(ROUTE_WRITTEN_GAME) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
            )
        }

        composable(ROUTE_BALLOON_GAME) {
            BalloonGameScreen(
                state = balloonState,
                arabicNumeralsEnabled = homeState.arabicNumeralsEnabled,
                onVoiceAnswer = { spoken -> viewModel.submitBalloonAnswer(spoken, usedVoice = true) },
                onUpdateBalloonCount = viewModel::updateBalloonMaxCount,
                onFinishEarly = viewModel::finishBalloonGame,
                onExit = {
                    viewModel.stopAllTimers()
                    navController.popBackStack()
                },
                onNavigateToResult = {
                    if (navController.currentDestination?.route == ROUTE_BALLOON_GAME) {
                        navController.navigate(ROUTE_RESULTS) {
                            popUpTo(ROUTE_BALLOON_GAME) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
            )
        }

        composable(ROUTE_ORAL_GAME) {
            OralChallengeScreen(
                state = oralState,
                userMode = homeState.userMode,
                arabicNumeralsEnabled = homeState.arabicNumeralsEnabled,
                onSwitchUserMode = viewModel::updateUserMode,
                onSelectStartTable = viewModel::prepareOralChallenge,
                onStartOral = viewModel::startOralChallenge,
                onTeacherMarkWrong = viewModel::markOralFactWrong,
                onVoiceAnswer = viewModel::recordOralVoiceAnswer,
                onFinishEarly = viewModel::finishOralChallenge,
                onExit = {
                    viewModel.stopAllTimers()
                    navController.popBackStack()
                },
                onNavigateToResult = {
                    if (navController.currentDestination?.route == ROUTE_ORAL_GAME) {
                        navController.navigate(ROUTE_RESULTS) {
                            popUpTo(ROUTE_ORAL_GAME) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
            )
        }

        composable(ROUTE_ANALYTICS) {
            AnalyticsAndTricksScreen(
                state = homeState,
                onTrainTable = { table ->
                    onStartWrittenMode(GameMode.ADAPTIVE_TRAINING, table)
                },
                onBack = {
                    navController.popBackStack()
                },
            )
        }

        composable(ROUTE_RESULTS) {
            ResultsScreen(
                latestResult = latestResult,
                newlyUnlockedBadges = newlyUnlockedBadges,
                readinessReport = homeState.readinessReport,
                history = homeState.sessionResults,
                passThresholdPercent = homeState.passThresholdPercent,
                onSelectHistoryItem = viewModel::selectHistoryResult,
                onTrainDelayedPatterns = {
                    viewModel.startWrittenGame(
                        mode = GameMode.ADAPTIVE_TRAINING,
                        focusTable = homeState.weakestTable?.table,
                    )
                    navController.navigate(ROUTE_WRITTEN_GAME) {
                        popUpTo(ROUTE_RESULTS) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onRetryMode = { mode ->
                    when (mode) {
                        GameMode.ORAL_CHALLENGE -> {
                            viewModel.prepareOralChallenge(oralState.startTable)
                            navController.navigate(ROUTE_ORAL_GAME) {
                                popUpTo(ROUTE_RESULTS) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                        GameMode.BALLOON_POP -> {
                            viewModel.startBalloonGame()
                            navController.navigate(ROUTE_BALLOON_GAME) {
                                popUpTo(ROUTE_RESULTS) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                        else -> {
                            viewModel.startWrittenGame(mode = mode, focusTable = null)
                            navController.navigate(ROUTE_WRITTEN_GAME) {
                                popUpTo(ROUTE_RESULTS) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                },
                onBackHome = {
                    if (!navController.popBackStack()) {
                        onNavigateToTab(ROUTE_PATHWAYS)
                    }
                },
            )
        }

        composable(ROUTE_SETTINGS) {
            SettingsScreen(
                state = homeState,
                onUpdateUserMode = viewModel::updateUserMode,
                onUpdatePassThreshold = viewModel::updatePassThreshold,
                onUpdateDelayThresholdMs = viewModel::updateDelayThresholdMs,
                onUpdateHandwritingMarginMs = viewModel::updateHandwritingMarginMs,
                onUpdateAutoSubmit = viewModel::updateAutoSubmitEnabled,
                onUpdateArabicNumerals = viewModel::updateArabicNumeralsEnabled,
                onUpdateContinuousVoice = viewModel::updateContinuousVoiceEnabled,
                onUpdateExcludeTableOne = viewModel::updateExcludeTableOneInTraining,
                onUpdateTenPerPage = viewModel::updateTenPerPageEnabled,
                onUpdateBalloonMaxCount = viewModel::updateBalloonMaxCount,
                onUpdateStageConfig = viewModel::updateStageConfig,
                onBack = {
                    navController.popBackStack()
                },
            )
        }
    }
}
