package com.example.shijian.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.shijian.data.PoemHistory
import com.example.shijian.domain.PoemCardData
import com.example.shijian.domain.DualPoemResult

@Composable
fun PoemScreen(
    result: DualPoemResult?,
    history: List<PoemHistory>,
    isGenerating: Boolean,
    onGenerate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Button(onClick = onGenerate, enabled = !isGenerating, modifier = Modifier.fillMaxWidth()) {
            Text(if (isGenerating) "正在生成…" else "再生成一张今日诗笺")
        }

        if (result == null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Text("还没有诗笺", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("回「今日」记下遭遇，再点生成诗笺。", style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            PoemCard(card = result.ancient, tint = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ))
            PoemCard(card = result.created, tint = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ))
            Text("情景摘要：${result.sceneSummary}", style = MaterialTheme.typography.bodySmall)
        }

        if (history.isNotEmpty()) {
            Text("最近收藏", style = MaterialTheme.typography.titleMedium)
            history.take(10).forEach { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${item.title} · ${item.author}", style = MaterialTheme.typography.labelLarge)
                        Text(item.content, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif))
                    }
                }
            }
        }
    }
}

@Composable
private fun PoemCard(
    card: PoemCardData,
    tint: CardColors,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth(), colors = tint) {
        Column(Modifier.padding(20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {}, label = { Text(card.source) })
                Text(card.author, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.height(12.dp))
            Text(card.title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                card.content,
                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Serif)
            )
            Spacer(Modifier.height(12.dp))
            Text("匹配理由：${card.reason}", style = MaterialTheme.typography.bodySmall)
            if (card.metrics.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text("格律：${card.metrics}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
