package com.example.data.repository

import com.example.data.local.db.ChapterProgressEntity
import com.example.data.local.db.DailyPracticeEntity
import com.example.data.local.db.GameScoreEntity
import com.example.data.local.db.TestHistoryEntity
import com.example.data.local.db.TypingDao
import com.example.data.local.prefs.AppSettings
import com.example.data.local.prefs.KeyboardInputMode
import com.example.data.local.prefs.LanguageLayout
import com.example.data.local.prefs.SettingsDataStore
import com.example.domain.curriculum.TypingCurriculum
import com.example.domain.engine.TypingMetricsCalculator
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.KeyboardThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.max

data class ContinueTarget(
    val lessonId: Int,
    val chapterIndex: Int,
    val lessonTitle: String,
    val chapterTitle: String
)

object ProgressionRules {
    fun isChapterUnlocked(
        lessonId: Int,
        chapterIndex: Int,
        completedKeys: Set<Pair<Int, Int>>
    ): Boolean {
        if (lessonId == 1 && chapterIndex == 1) return true
        if (chapterIndex > 1) {
            return (lessonId to (chapterIndex - 1)) in completedKeys
        }
        val prevLesson = TypingCurriculum.lessons.find { it.id == lessonId - 1 } ?: return false
        val lastChapter = prevLesson.chapters.last().chapterIndex
        return (prevLesson.id to lastChapter) in completedKeys
    }

    fun isLessonUnlocked(
        lessonId: Int,
        completedKeys: Set<Pair<Int, Int>>
    ): Boolean = isChapterUnlocked(lessonId, 1, completedKeys)

    fun findContinueTarget(completedKeys: Set<Pair<Int, Int>>): ContinueTarget {
        for (lesson in TypingCurriculum.lessons) {
            for (chapter in lesson.chapters) {
                val key = lesson.id to chapter.chapterIndex
                if (key !in completedKeys && isChapterUnlocked(lesson.id, chapter.chapterIndex, completedKeys)) {
                    return ContinueTarget(
                        lessonId = lesson.id,
                        chapterIndex = chapter.chapterIndex,
                        lessonTitle = lesson.title,
                        chapterTitle = chapter.title
                    )
                }
            }
        }
        val first = TypingCurriculum.lessons.first()
        val firstChapter = first.chapters.first()
        return ContinueTarget(
            lessonId = first.id,
            chapterIndex = firstChapter.chapterIndex,
            lessonTitle = first.title,
            chapterTitle = firstChapter.title
        )
    }

    fun currentEpochDay(nowMs: Long = System.currentTimeMillis()): Long {
        val tzOffset = TimeZone.getDefault().getOffset(nowMs)
        return TimeUnit.MILLISECONDS.toDays(nowMs + tzOffset)
    }

    fun calculateStreakDays(
        dailyLogs: List<DailyPracticeEntity>,
        todayEpochDay: Long = currentEpochDay()
    ): Int {
        val activeDays = dailyLogs.filter { it.practiceSeconds > 0 || it.sessionsCompleted > 0 }
            .map { it.epochDay }
            .toSet()
        if (activeDays.isEmpty()) return 0

        var cursor = if (todayEpochDay in activeDays) {
            todayEpochDay
        } else if ((todayEpochDay - 1) in activeDays) {
            todayEpochDay - 1
        } else {
            return 0
        }

        var streak = 0
        while (cursor in activeDays) {
            streak++
            cursor--
        }
        return streak
    }

    fun shortDayLabel(epochDay: Long): String {
        val millis = TimeUnit.DAYS.toMillis(epochDay)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = millis
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "Mon"
            Calendar.TUESDAY -> "Tue"
            Calendar.WEDNESDAY -> "Wed"
            Calendar.THURSDAY -> "Thu"
            Calendar.FRIDAY -> "Fri"
            Calendar.SATURDAY -> "Sat"
            else -> "Sun"
        }
    }
}

