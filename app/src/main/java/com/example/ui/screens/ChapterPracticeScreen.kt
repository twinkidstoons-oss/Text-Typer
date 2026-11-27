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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.domain.curriculum.ChapterExerciseGenerator
import com.example.domain.curriculum.CurriculumValidator
import com.example.domain.curriculum.TypingCurriculum
import com.example.domain.engine.TypingMetricsCalculator
import com.example.domain.model.Chapter
import com.example.domain.model.ChapterType
import com.example.domain.model.FingerZone
import com.example.domain.model.Lesson
import com.example.ui.components.ExternalKeyboardStatusBanner
import com.example.ui.components.NativeKeyboardInputBar
import com.example.ui.components.TypingPromptDisplay
import com.example.ui.components.VirtualKeyboard
import com.example.ui.components.handleHardwareKeyEvent
import com.example.ui.components.nextKeyboardInputMode
import com.example.ui.components.rememberIsHardwareKeyboardConnected
import com.example.ui.components.rememberKeyFeedbackDispatcher
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.EmeraldCorrect
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.TypingMasterUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ChapterPracticeScreen(
    lessonId: Int,
    chapterIndex: Int,
    state: TypingMasterUiState,
    onRecordCompletion: suspend (lessonId: Int, chapterIndex: Int, wpm: Int, accuracy: Int, elapsedSeconds: Int, charsTyped: Int) -> Boolean,
    onNavigateNext: (nextLessonId: Int, nextChapterIndex: Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    val lesson = TypingCurriculum.getLesson(lessonId) ?: TypingCurriculum.lessons.first()
    val chapter = TypingCurriculum.getChapter(lesson.id, chapterIndex) ?: lesson.chapters.first()

    if (chapter.type == ChapterType.INTRODUCTION) {
        IntroductionChapterView(
            lesson = lesson,
            chapter = chapter,
            state = state,
            onRecordCompletion = onRecordCompletion,
            onNavigateNext = onNavigateNext,
            onExit = onExit,
            modifier = modifier
        )
    } else {
        DrillChapterView(
            lesson = lesson,
            chapter = chapter,
            state = state,
            onRecordCompletion = onRecordCompletion,
            onNavigateNext = onNavigateNext,
            onExit = onExit,
            modifier = modifier
        )
    }
}

private fun formatCountdown(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return String.format("%d:%02d", safe / 60, safe % 60)
}

@Composable
private fun KeyboardModeIconButton(
    mode: KeyboardInputMode,
    onCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(onClick = onCycle, modifier = modifier) {
        Icon(
            imageVector = when (mode) {
                KeyboardInputMode.VIRTUAL -> Icons.Filled.TouchApp
                KeyboardInputMode.NATIVE -> Icons.Filled.Keyboard
                KeyboardInputMode.EXTERNAL -> Icons.Filled.Usb
            },
            contentDescription = "Switch keyboard mode (${mode.label})"
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IntroductionChapterView(
    lesson: Lesson,
    chapter: Chapter,
    state: TypingMasterUiState,
    onRecordCompletion: suspend (lessonId: Int, chapterIndex: Int, wpm: Int, accuracy: Int, elapsedSeconds: Int, charsTyped: Int) -> Boolean,
    onNavigateNext: (nextLessonId: Int, nextChapterIndex: Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val hwConnected = rememberIsHardwareKeyboardConnected()
    val totalSeconds = ChapterExerciseGenerator.CHAPTER_DURATION_SECONDS

    var warmupTarget by remember(lesson.id, chapter.chapterIndex) {
        mutableStateOf(ChapterExerciseGenerator.generateRandomBatch(chapter, lesson.allowedChars, minLength = 220))
    }
    var typedWarmup by remember(lesson.id, chapter.chapterIndex) { mutableStateOf("") }
    var remainingSeconds by remember(lesson.id, chapter.chapterIndex) { mutableIntStateOf(totalSeconds) }
    var started by remember(lesson.id, chapter.chapterIndex) { mutableStateOf(false) }
    var lastPressedChar by remember { mutableStateOf<Char?>(null) }
    var lastPressedCorrect by remember { mutableStateOf<Boolean?>(null) }
    var activeInputMode by remember(state.settings.defaultKeyboard, hwConnected) {
        mutableStateOf(
            if (hwConnected && state.settings.autoDetectExternalKeyboard) KeyboardInputMode.EXTERNAL
            else state.settings.defaultKeyboard
        )
    }
    var showExternalGuide by remember(state.settings.showExternalKeyGuide) {
        mutableStateOf(state.settings.showExternalKeyGuide)
    }

    val playFeedback = rememberKeyFeedbackDispatcher(
        soundEnabled = state.settings.soundEnabled,
        vibrationEnabled = state.settings.vibrationEnabled
    )

    LaunchedEffect(started, lesson.id, chapter.chapterIndex) {
        while (started && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
        }
    }

    val nextChar = warmupTarget.getOrNull(typedWarmup.length)

    fun handleChar(ch: Char) {
        if (remainingSeconds <= 0) return
        if (!started) started = true
        if (typedWarmup.length >= warmupTarget.length - 70) {
            warmupTarget = warmupTarget + " " + ChapterExerciseGenerator.generateRandomBatch(
                chapter = chapter,
                allowedChars = lesson.allowedChars,
                minLength = 180
            )
        }
        val expected = warmupTarget.getOrNull(typedWarmup.length) ?: return
        val isCorrect = ch == expected
        lastPressedChar = ch
        lastPressedCorrect = isCorrect
        playFeedback(!isCorrect)
        typedWarmup += ch
    }

    fun handleBackspace() {
        if (typedWarmup.isNotEmpty()) {
            typedWarmup = typedWarmup.dropLast(1)
        }
    }

    fun completeIntro() {
        val elapsed = (totalSeconds - remainingSeconds).coerceAtLeast(10)
        scope.launch {
            onRecordCompletion(
                lesson.id,
                chapter.chapterIndex,
                chapter.targetWpm,
                100,
                elapsed,
                typedWarmup.length
            )
            withContext(Dispatchers.Main) {
                onNavigateNext(lesson.id, 2)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent {
                handleHardwareKeyEvent(
                    event = it,
                    onCharTyped = ::handleChar,
                    onBackspace = ::handleBackspace,
                    onEnter = { handleChar(' ') },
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
        val containerMaxW = if (isLandscape) 1080.dp else 760.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = containerMaxW)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onExit, modifier = Modifier.testTag("intro_exit_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit introduction")
                    }
                    Column {
                        Text(
                            text = "Lesson ${lesson.order} · Ch 1: Introduction",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Warmup Timer: ${formatCountdown(remainingSeconds)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                KeyboardModeIconButton(
                    mode = activeInputMode,
                    onCycle = { activeInputMode = nextKeyboardInputMode(activeInputMode) },
                    modifier = Modifier.testTag("intro_keyboard_toggle")
                )
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IntroGuideCards(chapter = chapter)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TypingPromptDisplay(
                            targetText = warmupTarget,
                            typedText = typedWarmup,
                            minHeightDp = 64,
                            maxHeightDp = 88
                        )
                        Button(
                            onClick = ::completeIntro,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("complete_intro_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Complete Intro & Start Chapter 2", style = MaterialTheme.typography.labelLarge)
                        }
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
                            PracticeKeyboardArea(
                                mode = activeInputMode,
                                nextExpectedChar = nextChar,
                                lastPressedChar = lastPressedChar,
                                lastPressedCorrect = lastPressedCorrect,
                                isHardwareConnected = hwConnected,
                                showExternalGuide = showExternalGuide,
                                onToggleExternalGuide = { showExternalGuide = !showExternalGuide },
                                state = state,
                                isCompactHeight = true,
                                onCharTyped = ::handleChar,
                                onBackspace = ::handleBackspace
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IntroGuideCards(chapter = chapter)

                    Text(
                        text = "5:00 Random Key Warmup (${formatCountdown(remainingSeconds)})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TypingPromptDisplay(
                        targetText = warmupTarget,
                        typedText = typedWarmup,
                        minHeightDp = 72,
                        maxHeightDp = 98
                    )

                    Button(
                        onClick = ::completeIntro,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("complete_intro_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "Complete Introduction & Start Chapter 2",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }

                PracticeKeyboardArea(
                    mode = activeInputMode,
                    nextExpectedChar = nextChar,
                    lastPressedChar = lastPressedChar,
                    lastPressedCorrect = lastPressedCorrect,
                    isHardwareConnected = hwConnected,
                    showExternalGuide = showExternalGuide,
                    onToggleExternalGuide = { showExternalGuide = !showExternalGuide },
                    state = state,
                    isCompactHeight = false,
                    onCharTyped = ::handleChar,
                    onBackspace = ::handleBackspace
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IntroGuideCards(chapter: Chapter) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = "Finger-to-Key Map", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                chapter.fingerGuideKeys.forEach { keyChar ->
                    val finger = CurriculumValidator.fingerForChar(keyChar)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = finger.color.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, finger.color.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (keyChar == ' ') "Space" else keyChar.toString(),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = finger.shortName,
                                style = MaterialTheme.typography.labelSmall,
                                color = finger.color,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    FingerZone.LEFT_PINKY,
                    FingerZone.LEFT_RING,
                    FingerZone.LEFT_MIDDLE,
                    FingerZone.LEFT_INDEX,
                    FingerZone.RIGHT_INDEX,
                    FingerZone.RIGHT_MIDDLE,
                    FingerZone.RIGHT_RING,
                    FingerZone.RIGHT_PINKY
                ).forEach { zone ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(zone.color)
                        )
                        Text(
                            text = zone.shortName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lightbulb,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(text = "Hand Position & Tips", style = MaterialTheme.typography.titleSmall)
            }
            chapter.introTips.forEach { tip ->
                Text(
                    text = "• $tip",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun DrillChapterView(
    lesson: Lesson,
    chapter: Chapter,
    state: TypingMasterUiState,
    onRecordCompletion: suspend (lessonId: Int, chapterIndex: Int, wpm: Int, accuracy: Int, elapsedSeconds: Int, charsTyped: Int) -> Boolean,
    onNavigateNext: (nextLessonId: Int, nextChapterIndex: Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val hwConnected = rememberIsHardwareKeyboardConnected()
    val totalDurationSeconds = ChapterExerciseGenerator.CHAPTER_DURATION_SECONDS

    var sessionSeed by remember(lesson.id, chapter.chapterIndex) { mutableIntStateOf(0) }
    var targetText by remember(lesson.id, chapter.chapterIndex, sessionSeed) {
        mutableStateOf(
            ChapterExerciseGenerator.generateRandomBatch(
                chapter = chapter,
                allowedChars = lesson.allowedChars,
                minLength = 260
            )
        )
    }

    var typedText by remember(lesson.id, chapter.chapterIndex, sessionSeed) { mutableStateOf("") }
    var correctKeystrokes by remember(lesson.id, chapter.chapterIndex, sessionSeed) { mutableIntStateOf(0) }
    var incorrectKeystrokes by remember(lesson.id, chapter.chapterIndex, sessionSeed) { mutableIntStateOf(0) }
    var started by remember(lesson.id, chapter.chapterIndex, sessionSeed) { mutableStateOf(false) }
    var remainingSeconds by remember(lesson.id, chapter.chapterIndex, sessionSeed) {
        mutableIntStateOf(totalDurationSeconds)
    }
    var isPaused by remember(lesson.id, chapter.chapterIndex, sessionSeed) { mutableStateOf(false) }
    var isCompleted by remember(lesson.id, chapter.chapterIndex, sessionSeed) { mutableStateOf(false) }
    var didPass by remember(lesson.id, chapter.chapterIndex, sessionSeed) { mutableStateOf(false) }
    var lastPressedChar by remember { mutableStateOf<Char?>(null) }
    var lastPressedCorrect by remember { mutableStateOf<Boolean?>(null) }

    var activeInputMode by remember(state.settings.defaultKeyboard, hwConnected) {
        mutableStateOf(
            if (hwConnected && state.settings.autoDetectExternalKeyboard) KeyboardInputMode.EXTERNAL
            else state.settings.defaultKeyboard
        )
    }
    var showExternalGuide by remember(state.settings.showExternalKeyGuide) {
        mutableStateOf(state.settings.showExternalKeyGuide)
    }

    val playFeedback = rememberKeyFeedbackDispatcher(
        soundEnabled = state.settings.soundEnabled,
        vibrationEnabled = state.settings.vibrationEnabled
    )

    val elapsedSeconds = (totalDurationSeconds - remainingSeconds).coerceAtLeast(0)
    val currentCorrectChars = typedText.indices.count { i ->
        i < targetText.length && typedText[i] == targetText[i]
    }
    val uncorrectedErrors = (typedText.length - currentCorrectChars).coerceAtLeast(0)
    val snapshot = TypingMetricsCalculator.snapshot(
        correctChars = currentCorrectChars,
        incorrectKeystrokes = incorrectKeystrokes,
        uncorrectedErrors = uncorrectedErrors,
        elapsedMs = elapsedSeconds * 1000L
    )
    val timeProgress = (elapsedSeconds.toFloat() / totalDurationSeconds.toFloat()).coerceIn(0f, 1f)

    fun completeChapter() {
        if (isCompleted) return
        isCompleted = true
        val finalElapsedMs = elapsedSeconds.coerceAtLeast(1) * 1000L
        val finalSnap = TypingMetricsCalculator.snapshot(
            correctChars = currentCorrectChars,
            incorrectKeystrokes = incorrectKeystrokes,
            uncorrectedErrors = uncorrectedErrors,
            elapsedMs = finalElapsedMs
        )
        scope.launch {
            didPass = onRecordCompletion(
                lesson.id,
                chapter.chapterIndex,
                finalSnap.wpm,
                finalSnap.accuracyPercent,
                elapsedSeconds.coerceAtLeast(1),
                typedText.length
            )
        }
    }

    // 5-Minute (300s) Countdown Timer loop
    LaunchedEffect(started, isPaused, isCompleted, sessionSeed, lesson.id, chapter.chapterIndex) {
        while (started && !isPaused && !isCompleted) {
            delay(1000L)
            remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
            if (remainingSeconds <= 0) {
                completeChapter()
            }
        }
    }

    fun restart() {
        sessionSeed++
        lastPressedChar = null
        lastPressedCorrect = null
    }

    fun togglePause() {
        if (!started || isCompleted) return
        isPaused = !isPaused
    }

    fun handleChar(ch: Char) {
        if (isPaused || isCompleted) return
        if (!started) started = true

        // Dynamically append random repeating batches so letters/words never run out before 5:00 ends
        if (typedText.length >= targetText.length - 90) {
            targetText = targetText + " " + ChapterExerciseGenerator.generateRandomBatch(
                chapter = chapter,
                allowedChars = lesson.allowedChars,
                minLength = 220
            )
        }

        val expected = targetText.getOrNull(typedText.length) ?: return
        val isCorrect = ch == expected
        if (isCorrect) correctKeystrokes++ else incorrectKeystrokes++
        lastPressedChar = ch
        lastPressedCorrect = isCorrect
        playFeedback(!isCorrect)

        typedText += ch
    }

    fun handleBackspace() {
        if (isPaused || isCompleted) return
        if (typedText.isNotEmpty()) {
            typedText = typedText.dropLast(1)
        }
    }

    val nextExpectedChar = targetText.getOrNull(typedText.length)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent {
                handleHardwareKeyEvent(
                    event = it,
                    onCharTyped = ::handleChar,
                    onBackspace = ::handleBackspace,
                    onEnter = { handleChar(' ') },
                    onEscape = ::togglePause,
                    onQuickRestart = ::restart,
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
        val containerMaxW = if (isLandscape) 1080.dp else 760.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = containerMaxW)
        ) {
            // Top Controls Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = if (isLandscape) 2.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onExit, modifier = Modifier.testTag("practice_exit_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit practice")
                    }
                    Column {
                        Text(
                            text = "Lesson ${lesson.order} · Ch ${chapter.chapterIndex}: ${chapter.type.label}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (started) "5-min endless random drill" else "Type to start 5:00 countdown",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Row {
                    KeyboardModeIconButton(
                        mode = activeInputMode,
                        onCycle = { activeInputMode = nextKeyboardInputMode(activeInputMode) },
                        modifier = Modifier.testTag("practice_keyboard_toggle")
                    )
                    IconButton(onClick = ::togglePause, modifier = Modifier.testTag("practice_pause_button")) {
                        Icon(
                            imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (isPaused) "Resume" else "Pause"
                        )
                    }
                    IconButton(onClick = ::restart, modifier = Modifier.testTag("practice_restart_button")) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Restart")
                    }
                }
            }

            // Metrics & 5:00 Countdown Strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PracticeStatPill(
                        label = "Time Left",
                        value = formatCountdown(remainingSeconds),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chapter_timer_pill")
                    )
                    PracticeStatPill("WPM", "${snapshot.wpm}", Modifier.weight(1f))
                    PracticeStatPill("Accuracy", "${snapshot.accuracyPercent}%", Modifier.weight(1f))
                    PracticeStatPill("Errors", "$incorrectKeystrokes", Modifier.weight(1f))
                }

                LinearProgressIndicator(
                    progress = { timeProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    strokeCap = StrokeCap.Round
                )
            }

            Spacer(modifier = Modifier.height(if (isLandscape) 6.dp else 12.dp))

            // Typing Prompt Display
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                TypingPromptDisplay(
                    targetText = targetText,
                    typedText = typedText,
                    minHeightDp = if (isLandscape) 86 else 135,
                    maxHeightDp = if (isLandscape) 140 else 240
                )

                if (isPaused) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        shadowElevation = 6.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Session Paused", style = MaterialTheme.typography.titleLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedButton(onClick = ::restart) {
                                    Text("Restart")
                                }
                                Button(onClick = ::togglePause) {
                                    Text("Resume")
                                }
                            }
                        }
                    }
                }
            }

            PracticeKeyboardArea(
                mode = activeInputMode,
                nextExpectedChar = nextExpectedChar,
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

    if (isCompleted) {
        val nextTarget: Pair<Int, Int>? = when {
            chapter.chapterIndex < 5 -> lesson.id to (chapter.chapterIndex + 1)
            lesson.id < TypingCurriculum.lessons.size -> (lesson.id + 1) to 1
            else -> null
        }

        AlertDialog(
            onDismissRequest = {},
            icon = {
                Icon(
                    imageVector = if (didPass) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = if (didPass) EmeraldCorrect else AmberStreak,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = if (didPass) "5-Minute Chapter Passed!" else "5-Minute Session Complete",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (didPass) {
                            "Awesome endurance! The next chapter is now unlocked."
                        } else {
                            "You need at least ${state.settings.accuracyThreshold}% accuracy to unlock the next chapter. Try again!"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Speed: ${snapshot.wpm} WPM (Net ${snapshot.netWpm})", fontWeight = FontWeight.SemiBold)
                            Text("Accuracy: ${snapshot.accuracyPercent}%")
                            Text("Correct: ${snapshot.correctChars} · Errors: $incorrectKeystrokes · Time: 5:00")
                        }
                    }
                }
            },
            confirmButton = {
                if (didPass && nextTarget != null) {
                    Button(
                        onClick = { onNavigateNext(nextTarget.first, nextTarget.second) },
                        modifier = Modifier.testTag("next_chapter_button")
                    ) {
                        Text(if (chapter.chapterIndex == 5) "Next Lesson" else "Next Chapter")
                    }
                } else {
                    Button(onClick = ::restart) {
                        Text("Retry Chapter")
                    }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (didPass) {
                        TextButton(onClick = ::restart) {
                            Text("Replay")
                        }
                    }
                    TextButton(onClick = onExit) {
                        Text("Chapters")
                    }
                }
            }
        )
    }
}

@Composable
fun PracticeKeyboardArea(
    mode: KeyboardInputMode,
    nextExpectedChar: Char?,
    lastPressedChar: Char?,
    lastPressedCorrect: Boolean?,
    isHardwareConnected: Boolean,
    showExternalGuide: Boolean,
    onToggleExternalGuide: () -> Unit,
    state: TypingMasterUiState,
    isCompactHeight: Boolean,
    onCharTyped: (Char) -> Unit,
    onBackspace: () -> Unit
) {
    when (mode) {
        KeyboardInputMode.VIRTUAL -> {
            VirtualKeyboard(
                nextExpectedChar = nextExpectedChar,
                keyboardTheme = state.settings.keyboardTheme,
                appThemeMode = state.settings.themeMode,
                hintsEnabled = state.settings.hintsEnabled,
                languageLayout = state.settings.languageLayout,
                isCompactHeight = isCompactHeight,
                lastPressedChar = lastPressedChar,
                lastPressedCorrect = lastPressedCorrect,
                onCharTyped = onCharTyped,
                onBackspace = onBackspace,
                onEnter = { onCharTyped(' ') }
            )
        }

        KeyboardInputMode.NATIVE -> {
            Box(modifier = Modifier.padding(12.dp)) {
                NativeKeyboardInputBar(
                    onCharTyped = onCharTyped,
                    onBackspace = onBackspace,
                    onEnter = { onCharTyped(' ') }
                )
            }
        }

        KeyboardInputMode.EXTERNAL -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExternalKeyboardStatusBanner(
                    nextExpectedChar = nextExpectedChar,
                    lastPressedChar = lastPressedChar,
                    lastPressedCorrect = lastPressedCorrect,
                    isHardwareConnected = isHardwareConnected,
                    showVisualGuide = showExternalGuide,
                    onToggleVisualGuide = onToggleExternalGuide
                )
                if (showExternalGuide && !isCompactHeight) {
                    VirtualKeyboard(
                        nextExpectedChar = nextExpectedChar,
                        keyboardTheme = state.settings.keyboardTheme,
                        appThemeMode = state.settings.themeMode,
                        hintsEnabled = state.settings.hintsEnabled,
                        languageLayout = state.settings.languageLayout,
                        isCompactHeight = true,
                        lastPressedChar = lastPressedChar,
                        lastPressedCorrect = lastPressedCorrect,
                        onCharTyped = onCharTyped,
                        onBackspace = onBackspace,
                        onEnter = { onCharTyped(' ') }
                    )
                }
            }
        }
    }
}

@Composable
fun PracticeStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
