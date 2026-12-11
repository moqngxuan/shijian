package com.example.shijian.domain

data class SceneTags(
    val imagery: Set<String>,
    val emotions: Set<String>,
    val themes: Set<String>,
    val style: String,
    val summary: String
)

class SceneExtractor {

    fun extract(
        encounter: String,
        screenMinutes: Int,
        readingNotes: List<String>,
        preferredPoet: String
    ): SceneTags {
        val text = (listOf(encounter) + readingNotes).joinToString(" ")
        val imagery = mutableSetOf<String>()
        val emotions = mutableSetOf<String>()
        val themes = mutableSetOf<String>()

        MODERN_TO_IMAGERY.forEach { (keyword, mapped) ->
            if (text.contains(keyword, ignoreCase = true)) imagery.addAll(mapped)
        }
        MODERN_TO_EMOTION.forEach { (keyword, emotion) ->
            if (text.contains(keyword, ignoreCase = true)) emotions.add(emotion)
        }
        MODERN_TO_THEME.forEach { (keyword, theme) ->
            if (text.contains(keyword, ignoreCase = true)) themes.add(theme)
        }

        when {
            screenMinutes >= 360 -> {
                imagery.addAll(setOf("夜", "灯", "孤", "倦"))
                emotions.add("孤寂")
                themes.add("倦")
            }
            screenMinutes >= 180 -> {
                imagery.addAll(setOf("夜", "倦"))
                emotions.add("孤寂")
            }
            screenMinutes in 0..60 -> {
                imagery.add("闲适")
                emotions.add("闲适")
            }
        }

        val style = when {
            preferredPoet.contains("李白", true) -> "豪放飘逸"
            preferredPoet.contains("杜甫", true) -> "沉郁顿挫"
            preferredPoet.contains("苏轼", true) -> "旷达清朗"
            preferredPoet.contains("纳兰", true) -> "婉约清愁"
            text.contains("庄子", true) || text.contains("陶渊明", true) -> "隐逸淡远"
            else -> "古淡自然"
        }

        val summary = buildString {
            append("今日遭遇：").append(encounter.ifBlank { "未记录" }).append("。")
            append("屏幕使用：").append(screenMinutes).append(" 分钟。")
            if (readingNotes.isNotEmpty()) {
                append("读书感悟：").append(readingNotes.joinToString("；")).append("。")
            }
            append("意象：").append(imagery.joinToString("、").ifBlank { "寻常" }).append("。")
            append("情感：").append(emotions.joinToString("、").ifBlank { "平淡" }).append("。")
        }

        return SceneTags(imagery, emotions, themes, style, summary)
    }

    private companion object {
        val MODERN_TO_IMAGERY = mapOf(
            "雨" to setOf("雨"),
            "下雨" to setOf("雨"),
            "加班" to setOf("夜", "灯", "孤", "倦"),
            "晚归" to setOf("夜", "归", "灯"),
            "熬夜" to setOf("夜", "灯", "倦"),
            "地铁" to setOf("客", "途"),
            "公交" to setOf("客", "途"),
            "会议" to setOf("俗", "客"),
            "手机" to setOf("灯", "夜"),
            "屏幕" to setOf("灯", "夜"),
            "刷" to setOf("倦", "夜"),
            "累" to setOf("倦"),
            "疲惫" to setOf("倦"),
            "孤独" to setOf("孤"),
            "一个人" to setOf("孤"),
            "想念" to setOf("思念", "怀人"),
            "朋友" to setOf("故人"),
            "别离" to setOf("送别", "别"),
            "月" to setOf("月"),
            "雪" to setOf("雪"),
            "秋" to setOf("秋"),
            "黄昏" to setOf("黄昏"),
            "舟" to setOf("舟"),
            "山" to setOf("山"),
            "庄子" to setOf("隐逸", "闲适"),
            "陶渊明" to setOf("田园", "隐逸"),
            "苏轼" to setOf("旷达"),
            "李白" to setOf("月", "酒"),
            "杜甫" to setOf("忧", "泪")
        )

        val MODERN_TO_EMOTION = mapOf(
            "开心" to "喜悦",
            "高兴" to "喜悦",
            "快乐" to "喜悦",
            "累" to "孤寂",
            "疲惫" to "孤寂",
            "孤独" to "孤寂",
            "想念" to "思念",
            "思念" to "思念",
            "难过" to "愁绪",
            "伤心" to "哀伤",
            "愁" to "愁绪",
            "焦虑" to "愁绪",
            "释然" to "旷达"
        )

        val MODERN_TO_THEME = mapOf(
            "庄子" to "隐逸",
            "陶渊明" to "田园",
            "归隐" to "隐逸",
            "读书" to "闲适",
            "送别" to "送别",
            "故乡" to "思乡",
            "想家" to "思乡",
            "旅行" to "山水"
        )
    }
}
