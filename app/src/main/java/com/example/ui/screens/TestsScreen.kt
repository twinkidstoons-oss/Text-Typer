package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.prefs.KeyboardInputMode
import com.example.domain.engine.TypingMetricsCalculator
import com.example.domain.model.Difficulty
import com.example.domain.model.TestDurationPreset
import com.example.domain.model.TestPassages
import com.example.ui.components.TypingPromptDisplay
import com.example.ui.components.handleHardwareKeyEvent
import com.example.ui.components.nextKeyboardInputMode
import com.example.ui.components.rememberIsHardwareKeyboardConnected
import com.example.ui.components.rememberKeyFeedbackDispatcher
import com.example.ui.theme.EmeraldCorrect
import com.example.ui.viewmodel.TypingMasterUiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TestsSetupScreen(
    state: TypingMasterUiState,
    onStartTest: (durationSeconds: Int, difficulty: Difficulty) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPreset by remember { mutableStateOf(TestDurationPreset.ONE_MIN) }
    var customMinutes by remember { mutableIntStateOf(2) }
    var selectedDifficulty by remember { mutableStateOf(Difficulty.BEGINNER) }

    val resolvedSeconds = if (selectedPreset == TestDurationPreset.CUSTOM) {
        customMinutes * 60
    } else {
        selectedPreset.seconds
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Timed Typing Tests",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Measure your real-world WPM and accuracy across structured durations and skill levels.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Duration Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Test Duration", style = MaterialTheme.typography.titleMedium)
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TestDurationPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = selectedPreset == preset,
                                    onClick = { selectedPreset = preset },
                                    label = { Text(preset.label) },
                                    modifier = Modifier.testTag("duration_${preset.name.lowercase()}")
                                )
                            }
                        }

                        if (selectedPreset == TestDurationPreset.CUSTOM) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Custom Length: $customMinutes minute${if (customMinutes == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Slider(
                                    value = customMinutes.toFloat(),
                                    onValueChange = { customMinutes = it.roundToInt().coerceIn(1, 20) },
                                    valueRange = 1f..20f,
                                    steps = 18
                                )
                            }
                        }
                    }
                }
            }

            // Difficulty Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Difficulty Level", style = MaterialTheme.typography.titleMedium)
                        Difficulty.entries.forEach { diff ->
                            val selected = selectedDifficulty == diff
                            Surface(
                                onClick = { selectedDifficulty = diff },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("difficulty_${diff.name.lowercase()}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = diff.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = diff.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { onStartTest(resolvedSeconds, selectedDifficulty) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("start_test_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Start ${resolvedSeconds / 60}m ${selectedDifficulty.label} Test",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Recent Results Preview
            if (state.testHistory.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent Test Runs",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(state.testHistory.take(4), key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${item.durationSeconds / 60}m · ${item.difficulty}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${item.correctChars} correct · ${item.incorrectChars} errors",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${item.wpm} WPM",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${item.accuracy}% acc",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldCorrect
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
fun ActiveTimedTestScreen(
    durationSeconds: Int,
    difficulty: Difficulty,
    state: TypingMasterUiState,
    onSaveTestResult: (durationSeconds: Int, difficulty: String, wpm: Int, netWpm: Int, accuracy: Int, correctChars: Int, incorrectChars: Int, actualElapsedSeconds: Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    var sessionSeed by remember { mutableIntStateOf(0) }
    val targetText = remember(difficulty, durationSeconds, sessionSeed) {
        val neededChars = (durationSeconds * 5).coerceIn(450, 3500)
        TestPassages.buildPassage(difficulty, neededChars)
    }

    var typedText by remember(sessionSeed) { mutableStateOf("") }
    var correctKeystrokes by remember(sessionSeed) { mutableIntStateOf(0) }
    var incorrectKeystrokes by remember(sessionSeed) { mutableIntStateOf(0) }
    var started by remember(sessionSeed) { mutableStateOf(false) }
    var remainingSeconds by remember(durationSeconds, sessionSeed) { mutableIntStateOf(durationSeconds) }
    var isPaused by remember(sessionSeed) { mutableStateOf(false) }
    var isFinished by remember(sessionSeed) { mutableStateOf(false) }
    var savedOnce by remember(sessionSeed) { mutableStateOf(false) }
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
    var activeElapsedMs by remember(sessionSeed) { mutableLongStateOf(0L) }

    val playFeedback = rememberKeyFeedbackDispatcher(
        soundEnabled = state.settings.soundEnabled,
        vibrationEnabled = state.settings.vibrationEnabled
    )

    fun finishTest() {
        if (isFinished) return
        isFinished = true
        if (!savedOnce) {
            savedOnce = true
            val currentCorrect = typedText.indices.count { i ->
                i < targetText.length && typedText[i] == targetText[i]
            }
            val uncorrected = (typedText.length - currentCorrect).coerceAtLeast(0)
            val finalElapsedMs = activeElapsedMs.coerceAtLeast(1000L)
            val snap = TypingMetricsCalculator.snapshot(
                correctChars = currentCorrect,
                incorrectKeystrokes = incorrectKeystrokes,
                uncorrectedErrors = uncorrected,
                elapsedMs = finalElapsedMs
            )
            onSaveTestResult(
                durationSeconds,
                difficulty.label,
                snap.wpm,
                snap.netWpm,
                snap.accuracyPercent,
                currentCorrect,
                incorrectKeystrokes,
                (durationSeconds - remainingSeconds).coerceAtLeast(1)
            )
        }
    }

    LaunchedEffect(started, isPaused, isFinished, sessionSeed) {
        while (started && !isPaused && !isFinished) {
            delay(1000L)
            activeElapsedMs += 1000L
            remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
            if (remainingSeconds <= 0) {
                finishTest()
            }
        }
    }

    val currentCorrect = typedText.indices.count { i ->
        i < targetText.length && typedText[i] == targetText[i]
    }
    val uncorrected = (typedText.length - currentCorrect).coerceAtLeast(0)
    val snapshot = TypingMetricsCalculator.snapshot(
        correctChars = currentCorrect,
        incorrectKeystrokes = incorrectKeystrokes,
        uncorrectedErrors = uncorrected,
        elapsedMs = activeElapsedMs
    )

    fun handleChar(ch: Char) {
        if (isPaused || isFinished) return
        if (!started) started = true
        if (typedText.length >= targetText.length) return
        val expected = targetText[typedText.length]
        val isCorrect = ch == expected
        if (isCorrect) correctKeystrokes++ else incorrectKeystrokes++
        lastPressedChar = ch
        lastPressedCorrect = isCorrect
        playFeedback(!isCorrect)
        typedText += ch
        if (typedText.length >= targetText.length) {
            finishTest()
        }
    }

    fun handleBackspace() {
        if (isPaused || isFinished) return
        if (typedText.isNotEmpty()) {
            typedText = typedText.dropLast(1)
        }
    }

    val minPart = remainingSeconds / 60
    val secPart = remainingSeconds % 60
    val timeText = String.format("%d:%02d", minPart, secPart)
    val timeProgress = (durationSeconds - remainingSeconds).toFloat() / durationSeconds.coerceAtLeast(1).toFloat()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent {
                handleHardwareKeyEvent(
                    event = it,
                    onCharTyped = ::handleChar,
                    onBackspace = ::handleBackspace,
                    onEnter = { handleChar(' ') },
                    onEscape = { if (started && !isFinished) isPaused = !isPaused },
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = if (isLandscape) 2.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onExit, modifier = Modifier.testTag("test_exit_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit test")
                    }
                    Column {
                        Text(
                            text = "${durationSeconds / 60}m ${difficulty.label} Test",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (started) "Timer running" else "Start typing to begin timer",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            contentDescription = "Toggle keyboard mode"
                        )
                    }
                    IconButton(
                        onClick = { if (started && !isFinished) isPaused = !isPaused },
                        modifier = Modifier.testTag("test_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (isPaused) "Resume" else "Pause"
                        )
                    }
                    IconButton(
                        onClick = { sessionSeed++ },
                        modifier = Modifier.testTag("test_restart_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Restart test")
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PracticeStatPill("Time", timeText, Modifier.weight(1f))
                    PracticeStatPill("WPM", "${snapshot.wpm}", Modifier.weight(1f))
                    PracticeStatPill("Accuracy", "${snapshot.accuracyPercent}%", Modifier.weight(1f))
                    PracticeStatPill("Errors", "$incorrectKeystrokes", Modifier.weight(1f))
                }
                LinearProgressIndicator(
                    progress = { timeProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    strokeCap = StrokeCap.Round
                )
            }

            Spacer(modifier = Modifier.height(if (isLandscape) 6.dp else 12.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                TypingPromptDisplay(
                    targetText = targetText,
                    typedText = typedText,
                    minHeightDp = if (isLandscape) 86 else 140,
                    maxHeightDp = if (isLandscape) 140 else 240
                )

                if (isPaused) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        shadowElevation = 6.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Test Paused", style = MaterialTheme.typography.titleLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedButton(onClick = { sessionSeed++ }) { Text("Restart") }
                                Button(onClick = { isPaused = false }) { Text("Resume") }
                            }
                        }
                    }
                }
            }

            PracticeKeyboardArea(
                mode = activeInputMode,
                nextExpectedChar = targetText.getOrNull(typedText.length),
                lastPressedChar = lastPressedChar,
                lastPressedCorrect = lastPressedCorrect,
                isHardwareConnected = hwConnected,
                showExternalGuide = showExternalGuide,
                onToggleExternalGuide = { showExternalGuide = !showExternalGuide },
                state = state,
                isCompactHeight = isLandscape,
                onCharTyped = ::handleChar,
                onBackspace = ::handleBackspace
            )
        }
    }

    if (isFinished) {
        AlertDialog(
            onDismissRequest = {},
            icon = {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = { Text("Timed Test Complete!") },
            text = {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Gross Speed: ${snapshot.wpm} WPM", fontWeight = FontWeight.Bold)
                        Text("Net Speed: ${snapshot.netWpm} WPM")
                        Text("Accuracy: ${snapshot.accuracyPercent}%")
                        Text("Correct: $currentCorrect chars · Errors: $incorrectKeystrokes")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { sessionSeed++ }) {
                    Text("Run Again")
                }
            },
            dismissButton = {
                TextButton(onClick = onExit) {
                    Text("Back to Tests")
                }
            }
        )
    }
}
