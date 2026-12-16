package com.example.shijian.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.shijian.data.GenerationSettings
import com.example.shijian.service.OverlayService
import com.example.shijian.service.UsageStatsHelper

@Composable
fun SettingsScreen(
    settings: GenerationSettings,
    onSave: (GenerationSettings) -> Unit,
    libraryLabel: String = "",
    librarySize: Int = 0,
    downloading: Boolean = false,
    downloadProgressMB: Int = 0,
    fullDownloaded: Boolean = false,
    onDownloadFull: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var baseUrl by remember { mutableStateOf(settings.baseUrl) }
    var apiKey by remember { mutableStateOf(settings.apiKey) }
    var model by remember { mutableStateOf(settings.model) }
    var poet by remember { mutableStateOf(settings.preferredPoet) }
    var overlay by remember { mutableStateOf(settings.overlayEnabled) }

    LaunchedEffect(settings) {
        baseUrl = settings.baseUrl
        apiKey = settings.apiKey
        model = settings.model
        poet = settings.preferredPoet
        overlay = settings.overlayEnabled
    }

    val scroll = rememberScrollState()
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(scroll).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("诗库", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (libraryLabel.isBlank()) "诗库加载中…" else "当前：$libraryLabel",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "内置约 4 万首常见诗词，可下载全量库（约 28 万首，26MB）以获得更广的匹配。",
                    style = MaterialTheme.typography.bodySmall
                )
                Button(
                    onClick = onDownloadFull,
                    enabled = !downloading && !fullDownloaded,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        when {
                            fullDownloaded -> "✓ 全量诗库已下载（无需重复下载）"
                            downloading -> "下载中… $downloadProgressMB MB"
                            else -> "下载并切换到全量诗库"
                        }
                    )
                }
                if (fullDownloaded) {
                    Text(
                        "已下载完成，按钮已锁定以防止重复下载。若清除应用数据导致文件丢失，将自动恢复可下载状态。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        AiSetupGuide()

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("云端作诗（OpenAI 兼容）", style = MaterialTheme.typography.titleMedium)
                Text(
                    "免费参考：智谱 GLM-4-Flash（Base: https://open.bigmodel.cn/api/paas/v4/ ，Model: glm-4-flash）；" +
                        "火山方舟豆包（Base: https://ark.cn-beijing.volces.com/api/v3/ ）；" +
                        "阿里百炼（Base: https://dashscope.aliyuncs.com/compatible-mode/v1/ ）。额度以控制台为准。",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Base URL") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("模型名") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = poet,
                    onValueChange = { poet = it },
                    label = { Text("偏爱的诗人（可选）") },
                    placeholder = { Text("李白 / 杜甫 / 苏轼 / 纳兰") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(
                    onClick = {
                        onSave(
                            GenerationSettings(
                                baseUrl = baseUrl,
                                apiKey = apiKey,
                                model = model,
                                preferredPoet = poet,
                                overlayEnabled = overlay,
                                lastPoemTitle = settings.lastPoemTitle,
                                lastPoemLine = settings.lastPoemLine
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("保存设置") }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("权限与桌面宠物", style = MaterialTheme.typography.titleMedium)
                RowSwitch(
                    checked = overlay,
                    label = "开启桌面宠物小友",
                    onCheckedChange = { overlay = it }
                )
                Text(
                    "开启后，小友会常驻桌面：待机时轻轻呼吸、眨眼，轻点它切换表情并说俏皮话，长按可朗读今日诗笺；按住拖动可换位置。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { openOverlaySettings(context) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (OverlayService.hasOverlayPermission(context)) "悬浮窗权限：已开启" else "去开启悬浮窗权限") }
                Button(
                    onClick = { openUsageSettings(context) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (UsageStatsHelper.hasPermission(context)) "使用情况访问：已开启" else "去开启使用情况访问") }
                Text(
                    "悬浮窗需要「显示在其他应用上层」权限；屏幕时长需要「使用情况访问」权限。国产 ROM 可能还有第二套开关，请一并打开。",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun RowSwitch(
    checked: Boolean,
    label: String,
    onCheckedChange: (Boolean) -> Unit
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun openOverlaySettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

private fun openUsageSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}
