package com.example.shijian.domain

import com.example.shijian.data.AncientPoem
import com.example.shijian.data.PoemLibrary

data class MatchResult(
    val poem: AncientPoem,
    val score: Int,
    val reasons: List<String>
)

class PoemMatcher {

    /** 从大诗库按标签召回后打分排序 */
    fun rankFromLibrary(
        scene: SceneTags,
        library: PoemLibrary,
        recentAuthors: Set<String>,
        preferredPoet: String,
        limit: Int = 5
    ): List<LibraryMatch> {
        val candidates = library.queryByTags(scene.imagery + scene.themes, scene.emotions)
        return candidates.map { scoreLibraryPoem(it, scene, recentAuthors, preferredPoet) }
            .sortedByDescending { it.score }
            .take(limit)
    }

    /** 对「正文关键词检索」得到的真实古诗打分排序 */
    fun rankLiteral(
        candidates: List<PoemLibrary.Poem>,
        scene: SceneTags,
        recentAuthors: Set<String>,
        preferredPoet: String,
        limit: Int = 5
    ): List<LibraryMatch> {
        return candidates.map { scoreLibraryPoem(it, scene, recentAuthors, preferredPoet) }
            .sortedByDescending { it.score }
            .take(limit)
    }

    fun buildCouplet(matches: List<LibraryMatch>): Pair<String, String> {
        val first = matches.getOrNull(0)?.poem
        val second = matches.getOrNull(1)?.poem ?: first
        val firstLine = first?.lines?.getOrNull(0)?.trim().orEmpty().ifBlank { "山光悦鸟性，" }
        val secondLine = second?.lines?.let { it.getOrNull(it.size / 2) }?.trim().orEmpty().ifBlank { "潭影空人心。" }
        return firstLine to secondLine
    }

    /** 保留旧接口（兼容小诗库） */
    fun rank(
        scene: SceneTags,
        poems: List<AncientPoem>,
        recentAuthors: Set<String>,
        preferredPoet: String,
        limit: Int = 5
    ): List<MatchResult> {
        return poems.map { scorePoem(it, scene, recentAuthors, preferredPoet) }
            .sortedByDescending { it.score }
            .take(limit)
    }

    private fun scoreLibraryPoem(
        poem: PoemLibrary.Poem,
        scene: SceneTags,
        recentAuthors: Set<String>,
        preferredPoet: String
    ): LibraryMatch {
        var score = 0
        val reasons = mutableListOf<String>()

        val sharedImagery = poem.tags intersect scene.imagery
        if (sharedImagery.isNotEmpty()) {
            score += sharedImagery.size * 3
            reasons.add("意象相合：${sharedImagery.joinToString("、")}")
        }
        val sharedEmotion = poem.tags.intersect(scene.emotions) + setOf(poem.emotion).intersect(scene.emotions)
        if (sharedEmotion.isNotEmpty()) {
            score += sharedEmotion.size * 3
            reasons.add("情感相合：${sharedEmotion.joinToString("、")}")
        }
        val sharedTheme = poem.tags intersect scene.themes
        if (sharedTheme.isNotEmpty()) {
            score += sharedTheme.size * 2
            reasons.add("题材相合：${sharedTheme.joinToString("、")}")
        }
        // 短诗优先（更贴合卡片体验）
        if (poem.lines.size in 2..4) score += 2
        if (preferredPoet.isNotBlank() && poem.author.contains(preferredPoet)) {
            score += 4
            reasons.add("恰是你偏爱的${poem.author}")
        }
        if (recentAuthors.contains(poem.author)) {
            score -= 4
            reasons.add("近期出现过，暂降权")
        }
        return LibraryMatch(poem, score, reasons)
    }

    private fun scorePoem(
        poem: AncientPoem,
        scene: SceneTags,
        recentAuthors: Set<String>,
        preferredPoet: String
    ): MatchResult {
        var score = 0
        val reasons = mutableListOf<String>()
        val sharedImagery = poem.tags intersect scene.imagery
        if (sharedImagery.isNotEmpty()) {
            score += sharedImagery.size * 2
            reasons.add("意象相合：${sharedImagery.joinToString("、")}")
        }
        val sharedEmotion = poem.tags.intersect(scene.emotions) + setOf(poem.emotion).intersect(scene.emotions)
        if (sharedEmotion.isNotEmpty()) {
            score += sharedEmotion.size * 2
            reasons.add("情感相合：${sharedEmotion.joinToString("、")}")
        }
        val sharedTheme = poem.tags intersect scene.themes
        if (sharedTheme.isNotEmpty()) {
            score += sharedTheme.size
            reasons.add("题材相合：${sharedTheme.joinToString("、")}")
        }
        if (preferredPoet.isNotBlank() && poem.author.contains(preferredPoet, ignoreCase = true)) {
            score += 2
            reasons.add("恰是你偏爱的${poem.author}")
        }
        if (recentAuthors.contains(poem.author)) {
            score -= 3
            reasons.add("近期出现过，暂降权")
        }
        return MatchResult(poem, score, reasons)
    }
}

data class LibraryMatch(
    val poem: PoemLibrary.Poem,
    val score: Int,
    val reasons: List<String>
)
