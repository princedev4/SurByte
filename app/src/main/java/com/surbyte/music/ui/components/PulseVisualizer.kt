package com.surbyte.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * SURBYTE PULSE: Battery-friendly music-reactive multi-bar waveform visualizer.
 */
@Composable
fun PulseVisualizer(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulsePhase",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
    ) {
        val barCount = 28
        val gap = size.width / (barCount * 2f)
        val barW = gap
        for (i in 0 until barCount) {
            val frac = if (isPlaying) {
                val wave = sin(phase + i * 0.55f) * 0.5f + 0.5f
                val wave2 = sin(phase * 1.4f - i * 0.35f) * 0.5f + 0.5f
                (0.20f + 0.78f * ((wave + wave2) * 0.5f)).coerceIn(0.18f, 1f)
            } else {
                0.22f
            }
            val barH = size.height * frac
            val x = i * (barW + gap)
            val y = (size.height - barH) / 2f
            drawRoundRect(
                color = color.copy(alpha = if (isPlaying) 0.78f else 0.35f),
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }
    }
}
