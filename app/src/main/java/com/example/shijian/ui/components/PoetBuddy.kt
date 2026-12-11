package com.example.shijian.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

@Composable
fun PoetBuddy(
    modifier: Modifier = Modifier,
    mood: BuddyMood = BuddyMood.CALM
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val scale = minOf(w, h)

        val skin = Color(0xFFFFE0B2)
        val hair = Color(0xFF3E2723)
        val robe = Color(0xFF6750A4)
        val ink = Color(0xFF3F2E1E)

        // body / robe
        drawRoundRect(
            color = robe,
            topLeft = Offset(w * 0.26f, h * 0.56f),
            size = Size(w * 0.48f, h * 0.36f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(scale * 0.12f)
        )

        // head
        drawCircle(color = skin, radius = scale * 0.27f, center = Offset(w * 0.5f, h * 0.34f))

        // hair cap
        drawArc(
            color = hair,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.23f, h * 0.07f),
            size = Size(w * 0.54f, h * 0.38f)
        )

        // top knot
        drawCircle(color = hair, radius = scale * 0.07f, center = Offset(w * 0.5f, h * 0.07f))

        // eyes
        val eyeY = h * 0.35f
        val eyeOffset = w * 0.09f
        when (mood) {
            BuddyMood.HAPPY -> {
                drawArc(Color(0xFF4E342E), 200f, 140f, false, Offset(w * 0.5f - eyeOffset - scale * 0.03f, eyeY - scale * 0.02f), Size(scale * 0.06f, scale * 0.06f))
                drawArc(Color(0xFF4E342E), 200f, 140f, false, Offset(w * 0.5f + eyeOffset - scale * 0.03f, eyeY - scale * 0.02f), Size(scale * 0.06f, scale * 0.06f))
            }
            else -> {
                drawCircle(ink, radius = scale * 0.018f, center = Offset(w * 0.5f - eyeOffset, eyeY))
                drawCircle(ink, radius = scale * 0.018f, center = Offset(w * 0.5f + eyeOffset, eyeY))
            }
        }

        // blush
        drawCircle(Color(0xFFFF8A80).copy(alpha = 0.45f), radius = scale * 0.035f, center = Offset(w * 0.5f - eyeOffset * 1.5f, eyeY + scale * 0.06f))
        drawCircle(Color(0xFFFF8A80).copy(alpha = 0.45f), radius = scale * 0.035f, center = Offset(w * 0.5f + eyeOffset * 1.5f, eyeY + scale * 0.06f))

        // mouth
        when (mood) {
            BuddyMood.HAPPY -> drawArc(Color(0xFF8D4E3D), 0f, 180f, false, Offset(w * 0.47f, eyeY + scale * 0.06f), Size(scale * 0.06f, scale * 0.04f))
            BuddyMood.TIRED -> drawLine(Color(0xFF8D4E3D), Offset(w * 0.47f, eyeY + scale * 0.08f), Offset(w * 0.53f, eyeY + scale * 0.08f), strokeWidth = scale * 0.012f)
            BuddyMood.CALM -> drawCircle(Color(0xFF8D4E3D), radius = scale * 0.012f, center = Offset(w * 0.5f, eyeY + scale * 0.075f))
        }

        // little scroll in hand
        drawLine(
            color = Color(0xFFFFF8E1),
            start = Offset(w * 0.76f, h * 0.62f),
            end = Offset(w * 0.76f, h * 0.84f),
            strokeWidth = scale * 0.07f
        )
    }
}

enum class BuddyMood { CALM, HAPPY, TIRED }
