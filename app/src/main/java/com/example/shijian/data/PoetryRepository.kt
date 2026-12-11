package com.example.shijian.data

import com.example.shijian.domain.DualPoemResult
import com.example.shijian.domain.PoemGenerator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class PoetryRepository(
    private val database: AppDatabase,
    private val generator: PoemGenerator,
    private val settingsStore: SettingsStore
) {

    fun todayEntry(date: String): Flow<DailyEntry?> = database.dailyEntryDao().getByDate(date)

    fun allNotes(): Flow<List<ReadingNote>> = database.readingNoteDao().getAll()

    fun recentHistory(): Flow<List<PoemHistory>> = database.poemHistoryDao().getRecent(30)

    suspend fun saveEntry(date: String, encounter: String, screenMinutes: Int) {
        database.dailyEntryDao().insert(
            DailyEntry(date = date, encounter = encounter, screenMinutes = screenMinutes)
        )
    }

    suspend fun addNote(book: String, content: String) {
        database.readingNoteDao().insert(ReadingNote(book = book, content = content))
    }

    suspend fun deleteNote(id: Long) {
        database.readingNoteDao().delete(id)
    }

    suspend fun generate(date: String): DualPoemResult {
        val entry = database.dailyEntryDao().getByDate(date).first()
        val notes = database.readingNoteDao().getAll().first()
        val recent = database.poemHistoryDao().getRecent(20).first()
        val settings = settingsStore.load()
        return generator.generate(
            entry = entry,
            notes = notes,
            recentAuthors = recent.map { it.author }.toSet(),
            settings = settings
        )
    }

    suspend fun saveResult(date: String, result: DualPoemResult) {
        database.poemHistoryDao().insert(
            PoemHistory(
                date = date,
                title = result.ancient.title,
                author = result.ancient.author,
                content = result.ancient.content,
                source = result.ancient.source,
                reason = result.ancient.reason
            )
        )
        database.poemHistoryDao().insert(
            PoemHistory(
                date = date,
                title = result.created.title,
                author = result.created.author,
                content = result.created.content,
                source = result.created.source,
                reason = result.created.reason
            )
        )
        settingsStore.saveLastPoem(
            title = result.ancient.title,
            line = result.ancient.content.lines().firstOrNull().orEmpty()
        )
    }

    fun settings(): GenerationSettings = settingsStore.load()

    fun saveSettings(settings: GenerationSettings) = settingsStore.save(settings)
}
