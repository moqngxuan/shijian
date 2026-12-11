package com.example.shijian.domain

import com.example.shijian.data.AncientPoem
import com.example.shijian.data.CloudPoetService
import com.example.shijian.data.DailyEntry
import com.example.shijian.data.GenerationSettings
import com.example.shijian.data.PoemCatalog
import com.example.shijian.data.ReadingNote

data class PoemCardData(
    val title: String,
    val author: String,
    val content: String,
    val source: String,
    val reason: String
)

data class DualPoemResult(
    val ancient: PoemCardData,
    val created: PoemCardData,
    val sceneSummary: String,
    val usedCloud: Boolean
)

class PoemGenerator(
    private val catalog: PoemCatalog,
    private val extractor: SceneExtractor,
    private val matcher: PoemMatcher,
    private val cloud: CloudPoetService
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

        val matches = matcher.rank(
            scene = scene,
            poems = catalog.poems,
            recentAuthors = recentAuthors,
            preferredPoet = settings.preferredPoet
        )

        val best = matches.first()
        val ancientCard = PoemCardData(
            title = best.poem.title,
            author = "${best.poem.dynasty}·${best.poem.author}",
            content = best.poem.lines.joinToString("\n"),
            source = "原句",
            reason = best.reasons.joinToString("；").ifBlank { "今日气息相近" }
        )

        if (cloud.isConfigured() && settings.apiKey.isNotBlank()) {
            try {
                val poem = cloud.generate(scene, best.poem, settings)
                val created = PoemCardData(
                    title = "今日小诗",
                    author = "AI 化用·取古意",
                    content = poem,
                    source = "原创",
                    reason = "参考《${best.poem.title}》的意象，写今日情景"
                )
                return DualPoemResult(ancientCard, created, scene.summary, true)
            } catch (e: Exception) {
                val fallback = buildCoupletCard(matches, "云端暂不可用，已用集句代替：${e.message ?: ""}")
                return DualPoemResult(ancientCard, fallback, scene.summary, false)
            }
        }

        val fallback = buildCoupletCard(matches, "未配置云端模型，已用集句代替")
        return DualPoemResult(ancientCard, fallback, scene.summary, false)
    }

    private fun buildCoupletCard(matches: List<MatchResult>, reason: String): PoemCardData {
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
