package com.example.shijian.data

import com.example.shijian.domain.DualPoemResult
import com.example.shijian.domain.PoemGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.util.zip.GZIPOutputStream

class PoetryRepository(
    private val database: AppDatabase,
    private val generator: PoemGenerator,
    private val settingsStore: SettingsStore,
    private val library: PoemLibrary,
    private val cacheDir: java.io.File
) {

    fun todayEntry(date: String): Flow<DailyEntry?> = database.dailyEntryDao().getByDate(date)
    fun allNotes(): Flow<List<ReadingNote>> = database.readingNoteDao().getAll()
    fun recentHistory(): Flow<List<PoemHistory>> = database.poemHistoryDao().getRecent(30)

    val librarySize: Int get() = library.poems.size
    val libraryLabel: String get() = library.sourceLabel
    val libraryReady: Boolean get() = library.isLoaded

    /** 全量库下载地址（GitHub Release） */
    val fullCatalogUrl = "https://github.com/moqngxuan/shijian/releases/download/v0.2.0/catalog_full.txt.gz"

    suspend fun loadFullCatalog(onProgress: (Int) -> Unit): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val dest = File(cacheDir, PoemLibrary.FULL_CATALOG_FILE)
            val conn = URL(fullCatalogUrl).openConnection()
            conn.connectTimeout = 15000
            conn.readTimeout = 120000
            conn.getInputStream().use { input ->
                FileOutputStream(dest).use { out ->
                    val buf = ByteArray(64 * 1024)
                    var total = 0
                    var n: Int
                    while (input.read(buf).also { n = it } != -1) {
                        out.write(buf, 0, n)
                        total += n
                        onProgress(total / (1024 * 1024))
                    }
                }
            }
            val count = library.loadFromFile(dest, "全量诗库")
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveEntry(date: String, encounter: String, screenMinutes: Int) {
        database.dailyEntryDao().insert(DailyEntry(date = date, encounter = encounter, screenMinutes = screenMinutes))
    }

    suspend fun addNote(book: String, content: String) {
        database.readingNoteDao().insert(ReadingNote(book = book, content = content))
    }

    suspend fun deleteNote(id: Long) = database.readingNoteDao().delete(id)

    suspend fun generate(date: String): DualPoemResult {
        library.awaitReady()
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
                date = date, title = result.ancient.title, author = result.ancient.author,
                content = result.ancient.content, source = result.ancient.source,
                reason = result.ancient.reason
            )
        )
        database.poemHistoryDao().insert(
            PoemHistory(
                date = date, title = result.created.title, author = result.created.author,
                content = result.created.content, source = result.created.source,
                reason = (result.created.reason + " " + result.created.metrics).trim()
            )
        )
        settingsStore.saveLastPoem(result.ancient.title, result.ancient.content.lines().firstOrNull().orEmpty())
    }

    fun settings(): GenerationSettings = settingsStore.load()
    fun saveSettings(s: GenerationSettings) = settingsStore.save(s)
}
