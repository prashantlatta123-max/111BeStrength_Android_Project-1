package com.sarotech.bestrength.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sarotech.bestrength.ui.theme.*

/**
 * Minimal Dumbbell Brand Mark (Pure Black + Olive + White + Blue caps)
 */
@Composable
fun DumbbellLogoMark(size: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Center bar
        drawRoundRect(
            color = TextPrimary,
            topLeft = Offset(w * 0.28f, h * 0.44f),
            size = Size(w * 0.44f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        // Inner plates
        drawRoundRect(
            color = TextPrimary,
            topLeft = Offset(w * 0.24f, h * 0.22f),
            size = Size(w * 0.13f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = TextPrimary,
            topLeft = Offset(w * 0.63f, h * 0.22f),
            size = Size(w * 0.13f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        // Outer Olive plates
        drawRoundRect(
            color = OliveGreen,
            topLeft = Offset(w * 0.11f, h * 0.30f),
            size = Size(w * 0.11f, h * 0.40f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = OliveGreen,
            topLeft = Offset(w * 0.78f, h * 0.30f),
            size = Size(w * 0.11f, h * 0.40f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        // Blue End Caps
        drawRoundRect(
            color = CalmBlue,
            topLeft = Offset(w * 0.03f, h * 0.41f),
            size = Size(w * 0.06f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        drawRoundRect(
            color = CalmBlue,
            topLeft = Offset(w * 0.91f, h * 0.41f),
            size = Size(w * 0.06f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
    }
}

/**
 * Evolving Pocket Trainer Avatar (Levels 1 to 5):
 * Visually grows sharper and more athletic with rank progress.
 */
@Composable
fun PocketTrainerAvatar(rankLevel: Int, size: Dp = 52.dp) {
    val ringColor: Color = when (rankLevel) {
        5 -> RewardPink
        4 -> OliveGreen
        3 -> CalmBlue
        2 -> OliveGreen.copy(alpha = 0.75f)
        else -> CardBorder
    }
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f

        // Background disc
        drawCircle(color = SurfaceElevated, radius = w * 0.48f, center = Offset(cx, h / 2f))
        // Progress rank ring
        drawCircle(
            color = ringColor,
            radius = w * 0.45f,
            center = Offset(cx, h / 2f),
            style = Stroke(width = w * 0.055f)
        )

        // Minimal Athlete Head
        drawCircle(color = TextPrimary, radius = w * 0.11f, center = Offset(cx, h * 0.30f))

        // Torso gets leaner & V-tapered as rankLevel increases (1 -> 5)
        val shoulderHalf = w * (0.14f + rankLevel * 0.014f)
        drawLine(
            color = TextPrimary,
            start = Offset(cx - shoulderHalf, h * 0.48f),
            end = Offset(cx + shoulderHalf, h * 0.48f),
            strokeWidth = w * 0.07f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = TextPrimary,
            start = Offset(cx, h * 0.48f),
            end = Offset(cx, h * 0.74f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round
        )

        // Raised Dumbbell Overhead for Level >= 3, Ready Pose for Level 1-2
        val barY = if (rankLevel >= 3) h * 0.16f else h * 0.60f
        val barColor = if (rankLevel >= 4) RewardPink else OliveGreen
        drawLine(
            color = barColor,
            start = Offset(cx - w * 0.24f, barY),
            end = Offset(cx + w * 0.24f, barY),
            strokeWidth = w * 0.045f,
            cap = StrokeCap.Round
        )
        drawCircle(color = barColor, radius = w * 0.05f, center = Offset(cx - w * 0.24f, barY))
        drawCircle(color = barColor, radius = w * 0.05f, center = Offset(cx + w * 0.24f, barY))
    }
}
