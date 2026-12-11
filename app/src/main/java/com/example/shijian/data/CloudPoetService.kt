package com.example.shijian.data

import com.example.shijian.domain.SceneTags
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class CloudPoetService(private val settingsStore: SettingsStore) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun isConfigured(): Boolean = settingsStore.load().apiKey.isNotBlank()

    /** 带格律修改意见的二次生成 */
    suspend fun generateWithAdvice(
        scene: SceneTags,
        advice: String,
        settings: GenerationSettings
    ): String = withContext(Dispatchers.IO) {
        val extra = """
            ${scene.summary}
            目标风格：${scene.style}
            上一首的格律问题：$advice
            请重写，严格修正以上格律问题。只输出标题与四句诗，每句 5 或 7 个汉字，二四句末字须同韵部且为平声。
        """.trimIndent()
        call(extra, settings)
    }

    suspend fun generate(
        scene: SceneTags,
        referencePoem: AncientPoem?,
        settings: GenerationSettings
    ): String = withContext(Dispatchers.IO) {
        if (settings.apiKey.isBlank()) {
            throw IllegalStateException("尚未配置云端模型的 API Key")
        }

        val reference = if (referencePoem != null) {
            "参考古人诗句：《${referencePoem.title}》${referencePoem.author}：" +
                referencePoem.lines.joinToString("")
        } else {
            "无参考诗句。"
        }

        val userPrompt = """
            ${scene.summary}
            目标风格：${scene.style}
            $reference
            请写一首贴合今日情景的原创五言或七言绝句，只输出标题与四句诗。
            严格要求：四句，每句恰好 5 或 7 个汉字；第二句和第四句末尾字必须押同一平声韵；
            避免现代词汇，不要解释，不要 Markdown。
        """.trimIndent()
        call(userPrompt, settings)
    }

    private fun call(userPrompt: String, settings: GenerationSettings): String {
        if (settings.apiKey.isBlank()) throw IllegalStateException("尚未配置云端模型的 API Key")

        val systemPrompt = """
            你是一位精通格律的中国古典诗人，只写五言或七言绝句。
            格律要求：四句整齐；二、四句押同一平声韵；句中平仄尽量分明；不用现代词；
            只输出标题与四句正文，不解释，不输出 Markdown。
        """.trimIndent()

        val body = JSONObject().apply {
            put("model", settings.model)
            put("temperature", 0.85)
            put("max_tokens", 400)
            put("stream", false)
            put(
                "messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemPrompt))
                    put(JSONObject().put("role", "user").put("content", userPrompt))
                }
            )
        }.toString()

        val url = settings.baseUrl.trimEnd('/') + "/chat/completions"
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${settings.apiKey}")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        var result = ""
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("云端返回 ${response.code}：$raw")
            }
            val root = JSONObject(raw)
            val content = root.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content", "")
                .orEmpty()
            if (content.isBlank()) throw IllegalStateException("云端没有返回诗句")
            result = content.trim().removePrefix("```").removeSuffix("```").trim()
        }
        return result
    }
}
