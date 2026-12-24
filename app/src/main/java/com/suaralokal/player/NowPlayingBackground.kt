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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint as ComposePaint
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val FallbackColors = listOf(Color(0xFF2A1A1E), Color(0xFF1B1B2A), Color(0xFF17202A))
private val paletteCache = LruCache<String, List<Color>>(64)

// Ukuran bitmap glow. Gradiennya lembut, jadi resolusi rendah sudah cukup dan di-scale saat draw.
private const val GLOW_BITMAP_WIDTH = 96
private const val GLOW_BITMAP_HEIGHT = 160

@Composable
internal fun NowPlayingPaletteBackground(
    songId: Long,
    artworkUri: String?,
    baseColor: Color,
    // false = perpindahan palet langsung selesai tanpa crossfade (misalnya saat Up Next terbuka atau NP di-drag)
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val key = "$songId|$artworkUri"

    var target by remember { mutableStateOf(paletteCache.get(key) ?: FallbackColors) }
    // Satu nilai 0..1 untuk crossfade dari palet lama ke baru
    val progress = remember { Animatable(1f) }
    val animateState = rememberUpdatedState(animate)
    var glowBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(key) {
        val newTarget = paletteCache.get(key)
            ?: extractPalette(context, artworkUri)?.also { paletteCache.put(key, it) }
            ?: FallbackColors
        if (newTarget != target) {
            target = newTarget
            if (animateState.value) {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(600))
            } else {
                progress.snapTo(1f)
            }
        }
    }

    // Render glow hanya saat palet berubah, bukan tiap frame
    LaunchedEffect(target) {
        glowBitmap = withContext(Dispatchers.Default) { renderGlowBitmap(target) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        ComposeCanvas(modifier = Modifier.fillMaxSize()) {
            val bmp = glowBitmap
            if (bmp != null) {
                drawIntoCanvas { canvas ->
                    val paint = ComposePaint().apply { alpha = progress.value }
                    canvas.drawImageRect(
                        image = bmp,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(bmp.width, bmp.height),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                        paint = paint
                    )
                }
            }
            // Scrim tetap digambar langsung; murah karena hanya satu gradient linear
            drawRect(scrimBrush)
        }
    }
}

// Scrim tidak berubah, jadi cukup dibuat sekali
private val scrimBrush: Brush = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.30f),
    0.45f to Color.Black.copy(alpha = 0.40f),
    0.66f to Color.Black.copy(alpha = 0.76f),
    1f to Color.Black.copy(alpha = 0.88f)
)

// Gambar tiga glow ke bitmap kecil. Dipanggil hanya saat palet berubah.
private fun renderGlowBitmap(colors: List<Color>): ImageBitmap {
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

    return bitmap.asImageBitmap()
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
