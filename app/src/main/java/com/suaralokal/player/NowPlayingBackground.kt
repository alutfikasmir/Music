package com.suaralokal.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val FallbackColors = listOf(Color(0xFF2A1A1E), Color(0xFF1B1B2A), Color(0xFF17202A))
private val paletteCache = LruCache<String, List<Color>>(64)

@Composable
internal fun NowPlayingPaletteBackground(
    songId: Long,
    artworkUri: String?,
    baseColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current.applicationContext
    val key = "$songId|$artworkUri"
    // Sengaja tidak di-key per lagu: warna lama bertahan sampai warna baru siap
    var target by remember { mutableStateOf(paletteCache.get(key) ?: FallbackColors) }

    LaunchedEffect(key) {
        target = paletteCache.get(key)
            ?: extractPalette(context, artworkUri)?.also { paletteCache.put(key, it) }
            ?: FallbackColors
    }

    val first = animateColorAsState(target[0], tween(600), label = "npColor1")
    val second = animateColorAsState(target[1], tween(600), label = "npColor2")
    val third = animateColorAsState(target[2], tween(600), label = "npColor3")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val scrim = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.30f),
                    0.45f to Color.Black.copy(alpha = 0.40f),
                    0.66f to Color.Black.copy(alpha = 0.76f),
                    1f to Color.Black.copy(alpha = 0.88f)
                )

                fun glow(color: Color, center: Offset, radius: Float) = Brush.radialGradient(
                    colors = listOf(color, color.copy(alpha = color.alpha * 0.45f), Color.Transparent),
                    center = center,
                    radius = radius.coerceAtLeast(1f)
                )

                onDrawBehind {
                    // Warna dibaca di fase draw, jadi animasi tidak memicu recompose
                    drawRect(glow(first.value.copy(alpha = 0.80f), Offset(w * 0.45f, h * 0.38f), w * 1.05f))
                    drawRect(glow(second.value.copy(alpha = 0.70f), Offset(w * 0.15f, h * 0.05f), w * 0.95f))
                    drawRect(glow(third.value.copy(alpha = 0.60f), Offset(w * 1.00f, h * 0.60f), w * 0.90f))
                    drawRect(scrim)
                }
            }
    )
}

private suspend fun extractPalette(context: Context, artworkUri: String?): List<Color>? {
    if (artworkUri.isNullOrEmpty()) return null
    val bitmap = withContext(Dispatchers.IO) { decodeSmallBitmap(context, Uri.parse(artworkUri)) }
        ?: return null
    return withContext(Dispatchers.Default) {
        try {
            runCatching {
                val palette = Palette.from(bitmap).maximumColorCount(16).generate()
                val picks = listOfNotNull(
                    palette.vibrantSwatch,
                    palette.darkVibrantSwatch,
                    palette.mutedSwatch,
                    palette.dominantSwatch
                ).map { it.rgb }.distinct().take(3).map { calmColor(it) }
                if (picks.isEmpty()) null else List(3) { picks[it % picks.size] }
            }.getOrNull()
        } finally {
            bitmap.recycle()
        }
    }
}

private fun decodeSmallBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 160) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}.getOrNull()

// Batasi saturasi & kecerahan supaya teks putih tetap kontras
private fun calmColor(rgb: Int): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(rgb, hsv)
    hsv[1] = hsv[1].coerceAtMost(0.62f)
    hsv[2] = hsv[2].coerceIn(0.20f, 0.46f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}
