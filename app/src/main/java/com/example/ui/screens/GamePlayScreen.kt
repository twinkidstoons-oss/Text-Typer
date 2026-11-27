package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.prefs.KeyboardInputMode
import com.example.domain.engine.TypingMetricsCalculator
import com.example.domain.model.Difficulty
import com.example.domain.model.GameType
import com.example.domain.model.GameWordBank
import com.example.ui.components.TypingPromptDisplay
import com.example.ui.components.handleHardwareKeyEvent
import com.example.ui.components.nextKeyboardInputMode
import com.example.ui.components.rememberIsHardwareKeyboardConnected
import com.example.ui.components.rememberKeyFeedbackDispatcher
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldCorrect
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.VioletSecondary
import com.example.ui.viewmodel.TypingMasterUiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

private data class FallingWord(
    val id: Int,
    val word: String,
    val xFraction: Float,
    val yFraction: Float
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamePlayScreen(
    gameType: GameType,
    difficulty: Difficulty,
    state: TypingMasterUiState,
    onSaveGameScore: (gameType: String, difficulty: String, score: Int, wpm: Int, accuracy: Int, elapsedSeconds: Int, charsTyped: Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    var sessionSeed by remember { mutableIntStateOf(0) }
    val hwConnected = rememberIsHardwareKeyboardConnected()
    var activeInputMode by remember(state.settings.defaultKeyboard, hwConnected) {
        mutableStateOf(
            if (hwConnected && state.settings.autoDetectExternalKeyboard) KeyboardInputMode.EXTERNAL
            else state.settings.defaultKeyboard
        )
    }
    var showExternalGuide by remember(state.settings.showExternalKeyGuide) {
        mutableStateOf(state.settings.showExternalKeyGuide)
    }
    var lastPressedChar by remember { mutableStateOf<Char?>(null) }
    var lastPressedCorrect by remember { mutableStateOf<Boolean?>(null) }
    val playFeedback = rememberKeyFeedbackDispatcher(
        soundEnabled = state.settings.soundEnabled,
        vibrationEnabled = state.settings.vibrationEnabled
    )

    val wordPool = remember(difficulty) { GameWordBank.wordsFor(difficulty) }
    val racePassage = remember(difficulty) {
        GameWordBank.racePassages[difficulty] ?: GameWordBank.racePassages.getValue(Difficulty.BEGINNER)
    }
    val memoryPool = remember(difficulty) {
        GameWordBank.memoryPhrases[difficulty] ?: GameWordBank.memoryPhrases.getValue(Difficulty.BEGINNER)
    }

    // Shared game telemetry
    var score by remember(sessionSeed) { mutableIntStateOf(0) }
    var combo by remember(sessionSeed) { mutableIntStateOf(0) }
    var timeLeftSec by remember(sessionSeed, gameType) {
        mutableIntStateOf(if (gameType == GameType.SPEED_RACE) 90 else 60)
    }
    var elapsedSec by remember(sessionSeed) { mutableIntStateOf(0) }
    var lives by remember(sessionSeed) { mutableIntStateOf(3) }
    var correctChars by remember(sessionSeed) { mutableIntStateOf(0) }
    var totalTypedChars by remember(sessionSeed) { mutableIntStateOf(0) }
    var isGameOver by remember(sessionSeed) { mutableStateOf(false) }
    var savedOnce by remember(sessionSeed) { mutableStateOf(false) }
    var resultHeadline by remember(sessionSeed) { mutableStateOf("Game Complete!") }

    // Mode-specific states
    var currentInput by remember(sessionSeed) { mutableStateOf("") }
    var huntBoardWords by remember(sessionSeed) { mutableStateOf(wordPool.shuffled().take(8)) }
    var huntTargetIdx by remember(sessionSeed) { mutableIntStateOf(0) }

    var activeWord by remember(sessionSeed) { mutableStateOf(wordPool.random()) }
    var scrambledTiles by remember(sessionSeed) {
        mutableStateOf(activeWord.toList().shuffled().joinToString(" "))
    }

    var botProgress by remember(sessionSeed) { mutableFloatStateOf(0f) }

    var memoryPhrase by remember(sessionSeed) { mutableStateOf(memoryPool.random()) }
    var memoryRevealed by remember(sessionSeed) { mutableStateOf(true) }
    var memoryRound by remember(sessionSeed) { mutableIntStateOf(1) }

    val fallingWords = remember(sessionSeed) { mutableStateListOf<FallingWord>() }
    var nextFallingId by remember(sessionSeed) { mutableIntStateOf(1) }

    fun finishGame(headline: String = "Time's Up!") {
        if (isGameOver) return
        resultHeadline = headline
        isGameOver = true
        if (!savedOnce) {
            savedOnce = true
            val accuracy = TypingMetricsCalculator.calculateAccuracy(correctChars, totalTypedChars)
            val wpm = TypingMetricsCalculator.calculateWpm(
                correctChars,
                (elapsedSec.coerceAtLeast(1) * 1000L)
            )
            onSaveGameScore(
                gameType.id,
                difficulty.label,
                score,
                wpm,
                accuracy,
                elapsedSec.coerceAtLeast(1),
                totalTypedChars
            )
        }
    }

    // Main 1-second timer loop
    LaunchedEffect(sessionSeed, isGameOver) {
        while (!isGameOver) {
            delay(1000L)
            elapsedSec++
            timeLeftSec = (timeLeftSec - 1).coerceAtLeast(0)
            if (gameType == GameType.SPEED_RACE) {
                val botRate = when (difficulty) {
                    Difficulty.BEGINNER -> 0.018f
                    Difficulty.INTERMEDIATE -> 0.024f
                    Difficulty.ADVANCED -> 0.030f
                }
                botProgress = (botProgress + botRate).coerceAtMost(1f)
                if (botProgress >= 1f) {
                    finishGame("Rival Bot Reached the Finish!")
                }
            }
            if (timeLeftSec <= 0) {
                finishGame("Time's Up!")
            }
        }
    }

    // Memory Type flash reveal loop
    LaunchedEffect(memoryPhrase, sessionSeed, isGameOver) {
        if (gameType == GameType.MEMORY_TYPE && !isGameOver) {
            memoryRevealed = true
            delay(2500L)
            memoryRevealed = false
        }
    }

    // Typing Arcade falling loop
    LaunchedEffect(sessionSeed, isGameOver) {
        if (gameType == GameType.TYPING_ARCADE) {
            var tickCount = 0
            while (!isGameOver) {
                if (fallingWords.isEmpty() || (tickCount % 28 == 0 && fallingWords.size < 4)) {
                    val word = wordPool.random()
                    fallingWords.add(
                        FallingWord(
                            id = nextFallingId++,
                            word = word,
                            xFraction = 0.08f + Random.nextFloat() * 0.62f,
                            yFraction = 0.02f
                        )
                    )
                }
                delay(110L)
                tickCount++
                val stepY = when (difficulty) {
                    Difficulty.BEGINNER -> 0.011f
                    Difficulty.INTERMEDIATE -> 0.015f
                    Difficulty.ADVANCED -> 0.020f
                }
                var breached = false
                for (i in fallingWords.indices) {
                    val updated = fallingWords[i].copy(yFraction = fallingWords[i].yFraction + stepY)
                    fallingWords[i] = updated
                    if (updated.yFraction >= 0.88f) {
                        breached = true
                    }
                }
                if (breached) {
                    fallingWords.removeAll { it.yFraction >= 0.88f }
                    lives--
                    combo = 0
                    playFeedback(true)
                    if (lives <= 0) {
                        finishGame("Shield Breached!")
                    }
                }
            }
        }
    }

    fun nextExpectedKeyHint(): Char? {
        return when (gameType) {
            GameType.WORD_HUNT -> {
                val target = huntBoardWords.getOrNull(huntTargetIdx) ?: return null
                target.getOrNull(currentInput.length)
            }
            GameType.SPEED_RACE -> racePassage.getOrNull(currentInput.length)
            GameType.CORRECT_TYPE, GameType.WORD_BUILDER -> activeWord.getOrNull(currentInput.length)
            GameType.MEMORY_TYPE -> if (memoryRevealed) memoryPhrase.getOrNull(currentInput.length) else null
            GameType.TYPING_ARCADE -> {
                val match = fallingWords.firstOrNull { it.word.startsWith(currentInput) }
                    ?: fallingWords.maxByOrNull { it.yFraction }
                match?.word?.getOrNull(currentInput.length)
            }
        }
    }

    fun onCharTyped(ch: Char) {
        if (isGameOver) return
        totalTypedChars++

        when (gameType) {
            GameType.WORD_HUNT -> {
                val target = huntBoardWords.getOrNull(huntTargetIdx) ?: return
                val expected = target.getOrNull(currentInput.length)
                if (ch == expected) {
                    correctChars++
                    playFeedback(false)
                    currentInput += ch
                    if (currentInput == target) {
                        combo++
                        score += target.length * 15 * combo.coerceAtMost(5)
                        currentInput = ""
                        val mutable = huntBoardWords.toMutableList()
                        mutable[huntTargetIdx] = wordPool.random()
                        huntBoardWords = mutable
                        huntTargetIdx = (huntTargetIdx + 1) % mutable.size
                    }
                } else {
                    combo = 0
                    playFeedback(true)
                }
            }

            GameType.SPEED_RACE -> {
                val expected = racePassage.getOrNull(currentInput.length) ?: return
                val isCorrect = ch == expected
                if (isCorrect) {
                    correctChars++
                    score += 5
                }
                playFeedback(!isCorrect)
                currentInput += ch
                if (currentInput.length >= racePassage.length) {
                    val bonus = if (botProgress < 1f) 300 + timeLeftSec * 5 else 100
                    score += bonus
                    finishGame(if (botProgress < 1f) "You Won the Race!" else "Finish Line Crossed!")
                }
            }

            GameType.CORRECT_TYPE -> {
                val expected = activeWord.getOrNull(currentInput.length) ?: return
                if (ch == expected) {
                    correctChars++
                    playFeedback(false)
                    currentInput += ch
                    if (currentInput == activeWord) {
                        combo++
                        score += activeWord.length * 20 + combo * 10
                        currentInput = ""
                        activeWord = wordPool.random()
                    }
                } else {
                    combo = 0
                    lives--
                    playFeedback(true)
                    if (lives <= 0) {
                        finishGame("Out of Hearts!")
                    }
                }
            }

            GameType.WORD_BUILDER -> {
                val expected = activeWord.getOrNull(currentInput.length) ?: return
                if (ch == expected) {
                    correctChars++
                    playFeedback(false)
                    currentInput += ch
                    if (currentInput == activeWord) {
                        combo++
                        score += activeWord.length * 25 + combo * 15
                        currentInput = ""
                        activeWord = wordPool.random()
                        var scrambled = activeWord.toList().shuffled().joinToString(" ")
                        if (scrambled.replace(" ", "") == activeWord && activeWord.length > 2) {
                            scrambled = activeWord.reversed().toList().joinToString(" ")
                        }
                        scrambledTiles = scrambled
                    }
                } else {
                    combo = 0
                    playFeedback(true)
                }
            }

            GameType.MEMORY_TYPE -> {
                if (memoryRevealed) return // Wait for flash to hide, or allow typing immediately? Allowing typing anytime feels snappy!
                val expected = memoryPhrase.getOrNull(currentInput.length) ?: return
                if (ch == expected) {
                    correctChars++
                    playFeedback(false)
                    currentInput += ch
                    if (currentInput == memoryPhrase) {
                        combo++
                        score += memoryPhrase.length * 20 + memoryRound * 30
                        memoryRound++
                        currentInput = ""
                        memoryPhrase = memoryPool.random()
                    }
                } else {
                    combo = 0
                    lives--
                    playFeedback(true)
                    if (lives <= 0) {
                        finishGame("Memory Run Ended!")
                    }
                }
            }

            GameType.TYPING_ARCADE -> {
                val candidate = currentInput + ch
                val matched = fallingWords.filter { it.word.startsWith(candidate) }
                if (matched.isNotEmpty()) {
                    correctChars++
                    playFeedback(false)
                    val completed = matched.firstOrNull { it.word == candidate }
                    if (completed != null) {
                        fallingWords.removeAll { it.id == completed.id }
                        combo++
                        score += completed.word.length * 20 * combo.coerceAtMost(4)
                        currentInput = ""
                    } else {
                        currentInput = candidate
                    }
                } else {
                    combo = 0
                    currentInput = ""
                    playFeedback(true)
                }
            }
        }
    }

    fun onBackspace() {
        if (isGameOver) return
        if (currentInput.isNotEmpty()) {
            currentInput = currentInput.dropLast(1)
        }
    }

    val liveAccuracy = TypingMetricsCalculator.calculateAccuracy(correctChars, totalTypedChars)
    val liveWpm = TypingMetricsCalculator.calculateWpm(correctChars, (elapsedSec.coerceAtLeast(1) * 1000L))

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent {
                handleHardwareKeyEvent(
                    event = it,
                    onCharTyped = { ch ->
                        lastPressedChar = ch
                        lastPressedCorrect = ch == nextExpectedKeyHint()
                        onCharTyped(ch)
                    },
                    onBackspace = ::onBackspace,
                    onEnter = { onCharTyped(' ') },
                    onQuickRestart = { sessionSeed++ },
                    onHardwareKeyDetected = {
                        if (state.settings.autoDetectExternalKeyboard) {
                            activeInputMode = KeyboardInputMode.EXTERNAL
                        }
                    }
                )
            },
        contentAlignment = Alignment.TopCenter
    ) {
        val isLandscape = maxWidth > maxHeight && maxHeight < 560.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isLandscape) 1080.dp else 760.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = if (isLandscape) 2.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onExit, modifier = Modifier.testTag("game_exit_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit game")
                    }
                    Column {
                        Text(gameType.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${difficulty.label} · ${gameType.howToPlay.take(44)}...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = { activeInputMode = nextKeyboardInputMode(activeInputMode) }
                    ) {
                        Icon(
                            imageVector = when (activeInputMode) {
                                KeyboardInputMode.VIRTUAL -> Icons.Filled.TouchApp
                                KeyboardInputMode.NATIVE -> Icons.Filled.Keyboard
                                KeyboardInputMode.EXTERNAL -> Icons.Filled.Usb
                            },
                            contentDescription = "Switch keyboard"
                        )
                    }
                    IconButton(onClick = { sessionSeed++ }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Restart game")
                    }
                }
            }

            // HUD Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PracticeStatPill("Score", "$score", Modifier.weight(1f))
                PracticeStatPill("Time", "${timeLeftSec}s", Modifier.weight(1f))
                PracticeStatPill("Combo", "x${combo.coerceAtLeast(1)}", Modifier.weight(1f))
                if (gameType == GameType.CORRECT_TYPE || gameType == GameType.MEMORY_TYPE || gameType == GameType.TYPING_ARCADE) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(3) { idx ->
                                    Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = if (idx < lives) CoralError else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text("Lives", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                } else {
                    PracticeStatPill("WPM", "$liveWpm", Modifier.weight(1f))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Game Arena Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                when (gameType) {
                    GameType.WORD_HUNT -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val target = huntBoardWords.getOrNull(huntTargetIdx) ?: ""
                            TypingPromptDisplay(
                                targetText = target,
                                typedText = currentInput,
                                minHeightDp = 70,
                                maxHeightDp = 90
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                huntBoardWords.forEachIndexed { idx, w ->
                                    val isTarget = idx == huntTargetIdx
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isTarget) IndigoPrimary else MaterialTheme.colorScheme.surfaceVariant,
                                        border = if (isTarget) BorderStroke(1.5.dp, CyanAccent) else null
                                    ) {
                                        Text(
                                            text = w,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = if (isTarget) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isTarget) Color.White else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    GameType.SPEED_RACE -> {
                        val playerProgress = (currentInput.length.toFloat() / racePassage.length.coerceAtLeast(1).toFloat())
                            .coerceIn(0f, 1f)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RaceTrackLane("You", playerProgress, IndigoPrimary)
                            RaceTrackLane("Turbo Bot", botProgress, VioletSecondary)
                            TypingPromptDisplay(
                                targetText = racePassage,
                                typedText = currentInput,
                                minHeightDp = 105,
                                maxHeightDp = 155
                            )
                        }
                    }

                    GameType.CORRECT_TYPE -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Zero-error streak! Don't lose a heart.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TypingPromptDisplay(
                                targetText = activeWord,
                                typedText = currentInput,
                                minHeightDp = 88,
                                maxHeightDp = 110
                            )
                        }
                    }

                    GameType.WORD_BUILDER -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = AmberStreak.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, AmberStreak.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("SCRAMBLED TILES", style = MaterialTheme.typography.labelSmall, color = AmberStreak)
                                    Text(
                                        text = scrambledTiles.uppercase(),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            TypingPromptDisplay(
                                targetText = activeWord,
                                typedText = currentInput,
                                minHeightDp = 76,
                                maxHeightDp = 100
                            )
                        }
                    }

                    GameType.MEMORY_TYPE -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (memoryRevealed) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (memoryRevealed) "Round $memoryRound · Memorize!" else "Round $memoryRound · Type from memory!",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }

                            val maskedTarget = if (memoryRevealed) {
                                memoryPhrase
                            } else {
                                memoryPhrase.mapIndexed { idx, c ->
                                    when {
                                        idx < currentInput.length -> c
                                        c == ' ' -> ' '
                                        else -> '•'
                                    }
                                }.joinToString("")
                            }

                            TypingPromptDisplay(
                                targetText = maskedTarget,
                                typedText = currentInput,
                                minHeightDp = 96,
                                maxHeightDp = 130
                            )
                        }
                    }

                    GameType.TYPING_ARCADE -> {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                        ) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                            ) {
                                val arenaW = maxWidth
                                val arenaH = maxHeight
                                fallingWords.forEach { fw ->
                                    val isMatching = currentInput.isNotEmpty() && fw.word.startsWith(currentInput)
                                    Surface(
                                        modifier = Modifier.offset {
                                            IntOffset(
                                                x = (arenaW.toPx() * fw.xFraction).roundToInt(),
                                                y = (arenaH.toPx() * fw.yFraction).roundToInt()
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isMatching) IndigoPrimary else MaterialTheme.colorScheme.primaryContainer,
                                        shadowElevation = 3.dp
                                    ) {
                                        Text(
                                            text = fw.word,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isMatching) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                // Active typed buffer pill + bottom shield line
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(CyanAccent.copy(alpha = 0.65f))
                                )

                                if (currentInput.isNotEmpty()) {
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 14.dp),
                                        shape = RoundedCornerShape(50),
                                        color = IndigoPrimary
                                    ) {
                                        Text(
                                            text = currentInput,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isLandscape) 4.dp else 6.dp))

            PracticeKeyboardArea(
                mode = activeInputMode,
                nextExpectedChar = nextExpectedKeyHint(),
                lastPressedChar = lastPressedChar,
                lastPressedCorrect = lastPressedCorrect,
                isHardwareConnected = hwConnected,
                showExternalGuide = showExternalGuide,
                onToggleExternalGuide = { showExternalGuide = !showExternalGuide },
                state = state,
                isCompactHeight = isLandscape,
                onCharTyped = { ch ->
                    lastPressedChar = ch
                    lastPressedCorrect = ch == nextExpectedKeyHint()
                    onCharTyped(ch)
                },
                onBackspace = ::onBackspace
            )
        }
    }

    if (isGameOver) {
        AlertDialog(
            onDismissRequest = {},
            icon = {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = AmberStreak,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = { Text(resultHeadline) },
            text = {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text("Final Score: $score pts", fontWeight = FontWeight.Bold)
                        Text("Speed: $liveWpm WPM")
                        Text("Accuracy: $liveAccuracy%")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { sessionSeed++ }) { Text("Play Again") }
            },
            dismissButton = {
                TextButton(onClick = onExit) { Text("All Games") }
            }
        )
    }
}

@Composable
private fun RaceTrackLane(
    label: String,
    progress: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
            Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round
        )
    }
}
