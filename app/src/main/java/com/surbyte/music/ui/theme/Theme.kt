package com.surbyte.music.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SurByteColors {
    val Bg = Color(0xFF09090E)
    val Amoled = Color(0xFF000000)
    val SurfaceGlass = Color(0xCC14141F)
    val Card = Color(0x14FFFFFF)
    val CardStrong = Color(0x22FFFFFF)
    val Border = Color(0x1FFFFFFF)
    val TextPrimary = Color(0xFFF7F7FA)
    val TextSecondary = Color(0xB8F7F7FA)
    val TextMuted = Color(0x78F7F7FA)
    val Red = Color(0xFFFF334B)
    val Danger = Color(0xFFFF5C6C)
    val LinkedIn = Color(0xFF0A66C2)
}

@Composable
fun SurByteTheme(
    accent: Color = SurByteColors.Red,
    amoled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val scheme = darkColorScheme(
        primary = accent,
        onPrimary = Color.Black,
        secondary = accent,
        background = if (amoled) SurByteColors.Amoled else SurByteColors.Bg,
        surface = if (amoled) SurByteColors.Amoled else Color(0xFF12121B),
        onBackground = SurByteColors.TextPrimary,
        onSurface = SurByteColors.TextPrimary,
    )
    MaterialTheme(colorScheme = scheme, content = content)
}
