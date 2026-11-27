package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.db.TypingDatabase
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.repository.TypingRepository
import com.example.domain.model.Difficulty
import com.example.domain.model.GameType
import com.example.ui.screens.ActiveTimedTestScreen
import com.example.ui.screens.ChapterPracticeScreen
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LessonChaptersScreen
import com.example.ui.screens.LessonsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TestsSetupScreen
import com.example.ui.theme.TypingMasterTheme
import com.example.ui.viewmodel.TypingMasterViewModel

object Routes {
    const val HOME = "home"
    const val LESSONS = "lessons"
    const val LESSON_CHAPTERS = "lesson/{lessonId}"
    const val CHAPTER_PRACTICE = "practice/{lessonId}/{chapterIndex}"
    const val TESTS = "tests"
    const val TEST_PLAY = "test/{durationSeconds}/{difficulty}"
    const val GAMES = "games"
    const val GAME_PLAY = "game/{gameId}/{difficulty}"
    const val STATS = "stats"
    const val SETTINGS = "settings"

    fun lessonChapters(lessonId: Int) = "lesson/$lessonId"
    fun chapterPractice(lessonId: Int, chapterIndex: Int) = "practice/$lessonId/$chapterIndex"
    fun testPlay(durationSeconds: Int, difficulty: Difficulty) = "test/$durationSeconds/${difficulty.name}"
    fun gamePlay(gameType: GameType, difficulty: Difficulty) = "game/${gameType.id}/${difficulty.name}"
}

private data class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelTabs = listOf(
    TopLevelTab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopLevelTab(Routes.LESSONS, "Lessons", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "nav_lessons"),
    TopLevelTab(Routes.TESTS, "Tests", Icons.Filled.Timer, Icons.Outlined.Timer, "nav_tests"),
    TopLevelTab(Routes.GAMES, "Games", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, "nav_games"),
    TopLevelTab(Routes.STATS, "Stats", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_stats")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = TypingDatabase.getInstance(applicationContext)
        val settingsDataStore = SettingsDataStore(applicationContext)
        val repository = TypingRepository(db.typingDao(), settingsDataStore)

        setContent {
            val viewModel: TypingMasterViewModel = viewModel(
                factory = TypingMasterViewModel.Factory(repository)
            )
            TypingMasterApp(viewModel = viewModel)
        }
    }
}

