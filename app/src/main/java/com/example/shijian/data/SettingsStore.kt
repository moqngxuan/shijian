package com.example.shijian.data

import android.content.Context

data class GenerationSettings(
    val baseUrl: String = "https://open.bigmodel.cn/api/paas/v4/",
    val apiKey: String = "",
    val model: String = "glm-4-flash",
    val preferredPoet: String = "",
    val overlayEnabled: Boolean = false,
    val lastPoemTitle: String = "",
    val lastPoemLine: String = "",
    val fullCatalogDownloaded: Boolean = false
)

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("shijian_settings", Context.MODE_PRIVATE)

    fun load(): GenerationSettings = GenerationSettings(
        baseUrl = prefs.getString(KEY_BASE_URL, "https://open.bigmodel.cn/api/paas/v4/") ?: "https://open.bigmodel.cn/api/paas/v4/",
        apiKey = prefs.getString(KEY_API_KEY, "") ?: "",
        model = prefs.getString(KEY_MODEL, "glm-4-flash") ?: "glm-4-flash",
        preferredPoet = prefs.getString(KEY_POET, "") ?: "",
        overlayEnabled = prefs.getBoolean(KEY_OVERLAY, false),
        lastPoemTitle = prefs.getString(KEY_LAST_TITLE, "") ?: "",
        lastPoemLine = prefs.getString(KEY_LAST_LINE, "") ?: "",
        fullCatalogDownloaded = prefs.getBoolean(KEY_FULL_DOWNLOADED, false)
    )

    fun save(settings: GenerationSettings) {
        val base = settings.baseUrl.trim().ifBlank { "https://open.bigmodel.cn/api/paas/v4/" }
        prefs.edit()
            .putString(KEY_BASE_URL, base.trimEnd('/') + "/")
            .putString(KEY_API_KEY, settings.apiKey.trim())
            .putString(KEY_MODEL, settings.model.trim())
            .putString(KEY_POET, settings.preferredPoet.trim())
            .putBoolean(KEY_OVERLAY, settings.overlayEnabled)
            .putString(KEY_LAST_TITLE, settings.lastPoemTitle)
            .putString(KEY_LAST_LINE, settings.lastPoemLine)
            .putBoolean(KEY_FULL_DOWNLOADED, settings.fullCatalogDownloaded || prefs.getBoolean(KEY_FULL_DOWNLOADED, false))
            .apply()
    }

    fun saveLastPoem(title: String, line: String) {
        val current = load()
        save(current.copy(lastPoemTitle = title, lastPoemLine = line))
    }

    /** 标记全量诗库已下载，之后不再重复下载 */
    fun markFullCatalogDownloaded() {
        prefs.edit().putBoolean(KEY_FULL_DOWNLOADED, true).apply()
    }

    private companion object {
        const val KEY_BASE_URL = "base_url"
        const val KEY_API_KEY = "api_key"
        const val KEY_MODEL = "model"
        const val KEY_POET = "preferred_poet"
        const val KEY_OVERLAY = "overlay_enabled"
        const val KEY_LAST_TITLE = "last_poem_title"
        const val KEY_LAST_LINE = "last_poem_line"
        const val KEY_FULL_DOWNLOADED = "full_catalog_downloaded"
    }
}
