package com.suaralokal.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Canvas as ComposeCanvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val FallbackColors = listOf(Color(0xFF2A1A1E), Color(0xFF1B1B2A), Color(0xFF17202A))

// Cache bitmap glow siap pakai per lagu. Ukurannya kecil, jadi memori tetap ringan.
private val glowCache = LruCache<String, ImageBitmap>(32)

// Ukuran bitmap glow. Gradiennya lembut, jadi resolusi rendah sudah cukup dan di-scale saat draw.
private const val GLOW_BITMAP_WIDTH = 64
private const val GLOW_BITMAP_HEIGHT = 108

@Composable
internal fun NowPlayingPaletteBackground(
    songId: Long,
    artworkUri: String?,
    baseColor: Color,
    light: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current.applicationContext
    val key = "$songId|$artworkUri|$light"

    // Glow dibangun di thread IO saat lagu berganti, lalu disimpan di cache.
    // Tidak ada animasi, jadi tidak ada frame tambahan saat pergantian lagu.
    var glow by remember(key) { mutableStateOf(glowCache.get(key)) }

    LaunchedEffect(key) {
        glow = glowCache.get(key)
            ?: withContext(Dispatchers.IO) { buildGlow(context, key, artworkUri, light) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        ComposeCanvas(modifier = Modifier.fillMaxSize()) {
            glow?.let { bmp ->
                drawImage(
                    image = bmp,
                    dstSize = IntSize(size.width.toInt(), size.height.toInt())
                )
            }
        }
    }
}

private fun buildGlow(context: Context, key: String, artworkUri: String?, light: Boolean): ImageBitmap {
    val colors = extractPalette(context, artworkUri) ?: FallbackColors
    return renderGlowBitmap(colors, light).also { glowCache.put(key, it) }
}

// Gambar tiga glow ke bitmap kecil.
private fun renderGlowBitmap(colors: List<Color>, light: Boolean): ImageBitmap {
    val bitmap = Bitmap.createBitmap(GLOW_BITMAP_WIDTH, GLOW_BITMAP_HEIGHT, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val w = GLOW_BITMAP_WIDTH.toFloat()
    val h = GLOW_BITMAP_HEIGHT.toFloat()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun glow(color: Color, cx: Float, cy: Float, radius: Float) {
        val a = (color.alpha * 255).toInt()
        val c = color.toArgb()
        val r = android.graphics.Color.red(c)
        val g = android.graphics.Color.green(c)
        val b = android.graphics.Color.blue(c)
        paint.shader = RadialGradient(
            cx, cy, radius.coerceAtLeast(1f),
            intArrayOf(
                android.graphics.Color.argb((a * 0.80f).toInt(), r, g, b),
                android.graphics.Color.argb((a * 0.36f).toInt(), r, g, b),
                android.graphics.Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
    }

    glow(colors[0], w * 0.45f, h * 0.38f, w * 1.05f)
    glow(colors[1], w * 0.15f, h * 0.05f, w * 0.95f)
    glow(colors[2], w * 1.00f, h * 0.60f, w * 0.90f)

    // Scrim gelap (sama seperti sebelumnya) dibakar ke bitmap, jadi per frame cukup satu drawImage
    paint.shader = android.graphics.LinearGradient(
        0f, 0f, 0f, h,
        intArrayOf(
            if (light) android.graphics.Color.argb(90, 255, 255, 255) else android.graphics.Color.argb(77, 0, 0, 0),
            if (light) android.graphics.Color.argb(115, 255, 255, 255) else android.graphics.Color.argb(102, 0, 0, 0),
            if (light) android.graphics.Color.argb(180, 255, 255, 255) else android.graphics.Color.argb(194, 0, 0, 0),
            if (light) android.graphics.Color.argb(220, 255, 255, 255) else android.graphics.Color.argb(224, 0, 0, 0)
        ),
        floatArrayOf(0f, 0.45f, 0.66f, 1f),
        Shader.TileMode.CLAMP
    )
    canvas.drawRect(0f, 0f, w, h, paint)

    return bitmap.asImageBitmap()
}

// Dipanggil dari thread IO, bukan main thread.
private fun extractPalette(context: Context, artworkUri: String?): List<Color>? {
    if (artworkUri.isNullOrEmpty()) return null
    val bitmap = decodeSmallBitmap(context, Uri.parse(artworkUri)) ?: return null
    return try {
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
