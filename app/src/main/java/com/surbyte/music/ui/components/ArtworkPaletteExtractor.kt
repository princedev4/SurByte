package com.surbyte.music.ui.components

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * SURBYTE AURA: Real AndroidX Palette color extractor.
 * Loads the active track's artwork bitmap and extracts vibrant + dark-muted
 * swatches so MotionAuraBackground adapts to real album colors.
 */
object ArtworkPaletteExtractor {
    suspend fun extract(context: Context, imageUrl: String?): Pair<Color, Color>? =
        withContext(Dispatchers.IO) {
            if (imageUrl.isNullOrBlank()) return@withContext null
            runCatching {
                val loader = ImageLoader(context)
                val req = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .allowHardware(false)
                    .size(128)
                    .build()
                val res = loader.execute(req)
                val bmp: Bitmap = (res as? SuccessResult)?.drawable?.let { d ->
                    (d as? android.graphics.drawable.BitmapDrawable)?.bitmap
                } ?: return@withContext null

                val palette = Palette.from(bmp).generate()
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
