package com.surbyte.music.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Living, GPU-accelerated radial mesh aura for SurByte.
 * 100% opaque base with silky diffused radial light lobes that gently drift
 * and smoothly crossfade colors whenever the active track changes.
 * Zero hard circle edges — pure ambient frosted-glass illumination.
 */
@Composable
fun MotionAuraBackground(
    accent: Color,
    secondary: Color,
    amoled: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
) {
    val smoothAccent by animateColorAsState(
        targetValue = accent,
        animationSpec = tween(durationMillis = 900, easing = EaseInOutSine),
        label = "auraAccent",
    )
    val smoothSecondary by animateColorAsState(
        targetValue = secondary,
        animationSpec = tween(durationMillis = 900, easing = EaseInOutSine),
        label = "auraSecondary",
    )

    val base = if (amoled) Color.Black else Color(0xFF07070D)
    val transition = rememberInfiniteTransition(label = "auraMotion")

    val driftA by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "driftA",
    )
    val driftB by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "driftB",
    )

    val alphaTop = (if (amoled) 0.24f else 0.42f) * intensity * (if (isPlaying) 1f else 0.78f)
    val alphaMid = (if (amoled) 0.16f else 0.34f) * intensity * (if (isPlaying) 1f else 0.75f)
    val alphaLow = (if (amoled) 0.10f else 0.22f) * intensity

    Box(modifier = modifier.fillMaxSize().background(base)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft top-left diffused glow
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(smoothAccent.copy(alpha = alphaTop), Color.Transparent),
                    center = Offset(w * (0.18f + 0.36f * driftA), h * (0.12f + 0.10f * driftB)),
                    radius = maxOf(w, h) * 0.72f,
                )
            )
            // Soft mid-right secondary diffused glow
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(smoothSecondary.copy(alpha = alphaMid), Color.Transparent),
                    center = Offset(w * (0.82f - 0.30f * driftB), h * (0.34f + 0.14f * driftA)),
                    radius = maxOf(w, h) * 0.68f,
                )
            )
            // Subtle bottom grounding glow
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(smoothAccent.copy(alpha = alphaLow), Color.Transparent),
                    center = Offset(w * (0.45f + 0.25f * driftB), h * 0.86f),
                    radius = maxOf(w, h) * 0.62f,
                )
            )
        }
    }
}

/** Crisp top-edge specular rim brush for liquid/frosted glass surfaces. */
fun glassRimBrush(accentTint: Color = Color.White, strength: Float = 0.26f): Brush =
    Brush.linearGradient(
        colors = listOf(
            accentTint.copy(alpha = strength),
            Color.White.copy(alpha = strength * 0.32f),
            Color.White.copy(alpha = strength * 0.55f),
        )
    )

/** Subtle translucent frosted-glass fill brush. */
fun glassSurfaceBrush(topAlpha: Float = 0.14f, bottomAlpha: Float = 0.06f): Brush =
    Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = topAlpha),
            Color.White.copy(alpha = bottomAlpha),
        )
    )
