package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TypingDao {

    @Query("SELECT * FROM chapter_progress ORDER BY lessonId ASC, chapterIndex ASC")
    fun observeAllChapterProgress(): Flow<List<ChapterProgressEntity>>

    @Query("SELECT * FROM chapter_progress WHERE lessonId = :lessonId AND chapterIndex = :chapterIndex LIMIT 1")
    suspend fun getChapterProgress(lessonId: Int, chapterIndex: Int): ChapterProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapterProgress(entity: ChapterProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllChapterProgress(entities: List<ChapterProgressEntity>)

    @Query("SELECT * FROM test_history ORDER BY timestamp DESC")
    fun observeTestHistory(): Flow<List<TestHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTestHistory(entity: TestHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllTestHistory(entities: List<TestHistoryEntity>)

    @Query("SELECT * FROM game_scores ORDER BY score DESC, timestamp DESC")
    fun observeAllGameScores(): Flow<List<GameScoreEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGameScore(entity: GameScoreEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllGameScores(entities: List<GameScoreEntity>)

    @Query("SELECT * FROM daily_practice ORDER BY epochDay DESC")
    fun observeDailyPractice(): Flow<List<DailyPracticeEntity>>

    @Query("SELECT * FROM daily_practice WHERE epochDay = :epochDay LIMIT 1")
    suspend fun getDailyPractice(epochDay: Long): DailyPracticeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyPractice(entity: DailyPracticeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllDailyPractice(entities: List<DailyPracticeEntity>)

    @Query("DELETE FROM chapter_progress")
    suspend fun clearChapterProgress()

    @Query("DELETE FROM test_history")
    suspend fun clearTestHistory()

    @Query("DELETE FROM game_scores")
    suspend fun clearGameScores()

    @Query("DELETE FROM daily_practice")
    suspend fun clearDailyPractice()
}
