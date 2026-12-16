package com.example.shijian.domain

import com.example.shijian.data.CloudPoetService
import com.example.shijian.data.DailyEntry
import com.example.shijian.data.GenerationSettings
import com.example.shijian.data.PoemLibrary
import com.example.shijian.data.ReadingNote

data class PoemCardData(
    val title: String,
    val author: String,
    val content: String,
    val source: String,
    val reason: String,
    val metrics: String = ""
)

data class DualPoemResult(
    val ancient: PoemCardData,
    val created: PoemCardData,
    val sceneSummary: String,
    val usedCloud: Boolean,
    val librarySize: Int = 0,
    val metricsPassed: Boolean = false
)

class PoemGenerator(
    private val library: PoemLibrary,
    private val extractor: SceneExtractor,
    private val matcher: PoemMatcher,
    private val cloud: CloudPoetService,
    private val validator: MetricsValidator
) {

    suspend fun generate(
        entry: DailyEntry?,
        notes: List<ReadingNote>,
        recentAuthors: Set<String>,
        settings: GenerationSettings
    ): DualPoemResult {
        val scene = extractor.extract(
            encounter = entry?.encounter.orEmpty(),
            screenMinutes = entry?.screenMinutes ?: 0,
            readingNotes = notes.map { "《${it.book}》${it.content}" },
            preferredPoet = settings.preferredPoet
        )

        // 标签召回（情景匹配）
        val tagMatches = matcher.rankFromLibrary(
            scene = scene,
            library = library,
            recentAuthors = recentAuthors,
            preferredPoet = settings.preferredPoet
        )

        // 正文关键词检索：把「简单文字描述」直接命中真实古诗，作为优先通道
        val literal = scene.imagery + scene.emotions + scene.themes
        val literalMatches = if (literal.isNotEmpty()) {
            val hits = library.searchByLiteral(literal, limit = 60)
            matcher.rankLiteral(hits, scene, recentAuthors, settings.preferredPoet, limit = 5)
        } else emptyList()

        // 合并去重（按诗题+作者），正文检索结果排在前面
        val matches = (literalMatches + tagMatches)
            .distinctBy { it.poem.title + "|" + it.poem.author }
            .take(5)

        val best = matches.firstOrNull()
        val ancientCard = if (best != null) {
            PoemCardData(
                title = best.poem.title,
                author = "${best.poem.dynasty}·${best.poem.author}",
                content = best.poem.content,
                source = "原句",
                reason = best.reasons.joinToString("；").ifBlank { "今日气息相近" }
            )
        } else {
            PoemCardData("暂无匹配", "", "诗库加载中，请稍候再试。", "原句", "")
        }

        if (cloud.isConfigured() && settings.apiKey.isNotBlank()) {
            try {
                // 第一次生成
                var raw = cloud.generate(scene, best?.poem?.let {
                    com.example.shijian.data.AncientPoem(
                        id = it.title, title = it.title, author = it.author,
                        dynasty = it.dynasty, lines = it.lines, tags = it.tags, emotion = it.emotion
                    )
                }, settings)
                var report = validator.validate(raw)

                // 格律不合格，带修改意见重试一次
                if (!report.passed) {
                    val advice = report.issues.joinToString("；")
                    raw = cloud.generateWithAdvice(scene, advice, settings)
                    report = validator.validate(raw)
                }

                val poemLines = validator.extractLines(raw)
                val created = PoemCardData(
                    title = "今日小诗",
                    author = "AI 化用·取古意",
                    content = poemLines.joinToString("\n").ifBlank { raw },
                    source = "原创",
                    reason = if (best != null) "参考《${best.poem.title}》的意象，写今日情景" else "按今日情景而作",
                    metrics = report.summary
                )
                return DualPoemResult(ancientCard, created, scene.summary, true, library.poems.size, report.passed)
            } catch (e: Exception) {
                val fallback = buildCoupletCard(matches, "云端暂不可用，已用集句代替：${e.message ?: ""}")
                return DualPoemResult(ancientCard, fallback, scene.summary, false, library.poems.size, false)
            }
        }

        val fallback = buildCoupletCard(matches, "未配置云端模型，已用集句代替")
        return DualPoemResult(ancientCard, fallback, scene.summary, false, library.poems.size, false)
    }

    private fun buildCoupletCard(matches: List<LibraryMatch>, reason: String): PoemCardData {
        val (firstLine, secondLine) = matcher.buildCouplet(matches)
        return PoemCardData(
            title = "今日集句",
            author = "集古人句",
            content = "$firstLine\n$secondLine",
            source = "集句",
            reason = reason
        )
    }
}
