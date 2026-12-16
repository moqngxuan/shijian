package com.example.shijian.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

/**
 * 全量诗库：从 assets（内置精选）或本地文件（下载的全量）加载，
 * 在内存建立标签倒排索引，提供快速检索。
 */
class PoemLibrary(private val context: Context) {

    data class Poem(
        val id: Int,
        val title: String,
        val author: String,
        val dynasty: String,
        val emotion: String,
        val tags: Set<String>,
        val lines: List<String>
    ) {
        val content: String get() = lines.joinToString("\n")
    }

    @Volatile
    var poems: List<Poem> = emptyList()
        private set

    private val tagIndex = mutableMapOf<String, IntArray>()
    private val authorIndex = mutableMapOf<String, IntArray>()
    private val mutex = Mutex()

    val isLoaded: Boolean get() = poems.isNotEmpty()

    /** 等待诗库加载完成（最多 waitMs 毫秒） */
    suspend fun awaitReady(waitMs: Long = 15000) {
        val deadline = System.currentTimeMillis() + waitMs
        while (!isLoaded && System.currentTimeMillis() < deadline) {
            kotlinx.coroutines.delay(100)
        }
    }

    /** 供外部兜底调用：若诗库仍为空则加载精简降级库 */
    suspend fun loadFallback() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (poems.isEmpty()) loadFallbackLocked()
        }
    }

    /** 当前数据源描述，供 UI 显示 */
    @Volatile
    var sourceLabel: String = "内置精选诗库"
        private set

    suspend fun loadBuiltIn(): Int = withContext(Dispatchers.IO) {
        var loaded = false
        // AAPT 可能把 .gz 自动解压成同名明文文件，因此两种名字都尝试
        for (name in arrayOf("catalog.txt.gz", "catalog.txt")) {
            try {
                loadFrom { context.assets.open(name) }
                if (poems.isNotEmpty()) { loaded = true; break }
            } catch (t: Throwable) {
                android.util.Log.w("PoemLibrary", "加载 $name 失败：${t.message}")
            }
        }
        if (!loaded) {
            // 诗库文件缺失/损坏/OOM：降级到硬编码小诗库，保证 App 可用
            loadFallbackLocked()
        } else {
            sourceLabel = "内置精选诗库（${poems.size} 首）"
        }
        poems.size
    }

    /** 内置兜底诗库（从 PoemCatalog 硬编码诗转换），保证任何情况下都有诗可用 */
    private fun loadFallbackLocked() {
        val fallback = PoemCatalog().poems.mapIndexed { i, p ->
            Poem(
                id = i,
                title = p.title,
                author = p.author,
                dynasty = p.dynasty,
                emotion = p.emotion,
                tags = p.tags,
                lines = p.lines
            )
        }
        poems = fallback
        tagIndex.clear()
        val tags = mutableMapOf<String, MutableList<Int>>()
        val authors = mutableMapOf<String, MutableList<Int>>()
        fallback.forEachIndexed { idx, p ->
            p.tags.forEach { t -> tags.getOrPut(t) { mutableListOf() }.add(idx) }
            authors.getOrPut(p.author) { mutableListOf() }.add(idx)
        }
        tagIndex.putAll(tags.mapValues { it.value.toIntArray() })
        authorIndex.clear()
        authorIndex.putAll(authors.mapValues { it.value.toIntArray() })
        sourceLabel = "内置精选诗库（${poems.size} 首·精简）"
    }

    suspend fun loadFromFile(file: File, label: String = "全量诗库"): Int = withContext(Dispatchers.IO) {
        loadFrom { FileInputStream(file) }
        sourceLabel = "$label（${poems.size} 首）"
        poems.size
    }

    private suspend fun loadFrom(opener: () -> java.io.InputStream) = mutex.withLock {
        val list = mutableListOf<Poem>()
        val tagsMap = mutableMapOf<String, MutableList<Int>>()
        val authorsMap = mutableMapOf<String, MutableList<Int>>()
        // 嗅探前两个字节判断是否为 gzip（0x1F 0x8B），兼容被 AAPT 解压的明文文件
        val pushback = java.io.PushbackInputStream(opener(), 2)
        val head = ByteArray(2)
        val read = pushback.read(head)
        if (read > 0) pushback.unread(head, 0, read)
        val isGzip = read == 2 && (head[0].toInt() and 0xFF) == 0x1F && (head[1].toInt() and 0xFF) == 0x8B
        val stream: java.io.InputStream = if (isGzip) GZIPInputStream(pushback) else pushback
        stream.use { input ->
            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).useLines { lines ->
                lines.forEach { line ->
                    val p = parseLine(line) ?: return@forEach
                    val idx = list.size
                    list.add(p)
                    p.tags.forEach { tagsMap.getOrPut(it) { mutableListOf() }.add(idx) }
                    authorsMap.getOrPut(p.author) { mutableListOf() }.add(idx)
                }
            }
        }
        poems = list
        tagIndex.clear()
        tagIndex.putAll(tagsMap.mapValues { it.value.toIntArray() })
        authorIndex.clear()
        authorIndex.putAll(authorsMap.mapValues { it.value.toIntArray() })
    }

    private fun parseLine(line: String): Poem? {
        val parts = line.split("|", limit = 6)
        if (parts.size < 6) return null
        val tags = parts[4].split(" ").filter { it.isNotBlank() }.toSet()
        val body = parts[5].split("\\n").filter { it.isNotBlank() }
        if (body.isEmpty()) return null
        return Poem(
            id = parts[0].hashCode(),
            title = parts[0],
            author = parts[1],
            dynasty = parts[2],
            emotion = parts[3],
            tags = tags,
            lines = body
        )
    }

    /** 按标签集合召回候选：任标签命中即入选，命中越多分越高 */
    fun queryByTags(tags: Set<String>, emotions: Set<String>, limit: Int = 400): List<Poem> {
        if (tags.isEmpty() && emotions.isEmpty()) {
            // 无标签时返回短小名作
            return poems.asSequence().filter { it.lines.size in 2..4 }
                .take(limit).toList()
        }
        val counter = mutableMapOf<Int, Int>()
        val all = tags + emotions
        all.forEach { key ->
            tagIndex[key]?.forEach { idx -> counter[idx] = (counter[idx] ?: 0) + 1 }
        }
        return counter.entries.sortedByDescending { it.value }
            .take(limit)
            .map { poems[it.key] }
    }

    fun poemsByAuthor(author: String, limit: Int = 50): List<Poem> {
        val idx = authorIndex[author] ?: return emptyList()
        return idx.take(limit).map { poems[it] }
    }

    /**
     * 正文关键词检索：在诗题、正文、作者中直接查找关键词命中的真实古诗。
     * 命中正文的诗权重最高（说明描述词就出现在诗句里），用于「简单描述 → 对应古诗」。
     */
    fun searchByLiteral(keywords: Set<String>, limit: Int = 40): List<Poem> {
        if (keywords.isEmpty()) return emptyList()
        val scored = mutableListOf<Pair<Poem, Int>>()
        poems.forEach { p ->
            var score = 0
            val body = p.content
            keywords.forEach { kw ->
                if (body.contains(kw)) score += 3            // 正文命中：强信号
                if (p.title.contains(kw)) score += 2         // 标题命中
                if (p.tags.any { it.contains(kw) }) score += 1
            }
            if (score > 0) {
                // 命中词越多、诗越短小，越适合做卡片
                val brevity = if (p.lines.size in 2..8) 1 else 0
                scored.add(p to score + brevity)
            }
        }
        return scored.sortedByDescending { it.second }.take(limit).map { it.first }
    }

    companion object {
        /** 全量库下载后的文件名 */
        const val FULL_CATALOG_FILE = "catalog_full.txt.gz"
    }
}
