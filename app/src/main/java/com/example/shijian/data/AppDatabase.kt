package com.example.shijian.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [DailyEntry::class, ReadingNote::class, PoemHistory::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dailyEntryDao(): DailyEntryDao
    abstract fun readingNoteDao(): ReadingNoteDao
    abstract fun poemHistoryDao(): PoemHistoryDao
}
