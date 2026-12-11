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

    suspend fun generate(
        scene: SceneTags,
        referencePoem: AncientPoem?,
        settings: GenerationSettings
    ): String = withContext(Dispatchers.IO) {
        if (settings.apiKey.isBlank()) {
            throw IllegalStateException("尚未配置云端模型的 API Key")
        }

        val systemPrompt = """
            你是一位精通格律的中国古典诗人。只写一首五言或七言绝句。
            要求：有标题和四句正文；不出现现代词汇；不解释；不输出 Markdown；风格古淡自然。
        """.trimIndent()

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
            请写一首贴合今日情景的原创绝句，只输出标题与四句诗。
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
            content.trim().removePrefix("```").removeSuffix("```").trim()
        }
    }
}
