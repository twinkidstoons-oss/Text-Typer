package com.example.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "chapter_progress",
    primaryKeys = ["lessonId", "chapterIndex"]
)
data class ChapterProgressEntity(
    val lessonId: Int,
    val chapterIndex: Int,
    val completed: Boolean,
    val bestWpm: Int,
    val bestAccuracy: Int,
    val attempts: Int,
    val lastPracticedAt: Long
)

@Entity(tableName = "test_history")
data class TestHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val durationSeconds: Int,
    val difficulty: String,
    val wpm: Int,
    val netWpm: Int,
    val accuracy: Int,
    val correctChars: Int,
    val incorrectChars: Int,
    val timestamp: Long
)

@Entity(tableName = "game_scores")
data class GameScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameType: String,
    val difficulty: String,
    val score: Int,
    val wpm: Int,
    val accuracy: Int,
    val timestamp: Long
)

@Entity(tableName = "daily_practice")
data class DailyPracticeEntity(
    @PrimaryKey val epochDay: Long,
    val practiceSeconds: Int,
    val charactersTyped: Int,
    val sessionsCompleted: Int
)
