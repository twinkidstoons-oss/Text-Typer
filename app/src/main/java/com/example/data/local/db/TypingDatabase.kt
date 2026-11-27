package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChapterProgressEntity::class,
        TestHistoryEntity::class,
        GameScoreEntity::class,
        DailyPracticeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TypingDatabase : RoomDatabase() {
    abstract fun typingDao(): TypingDao

    companion object {
        @Volatile
        private var INSTANCE: TypingDatabase? = null

        fun getInstance(context: Context): TypingDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TypingDatabase::class.java,
                    "typing_master_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
