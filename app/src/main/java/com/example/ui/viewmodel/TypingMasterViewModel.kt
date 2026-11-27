package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.db.ChapterProgressEntity
import com.example.data.local.db.DailyPracticeEntity
import com.example.data.local.db.GameScoreEntity
import com.example.data.local.db.TestHistoryEntity
import com.example.data.local.prefs.AppSettings
import com.example.data.local.prefs.KeyboardInputMode
import com.example.data.local.prefs.LanguageLayout
import com.example.data.repository.ContinueTarget
import com.example.data.repository.ProgressionRules
import com.example.data.repository.TypingRepository
import com.example.domain.curriculum.TypingCurriculum
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.KeyboardThemeStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TypingMasterUiState(
    val settings: AppSettings = AppSettings(),
    val chapterProgress: List<ChapterProgressEntity> = emptyList(),
    val testHistory: List<TestHistoryEntity> = emptyList(),
    val gameScores: List<GameScoreEntity> = emptyList(),
    val dailyPractice: List<DailyPracticeEntity> = emptyList(),
    val completedChapterKeys: Set<Pair<Int, Int>> = emptySet(),
    val continueTarget: ContinueTarget = ProgressionRules.findContinueTarget(emptySet()),
    val totalChapters: Int = TypingCurriculum.lessons.sumOf { it.chapters.size },
    val completedChaptersCount: Int = 0,
    val bestWpm: Int = 0,
    val averageWpm: Int = 0,
    val averageAccuracy: Int = 100,
    val totalPracticeMinutes: Int = 0,
    val todayPracticeMinutes: Int = 0,
    val currentStreakDays: Int = 0,
    val highScoreByGame: Map<String, Int> = emptyMap()
)

