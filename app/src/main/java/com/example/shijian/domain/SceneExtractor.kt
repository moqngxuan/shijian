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
        // 直接命中诗意词库的字词，同时作为意象参与标签召回
        imagery.addAll(literalKeywords(text))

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

    /**
     * 从任意文字中提取「诗意关键词」，用于直接在诗库正文中检索真实古诗。
     * 只有命中常见意象/情感词表的词才会被保留，尽量避免口语噪音。
     */
    fun literalKeywords(text: String): Set<String> {
        if (text.isBlank()) return emptySet()
        val found = mutableSetOf<String>()
        POETIC_WORDS.forEach { word ->
            if (text.contains(word, ignoreCase = true)) found.add(word)
        }
        return found
    }

    private companion object {
        val MODERN_TO_IMAGERY = mapOf(
            "雨" to setOf("雨"), "下雨" to setOf("雨"), "大雨" to setOf("雨", "风"),
            "加班" to setOf("夜", "灯", "孤", "倦"), "晚归" to setOf("夜", "归", "灯"),
            "熬夜" to setOf("夜", "灯", "倦"), "通宵" to setOf("夜", "灯", "倦"),
            "地铁" to setOf("客", "途"), "公交" to setOf("客", "途"), "通勤" to setOf("客", "途"),
            "会议" to setOf("俗", "客"), "上班" to setOf("俗", "客"), "打工" to setOf("俗", "客"),
            "手机" to setOf("灯", "夜"), "屏幕" to setOf("灯", "夜"),
            "刷" to setOf("倦", "夜"), "累" to setOf("倦"), "疲惫" to setOf("倦"),
            "孤独" to setOf("孤"), "一个人" to setOf("孤"), "独处" to setOf("孤", "独"),
            "想念" to setOf("思念", "怀人"), "思念" to setOf("思念", "怀人"),
            "朋友" to setOf("故人"), "老友" to setOf("故人"),
            "别离" to setOf("送别", "别"), "分别" to setOf("送别", "别"), "告别" to setOf("送别", "别"),
            "月" to setOf("月"), "月亮" to setOf("月", "明月"), "明月" to setOf("月", "明月"),
            "雪" to setOf("雪"), "下雪" to setOf("雪"), "秋" to setOf("秋"), "秋天" to setOf("秋"),
            "春" to setOf("春"), "春天" to setOf("春"), "夏" to setOf("夏"), "冬天" to setOf("冬"),
            "黄昏" to setOf("黄昏"), "夕阳" to setOf("黄昏", "夕阳"), "落日" to setOf("夕阳"),
            "日出" to setOf("日"), "清晨" to setOf("晨"), "早晨" to setOf("晨"),
            "舟" to setOf("舟"), "船" to setOf("舟"), "山" to setOf("山"), "爬山" to setOf("山"),
            "水" to setOf("水"), "海" to setOf("海"), "江" to setOf("江"), "河" to setOf("河"),
            "花" to setOf("花"), "开花" to setOf("花"), "落花" to setOf("花", "落花"),
            "风" to setOf("风"), "吹风" to setOf("风"), "云" to setOf("云"),
            "酒" to setOf("酒"), "喝酒" to setOf("酒"), "醉" to setOf("酒", "醉"),
            "梦" to setOf("梦"), "做梦" to setOf("梦"), "做梦" to setOf("梦"),
            "镜子" to setOf("镜"), "头发" to setOf("发"), "白发" to setOf("发", "老"),
            "雁" to setOf("雁"), "大雁" to setOf("雁"), "蝉" to setOf("蝉"), "柳" to setOf("柳"),
            "故乡" to setOf("故乡", "归"), "家乡" to setOf("故乡", "归"), "想家" to setOf("故乡", "归"),
            "田园" to setOf("田园", "闲适"), "隐居" to setOf("隐逸", "闲适"),
            "庄子" to setOf("隐逸", "闲适"), "陶渊明" to setOf("田园", "隐逸"),
            "苏轼" to setOf("旷达"), "李白" to setOf("月", "酒"), "杜甫" to setOf("忧", "泪"),
            "边塞" to setOf("边塞", "沙场"), "战场" to setOf("沙场", "战争"),
            "爱情" to setOf("情", "相思"), "恋爱" to setOf("情", "相思"), "爱人" to setOf("情", "相思"),
            "孩子" to setOf("童"), "儿童" to setOf("童"), "老人" to setOf("老")
        )

        val MODERN_TO_EMOTION = mapOf(
            "开心" to "喜悦", "高兴" to "喜悦", "快乐" to "喜悦", "欢喜" to "喜悦",
            "笑" to "喜悦", "幸福" to "喜悦",
            "累" to "孤寂", "疲惫" to "孤寂", "孤独" to "孤寂", "寂寞" to "孤寂",
            "想念" to "思念", "思念" to "思念", "怀人" to "思念",
            "难过" to "愁绪", "伤心" to "哀伤", "悲伤" to "哀伤", "哭" to "哀伤",
            "愁" to "愁绪", "忧郁" to "愁绪", "焦虑" to "愁绪", "烦" to "愁绪",
            "释然" to "旷达", "看开" to "旷达", "豁达" to "旷达",
            "愤怒" to "愤懑", "生气" to "愤懑", "不平" to "愤懑",
            "感动" to "感怀", "感慨" to "感怀", "怀古" to "感怀",
            "平静" to "闲适", "放松" to "闲适", "悠闲" to "闲适"
        )

        val MODERN_TO_THEME = mapOf(
            "庄子" to "隐逸", "陶渊明" to "田园", "归隐" to "隐逸",
            "读书" to "闲适", "看书" to "闲适", "送别" to "送别",
            "故乡" to "思乡", "家乡" to "思乡", "想家" to "思乡",
            "旅行" to "山水", "旅游" to "山水", "爬山" to "山水", "风景" to "山水",
            "喝酒" to "饮酒", "聚会" to "宴饮", "中秋" to "望月", "春节" to "除夜",
            "清明" to "清明", "重阳" to "重阳", "边塞" to "边塞"
        )

        /** 古诗高频意象/情感词：用于把简单描述直接定位到真实诗句 */
        val POETIC_WORDS = listOf(
            "明月", "月光", "明月光", "月", "故乡", "家乡", "思乡", "怀人", "相思",
            "故人", "送别", "离别", "别离", "相逢", "相见", "孤独", "寂寞", "孤", "独",
            "酒", "醉", "杯", "愁", "泪", "梦", "归", "客", "途", "夜", "灯", "黄昏",
            "夕阳", "落日", "晨", "春", "夏", "秋", "冬", "风", "雨", "雪", "云", "霜",
            "花", "落花", "柳", "雁", "蝉", "舟", "山", "水", "江", "河", "海", "湖",
            "田园", "南山", "东篱", "菊", "梅", "竹", "松", "莲", "楼", "亭", "桥",
            "镜", "白发", "发", "童", "沙场", "边塞", "战", "怀古", "兴亡", "闲适"
        )
    }
}
