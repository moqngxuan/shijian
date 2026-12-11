package com.example.shijian.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyEntryDao {
    @Query("SELECT * FROM daily_entries WHERE date = :date LIMIT 1")
    fun getByDate(date: String): Flow<DailyEntry?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: DailyEntry): Long
}

@Dao
interface ReadingNoteDao {
    @Query("SELECT * FROM reading_notes ORDER BY createdAt DESC")
    fun getAll(): Flow<List<ReadingNote>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: ReadingNote): Long

    @Query("DELETE FROM reading_notes WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface PoemHistoryDao {
    @Query("SELECT * FROM poem_history ORDER BY createdAt DESC LIMIT :limit")
    fun getRecent(limit: Int): Flow<List<PoemHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(poem: PoemHistory): Long
}
