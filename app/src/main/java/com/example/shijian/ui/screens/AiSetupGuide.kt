package com.example.shijian.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * 内置「免费云端 AI 作诗」图文教程。
 * 以纯文字分步说明，指导用户获取免费 API Key 并填入设置。
 */
@Composable
fun AiSetupGuide(modifier: Modifier = Modifier) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "免费云端 AI 作诗 · 配置教程",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(text = if (expanded) "收起 ▲" else "展开 ▼", style = MaterialTheme.typography.bodySmall)
            }

            if (expanded) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    GuideStep("为什么要配置？", """
                        不配置也能用：App 会优先从古人诗库里按情景匹配原句，第二张卡自动变成「集句」。
                        配置云端 AI 后，第二张卡会变成真正为你即兴创作的原创诗，并经过平仄、押韵、字数的格律校验；不合格会自动重写，仍不合格才回退为集句。
                        下面以「智谱 GLM-4-Flash」为例，它是永久免费的模型，无需付费即可体验。
                    """.trimIndent())

                    GuideStep("第一步：注册并拿到免费 API Key", """
                        1. 用浏览器打开：https://open.bigmodel.cn
                        2. 点击右上角注册/登录（可用手机号）。
                        3. 登录后进入「控制台」→ 左侧「API Key 管理」。
                        4. 点击「添加新的 API Key」，复制生成的一串密钥。
                        提示：GLM-4-Flash 型号长期免费，个人日常使用基本不产生费用；具体额度以平台公告为准。
                    """.trimIndent())

                    GuideStep("第二步：在本 App 里填入", """
                        回到本页「云端作诗」区域，按顺序填写：
                        • Base URL：https://open.bigmodel.cn/api/paas/v4/
                        • API Key：粘贴刚才复制的密钥
                        • 模型名：glm-4-flash
                        • 偏爱的诗人（可选）：如 李白 / 杜甫 / 苏轼，会让 AI 模仿其风格
                        填好后点「保存设置」，出现「已保存」提示即成功。
                    """.trimIndent())

                    GuideStep("第三步：生成一首试试", """
                        到「今日」页写下遭遇与屏幕时长，点「生成诗笺」。
                        若第二张卡的来源显示「原创」，说明云端 AI 已生效；若显示「集句」，多半是网络不通或 Key 未填对，请检查后再试。
                    """.trimIndent())

                    GuideStep("其他免费/低价备选", """
                        • 火山方舟·豆包：https://console.volcengine.com/ark
                          Base URL：https://ark.cn-beijing.volces.com/api/v3/
                          需先创建「推理接入点」，模型名填该接入点 ID。
                        • 阿里百炼·通义千问：https://dashscope.console.aliyun.com
                          Base URL：https://dashscope.aliyuncs.com/compatible-mode/v1/
                          新用户通常有免费额度，模型名如 qwen-plus。
                        两者接口均与 OpenAI 兼容，填法与上面一致，额度以各自控制台为准。
                    """.trimIndent())

                    GuideStep("隐私与费用说明", """
                        • 你的 API Key 只保存在本机，App 不会上传到任何第三方服务器。
                        • 生成时仅把你填写的文字与情景发送给所配置的模型服务商。
                        • 不填 Key 也完全可用，只是没有 AI 原创卡；所有功能不会因此受限。
                        • 免费额度、速率限制由服务商决定，若请求频繁被拒，请稍后再试或查看平台控制台。
                    """.trimIndent())
                }
            }
        }
    }
}

@Composable
private fun GuideStep(title: String, body: String) {
    Column(Modifier.padding(top = 10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(text = body, style = MaterialTheme.typography.bodySmall)
    }
}
