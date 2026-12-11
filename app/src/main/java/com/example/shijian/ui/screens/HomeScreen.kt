package com.example.shijian.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.shijian.ui.MainUiState
import com.example.shijian.ui.components.BuddyMood
import com.example.shijian.ui.components.PoetBuddy

@Composable
fun HomeScreen(
    state: MainUiState,
    onEncounterChange: (String) -> Unit,
    onScreenMinutesChange: (String) -> Unit,
    onSave: () -> Unit,
    onGenerate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PoetBuddy(
                modifier = Modifier.size(88.dp),
                mood = if (state.screenMinutes > 180) BuddyMood.TIRED else BuddyMood.CALM
            )
            Spacer(Modifier.size(12.dp))
            Column {
                Text("今天想让谁替你说话？", style = MaterialTheme.typography.titleLarge)
                Text(
                    "记下遭遇与屏幕时长，小友会去翻古人的诗笺。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.encounter,
                    onValueChange = onEncounterChange,
                    label = { Text("今日遭遇") },
                    placeholder = { Text("例：加班到很晚，回家路上淋了雨") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
                OutlinedTextField(
                    value = state.screenMinutes.toString(),
                    onValueChange = onScreenMinutesChange,
                    label = { Text("今日屏幕使用（分钟）") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = onSave) { Text("保存今日") }
                    Button(onClick = onGenerate, enabled = !state.isGenerating) {
                        Text(if (state.isGenerating) "生成中…" else "生成诗笺")
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("双轨小提示", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    "「原句」来自古人，带出处；「原创/集句」由云端 AI 或古人句拼成。\n若未配置云端，第二张卡会自动变成集句，体验不会中断。",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif)
                )
            }
        }
    }
}