@Composable
fun TypingMasterApp(viewModel: TypingMasterViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showChrome = currentRoute in setOf(
        Routes.HOME,
        Routes.LESSONS,
        Routes.LESSON_CHAPTERS,
        Routes.TESTS,
        Routes.GAMES,
        Routes.STATS
    )

    val navigateTab: (String) -> Unit = remember(navController) {
        { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    TypingMasterTheme(themeMode = state.settings.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 640.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (showChrome && !useRail) {
                        NavigationBar(
                            modifier = Modifier.navigationBarsPadding(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            topLevelTabs.forEach { tab ->
                                val selected = currentRoute == tab.route ||
                                    (tab.route == Routes.LESSONS && currentRoute == Routes.LESSON_CHAPTERS)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showChrome && useRail) {
                        NavigationRail(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            topLevelTabs.forEach { tab ->
                                val selected = currentRoute == tab.route ||
                                    (tab.route == Routes.LESSONS && currentRoute == Routes.LESSON_CHAPTERS)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME
                        ) {
                            composable(Routes.HOME) {
                                HomeScreen(
                                    state = state,
                                    onContinueLearning = { lessonId, chapterIndex ->
                                        navController.navigate(Routes.chapterPractice(lessonId, chapterIndex))
                                    },
                                    onNavigateLessons = { navigateTab(Routes.LESSONS) },
                                    onNavigateTests = { navigateTab(Routes.TESTS) },
                                    onNavigateGames = { navigateTab(Routes.GAMES) },
                                    onNavigateStats = { navigateTab(Routes.STATS) },
                                    onNavigateSettings = { navController.navigate(Routes.SETTINGS) }
                                )
                            }

                            composable(Routes.LESSONS) {
                                LessonsScreen(
                                    state = state,
                                    onSelectLesson = { lessonId ->
                                        navController.navigate(Routes.lessonChapters(lessonId))
                                    }
                                )
                            }

                            composable(
                                route = Routes.LESSON_CHAPTERS,
                                arguments = listOf(navArgument("lessonId") { type = NavType.IntType })
                            ) { entry ->
                                val lessonId = entry.arguments?.getInt("lessonId") ?: 1
                                LessonChaptersScreen(
                                    lessonId = lessonId,
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onOpenChapter = { lId, chIdx ->
                                        navController.navigate(Routes.chapterPractice(lId, chIdx))
                                    }
                                )
                            }

                            composable(
                                route = Routes.CHAPTER_PRACTICE,
                                arguments = listOf(
                                    navArgument("lessonId") { type = NavType.IntType },
                                    navArgument("chapterIndex") { type = NavType.IntType }
                                )
                            ) { entry ->
                                val lessonId = entry.arguments?.getInt("lessonId") ?: 1
                                val chapterIndex = entry.arguments?.getInt("chapterIndex") ?: 1
                                ChapterPracticeScreen(
                                    lessonId = lessonId,
                                    chapterIndex = chapterIndex,
                                    state = state,
                                    onRecordCompletion = { lId, chIdx, wpm, acc, sec, chars ->
                                        viewModel.recordChapterCompletion(lId, chIdx, wpm, acc, sec, chars)
                                    },
                                    onNavigateNext = { nextLessonId, nextChapterIndex ->
                                        navController.navigate(Routes.chapterPractice(nextLessonId, nextChapterIndex)) {
                                            popUpTo(Routes.CHAPTER_PRACTICE) { inclusive = true }
                                        }
                                    },
                                    onExit = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.TESTS) {
                                TestsSetupScreen(
                                    state = state,
                                    onStartTest = { durationSec, difficulty ->
                                        navController.navigate(Routes.testPlay(durationSec, difficulty))
                                    }
                                )
                            }

                            composable(
                                route = Routes.TEST_PLAY,
                                arguments = listOf(
                                    navArgument("durationSeconds") { type = NavType.IntType },
                                    navArgument("difficulty") { type = NavType.StringType }
                                )
                            ) { entry ->
                                val durationSec = entry.arguments?.getInt("durationSeconds") ?: 60
                                val diffName = entry.arguments?.getString("difficulty") ?: Difficulty.BEGINNER.name
                                val difficulty = runCatching { Difficulty.valueOf(diffName) }.getOrDefault(Difficulty.BEGINNER)
                                ActiveTimedTestScreen(
                                    durationSeconds = durationSec,
                                    difficulty = difficulty,
                                    state = state,
                                    onSaveTestResult = viewModel::recordTestResult,
                                    onExit = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.GAMES) {
                                GamesScreen(
                                    state = state,
                                    onLaunchGame = { gameType, difficulty ->
                                        navController.navigate(Routes.gamePlay(gameType, difficulty))
                                    }
                                )
                            }

                            composable(
                                route = Routes.GAME_PLAY,
                                arguments = listOf(
                                    navArgument("gameId") { type = NavType.StringType },
                                    navArgument("difficulty") { type = NavType.StringType }
                                )
                            ) { entry ->
                                val gameId = entry.arguments?.getString("gameId") ?: GameType.WORD_HUNT.id
                                val diffName = entry.arguments?.getString("difficulty") ?: Difficulty.BEGINNER.name
                                val gameType = GameType.entries.find { it.id == gameId } ?: GameType.WORD_HUNT
                                val difficulty = runCatching { Difficulty.valueOf(diffName) }.getOrDefault(Difficulty.BEGINNER)
                                GamePlayScreen(
                                    gameType = gameType,
                                    difficulty = difficulty,
                                    state = state,
                                    onSaveGameScore = viewModel::recordGameResult,
                                    onExit = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.STATS) {
                                StatsScreen(state = state)
                            }

                            composable(Routes.SETTINGS) {
                                SettingsScreen(
                                    state = state,
                                    statusBanner = statusBanner,
                                    onClearBanner = viewModel::clearStatusBanner,
                                    onSetThemeMode = viewModel::setThemeMode,
                                    onSetKeyboardTheme = viewModel::setKeyboardTheme,
                                    onSetSoundEnabled = viewModel::setSoundEnabled,
                                    onSetVibrationEnabled = viewModel::setVibrationEnabled,
                                    onSetHintsEnabled = viewModel::setHintsEnabled,
                                    onSetLanguageLayout = viewModel::setLanguageLayout,
                                    onSetAccuracyThreshold = viewModel::setAccuracyThreshold,
                                    onSetDailyGoalMinutes = viewModel::setDailyGoalMinutes,
                                    onSetDefaultKeyboard = viewModel::setDefaultKeyboard,
                                    onSetAutoDetectExternalKeyboard = viewModel::setAutoDetectExternalKeyboard,
                                    onSetShowExternalKeyGuide = viewModel::setShowExternalKeyGuide,
                                    onExportJson = viewModel::exportProgressJson,
                                    onImportJson = viewModel::importProgressJson,
                                    onResetProgress = viewModel::resetProgress,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