class TypingRepository(
    private val dao: TypingDao,
    private val settingsDataStore: SettingsDataStore
) {
    val chapterProgressFlow: Flow<List<ChapterProgressEntity>> = dao.observeAllChapterProgress()
    val testHistoryFlow: Flow<List<TestHistoryEntity>> = dao.observeTestHistory()
    val gameScoresFlow: Flow<List<GameScoreEntity>> = dao.observeAllGameScores()
    val dailyPracticeFlow: Flow<List<DailyPracticeEntity>> = dao.observeDailyPractice()
    val settingsFlow: Flow<AppSettings> = settingsDataStore.settingsFlow

    suspend fun recordChapterAttempt(
        lessonId: Int,
        chapterIndex: Int,
        wpm: Int,
        accuracy: Int,
        elapsedSeconds: Int,
        charsTyped: Int,
        accuracyThreshold: Int
    ): Boolean {
        val passed = TypingMetricsCalculator.isChapterPassed(chapterIndex, accuracy, accuracyThreshold)
        val existing = dao.getChapterProgress(lessonId, chapterIndex)
        val now = System.currentTimeMillis()
        val updated = ChapterProgressEntity(
            lessonId = lessonId,
            chapterIndex = chapterIndex,
            completed = (existing?.completed == true) || passed,
            bestWpm = max(existing?.bestWpm ?: 0, if (passed) wpm else existing?.bestWpm ?: wpm),
            bestAccuracy = max(existing?.bestAccuracy ?: 0, accuracy),
            attempts = (existing?.attempts ?: 0) + 1,
            lastPracticedAt = now
        )
        dao.upsertChapterProgress(updated)
        logPracticeTime(
            seconds = elapsedSeconds.coerceAtLeast(1),
            charsTyped = charsTyped,
            completedSession = passed
        )
        return passed
    }

    suspend fun recordTestResult(
        durationSeconds: Int,
        difficulty: String,
        wpm: Int,
        netWpm: Int,
        accuracy: Int,
        correctChars: Int,
        incorrectChars: Int,
        actualElapsedSeconds: Int
    ) {
        val now = System.currentTimeMillis()
        dao.insertTestHistory(
            TestHistoryEntity(
                durationSeconds = durationSeconds,
                difficulty = difficulty,
                wpm = wpm,
                netWpm = netWpm,
                accuracy = accuracy,
                correctChars = correctChars,
                incorrectChars = incorrectChars,
                timestamp = now
            )
        )
        logPracticeTime(
            seconds = actualElapsedSeconds.coerceAtLeast(1),
            charsTyped = correctChars + incorrectChars,
            completedSession = true
        )
    }

    suspend fun recordGameResult(
        gameType: String,
        difficulty: String,
        score: Int,
        wpm: Int,
        accuracy: Int,
        elapsedSeconds: Int,
        charsTyped: Int
    ) {
        val now = System.currentTimeMillis()
        dao.insertGameScore(
            GameScoreEntity(
                gameType = gameType,
                difficulty = difficulty,
                score = score,
                wpm = wpm,
                accuracy = accuracy,
                timestamp = now
            )
        )
        logPracticeTime(
            seconds = elapsedSeconds.coerceAtLeast(1),
            charsTyped = charsTyped,
            completedSession = true
        )
    }

    private suspend fun logPracticeTime(
        seconds: Int,
        charsTyped: Int,
        completedSession: Boolean
    ) {
        val today = ProgressionRules.currentEpochDay()
        val existing = dao.getDailyPractice(today)
        dao.upsertDailyPractice(
            DailyPracticeEntity(
                epochDay = today,
                practiceSeconds = (existing?.practiceSeconds ?: 0) + seconds,
                charactersTyped = (existing?.charactersTyped ?: 0) + charsTyped,
                sessionsCompleted = (existing?.sessionsCompleted ?: 0) + if (completedSession) 1 else 0
            )
        )
    }

    // Settings updates
    suspend fun setThemeMode(mode: AppThemeMode) = settingsDataStore.updateThemeMode(mode)
    suspend fun setKeyboardTheme(style: KeyboardThemeStyle) = settingsDataStore.updateKeyboardTheme(style)
    suspend fun setSoundEnabled(enabled: Boolean) = settingsDataStore.updateSoundEnabled(enabled)
    suspend fun setVibrationEnabled(enabled: Boolean) = settingsDataStore.updateVibrationEnabled(enabled)
    suspend fun setHintsEnabled(enabled: Boolean) = settingsDataStore.updateHintsEnabled(enabled)
    suspend fun setLanguageLayout(layout: LanguageLayout) = settingsDataStore.updateLanguageLayout(layout)
    suspend fun setAccuracyThreshold(threshold: Int) = settingsDataStore.updateAccuracyThreshold(threshold)
    suspend fun setDailyGoalMinutes(minutes: Int) = settingsDataStore.updateDailyGoalMinutes(minutes)
    suspend fun setDefaultKeyboard(mode: KeyboardInputMode) = settingsDataStore.updateDefaultKeyboard(mode)
    suspend fun setAutoDetectExternalKeyboard(enabled: Boolean) = settingsDataStore.updateAutoDetectExternalKeyboard(enabled)
    suspend fun setShowExternalKeyGuide(enabled: Boolean) = settingsDataStore.updateShowExternalKeyGuide(enabled)

    suspend fun resetAllProgress(includeSettings: Boolean = false) {
        dao.clearChapterProgress()
        dao.clearTestHistory()
        dao.clearGameScores()
        dao.clearDailyPractice()
        if (includeSettings) {
            settingsDataStore.resetToDefaults()
        }
    }

    suspend fun exportProgressJson(): String {
        val chapters = dao.observeAllChapterProgress().first()
        val tests = dao.observeTestHistory().first()
        val games = dao.observeAllGameScores().first()
        val daily = dao.observeDailyPractice().first()
        val settings = settingsDataStore.settingsFlow.first()

        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val settingsObj = JSONObject().apply {
            put("themeMode", settings.themeMode.name)
            put("keyboardTheme", settings.keyboardTheme.name)
            put("soundEnabled", settings.soundEnabled)
            put("vibrationEnabled", settings.vibrationEnabled)
            put("hintsEnabled", settings.hintsEnabled)
            put("languageLayout", settings.languageLayout.name)
            put("accuracyThreshold", settings.accuracyThreshold)
            put("dailyGoalMinutes", settings.dailyGoalMinutes)
            put("defaultKeyboard", settings.defaultKeyboard.name)
            put("autoDetectExternalKeyboard", settings.autoDetectExternalKeyboard)
            put("showExternalKeyGuide", settings.showExternalKeyGuide)
        }
        root.put("settings", settingsObj)

        val chapterArr = JSONArray()
        chapters.forEach { c ->
            chapterArr.put(
                JSONObject().apply {
                    put("lessonId", c.lessonId)
                    put("chapterIndex", c.chapterIndex)
                    put("completed", c.completed)
                    put("bestWpm", c.bestWpm)
                    put("bestAccuracy", c.bestAccuracy)
                    put("attempts", c.attempts)
                    put("lastPracticedAt", c.lastPracticedAt)
                }
            )
        }
        root.put("chapters", chapterArr)

        val testArr = JSONArray()
        tests.forEach { t ->
            testArr.put(
                JSONObject().apply {
                    put("durationSeconds", t.durationSeconds)
                    put("difficulty", t.difficulty)
                    put("wpm", t.wpm)
                    put("netWpm", t.netWpm)
                    put("accuracy", t.accuracy)
                    put("correctChars", t.correctChars)
                    put("incorrectChars", t.incorrectChars)
                    put("timestamp", t.timestamp)
                }
            )
        }
        root.put("tests", testArr)

        val gameArr = JSONArray()
        games.forEach { g ->
            gameArr.put(
                JSONObject().apply {
                    put("gameType", g.gameType)
                    put("difficulty", g.difficulty)
                    put("score", g.score)
                    put("wpm", g.wpm)
                    put("accuracy", g.accuracy)
                    put("timestamp", g.timestamp)
                }
            )
        }
        root.put("games", gameArr)

        val dailyArr = JSONArray()
        daily.forEach { d ->
            dailyArr.put(
                JSONObject().apply {
                    put("epochDay", d.epochDay)
                    put("practiceSeconds", d.practiceSeconds)
                    put("charactersTyped", d.charactersTyped)
                    put("sessionsCompleted", d.sessionsCompleted)
                }
            )
        }
        root.put("daily", dailyArr)

        return root.toString(2)
    }

    suspend fun importProgressJson(rawJson: String): Result<Unit> = runCatching {
        val root = JSONObject(rawJson)
        val version = root.optInt("version", -1)
        require(version >= 1) { "Invalid Typing Master backup format" }

        val chapters = mutableListOf<ChapterProgressEntity>()
        root.optJSONArray("chapters")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                chapters.add(
                    ChapterProgressEntity(
                        lessonId = obj.getInt("lessonId"),
                        chapterIndex = obj.getInt("chapterIndex"),
                        completed = obj.getBoolean("completed"),
                        bestWpm = obj.optInt("bestWpm", 0),
                        bestAccuracy = obj.optInt("bestAccuracy", 0),
                        attempts = obj.optInt("attempts", 1),
                        lastPracticedAt = obj.optLong("lastPracticedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val tests = mutableListOf<TestHistoryEntity>()
        root.optJSONArray("tests")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                tests.add(
                    TestHistoryEntity(
                        durationSeconds = obj.getInt("durationSeconds"),
                        difficulty = obj.getString("difficulty"),
                        wpm = obj.getInt("wpm"),
                        netWpm = obj.optInt("netWpm", obj.getInt("wpm")),
                        accuracy = obj.getInt("accuracy"),
                        correctChars = obj.optInt("correctChars", 0),
                        incorrectChars = obj.optInt("incorrectChars", 0),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        }

        val games = mutableListOf<GameScoreEntity>()
        root.optJSONArray("games")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                games.add(
                    GameScoreEntity(
                        gameType = obj.getString("gameType"),
                        difficulty = obj.getString("difficulty"),
                        score = obj.getInt("score"),
                        wpm = obj.optInt("wpm", 0),
                        accuracy = obj.optInt("accuracy", 100),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        }

        val daily = mutableListOf<DailyPracticeEntity>()
        root.optJSONArray("daily")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                daily.add(
                    DailyPracticeEntity(
                        epochDay = obj.getLong("epochDay"),
                        practiceSeconds = obj.optInt("practiceSeconds", 0),
                        charactersTyped = obj.optInt("charactersTyped", 0),
                        sessionsCompleted = obj.optInt("sessionsCompleted", 0)
                    )
                )
            }
        }

        val settingsObj = root.optJSONObject("settings")
        val importedSettings = if (settingsObj != null) {
            AppSettings(
                themeMode = runCatching { AppThemeMode.valueOf(settingsObj.getString("themeMode")) }.getOrDefault(AppThemeMode.SYSTEM),
                keyboardTheme = runCatching { KeyboardThemeStyle.valueOf(settingsObj.getString("keyboardTheme")) }.getOrDefault(KeyboardThemeStyle.INDIGO_GLOW),
                soundEnabled = settingsObj.optBoolean("soundEnabled", true),
                vibrationEnabled = settingsObj.optBoolean("vibrationEnabled", true),
                hintsEnabled = settingsObj.optBoolean("hintsEnabled", true),
                languageLayout = runCatching { LanguageLayout.valueOf(settingsObj.getString("languageLayout")) }.getOrDefault(LanguageLayout.US_QWERTY),
                accuracyThreshold = settingsObj.optInt("accuracyThreshold", 85).coerceIn(70, 98),
                dailyGoalMinutes = settingsObj.optInt("dailyGoalMinutes", 15).coerceIn(5, 60),
                defaultKeyboard = runCatching { KeyboardInputMode.valueOf(settingsObj.getString("defaultKeyboard")) }.getOrDefault(KeyboardInputMode.VIRTUAL),
                autoDetectExternalKeyboard = settingsObj.optBoolean("autoDetectExternalKeyboard", true),
                showExternalKeyGuide = settingsObj.optBoolean("showExternalKeyGuide", true)
            )
        } else null

        resetAllProgress(includeSettings = false)
        if (chapters.isNotEmpty()) dao.upsertAllChapterProgress(chapters)
        if (tests.isNotEmpty()) dao.insertAllTestHistory(tests)
        if (games.isNotEmpty()) dao.insertAllGameScores(games)
        if (daily.isNotEmpty()) dao.upsertAllDailyPractice(daily)
        if (importedSettings != null) settingsDataStore.applyAll(importedSettings)
    }
}
