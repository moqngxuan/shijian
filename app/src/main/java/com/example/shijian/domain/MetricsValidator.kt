package com.example.shijian.domain

import android.content.Context
import org.json.JSONObject
import kotlin.math.abs

/**
 * 格律校验器：基于平水韵字表，校验平仄、押韵、字数。
 * 用于云端生成诗的质检；不通过则触发重生成或回退到集句。
 */
class MetricsValidator(context: Context) {

    private val toneMap = mutableMapOf<Char, String>()   // 字 -> 平/仄
    private val rhymeMap = mutableMapOf<Char, String>()   // 字 -> 韵部

    init {
        try {
            val json = JSONObject(context.assets.open("pingze.json").bufferedReader().readText())
            val tone = json.getJSONObject("tone")
            tone.keys().forEach { key -> toneMap[key[0]] = tone.getString(key) }
            val rhyme = json.getJSONObject("rhyme")
            rhyme.keys().forEach { key -> rhymeMap[key[0]] = rhyme.getString(key) }
        } catch (_: Exception) {
        }
    }

    data class Report(
        val passed: Boolean,
        val score: Int,
        val form: String,
        val issues: List<String>,
        val rhymeChar: String
    ) {
        val summary: String
            get() = if (passed) "格律合格（$form·${score}分）" else "格律待修：${issues.firstOrNull() ?: "不合格"}"
    }

    /** 从模型输出里抽取四句诗（去标题、去标点、去 markdown） */
    fun extractLines(raw: String): List<String> {
        val cleaned = raw.trim()
            .removePrefix("```").removeSuffix("```").trim()
            .lines().map { it.trim() }
            .filter { it.isNotBlank() }
        // 取含中文且长度合适的行，最多 4 句
        val candidates = cleaned.filter { line ->
            val han = line.count { it in '\u4e00'..'\u9fff' }
            han in 4..12 && !line.all { it in '一'..'十' }
        }
        return candidates.take(4)
    }

    fun validate(raw: String): Report {
        val lines = extractLines(raw)
        if (lines.size < 4) {
            return Report(false, 0, "未知", listOf("未识别出四句诗"), "")
        }

        // 逐句提取纯汉字
        val hanLines = lines.map { line -> line.filter { it in '\u4e00'..'\u9fff' } }
        val lengths = hanLines.map { it.length }
        val form = when {
            lengths.all { it == 5 } -> "五绝"
            lengths.all { it == 7 } -> "七绝"
            lengths.all { it == 5 || it == 7 } -> "杂言"
            else -> "乱句"
        }

        var score = 100
        val issues = mutableListOf<String>()
        if (form == "乱句") {
            return Report(false, 30, form, listOf("句式不整：${lengths.joinToString("/")}"), "")
        }

        // 1) 押韵校验：第 2、4 句末字应为平声且同韵部
        val end2 = hanLines.getOrNull(1)?.lastOrNull()
        val end4 = hanLines.getOrNull(3)?.lastOrNull()
        var rhymeChar = ""
        if (end2 != null && end4 != null) {
            rhymeChar = end2.toString()
            val t2 = toneOf(end2)
            val t4 = toneOf(end4)
            if (t2 == "平" && t4 == "平") {
                val r2 = rhymeOf(end2)
                val r4 = rhymeOf(end4)
                if (r2.isNotEmpty() && r4.isNotEmpty() && r2 == r4) {
                    // 押韵合格
                } else if (r2.isNotEmpty() && r4.isNotEmpty() && r2 != r4) {
                    score -= 30
                    issues.add("韵部不合：$rhymeChar(${r2}) 与 $end4(${r4}) 不同韵")
                } else {
                    score -= 10
                    issues.add("韵字未收录于平水韵，无法严格校验")
                }
            } else {
                score -= 25
                issues.add("韵脚非平声：${listOfNotNull(t2, t4).joinToString("/")}")
            }
        }

        // 2) 平仄校验：检查每句末尾字的平仄是否符合绝句交替规律
        //    绝句正格：句末依次 仄-平-仄-平（首句可押韵则为平）
        val endTones = hanLines.map { toneOf(it.last()) }
        val endPattern = endTones.joinToString("")
        if (endTones.all { it.isNotEmpty() }) {
            // 宽松判定：第2、4句末字须为平（已在押韵校验覆盖）
            // 第3句末字与第2句末字平仄应不同
            if (endTones.size >= 3 && endTones[1].isNotEmpty() && endTones[2].isNotEmpty()
                && endTones[1] == endTones[2]) {
                score -= 12
                issues.add("句末平仄缺少交替（$endPattern）")
            }
        }

        // 3) 句中平仄：检查第二字（五言/七言关键位）是否与对句交替
        //    一三五不论，二四六分明：检查偶数字位置
        val keyPos = 1 // 第二字（index 1）
        if (hanLines.size >= 4 && hanLines.all { it.length > keyPos }) {
            val keyTones = hanLines.map { toneOf(it[keyPos]) }
            if (keyTones.all { it.isNotEmpty() }) {
                for (i in 1 until keyTones.size) {
                    if (keyTones[i] == keyTones[i - 1]) {
                        score -= 6
                        issues.add("第${i + 1}句第二字平仄未与前一句相对")
                        break
                    }
                }
            }
        }

        // 4) 重复字检测（绝句应尽量避免）
        val allChars: List<Char> = hanLines.flatMap { s -> s.toList() }
        val distinctChars = HashSet<Char>()
        val dupChars = StringBuilder()
        for (c in allChars) {
            if (!distinctChars.add(c) && !dupChars.contains(c)) dupChars.append(c)
        }
        if (dupChars.isNotEmpty()) {
            score -= 5
            issues.add("含重复字：${dupChars}")
        }

        val passed = score >= 70 && issues.none { it.startsWith("韵脚非平声") || it.startsWith("句式不整") }
        return Report(passed, score.coerceIn(0, 100), form, issues, rhymeChar)
    }

    private fun toneOf(c: Char): String = toneMap[c] ?: ""
    private fun rhymeOf(c: Char): String = rhymeMap[c] ?: ""
}