class TypingMasterViewModel(
    private val repository: TypingRepository
) : ViewModel() {

    val uiState: StateFlow<TypingMasterUiState> = combine(
        repository.settingsFlow,
        repository.chapterProgressFlow,
        repository.testHistoryFlow,
        repository.gameScoresFlow,
        repository.dailyPracticeFlow
    ) { settings, chapters, tests, games, daily ->
        val completedKeys = chapters.filter { it.completed }
            .map { it.lessonId to it.chapterIndex }
            .toSet()

        val allWpms = buildList {
            chapters.filter { it.bestWpm > 0 }.forEach { add(it.bestWpm) }
            tests.filter { it.wpm > 0 }.forEach { add(it.wpm) }
            games.filter { it.wpm > 0 }.forEach { add(it.wpm) }
        }
        val allAccs = buildList {
            chapters.filter { it.attempts > 0 }.forEach { add(it.bestAccuracy) }
            tests.forEach { add(it.accuracy) }
            games.forEach { add(it.accuracy) }
        }

        val todayEpoch = ProgressionRules.currentEpochDay()
        val todaySeconds = daily.find { it.epochDay == todayEpoch }?.practiceSeconds ?: 0
        val totalSeconds = daily.sumOf { it.practiceSeconds }

        val highScoreMap = games.groupBy { it.gameType }
            .mapValues { (_, list) -> list.maxOfOrNull { it.score } ?: 0 }

        TypingMasterUiState(
            settings = settings,
            chapterProgress = chapters,
            testHistory = tests,
            gameScores = games,
            dailyPractice = daily,
            completedChapterKeys = completedKeys,
            continueTarget = ProgressionRules.findContinueTarget(completedKeys),
            totalChapters = TypingCurriculum.lessons.sumOf { it.chapters.size },
            completedChaptersCount = completedKeys.size,
            bestWpm = allWpms.maxOrNull() ?: 0,
            averageWpm = if (allWpms.isEmpty()) 0 else allWpms.average().toInt(),
            averageAccuracy = if (allAccs.isEmpty()) 100 else allAccs.average().toInt(),
            totalPracticeMinutes = totalSeconds / 60,
            todayPracticeMinutes = todaySeconds / 60,
            currentStreakDays = ProgressionRules.calculateStreakDays(daily, todayEpoch),
            highScoreByGame = highScoreMap
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TypingMasterUiState()
    )

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    suspend fun recordChapterCompletion(
        lessonId: Int,
        chapterIndex: Int,
        wpm: Int,
        accuracy: Int,
        elapsedSeconds: Int,
        charsTyped: Int
    ): Boolean {
        val threshold = uiState.value.settings.accuracyThreshold
        return repository.recordChapterAttempt(
            lessonId = lessonId,
            chapterIndex = chapterIndex,
            wpm = wpm,
            accuracy = accuracy,
            elapsedSeconds = elapsedSeconds,
            charsTyped = charsTyped,
            accuracyThreshold = threshold
        )
    }

    fun recordTestResult(
        durationSeconds: Int,
        difficulty: String,
        wpm: Int,
        netWpm: Int,
        accuracy: Int,
        correctChars: Int,
        incorrectChars: Int,
        actualElapsedSeconds: Int
    ) {
        viewModelScope.launch {
            repository.recordTestResult(
                durationSeconds = durationSeconds,
                difficulty = difficulty,
                wpm = wpm,
                netWpm = netWpm,
                accuracy = accuracy,
                correctChars = correctChars,
                incorrectChars = incorrectChars,
                actualElapsedSeconds = actualElapsedSeconds
            )
        }
    }

    fun recordGameResult(
        gameType: String,
        difficulty: String,
        score: Int,
        wpm: Int,
        accuracy: Int,
        elapsedSeconds: Int,
        charsTyped: Int
    ) {
        viewModelScope.launch {
            repository.recordGameResult(
                gameType = gameType,
                difficulty = difficulty,
                score = score,
                wpm = wpm,
                accuracy = accuracy,
                elapsedSeconds = elapsedSeconds,
                charsTyped = charsTyped
            )
        }
    }

    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { repository.setThemeMode(mode) }
    fun setKeyboardTheme(style: KeyboardThemeStyle) = viewModelScope.launch { repository.setKeyboardTheme(style) }
    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch { repository.setSoundEnabled(enabled) }
    fun setVibrationEnabled(enabled: Boolean) = viewModelScope.launch { repository.setVibrationEnabled(enabled) }
    fun setHintsEnabled(enabled: Boolean) = viewModelScope.launch { repository.setHintsEnabled(enabled) }
    fun setLanguageLayout(layout: LanguageLayout) = viewModelScope.launch { repository.setLanguageLayout(layout) }
    fun setAccuracyThreshold(threshold: Int) = viewModelScope.launch { repository.setAccuracyThreshold(threshold) }
    fun setDailyGoalMinutes(minutes: Int) = viewModelScope.launch { repository.setDailyGoalMinutes(minutes) }
    fun setDefaultKeyboard(mode: KeyboardInputMode) = viewModelScope.launch { repository.setDefaultKeyboard(mode) }
    fun setAutoDetectExternalKeyboard(enabled: Boolean) = viewModelScope.launch { repository.setAutoDetectExternalKeyboard(enabled) }
    fun setShowExternalKeyGuide(enabled: Boolean) = viewModelScope.launch { repository.setShowExternalKeyGuide(enabled) }

    fun resetProgress() {
        viewModelScope.launch {
            repository.resetAllProgress(includeSettings = false)
            _statusBanner.value = "All lesson, test, and game progress has been reset."
        }
    }

    suspend fun exportProgressJson(): String = repository.exportProgressJson()

    fun importProgressJson(rawJson: String) {
        viewModelScope.launch {
            val result = repository.importProgressJson(rawJson)
            _statusBanner.value = if (result.isSuccess) {
                "Progress and settings imported successfully."
            } else {
                "Import failed: ${result.exceptionOrNull()?.message ?: "Invalid JSON"}"
            }
        }
    }

    class Factory(private val repository: TypingRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TypingMasterViewModel(repository) as T
        }
    }
}
