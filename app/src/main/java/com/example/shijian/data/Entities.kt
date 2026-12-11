package com.example.shijian.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_entries")
data class DailyEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val encounter: String,
    val screenMinutes: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_notes")
data class ReadingNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val book: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "poem_history")
data class PoemHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val title: String,
    val author: String,
    val content: String,
    val source: String,
    val reason: String,
    val createdAt: Long = System.currentTimeMillis()
)
