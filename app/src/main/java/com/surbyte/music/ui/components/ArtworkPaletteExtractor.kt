package com.surbyte.music.ui.components

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * SURBYTE AURA: Real AndroidX Palette color extractor using Coil's shared singleton ImageLoader
 * (zero per-track ImageLoader/OkHttpClient allocations!) and 64px fast downsampling.
 */
object ArtworkPaletteExtractor {
    suspend fun extract(context: Context, imageUrl: String?): Pair<Color, Color>? =
        withContext(Dispatchers.IO) {
            if (imageUrl.isNullOrBlank()) return@withContext null
            runCatching {
                val req = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .allowHardware(false)
                    .size(64)
                    .build()
                val res = context.imageLoader.execute(req)
                val bmp: Bitmap = (res as? SuccessResult)?.drawable?.let { d ->
                    (d as? android.graphics.drawable.BitmapDrawable)?.bitmap
                } ?: return@withContext null

                val palette = Palette.from(bmp).maximumColorCount(12).generate()
                val primaryInt = palette.getVibrantColor(
                    palette.getLightVibrantColor(
                        palette.getDominantColor(0xFFFF334B.toInt())
                    )
                )
                val secondaryInt = palette.getDarkMutedColor(
                    palette.getDarkVibrantColor(0xFF1A1025.toInt())
                )
                Color(primaryInt) to Color(secondaryInt)
            }.getOrNull()
        }
}
