package com.example.shijian.domain

import com.example.shijian.data.AncientPoem

data class MatchResult(
    val poem: AncientPoem,
    val score: Int,
    val reasons: List<String>
)

class PoemMatcher {

    fun rank(
        scene: SceneTags,
        poems: List<AncientPoem>,
        recentAuthors: Set<String>,
        preferredPoet: String,
        limit: Int = 5
    ): List<MatchResult> {
        return poems.map { poem -> scorePoem(poem, scene, recentAuthors, preferredPoet) }
            .sortedByDescending { it.score }
            .take(limit)
    }

    fun buildCouplet(matches: List<MatchResult>): Pair<String, String> {
        val first = matches.getOrNull(0)?.poem
        val second = matches.getOrNull(1)?.poem ?: first
        val firstLine = first?.lines?.getOrNull(0)?.trim().orEmpty().ifBlank { "山光悦鸟性，" }
        val secondLine = second?.lines?.getOrNull(2)?.trim().orEmpty().ifBlank { "潭影空人心。" }
        return firstLine to secondLine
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
