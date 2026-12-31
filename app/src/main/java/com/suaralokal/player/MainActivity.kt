package com.suaralokal.player

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.draw.blur
import android.Manifest
import androidx.compose.foundation.layout.BoxScope
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

// Flag uji: set false untuk mematikan background palette di Now Playing default/glass (uji A/B lag Up Next)
private const val NP_PALETTE_BACKGROUND_ENABLED = true

// Default clean monochrome black & white palette (no mint default)
private var BgMatte by mutableStateOf(Color(0xFF0A0A0B))
private var SurfaceSolid by mutableStateOf(Color(0xFF141517))
private var SurfaceElevated by mutableStateOf(Color(0xFF1E2024))
private var GlassFill by mutableStateOf(Color(0xFF141518))
private var SheetGlassBg by mutableStateOf(Color(0xFF111214))
// M3 Expressive official tonal surface container ladder (isolated to M3E mode)
private var SurfaceContainerLowest by mutableStateOf(Color(0xFF0A0A0B))
private var SurfaceContainerLow by mutableStateOf(Color(0xFF141517))
private var SurfaceContainerHigh by mutableStateOf(Color(0xFF1E2024))
private var SurfaceContainerHighest by mutableStateOf(Color(0xFF282B30))
private fun m3eHeaderWeight(): FontWeight = when {
    ZineEnabled -> FontWeight.Black
    SwissEnabled -> FontWeight.Black
    CassetteEnabled -> FontWeight.Bold
    VinylEnabled -> FontWeight.Bold
    ExpressiveEnabled -> FontWeight.ExtraBold
    else -> FontWeight.Bold
}
private fun m3eHeaderTracking() = when {
    ZineEnabled -> 0.sp
    SwissEnabled -> (-0.8).sp
    CassetteEnabled -> 0.8.sp
    VinylEnabled -> 0.2.sp
    ExpressiveEnabled -> (-0.4).sp
    else -> 0.sp
}
// Terminal & Blueprint: semua sudut siku. Seluruh RoundedCornerShape/CircleShape di file ini lewat sini.
private val sharpCorners: Boolean get() = TerminalEnabled || BlueprintEnabled
private val CircleShape: androidx.compose.foundation.shape.RoundedCornerShape
    get() = if (sharpCorners) androidx.compose.foundation.shape.RoundedCornerShape(0.dp) else androidx.compose.foundation.shape.CircleShape
private fun RoundedCornerShape(size: Dp): androidx.compose.foundation.shape.RoundedCornerShape =
    androidx.compose.foundation.shape.RoundedCornerShape(if (sharpCorners) 0.dp else size)
private fun RoundedCornerShape(percent: Int): androidx.compose.foundation.shape.RoundedCornerShape =
    androidx.compose.foundation.shape.RoundedCornerShape(if (sharpCorners) 0 else percent)
private fun RoundedCornerShape(topStart: Dp = 0.dp, topEnd: Dp = 0.dp, bottomEnd: Dp = 0.dp, bottomStart: Dp = 0.dp): androidx.compose.foundation.shape.RoundedCornerShape =
    if (sharpCorners) androidx.compose.foundation.shape.RoundedCornerShape(0.dp) else androidx.compose.foundation.shape.RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)

private fun activeHeaderFontFamily(): FontFamily = when {
    ZineEnabled -> SpecialEliteFamily
    CassetteEnabled -> PlexMonoFamily
    VinylEnabled -> DmSerifFamily
    SwissEnabled -> ArchivoFamily
    BraunEnabled -> BarlowFamily
    NeuEnabled -> NunitoFamily
    ExpressiveEnabled -> JakartaFamily
    TerminalEnabled -> PlexMonoFamily
    BlueprintEnabled -> PlexMonoFamily
    else -> InterFontFamily
}
private fun activeButtonShape(): androidx.compose.ui.graphics.Shape = when {
    ZineEnabled -> RoundedCornerShape(0.dp)
    TerminalEnabled -> RoundedCornerShape(0.dp)
    BlueprintEnabled -> RoundedCornerShape(0.dp)
    BraunEnabled -> CircleShape
    SwissEnabled -> RoundedCornerShape(0.dp)
    CassetteEnabled -> RoundedCornerShape(6.dp)
    else -> CircleShape
}
private fun m3eNumFeature(): String? = if (ExpressiveEnabled || SwissEnabled || VinylEnabled || CassetteEnabled || BraunEnabled || ZineEnabled) "tnum" else null
// Back stack: setiap halaman detail yang dibuka dicatat berurutan (LIFO)
private sealed interface DetailRoute {
    data class PlaylistPage(val playlist: CustomPlaylist) : DetailRoute
    data class ArtistPage(val artist: ArtistGroup) : DetailRoute
    data class AlbumPage(val album: AlbumGroup) : DetailRoute
}

private enum class UiStyleMode(val key: String, val label: String) {
    DEFAULT("default", "Glass"),
    M3_EXPRESSIVE("m3_expressive", "M3 Expressive"),
    NEUMORPHISM("neumorphism", "Neumorphism"),
    SWISS_BRUTALIST("swiss_brutalist", "Swiss"),
    VINYL_ANALOG("vinyl_analog", "Vinyl"),
    CASSETTE_DECK("cassette_deck", "Cassette Deck"),
    BRAUN_SWISS_MINIMAL("braun_swiss_minimal", "Braun Swiss"),
    ZINE_PHOTOCOPY("zine_photocopy", "Zine Photocopy"),
    TERMINAL_CRT("terminal_crt", "Terminal CRT"),
    BLUEPRINT("blueprint", "Blueprint")
}
private enum class NeuSurfaceType { FLAT, CONCAVE, CONVEX, PRESSED }

private var ExpressiveEnabled by mutableStateOf(false)
private var NeuEnabled by mutableStateOf(false)
// Teks antarmuka dari res/values/strings.xml, bisa dipanggil di dalam maupun di luar Composable
private lateinit var appRes: android.content.res.Resources
private fun tr(id: Int, vararg args: Any?): String =
    if (args.isEmpty()) appRes.getString(id) else appRes.getString(id, *args)
// Bentuk jamak dari res/values/strings.xml (<plurals>): "1 track" vs "X tracks"
private fun trQty(id: Int, n: Int): String = appRes.getQuantityString(id, n, n)
// Pemisah ribuan: 3878 -> "3,878"
private fun fmtCount(n: Int): String = String.format(java.util.Locale.US, "%,d", n)

private var LibraryScanning by mutableStateOf(true)
private var SwissEnabled by mutableStateOf(false)
private var VinylEnabled by mutableStateOf(false)
private var CassetteEnabled by mutableStateOf(false)
private var BraunEnabled by mutableStateOf(false)
private var ZineEnabled by mutableStateOf(false)
private var TerminalEnabled by mutableStateOf(false)
private var BlueprintEnabled by mutableStateOf(false)
private var AmoledEnabled by mutableStateOf(false)
private var NeuLightShadow by mutableStateOf(Color(0xFF363C44))
private var NeuDarkShadow by mutableStateOf(Color(0xFF1C1F23))
private var NeuGradientLight by mutableStateOf(Color(0xFF31363C))
private var NeuGradientDark by mutableStateOf(Color(0xFF23272B))
private var NeuAccentBorder by mutableStateOf(Color(0xFF60A5FA))
private var AccentMint by mutableStateOf(Color(0xFFF2F2F2))
private var OnAccent by mutableStateOf(Color(0xFF0A0A0B))
private var PrimaryContainer by mutableStateOf(Color(0xFF1E2024))
private var OnPrimaryContainer by mutableStateOf(Color(0xFFF5F5F5))
private var SecondaryAccent by mutableStateOf(Color(0xFFD0D4DC))
private var OnSecondary by mutableStateOf(Color(0xFF0A0A0B))
private var SecondaryContainer by mutableStateOf(Color(0xFF1E2024))
private var OnSecondaryContainer by mutableStateOf(Color(0xFFF5F5F5))
private var TertiaryAccent by mutableStateOf(Color(0xFFF2F2F2))
private var OnTertiary by mutableStateOf(Color(0xFF0A0A0B))
private var TertiaryContainer by mutableStateOf(Color(0xFF1E2024))
private var OnTertiaryContainer by mutableStateOf(Color(0xFFF5F5F5))
private var GlassBorderWidth by mutableStateOf(0.5.dp)
private var GlassBorder by mutableStateOf(Color.White.copy(alpha = 0.085f))
private var GlassBorderTop by mutableStateOf(Color.White.copy(alpha = 0.14f))
private var GlassBorderBottom by mutableStateOf(Color.White.copy(alpha = 0.04f))
private fun activeBorderWidth(): Dp = if (ZineEnabled) 2.dp else if (AmoledEnabled || SwissEnabled || VinylEnabled || CassetteEnabled) 1.dp else if (ExpressiveEnabled) 0.dp else GlassBorderWidth
private fun glassBorderBrush(): Brush = if (ZineEnabled || BraunEnabled || SwissEnabled || VinylEnabled || CassetteEnabled) {
    androidx.compose.ui.graphics.SolidColor(GlassBorder)
} else {
    Brush.verticalGradient(
        colors = listOf(GlassBorderTop, GlassBorder, GlassBorderBottom)
    )
}
private const val UI_STYLE_PREFS_NAME = "suara_lokal_ui_style"
private const val KEY_M3_EXPRESSIVE = "m3_expressive_enabled"
private const val KEY_UI_STYLE_MODE = "ui_style_mode"
private fun loadUiStyleMode(context: Context): UiStyleMode {
    val prefs = context.getSharedPreferences(UI_STYLE_PREFS_NAME, Context.MODE_PRIVATE)
    val saved = prefs.getString(KEY_UI_STYLE_MODE, null)
    if (saved != null) {
        return UiStyleMode.values().firstOrNull { it.key == saved } ?: UiStyleMode.DEFAULT
    }
    return if (prefs.getBoolean(KEY_M3_EXPRESSIVE, false)) UiStyleMode.M3_EXPRESSIVE else UiStyleMode.DEFAULT
}
private fun saveUiStyleMode(context: Context, mode: UiStyleMode) {
    context.getSharedPreferences(UI_STYLE_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_UI_STYLE_MODE, mode.key)
        .putBoolean(KEY_M3_EXPRESSIVE, mode == UiStyleMode.M3_EXPRESSIVE)
        .apply()
}

// Permukaan tombol & panel: soft UI memakai neumorphic, tema lain tetap glass seperti sebelumnya
private fun Modifier.npSurface(
    shape: androidx.compose.ui.graphics.Shape,
    radius: Dp,
    type: NeuSurfaceType = NeuSurfaceType.CONVEX,
    offset: Dp = 4.dp
): Modifier =
    if (NeuEnabled) this.neumorphicSurface(type, cornerRadius = radius, offset = offset)
    else this.clip(shape).background(GlassFill).border(GlassBorderWidth, glassBorderBrush(), shape)

private fun Modifier.neumorphicSurface(
    type: NeuSurfaceType = NeuSurfaceType.FLAT,
    cornerRadius: Dp = 18.dp,
    offset: Dp = 6.dp,
    blurRadius: Dp = offset * 2f,
    baseColor: Color = BgMatte,
    highlightColor: Color = NeuLightShadow,
    shadowColor: Color = NeuDarkShadow,
    accentBorder: Boolean = false,
    borderWidth: Dp = 1.dp
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    if (AmoledEnabled) {
        val amoledFill = when (type) {
            NeuSurfaceType.FLAT -> Color(0xFF121212)
            NeuSurfaceType.CONVEX -> Color(0xFF1C1C1E)
            NeuSurfaceType.CONCAVE -> Color(0xFF141414)
            NeuSurfaceType.PRESSED -> Color(0xFF0D0D0D)
        }
        val amoledBorderColor = if (accentBorder) NeuAccentBorder.copy(alpha = 0.65f) else Color(0xFF262626)
        return this
            .clip(shape)
            .background(amoledFill, shape)
            .border(1.dp, amoledBorderColor, shape)
    }
    val outerShadowMod = if (type != NeuSurfaceType.PRESSED) {
        this.drawBehind {
            val offsetPx = offset.toPx()
            val blurPx = blurRadius.toPx().coerceAtLeast(1f)
            val radPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
            drawIntoCanvas { canvas ->
                val lightPaint = AndroidPaint().apply {
                    isAntiAlias = true
                    color = highlightColor.toArgb()
                    maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                }
                val darkPaint = AndroidPaint().apply {
                    isAntiAlias = true
                    color = shadowColor.toArgb()
                    maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                }
                // Light source from 135° (top-left): highlight top-left, dark shadow bottom-right
                canvas.nativeCanvas.drawRoundRect(
                    -offsetPx, -offsetPx,
                    size.width - offsetPx, size.height - offsetPx,
                    radPx, radPx, lightPaint
                )
                canvas.nativeCanvas.drawRoundRect(
                    offsetPx, offsetPx,
                    size.width + offsetPx, size.height + offsetPx,
                    radPx, radPx, darkPaint
                )
            }
        }
    } else this

    val fillBrush = when (type) {
        NeuSurfaceType.FLAT -> Brush.linearGradient(listOf(baseColor, baseColor))
        NeuSurfaceType.CONVEX -> Brush.linearGradient(
            colors = listOf(NeuGradientLight, NeuGradientDark),
            start = Offset.Zero,
            end = Offset.Infinite
        )
        NeuSurfaceType.CONCAVE -> Brush.linearGradient(
            colors = listOf(NeuGradientDark, NeuGradientLight),
            start = Offset.Zero,
            end = Offset.Infinite
        )
        NeuSurfaceType.PRESSED -> Brush.linearGradient(listOf(baseColor, baseColor))
    }

    val innerShadowMod = if (type == NeuSurfaceType.PRESSED) {
        Modifier.drawWithContent {
            drawContent()
            val offsetPx = (offset * 0.7f).toPx()
            val blurPx = (blurRadius * 0.7f).toPx().coerceAtLeast(1f)
            val radPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
            val strokePx = blurPx * 1.4f
            drawIntoCanvas { canvas ->
                val darkPaint = AndroidPaint().apply {
                    isAntiAlias = true
                    color = shadowColor.toArgb()
                    style = AndroidPaint.Style.STROKE
                    strokeWidth = strokePx
                    maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                }
                val lightPaint = AndroidPaint().apply {
                    isAntiAlias = true
                    color = highlightColor.toArgb()
                    style = AndroidPaint.Style.STROKE
                    strokeWidth = strokePx
                    maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                }
                val half = strokePx / 2f
                // Dark inner shadow on top-left edge
                canvas.nativeCanvas.drawRoundRect(
                    -half + offsetPx, -half + offsetPx,
                    size.width + half + offsetPx, size.height + half + offsetPx,
                    radPx + half * 0.4f, radPx + half * 0.4f, darkPaint
                )
                // Light inner shadow on bottom-right edge
                canvas.nativeCanvas.drawRoundRect(
                    -half - offsetPx, -half - offsetPx,
                    size.width + half - offsetPx, size.height + half - offsetPx,
                    radPx + half * 0.4f, radPx + half * 0.4f, lightPaint
                )
            }
        }
    } else Modifier

    val borderMod = if (accentBorder) {
        Modifier.border(borderWidth, NeuAccentBorder.copy(alpha = 0.75f), shape)
    } else Modifier

    return outerShadowMod
        .clip(shape)
        .background(fillBrush, shape)
        .then(innerShadowMod)
        .then(borderMod)
}
private fun shiftColorHue(base: Color, hueShiftDeg: Float, satScale: Float = 1f, valScale: Float = 1f): Color {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(
        AndroidColor.rgb(
            (base.red * 255f).roundToInt().coerceIn(0, 255),
            (base.green * 255f).roundToInt().coerceIn(0, 255),
            (base.blue * 255f).roundToInt().coerceIn(0, 255)
        ),
        hsv
    )
    hsv[0] = (hsv[0] + hueShiftDeg + 360f) % 360f
    hsv[1] = (hsv[1] * satScale).coerceIn(0.18f, 0.92f)
    hsv[2] = (hsv[2] * valScale).coerceIn(0.22f, 0.98f)
    return Color(AndroidColor.HSVToColor(hsv))
}
private fun desaturateForAmoled(base: Color, maxSat: Float = 0.38f, targetVal: Float = 0.84f): Color {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(
        AndroidColor.rgb(
            (base.red * 255f).roundToInt().coerceIn(0, 255),
            (base.green * 255f).roundToInt().coerceIn(0, 255),
            (base.blue * 255f).roundToInt().coerceIn(0, 255)
        ),
        hsv
    )
    hsv[1] = hsv[1].coerceAtMost(maxSat)
    hsv[2] = hsv[2].coerceIn(0.68f, targetVal)
    return Color(AndroidColor.HSVToColor(hsv))
}
private fun blendColors(a: Color, b: Color, ratioB: Float): Color {
    val r = ratioB.coerceIn(0f, 1f)
    return Color(
        red = a.red * (1f - r) + b.red * r,
        green = a.green * (1f - r) + b.green * r,
        blue = a.blue * (1f - r) + b.blue * r,
        alpha = 1f
    )
}
private var TextPrimary by mutableStateOf(Color(0xFFF5F5F5))
private var TextMuted by mutableStateOf(Color(0xFF9499A0))
private var DangerRed by mutableStateOf(Color(0xFFFF6B6B))
// Token tambahan palet Slate & Steel Blue (dipakai tema M3E)
private var M3eOutline by mutableStateOf(Color(0xFF333C45))
private var M3eDangerContainer by mutableStateOf(Color(0xFF2C2224))
// Transparansi popup (setting, menu, Up Next): 1f = solid. Turunkan jika ingin tembus pandang.
private const val SHEET_GLASS_ALPHA = 1f
// Kegelapan scrim di belakang popup: 0f = tidak gelap, 1f = hitam penuh
private var SheetScrim by mutableStateOf(Color.Black.copy(alpha = 0.62f))
private object AppRadius {
    val thumbSm: Dp get() = when {
        ZineEnabled -> 0.dp
        SwissEnabled -> 0.dp
        CassetteEnabled -> 4.dp
        VinylEnabled -> 8.dp
        else -> 10.dp
    }
    val thumbMd: Dp get() = when {
        ZineEnabled -> 0.dp
        BraunEnabled -> 8.dp
        SwissEnabled -> 0.dp
        CassetteEnabled -> 6.dp
        VinylEnabled -> 12.dp
        else -> 14.dp
    }
    val thumbLg: Dp get() = when {
        ZineEnabled -> 0.dp
        BraunEnabled -> 8.dp
        SwissEnabled -> 0.dp
        CassetteEnabled -> 6.dp
        VinylEnabled -> 16.dp
        else -> 24.dp
    }
    val control: Dp get() = when {
        ZineEnabled -> 0.dp
        BraunEnabled -> 14.dp
        SwissEnabled -> 0.dp
        CassetteEnabled -> 6.dp
        VinylEnabled -> 10.dp
        else -> 14.dp
    }
    val card: Dp get() = when {
        ZineEnabled -> 0.dp
        BraunEnabled -> 16.dp
        SwissEnabled -> 0.dp
        CassetteEnabled -> 6.dp
        VinylEnabled -> 14.dp
        else -> 18.dp
    }
    val sheet: Dp get() = when {
        ZineEnabled -> 0.dp
        SwissEnabled -> 0.dp
        CassetteEnabled -> 6.dp
        VinylEnabled -> 18.dp
        else -> 28.dp
    }
    val dock: Dp get() = when {
        ZineEnabled -> 0.dp
        BraunEnabled -> 18.dp
        SwissEnabled -> 0.dp
        CassetteEnabled -> 6.dp
        VinylEnabled -> 18.dp
        else -> 30.dp
    }
    val dockInner: Dp get() = when {
        ZineEnabled -> 0.dp
        BraunEnabled -> 14.dp
        SwissEnabled -> 0.dp
        CassetteEnabled -> 4.dp
        VinylEnabled -> 12.dp
        else -> 23.dp
    }
    val pill: Int get() = when {
        ZineEnabled -> 0
        SwissEnabled -> 0
        CassetteEnabled -> 6
        VinylEnabled -> 24
        else -> 50
    }
}
private fun activeCardRadius(): Dp = when {
    ZineEnabled -> 0.dp
    BraunEnabled -> 16.dp
    SwissEnabled -> 0.dp
    CassetteEnabled -> 6.dp
    VinylEnabled -> 14.dp
    ExpressiveEnabled -> 20.dp
    else -> AppRadius.card
}
private fun activeSheetRadius(): Dp = when {
    ZineEnabled -> 0.dp
    BraunEnabled -> 16.dp
    SwissEnabled -> 0.dp
    CassetteEnabled -> 6.dp
    VinylEnabled -> 18.dp
    ExpressiveEnabled -> 28.dp
    else -> AppRadius.sheet
}
// Gaya navigasi: menempel (tema kotak/analog/terminal) atau melayang (glass, expressive, neumorphism)
private fun navAttached(): Boolean =
    ZineEnabled || BraunEnabled || SwissEnabled || VinylEnabled || CassetteEnabled || TerminalEnabled || BlueprintEnabled

private fun dockShape(): androidx.compose.ui.graphics.Shape =
    if (navAttached()) {
        // Hanya sudut atas yang membulat; sisi bawah menyatu dengan tepi layar
        val top = when {
            VinylEnabled -> 20.dp
            CassetteEnabled -> 6.dp
            else -> 0.dp
        }
        RoundedCornerShape(topStart = top, topEnd = top)
    } else RoundedCornerShape(activeDockRadius())

private fun activeDockRadius(): Dp = when {
    ZineEnabled -> 0.dp
    BraunEnabled -> 18.dp
    SwissEnabled -> 0.dp
    CassetteEnabled -> 6.dp
    VinylEnabled -> 18.dp
    ExpressiveEnabled -> 28.dp
    else -> AppRadius.dock
}
private fun activeControlShape(): androidx.compose.ui.graphics.Shape = when {
    ZineEnabled -> RoundedCornerShape(0.dp)
    BraunEnabled -> RoundedCornerShape(12.dp)
    SwissEnabled -> RoundedCornerShape(0.dp)
    CassetteEnabled -> RoundedCornerShape(6.dp)
    VinylEnabled -> RoundedCornerShape(10.dp)
    ExpressiveEnabled -> RoundedCornerShape(AppRadius.pill)
    else -> RoundedCornerShape(AppRadius.control)
}

private class ExpressiveOrganicShape(
    private val lobes: Int = 4,
    private val amplitude: Float = 0.08f
) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): androidx.compose.ui.graphics.Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseR = minOf(size.width, size.height) / 2f * (1f - amplitude)
        val steps = 72
        for (i in 0..steps) {
            val theta = (i.toFloat() / steps) * 2.0 * Math.PI
            val r = baseR * (1.0 + amplitude * kotlin.math.cos(lobes * theta))
            val x = cx + (r * kotlin.math.cos(theta)).toFloat()
            val y = cy + (r * kotlin.math.sin(theta)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return androidx.compose.ui.graphics.Outline.Generic(path)
    }
}

// M3E morphing shape: blends a superellipse "squircle" (t = 0) into a 9-lobe cookie (t = 1)
private class M3eMorphShape(
    private val t: Float,
    private val lobes: Int = 9,
    private val amplitude: Float = 0.06f
) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): androidx.compose.ui.graphics.Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val half = minOf(size.width, size.height) / 2f
        val tt = t.toDouble().coerceIn(0.0, 1.0)
        val steps = 120
        val exp = 5.0
        val squircleNorm = 0.96 / 1.149 // superellipse n=5 reaches 1.149 on the diagonal
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps) * 2.0 * Math.PI
            val c = abs(kotlin.math.cos(theta))
            val s = abs(kotlin.math.sin(theta))
            val squircle = squircleNorm / Math.pow(Math.pow(c, exp) + Math.pow(s, exp), 1.0 / exp)
            val cookie = 0.86 * (1.0 + amplitude * kotlin.math.cos(lobes * theta))
            val r = (squircle * (1.0 - tt) + cookie * tt) * half
            val x = cx + (r * kotlin.math.cos(theta)).toFloat()
            val y = cy + (r * kotlin.math.sin(theta)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return androidx.compose.ui.graphics.Outline.Generic(path)
    }
}

private val FloatingSheetShape: androidx.compose.ui.graphics.Shape get() = RoundedCornerShape(activeSheetRadius())

@Composable
private fun GlassFloatingSheet(
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .let { m ->
                val shape = RoundedCornerShape(activeSheetRadius())
                m.clip(shape)
                    .background(
                        when {
                            ExpressiveEnabled -> SurfaceSolid
                            SwissEnabled || VinylEnabled || CassetteEnabled -> SheetGlassBg
                            else -> SheetGlassBg.copy(alpha = SHEET_GLASS_ALPHA)
                        }
                    )
                    .let { if (ExpressiveEnabled) it else it.border(GlassBorderWidth, glassBorderBrush(), shape) }
            }
    ) {
        Box(
            modifier = Modifier
                .padding(top = 12.dp, bottom = 6.dp)
                .align(Alignment.CenterHorizontally)
                .width(if (SwissEnabled || CassetteEnabled) 48.dp else 42.dp)
                .height(if (SwissEnabled || CassetteEnabled) 2.dp else 4.dp)
                .clip(RoundedCornerShape(if (SwissEnabled) 0.dp else 2.dp))
                .background(if (ExpressiveEnabled) M3eOutline else if (SwissEnabled) TextPrimary else if (VinylEnabled || CassetteEnabled) AccentMint.copy(alpha = 0.65f) else TextMuted.copy(alpha = 0.45f))
        )
        content()
    }
}

private val MotionTween = tween<IntOffset>(durationMillis = 280, easing = FastOutSlowInEasing)
private val FadeInTween = fadeIn(tween(200, easing = FastOutSlowInEasing))
private val FadeOutTween = fadeOut(tween(170, easing = FastOutSlowInEasing))

internal var npLastDragDelta = 0f

// Status morph artwork: posisi thumbnail mini player -> cover besar Now Playing (varian default)
internal class NpMorphState {
    val progress = androidx.compose.animation.core.Animatable(0f)
    var miniBounds: androidx.compose.ui.geometry.Rect? = null
    var coverBounds: androidx.compose.ui.geometry.Rect? = null
    var artUri: android.net.Uri? = null
}
internal val npMorph = NpMorphState()

@Composable
private fun NpArtworkMorphOverlay(panelHeightPx: Float) {
    val p = npMorph.progress.value
    if (p <= 0.001f || p >= 0.999f) return
    val mini = npMorph.miniBounds ?: return
    val cover = npMorph.coverBounds ?: return
    val uri = npMorph.artUri ?: return
    val density = LocalDensity.current
    // Target ikut bergeser bersama panel (panel naik dari bawah), sehingga morph menyambung ke posisi cover asli
    val targetTop = cover.top + (1f - p) * panelHeightPx
    val left = androidx.compose.ui.util.lerp(mini.left, cover.left, p)
    val top = androidx.compose.ui.util.lerp(mini.top, targetTop, p)
    val width = androidx.compose.ui.util.lerp(mini.width, cover.width, p)
    val height = androidx.compose.ui.util.lerp(mini.height, cover.height, p)
    val radius = androidx.compose.ui.util.lerp(mini.width / 2f, 20f * density.density, p)
    Box(
        modifier = Modifier
            .offset { IntOffset(left.toInt(), top.toInt()) }
            .requiredSize(with(density) { width.toDp() }, with(density) { height.toDp() })
            .clip(RoundedCornerShape(with(density) { radius.toDp() }))
    ) {
        AsyncImage(
            model = rememberArtworkRequest(uri, targetSize = 240.dp),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

// Kurva untuk buka-tutup Now Playing: awal cepat, akhir pelan dan halus (tanpa pantulan)
internal val NpOpenEasing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)
internal val NpCloseEasing = androidx.compose.animation.core.CubicBezierEasing(0.4f, 0f, 1f, 1f)

internal fun androidx.compose.animation.AnimatedContentTransitionScope<*>.lyricsSwapTransform(): androidx.compose.animation.ContentTransform {
    return (fadeIn(tween(260, delayMillis = 70, easing = FastOutSlowInEasing)) +
        scaleIn(initialScale = 0.96f, animationSpec = tween(300, easing = NpOpenEasing)) +
        slideInVertically(animationSpec = tween(300, easing = NpOpenEasing)) { 36 }) togetherWith
        (fadeOut(tween(160, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 0.92f, animationSpec = tween(220, easing = FastOutSlowInEasing)) +
            slideOutVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) { 24 }) using
        SizeTransform(clip = false)
}

@Composable
private fun SkeletonList(count: Int = 6) {
    val t = rememberInfiniteTransition(label = "skeleton")
    val alpha by t.animateFloat(
        initialValue = 0.35f, targetValue = 0.75f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "skAlpha"
    )
    val block = SurfaceElevated.copy(alpha = alpha)
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(count) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)).background(block))
                Spacer(Modifier.width(12.dp))
                Column {
                    Box(Modifier.width(160.dp).height(14.dp).clip(RoundedCornerShape(4.dp)).background(block))
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.width(100.dp).height(12.dp).clip(RoundedCornerShape(4.dp)).background(block))
                }
            }
        }
    }
}

private fun applyThemePalette(
    mode: ThemeMode,
    useDynamic: Boolean,
    artworkAccent: Color?,
    uiStyleMode: UiStyleMode = UiStyleMode.DEFAULT
) {
    ExpressiveEnabled = uiStyleMode == UiStyleMode.M3_EXPRESSIVE
    NeuEnabled = uiStyleMode == UiStyleMode.NEUMORPHISM
    SwissEnabled = uiStyleMode == UiStyleMode.SWISS_BRUTALIST
    VinylEnabled = uiStyleMode == UiStyleMode.VINYL_ANALOG
    CassetteEnabled = uiStyleMode == UiStyleMode.CASSETTE_DECK
    BraunEnabled = uiStyleMode == UiStyleMode.BRAUN_SWISS_MINIMAL
    ZineEnabled = uiStyleMode == UiStyleMode.ZINE_PHOTOCOPY
    TerminalEnabled = uiStyleMode == UiStyleMode.TERMINAL_CRT
    BlueprintEnabled = uiStyleMode == UiStyleMode.BLUEPRINT
    AmoledEnabled = mode == ThemeMode.AMOLED
    val isLight = mode == ThemeMode.LIGHT
    val isAmoled = mode == ThemeMode.AMOLED
    GlassBorderWidth = if (isAmoled) 1.dp else 0.5.dp
    // Kembalikan ke bawaan agar warna M3E tidak terbawa ke tema lain
    DangerRed = Color(0xFFFF6B6B)
    SheetScrim = Color.Black.copy(alpha = 0.62f)

    if (TerminalEnabled) {
        // Terminal CRT: selalu gelap dengan teks fosfor hijau (tidak mengikuti dynamic color)
        val green = Color(0xFF7CFF8A)
        BgMatte = Color(0xFF060A07)
        SurfaceSolid = Color(0xFF0A0F0B)
        SurfaceElevated = Color(0xFF0F1A12)
        GlassFill = SurfaceSolid; SheetGlassBg = Color(0xFF070C08)
        TextPrimary = green
        TextMuted = green.copy(alpha = 0.5f)
        GlassBorder = Color(0xFF2E5A36)
        GlassBorderTop = GlassBorder; GlassBorderBottom = GlassBorder; GlassBorderWidth = 1.dp
        AccentMint = green
        OnAccent = Color(0xFF060A07)
        PrimaryContainer = SurfaceElevated; OnPrimaryContainer = TextPrimary
        SecondaryAccent = TextPrimary; OnSecondary = BgMatte
        SecondaryContainer = SurfaceElevated; OnSecondaryContainer = TextPrimary
        TertiaryAccent = AccentMint; OnTertiary = OnAccent
        TertiaryContainer = SurfaceElevated; OnTertiaryContainer = TextPrimary
        return
    }

    if (BlueprintEnabled) {
        // Blueprint: selalu biru teknik dengan aksen kuning (tidak mengikuti dynamic color)
        val accentYellow = Color(0xFFF5B841)
        BgMatte = Color(0xFF0B2A4A)
        SurfaceSolid = Color(0xFF0E3257)
        SurfaceElevated = Color(0xFF123A62)
        GlassFill = SurfaceSolid; SheetGlassBg = Color(0xFF0C2D4F)
        TextPrimary = Color.White
        TextMuted = Color.White.copy(alpha = 0.55f)
        GlassBorder = Color.White.copy(alpha = 0.35f)
        GlassBorderTop = GlassBorder; GlassBorderBottom = GlassBorder; GlassBorderWidth = 1.dp
        AccentMint = accentYellow
        OnAccent = Color(0xFF0B2A4A)
        PrimaryContainer = SurfaceElevated; OnPrimaryContainer = TextPrimary
        SecondaryAccent = TextPrimary; OnSecondary = BgMatte
        SecondaryContainer = SurfaceElevated; OnSecondaryContainer = TextPrimary
        TertiaryAccent = AccentMint; OnTertiary = OnAccent
        TertiaryContainer = SurfaceElevated; OnTertiaryContainer = TextPrimary
        return
    }

    if (ZineEnabled) {
        // Terang = fotokopi di kertas. Gelap/AMOLED = fotokopi negatif.
        // Warna tinta sengaja tetap: tidak mengikuti dynamic color.
        fun c(light: Long, dark: Long, amoled: Long = dark) =
            Color(if (isLight) light else if (isAmoled) amoled else dark)
        BgMatte = c(0xFFF6F4EE, 0xFF121110, 0xFF000000)
        SurfaceSolid = c(0xFFFCFBF7, 0xFF1A1917, 0xFF0C0B0A)
        SurfaceElevated = c(0xFFE7E4DA, 0xFF282622, 0xFF191816)
        GlassFill = SurfaceSolid; SheetGlassBg = BgMatte
        TextPrimary = c(0xFF111111, 0xFFEEEBE2)
        TextMuted = c(0xFF4F4C46, 0xFFA8A49A)
        GlassBorder = c(0xFF111111, 0xFF8A867D, 0xFF77736B)
        GlassBorderTop = GlassBorder; GlassBorderBottom = GlassBorder; GlassBorderWidth = 1.5.dp
        AccentMint = c(0xFF9E2A2B, 0xFFE06262)
        OnAccent = c(0xFFF6F4EE, 0xFF121110)
        PrimaryContainer = SurfaceElevated; OnPrimaryContainer = TextPrimary
        SecondaryAccent = TextPrimary; OnSecondary = BgMatte
        SecondaryContainer = SurfaceElevated; OnSecondaryContainer = TextPrimary
        TertiaryAccent = AccentMint; OnTertiary = OnAccent
        TertiaryContainer = SurfaceElevated; OnTertiaryContainer = TextPrimary
        return
    }

    if (BraunEnabled) {
        val l = mode == ThemeMode.LIGHT
        fun c(light: Long, dark: Long) = Color(if (l) light else dark)
        BgMatte = c(0xFFEDEDEA, 0xFF111111)
        SurfaceSolid = c(0xFFF7F7F5, 0xFF1A1A1A)
        GlassFill = SurfaceSolid; SheetGlassBg = SurfaceSolid
        SurfaceElevated = c(0xFFDEDED8, 0xFF242424)
        GlassBorder = c(0xFFC9C9C2, 0xFF2E2E2B)
        GlassBorderTop = GlassBorder; GlassBorderBottom = GlassBorder; GlassBorderWidth = 1.dp
        TextPrimary = c(0xFF141414, 0xFFF2F2EE)
        TextMuted = c(0xFF666660, 0xFF8E8E88)
        AccentMint = c(0xFFF25C05, 0xFFFF6A13)
        OnAccent = c(0xFFFFFFFF, 0xFF111111)
        PrimaryContainer = SurfaceElevated; OnPrimaryContainer = TextPrimary
        SecondaryAccent = TextPrimary; OnSecondary = BgMatte
        SecondaryContainer = SurfaceElevated; OnSecondaryContainer = TextPrimary
        TertiaryAccent = AccentMint; OnTertiary = OnAccent
        TertiaryContainer = SurfaceElevated; OnTertiaryContainer = TextPrimary
        return
    }

    if (uiStyleMode == UiStyleMode.SWISS_BRUTALIST) {
        val defaultSignal = Color(0xFFE6391C) // International Swiss Red-Orange
        val accent = if (useDynamic && artworkAccent != null) {
            if (isLight) shiftColorHue(artworkAccent, 0f, satScale = 0.92f, valScale = 0.72f)
            else shiftColorHue(artworkAccent, 0f, satScale = 0.88f, valScale = 0.95f)
        } else defaultSignal
        val onAcc = if (accent.luminance() > 0.52f) Color(0xFF0A0A0A) else Color(0xFFF5F5F0)

        when (mode) {
            ThemeMode.DARK -> {
                BgMatte = Color(0xFF0E0E0E)
                SurfaceSolid = Color(0xFF141414)
                SurfaceElevated = Color(0xFF1C1C1C)
                GlassFill = Color(0xFF141414)
                SheetGlassBg = Color(0xFF111111)
                TextPrimary = Color(0xFFF5F5F0)
                TextMuted = Color(0xFF8C8C87)
                GlassBorder = Color(0xFF2E2E2E)
            }
            ThemeMode.AMOLED -> {
                BgMatte = Color(0xFF000000)
                SurfaceSolid = Color(0xFF0A0A0A)
                SurfaceElevated = Color(0xFF141414)
                GlassFill = Color(0xFF0A0A0A)
                SheetGlassBg = Color(0xFF0A0A0A)
                TextPrimary = Color(0xFFF5F5F0)
                TextMuted = Color(0xFF8A8A85)
                GlassBorder = Color(0xFF2A2A2A)
            }
            ThemeMode.LIGHT -> {
                BgMatte = Color(0xFFF4F3EF)
                SurfaceSolid = Color(0xFFFFFFFF)
                SurfaceElevated = Color(0xFFE8E6DF)
                GlassFill = Color(0xFFFFFFFF)
                SheetGlassBg = Color(0xFFF4F3EF)
                TextPrimary = Color(0xFF111111)
                TextMuted = Color(0xFF5A5A56)
                GlassBorder = Color(0xFF111111)
            }
        }
        GlassBorderWidth = 1.dp
        GlassBorderTop = GlassBorder
        GlassBorderBottom = GlassBorder
        AccentMint = accent
        OnAccent = onAcc
        PrimaryContainer = SurfaceElevated
        OnPrimaryContainer = TextPrimary
        SecondaryAccent = TextPrimary
        OnSecondary = BgMatte
        SecondaryContainer = SurfaceElevated
        OnSecondaryContainer = TextPrimary
        TertiaryAccent = accent
        OnTertiary = onAcc
        TertiaryContainer = SurfaceElevated
        OnTertiaryContainer = TextPrimary
        return
    }

    if (uiStyleMode == UiStyleMode.CASSETTE_DECK) {
        val defaultAmber = if (isLight) Color(0xFFD96B00) else Color(0xFFFF8C24)
        val accent = if (useDynamic && artworkAccent != null) {
            shiftColorHue(artworkAccent, 0f, satScale = 0.90f, valScale = if (isLight) 0.72f else 0.98f)
        } else defaultAmber
        val onAcc = if (accent.luminance() > 0.45f) Color(0xFF111215) else Color(0xFFF5F5F5)

        when (mode) {
            ThemeMode.DARK -> {
                BgMatte = Color(0xFF1C1E21)        // Gunmetal Body
                SurfaceSolid = Color(0xFF111215)   // Cassette Window / LCD
                SurfaceElevated = Color(0xFF25282D)
                GlassFill = Color(0xFF17191C)
                SheetGlassBg = Color(0xFF15171A)
                TextPrimary = Color(0xFFF1F3F5)
                TextMuted = Color(0xFF8E95A0)
                GlassBorder = Color(0xFF3A3F47)    // Steel Border
            }
            ThemeMode.AMOLED -> {
                BgMatte = Color(0xFF000000)
                SurfaceSolid = Color(0xFF0B0C0E)
                SurfaceElevated = Color(0xFF16181C)
                GlassFill = Color(0xFF0D0E11)
                SheetGlassBg = Color(0xFF0D0E11)
                TextPrimary = Color(0xFFF1F3F5)
                TextMuted = Color(0xFF8A919C)
                GlassBorder = Color(0xFF2E333A)
            }
            ThemeMode.LIGHT -> {
                BgMatte = Color(0xFFE5E4DF)
                SurfaceSolid = Color(0xFFF2F1EC)
                SurfaceElevated = Color(0xFFD8D6CF)
                GlassFill = Color(0xFFEFEEEA)
                SheetGlassBg = Color(0xFFE5E4DF)
                TextPrimary = Color(0xFF1C1E21)
                TextMuted = Color(0xFF565C66)
                GlassBorder = Color(0xFF9EA4AD)
            }
        }
        GlassBorderWidth = 1.dp
        GlassBorderTop = GlassBorder
        GlassBorderBottom = GlassBorder
        AccentMint = accent
        OnAccent = onAcc
        PrimaryContainer = blendColors(SurfaceSolid, accent, 0.22f)
        OnPrimaryContainer = TextPrimary
        SecondaryAccent = if (isLight) Color(0xFF3A3F47) else Color(0xFFC0C6CF)
        OnSecondary = BgMatte
        SecondaryContainer = SurfaceElevated
        OnSecondaryContainer = TextPrimary
        TertiaryAccent = accent
        OnTertiary = onAcc
        TertiaryContainer = blendColors(SurfaceSolid, accent, 0.14f)
        OnTertiaryContainer = TextPrimary
        return
    }

    if (uiStyleMode == UiStyleMode.VINYL_ANALOG) {
        val defaultBrass = if (isLight) Color(0xFFB0772A) else Color(0xFFD49A45)
        val accent = if (useDynamic && artworkAccent != null) {
            shiftColorHue(artworkAccent, 0f, satScale = 0.68f, valScale = if (isLight) 0.62f else 0.86f)
        } else defaultBrass
        val onAcc = if (accent.luminance() > 0.45f) Color(0xFF1A1510) else Color(0xFFFAF3E6)

        when (mode) {
            ThemeMode.DARK -> {
                BgMatte = Color(0xFF1A1613)
                SurfaceSolid = Color(0xFF241E1A)
                SurfaceElevated = Color(0xFF302822)
                GlassFill = Color(0xFF241E1A)
                SheetGlassBg = Color(0xFF201A16)
                TextPrimary = Color(0xFFF2E8D5)
                TextMuted = Color(0xFFA69682)
                GlassBorder = Color(0xFF3A3027)
            }
            ThemeMode.AMOLED -> {
                BgMatte = Color(0xFF000000)
                SurfaceSolid = Color(0xFF13100E)
                SurfaceElevated = Color(0xFF1E1915)
                GlassFill = Color(0xFF13100E)
                SheetGlassBg = Color(0xFF110E0C)
                TextPrimary = Color(0xFFF0E6D2)
                TextMuted = Color(0xFF9B8C78)
                GlassBorder = Color(0xFF2E251D)
            }
            ThemeMode.LIGHT -> {
                BgMatte = Color(0xFFF3ECE0)
                SurfaceSolid = Color(0xFFFAF6EE)
                SurfaceElevated = Color(0xFFE8DFCE)
                GlassFill = Color(0xFFFAF6EE)
                SheetGlassBg = Color(0xFFF3ECE0)
                TextPrimary = Color(0xFF261F18)
                TextMuted = Color(0xFF6E6050)
                GlassBorder = Color(0xFFD8CCB8)
            }
        }
        GlassBorderWidth = 1.dp
        GlassBorderTop = GlassBorder
        GlassBorderBottom = GlassBorder
        AccentMint = accent
        OnAccent = onAcc
        PrimaryContainer = blendColors(SurfaceSolid, accent, 0.22f)
        OnPrimaryContainer = TextPrimary
        SecondaryAccent = if (isLight) Color(0xFF6E5A44) else Color(0xFFC5B197)
        OnSecondary = BgMatte
        SecondaryContainer = SurfaceElevated
        OnSecondaryContainer = TextPrimary
        TertiaryAccent = accent
        OnTertiary = onAcc
        TertiaryContainer = blendColors(SurfaceSolid, accent, 0.16f)
        OnTertiaryContainer = TextPrimary
        return
    }

    if (uiStyleMode == UiStyleMode.NEUMORPHISM) {
        if (isAmoled) {
            val defaultAccent = Color(0xFFBFA894) // desaturated warm taupe
            val calmSage = Color(0xFF9EB0A2)      // desaturated sage
            val accent = if (useDynamic && artworkAccent != null) {
                desaturateForAmoled(artworkAccent, maxSat = 0.34f, targetVal = 0.82f)
            } else defaultAccent
            val onAcc = if (accent.luminance() > 0.46f) Color(0xFF0D0D0D) else Color(0xFFECECEC)

            BgMatte = Color(0xFF000000)
            SurfaceSolid = Color(0xFF101010)
            SurfaceElevated = Color(0xFF1E1E20)
            GlassFill = Color(0xFF141414)
            SheetGlassBg = Color(0xFF111111)
            NeuLightShadow = Color(0xFF262626)
            NeuDarkShadow = Color(0xFF000000)
            NeuGradientLight = Color(0xFF1C1C1E)
            NeuGradientDark = Color(0xFF121212)
            NeuAccentBorder = accent
            TextPrimary = Color(0xFFEBEBEB)
            TextMuted = Color(0xFF9E9E9E)
            GlassBorder = Color(0xFF262626)
            GlassBorderTop = Color(0xFF262626)
            GlassBorderBottom = Color(0xFF262626)
            AccentMint = accent
            OnAccent = onAcc
            PrimaryContainer = Color(0xFF1C1C1E)
            OnPrimaryContainer = Color(0xFFEBEBEB)
            SecondaryAccent = calmSage
            OnSecondary = if (calmSage.luminance() > 0.46f) Color(0xFF0D0D0D) else Color(0xFFECECEC)
            SecondaryContainer = Color(0xFF1E1E20)
            OnSecondaryContainer = Color(0xFFE5E5E5)
            TertiaryAccent = calmSage
            OnTertiary = if (calmSage.luminance() > 0.46f) Color(0xFF0D0D0D) else Color(0xFFECECEC)
            TertiaryContainer = Color(0xFF1E1E20)
            OnTertiaryContainer = Color(0xFFE5E5E5)
            return
        }

        // Warm Greige & Taupe Soft UI palette (calmer, warmer than cool blue)
        val base = if (isLight) Color(0xFFEAE6DF) else Color(0xFF262421)
        // 135° light source: highlight top-left, shadow bottom-right
        val lightSh = if (isLight) Color(0xFFFAF8F5) else Color(0xFF32302C)
        val darkSh = if (isLight) Color(0xFFC8C2B8) else Color(0xFF1A1816)
        // Subtle diagonal gradients for Concave / Convex surfaces
        val gradLight = blendColors(base, lightSh, 0.55f)
        val gradDark = blendColors(base, darkSh, 0.45f)

        val defaultAccent = if (isLight) Color(0xFF8E6E53) else Color(0xFFC7A98E)
        val calmSage = if (isLight) Color(0xFF6B8271) else Color(0xFF9BB3A1)
        val accent = if (useDynamic && artworkAccent != null) {
            shiftColorHue(artworkAccent, 0f, satScale = 0.72f, valScale = if (isLight) 0.62f else 0.84f)
        } else defaultAccent
        val onAcc = if (accent.luminance() > 0.46f) Color(0xFF262421) else Color(0xFFFAF8F5)

        BgMatte = base
        SurfaceSolid = base
        SurfaceElevated = if (isLight) Color(0xFFDDD8CF) else Color(0xFF2E2B27)
        GlassFill = base
        SheetGlassBg = base
        NeuLightShadow = lightSh
        NeuDarkShadow = darkSh
        NeuGradientLight = gradLight
        NeuGradientDark = gradDark
        NeuAccentBorder = accent
        TextPrimary = if (isLight) Color(0xFF38342E) else Color(0xFFEAE6DF)
        TextMuted = if (isLight) Color(0xFF6E685F) else Color(0xFFA39E95)
        GlassBorder = accent.copy(alpha = if (isLight) 0.22f else 0.24f)
        GlassBorderTop = lightSh.copy(alpha = 0.65f)
        GlassBorderBottom = darkSh.copy(alpha = 0.65f)
        AccentMint = accent
        OnAccent = onAcc
        PrimaryContainer = blendColors(base, accent, 0.16f)
        OnPrimaryContainer = accent
        SecondaryAccent = calmSage
        OnSecondary = if (calmSage.luminance() > 0.46f) Color(0xFF262421) else Color(0xFFFAF8F5)
        SecondaryContainer = blendColors(base, calmSage, 0.14f)
        OnSecondaryContainer = calmSage
        TertiaryAccent = calmSage
        OnTertiary = if (calmSage.luminance() > 0.46f) Color(0xFF262421) else Color(0xFFFAF8F5)
        TertiaryContainer = blendColors(base, calmSage, 0.14f)
        OnTertiaryContainer = calmSage
        return
    }

    if (uiStyleMode == UiStyleMode.M3_EXPRESSIVE) {
        // Palet Slate & Steel Blue. Latar/permukaan selalu tetap; dynamic color hanya mengubah aksen.
        fun c(light: Long, dark: Long, amoled: Long = dark) =
            Color(if (isLight) light else if (isAmoled) amoled else dark)

        val background = c(0xFFF1F4F6, 0xFF14171A, 0xFF000000)
        val surface = c(0xFFE6EBEF, 0xFF1E2328, 0xFF121518)
        val elevated = c(0xFFDCE2E8, 0xFF272E35)
        val textMain = c(0xFF1A2026, 0xFFE2E7EC)
        val dynamicAccent = if (useDynamic) artworkAccent else null
        val primary = when {
            dynamicAccent == null -> c(0xFF4A657A, 0xFF8FA5B8)
            isLight -> shiftColorHue(dynamicAccent, 0f, satScale = 0.85f, valScale = 0.65f)
            else -> shiftColorHue(dynamicAccent, 0f, satScale = 0.55f, valScale = 0.85f)
        }
        val onPrimary = when {
            dynamicAccent == null -> c(0xFFF4F7F9, 0xFF101920)
            primary.luminance() > 0.3f -> Color(0xFF101920)
            else -> Color(0xFFF4F7F9)
        }
        val primaryContainer =
            if (dynamicAccent == null) c(0xFFD0DCE5, 0xFF2A3B4A) else blendColors(surface, primary, 0.24f)

        BgMatte = background
        SurfaceSolid = surface
        SurfaceElevated = elevated
        GlassFill = surface
        SheetGlassBg = surface
        SurfaceContainerLowest = background
        SurfaceContainerLow = surface
        SurfaceContainerHigh = elevated
        SurfaceContainerHighest = elevated
        TextPrimary = textMain
        TextMuted = c(0xFF5B6773, 0xFF8F9BA6)
        M3eOutline = c(0xFFC8D1D9, 0xFF333C45)
        DangerRed = c(0xFFB84242, 0xFFE07A7A)
        M3eDangerContainer = c(0xFFF2DFDF, 0xFF2C2224)
        SheetScrim = if (isLight) Color(0xFF14171A).copy(alpha = 0.38f) else Color.Black.copy(alpha = 0.58f)

        AccentMint = primary
        OnAccent = onPrimary
        PrimaryContainer = primaryContainer
        OnPrimaryContainer = textMain
        SecondaryAccent = primary
        OnSecondary = onPrimary
        SecondaryContainer = elevated
        OnSecondaryContainer = textMain
        TertiaryAccent = primary
        OnTertiary = onPrimary
        TertiaryContainer = elevated
        OnTertiaryContainer = textMain

        GlassBorder = Color.Transparent
        GlassBorderTop = Color.Transparent
        GlassBorderBottom = Color.Transparent
        return
    }

    val defaultMono = if (mode == ThemeMode.LIGHT) Color(0xFF121316) else Color(0xFFF2F2F2)
    val accent = if (useDynamic && artworkAccent != null) {
        val lum = artworkAccent.luminance()
        when {
            mode == ThemeMode.LIGHT && lum > 0.42f -> Color(
                red = (artworkAccent.red * 0.58f).coerceIn(0f, 1f),
                green = (artworkAccent.green * 0.58f).coerceIn(0f, 1f),
                blue = (artworkAccent.blue * 0.58f).coerceIn(0f, 1f)
            )
            mode != ThemeMode.LIGHT && lum < 0.36f -> Color(
                red = (artworkAccent.red + (1f - artworkAccent.red) * 0.45f).coerceIn(0f, 1f),
                green = (artworkAccent.green + (1f - artworkAccent.green) * 0.45f).coerceIn(0f, 1f),
                blue = (artworkAccent.blue + (1f - artworkAccent.blue) * 0.45f).coerceIn(0f, 1f)
            )
            else -> artworkAccent
        }
    } else defaultMono
    val onAcc = if (accent.luminance() > 0.45f) Color(0xFF0A0A0B) else Color(0xFFF7F7F7)

    when (mode) {
        ThemeMode.DARK -> {
            BgMatte = Color(0xFF0A0A0B)
            SurfaceSolid = Color(0xFF141517)
            SurfaceElevated = Color(0xFF1E2024)
            GlassFill = Color(0xFF141518)
            SheetGlassBg = Color(0xFF111214)
            GlassBorder = Color.White.copy(alpha = 0.085f)
            GlassBorderTop = Color.White.copy(alpha = 0.14f)
            GlassBorderBottom = Color.White.copy(alpha = 0.04f)
            TextPrimary = Color(0xFFF5F5F5)
            TextMuted = Color(0xFF9499A0)
        }
        ThemeMode.AMOLED -> {
            BgMatte = Color(0xFF000000)
            SurfaceSolid = Color(0xFF101010)
            SurfaceElevated = Color(0xFF1E1E20)
            GlassFill = Color(0xFF141414)
            SheetGlassBg = Color(0xFF111111)
            GlassBorder = Color(0xFF262626)
            GlassBorderTop = Color(0xFF262626)
            GlassBorderBottom = Color(0xFF262626)
            TextPrimary = Color(0xFFEBEBEB)
            TextMuted = Color(0xFF9E9E9E)
        }
        ThemeMode.LIGHT -> {
            BgMatte = Color(0xFFF5F6F8)
            SurfaceSolid = Color(0xFFFFFFFF)
            SurfaceElevated = Color(0xFFECEEF2)
            GlassFill = Color(0xFFFFFFFF)
            SheetGlassBg = Color(0xFFF8F9FB)
            GlassBorder = Color.Black.copy(alpha = 0.06f)
            GlassBorderTop = Color.Black.copy(alpha = 0.09f)
            GlassBorderBottom = Color.Black.copy(alpha = 0.03f)
            TextPrimary = Color(0xFF121316)
            TextMuted = Color(0xFF636A72)
        }
    }
    val finalAccent = if (isAmoled && useDynamic && artworkAccent != null) {
        desaturateForAmoled(accent, maxSat = 0.36f, targetVal = 0.84f)
    } else if (isAmoled) {
        Color(0xFFE5E5E5)
    } else accent
    val finalOnAcc = if (finalAccent.luminance() > 0.45f) Color(0xFF0D0D0D) else Color(0xFFECECEC)
    AccentMint = finalAccent
    OnAccent = finalOnAcc
    PrimaryContainer = SurfaceElevated
    OnPrimaryContainer = TextPrimary
    SecondaryAccent = accent
    OnSecondary = onAcc
    SecondaryContainer = SurfaceElevated
    OnSecondaryContainer = TextPrimary
    TertiaryAccent = accent
    OnTertiary = onAcc
    TertiaryContainer = SurfaceElevated
    OnTertiaryContainer = TextPrimary
}

private suspend fun readRealSampleRateHz(filePath: String?): Int? = withContext(Dispatchers.IO) {
    if (filePath.isNullOrBlank()) return@withContext null
    val extractor = MediaExtractor()
    try {
        extractor.setDataSource(filePath)
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/") && format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                return@withContext format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            }
        }
        null
    } catch (_: Throwable) {
        null
    } finally {
        runCatching { extractor.release() }
    }
}

private val dominantColorCache = object : java.util.LinkedHashMap<String, Color>(48, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Color>?): Boolean = size > 48
}

private suspend fun extractDominantColor(context: Context, uri: Uri?): Color? = withContext(Dispatchers.IO) {
    if (uri == null) return@withContext null
    val cacheKey = uri.toString()
    synchronized(dominantColorCache) { dominantColorCache[cacheKey] }?.let { return@withContext it }
    runCatching {
        val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
        val bmp: Bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return@withContext null

        var rSum = 0L; var gSum = 0L; var bSum = 0L; var count = 0L
        try {
            val w = bmp.width
            val h = bmp.height
            val step = (minOf(w, h) / 14).coerceAtLeast(1)
            var y = 0
            while (y < h) {
                var x = 0
                while (x < w) {
                    val p = bmp.getPixel(x, y)
                    val r = (p shr 16) and 0xFF
                    val g = (p shr 8) and 0xFF
                    val b = p and 0xFF
                    val maxC = maxOf(r, g, b)
                    val minC = minOf(r, g, b)
                    if (maxC in 45..245 && (maxC - minC) >= 18) {
                        rSum += r; gSum += g; bSum += b; count++
                    }
                    x += step
                }
                y += step
            }
        } finally {
            bmp.recycle()
        }
        if (count == 0L) null
        else Color(
            (rSum / count).toInt().coerceIn(70, 235),
            (gSum / count).toInt().coerceIn(70, 235),
            (bSum / count).toInt().coerceIn(70, 235)
        ).also { result -> synchronized(dominantColorCache) { dominantColorCache[cacheKey] = result } }
    }.getOrNull()
}

private fun Modifier.bounceClick(onClick: () -> Unit): Modifier = bounceClickPressable(onClick, null)

private fun Modifier.bounceClickPressable(onClick: () -> Unit, onPressChange: ((Boolean) -> Unit)?): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    if (onPressChange != null) LaunchedEffect(pressed) { onPressChange(pressed) }
    val scale by animateFloatAsState(
        targetValue = when {
            !pressed -> 1f
            ZineEnabled -> 0.95f
            SwissEnabled -> 0.985f
            CassetteEnabled -> 0.97f
            VinylEnabled -> 0.955f
            ExpressiveEnabled -> 0.94f
            else -> 0.96f
        },
        animationSpec = when {
            ZineEnabled -> tween(durationMillis = 60, easing = LinearEasing)
            SwissEnabled -> tween(durationMillis = 65, easing = LinearEasing)
            CassetteEnabled -> tween(durationMillis = 80, easing = FastOutSlowInEasing)
            VinylEnabled -> spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
            ExpressiveEnabled -> spring(dampingRatio = 0.8f, stiffness = 380f)
            else -> spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
        },
        label = "BounceScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

private fun Modifier.noRippleClickable(onClick: () -> Unit): Modifier = composed {
    this.clickable(
        indication = null,
        interactionSource = remember { MutableInteractionSource() },
        onClick = onClick
    )
}

private fun buildMediaItem(song: Song): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(song.title)
        .setArtist(song.artist)
        .setAlbumTitle(song.album)
        .setArtworkUri(song.albumArtUri)
        .setIsPlayable(true)
        .build()

    return MediaItem.Builder()
        .setMediaId(song.id.toString())
        .setUri(song.uri)
        .setMediaMetadata(metadata)
        .build()
}

private val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)


private val ArchivoFamily = FontFamily(
    Font(R.font.archivo_medium, FontWeight.Medium),
    Font(R.font.archivo_black, FontWeight.Bold),
    Font(R.font.archivo_black, FontWeight.Black),
)
private val BarlowFamily = FontFamily(
    Font(R.font.barlow_light, FontWeight.Light),
    Font(R.font.barlow_regular, FontWeight.Normal),
    Font(R.font.barlow_medium, FontWeight.Medium),
)
private val PlexMonoFamily = FontFamily(
    Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_mono_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_mono_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_mono_bold, FontWeight.Bold),
)
private val CourierFamily = FontFamily(
    Font(R.font.courier_prime_regular, FontWeight.Normal),
    Font(R.font.courier_prime_bold, FontWeight.Bold),
)
private val SpecialEliteFamily = FontFamily(
    Font(R.font.special_elite_regular, FontWeight.Normal),
)
private val DmSerifFamily = FontFamily(
    Font(R.font.dm_serif_display_regular, FontWeight.Normal),
)
private val SourceSerifFamily = FontFamily(
    Font(R.font.source_serif4_regular, FontWeight.Normal),
    Font(R.font.source_serif4_semibold, FontWeight.SemiBold),
)
private val JakartaFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)
private val NunitoFamily = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
)

// Skala tipografi tunggal (sp). Semua fontSize di aplikasi memakai langkah ini.
object AppType {
    val Caption = 11.sp
    val Label = 12.sp
    val Body = 14.sp
    val BodyLarge = 16.sp
    val Title = 18.sp
    val Headline = 22.sp
    val Display = 28.sp
    val Hero = 36.sp
    val Huge = 44.sp
}

private val AppTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = InterFontFamily),
        displayMedium = base.displayMedium.copy(fontFamily = InterFontFamily),
        displaySmall = base.displaySmall.copy(fontFamily = InterFontFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = InterFontFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = InterFontFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = InterFontFamily),
        titleLarge = base.titleLarge.copy(fontFamily = InterFontFamily),
        titleMedium = base.titleMedium.copy(fontFamily = InterFontFamily),
        titleSmall = base.titleSmall.copy(fontFamily = InterFontFamily),
        bodyLarge = base.bodyLarge.copy(fontFamily = InterFontFamily),
        bodyMedium = base.bodyMedium.copy(fontFamily = InterFontFamily),
        bodySmall = base.bodySmall.copy(fontFamily = InterFontFamily),
        labelLarge = base.labelLarge.copy(fontFamily = InterFontFamily),
        labelMedium = base.labelMedium.copy(fontFamily = InterFontFamily),
        labelSmall = base.labelSmall.copy(fontFamily = InterFontFamily),
    )
}

// Gaya yang masih memakai Inter (default) diganti ke font tema. Gaya yang sudah eksplisit (Zine, Cassette, Vinyl) tidak berubah.
private fun TextStyle.withThemeFamily(family: FontFamily): TextStyle =
    if (fontFamily == InterFontFamily) copy(fontFamily = family) else this

private fun Typography.withThemeFamily(family: FontFamily): Typography = copy(
    displayLarge = displayLarge.withThemeFamily(family),
    displayMedium = displayMedium.withThemeFamily(family),
    displaySmall = displaySmall.withThemeFamily(family),
    headlineLarge = headlineLarge.withThemeFamily(family),
    headlineMedium = headlineMedium.withThemeFamily(family),
    headlineSmall = headlineSmall.withThemeFamily(family),
    titleLarge = titleLarge.withThemeFamily(family),
    titleMedium = titleMedium.withThemeFamily(family),
    titleSmall = titleSmall.withThemeFamily(family),
    bodyLarge = bodyLarge.withThemeFamily(family),
    bodyMedium = bodyMedium.withThemeFamily(family),
    bodySmall = bodySmall.withThemeFamily(family),
    labelLarge = labelLarge.withThemeFamily(family),
    labelMedium = labelMedium.withThemeFamily(family),
    labelSmall = labelSmall.withThemeFamily(family),
)

private fun Typography.allInter(): Typography {
    fun TextStyle.inter() = copy(fontFamily = InterFontFamily)
    return copy(
        displayLarge = displayLarge.inter(), displayMedium = displayMedium.inter(), displaySmall = displaySmall.inter(),
        headlineLarge = headlineLarge.inter(), headlineMedium = headlineMedium.inter(), headlineSmall = headlineSmall.inter(),
        titleLarge = titleLarge.inter(), titleMedium = titleMedium.inter(), titleSmall = titleSmall.inter(),
        bodyLarge = bodyLarge.inter(), bodyMedium = bodyMedium.inter(), bodySmall = bodySmall.inter(),
        labelLarge = labelLarge.inter(), labelMedium = labelMedium.inter(), labelSmall = labelSmall.inter()
    )
}

private fun activeTypography(): Typography {
    val base = activeTypographyBase()
    // Display, headline, dan title memakai font tema.
    val heading: FontFamily? = when {
        SwissEnabled -> ArchivoFamily
        BraunEnabled -> BarlowFamily
        NeuEnabled -> NunitoFamily
        ExpressiveEnabled -> JakartaFamily
        TerminalEnabled -> PlexMonoFamily
        else -> null
    }
    // Label mengikuti identitas Terminal & Blueprint, selain itu Inter.
    val labelFamily: FontFamily = if (TerminalEnabled || BlueprintEnabled) PlexMonoFamily else InterFontFamily

    fun TextStyle.asHeading(): TextStyle =
        if (heading != null && fontFamily == InterFontFamily) copy(fontFamily = heading) else this
    fun TextStyle.asBody(): TextStyle = copy(fontFamily = InterFontFamily)
    fun TextStyle.asLabel(): TextStyle = copy(fontFamily = labelFamily)

    return base.copy(
        displayLarge = base.displayLarge.asHeading(),
        displayMedium = base.displayMedium.asHeading(),
        displaySmall = base.displaySmall.asHeading(),
        headlineLarge = base.headlineLarge.asHeading(),
        headlineMedium = base.headlineMedium.asHeading(),
        headlineSmall = base.headlineSmall.asHeading(),
        titleLarge = base.titleLarge.asHeading(),
        titleMedium = base.titleMedium.asHeading(),
        titleSmall = base.titleSmall.asHeading(),
        bodyLarge = base.bodyLarge.asBody(),
        bodyMedium = base.bodyMedium.asBody(),
        bodySmall = base.bodySmall.asBody(),
        labelLarge = base.labelLarge.asLabel(),
        labelMedium = base.labelMedium.asLabel(),
        labelSmall = base.labelSmall.asLabel()
    )
}

private fun activeTypographyBase(): Typography = when {
    ZineEnabled -> AppTypography.copy(
        displayLarge = AppTypography.displayLarge.copy(fontFamily = SpecialEliteFamily, fontWeight = FontWeight.Black),
        displayMedium = AppTypography.displayMedium.copy(fontFamily = SpecialEliteFamily, fontWeight = FontWeight.Black),
        displaySmall = AppTypography.displaySmall.copy(fontFamily = SpecialEliteFamily, fontWeight = FontWeight.Black),
        headlineLarge = AppTypography.headlineLarge.copy(fontFamily = SpecialEliteFamily, fontWeight = FontWeight.Black),
        headlineMedium = AppTypography.headlineMedium.copy(fontFamily = SpecialEliteFamily, fontWeight = FontWeight.Black),
        headlineSmall = AppTypography.headlineSmall.copy(fontFamily = SpecialEliteFamily, fontWeight = FontWeight.Bold),
        titleLarge = AppTypography.titleLarge.copy(fontFamily = CourierFamily, fontWeight = FontWeight.Black),
        titleMedium = AppTypography.titleMedium.copy(fontFamily = CourierFamily, fontWeight = FontWeight.Bold),
        labelLarge = AppTypography.labelLarge.copy(fontFamily = CourierFamily, fontWeight = FontWeight.Bold),
        labelMedium = AppTypography.labelMedium.copy(fontFamily = CourierFamily, fontWeight = FontWeight.Bold),
        labelSmall = AppTypography.labelSmall.copy(fontFamily = CourierFamily, fontWeight = FontWeight.Bold)
    )
    SwissEnabled -> AppTypography.copy(
        displayLarge = AppTypography.displayLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.8).sp),
        displayMedium = AppTypography.displayMedium.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.6).sp),
        headlineLarge = AppTypography.headlineLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.6).sp),
        headlineMedium = AppTypography.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
        titleLarge = AppTypography.titleLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.4).sp),
        titleMedium = AppTypography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
        labelLarge = AppTypography.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp)
    )
    CassetteEnabled -> AppTypography.copy(
        displayLarge = AppTypography.displayLarge.copy(fontFamily = PlexMonoFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
        displayMedium = AppTypography.displayMedium.copy(fontFamily = PlexMonoFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
        displaySmall = AppTypography.displaySmall.copy(fontFamily = PlexMonoFamily, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
        headlineLarge = AppTypography.headlineLarge.copy(fontFamily = PlexMonoFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
        headlineMedium = AppTypography.headlineMedium.copy(fontFamily = PlexMonoFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp),
        headlineSmall = AppTypography.headlineSmall.copy(fontFamily = PlexMonoFamily, fontWeight = FontWeight.SemiBold),
        titleLarge = AppTypography.titleLarge.copy(fontFamily = PlexMonoFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
        titleMedium = AppTypography.titleMedium.copy(fontFamily = PlexMonoFamily, fontWeight = FontWeight.SemiBold),
        labelLarge = AppTypography.labelLarge.copy(fontFamily = PlexMonoFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
        labelMedium = AppTypography.labelMedium.copy(fontFamily = PlexMonoFamily, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp),
        labelSmall = AppTypography.labelSmall.copy(fontFamily = PlexMonoFamily, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp)
    )
    VinylEnabled -> AppTypography.copy(
        displayLarge = AppTypography.displayLarge.copy(fontFamily = DmSerifFamily, fontWeight = FontWeight.Bold),
        displayMedium = AppTypography.displayMedium.copy(fontFamily = DmSerifFamily, fontWeight = FontWeight.Bold),
        displaySmall = AppTypography.displaySmall.copy(fontFamily = DmSerifFamily, fontWeight = FontWeight.SemiBold),
        headlineLarge = AppTypography.headlineLarge.copy(fontFamily = DmSerifFamily, fontWeight = FontWeight.Bold),
        headlineMedium = AppTypography.headlineMedium.copy(fontFamily = DmSerifFamily, fontWeight = FontWeight.SemiBold),
        headlineSmall = AppTypography.headlineSmall.copy(fontFamily = DmSerifFamily, fontWeight = FontWeight.SemiBold),
        titleLarge = AppTypography.titleLarge.copy(fontFamily = SourceSerifFamily, fontWeight = FontWeight.Bold),
        titleMedium = AppTypography.titleMedium.copy(fontFamily = SourceSerifFamily, fontWeight = FontWeight.SemiBold)
    )
    ExpressiveEnabled -> AppTypography.copy(
        displayLarge = AppTypography.displayLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.0).sp),
        displayMedium = AppTypography.displayMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.7).sp),
        displaySmall = AppTypography.displaySmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        headlineLarge = AppTypography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        headlineMedium = AppTypography.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
        headlineSmall = AppTypography.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
        titleLarge = AppTypography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp),
        titleMedium = AppTypography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.1).sp),
        labelLarge = AppTypography.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp),
        labelMedium = AppTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.3.sp)
    )
    else -> AppTypography
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        request90HzRefreshRate()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        appRes = resources
        setContent {
            val context = LocalContext.current
            val view = LocalView.current
            var themeMode by remember { mutableStateOf(LocalStore.getThemeMode(context)) }
            var useDynamicColor by remember { mutableStateOf(LocalStore.getUseDynamicColor(context)) }
            var uiStyleMode by remember { mutableStateOf(loadUiStyleMode(context)) }
            var artworkAccent by remember { mutableStateOf<Color?>(null) }

            remember(themeMode, useDynamicColor, artworkAccent, uiStyleMode) {
                applyThemePalette(themeMode, useDynamicColor, artworkAccent, uiStyleMode)
            }

            // Warna ikon status & navigation bar mengikuti latar tema yang tampil, bukan mode sistem.
            // Dengan begitu tema yang selalu gelap (Terminal, Blueprint) tetap punya ikon terang.
            LaunchedEffect(BgMatte, uiStyleMode) {
                val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
                val isLight = BgMatte.luminance() > 0.5f
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = isLight
                controller.isAppearanceLightNavigationBars = isLight
            }

            val scheme = if (themeMode == ThemeMode.LIGHT) {
                lightColorScheme(
                    primary = AccentMint, onPrimary = OnAccent,
                    primaryContainer = PrimaryContainer, onPrimaryContainer = OnPrimaryContainer,
                    secondary = SecondaryAccent, onSecondary = OnSecondary,
                    secondaryContainer = SecondaryContainer, onSecondaryContainer = OnSecondaryContainer,
                    tertiary = TertiaryAccent, onTertiary = OnTertiary,
                    tertiaryContainer = TertiaryContainer, onTertiaryContainer = OnTertiaryContainer,
                    background = BgMatte, onBackground = TextPrimary,
                    surface = SurfaceSolid, onSurface = TextPrimary,
                    surfaceVariant = SurfaceElevated, onSurfaceVariant = TextMuted
                )
            } else {
                darkColorScheme(
                    primary = AccentMint, onPrimary = OnAccent,
                    primaryContainer = PrimaryContainer, onPrimaryContainer = OnPrimaryContainer,
                    secondary = SecondaryAccent, onSecondary = OnSecondary,
                    secondaryContainer = SecondaryContainer, onSecondaryContainer = OnSecondaryContainer,
                    tertiary = TertiaryAccent, onTertiary = OnTertiary,
                    tertiaryContainer = TertiaryContainer, onTertiaryContainer = OnTertiaryContainer,
                    background = BgMatte, onBackground = TextPrimary,
                    surface = SurfaceSolid, onSurface = TextPrimary,
                    surfaceVariant = SurfaceElevated, onSurfaceVariant = TextMuted
                )
            }

            val themedScheme = if (ExpressiveEnabled) {
                scheme.copy(
                    outline = M3eOutline, outlineVariant = M3eOutline,
                    error = DangerRed, errorContainer = M3eDangerContainer,
                    surfaceContainerLowest = BgMatte, surfaceContainerLow = SurfaceSolid,
                    surfaceContainer = SurfaceSolid, surfaceContainerHigh = SurfaceElevated,
                    surfaceContainerHighest = SurfaceElevated, scrim = SheetScrim
                )
            } else scheme

            MaterialTheme(
                colorScheme = themedScheme,
                typography = activeTypography().allInter(),
                shapes = if (sharpCorners) Shapes(
                    extraSmall = RoundedCornerShape(0.dp), small = RoundedCornerShape(0.dp), medium = RoundedCornerShape(0.dp),
                    large = RoundedCornerShape(0.dp), extraLarge = RoundedCornerShape(0.dp)
                ) else Shapes()
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = BgMatte) {
                    MusicAppRoot(
                        themeMode = themeMode,
                        useDynamicColor = useDynamicColor,
                        uiStyleMode = uiStyleMode,
                        onArtworkAccentChange = { artworkAccent = it },
                        onThemeModeChange = {
                            themeMode = it
                            LocalStore.setThemeMode(context, it)
                        },
                        onDynamicColorChange = {
                            useDynamicColor = it
                            LocalStore.setUseDynamicColor(context, it)
                        },
                        onUiStyleModeChange = {
                            uiStyleMode = it
                            saveUiStyleMode(context, it)
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        request90HzRefreshRate()
    }

    private fun request90HzRefreshRate() {
        val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        } ?: return

        val currentMode = currentDisplay.mode
        val targetMode = currentDisplay.supportedModes
            .filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            .minByOrNull { abs(it.refreshRate - 90f) }

        window.attributes = window.attributes.apply {
            if (targetMode != null) {
                preferredDisplayModeId = targetMode.modeId
            }
            preferredRefreshRate = 90f
        }
    }
}

private data class DeletedPlaylist(val playlist: CustomPlaylist, val index: Int, val pinnedIds: List<String>)
private data class QueueBackup(val queue: List<Song>, val song: Song?, val index: Int, val positionMs: Long, val sourceName: String, val wasPlaying: Boolean)

// Single source of truth for tab-to-tab motion (bottom navigation and Library sub-tabs)
private fun androidx.compose.animation.AnimatedContentTransitionScope<*>.tabSlideTransform(forward: Boolean): androidx.compose.animation.ContentTransform {
    val dir = if (forward) 1 else -1
    return (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it * dir / 10 } +
        fadeIn(tween(200, easing = FastOutSlowInEasing)))
        .togetherWith(
            slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it * dir / 10 } +
                fadeOut(tween(160, easing = FastOutSlowInEasing))
        )
        .using(SizeTransform(clip = false))
}

private enum class AppTab(val index: Int) { HOME(0), LIBRARY(1), PLAYLISTS(2), SEARCH(3) }
private enum class LibraryFilter(val index: Int, private val labelRes: Int) {
    SONGS(0, R.string.songs_4),
    ARTISTS(1, R.string.artists_2),
    ALBUMS(2, R.string.albums_2);
    val label: String get() = tr(labelRes)
}
private enum class SongSortOption(private val labelRes: Int) { NAME(R.string.name), DATE(R.string.date), PLAYS(R.string.plays); val label: String get() = tr(labelRes) }
private enum class GroupSortOption(private val labelRes: Int) { NAME(R.string.name), COUNT(R.string.song_count); val label: String get() = tr(labelRes) }
private enum class PlaylistSortOption(private val labelRes: Int) { NAME(R.string.name), DATE(R.string.date), DURATION(R.string.duration); val label: String get() = tr(labelRes) }
private enum class PlaylistsTabSortOption(private val labelRes: Int) {
    NAME(R.string.name),
    DATE_MODIFIED(R.string.date_modified),
    SONG_COUNT(R.string.song_count),
    DURATION(R.string.duration);
    val label: String get() = tr(labelRes)
}

private const val MAX_PINNED_PLAYLISTS = 7
private const val PINNED_PREFS_NAME = "suara_lokal_pinned_playlists"
private const val KEY_PINNED_IDS = "pinned_ids"
private const val KEY_MODIFIED_MAP = "playlist_modified_at"

private fun loadPlaylistModifiedMap(context: Context): Map<String, Long> {
    val raw = context.getSharedPreferences(PINNED_PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_MODIFIED_MAP, "")
        .orEmpty()
    if (raw.isBlank()) return emptyMap()
    return raw.split(";").mapNotNull { entry ->
        val parts = entry.split(":")
        if (parts.size == 2) {
            val id = parts[0]
            val ts = parts[1].toLongOrNull()
            if (id.isNotBlank() && ts != null) id to ts else null
        } else null
    }.toMap()
}

private fun savePlaylistModifiedAt(context: Context, playlistId: String, timestampMs: Long = System.currentTimeMillis()) {
    val current = loadPlaylistModifiedMap(context).toMutableMap()
    current[playlistId] = timestampMs
    val encoded = current.entries.joinToString(";") { "${it.key}:${it.value}" }
    context.getSharedPreferences(PINNED_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_MODIFIED_MAP, encoded)
        .apply()
}

private fun loadPinnedPlaylistIds(context: Context): List<String> {
    val raw = context.getSharedPreferences(PINNED_PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_PINNED_IDS, "")
        .orEmpty()
    if (raw.isBlank()) return emptyList()
    return raw.split(",").filter { it.isNotBlank() }.distinct().take(MAX_PINNED_PLAYLISTS)
}

private fun savePinnedPlaylistIds(context: Context, ids: List<String>) {
    context.getSharedPreferences(PINNED_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_PINNED_IDS, ids.distinct().take(MAX_PINNED_PLAYLISTS).joinToString(","))
        .apply()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MusicAppRoot(
    themeMode: ThemeMode,
    useDynamicColor: Boolean,
    uiStyleMode: UiStyleMode,
    onArtworkAccentChange: (Color?) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onUiStyleModeChange: (UiStyleMode) -> Unit
) {
    val context = LocalContext.current
    val requiredPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else Manifest.permission.READ_EXTERNAL_STORAGE

    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, requiredPermission) == PackageManager.PERMISSION_GRANTED)
    }
    var permissionDenied by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        if (!granted) {
            permissionDenied = true
            LibraryScanning = false
        }
    }
    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(requiredPermission)
    }

    var rawSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var hideShortAudio by remember { mutableStateOf(LocalStore.getHideShortAudio(context)) }
    val songs = remember(rawSongs, hideShortAudio) {
        if (hideShortAudio) rawSongs.filter { it.durationMs >= 30_000L } else rawSongs
    }

    var favoriteIds by remember { mutableStateOf(LocalStore.getFavorites(context)) }
    var recentIds by remember { mutableStateOf(LocalStore.getRecentlyPlayed(context)) }
    var playCounts by remember { mutableStateOf(LocalStore.getPlayCounts(context)) }
    var playlists by remember { mutableStateOf(LocalStore.getPlaylists(context)) }
    var pinnedPlaylistIds by remember { mutableStateOf(loadPinnedPlaylistIds(context)) }
    var playlistModifiedMap by remember { mutableStateOf(loadPlaylistModifiedMap(context)) }
    var crossfadeSec by remember {
        mutableIntStateOf(LocalStore.getCrossfadeSeconds(context).also { CrossfadeConfig.seconds = it })
    }

    var activeTab by remember { mutableStateOf(AppTab.HOME) }
    var showSettings by remember { mutableStateOf(false) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var expandedShelf by remember { mutableStateOf<Pair<String, List<Song>>?>(null) }
    var selectedArtist by remember { mutableStateOf<ArtistGroup?>(null) }
    var selectedAlbum by remember { mutableStateOf<AlbumGroup?>(null) }
    var selectedPlaylist by remember { mutableStateOf<CustomPlaylist?>(null) }

    val backStack = remember { mutableStateListOf<DetailRoute>() }
    fun openRoute(route: DetailRoute) {
        backStack.add(route)
        when (route) {
            is DetailRoute.PlaylistPage -> selectedPlaylist = route.playlist
            is DetailRoute.ArtistPage -> selectedArtist = route.artist
            is DetailRoute.AlbumPage -> selectedAlbum = route.album
        }
    }
    // Hanya menutup halaman paling atas (yang terakhir dibuka)
    fun closeTopRoute() {
        val top = backStack.removeLastOrNull() ?: return
        when (top) {
            is DetailRoute.PlaylistPage -> selectedPlaylist = null
            is DetailRoute.ArtistPage -> selectedArtist = null
            is DetailRoute.AlbumPage -> selectedAlbum = null
        }
    }
    fun clearDetailRoutes() {
        backStack.clear()
        selectedPlaylist = null; selectedArtist = null; selectedAlbum = null
    }
    var searchQuery by remember { mutableStateOf("") }

    var controller by remember { mutableStateOf<MediaController?>(null) }
    var currentSong by remember { mutableStateOf<Song?>(null) }
    var activeQueue by remember { mutableStateOf<List<Song>>(emptyList()) }
    var originalQueue by remember { mutableStateOf<List<Song>>(emptyList()) }
    var lastTrackedSongId by remember { mutableStateOf<Long?>(null) }
    var currentSourceName by remember { mutableStateOf(tr(R.string.library)) }
    var isPlaying by remember { mutableStateOf(false) }
    var isShuffle by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var eqEnabled by remember { mutableStateOf(EqualizerController.isEnabled) }
    var sessionRestored by remember { mutableStateOf(false) }

    var sleepTimerEndMs by remember { mutableStateOf<Long?>(null) }
    var sleepAtEndOfTrack by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var clearedQueueBackup by remember { mutableStateOf<QueueBackup?>(null) }

    var pendingDeleteQueue by remember { mutableStateOf<List<Song>>(emptyList()) }
    var infoSong by remember { mutableStateOf<Song?>(null) }
    var addPlaylistSongs by remember { mutableStateOf<List<Song>?>(null) }
    var confirmDeleteSongs by remember { mutableStateOf<List<Song>?>(null) }
    var actionSheetSong by remember { mutableStateOf<Song?>(null) }
    var actionSheetFromNowPlaying by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var deletedPlaylistBackup by remember { mutableStateOf<DeletedPlaylist?>(null) }
    LaunchedEffect(deletedPlaylistBackup) {
        if (deletedPlaylistBackup != null) {
            delay(5000)
            deletedPlaylistBackup = null
        }
    }

    BackHandler(
        enabled = showNowPlaying || showSettings || backStack.isNotEmpty() ||
            expandedShelf != null || infoSong != null || addPlaylistSongs != null ||
            confirmDeleteSongs != null || actionSheetSong != null || showSleepTimerSheet ||
            activeTab != AppTab.HOME
    ) {
        when {
            actionSheetSong != null -> actionSheetSong = null
            showSleepTimerSheet -> showSleepTimerSheet = false
            confirmDeleteSongs != null -> confirmDeleteSongs = null
            addPlaylistSongs != null -> addPlaylistSongs = null
            infoSong != null -> infoSong = null
            showSettings -> showSettings = false
            showNowPlaying -> showNowPlaying = false
            backStack.isNotEmpty() -> closeTopRoute()
            expandedShelf != null -> expandedShelf = null
            activeTab != AppTab.HOME -> activeTab = AppTab.HOME
        }
    }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            // Pesan panjang (mis. laporan import) butuh waktu baca lebih lama
            delay(if ((statusMessage?.length ?: 0) > 40) 6000 else 2000)
            statusMessage = null
        }
    }

    LaunchedEffect(clearedQueueBackup) {
        if (clearedQueueBackup != null) {
            delay(4500)
            clearedQueueBackup = null
        }
    }

    LaunchedEffect(sleepTimerEndMs, isPlaying) {
        val end = sleepTimerEndMs ?: return@LaunchedEffect
        while (sleepTimerEndMs == end) {
            if (System.currentTimeMillis() >= end) {
                controller?.pause()
                sleepTimerEndMs = null
                statusMessage = tr(R.string.sleep_timer_paused_playback)
                break
            }
            delay(1000)
        }
    }

    LaunchedEffect(currentSong?.id, activeQueue, currentSourceName, isPlaying) {
        val song = currentSong ?: return@LaunchedEffect
        val pos = controller?.currentPosition ?: 0L
        val queueIds = activeQueue.map { it.id }
        withContext(Dispatchers.IO) {
            LocalStore.saveLastSession(
                context = context,
                songId = song.id,
                positionMs = pos,
                queueIds = queueIds,
                sourceName = currentSourceName
            )
        }
    }

    val latestSong by rememberUpdatedState(currentSong)
    val latestQueue by rememberUpdatedState(activeQueue)
    val latestSourceName by rememberUpdatedState(currentSourceName)
    val latestController by rememberUpdatedState(controller)
    DisposableEffect(context) {
        val activity = context as? ComponentActivity
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = ContextCompat.checkSelfPermission(context, requiredPermission) == PackageManager.PERMISSION_GRANTED
            }
            if (event == Lifecycle.Event.ON_STOP) {
                val song = latestSong ?: return@LifecycleEventObserver
                val pos = latestController?.currentPosition ?: 0L
                LocalStore.saveLastSession(
                    context = context,
                    songId = song.id,
                    positionMs = pos,
                    queueIds = latestQueue.map { it.id },
                    sourceName = latestSourceName
                )
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }

    LaunchedEffect(currentSong?.albumArtUri, useDynamicColor) {
        if (useDynamicColor && currentSong?.albumArtUri != null) {
            onArtworkAccentChange(extractDominantColor(context, currentSong?.albumArtUri))
        } else onArtworkAccentChange(null)
    }

    suspend fun scanLibrary() {
        LibraryScanning = true
        try {
            rawSongs = withContext(Dispatchers.IO) { loadDeviceSongs(context) }
        } finally {
            LibraryScanning = false
        }
    }
    val scanScope = rememberCoroutineScope()

    LaunchedEffect(hasPermission) {
        if (hasPermission) scanLibrary()
    }

    LaunchedEffect(songs, controller) {
        val ctrl = controller ?: return@LaunchedEffect
        if (sessionRestored || songs.isEmpty() || currentSong != null) return@LaunchedEffect
        sessionRestored = true
        val playingId = ctrl.currentMediaItem?.mediaId?.toLongOrNull()
        if (playingId != null) {
            val byId = rawSongs.associateBy { it.id }
            currentSong = byId[playingId]
            activeQueue = (0 until ctrl.mediaItemCount).mapNotNull { byId[ctrl.getMediaItemAt(it).mediaId.toLongOrNull()] }
            isPlaying = ctrl.isPlaying
            return@LaunchedEffect
        }
        val lastSession = LocalStore.getLastSession(context) ?: return@LaunchedEffect
        val restoredQueue = lastSession.queueIds.mapNotNull { id -> songs.find { it.id == id } }
        val targetSong = restoredQueue.find { it.id == lastSession.songId } ?: songs.find { it.id == lastSession.songId }
        if (targetSong != null) {
            val queueToUse = if (restoredQueue.isNotEmpty()) restoredQueue else listOf(targetSong)
            val startIdx = queueToUse.indexOfFirst { it.id == targetSong.id }.coerceAtLeast(0)
            activeQueue = queueToUse
            currentSong = targetSong
            currentSourceName = lastSession.sourceName
            ctrl.setMediaItems(queueToUse.map { buildMediaItem(it) }, startIdx, lastSession.positionMs)
            ctrl.prepare()
        }
    }

    fun removeSongsFromState(targets: List<Song>) {
        val ids = targets.map { it.id }.toSet()
        rawSongs = rawSongs.filterNot { ids.contains(it.id) }
        ids.filter { favoriteIds.contains(it) }.forEach { favId ->
            favoriteIds = LocalStore.toggleFavorite(context, favId)
        }
        recentIds = recentIds.filterNot { ids.contains(it) }
        playCounts = playCounts.filterKeys { !ids.contains(it) }
        selectedArtist = selectedArtist?.let { art ->
            val updatedSongs = art.songs.filterNot { ids.contains(it.id) }
            if (updatedSongs.isEmpty()) null else art.copy(songs = updatedSongs, albums = buildAlbumGroups(updatedSongs))
        }
        selectedAlbum = selectedAlbum?.let { alb ->
            val updatedSongs = alb.songs.filterNot { ids.contains(it.id) }
            if (updatedSongs.isEmpty()) null else alb.copy(songs = updatedSongs)
        }
        expandedShelf = expandedShelf?.let { (title, list) ->
            val updatedList = list.filterNot { ids.contains(it.id) }
            if (updatedList.isEmpty()) null else Pair(title, updatedList)
        }
        val cleanedPlaylists = playlists.map { pl ->
            val filtered = pl.songIds.filterNot { ids.contains(it) }
            if (filtered.size != pl.songIds.size) pl.copy(songIds = filtered) else pl
        }
        if (cleanedPlaylists != playlists) {
            playlists = cleanedPlaylists
            LocalStore.savePlaylists(context, cleanedPlaylists)
        }
        val oldQueue = activeQueue
        val newQueue = oldQueue.filterNot { ids.contains(it.id) }
        activeQueue = newQueue
        val ctrl = controller
        if (currentSong != null && ids.contains(currentSong!!.id)) {
            if (newQueue.isNotEmpty()) {
                ctrl?.setMediaItems(newQueue.map { buildMediaItem(it) }, 0, 0L)
                ctrl?.prepare()
                currentSong = newQueue.first()
            } else {
                ctrl?.clearMediaItems()
                currentSong = null
                isPlaying = false
                sleepAtEndOfTrack = false
                showNowPlaying = false
            }
        } else if (ctrl != null && newQueue.size != oldQueue.size) {
            for (i in (ctrl.mediaItemCount - 1) downTo 0) {
                val mid = ctrl.getMediaItemAt(i).mediaId.toLongOrNull()
                if (mid != null && ids.contains(mid)) {
                    ctrl.removeMediaItem(i)
                }
            }
        }
        pendingDeleteQueue = emptyList()
        statusMessage = if (targets.size == 1) tr(R.string.deleted_1_song) else tr(R.string.deleted_songs, targets.size)
    }

    val deleteSenderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) removeSongsFromState(pendingDeleteQueue)
        else pendingDeleteQueue = emptyList()
    }

    fun deleteSongsPermanently(targets: List<Song>) {
        if (targets.isEmpty()) return
        pendingDeleteQueue = targets
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val pi = MediaStore.createDeleteRequest(context.contentResolver, targets.map { it.uri })
                deleteSenderLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
            }.onFailure { pendingDeleteQueue = emptyList() }
        } else {
            val deletedList = targets.filter { song ->
                runCatching {
                    context.contentResolver.delete(song.uri, null, null) > 0 ||
                        (song.filePath != null && File(song.filePath).delete())
                }.getOrDefault(false)
            }
            if (deletedList.isNotEmpty()) removeSongsFromState(deletedList) else pendingDeleteQueue = emptyList()
        }
    }

    fun shareSong(song: Song) {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/*"
                putExtra(Intent.EXTRA_STREAM, song.uri)
                putExtra(Intent.EXTRA_SUBJECT, song.title)
                putExtra(Intent.EXTRA_TEXT, "${song.title} — ${song.artist}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, tr(R.string.share_track)))
        }
    }

    fun shareMultipleSongs(list: List<Song>) {
        if (list.isEmpty()) return
        if (list.size == 1) { shareSong(list.first()); return }
        runCatching {
            val uris = ArrayList(list.map { it.uri })
            val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "audio/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, tr(R.string.share_tracks, list.size)))
        }
    }

    fun playNextSong(song: Song) {
        val ctrl = controller ?: return
        val item = buildMediaItem(song)
        if (activeQueue.isEmpty() || ctrl.mediaItemCount == 0) {
            activeQueue = listOf(song)
            ctrl.setMediaItem(item); ctrl.prepare(); ctrl.play()
            currentSong = song
            recentIds = LocalStore.addRecentlyPlayed(context, song.id)
            playCounts = LocalStore.incrementPlayCount(context, song.id)
        } else {
            val insertIdx = (ctrl.currentMediaItemIndex + 1).coerceIn(0, ctrl.mediaItemCount)
            ctrl.addMediaItem(insertIdx, item)
            val updated = activeQueue.toMutableList()
            updated.add(insertIdx.coerceIn(0, updated.size), song)
            activeQueue = updated
        }
        statusMessage = tr(R.string.playing_next, song.title)
    }

    fun playNextMultiple(songsToAdd: List<Song>) {
        if (songsToAdd.isEmpty()) return
        val ctrl = controller ?: return
        val items = songsToAdd.map { buildMediaItem(it) }
        if (activeQueue.isEmpty() || ctrl.mediaItemCount == 0) {
            activeQueue = songsToAdd
            currentSong = songsToAdd.first()
            ctrl.setMediaItems(items, 0, 0L)
            ctrl.prepare()
            ctrl.play()
            recentIds = LocalStore.addRecentlyPlayed(context, songsToAdd.first().id)
            playCounts = LocalStore.incrementPlayCount(context, songsToAdd.first().id)
        } else {
            val insertIdx = (ctrl.currentMediaItemIndex + 1).coerceIn(0, ctrl.mediaItemCount)
            ctrl.addMediaItems(insertIdx, items)
            val updated = activeQueue.toMutableList()
            updated.addAll(insertIdx.coerceIn(0, updated.size), songsToAdd)
            activeQueue = updated
        }
        statusMessage = tr(R.string.playing_songs_next, songsToAdd.size)
    }

    fun addToQueueSong(song: Song) {
        val ctrl = controller ?: return
        val item = buildMediaItem(song)
        if (activeQueue.isEmpty() || ctrl.mediaItemCount == 0) {
            activeQueue = listOf(song)
            ctrl.setMediaItem(item); ctrl.prepare(); ctrl.play()
            currentSong = song
            recentIds = LocalStore.addRecentlyPlayed(context, song.id)
            playCounts = LocalStore.incrementPlayCount(context, song.id)
        } else {
            ctrl.addMediaItem(item)
            activeQueue = activeQueue + song
        }
        statusMessage = tr(R.string.added_to_queue, song.title)
    }

    fun addToQueueMultiple(songsToAdd: List<Song>) {
        if (songsToAdd.isEmpty()) return
        val ctrl = controller ?: return
        val items = songsToAdd.map { buildMediaItem(it) }
        if (activeQueue.isEmpty() || ctrl.mediaItemCount == 0) {
            activeQueue = songsToAdd
            currentSong = songsToAdd.first()
            ctrl.setMediaItems(items, 0, 0L)
            ctrl.prepare()
            ctrl.play()
            recentIds = LocalStore.addRecentlyPlayed(context, songsToAdd.first().id)
            playCounts = LocalStore.incrementPlayCount(context, songsToAdd.first().id)
        } else {
            ctrl.addMediaItems(items)
            activeQueue = activeQueue + songsToAdd
        }
        statusMessage = tr(R.string.added_songs_to_queue, songsToAdd.size)
    }

    fun moveQueueItem(fromIdx: Int, toIdx: Int) {
        if (fromIdx == toIdx || fromIdx !in activeQueue.indices || toIdx !in activeQueue.indices) return
        val updated = activeQueue.toMutableList()
        val moved = updated.removeAt(fromIdx)
        updated.add(toIdx, moved)
        activeQueue = updated
        runCatching { controller?.moveMediaItem(fromIdx, toIdx) }
    }

    fun removeQueueItem(index: Int) {
        if (index !in activeQueue.indices) return
        val wasCurrent = controller?.currentMediaItemIndex == index
        val removed = activeQueue[index]
        val updated = activeQueue.toMutableList().apply { removeAt(index) }
        activeQueue = updated
        runCatching { controller?.removeMediaItem(index) }
        if (updated.isEmpty()) {
            currentSong = null
            isPlaying = false
            sleepAtEndOfTrack = false
            showNowPlaying = false
        } else if (wasCurrent) {
            val nextIdx = index.coerceIn(0, updated.lastIndex)
            currentSong = updated[nextIdx]
        }
        statusMessage = tr(R.string.removed_from_queue, removed.title)
    }

    DisposableEffect(context) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        var disposed = false
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            // Jika komponen sudah dilepas sebelum controller siap, langsung lepas agar tidak bocor
            if (disposed) { runCatching { future.get().release() }; return@addListener }
            runCatching {
                val ctrl = future.get()
                controller = ctrl
                ctrl.shuffleModeEnabled = false
                repeatMode = ctrl.repeatMode
                isPlaying = ctrl.isPlaying
                ctrl.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
                    override fun onRepeatModeChanged(mode: Int) { repeatMode = mode }
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        if (sleepAtEndOfTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                            ctrl.pause()
                            sleepAtEndOfTrack = false
                            statusMessage = tr(R.string.sleep_timer_stopped_at_end_of)
                        }
                        val id = mediaItem?.mediaId?.toLongOrNull()
                        val matched = rawSongs.find { it.id == id }
                        if (matched != null) {
                            currentSong = matched
                            if (lastTrackedSongId != matched.id) {
                                lastTrackedSongId = matched.id
                                recentIds = LocalStore.addRecentlyPlayed(context, matched.id)
                                playCounts = LocalStore.incrementPlayCount(context, matched.id)
                            }
                        }
                    }
                })
                if (currentSong == null && ctrl.currentMediaItem != null) {
                    val id = ctrl.currentMediaItem?.mediaId?.toLongOrNull()
                    currentSong = rawSongs.find { it.id == id }
                    isPlaying = ctrl.isPlaying
                }
            }
        }, MoreExecutors.directExecutor())
        onDispose {
            disposed = true
            runCatching { controller?.release() }
        }
    }

    fun playQueue(
        queue: List<Song>,
        startIndex: Int,
        sourceName: String,
        shuffle: Boolean = false,
        isExplicitShuffle: Boolean = false
    ) {
        val ctrl = controller ?: return
        if (queue.isEmpty()) return
        val safeStart = startIndex.coerceIn(0, queue.lastIndex)
        originalQueue = queue
        val (queueToPlay, actualStart) = if (shuffle && queue.size > 1) {
            if (isExplicitShuffle) {
                queue.shuffled() to 0
            } else {
                val chosen = queue[safeStart]
                val rest = queue.filterIndexed { i, _ -> i != safeStart }.shuffled()
                (listOf(chosen) + rest) to 0
            }
        } else {
            queue to safeStart
        }
        val items = queueToPlay.map { buildMediaItem(it) }
        activeQueue = queueToPlay
        currentSourceName = sourceName
        isShuffle = shuffle
        ctrl.shuffleModeEnabled = false
        ctrl.setMediaItems(items, actualStart, 0L)
        ctrl.prepare()
        ctrl.play()
        val chosen = queueToPlay[actualStart]
        currentSong = chosen
        lastTrackedSongId = chosen.id
        recentIds = LocalStore.addRecentlyPlayed(context, chosen.id)
        playCounts = LocalStore.incrementPlayCount(context, chosen.id)
    }

    fun toggleTrueShuffle() {
        val ctrl = controller ?: return
        val cur = currentSong
        val next = !isShuffle
        isShuffle = next
        ctrl.shuffleModeEnabled = false
        if (cur == null || activeQueue.size <= 1) return

        val curIdx = ctrl.currentMediaItemIndex.coerceIn(0, (ctrl.mediaItemCount - 1).coerceAtLeast(0))
        if (next) {
            if (originalQueue.isEmpty()) originalQueue = activeQueue
            val rest = activeQueue.filterIndexed { i, s -> !(i == curIdx && s.id == cur.id) }.shuffled()
            activeQueue = listOf(cur) + rest
            if (ctrl.mediaItemCount > curIdx + 1) {
                ctrl.removeMediaItems(curIdx + 1, ctrl.mediaItemCount)
            }
            if (curIdx > 0) {
                ctrl.removeMediaItems(0, curIdx)
            }
            if (rest.isNotEmpty()) {
                ctrl.addMediaItems(rest.map { buildMediaItem(it) })
            }
        } else {
            val base = if (originalQueue.isNotEmpty() && originalQueue.any { it.id == cur.id }) originalQueue else activeQueue
            val targetIdx = base.indexOfFirst { it.id == cur.id }.coerceAtLeast(0)
            val before = if (targetIdx > 0) base.subList(0, targetIdx) else emptyList()
            val after = if (targetIdx < base.lastIndex) base.subList(targetIdx + 1, base.size) else emptyList()
            activeQueue = base
            if (ctrl.mediaItemCount > curIdx + 1) {
                ctrl.removeMediaItems(curIdx + 1, ctrl.mediaItemCount)
            }
            if (curIdx > 0) {
                ctrl.removeMediaItems(0, curIdx)
            }
            if (before.isNotEmpty()) {
                ctrl.addMediaItems(0, before.map { buildMediaItem(it) })
            }
            if (after.isNotEmpty()) {
                ctrl.addMediaItems(after.map { buildMediaItem(it) })
            }
        }
    }

    val recent100 = remember(recentIds, songs) { recentIds.mapNotNull { id -> songs.find { it.id == id } }.take(100) }
    val mostPlayed100 = remember(playCounts, songs) {
        playCounts.entries.filter { it.value > 0 }.sortedByDescending { it.value }
            .mapNotNull { entry -> songs.find { it.id == entry.key } }.take(100)
    }
    val added100 = remember(songs) { songs.sortedByDescending { it.dateAdded }.take(100) }
    val todayMix = remember(songs) { buildTodayMix(context, songs) }
    val favoriteSongs = remember(favoriteIds, songs) { songs.filter { favoriteIds.contains(it.id) } }
    val albums = remember(songs) { buildAlbumGroups(songs) }
    val artists = remember(songs) { buildArtistGroups(songs) }

    fun openArtistByName(name: String) {
        artists.find { it.name.equals(name, ignoreCase = true) }?.let {
            clearDetailRoutes(); openRoute(DetailRoute.ArtistPage(it)); showNowPlaying = false
        }
    }

    fun openAlbumByName(name: String) {
        albums.find { it.name.equals(name, ignoreCase = true) }?.let {
            clearDetailRoutes(); openRoute(DetailRoute.AlbumPage(it)); showNowPlaying = false
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            var added = 0
            val skipped = mutableListOf<String>()
            uris.forEach { uri ->
                val fileName = runCatching {
                    context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { if (it.moveToFirst()) it.getString(0) else null }
                }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: tr(R.string.imported_playlist)
                val before = LocalStore.getPlaylists(context).size
                // Satu file yang rusak tidak menggagalkan file lainnya
                runCatching {
                    val text = context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
                    playlists = LocalStore.importPlaylistsFromText(context, text, fileName.substringBeforeLast('.'), songs)
                }
                val gained = LocalStore.getPlaylists(context).size - before
                if (gained > 0) added += gained else skipped.add(fileName)
            }
            val more = if (skipped.size > 3) tr(R.string.more, skipped.size - 3) else ""
            statusMessage = tr(R.string.imported_playlists, added) +
                if (skipped.isEmpty()) "" else tr(R.string.skipped, skipped.take(3).joinToString(), more)
        }
    }
    var exportSingleTarget by remember { mutableStateOf<CustomPlaylist?>(null) }
    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val listToExport = exportSingleTarget?.let { listOf(it) } ?: playlists
        if (uri != null) runCatching {
            val json = LocalStore.exportPlaylistsToJson(listToExport, songs)
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
            statusMessage = if (exportSingleTarget != null) tr(R.string.exported, exportSingleTarget!!.name) else tr(R.string.exported_playlists)
        }
        exportSingleTarget = null
    }
    val exportM3uLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
        val listToExport = exportSingleTarget?.let { listOf(it) } ?: playlists
        if (uri != null) runCatching {
            val m3u = LocalStore.exportPlaylistsToM3u(listToExport, songs)
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(m3u) }
            statusMessage = if (exportSingleTarget != null) tr(R.string.exported, exportSingleTarget!!.name) else tr(R.string.exported_playlists)
        }
        exportSingleTarget = null
    }

    if (!hasPermission) {
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(32.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(tr(R.string.storage_access_required), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Text(tr(R.string.allow_audio_access_to_scan_and), color = TextMuted, fontSize = AppType.BodyLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                Box(
                    modifier = Modifier.height(50.dp).clip(RoundedCornerShape(AppRadius.pill)).background(AccentMint)
                        .bounceClick { permissionLauncher.launch(requiredPermission) }.padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) { Text(tr(R.string.allow_access), color = OnAccent, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold) }
                if (permissionDenied) {
                    Spacer(Modifier.height(8.dp))
                    Text(tr(R.string.if_nothing_happens_enable_audio_access), color = TextMuted, fontSize = AppType.Body, textAlign = TextAlign.Center)
                    Box(
                        modifier = Modifier.height(48.dp).bounceClick {
                            context.startActivity(
                                Intent(
                                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                            )
                        }.padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(tr(R.string.open_settings), color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
        return
    }

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomInset = (if (currentSong != null) 168.dp else 94.dp) + navBottomInset
    val detailBottomInset = (if (currentSong != null) 98.dp else 24.dp) + navBottomInset

    Box(modifier = Modifier.fillMaxSize().background(BgMatte)) {
        val npOpen = showNowPlaying && currentSong != null
        val npProgress = npMorph.progress
        SideEffect { npMorph.artUri = currentSong?.albumArtUri }
        LaunchedEffect(npOpen) {
            if (npOpen) npProgress.animateTo(1f, tween(440, easing = NpOpenEasing))
            else npProgress.animateTo(0f, tween(360, easing = NpCloseEasing))
        }
        AnimatedContent(
            targetState = activeTab,
            modifier = Modifier.graphicsLayer {
                val k = npProgress.value
                scaleX = 1f - 0.04f * k
                scaleY = 1f - 0.04f * k
            },
            transitionSpec = { tabSlideTransform(forward = targetState.index > initialState.index) },
            label = "TabTransition"
        ) { tab ->
            when (tab) {
                AppTab.HOME -> HomeScreen(
                    totalSongs = songs.size,
                    currentSongId = currentSong?.id,
                    recentSongs = recent100.ifEmpty { songs.take(100) },
                    mostPlayed = mostPlayed100,
                    recentlyAdded = added100,
                    todayMix = todayMix,
                    favorites = favoriteSongs,
                    bottomPadding = bottomInset,
                    onSettingsClick = { showSettings = true },
                    onShuffleAll = { playQueue(songs, 0, tr(R.string.all_songs), shuffle = true, isExplicitShuffle = true) },
                    onPlayNow = { playQueue(songs, 0, tr(R.string.all_songs), shuffle = false) },
                    onSongClick = { list, idx, src -> playQueue(list, idx, src, shuffle = isShuffle) },
                    onSongLongClick = { actionSheetFromNowPlaying = false; actionSheetSong = it },
                    onArtistClick = { openArtistByName(it) },
                    onOpenMixPage = { mix ->
                        openRoute(DetailRoute.PlaylistPage(CustomPlaylist(id = "__today_mix__", name = mix.title, songIds = mix.songs.map { it.id })))
                    },
                    onPlayMix = { mix ->
                        if (mix.songs.isNotEmpty()) playQueue(mix.songs, 0, mix.title, shuffle = false)
                    },
                    onOpenFullList = { title, fullList -> expandedShelf = Pair(title, fullList) }
                )

                AppTab.LIBRARY -> LibraryScreen(
                    songs = songs,
                    albums = albums,
                    artists = artists,
                    playCounts = playCounts,
                    currentSongId = currentSong?.id,
                    isPlaying = isPlaying,
                    bottomPadding = bottomInset,
                    onSongClick = { list, idx, src -> playQueue(list, idx, src, shuffle = isShuffle) },
                    onPlaySelected = { list -> playQueue(list, 0, tr(R.string.selected_songs), shuffle = false) },
                    onPlayNext = { playNextSong(it) },
                    onPlayNextMultiple = { playNextMultiple(it) },
                    onAddToQueue = { addToQueueSong(it) },
                    onAddMultipleToQueue = { addToQueueMultiple(it) },
                    onAddMultipleToPlaylist = { list -> addPlaylistSongs = list },
                    onShareMultiple = { shareMultipleSongs(it) },
                    onDeleteMultiple = { list -> confirmDeleteSongs = list },
                    onOpenActionSheet = { actionSheetFromNowPlaying = false; actionSheetSong = it },
                    onAlbumClick = { openRoute(DetailRoute.AlbumPage(it)) },
                    onArtistClick = { openRoute(DetailRoute.ArtistPage(it)) }
                )

                AppTab.PLAYLISTS -> PlaylistsScreen(
                    playlists = playlists,
                    pinnedPlaylistIds = pinnedPlaylistIds,
                    modifiedMap = playlistModifiedMap,
                    allSongs = songs,
                    favorites = favoriteSongs,
                    bottomPadding = bottomInset,
                    onCreatePlaylist = { name ->
                        val updated = LocalStore.createPlaylist(context, name)
                        playlists = updated
                        updated.lastOrNull()?.let {
                            savePlaylistModifiedAt(context, it.id)
                            playlistModifiedMap = loadPlaylistModifiedMap(context)
                        }
                    },
                    onOpenFavorites = {
                        openRoute(DetailRoute.PlaylistPage(CustomPlaylist(id = "__favorites__", name = tr(R.string.favorites), songIds = favoriteSongs.map { it.id })))
                    },
                    onOpenPlaylist = { openRoute(DetailRoute.PlaylistPage(it)) },
                    onPlayPlaylist = { list, name, shuffle -> if (list.isNotEmpty()) playQueue(list, 0, name, shuffle = shuffle, isExplicitShuffle = shuffle) },
                    onTogglePinPlaylist = { plId ->
                        if (pinnedPlaylistIds.contains(plId)) {
                            val updated = pinnedPlaylistIds.filterNot { it == plId }
                            pinnedPlaylistIds = updated
                            savePinnedPlaylistIds(context, updated)
                            statusMessage = tr(R.string.playlist_unpinned)
                        } else if (pinnedPlaylistIds.size >= MAX_PINNED_PLAYLISTS) {
                            statusMessage = tr(R.string.maximum_playlists_can_be_pinned, MAX_PINNED_PLAYLISTS)
                        } else {
                            val updated = pinnedPlaylistIds + plId
                            pinnedPlaylistIds = updated
                            savePinnedPlaylistIds(context, updated)
                            statusMessage = tr(R.string.playlist_pinned, updated.size, MAX_PINNED_PLAYLISTS)
                        }
                    },
                    onRenamePlaylist = { plId, newName ->
                        val trimmed = newName.trim()
                        if (trimmed.isNotEmpty()) {
                            val updated = playlists.map { if (it.id == plId) it.copy(name = trimmed) else it }
                            playlists = updated
                            LocalStore.savePlaylists(context, updated)
                            savePlaylistModifiedAt(context, plId)
                            playlistModifiedMap = loadPlaylistModifiedMap(context)
                        }
                    },
                    onDeletePlaylist = { plId ->
                        val index = playlists.indexOfFirst { it.id == plId }
                        if (index >= 0) deletedPlaylistBackup = DeletedPlaylist(playlists[index], index, pinnedPlaylistIds)
                        val updated = playlists.filterNot { it.id == plId }
                        playlists = updated
                        LocalStore.savePlaylists(context, updated)
                        if (pinnedPlaylistIds.contains(plId)) {
                            val updatedPins = pinnedPlaylistIds.filterNot { it == plId }
                            pinnedPlaylistIds = updatedPins
                            savePinnedPlaylistIds(context, updatedPins)
                        }
                    },
                    onImportClick = { importLauncher.launch(arrayOf("*/*")) },
                    onExportJsonClick = { exportSingleTarget = null; exportJsonLauncher.launch("playlists.json") },
                    onExportM3uClick = { exportSingleTarget = null; exportM3uLauncher.launch("playlist.m3u") },
                    onExportSingleJson = { pl -> exportSingleTarget = pl; exportJsonLauncher.launch("${pl.name.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.json") },
                    onExportSingleM3u = { pl -> exportSingleTarget = pl; exportM3uLauncher.launch("${pl.name.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.m3u") }
                )

                AppTab.SEARCH -> SearchScreen(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    songs = songs,
                    albums = albums,
                    artists = artists,
                    currentSongId = currentSong?.id,
                    isPlaying = isPlaying,
                    bottomPadding = bottomInset,
                    onSongClick = { list, idx -> playQueue(list, idx, tr(R.string.search), shuffle = isShuffle) },
                    onPlaySelected = { list -> playQueue(list, 0, tr(R.string.selected_songs), shuffle = false) },
                    onPlayNext = { playNextSong(it) },
                    onPlayNextMultiple = { playNextMultiple(it) },
                    onAddToQueue = { addToQueueSong(it) },
                    onAddMultipleToQueue = { addToQueueMultiple(it) },
                    onAddMultipleToPlaylist = { addPlaylistSongs = it },
                    onShareMultiple = { shareMultipleSongs(it) },
                    onDeleteMultiple = { confirmDeleteSongs = it },
                    onSongMoreClick = { actionSheetFromNowPlaying = false; actionSheetSong = it },
                    onAlbumClick = { openRoute(DetailRoute.AlbumPage(it)) },
                    onArtistClick = { openRoute(DetailRoute.ArtistPage(it)) },
                    onArtistNameClick = { openArtistByName(it) }
                )
            }
        }

        // Toast / Status & Undo Clear Queue banner
        AnimatedVisibility(
            visible = statusMessage != null || clearedQueueBackup != null || deletedPlaylistBackup != null,
            enter = FadeInTween + slideInVertically { -it / 2 },
            exit = FadeOutTween + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 14.dp, start = 20.dp, end = 20.dp)
        ) {
            if (clearedQueueBackup != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(AppRadius.pill))
                        .background(GlassFill)
                        .border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(AppRadius.pill))
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(tr(R.string.queue_cleared), color = TextPrimary, fontSize = AppType.Body, fontWeight = FontWeight.Medium)
                    Text(
                        tr(R.string.undo),
                        color = AccentMint,
                        fontSize = AppType.Body,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.noRippleClickable {
                            val backup = clearedQueueBackup ?: return@noRippleClickable
                            activeQueue = backup.queue
                            currentSong = backup.song
                            currentSourceName = backup.sourceName
                            controller?.setMediaItems(
                                backup.queue.map { buildMediaItem(it) },
                                backup.index.coerceIn(0, (backup.queue.size - 1).coerceAtLeast(0)),
                                backup.positionMs.coerceAtLeast(0L)
                            )
                            controller?.prepare()
                            if (backup.wasPlaying) controller?.play()
                            clearedQueueBackup = null
                        }
                    )
                }
            } else if (deletedPlaylistBackup != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(AppRadius.pill))
                        .background(GlassFill)
                        .border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(AppRadius.pill))
                        .padding(start = 18.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr(R.string.playlist_deleted), color = TextPrimary, fontSize = AppType.Body, fontWeight = FontWeight.Medium)
                    Box(
                        modifier = Modifier.height(48.dp).noRippleClickable {
                            val backup = deletedPlaylistBackup ?: return@noRippleClickable
                            val restored = playlists.toMutableList()
                            restored.add(backup.index.coerceAtMost(restored.size), backup.playlist)
                            playlists = restored
                            LocalStore.savePlaylists(context, restored)
                            if (backup.playlist.id in backup.pinnedIds) {
                                pinnedPlaylistIds = backup.pinnedIds
                                savePinnedPlaylistIds(context, backup.pinnedIds)
                            }
                            deletedPlaylistBackup = null
                        }.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(tr(R.string.undo), color = AccentMint, fontSize = AppType.Body, fontWeight = FontWeight.Bold) }
                }
            } else {
                statusMessage?.let { msg ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(AppRadius.pill))
                            .background(GlassFill)
                            .border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(AppRadius.pill))
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) { Text(msg, color = TextPrimary, fontSize = AppType.Body, fontWeight = FontWeight.Medium) }
                }
            }
        }

        AnimatedVisibility(
            visible = selectedPlaylist != null,
            enter = slideInVertically(MotionTween) { it } + FadeInTween,
            exit = slideOutVertically(MotionTween) { it } + FadeOutTween
        ) {
            selectedPlaylist?.let { pl ->
                val isFavPl = pl.id == "__favorites__"
                val isMixPl = pl.id == "__today_mix__"
                val isSpecial = isFavPl || isMixPl
                val livePl = when {
                    isFavPl -> pl.copy(songIds = favoriteSongs.map { it.id })
                    isMixPl -> pl
                    else -> playlists.find { it.id == pl.id } ?: pl
                }
                val plSongs = livePl.songIds.mapNotNull { id -> songs.find { it.id == id } }
                PlaylistDetailFullScreen(
                    playlist = livePl,
                    songs = plSongs,
                    allSongs = songs,
                    currentSongId = currentSong?.id,
                    isPlaying = isPlaying,
                    isReadOnly = isSpecial,
                    bottomPadding = detailBottomInset,
                    onBack = { closeTopRoute() },
                    onPlayAll = { if (plSongs.isNotEmpty()) playQueue(plSongs, 0, livePl.name, shuffle = false) },
                    onShuffleAll = { if (plSongs.isNotEmpty()) playQueue(plSongs, 0, livePl.name, shuffle = true, isExplicitShuffle = true) },
                    onSongClick = { list, idx -> playQueue(list, idx, livePl.name, shuffle = isShuffle) },
                    onPlaySelected = { list -> playQueue(list, 0, livePl.name, shuffle = false) },
                    onPlayNext = { playNextSong(it) },
                    onPlayNextMultiple = { playNextMultiple(it) },
                    onAddToQueue = { addToQueueSong(it) },
                    onAddMultipleToQueue = { addToQueueMultiple(it) },
                    onAddMultipleToPlaylist = { addPlaylistSongs = it },
                    onShareMultiple = { shareMultipleSongs(it) },
                    onDeleteMultiple = { confirmDeleteSongs = it },
                    onSongMoreClick = { actionSheetFromNowPlaying = false; actionSheetSong = it },
                    onAddSong = { songId ->
                        if (!isSpecial) {
                            playlists = LocalStore.addSongToPlaylist(context, livePl.id, songId)
                            savePlaylistModifiedAt(context, livePl.id)
                            playlistModifiedMap = loadPlaylistModifiedMap(context)
                        }
                    },
                    onRemoveSong = { songId ->
                        if (!isSpecial) {
                            playlists = LocalStore.removeSongFromPlaylist(context, livePl.id, songId)
                            savePlaylistModifiedAt(context, livePl.id)
                            playlistModifiedMap = loadPlaylistModifiedMap(context)
                            statusMessage = tr(R.string.removed_from, livePl.name)
                        }
                    },
                    onRemoveMultipleSongs = { idsToRemove ->
                        if (!isSpecial && idsToRemove.isNotEmpty()) {
                            var cur = playlists
                            idsToRemove.forEach { sid ->
                                cur = LocalStore.removeSongFromPlaylist(context, livePl.id, sid)
                            }
                            playlists = cur
                            savePlaylistModifiedAt(context, livePl.id)
                            playlistModifiedMap = loadPlaylistModifiedMap(context)
                            statusMessage = tr(R.string.removed_song_s_from, idsToRemove.size, livePl.name)
                        }
                    },
                    onMoveSong = { from, to ->
                        if (!isSpecial && from != to && from in plSongs.indices && to in plSongs.indices) {
                            val current = playlists.find { it.id == livePl.id }
                            if (current != null) {
                                val visibleSongIds = plSongs.map { it.id }
                                val visiblePositions = mutableListOf<Int>()
                                current.songIds.forEachIndexed { i, id ->
                                    if (visibleSongIds.contains(id)) visiblePositions.add(i)
                                }
                                if (from in visiblePositions.indices && to in visiblePositions.indices) {
                                    val realFrom = visiblePositions[from]
                                    val realTo = visiblePositions[to]
                                    val mutable = current.songIds.toMutableList()
                                    val moved = mutable.removeAt(realFrom)
                                    mutable.add(realTo, moved)
                                    playlists = LocalStore.reorderPlaylistSongs(context, livePl.id, mutable)
                                    savePlaylistModifiedAt(context, livePl.id)
                                    playlistModifiedMap = loadPlaylistModifiedMap(context)
                                }
                            }
                        }
                    },
                    onRename = { newName ->
                        if (!isSpecial && newName.isNotBlank()) {
                            val trimmed = newName.trim()
                            val updated = playlists.map { if (it.id == livePl.id) it.copy(name = trimmed) else it }
                            playlists = updated
                            LocalStore.savePlaylists(context, updated)
                            savePlaylistModifiedAt(context, livePl.id)
                            playlistModifiedMap = loadPlaylistModifiedMap(context)
                            selectedPlaylist = livePl.copy(name = trimmed)
                        }
                    },
                    onExportJson = {
                        exportSingleTarget = livePl
                        exportJsonLauncher.launch("${livePl.name.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.json")
                    },
                    onExportM3u = {
                        exportSingleTarget = livePl
                        exportM3uLauncher.launch("${livePl.name.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.m3u")
                    },
                    onDeletePlaylist = {
                        if (!isSpecial) {
                            val index = playlists.indexOfFirst { it.id == livePl.id }
                            if (index >= 0) deletedPlaylistBackup = DeletedPlaylist(playlists[index], index, pinnedPlaylistIds)
                            val updated = playlists.filterNot { it.id == livePl.id }
                            playlists = updated
                            LocalStore.savePlaylists(context, updated)
                            if (pinnedPlaylistIds.contains(livePl.id)) {
                                val updatedPins = pinnedPlaylistIds.filterNot { it == livePl.id }
                                pinnedPlaylistIds = updatedPins
                                savePinnedPlaylistIds(context, updatedPins)
                            }
                            closeTopRoute()
                        }
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = selectedArtist != null,
            enter = slideInVertically(MotionTween) { it / 2 } + FadeInTween,
            exit = slideOutVertically(MotionTween) { it } + FadeOutTween
        ) {
            selectedArtist?.let { artist ->
                ArtistDetailFullScreen(
                    artist = artist,
                    currentSongId = currentSong?.id,
                    isPlaying = isPlaying,
                    bottomPadding = detailBottomInset,
                    onBack = { closeTopRoute() },
                    onPlayAll = { list -> playQueue(list, 0, artist.name, shuffle = false) },
                    onShuffleAll = { list -> playQueue(list, 0, artist.name, shuffle = true, isExplicitShuffle = true) },
                    onAlbumClick = { alb -> openRoute(DetailRoute.AlbumPage(alb)) },
                    onSongClick = { list, idx -> playQueue(list, idx, artist.name, shuffle = isShuffle) },
                    onPlayNext = { playNextSong(it) },
                    onPlayNextMultiple = { playNextMultiple(it) },
                    onAddToQueue = { addToQueueSong(it) },
                    onAddMultipleToQueue = { addToQueueMultiple(it) },
                    onAddMultipleToPlaylist = { addPlaylistSongs = it },
                    onShareMultiple = { shareMultipleSongs(it) },
                    onDeleteMultiple = { confirmDeleteSongs = it },
                    onSongMoreClick = { actionSheetFromNowPlaying = false; actionSheetSong = it }
                )
            }
        }

        AnimatedVisibility(
            visible = selectedAlbum != null,
            enter = slideInVertically(MotionTween) { it / 2 } + FadeInTween,
            exit = slideOutVertically(MotionTween) { it } + FadeOutTween
        ) {
            selectedAlbum?.let { album ->
                AlbumDetailFullScreen(
                    album = album,
                    currentSongId = currentSong?.id,
                    isPlaying = isPlaying,
                    bottomPadding = detailBottomInset,
                    onBack = { closeTopRoute() },
                    onPlayAll = { list -> playQueue(list, 0, album.name, shuffle = false) },
                    onShuffleAll = { list -> playQueue(list, 0, album.name, shuffle = true, isExplicitShuffle = true) },
                    onSongClick = { list, idx -> playQueue(list, idx, album.name, shuffle = isShuffle) },
                    onPlayNext = { playNextSong(it) },
                    onPlayNextMultiple = { playNextMultiple(it) },
                    onAddToQueue = { addToQueueSong(it) },
                    onAddMultipleToQueue = { addToQueueMultiple(it) },
                    onAddMultipleToPlaylist = { addPlaylistSongs = it },
                    onShareMultiple = { shareMultipleSongs(it) },
                    onDeleteMultiple = { confirmDeleteSongs = it },
                    onSongMoreClick = { actionSheetFromNowPlaying = false; actionSheetSong = it }
                )
            }
        }

        val isDetailOpen = selectedPlaylist != null || selectedArtist != null || selectedAlbum != null
        if (!isDetailOpen) {
            StatusBarTopScrim(modifier = Modifier.align(Alignment.TopCenter))
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 0.45f * npProgress.value }
                .background(Color.Black)
        )
        // Bottom fade tipis di belakang dock (MiniPlayer + BottomNavBar)
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(120.dp)
                .background(Brush.verticalGradient(0f to Color.Transparent, 1f to BgMatte.copy(alpha = 0.85f)))
        )
        // Unified Floating Dock: MiniPlayer (always visible including detail pages) & BottomNavBar (main tabs only)
        val showMiniPlayer = currentSong != null
        val showBottomNav = !isDetailOpen
        var lastShownSong by remember { mutableStateOf<Song?>(null) }
        if (currentSong != null) lastShownSong = currentSong
        AnimatedVisibility(
            visible = showMiniPlayer || showBottomNav,
            enter = slideInVertically(MotionTween) { it / 2 } + FadeInTween,
            exit = slideOutVertically(MotionTween) { it / 2 } + FadeOutTween,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .then(
                    if (navAttached()) Modifier
                    else Modifier
                        .navigationBarsPadding()
                        .padding(
                            start = if (NeuEnabled) 20.dp else 16.dp,
                            end = if (NeuEnabled) 20.dp else 16.dp,
                            top = if (NeuEnabled) 14.dp else 10.dp,
                            bottom = if (ExpressiveEnabled) 16.dp else if (NeuEnabled) 14.dp else 10.dp
                        )
                )
        ) {
            val attachedBorderBrush = glassBorderBrush()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .let {
                        if (NeuEnabled) it.neumorphicSurface(
                            type = NeuSurfaceType.FLAT,
                            cornerRadius = AppRadius.dock,
                            offset = 6.dp,
                            accentBorder = true,
                            borderWidth = 1.dp
                        ) else it
                            .clip(dockShape())
                            .background(GlassFill)
                            .let { m ->
                                when {
                                    ExpressiveEnabled -> m.border(1.dp, M3eOutline, dockShape())
                                    // Menempel: hanya garis atas, sisi & bawah dibuang agar tidak terpotong sudut layar
                                    navAttached() -> m.drawWithContent {
                                        drawContent()
                                        val w = GlassBorderWidth.toPx()
                                        val outline = dockShape().createOutline(
                                            Size(size.width + w * 4, size.height + w * 4), layoutDirection, this
                                        )
                                        translate(left = -w * 2) {
                                            drawOutline(outline, attachedBorderBrush, style = Stroke(width = w * 2))
                                        }
                                    }
                                    else -> m.border(GlassBorderWidth, glassBorderBrush(), dockShape())
                                }
                            }
                    }
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = if (ExpressiveEnabled) Spring.DampingRatioMediumBouncy else 0.85f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    // Latar sudah tergambar sampai tepi bawah; di sini hanya isinya yang dijauhkan dari sudut layar
                    .then(
                        if (navAttached()) Modifier.padding(
                            start = 14.dp,
                            end = 14.dp,
                            top = 2.dp,
                            bottom = maxOf(navBottomInset, 16.dp)
                        ) else Modifier
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (showMiniPlayer) {
                    lastShownSong?.let { song ->
                        MiniPlayerBar(
                            song = song,
                            controller = controller,
                            isPlaying = isPlaying,
                            onClick = { showNowPlaying = true },
                            onPlayPause = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                            onPrev = { controller?.seekToPrevious() },
                            onNext = { controller?.seekToNext() }
                        )
                    }
                }
                if (showMiniPlayer && showBottomNav) {
                    if (ExpressiveEnabled) {
                        Spacer(modifier = Modifier.height(4.dp))
                    } else {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            thickness = GlassBorderWidth,
                            color = GlassBorder
                        )
                    }
                }
                if (showBottomNav) {
                    BottomNavBar(activeTab = activeTab, onSelect = { activeTab = it })
                }
            }
        }

        var npHeightPx by remember { mutableFloatStateOf(0f) }
        if (npOpen || npProgress.value > 0.001f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { npHeightPx = it.height.toFloat() }
                .graphicsLayer {
                    translationY = (1f - npProgress.value) * npHeightPx
                    alpha = (npProgress.value * 3f).coerceIn(0f, 1f)
                }
        ) {
            MaterialTheme(colorScheme = MaterialTheme.colorScheme, shapes = MaterialTheme.shapes, typography = activeTypography()) {
            ProvideTextStyle(LocalTextStyle.current.copy(fontFamily = activeHeaderFontFamily())) {
            currentSong?.let { song ->
                val isFav = favoriteIds.contains(song.id)
                val lyrics by androidx.compose.runtime.key(song.filePath) {
                    produceState(initialValue = listOf(LyricLine(0L, tr(R.string.loading_lyrics)))) {
                        value = withContext(Dispatchers.IO) { loadLyricsForSong(song.filePath) }
                    }
                }
                NowPlayingFullScreen(
                    song = song,
                    controller = controller,
                    sourceName = currentSourceName,
                    queue = activeQueue,
                    isPlaying = isPlaying,
                    isFavorite = isFav,
                    isShuffle = isShuffle,
                    repeatMode = repeatMode,
                    useDynamicColor = useDynamicColor,
                    lyrics = lyrics,
                    sleepTimerActive = sleepTimerEndMs != null || sleepAtEndOfTrack,
                    onDismiss = { showNowPlaying = false },
                    onSeek = { controller?.seekTo(it) },
                    onPlayPause = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                    onPrev = { controller?.seekToPrevious() },
                    onNext = { controller?.seekToNext() },
                    onToggleFavorite = { favoriteIds = LocalStore.toggleFavorite(context, song.id) },
                    onToggleShuffle = { toggleTrueShuffle() },
                    onToggleRepeat = {
                        val next = when (repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                        repeatMode = next; controller?.repeatMode = next
                    },
                    onAddToPlaylistClick = { addPlaylistSongs = listOf(song) },
                    onOpenMoreSheet = { actionSheetFromNowPlaying = true; actionSheetSong = song },
                    onQueueSongClick = { idx ->
                        val ctrl = controller ?: return@NowPlayingFullScreen
                        if (idx in activeQueue.indices) {
                            ctrl.seekToDefaultPosition(idx)
                            ctrl.play()
                            currentSong = activeQueue[idx]
                        }
                    },
                    onMoveQueueItem = { from, to -> moveQueueItem(from, to) },
                    onRemoveQueueItem = { idx -> removeQueueItem(idx) },
                    onPlayNext = { playNextSong(it) },
                    onAddToQueue = { addToQueueSong(it) },
                    onClearQueue = {
                        val ctrl = controller
                        val curIdx = ctrl?.currentMediaItemIndex?.coerceAtLeast(0) ?: 0
                        val curPos = ctrl?.currentPosition?.coerceAtLeast(0L) ?: 0L
                        clearedQueueBackup = QueueBackup(
                            queue = activeQueue,
                            song = currentSong,
                            index = curIdx,
                            positionMs = curPos,
                            sourceName = currentSourceName,
                            wasPlaying = isPlaying
                        )
                        ctrl?.clearMediaItems()
                        activeQueue = emptyList()
                        originalQueue = emptyList()
                        currentSong = null
                        isPlaying = false
                        sleepAtEndOfTrack = false
                        showNowPlaying = false
                    },
                    onArtistClick = { openArtistByName(song.artist) },
                    onAlbumClick = { openAlbumByName(song.album) },
                    onOpenSleepTimer = { showSleepTimerSheet = true }
                )
            }
            }
            }
        }
        }
        NpArtworkMorphOverlay(panelHeightPx = npHeightPx)
    }

    actionSheetSong?.let { song ->
        SongActionSheet(
            song = song,
            isFavorite = favoriteIds.contains(song.id),
            fromNowPlaying = actionSheetFromNowPlaying,
            onDismiss = { actionSheetSong = null },
            onPlayNext = { playNextSong(song) },
            onAddToQueue = { addToQueueSong(song) },
            onAddToPlaylist = { addPlaylistSongs = listOf(song) },
            onToggleFavorite = { favoriteIds = LocalStore.toggleFavorite(context, song.id) },
            onGoToAlbum = { openAlbumByName(song.album) },
            onGoToArtist = { openArtistByName(song.artist) },
            onTrackInfo = { infoSong = song },
            onSleepTimer = { showSleepTimerSheet = true },
            onSettings = { showSettings = true },
            onShare = { shareSong(song) },
            onDelete = { confirmDeleteSongs = listOf(song) }
        )
    }

    if (showSleepTimerSheet) {
        SleepTimerSheet(
            activeEndMs = sleepTimerEndMs,
            atEndOfTrack = sleepAtEndOfTrack,
            onDismiss = { showSleepTimerSheet = false },
            onSelectMinutes = { mins ->
                sleepAtEndOfTrack = false
                sleepTimerEndMs = System.currentTimeMillis() + mins * 60_000L
                statusMessage = tr(R.string.sleep_timer_set_min, mins)
                showSleepTimerSheet = false
            },
            onSelectEndOfTrack = {
                sleepTimerEndMs = null
                sleepAtEndOfTrack = true
                statusMessage = tr(R.string.sleep_timer_end_of_this_track)
                showSleepTimerSheet = false
            },
            onCancelTimer = {
                sleepTimerEndMs = null
                sleepAtEndOfTrack = false
                statusMessage = tr(R.string.sleep_timer_off)
                showSleepTimerSheet = false
            }
        )
    }

    infoSong?.let { song -> TrackInfoSheet(song = song, onDismiss = { infoSong = null }) }

    confirmDeleteSongs?.let { targets ->
        DeleteConfirmSheet(
            songs = targets,
            onDismiss = { confirmDeleteSongs = null },
            onConfirm = {
                confirmDeleteSongs = null
                deleteSongsPermanently(targets)
            }
        )
    }

    addPlaylistSongs?.let { targets ->
        AddToPlaylistSheet(
            playlists = playlists,
            count = targets.size,
            onDismiss = { addPlaylistSongs = null },
            onAddToExisting = { plId ->
                playlists = LocalStore.addSongsToPlaylist(context, plId, targets.map { it.id })
                addPlaylistSongs = null
                statusMessage = tr(R.string.added_song_s_to_playlist, targets.size)
            },
            onCreateAndAdd = { name ->
                playlists = LocalStore.createPlaylist(context, name, targets.map { it.id })
                addPlaylistSongs = null
                statusMessage = tr(R.string.created, name, targets.size)
            }
        )
    }

    expandedShelf?.let { (title, list) ->
        FullSongListSheet(
            title = title,
            songs = list,
            currentSongId = currentSong?.id,
            isPlaying = isPlaying,
            onDismiss = { expandedShelf = null },
            onPlayAll = { playList -> playQueue(playList, 0, title, shuffle = false); expandedShelf = null },
            onShuffleAll = { playList -> playQueue(playList, 0, title, shuffle = true, isExplicitShuffle = true); expandedShelf = null },
            onPlayNext = { playNextSong(it) },
            onPlayNextMultiple = { playNextMultiple(it) },
            onAddToQueue = { addToQueueSong(it) },
            onAddMultipleToQueue = { addToQueueMultiple(it) },
            onAddMultipleToPlaylist = { addPlaylistSongs = it },
            onShareMultiple = { shareMultipleSongs(it) },
            onDeleteMultiple = { confirmDeleteSongs = it },
            onSongMoreClick = { actionSheetFromNowPlaying = false; actionSheetSong = it }
        ) { idx ->
            playQueue(list, idx, title, shuffle = isShuffle); expandedShelf = null
        }
    }

    if (showSettings) {
        SettingsEqualizerSheet(
            themeMode = themeMode,
            useDynamicColor = useDynamicColor,
            uiStyleMode = uiStyleMode,
            crossfadeSec = crossfadeSec,
            eqEnabled = eqEnabled,
            hideShortAudio = hideShortAudio,
            songCount = songs.size,
            onThemeModeChange = onThemeModeChange,
            onDynamicColorChange = onDynamicColorChange,
            onUiStyleModeChange = onUiStyleModeChange,
            onCrossfadeChange = {
                crossfadeSec = it
                CrossfadeConfig.seconds = it
                LocalStore.setCrossfadeSeconds(context, it)
            },
            onEqToggle = { enabled -> eqEnabled = enabled; EqualizerController.setEnabled(enabled) },
            onHideShortChange = { hide ->
                hideShortAudio = hide
                LocalStore.setHideShortAudio(context, hide)
            },
            onRescan = {
                if (!LibraryScanning) scanScope.launch {
                    statusMessage = tr(R.string.scanning_your_library)
                    scanLibrary()
                    statusMessage = tr(R.string.found_songs, rawSongs.size)
                }
            },
            onDismiss = { showSettings = false }
        )
    }
}

private fun greetingText(): String {
    return when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> tr(R.string.good_morning)
        in 12..17 -> tr(R.string.good_afternoon)
        else -> tr(R.string.good_evening)
    }
}

private data class MixTile(
    val x: Float, val y: Float, val w: Float, val h: Float,
    val shape: androidx.compose.ui.graphics.Shape, val tilt: Float = 0f
)

@Composable
private fun M3eMixHero(
    songs: List<Song>,
    onPlay: () -> Unit,
    onOpen: () -> Unit,
    onSongClick: (Int) -> Unit
) {
    val covers = remember(songs) { songs.withIndex().distinctBy { it.value.albumArtUri ?: it.value.id }.take(5) }
    // Posisi dan ukuran relatif terhadap lebar area kolase
    val tiles = remember {
        listOf(
            MixTile(0.25f, 0.04f, 0.50f, 0.70f, RoundedCornerShape(50), 45f),
            MixTile(0.01f, 0.08f, 0.21f, 0.21f, CircleShape),
            MixTile(0.78f, 0.44f, 0.21f, 0.21f, CircleShape),
            MixTile(0.04f, 0.70f, 0.32f, 0.32f, RoundedCornerShape(28), -15f),
            MixTile(0.60f, 0.68f, 0.35f, 0.35f, ExpressiveOrganicShape(lobes = 6, amplitude = 0.08f))
        )
    }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f).noRippleClickable(onOpen)) {
                Text(tr(R.string.your_mix), color = TextPrimary, fontSize = AppType.Huge, lineHeight = 48.sp, fontWeight = FontWeight.ExtraBold)
                Text(tr(R.string.today_s_mix_for_you), color = TextMuted, fontSize = AppType.Body)
            }
            Box(
                modifier = Modifier.size(80.dp).clip(CircleShape).background(SecondaryContainer).bounceClick(onPlay),
                contentAlignment = Alignment.Center
            ) { ShuffleIcon(OnSecondaryContainer, 28.dp) }
        }
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(top = 16.dp).aspectRatio(0.95f)) {
            val unit = maxWidth
            covers.forEachIndexed { i, entry ->
                val tile = tiles[i]
                Box(
                    modifier = Modifier
                        .offset(x = unit * tile.x, y = unit * tile.y)
                        .size(width = unit * tile.w, height = unit * tile.h)
                        .graphicsLayer { rotationZ = tile.tilt }
                        .clip(tile.shape)
                        .background(SurfaceContainerHigh)
                        .bounceClick { onSongClick(entry.index) },
                    contentAlignment = Alignment.Center
                ) {
                    // Gambar tetap tegak walau bentuknya miring
                    val art = Modifier.fillMaxSize().graphicsLayer {
                        rotationZ = -tile.tilt
                        val zoom = if (tile.tilt != 0f) 1.45f else 1f
                        scaleX = zoom
                        scaleY = zoom
                    }
                    if (entry.value.albumArtUri != null) {
                        AsyncImage(model = rememberArtworkRequest(entry.value.albumArtUri), contentDescription = entry.value.title, contentScale = ContentScale.Crop, modifier = art)
                    } else {
                        DynamicCoverPlaceholder(seedText = entry.value.title, modifier = art, iconSize = 32.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    totalSongs: Int,
    currentSongId: Long?,
    recentSongs: List<Song>,
    mostPlayed: List<Song>,
    recentlyAdded: List<Song>,
    todayMix: MixPlaylist?,
    favorites: List<Song>,
    bottomPadding: Dp,
    onSettingsClick: () -> Unit,
    onShuffleAll: () -> Unit,
    onPlayNow: () -> Unit,
    onSongClick: (List<Song>, Int, String) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onArtistClick: (String) -> Unit,
    onOpenMixPage: (MixPlaylist) -> Unit,
    onPlayMix: (MixPlaylist) -> Unit,
    onOpenFullList: (String, List<Song>) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        item(key = "home_header") {
            Column(modifier = Modifier.statusBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(greetingText(), color = TextPrimary, fontSize = AppType.Hero, fontWeight = m3eHeaderWeight(), letterSpacing = m3eHeaderTracking())
                        Text(tr(R.string.songs, fmtCount(totalSongs)), color = TextMuted, fontSize = AppType.Body)
                    }
                    Box(
                        modifier = Modifier.size(44.dp)
                            .let {
                                if (NeuEnabled) it.neumorphicSurface(NeuSurfaceType.CONVEX, cornerRadius = 22.dp, offset = 4.dp)
                                else it
                                    .clip(if (ExpressiveEnabled) RoundedCornerShape(16.dp) else activeButtonShape())
                                    .background(if (ExpressiveEnabled) SurfaceElevated else GlassFill)
                                    .let { m -> if (ExpressiveEnabled) m else m.border(GlassBorderWidth, glassBorderBrush(), activeButtonShape()) }
                            }
                            .bounceClick(onSettingsClick),
                        contentAlignment = Alignment.Center
                    ) { SettingsOutlineIcon(tint = if (ExpressiveEnabled) OnTertiaryContainer else TextPrimary, size = 20.dp) }
                }

                Spacer(Modifier.height(18.dp))
                // Play now (kiri, aksen) dan Shuffle (kanan, tonal); tinggi visual 42dp, area sentuh 48dp
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val hasSongs = totalSongs > 0
                    Box(
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            .let { if (hasSongs) it.bounceClick(onPlayNow) else it },
                        contentAlignment = Alignment.Center
                    ) {
                        val fg = if (NeuEnabled) AccentMint else if (ExpressiveEnabled) OnSecondaryContainer else OnAccent
                        Row(
                            modifier = Modifier.fillMaxWidth().height(42.dp)
                                .let {
                                    if (NeuEnabled) it.neumorphicSurface(
                                        type = NeuSurfaceType.CONVEX, cornerRadius = 21.dp, offset = 4.dp,
                                        accentBorder = hasSongs, borderWidth = 1.dp
                                    ) else it
                                        .clip(RoundedCornerShape(AppRadius.pill))
                                        .background((if (ExpressiveEnabled) SecondaryContainer else AccentMint).copy(alpha = if (hasSongs) 1f else 0.35f))
                                },
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                        ) {
                            PlayFillIcon(tint = fg.copy(alpha = if (hasSongs) 1f else 0.55f), size = 16.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(tr(R.string.play_now), color = fg.copy(alpha = if (hasSongs) 1f else 0.55f), fontWeight = FontWeight.SemiBold, fontSize = AppType.BodyLarge)
                        }
                    }
                    Box(
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            .let { if (hasSongs) it.bounceClick(onShuffleAll) else it },
                        contentAlignment = Alignment.Center
                    ) {
                        val tint = TextPrimary.copy(alpha = if (hasSongs) 1f else 0.45f)
                        Row(
                            modifier = Modifier.fillMaxWidth().height(42.dp)
                                .let {
                                    if (NeuEnabled) it.neumorphicSurface(type = NeuSurfaceType.CONCAVE, cornerRadius = 21.dp, offset = 4.dp)
                                    else it.clip(RoundedCornerShape(AppRadius.pill))
                                        .background((if (ExpressiveEnabled) SecondaryContainer else GlassFill).copy(alpha = if (hasSongs) 1f else 0.5f))
                                        .let { m -> if (ExpressiveEnabled) m else m.border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(AppRadius.pill)) }
                                },
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                        ) {
                            ShuffleIcon(tint = tint, size = 16.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(tr(R.string.shuffle), color = tint, fontWeight = FontWeight.SemiBold, fontSize = AppType.BodyLarge)
                        }
                    }
                }
            }
        }

        if (totalSongs == 0 && LibraryScanning) {
            item(key = "home_loading") { SkeletonList() }
        } else if (totalSongs == 0) {
            item(key = "home_empty") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (LibraryScanning) tr(R.string.scanning_your_library) else tr(R.string.no_songs_found_on_your_device),
                        color = TextMuted,
                        fontSize = AppType.BodyLarge,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        todayMix?.let { mix ->
            item(key = "home_mix") {
                run {
                Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr(R.string.made_for_you), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .let {
                                if (NeuEnabled) it.neumorphicSurface(NeuSurfaceType.FLAT, cornerRadius = AppRadius.card, offset = 6.dp)
                                else it
                                    .clip(RoundedCornerShape(activeCardRadius()))
                                    .background(if (ExpressiveEnabled) SurfaceSolid else GlassFill)
                                    .let { m -> if (ExpressiveEnabled) m else m.border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(activeCardRadius())) }
                            }
                            .bounceClick { onOpenMixPage(mix) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AlbumArtBox(uri = mix.songs.firstOrNull()?.albumArtUri, size = 64.dp, radius = AppRadius.thumbSm)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(mix.title, color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.Bold)
                            Text(mix.subtitle, color = TextMuted, fontSize = AppType.Body)
                        }
                        Box(
                            modifier = Modifier.size(44.dp)
                                .clip(if (ExpressiveEnabled) RoundedCornerShape(16.dp) else activeButtonShape())
                                .bounceClick { onPlayMix(mix) }
                                .background(if (ExpressiveEnabled) TertiaryAccent else AccentMint),
                            contentAlignment = Alignment.Center
                        ) {
                            PlayFillIcon(tint = if (ExpressiveEnabled) OnTertiary else OnAccent, size = 16.dp)
                        }
                    }
                }
                }
            }
        }

        if (favorites.isNotEmpty()) item(key = "home_fav") {
            SongShelfLimited(tr(R.string.favorites), currentSongId, favorites.take(10), favorites.size, { onSongClick(favorites, it, tr(R.string.favorites)) }, onSongLongClick, onArtistClick) {
                onOpenFullList(tr(R.string.favorites), favorites)
            }
        }
        if (mostPlayed.isNotEmpty()) item(key = "home_most") {
            SongShelfLimited(tr(R.string.most_played), currentSongId, mostPlayed.take(10), mostPlayed.size, { onSongClick(mostPlayed, it, tr(R.string.most_played)) }, onSongLongClick, onArtistClick) {
                onOpenFullList(tr(R.string.most_played), mostPlayed)
            }
        }
        if (recentSongs.isNotEmpty()) item(key = "home_recent") {
            SongShelfLimited(tr(R.string.recently_played), currentSongId, recentSongs.take(10), recentSongs.size, { onSongClick(recentSongs, it, tr(R.string.recently_played)) }, onSongLongClick, onArtistClick) {
                onOpenFullList(tr(R.string.recently_played), recentSongs)
            }
        }
        if (recentlyAdded.isNotEmpty()) item(key = "home_added") {
            SongShelfLimited(tr(R.string.recently_added), currentSongId, recentlyAdded.take(10), recentlyAdded.size, { onSongClick(recentlyAdded, it, tr(R.string.recently_added)) }, onSongLongClick, onArtistClick) {
                onOpenFullList(tr(R.string.recently_added), recentlyAdded)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun LibraryScreen(
    songs: List<Song>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    playCounts: Map<Long, Int>,
    currentSongId: Long?,
    isPlaying: Boolean = false,
    bottomPadding: Dp,
    onSongClick: (List<Song>, Int, String) -> Unit,
    onPlaySelected: (List<Song>) -> Unit,
    onPlayNext: (Song) -> Unit,
    onPlayNextMultiple: (List<Song>) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddMultipleToQueue: (List<Song>) -> Unit,
    onAddMultipleToPlaylist: (List<Song>) -> Unit,
    onShareMultiple: (List<Song>) -> Unit,
    onDeleteMultiple: (List<Song>) -> Unit,
    onOpenActionSheet: (Song) -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    onArtistClick: (ArtistGroup) -> Unit
) {
    var filter by remember { mutableStateOf(LibraryFilter.SONGS) }
    var songSort by remember { mutableStateOf(SongSortOption.NAME) }
    var songAsc by remember { mutableStateOf(true) }
    var artistSort by remember { mutableStateOf(GroupSortOption.NAME) }
    var artistAsc by remember { mutableStateOf(true) }
    var albumSort by remember { mutableStateOf(GroupSortOption.NAME) }
    var albumAsc by remember { mutableStateOf(true) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showMultiSelectSheet by remember { mutableStateOf(false) }
    var draggingLetter by remember { mutableStateOf<String?>(null) }
    var lastDraggedLetter by remember { mutableStateOf("") }
    LaunchedEffect(draggingLetter) {
        if (draggingLetter != null) lastDraggedLetter = draggingLetter!!
    }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    LaunchedEffect(songs) {
        val validIds = songs.mapTo(mutableSetOf()) { it.id }
        val filtered = selectedIds.intersect(validIds)
        if (filtered.size != selectedIds.size) selectedIds = filtered
    }
    val isSelecting = selectedIds.isNotEmpty()
    BackHandler(enabled = isSelecting && filter == LibraryFilter.SONGS) {
        selectedIds = emptySet()
    }

    val sortedSongs = remember(songs, songSort, songAsc, playCounts) {
        val base = when (songSort) {
            SongSortOption.NAME -> songs.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            SongSortOption.DATE -> songs.sortedBy { it.dateAdded }
            SongSortOption.PLAYS -> songs.sortedBy { playCounts[it.id] ?: 0 }
        }
        if (songAsc) base else base.reversed()
    }
    val sortedArtists = remember(artists, artistSort, artistAsc) {
        val base = when (artistSort) {
            GroupSortOption.NAME -> artists.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
            GroupSortOption.COUNT -> artists.sortedBy { it.songs.size }
        }
        if (artistAsc) base else base.reversed()
    }
    val sortedAlbums = remember(albums, albumSort, albumAsc) {
        val base = when (albumSort) {
            GroupSortOption.NAME -> albums.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
            GroupSortOption.COUNT -> albums.sortedBy { it.songs.size }
        }
        if (albumAsc) base else base.reversed()
    }

    val listState = rememberLazyListState()
    val artistsListState = rememberLazyListState()
    val albumsListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val activeSongIndex = remember(sortedSongs, currentSongId) {
        sortedSongs.indexOfFirst { it.id == currentSongId }
    }
    val tabs = remember { listOf(LibraryFilter.SONGS, LibraryFilter.ARTISTS, LibraryFilter.ALBUMS) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            Text(
                tr(R.string.library),
                color = TextPrimary,
                fontSize = AppType.Hero,
                fontWeight = m3eHeaderWeight(),
                letterSpacing = m3eHeaderTracking(),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            )

            // Unified 3-tab segmented pill with sliding thin-border indicator (tap or drag)
            val libTabHaptic = LocalHapticFeedback.current
            var libTabDragFraction by remember { mutableStateOf<Float?>(null) }
            val currentFilterState by rememberUpdatedState(filter)
            val isSelectingState by rememberUpdatedState(isSelecting)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(44.dp)
                    .let {
                        if (NeuEnabled) it.neumorphicSurface(NeuSurfaceType.PRESSED, cornerRadius = 22.dp, offset = 4.dp)
                        else it
                            .clip(RoundedCornerShape(AppRadius.pill))
                            .background(GlassFill)
                            .border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(AppRadius.pill))
                    }
                    .padding(4.dp)
                    .pointerInput(tabs) {
                        fun selectFromX(x: Float) {
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val clamped = (x / w).coerceIn(0f, 1f)
                            libTabDragFraction = (clamped * tabs.size - 0.5f).coerceIn(0f, (tabs.size - 1).toFloat())
                        }
                        fun commitDrag() {
                            val f = libTabDragFraction
                            libTabDragFraction = null
                            if (f != null) {
                                val targetTab = tabs[f.roundToInt().coerceIn(0, tabs.lastIndex)]
                                if (targetTab != currentFilterState) {
                                    libTabHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isSelectingState && targetTab != LibraryFilter.SONGS) selectedIds = emptySet()
                                    filter = targetTab
                                }
                            }
                        }
                        detectHorizontalDragGestures(
                            onDragStart = { offset -> selectFromX(offset.x) },
                            onDragEnd = { commitDrag() },
                            onDragCancel = { commitDrag() },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                selectFromX(change.position.x)
                            }
                        )
                    }
            ) {
                val segmentWidth = maxWidth / tabs.size
                val indicatorOffset by animateDpAsState(
                    targetValue = segmentWidth * (libTabDragFraction ?: filter.index.toFloat()),
                    animationSpec = if (libTabDragFraction != null) {
                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
                    } else {
                        spring(
                            dampingRatio = if (ExpressiveEnabled) Spring.DampingRatioMediumBouncy else 0.78f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    },
                    label = "LibraryTabSlide"
                )

                // Thin border active indicator (or borderless SecondaryContainer in M3 Expressive)
                Box(
                    modifier = Modifier
                        .graphicsLayer { translationX = indicatorOffset.toPx() }
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .let {
                            if (NeuEnabled) it.neumorphicSurface(NeuSurfaceType.FLAT, cornerRadius = 18.dp, offset = 3.dp, accentBorder = true, borderWidth = 1.dp)
                            else it
                                .clip(RoundedCornerShape(AppRadius.pill))
                                .background(if (ExpressiveEnabled) PrimaryContainer else TextPrimary.copy(alpha = 0.08f))
                                .let { m -> m }
                        }
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEach { tab ->
                        val active = filter == tab
                        val textColor by animateColorAsState(
                            targetValue = if (active) TextPrimary else TextMuted,
                            animationSpec = tween(180),
                            label = "LibTabText"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(AppRadius.pill))
                                .noRippleClickable {
                                    if (isSelecting && tab != LibraryFilter.SONGS) selectedIds = emptySet()
                                    filter = tab
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                color = textColor,
                                fontSize = AppType.Body,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Contextual multi-select bar (inspired by reference 263902.jpg, clean black & white)
            AnimatedContent(
                targetState = isSelecting && filter == LibraryFilter.SONGS,
                transitionSpec = { (FadeInTween + scaleIn(initialScale = 0.97f)) togetherWith (FadeOutTween + scaleOut(targetScale = 0.97f)) },
                label = "LibTopActionBar"
            ) { selecting ->
                if (selecting) {
                    val allSelected = sortedSongs.isNotEmpty() && selectedIds.size == sortedSongs.size
                    val selectedSongs = remember(selectedIds, sortedSongs) { sortedSongs.filter { selectedIds.contains(it.id) } }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .height(52.dp)
                            .clip(RoundedCornerShape(AppRadius.pill))
                            .background(if (ExpressiveEnabled) SecondaryContainer else GlassFill)
                            .border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(AppRadius.pill))
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(36.dp).bounceClick { selectedIds = emptySet() }.clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) { CloseIcon(tint = TextPrimary, size = 16.dp) }
                            Text(
                                tr(R.string.selected, selectedIds.size),
                                color = TextPrimary,
                                fontSize = AppType.BodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp).bounceClick {
                                    selectedIds = if (allSelected) emptySet() else sortedSongs.map { it.id }.toSet()
                                }.clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) { SelectAllIcon(tint = if (allSelected) TextPrimary else TextMuted, checked = allSelected, size = 19.dp) }
                            Box(
                                modifier = Modifier.size(38.dp).bounceClick {
                                    onPlaySelected(selectedSongs)
                                    selectedIds = emptySet()
                                }.clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) { PlayFillIcon(tint = TextPrimary, size = 16.dp) }
                            Box(
                                modifier = Modifier.size(38.dp).bounceClick { showMultiSelectSheet = true }.clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) { MoreDotsIcon(tint = TextPrimary, size = 16.dp) }
                        }
                    }
                } else {
                    val countText = when (filter) {
                        LibraryFilter.SONGS -> tr(R.string.songs, fmtCount(sortedSongs.size))
                        LibraryFilter.ARTISTS -> tr(R.string.artists, fmtCount(sortedArtists.size))
                        LibraryFilter.ALBUMS -> tr(R.string.albums, fmtCount(sortedAlbums.size))
                    }
                    val sortAscNow = when (filter) {
                        LibraryFilter.SONGS -> songAsc
                        LibraryFilter.ARTISTS -> artistAsc
                        LibraryFilter.ALBUMS -> albumAsc
                    }
                    val sortText = when (filter) {
                        LibraryFilter.SONGS -> songSort.label
                        LibraryFilter.ARTISTS -> artistSort.label
                        LibraryFilter.ALBUMS -> albumSort.label
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(countText, color = TextMuted, fontSize = AppType.Body)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (filter == LibraryFilter.SONGS && activeSongIndex >= 0) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .bounceClick {
                                            scope.launch {
                                                val firstVisible = listState.firstVisibleItemIndex
                                                val distance = abs(activeSongIndex - firstVisible)
                                                if (distance > 25) {
                                                    val preTarget = if (activeSongIndex > firstVisible) {
                                                        (activeSongIndex - 15).coerceAtLeast(0)
                                                    } else {
                                                        (activeSongIndex + 15).coerceAtMost(sortedSongs.lastIndex)
                                                    }
                                                    listState.scrollToItem(preTarget)
                                                }
                                                listState.animateScrollToItem(activeSongIndex)
                                            }
                                        }
                                        ,
                                    contentAlignment = Alignment.Center
                                ) {
                                    JumpToPlayingIcon(tint = if (ExpressiveEnabled) OnSecondaryContainer else TextPrimary, size = 18.dp)
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .bounceClick { showSortSheet = true },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                ArrowIcon(tint = if (ExpressiveEnabled) OnSecondaryContainer else TextPrimary, size = 12.dp, up = sortAscNow)
                                Text(sortText, color = if (ExpressiveEnabled) OnSecondaryContainer else TextPrimary, fontSize = AppType.Body, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            // Same directional slide as the bottom navigation tabs
            AnimatedContent(
                targetState = filter,
                transitionSpec = { tabSlideTransform(forward = targetState.index > initialState.index) },
                label = "LibTabContent"
            ) { activeFilter ->
                when (activeFilter) {
                    LibraryFilter.SONGS -> {
                        val libHaptic = LocalHapticFeedback.current
                        if (sortedSongs.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding, start = 24.dp, end = 24.dp), contentAlignment = Alignment.Center) {
                                Text(if (LibraryScanning) tr(R.string.scanning_your_library) else tr(R.string.no_songs_found_on_your_device_2), color = TextMuted, fontSize = AppType.BodyLarge, textAlign = TextAlign.Center)
                            }
                        } else Box(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    end = if (songSort == SongSortOption.NAME && !isSelecting) 40.dp else 16.dp,
                                    bottom = bottomPadding
                                ),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                items(sortedSongs.size, key = { sortedSongs[it].id }, contentType = { "lib_song" }) { idx ->
                                    val song = sortedSongs[idx]
                                    val checked = selectedIds.contains(song.id)
                                    val isActive = song.id == currentSongId
                                    if (isSelecting) {
                                        val rowBg by animateColorAsState(
                                            targetValue = if (checked) TextPrimary.copy(alpha = 0.08f) else Color.Transparent,
                                            animationSpec = tween(160),
                                            label = "SelRowBg"
                                        )
                                        val rowBorder by animateColorAsState(
                                            targetValue = if (checked) TextPrimary.copy(alpha = 0.22f) else Color.Transparent,
                                            animationSpec = tween(160),
                                            label = "SelRowBorder"
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(AppRadius.control))
                                                .background(rowBg)
                                                .border(1.dp, rowBorder, RoundedCornerShape(AppRadius.control))
                                                .combinedClickable(
                                                    onClick = { selectedIds = if (checked) selectedIds - song.id else selectedIds + song.id },
                                                    onLongClick = { selectedIds = if (checked) selectedIds - song.id else selectedIds + song.id }
                                                )
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                AlbumArtBox(uri = song.albumArtUri, size = 48.dp, radius = AppRadius.thumbSm)
                                                if (checked) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .clip(RoundedCornerShape(AppRadius.thumbSm))
                                                            .background(Color.Black.copy(alpha = 0.48f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(26.dp)
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(AccentMint),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            CheckIcon(tint = OnAccent, size = 14.dp)
                                                        }
                                                    }
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    song.title,
                                                    color = if (checked || isActive) TextPrimary else TextPrimary.copy(alpha = 0.9f),
                                                    fontSize = AppType.BodyLarge,
                                                    fontWeight = if (checked || isActive) FontWeight.SemiBold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    "${song.artist} · ${song.album}",
                                                    color = TextMuted,
                                                    fontSize = AppType.Body,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(formatTime(song.durationMs), color = TextMuted, fontSize = AppType.Label)
                                        }
                                    } else {
                                        SwipeableSongRow(
                                            song = song,
                                            isActive = isActive,
                                            isPlaying = isPlaying,
                                            onClick = { onSongClick(sortedSongs, idx, tr(R.string.library)) },
                                            onLongClick = {
                                                selectedIds = setOf(song.id)
                                            },
                                            onSwipeRightPlayNext = {
                                                onPlayNext(song)
                                            },
                                            onSwipeLeftAddQueue = {
                                                onAddToQueue(song)
                                            },
                                            onMoreClick = { onOpenActionSheet(song) }
                                        )
                                    }
                                }
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = draggingLetter != null,
                                enter = scaleIn(spring(dampingRatio = 0.75f)) + FadeInTween,
                                exit = scaleOut(tween(150)) + FadeOutTween,
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(AppRadius.card))
                                        .background(if (ExpressiveEnabled) SecondaryContainer else GlassFill)
                                        .border(1.dp, TextPrimary.copy(alpha = 0.45f), RoundedCornerShape(AppRadius.card)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(lastDraggedLetter, color = TextPrimary, fontSize = AppType.Hero, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (songSort == SongSortOption.NAME && sortedSongs.isNotEmpty() && !isSelecting) {
                                val scrollFraction by remember {
                                    derivedStateOf {
                                        val total = (sortedSongs.size - 1).coerceAtLeast(1)
                                        (listState.firstVisibleItemIndex.toFloat() / total).coerceIn(0f, 1f)
                                    }
                                }
                                var isDraggingBar by remember { mutableStateOf(false) }
                                val barWidth by animateDpAsState(
                                    targetValue = if (isDraggingBar) 6.dp else 4.dp,
                                    animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
                                    label = "FastScrollWidth"
                                )
                                val barColor by animateColorAsState(
                                    targetValue = if (isDraggingBar) AccentMint else TextMuted.copy(alpha = 0.55f),
                                    animationSpec = tween(150),
                                    label = "FastScrollColor"
                                )

                                BoxWithConstraints(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .fillMaxHeight()
                                        .padding(top = 6.dp, bottom = bottomPadding + 10.dp, end = 6.dp)
                                        .width(24.dp)
                                        .pointerInput(sortedSongs) {
                                            fun jumpToY(y: Float) {
                                                val frac = (y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                val targetIdx = (frac * sortedSongs.lastIndex).roundToInt()
                                                    .coerceIn(0, sortedSongs.lastIndex)
                                                val first = sortedSongs[targetIdx].title.firstOrNull()?.uppercaseChar() ?: '#'
                                                draggingLetter = if (first.isLetter()) first.toString() else "#"
                                                scope.launch { listState.scrollToItem(targetIdx) }
                                            }
                                            detectVerticalDragGestures(
                                                onDragStart = { offset ->
                                                    isDraggingBar = true
                                                    jumpToY(offset.y)
                                                },
                                                onDragEnd = {
                                                    isDraggingBar = false
                                                    draggingLetter = null
                                                },
                                                onDragCancel = {
                                                    isDraggingBar = false
                                                    draggingLetter = null
                                                },
                                                onVerticalDrag = { change, _ ->
                                                    change.consume()
                                                    jumpToY(change.position.y)
                                                }
                                            )
                                        }
                                ) {
                                    val trackHeight = maxHeight
                                    val thumbHeight = 46.dp
                                    val maxOffset = (trackHeight - thumbHeight).coerceAtLeast(0.dp)
                                    val thumbOffset = maxOffset * scrollFraction

                                    // Track tipis di belakang thumb
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .padding(end = 3.dp)
                                            .width(2.dp)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(AppRadius.pill))
                                            .background(TextMuted.copy(alpha = 0.14f))
                                    )

                                    // Kapsul thumb yang ikut posisi scroll & bisa ditarik
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = thumbOffset, end = (4.dp - barWidth / 2).coerceAtLeast(0.dp))
                                            .width(barWidth)
                                            .height(thumbHeight)
                                            .clip(RoundedCornerShape(AppRadius.pill))
                                            .background(barColor)
                                    )
                                }
                            }
                        }
                    }

                    LibraryFilter.ARTISTS -> {
                        if (sortedArtists.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding, start = 24.dp, end = 24.dp), contentAlignment = Alignment.Center) {
                                Text(tr(R.string.no_artists_found), color = TextMuted, fontSize = AppType.BodyLarge, textAlign = TextAlign.Center)
                            }
                        } else LazyColumn(
                            state = artistsListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = bottomPadding),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(sortedArtists, key = { it.name }, contentType = { "lib_artist" }) { art ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(AppRadius.control))
                                        .bounceClick { onArtistClick(art) }.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    AlbumArtBox(uri = art.artUri, size = 52.dp, radius = 26.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(art.name, color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(tr(R.string.albums_songs, art.albums.size, art.songs.size), color = TextMuted, fontSize = AppType.Body)
                                    }
                                }
                            }
                        }
                    }

                    LibraryFilter.ALBUMS -> {
                        if (sortedAlbums.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding, start = 24.dp, end = 24.dp), contentAlignment = Alignment.Center) {
                                Text(tr(R.string.no_albums_found), color = TextMuted, fontSize = AppType.BodyLarge, textAlign = TextAlign.Center)
                            }
                        } else LazyColumn(
                            state = albumsListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = bottomPadding),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(sortedAlbums, key = { "${it.name}_${it.artist}" }, contentType = { "lib_album" }) { alb ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(AppRadius.control))
                                        .bounceClick { onAlbumClick(alb) }.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    AlbumArtBox(uri = alb.artUri, size = 52.dp, radius = AppRadius.thumbSm)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(alb.name, color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(tr(R.string.songs_2, alb.artist, alb.songs.size), color = TextMuted, fontSize = AppType.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Multi-select action sheet (matching reference 263903.jpg)
    if (showMultiSelectSheet && isSelecting) {
        val selectedSongs = remember(selectedIds, sortedSongs) { sortedSongs.filter { selectedIds.contains(it.id) } }
        ModalBottomSheet(
            onDismissRequest = { showMultiSelectSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
        dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    tr(R.string.selected, selectedSongs.size),
                    color = TextPrimary,
                    fontSize = AppType.Headline,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )
                ConceptMenuRow(tr(R.string.play_next), TextPrimary, icon = { PlayOutlineIcon(TextPrimary, 17.dp) }) {
                    showMultiSelectSheet = false
                    onPlayNextMultiple(selectedSongs)
                    selectedIds = emptySet()
                }
                ConceptMenuRow(tr(R.string.add_to_queue), TextPrimary, icon = { QueueMinimalIcon(TextPrimary, 17.dp) }) {
                    showMultiSelectSheet = false
                    onAddMultipleToQueue(selectedSongs)
                    selectedIds = emptySet()
                }
                ConceptMenuRow(tr(R.string.add_to_playlist), TextPrimary, icon = { PlusIcon(TextPrimary, 17.dp) }) {
                    showMultiSelectSheet = false
                    onAddMultipleToPlaylist(selectedSongs)
                    selectedIds = emptySet()
                }
                ConceptMenuRow(tr(R.string.share), TextPrimary, icon = { ShareIcon(TextPrimary, 17.dp) }) {
                    showMultiSelectSheet = false
                    onShareMultiple(selectedSongs)
                    selectedIds = emptySet()
                }
                ConceptMenuRow(tr(R.string.delete_from_device), DangerRed, FontWeight.Medium, icon = { TrashIcon(DangerRed, 17.dp) }, iconBorderColor = DangerRed.copy(alpha = 0.35f)) {
                    showMultiSelectSheet = false
                    onDeleteMultiple(selectedSongs)
                    selectedIds = emptySet()
                }
            }
                    }
        }
    }

    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
        dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(tr(R.string.sort_by), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
                when (filter) {
                    LibraryFilter.SONGS -> {
                        SongSortOption.values().forEach { opt -> SortOptionRow(opt.label, songSort == opt) { songSort = opt } }
                        Spacer(Modifier.height(6.dp)); AscDescToggle(songAsc) { songAsc = it }
                    }
                    LibraryFilter.ARTISTS -> {
                        GroupSortOption.values().forEach { opt -> SortOptionRow(opt.label, artistSort == opt) { artistSort = opt } }
                        Spacer(Modifier.height(6.dp)); AscDescToggle(artistAsc) { artistAsc = it }
                    }
                    LibraryFilter.ALBUMS -> {
                        GroupSortOption.values().forEach { opt -> SortOptionRow(opt.label, albumSort == opt) { albumSort = opt } }
                        Spacer(Modifier.height(6.dp)); AscDescToggle(albumAsc) { albumAsc = it }
                    }
                }
            }
                    }
        }
    }
}

@Composable
private fun SortOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val bgColor by animateColorAsState(if (selected) TextPrimary.copy(alpha = 0.08f) else Color.Transparent, tween(180), label = "SortRowBg")
    val borderColor by animateColorAsState(if (selected) TextPrimary.copy(alpha = 0.25f) else Color.Transparent, tween(180), label = "SortRowBorder")
    val textColor by animateColorAsState(if (selected) TextPrimary else TextMuted, tween(180), label = "SortRowText")
    val dotScale by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium), label = "SortRowDot")
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(AppRadius.control))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(AppRadius.control))
            .bounceClick(onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = textColor, fontSize = AppType.BodyLarge, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        Box(
            modifier = Modifier.size(18.dp).clip(CircleShape)
                .border(1.5.dp, if (selected) AccentMint else TextMuted.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.size(8.dp).graphicsLayer { scaleX = dotScale; scaleY = dotScale }.clip(CircleShape).background(AccentMint))
        }
    }
}

@Composable
private fun AscDescToggle(isAsc: Boolean, onChange: (Boolean) -> Unit) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(AppRadius.pill))
            .background(SurfaceElevated).padding(4.dp)
    ) {
        val segW = maxWidth / 2
        val slideX by animateDpAsState(
            targetValue = if (isAsc) 0.dp else segW,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "AscDescSlide"
        )
        val ascTextColor by animateColorAsState(if (isAsc) TextPrimary else TextMuted, tween(180), label = "AscText")
        val descTextColor by animateColorAsState(if (!isAsc) TextPrimary else TextMuted, tween(180), label = "DescText")
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = slideX.toPx() }
                .width(segW)
                .fillMaxHeight()
                .clip(RoundedCornerShape(AppRadius.pill))
                .background(TextPrimary.copy(alpha = 0.08f))
                .border(0.75.dp, TextPrimary.copy(alpha = 0.45f), RoundedCornerShape(AppRadius.pill))
        )
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(AppRadius.pill)).noRippleClickable { onChange(true) },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ArrowIcon(tint = ascTextColor, size = 12.dp, up = true)
                    Text(tr(R.string.ascending), color = ascTextColor, fontSize = AppType.Body, fontWeight = FontWeight.SemiBold)
                }
            }
            Box(
                modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(AppRadius.pill)).noRippleClickable { onChange(false) },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ArrowIcon(tint = descTextColor, size = 12.dp, up = false)
                    Text(tr(R.string.descending), color = descTextColor, fontSize = AppType.Body, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SwipeableSongRow(
    song: Song,
    isActive: Boolean,
    isPlaying: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeRightPlayNext: () -> Unit,
    onSwipeLeftAddQueue: () -> Unit,
    onMoreClick: () -> Unit,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val rowHaptic = LocalHapticFeedback.current
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffset,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "SwipeRow"
    )
    val density = LocalDensity.current
    val threshold = with(density) { 124.dp.toPx() }
    val maxDragPx = with(density) { 148.dp.toPx() }
    val revealBgPx = with(density) { 16.dp.toPx() }
    val revealLabelPx = with(density) { 24.dp.toPx() }

    val dragProgress = (abs(animatedOffset) / threshold).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppRadius.control))
            .background(
                when {
                    animatedOffset > revealBgPx -> TextPrimary.copy(alpha = 0.06f + 0.16f * dragProgress)
                    animatedOffset < -revealBgPx -> SurfaceElevated.copy(alpha = 0.25f + 0.6f * dragProgress)
                    else -> Color.Transparent
                }
            )
    ) {
        if (animatedOffset > revealLabelPx) {
            Text(
                if (dragProgress >= 1f) tr(R.string.release_play_next) else tr(R.string.play_next),
                color = TextPrimary.copy(alpha = dragProgress),
                fontSize = AppType.Body,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 18.dp)
                    .graphicsLayer {
                        val s = 0.90f + 0.10f * dragProgress
                        scaleX = s; scaleY = s
                    }
            )
        } else if (animatedOffset < -revealLabelPx) {
            Text(
                if (dragProgress >= 1f) tr(R.string.release_queue) else tr(R.string.queue),
                color = TextPrimary.copy(alpha = dragProgress),
                fontSize = AppType.Body,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 18.dp)
                    .graphicsLayer {
                        val s = 0.90f + 0.10f * dragProgress
                        scaleX = s; scaleY = s
                    }
            )
        }

        Row(
            modifier = Modifier
                .graphicsLayer {
                    translationX = animatedOffset
                }
                .fillMaxWidth()
                .clip(RoundedCornerShape(AppRadius.control))
                .background(if (!isActive) Color.Transparent else if (ExpressiveEnabled) PrimaryContainer else TextPrimary.copy(alpha = 0.08f))
                .pointerInput(song.id) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var totalDx = 0f
                            var totalDy = 0f
                            var horizontalLocked = false
                            var canceled = false

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break

                                val dx = change.position.x - change.previousPosition.x
                                val dy = change.position.y - change.previousPosition.y
                                totalDx += dx
                                totalDy += dy

                                if (!horizontalLocked) {
                                    if (abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx)) {
                                        canceled = true
                                        break
                                    }
                                    if (abs(totalDx) > touchSlop * 1.4f && abs(totalDx) > abs(totalDy) * 1.8f) {
                                        horizontalLocked = true
                                    }
                                }

                                if (horizontalLocked) {
                                    change.consume()
                                    dragOffset = (dragOffset + dx).coerceIn(-maxDragPx, maxDragPx)
                                }
                            }

                            if (!canceled && horizontalLocked) {
                                if (dragOffset >= threshold) {
                                    rowHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSwipeRightPlayNext()
                                } else if (dragOffset <= -threshold) {
                                    rowHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSwipeLeftAddQueue()
                                }
                            }
                            dragOffset = 0f
                        }
                    }
                }
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                    onLongClick = {
                        rowHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (leadingContent != null) leadingContent()
            else AlbumArtBox(uri = song.albumArtUri, size = 48.dp, radius = AppRadius.thumbSm, seedText = song.title)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    song.title,
                    color = if (isActive) AccentMint else TextPrimary,
                    fontSize = AppType.BodyLarge,
                    fontWeight = when {
                        SwissEnabled && isActive -> FontWeight.Black
                        SwissEnabled -> FontWeight.Bold
                        isActive -> FontWeight.SemiBold
                        else -> FontWeight.Medium
                    },
                    letterSpacing = if (SwissEnabled) (-0.2).sp else 0.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    song.artist,
                    color = if (isActive && ExpressiveEnabled) TextPrimary else TextMuted,
                    fontSize = AppType.Body,
                    letterSpacing = 0.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isActive && leadingContent == null) {
                MiniEqualizerBars(isPlaying = isPlaying, color = AccentMint, modifier = Modifier.padding(end = 2.dp))
            }
            if (trailingContent != null) {
                trailingContent()
            }
            Box(modifier = Modifier.size(34.dp).bounceClick(onMoreClick), contentAlignment = Alignment.Center) {
                MoreDotsIcon(tint = TextMuted, size = 15.dp)
            }
        }
        if (ZineEnabled || SwissEnabled || VinylEnabled || CassetteEnabled) {
            HorizontalDivider(
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = if (SwissEnabled) 0.dp else 12.dp),
                thickness = if (SwissEnabled || CassetteEnabled) 1.dp else 0.75.dp,
                color = if (SwissEnabled || CassetteEnabled) GlassBorder.copy(alpha = if (CassetteEnabled) 0.6f else 1f) else GlassBorder.copy(alpha = 0.55f)
            )
        }
    }
}

@Composable
private fun MultiSelectTopBar(
    selectedCount: Int,
    allSelected: Boolean,
    onClear: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onPlaySelected: () -> Unit,
    onOpenMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .height(52.dp)
            .clip(RoundedCornerShape(AppRadius.pill))
            .background(GlassFill)
            .border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(AppRadius.pill))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(36.dp).bounceClick(onClear).clip(CircleShape),
                contentAlignment = Alignment.Center
            ) { CloseIcon(tint = TextPrimary, size = 16.dp) }
            Text(
                tr(R.string.selected, selectedCount),
                color = TextPrimary,
                fontSize = AppType.BodyLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp).bounceClick(onToggleSelectAll).clip(CircleShape),
                contentAlignment = Alignment.Center
            ) { SelectAllIcon(tint = if (allSelected) TextPrimary else TextMuted, checked = allSelected, size = 19.dp) }
            Box(
                modifier = Modifier.size(38.dp).bounceClick(onPlaySelected).clip(CircleShape),
                contentAlignment = Alignment.Center
            ) { PlayFillIcon(tint = TextPrimary, size = 16.dp) }
            Box(
                modifier = Modifier.size(38.dp).bounceClick(onOpenMore).clip(CircleShape),
                contentAlignment = Alignment.Center
            ) { MoreDotsIcon(tint = TextPrimary, size = 16.dp) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MultiSelectActionSheet(
    selectedSongs: List<Song>,
    onDismiss: () -> Unit,
    onPlayNextMultiple: (List<Song>) -> Unit,
    onAddMultipleToQueue: (List<Song>) -> Unit,
    onAddMultipleToPlaylist: (List<Song>) -> Unit,
    onRemoveMultipleFromPlaylist: ((List<Song>) -> Unit)? = null,
    onShareMultiple: (List<Song>) -> Unit,
    onDeleteMultiple: (List<Song>) -> Unit,
    onDone: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        scrimColor = SheetScrim,
        shape = FloatingSheetShape,
        dragHandle = null,
        tonalElevation = 0.dp
    ) {
        GlassFloatingSheet {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    tr(R.string.selected, selectedSongs.size),
                    color = TextPrimary,
                    fontSize = AppType.Headline,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )
                ConceptMenuRow(tr(R.string.play_next), TextPrimary, icon = { PlayOutlineIcon(TextPrimary, 17.dp) }) {
                    onDismiss(); onPlayNextMultiple(selectedSongs); onDone()
                }
                ConceptMenuRow(tr(R.string.add_to_queue), TextPrimary, icon = { QueueMinimalIcon(TextPrimary, 17.dp) }) {
                    onDismiss(); onAddMultipleToQueue(selectedSongs); onDone()
                }
                ConceptMenuRow(tr(R.string.add_to_playlist), TextPrimary, icon = { PlusIcon(TextPrimary, 17.dp) }) {
                    onDismiss(); onAddMultipleToPlaylist(selectedSongs); onDone()
                }
                if (onRemoveMultipleFromPlaylist != null) {
                    ConceptMenuRow(tr(R.string.remove_from_playlist), DangerRed, FontWeight.Medium, icon = { TrashIcon(DangerRed, 17.dp) }, iconBorderColor = DangerRed.copy(alpha = 0.35f)) {
                        onDismiss(); onRemoveMultipleFromPlaylist(selectedSongs); onDone()
                    }
                }
                ConceptMenuRow(tr(R.string.share), TextPrimary, icon = { ShareIcon(TextPrimary, 17.dp) }) {
                    onDismiss(); onShareMultiple(selectedSongs); onDone()
                }
                ConceptMenuRow(tr(R.string.delete_from_device), DangerRed, FontWeight.Medium, icon = { TrashIcon(DangerRed, 17.dp) }, iconBorderColor = DangerRed.copy(alpha = 0.35f)) {
                    onDismiss(); onDeleteMultiple(selectedSongs); onDone()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun PlaylistsScreen(
    playlists: List<CustomPlaylist>,
    pinnedPlaylistIds: List<String>,
    modifiedMap: Map<String, Long>,
    allSongs: List<Song>,
    favorites: List<Song>,
    bottomPadding: Dp,
    onCreatePlaylist: (String) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenPlaylist: (CustomPlaylist) -> Unit,
    onPlayPlaylist: (List<Song>, String, Boolean) -> Unit,
    onTogglePinPlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onImportClick: () -> Unit,
    onExportJsonClick: () -> Unit,
    onExportM3uClick: () -> Unit,
    onExportSingleJson: (CustomPlaylist) -> Unit,
    onExportSingleM3u: (CustomPlaylist) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var showExportChoice by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var actionPlaylist by remember { mutableStateOf<CustomPlaylist?>(null) }
    var deleteTarget by remember { mutableStateOf<CustomPlaylist?>(null) }
    var exportSingleChoice by remember { mutableStateOf<CustomPlaylist?>(null) }
    var showFavActions by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CustomPlaylist?>(null) }
    var renameText by remember { mutableStateOf("") }

    var plSort by remember { mutableStateOf(PlaylistsTabSortOption.DATE_MODIFIED) }
    var plAsc by remember { mutableStateOf(false) }
    var showPlSortSheet by remember { mutableStateOf(false) }
    val plHaptic = LocalHapticFeedback.current

    val songById = remember(allSongs) { allSongs.associateBy { it.id } }
    val pinnedSet = remember(pinnedPlaylistIds) { pinnedPlaylistIds.toSet() }
    val playlistStats = remember(playlists, songById, modifiedMap) {
        playlists.associate { pl ->
            var count = 0
            var duration = 0L
            var firstArt: Uri? = null
            for (id in pl.songIds) {
                val song = songById[id] ?: continue
                if (firstArt == null) firstArt = song.albumArtUri
                count++
                duration += song.durationMs
            }
            pl.id to Triple(count, duration, firstArt)
        }
    }
    val orderedPlaylists = remember(playlists, pinnedPlaylistIds, plSort, plAsc, playlistStats, modifiedMap) {
        val byId = playlists.associateBy { it.id }
        val pinnedList = pinnedPlaylistIds.mapNotNull { byId[it] }
        val unpinnedBase = playlists.filterNot { pinnedSet.contains(it.id) }
        val sortedUnpinned = when (plSort) {
            PlaylistsTabSortOption.NAME -> unpinnedBase.sortedBy { it.name.lowercase() }
            PlaylistsTabSortOption.DATE_MODIFIED -> unpinnedBase.sortedBy { modifiedMap[it.id] ?: 0L }
            PlaylistsTabSortOption.SONG_COUNT -> unpinnedBase.sortedBy { playlistStats[it.id]?.first ?: 0 }
            PlaylistsTabSortOption.DURATION -> unpinnedBase.sortedBy { playlistStats[it.id]?.second ?: 0L }
        }
        pinnedList + (if (plAsc) sortedUnpinned else sortedUnpinned.reversed())
    }
    val playlistMeta = remember(orderedPlaylists, playlistStats) {
        orderedPlaylists.associate { pl ->
            val st = playlistStats[pl.id]
            pl.id to ((st?.first ?: 0) to st?.third)
        }
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                tr(R.string.playlists),
                color = TextPrimary,
                fontSize = AppType.Hero,
                fontWeight = m3eHeaderWeight(),
                letterSpacing = m3eHeaderTracking()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).bounceClick { showCreate = true }, contentAlignment = Alignment.Center) {
                    PlusIcon(tint = TextPrimary, size = 20.dp)
                }
                Box(Modifier.size(44.dp).bounceClick(onImportClick), contentAlignment = Alignment.Center) {
                    ImportIcon(tint = TextPrimary, size = 20.dp)
                }
                Box(Modifier.size(44.dp).bounceClick { showExportChoice = true }, contentAlignment = Alignment.Center) {
                    ExportIcon(tint = TextPrimary, size = 20.dp)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(trQty(R.plurals.playlist_count, playlists.size + 1), color = TextMuted, fontSize = AppType.Body)
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .bounceClick { showPlSortSheet = true },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                ArrowIcon(tint = TextPrimary, size = 12.dp, up = plAsc)
                Text(plSort.label, color = TextPrimary, fontSize = AppType.Body, fontWeight = FontWeight.Medium)
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "pl_favs") {
                val favArt = favorites.firstOrNull()?.albumArtUri
                val favInteraction = remember { MutableInteractionSource() }
                val favPressed by favInteraction.collectIsPressedAsState()
                val favScale by animateFloatAsState(
                    targetValue = if (favPressed) 0.95f else 1f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                    label = "FavCardScale"
                )
                Column(
                    modifier = Modifier
                        .graphicsLayer { scaleX = favScale; scaleY = favScale }
                        .clip(RoundedCornerShape(AppRadius.card))
                        .combinedClickable(
                            interactionSource = favInteraction,
                            indication = null,
                            onClick = onOpenFavorites,
                            onLongClick = { plHaptic.performHapticFeedback(HapticFeedbackType.LongPress); showFavActions = true }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(AppRadius.card))
                            .background(SurfaceSolid).border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(AppRadius.card)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (favArt != null) AsyncImage(model = rememberArtworkRequest(favArt, targetSize = 180.dp), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else HeartOutlineIcon(tint = TextPrimary, filled = true, size = 40.dp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(tr(R.string.favorites), color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(tr(R.string.songs, favorites.size), color = TextMuted, fontSize = AppType.Body)
                }
            }

            items(orderedPlaylists, key = { it.id }, contentType = { "playlist_card" }) { pl ->
                val meta = playlistMeta[pl.id]
                val songCount = meta?.first ?: 0
                val firstArt = meta?.second
                val isPinned = pinnedSet.contains(pl.id)
                val plInteraction = remember { MutableInteractionSource() }
                val plPressed by plInteraction.collectIsPressedAsState()
                val plScale by animateFloatAsState(
                    targetValue = if (plPressed) 0.95f else 1f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                    label = "PlCardScale"
                )
                Column(
                    modifier = Modifier
                        .graphicsLayer { scaleX = plScale; scaleY = plScale }
                        .clip(RoundedCornerShape(AppRadius.card))
                        .combinedClickable(
                            interactionSource = plInteraction,
                            indication = null,
                            onClick = { onOpenPlaylist(pl) },
                            onLongClick = { plHaptic.performHapticFeedback(HapticFeedbackType.LongPress); actionPlaylist = pl }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(activeCardRadius()))
                            .background(if (isPinned && ExpressiveEnabled) TertiaryContainer else if (ExpressiveEnabled) SurfaceContainerLow else SurfaceSolid)
                            .border(
                                width = if (ExpressiveEnabled) 0.dp else if (isPinned) 0.8.dp else GlassBorderWidth,
                                color = if (ExpressiveEnabled) Color.Transparent else if (isPinned) AccentMint.copy(alpha = 0.45f) else GlassBorder,
                                shape = RoundedCornerShape(activeCardRadius())
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (firstArt != null) AsyncImage(model = rememberArtworkRequest(firstArt, targetSize = 180.dp), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else DiscIcon(tint = TextMuted.copy(alpha = 0.55f), size = 40.dp)

                        if (isPinned) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.62f))
                                    .border(GlassBorderWidth, Color.White.copy(alpha = 0.18f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                PinIcon(tint = Color.White, filled = true, size = 13.dp)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(pl.name, color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(tr(R.string.songs, songCount), color = TextMuted, fontSize = AppType.Body)
                }
            }

            if (playlists.isEmpty()) {
                item(key = "pl_empty_prompt") {
                    Column(
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(AppRadius.card))
                            .background(GlassFill)
                            .drawBehind {
                                drawRoundRect(
                                    color = TextMuted.copy(alpha = 0.55f),
                                    cornerRadius = CornerRadius(AppRadius.card.toPx()),
                                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)))
                                )
                            }
                            .bounceClick { showCreate = true }.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        PlusIcon(tint = TextPrimary, size = 26.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(tr(R.string.create_playlist), color = TextPrimary, fontSize = AppType.Body, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(4.dp))
                        Text(tr(R.string.no_custom_playlists_yet), color = TextMuted, fontSize = AppType.Label, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }

    if (showFavActions) {
        ModalBottomSheet(
            onDismissRequest = { showFavActions = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
            dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tr(R.string.favorites), color = TextPrimary, fontSize = AppType.Title, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp))
                    if (favorites.isEmpty()) {
                        Text(tr(R.string.no_favorite_songs_yet), color = TextMuted, fontSize = AppType.Body, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp))
                    } else {
                        ConceptMenuRow(tr(R.string.play), TextPrimary, icon = { PlayOutlineIcon(TextPrimary, 17.dp) }) { showFavActions = false; onPlayPlaylist(favorites, tr(R.string.favorites), false) }
                        ConceptMenuRow(tr(R.string.shuffle), TextPrimary, icon = { ShuffleIcon(TextPrimary, 17.dp) }) { showFavActions = false; onPlayPlaylist(favorites, tr(R.string.favorites), true) }
                    }
                }
            }
        }
    }

    actionPlaylist?.let { pl ->
        val plSongs = remember(pl, songById) { pl.songIds.mapNotNull { id -> songById[id] } }
        val isPinned = pinnedSet.contains(pl.id)
        ModalBottomSheet(
            onDismissRequest = { actionPlaylist = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
            dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(pl.name, color = TextPrimary, fontSize = AppType.Title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp))
                    if (plSongs.isNotEmpty()) {
                        ConceptMenuRow(tr(R.string.play), TextPrimary, icon = { PlayOutlineIcon(TextPrimary, 17.dp) }) { actionPlaylist = null; onPlayPlaylist(plSongs, pl.name, false) }
                        ConceptMenuRow(tr(R.string.shuffle), TextPrimary, icon = { ShuffleIcon(TextPrimary, 17.dp) }) { actionPlaylist = null; onPlayPlaylist(plSongs, pl.name, true) }
                    }
                    ConceptMenuRow(
                        label = if (isPinned) tr(R.string.unpin_playlist) else tr(R.string.pin_playlist, pinnedPlaylistIds.size, MAX_PINNED_PLAYLISTS),
                        color = if (isPinned) AccentMint else TextPrimary,
                        icon = { PinIcon(if (isPinned) AccentMint else TextPrimary, filled = isPinned, size = 17.dp) }
                    ) { actionPlaylist = null; onTogglePinPlaylist(pl.id) }
                    ConceptMenuRow(tr(R.string.export_playlist), TextPrimary, icon = { ShareIcon(TextPrimary, 17.dp) }) { actionPlaylist = null; exportSingleChoice = pl }
                    ConceptMenuRow(tr(R.string.rename_playlist), TextPrimary, icon = { EditIcon(TextPrimary, 17.dp) }) { actionPlaylist = null; renameText = pl.name; renameTarget = pl }
                    ConceptMenuRow(tr(R.string.delete_playlist), DangerRed, FontWeight.Medium, { TrashIcon(DangerRed, 17.dp) }, iconBorderColor = DangerRed.copy(alpha = 0.35f)) { actionPlaylist = null; deleteTarget = pl }
                }
            }
        }
    }

    renameTarget?.let { target ->
        ModalBottomSheet(
            onDismissRequest = { renameTarget = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
            dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
                Column(modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr(R.string.rename_playlist), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = renameText, onValueChange = { renameText = it }, singleLine = true,
                        shape = RoundedCornerShape(AppRadius.control), modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceElevated, unfocusedContainerColor = SurfaceElevated,
                            focusedBorderColor = AccentMint, unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                        )
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(AppRadius.control)).bounceClick { renameTarget = null }.background(SurfaceElevated), contentAlignment = Alignment.Center) {
                            Text(tr(R.string.cancel), color = TextMuted, fontSize = AppType.BodyLarge)
                        }
                        Box(modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(AppRadius.control)).bounceClick { onRenamePlaylist(target.id, renameText); renameTarget = null }.background(AccentMint), contentAlignment = Alignment.Center) {
                            Text(tr(R.string.save), color = OnAccent, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        ModalBottomSheet(
            onDismissRequest = { deleteTarget = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
            dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr(R.string.delete_playlist_2), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold)
                    Text(tr(R.string.playlist_will_be_deleted_your_audio, target.name), color = TextMuted, fontSize = AppType.Body)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(AppRadius.control)).bounceClick { deleteTarget = null }.background(SurfaceElevated), contentAlignment = Alignment.Center) { Text(tr(R.string.cancel), color = TextMuted, fontSize = AppType.BodyLarge) }
                        Box(modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(AppRadius.control)).bounceClick { onDeletePlaylist(target.id); deleteTarget = null }.background(DangerRed), contentAlignment = Alignment.Center) { Text(tr(R.string.delete), color = if (ExpressiveEnabled) OnAccent else Color.White, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }

    exportSingleChoice?.let { pl ->
        ModalBottomSheet(
            onDismissRequest = { exportSingleChoice = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
            dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr(R.string.export_2, pl.name), color = TextPrimary, fontSize = AppType.Title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 4.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(AppRadius.control)).background(SurfaceElevated).bounceClick { exportSingleChoice = null; onExportSingleM3u(pl) }, contentAlignment = Alignment.Center) {
                        Text(tr(R.string.export_as_m3u), color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.Medium)
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(AppRadius.control)).background(SurfaceElevated).bounceClick { exportSingleChoice = null; onExportSingleJson(pl) }, contentAlignment = Alignment.Center) {
                        Text(tr(R.string.export_as_json), color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }

    if (showExportChoice) {
        ModalBottomSheet(
            onDismissRequest = { showExportChoice = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
        dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(R.string.export_format), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(AppRadius.control)).background(SurfaceElevated)
                        .bounceClick { showExportChoice = false; onExportM3uClick() },
                    contentAlignment = Alignment.Center
                ) { Text(tr(R.string.export_as_m3u), color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.Medium) }
                Box(
                    modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(AppRadius.control)).background(SurfaceElevated)
                        .bounceClick { showExportChoice = false; onExportJsonClick() },
                    contentAlignment = Alignment.Center
                ) { Text(tr(R.string.export_as_json), color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.Medium) }
            }
                    }
        }
    }

    if (showCreate) {
        ModalBottomSheet(
            onDismissRequest = { showCreate = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
        dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
            Column(modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr(R.string.new_playlist), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = newName, onValueChange = { newName = it }, singleLine = true,
                    placeholder = { Text(tr(R.string.playlist_name), color = TextMuted) },
                    shape = RoundedCornerShape(AppRadius.control),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceElevated, unfocusedContainerColor = SurfaceElevated,
                        focusedBorderColor = AccentMint, unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(AppRadius.control)).bounceClick { showCreate = false }.background(SurfaceElevated), contentAlignment = Alignment.Center) {
                        Text(tr(R.string.cancel), color = TextMuted, fontSize = AppType.BodyLarge)
                    }
                    Box(
                        modifier = Modifier.weight(1f).height(46.dp)
                            .bounceClick {
                                if (newName.isNotBlank()) { onCreatePlaylist(newName.trim()); newName = "" }
                                showCreate = false
                            }
                            .clip(RoundedCornerShape(AppRadius.control)).background(AccentMint),
                        contentAlignment = Alignment.Center
                    ) { Text(tr(R.string.create), color = OnAccent, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
    }

    if (showPlSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPlSortSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
            dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(tr(R.string.sort_playlists), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold)
                    PlaylistsTabSortOption.values().forEach { opt ->
                        SortOptionRow(opt.label, plSort == opt) { plSort = opt }
                    }
                    Spacer(Modifier.height(6.dp))
                    AscDescToggle(plAsc) { plAsc = it }
                }
            }
        }
    }
}


@Composable
private fun StatusBarTopScrim(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .background(
                Brush.verticalGradient(
                    colors = listOf(BgMatte.copy(alpha = 0.92f), BgMatte.copy(alpha = 0.55f), Color.Transparent)
                )
            )
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun PlaylistDetailFullScreen(
    playlist: CustomPlaylist,
    songs: List<Song>,
    allSongs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean = false,
    isReadOnly: Boolean,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onPlaySelected: (List<Song>) -> Unit,
    onPlayNext: (Song) -> Unit,
    onPlayNextMultiple: (List<Song>) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddMultipleToQueue: (List<Song>) -> Unit,
    onAddMultipleToPlaylist: (List<Song>) -> Unit,
    onShareMultiple: (List<Song>) -> Unit,
    onDeleteMultiple: (List<Song>) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onAddSong: (Long) -> Unit,
    onRemoveSong: (Long) -> Unit,
    onRemoveMultipleSongs: (List<Long>) -> Unit,
    onMoveSong: (Int, Int) -> Unit,
    onRename: (String) -> Unit,
    onExportJson: () -> Unit,
    onExportM3u: () -> Unit,
    onDeletePlaylist: () -> Unit
) {
    var sortOption by remember { mutableStateOf(PlaylistSortOption.NAME) }
    var sortAsc by remember { mutableStateOf(true) }
    var customOrder by remember { mutableStateOf(!isReadOnly) }
    var showMenu by remember { mutableStateOf(false) }
    var showAddSongs by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showExportSingle by remember { mutableStateOf(false) }
    var renameText by remember(playlist.name) { mutableStateOf(playlist.name) }
    var songToRemove by remember { mutableStateOf<Song?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var reorderMode by remember { mutableStateOf(false) }
    var showMultiMore by remember { mutableStateOf(false) }
    val isSelecting = selectedIds.isNotEmpty()
    BackHandler(enabled = isSelecting || reorderMode) {
        if (isSelecting) selectedIds = emptySet() else reorderMode = false
    }
    var dragY by remember { mutableFloatStateOf(0f) }
    var isPlDragging by remember { mutableStateOf(false) }
    val animatedPlDragY by animateFloatAsState(
        targetValue = dragY,
        animationSpec = if (isPlDragging) spring(stiffness = Spring.StiffnessHigh) else spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "PlScreenDragY"
    )

    // Continuous reorder state aligned with Up Next queue
    val plDensity = LocalDensity.current
    val defaultRowHeightPx = with(plDensity) { 68.dp.toPx() }
    val plAutoScrollEdgePx = with(plDensity) { 56.dp.toPx() }
    val plListState = rememberLazyListState()
    val plScope = rememberCoroutineScope()
    var draggingIdx by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val displayedSongs = remember(songs, sortOption, sortAsc, customOrder) {
        if (customOrder) songs
        else {
            val base = when (sortOption) {
                PlaylistSortOption.NAME -> songs.sortedBy { it.title.lowercase() }
                PlaylistSortOption.DATE -> songs.sortedBy { it.dateAdded }
                PlaylistSortOption.DURATION -> songs.sortedBy { it.durationMs }
            }
            if (sortAsc) base else base.reversed()
        }
    }
    val selectedSongsPl = displayedSongs.filter { selectedIds.contains(it.id) }
    val currentSongsState = rememberUpdatedState(displayedSongs)
    val onMoveSongState = rememberUpdatedState(onMoveSong)
    val plHaptic = LocalHapticFeedback.current

    val totalDurationMs = remember(songs) { songs.sumOf { it.durationMs } }
    val totalHrs = totalDurationMs / 3600000L
    val totalMins = (totalDurationMs % 3600000L) / 60000L
    val durationLabel = if (totalHrs > 0) tr(R.string.h_min, totalHrs, totalMins) else tr(R.string.min, totalMins)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = animatedPlDragY
                val dragP = (animatedPlDragY / 420f).coerceIn(0f, 1f)
                val topR = (24f * dragP).dp
                shadowElevation = if (animatedPlDragY > 1f) 24.dp.toPx() * dragP else 0f
                shape = RoundedCornerShape(topStart = topR, topEnd = topR)
                clip = animatedPlDragY > 1f
            }
            .background(BgMatte)
    ) {
    // Tombol back: lapisan tetap (overlay), tidak ikut ter-scroll
    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .zIndex(1f)
            .statusBarsPadding()
            .padding(start = 20.dp, top = 10.dp)
            .size(40.dp)
            .clip(activeButtonShape())
            .bounceClick(onBack)
            .background(GlassFill)
            .border(GlassBorderWidth, glassBorderBrush(), activeButtonShape()),
        contentAlignment = Alignment.Center
    ) {
        ChevronLeftIcon(tint = TextPrimary, size = 18.dp)
    }
    LazyColumn(
        state = plListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item(key = "pl_header") {
            Column(
                modifier = Modifier.fillMaxWidth().statusBarsPadding()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { isPlDragging = true },
                            onDragEnd = { isPlDragging = false; if (dragY > 56.dp.toPx()) onBack() else dragY = 0f },
                            onDragCancel = { isPlDragging = false; dragY = 0f },
                            onVerticalDrag = { _, delta -> dragY = (dragY + delta).coerceAtLeast(0f) }
                        )
                    }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                    if (playlist.id != "__today_mix__") {
                        Box(modifier = Modifier.size(40.dp).clip(activeButtonShape()).bounceClick { showMenu = true }.background(GlassFill).border(GlassBorderWidth, glassBorderBrush(), activeButtonShape()), contentAlignment = Alignment.Center) {
                            MoreDotsIcon(tint = TextPrimary, size = 16.dp)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                AlbumArtBox(uri = songs.firstOrNull()?.albumArtUri, size = 196.dp, radius = AppRadius.thumbLg)
                Spacer(Modifier.height(16.dp))
                Text(playlist.name, color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text(tr(R.string.songs_3, songs.size, durationLabel), color = TextMuted, fontSize = AppType.Body)
                Spacer(Modifier.height(18.dp))

                // Satu baris: "Tracks • Sort ▾" (kiri) dan Shuffle bulat + Play pill (kanan)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).bounceClick { showSortSheet = true },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(tr(R.string.tracks_2), color = TextPrimary, fontSize = AppType.Title, fontWeight = FontWeight.SemiBold)
                        Text("•", color = TextMuted, fontSize = AppType.Body)
                        Text(
                            if (customOrder) tr(R.string.custom_order) else sortOption.label,
                            color = TextMuted, fontSize = AppType.Body, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        ChevronDownIcon(tint = TextMuted, size = 12.dp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier.size(48.dp).bounceClick(onShuffleAll),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier.size(42.dp).clip(CircleShape)
                                    .background(if (ExpressiveEnabled) SecondaryContainer else GlassFill)
                                    .border(GlassBorderWidth, glassBorderBrush(), CircleShape),
                                contentAlignment = Alignment.Center
                            ) { ShuffleIcon(tint = TextPrimary, size = 18.dp) }
                        }
                        Box(
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).bounceClick(onPlayAll),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.height(42.dp).clip(RoundedCornerShape(AppRadius.pill))
                                    .background(AccentMint).padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlayFillIcon(tint = OnAccent, size = 14.dp)
                                Spacer(Modifier.width(6.dp))
                                Text(tr(R.string.play), color = OnAccent, fontWeight = FontWeight.SemiBold, fontSize = AppType.BodyLarge)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        if (displayedSongs.isEmpty()) {
            item(key = "pl_empty") {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (isReadOnly) tr(R.string.no_songs_here_yet) else tr(R.string.this_playlist_is_empty_tap_to),
                        color = TextMuted,
                        fontSize = AppType.BodyLarge,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        val plKeys = run {
            val seen = HashMap<Long, Int>(displayedSongs.size)
            displayedSongs.map { item ->
                val occ = seen.getOrDefault(item.id, 0)
                seen[item.id] = occ + 1
                "pld_${item.id}_$occ"
            }
        }
        items(displayedSongs.size, key = { idx -> plKeys[idx] }) { idx ->
            val s = displayedSongs[idx]
            val isActive = s.id == currentSongId
            val isDragging = draggingIdx == idx
            val checked = selectedIds.contains(s.id)
            // pointerInput outlives moves (stable key), so it must read the latest index
            val latestIdx by rememberUpdatedState(idx)
            val dragScale by animateFloatAsState(
                targetValue = if (isDragging) 1.025f else 1f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                label = "PlDragScale"
            )

            Row(
                modifier = Modifier
                    .zIndex(if (isDragging) 2f else 0f)
                    .graphicsLayer {
                        scaleX = dragScale
                        scaleY = dragScale
                        translationY = if (isDragging) dragOffsetY else 0f
                    }
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .clip(RoundedCornerShape(AppRadius.control))
                    .background(
                        when {
                            isDragging -> SurfaceElevated
                            checked -> TextPrimary.copy(alpha = 0.08f)
                            isActive -> if (ExpressiveEnabled) PrimaryContainer else TextPrimary.copy(alpha = 0.08f)
                            else -> Color.Transparent
                        }
                    )
                    .border(
                        width = if (isDragging) 1.dp else 0.dp,
                        color = if (isDragging) AccentMint.copy(alpha = 0.45f) else Color.Transparent,
                        shape = RoundedCornerShape(AppRadius.control)
                    )
                    .combinedClickable(
                        onClick = {
                            when {
                                isSelecting -> selectedIds = if (checked) selectedIds - s.id else selectedIds + s.id
                                reorderMode -> Unit
                                else -> onSongClick(displayedSongs, idx)
                            }
                        },
                        onLongClick = {
                            if (!reorderMode) selectedIds = selectedIds + s.id
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AlbumArtBox(uri = s.albumArtUri, size = 48.dp, radius = AppRadius.thumbSm)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(s.title, color = if (isActive) AccentMint else TextPrimary, fontSize = AppType.BodyLarge, fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${s.artist} • ${s.album}", color = TextMuted, fontSize = AppType.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(formatTime(s.durationMs), color = TextMuted, fontSize = AppType.Label)
                if (isSelecting) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (checked) AccentMint else Color.Transparent)
                            .border(1.dp, if (checked) AccentMint else TextMuted, CircleShape)
                    )
                }
                if (reorderMode && !isReadOnly && customOrder) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .pointerInput(plKeys[idx]) {
                            detectDragGestures(
                                onDragStart = {
                                    if (latestIdx in currentSongsState.value.indices) {
                                        plHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        draggingIdx = latestIdx
                                        dragOffsetY = 0f
                                    }
                                },
                                onDragEnd = {
                                    draggingIdx = null
                                    dragOffsetY = 0f
                                },
                                onDragCancel = {
                                    draggingIdx = null
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    val delta = dragAmount.y
                                    change.consume()
                                    val currentIdx = draggingIdx ?: return@detectDragGestures
                                    val list = currentSongsState.value
                                    if (currentIdx !in list.indices) return@detectDragGestures
                                    dragOffsetY += delta

                                    val layoutInfo = plListState.layoutInfo
                                    val listItemIdx = currentIdx + 1 // +1 for pl_header
                                    val rowStepPx = layoutInfo.visibleItemsInfo
                                        .find { it.index == listItemIdx }
                                        ?.size
                                        ?.toFloat()
                                        ?.takeIf { it > 0f }
                                        ?: defaultRowHeightPx
                                    val threshold = rowStepPx * 0.50f

                                    if (dragOffsetY > threshold && currentIdx < list.lastIndex) {
                                        plHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMoveSongState.value(currentIdx, currentIdx + 1)
                                        draggingIdx = currentIdx + 1
                                        dragOffsetY -= rowStepPx
                                    } else if (dragOffsetY < -threshold && currentIdx > 0) {
                                        plHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMoveSongState.value(currentIdx, currentIdx - 1)
                                        draggingIdx = currentIdx - 1
                                        dragOffsetY += rowStepPx
                                    }

                                    val updatedListItemIdx = (draggingIdx ?: return@detectDragGestures) + 1
                                    val visible = layoutInfo.visibleItemsInfo.find { it.index == updatedListItemIdx }
                                    if (visible != null) {
                                        val itemCenter = visible.offset + visible.size / 2f + dragOffsetY
                                        val vpStart = layoutInfo.viewportStartOffset.toFloat()
                                        val vpEnd = layoutInfo.viewportEndOffset.toFloat()
                                        if (itemCenter < vpStart + plAutoScrollEdgePx && plListState.canScrollBackward) {
                                            plScope.launch {
                                                plListState.scrollToItem(
                                                    (plListState.firstVisibleItemIndex - 1).coerceAtLeast(0)
                                                )
                                            }
                                        } else if (itemCenter > vpEnd - plAutoScrollEdgePx && plListState.canScrollForward) {
                                            plScope.launch {
                                                plListState.scrollToItem(
                                                    (plListState.firstVisibleItemIndex + 1).coerceAtMost(list.size)
                                                )
                                            }
                                        }
                                    }
                                }
                            )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        DragHandleIcon(if (isDragging) AccentMint else TextMuted, 18.dp)
                    }
                } else {
                    Box(modifier = Modifier.size(32.dp).bounceClick { if (!isReadOnly) songToRemove = s else onSongMoreClick(s) }, contentAlignment = Alignment.Center) {
                        MoreDotsIcon(tint = TextMuted, size = 14.dp)
                    }
                }
            }
        }
    }
    AnimatedVisibility(
        visible = reorderMode,
        enter = FadeInTween + slideInVertically { -it / 2 },
        exit = FadeOutTween + slideOutVertically { -it / 2 },
        modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(AppRadius.pill))
                .background(GlassFill)
                .border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(AppRadius.pill))
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(tr(R.string.drag_the_icon_on_the_right), color = TextPrimary, fontSize = AppType.Body, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(
                tr(R.string.done),
                color = AccentMint,
                fontSize = AppType.Body,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.bounceClick { reorderMode = false; draggingIdx = null; dragOffsetY = 0f }.padding(start = 12.dp)
            )
        }
    }
    AnimatedVisibility(
        visible = isSelecting,
        enter = FadeInTween + slideInVertically { -it / 2 },
        exit = FadeOutTween + slideOutVertically { -it / 2 },
        modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding()
    ) {
        MultiSelectTopBar(
            selectedCount = selectedIds.size,
            allSelected = displayedSongs.isNotEmpty() && selectedIds.size == displayedSongs.size,
            onClear = { selectedIds = emptySet() },
            onToggleSelectAll = {
                selectedIds = if (selectedIds.size == displayedSongs.size) emptySet() else displayedSongs.map { it.id }.toSet()
            },
            onPlaySelected = {
                if (selectedSongsPl.isNotEmpty()) {
                    onPlaySelected(selectedSongsPl)
                    selectedIds = emptySet()
                }
            },
            onOpenMore = { showMultiMore = true }
        )
    }
    StatusBarTopScrim(modifier = Modifier.align(Alignment.TopCenter))
    }

    if (showMultiMore && selectedSongsPl.isNotEmpty()) {
        MultiSelectActionSheet(
            selectedSongs = selectedSongsPl,
            onDismiss = { showMultiMore = false },
            onPlayNextMultiple = onPlayNextMultiple,
            onAddMultipleToQueue = onAddMultipleToQueue,
            onAddMultipleToPlaylist = onAddMultipleToPlaylist,
            onRemoveMultipleFromPlaylist = if (!isReadOnly) ({ list: List<Song> ->
                onRemoveMultipleSongs(list.map { it.id })
            }) else null,
            onShareMultiple = onShareMultiple,
            onDeleteMultiple = onDeleteMultiple,
            onDone = { showMultiMore = false; selectedIds = emptySet() }
        )
    }

    songToRemove?.let { s ->
        ModalBottomSheet(
            onDismissRequest = { songToRemove = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
        dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(s.title, color = TextPrimary, fontSize = AppType.Title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp))
                ConceptMenuRow(tr(R.string.remove_from_playlist), DangerRed, FontWeight.Medium, { TrashIcon(DangerRed, 17.dp) }, iconBorderColor = DangerRed.copy(alpha = 0.35f)) {
                    songToRemove = null
                    onRemoveSong(s.id)
                }
                if (customOrder) {
                    ConceptMenuRow(tr(R.string.reorder_songs), TextPrimary, icon = { DragHandleIcon(TextPrimary, 17.dp) }) {
                        songToRemove = null
                        reorderMode = true
                    }
                }
                ConceptMenuRow(tr(R.string.more_actions), TextPrimary, icon = { InfoIcon(TextPrimary, 17.dp) }) {
                    songToRemove = null
                    onSongMoreClick(s)
                }
            }
                    }
        }
    }

    if (showMenu) {
        ModalBottomSheet(
            onDismissRequest = { showMenu = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
        dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(playlist.name, color = TextPrimary, fontSize = AppType.Title, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp))
                if (!isReadOnly) {
                    PlainMenuRow(tr(R.string.add_songs_to_playlist), TextPrimary, FontWeight.SemiBold, { PlusIcon(TextPrimary, 17.dp) }) { showMenu = false; showAddSongs = true }
                }
                if (!isReadOnly && songs.size > 1) {
                    PlainMenuRow(tr(R.string.reorder_songs), TextPrimary, icon = { DragHandleIcon(TextPrimary, 17.dp) }) {
                        showMenu = false
                        selectedIds = emptySet()
                        customOrder = true
                        reorderMode = true
                    }
                }
                if (!isReadOnly) {
                    PlainMenuRow(tr(R.string.export_playlist), TextPrimary, icon = { ShareIcon(TextPrimary, 17.dp) }) { showMenu = false; showExportSingle = true }
                    PlainMenuRow(tr(R.string.rename_playlist), TextPrimary, icon = { EditIcon(TextPrimary, 17.dp) }) { showMenu = false; showRename = true }
                    PlainMenuRow(tr(R.string.delete_playlist), DangerRed, FontWeight.Medium, { TrashIcon(DangerRed, 17.dp) }, iconBorderColor = DangerRed.copy(alpha = 0.35f)) { showMenu = false; showDeleteConfirm = true }
                }
            }
                    }
        }
    }

    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
        dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr(R.string.sort_playlist), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold)
                if (!isReadOnly) SortOptionRow(tr(R.string.custom_order), customOrder) { customOrder = true }
                PlaylistSortOption.values().forEach { opt ->
                    SortOptionRow(opt.label, !customOrder && sortOption == opt) {
                        customOrder = false; sortOption = opt
                    }
                }
                Spacer(Modifier.height(6.dp)); AscDescToggle(sortAsc) { customOrder = false; sortAsc = it }
            }
                    }
        }
    }

    if (showAddSongs) {
        ModalBottomSheet(
            onDismissRequest = { showAddSongs = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
        dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Text(tr(R.string.add_songs), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    val candidates = allSongs.filterNot { playlist.songIds.contains(it.id) }
                    if (candidates.isEmpty()) {
                        item(key = "add_empty") {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
                                Text(tr(R.string.all_songs_are_already_in_this), color = TextMuted, fontSize = AppType.Body, textAlign = TextAlign.Center)
                            }
                        }
                    }
                    items(candidates, key = { "add_${it.id}" }) { s ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(AppRadius.control))
                                .bounceClick { onAddSong(s.id) }.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AlbumArtBox(uri = s.albumArtUri, size = 44.dp, radius = AppRadius.thumbSm)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.title, color = TextPrimary, fontSize = AppType.BodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(s.artist, color = TextMuted, fontSize = AppType.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            PlusIcon(tint = TextPrimary, size = 18.dp)
                        }
                    }
                }
            }
                    }
        }
    }

    if (showRename) {
        ModalBottomSheet(
            onDismissRequest = { showRename = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
        dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
            Column(modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr(R.string.rename_playlist), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = renameText, onValueChange = { renameText = it }, singleLine = true,
                    shape = RoundedCornerShape(AppRadius.control), modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceElevated, unfocusedContainerColor = SurfaceElevated,
                        focusedBorderColor = AccentMint, unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                    )
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(AppRadius.control)).bounceClick { showRename = false }.background(SurfaceElevated), contentAlignment = Alignment.Center) {
                        Text(tr(R.string.cancel), color = TextMuted, fontSize = AppType.BodyLarge)
                    }
                    Box(modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(AppRadius.control)).bounceClick { onRename(renameText); showRename = false }.background(AccentMint), contentAlignment = Alignment.Center) {
                        Text(tr(R.string.save), color = OnAccent, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
    }

    if (showDeleteConfirm) {
        ModalBottomSheet(
            onDismissRequest = { showDeleteConfirm = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
            dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr(R.string.delete_playlist_2), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold)
                    Text(tr(R.string.playlist_will_be_deleted_your_audio, playlist.name), color = TextMuted, fontSize = AppType.Body)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(AppRadius.control)).bounceClick { showDeleteConfirm = false }.background(SurfaceElevated), contentAlignment = Alignment.Center) { Text(tr(R.string.cancel), color = TextMuted, fontSize = AppType.BodyLarge) }
                        Box(modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(AppRadius.control)).bounceClick { showDeleteConfirm = false; onDeletePlaylist() }.background(DangerRed), contentAlignment = Alignment.Center) { Text(tr(R.string.delete), color = if (ExpressiveEnabled) OnAccent else Color.White, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }

    if (showExportSingle) {
        ModalBottomSheet(
            onDismissRequest = { showExportSingle = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
            dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr(R.string.export_2, playlist.name), color = TextPrimary, fontSize = AppType.Title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 4.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(AppRadius.control)).background(SurfaceElevated).bounceClick { showExportSingle = false; onExportM3u() }, contentAlignment = Alignment.Center) { Text(tr(R.string.export_as_m3u), color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.Medium) }
                    Box(modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(AppRadius.control)).background(SurfaceElevated).bounceClick { showExportSingle = false; onExportJson() }, contentAlignment = Alignment.Center) { Text(tr(R.string.export_as_json), color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.Medium) }
                }
            }
        }
    }
}

// Judul penuh (tanpa potong) yang baris-barisnya dibuat seimbang:
// mencari lebar paling sempit yang masih menghasilkan jumlah baris yang sama.
@Composable
private fun BalancedTitle(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val maxPx = with(density) { maxWidth.roundToPx() }
        val fullLines = remember(text, style, maxPx) {
            measurer.measure(AnnotatedString(text), style, constraints = Constraints(maxWidth = maxPx)).lineCount
        }
        val balancedPx = remember(text, style, maxPx, fullLines) {
            var lo = maxPx / 2
            var hi = maxPx
            while (lo < hi) {
                val mid = (lo + hi) / 2
                val lines = measurer.measure(AnnotatedString(text), style, constraints = Constraints(maxWidth = mid)).lineCount
                if (lines <= fullLines) hi = mid else lo = mid + 1
            }
            hi
        }
        Text(
            text,
            color = color,
            style = style,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(with(density) { balancedPx.toDp() })
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArtistDetailFullScreen(
    artist: ArtistGroup,
    currentSongId: Long?,
    isPlaying: Boolean = false,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: (List<Song>) -> Unit,
    onShuffleAll: (List<Song>) -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onPlayNext: (Song) -> Unit,
    onPlayNextMultiple: (List<Song>) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddMultipleToQueue: (List<Song>) -> Unit,
    onAddMultipleToPlaylist: (List<Song>) -> Unit,
    onShareMultiple: (List<Song>) -> Unit,
    onDeleteMultiple: (List<Song>) -> Unit,
    onSongMoreClick: (Song) -> Unit
) {
    var dragY by remember { mutableFloatStateOf(0f) }
    var isArtDragging by remember { mutableStateOf(false) }
    val animatedArtDragY by animateFloatAsState(
        targetValue = dragY,
        animationSpec = if (isArtDragging) spring(stiffness = Spring.StiffnessHigh) else spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "ArtScreenDragY"
    )
    var sortOption by remember { mutableStateOf(PlaylistSortOption.NAME) }
    var sortAsc by remember { mutableStateOf(true) }
    var showSortSheet by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showMultiSelectSheet by remember { mutableStateOf(false) }
    val isSelecting = selectedIds.isNotEmpty()
    val artHaptic = LocalHapticFeedback.current

    val sortedSongs = remember(artist.songs, sortOption, sortAsc) {
        val base = when (sortOption) {
            PlaylistSortOption.NAME -> artist.songs.sortedBy { it.title.lowercase() }
            PlaylistSortOption.DATE -> artist.songs.sortedBy { it.dateAdded }
            PlaylistSortOption.DURATION -> artist.songs.sortedBy { it.durationMs }
        }
        if (sortAsc) base else base.reversed()
    }
    LaunchedEffect(sortedSongs) {
        val validIds = sortedSongs.mapTo(mutableSetOf()) { it.id }
        val filtered = selectedIds.intersect(validIds)
        if (filtered.size != selectedIds.size) selectedIds = filtered
    }
    val selectedSongs = remember(selectedIds, sortedSongs) {
        sortedSongs.filter { selectedIds.contains(it.id) }
    }
    BackHandler(enabled = isSelecting) {
        selectedIds = emptySet()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = animatedArtDragY
                val dragP = (animatedArtDragY / 420f).coerceIn(0f, 1f)
                val topR = (24f * dragP).dp
                shadowElevation = if (animatedArtDragY > 1f) 24.dp.toPx() * dragP else 0f
                shape = RoundedCornerShape(topStart = topR, topEnd = topR)
                clip = animatedArtDragY > 1f
            }
            .background(BgMatte)
    ) {
    // Tombol back: lapisan tetap (overlay), tidak ikut ter-scroll
    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .zIndex(1f)
            .statusBarsPadding()
            .padding(start = 18.dp, top = 10.dp)
            .size(42.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .bounceClick(onBack),
        contentAlignment = Alignment.Center
    ) { ChevronLeftIcon(tint = Color.White, size = 18.dp) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item(key = "artist_hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { isArtDragging = true },
                            onDragEnd = { isArtDragging = false; if (dragY > 56.dp.toPx()) onBack() else dragY = 0f },
                            onDragCancel = { isArtDragging = false; dragY = 0f },
                            onVerticalDrag = { _, delta -> dragY = (dragY + delta).coerceAtLeast(0f) }
                        )
                    }
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(400.dp)
                ) {
                    if (artist.artUri != null) {
                        AsyncImage(
                            model = rememberArtworkRequest(artist.artUri),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize().background(SurfaceElevated))
                    }
                    // Subtle gradient only at the very top and bottom so the artist cover breathes clearly
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.28f),
                                    0.22f to Color.Transparent,
                                    0.66f to Color.Transparent,
                                    1.0f to BgMatte
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 6.dp, bottom = 14.dp)
                ) {
                    // Judul + info di kiri; Shuffle bulat dan Play pill sejajar di kanan
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                artist.name,
                                color = TextPrimary,
                                fontSize = AppType.Hero,
                                lineHeight = 42.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                tr(R.string.albums_songs, artist.albums.size, artist.songs.size),
                                color = TextMuted,
                                fontSize = AppType.Body
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier.size(48.dp).bounceClick { onShuffleAll(sortedSongs) },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier.size(42.dp).clip(CircleShape)
                                        .background(if (ExpressiveEnabled) SecondaryContainer else GlassFill)
                                        .border(GlassBorderWidth, glassBorderBrush(), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) { ShuffleIcon(tint = TextPrimary, size = 18.dp) }
                            }
                            Box(
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).bounceClick { onPlayAll(sortedSongs) },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    modifier = Modifier.height(42.dp).clip(RoundedCornerShape(AppRadius.pill))
                                        .background(AccentMint).padding(horizontal = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PlayFillIcon(tint = OnAccent, size = 14.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr(R.string.play), color = OnAccent, fontWeight = FontWeight.SemiBold, fontSize = AppType.BodyLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (artist.albums.isNotEmpty()) {
            item(key = "artist_albums") {
                Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr(R.string.albums_2), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(artist.albums, key = { it.name }) { alb ->
                            Column(modifier = Modifier.width(128.dp).bounceClick { onAlbumClick(alb) }) {
                                AlbumArtBox(uri = alb.artUri, size = 128.dp, radius = AppRadius.thumbMd)
                                Spacer(Modifier.height(6.dp))
                                Text(alb.name, color = TextPrimary, fontSize = AppType.Body, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(trQty(R.plurals.track_count, alb.songs.size), color = TextMuted, fontSize = AppType.Label)
                            }
                        }
                    }
                }
            }
        }
        item(key = "art_songs_hdr") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(tr(R.string.songs_4), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp).bounceClick { showSortSheet = true },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ArrowIcon(tint = TextPrimary, size = 12.dp, up = sortAsc)
                    Text(sortOption.label, color = TextPrimary, fontSize = AppType.Body)
                }
            }
        }
        items(sortedSongs.size, key = { "as_${sortedSongs[it].id}" }) { idx ->
            val s = sortedSongs[idx]
            val isActive = s.id == currentSongId
            val checked = selectedIds.contains(s.id)
            Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                if (isSelecting) {
                    val rowBg by animateColorAsState(
                        targetValue = if (checked) TextPrimary.copy(alpha = 0.08f) else if (isActive && ExpressiveEnabled) PrimaryContainer else Color.Transparent,
                        animationSpec = tween(160),
                        label = "ArtSelRowBg"
                    )
                    val rowBorder by animateColorAsState(
                        targetValue = if (checked) TextPrimary.copy(alpha = 0.22f) else Color.Transparent,
                        animationSpec = tween(160),
                        label = "ArtSelRowBorder"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(AppRadius.control))
                            .background(rowBg)
                            .border(1.dp, rowBorder, RoundedCornerShape(AppRadius.control))
                            .clickable {
                                selectedIds = if (checked) selectedIds - s.id else selectedIds + s.id
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CheckCircleIcon(checked = checked, size = 22.dp)
                        AlbumArtBox(uri = s.albumArtUri, size = 48.dp, radius = AppRadius.thumbSm, seedText = s.title)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                s.title,
                                color = if (isActive && ExpressiveEnabled) AccentMint else if (checked || isActive) TextPrimary else TextPrimary.copy(alpha = 0.9f),
                                fontSize = AppType.BodyLarge,
                                fontWeight = if (checked || isActive) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(s.album, color = if (isActive && ExpressiveEnabled) TextPrimary else TextMuted, fontSize = AppType.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(formatTime(s.durationMs), color = TextMuted, fontSize = AppType.Label)
                    }
                } else {
                    SwipeableSongRow(
                        song = s,
                        isActive = isActive,
                        isPlaying = isPlaying,
                        onClick = { onSongClick(sortedSongs, idx) },
                        onLongClick = {
                            artHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedIds = setOf(s.id)
                        },
                        onSwipeRightPlayNext = { onPlayNext(s) },
                        onSwipeLeftAddQueue = { onAddToQueue(s) },
                        onMoreClick = { onSongMoreClick(s) },
                        trailingContent = {
                            Text(formatTime(s.durationMs), color = TextMuted, fontSize = AppType.Label)
                        }
                    )
                }
            }
        }
    }
    StatusBarTopScrim(modifier = Modifier.align(Alignment.TopCenter))
    AnimatedVisibility(
        visible = isSelecting,
        enter = FadeInTween + slideInVertically { -it / 2 },
        exit = FadeOutTween + slideOutVertically { -it / 2 },
        modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding()
    ) {
        MultiSelectTopBar(
            selectedCount = selectedIds.size,
            allSelected = sortedSongs.isNotEmpty() && selectedIds.size == sortedSongs.size,
            onClear = { selectedIds = emptySet() },
            onToggleSelectAll = {
                selectedIds = if (selectedIds.size == sortedSongs.size) emptySet() else sortedSongs.map { it.id }.toSet()
            },
            onPlaySelected = {
                if (selectedSongs.isNotEmpty()) {
                    onPlayAll(selectedSongs)
                    selectedIds = emptySet()
                }
            },
            onOpenMore = { showMultiSelectSheet = true }
        )
    }
    }

    if (showMultiSelectSheet && selectedSongs.isNotEmpty()) {
        MultiSelectActionSheet(
            selectedSongs = selectedSongs,
            onDismiss = { showMultiSelectSheet = false },
            onPlayNextMultiple = onPlayNextMultiple,
            onAddMultipleToQueue = onAddMultipleToQueue,
            onAddMultipleToPlaylist = onAddMultipleToPlaylist,
            onShareMultiple = onShareMultiple,
            onDeleteMultiple = onDeleteMultiple,
            onDone = { selectedIds = emptySet() }
        )
    }

    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
        dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr(R.string.sort_artist_songs), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold)
                PlaylistSortOption.values().forEach { opt -> SortOptionRow(opt.label, sortOption == opt) { sortOption = opt } }
                Spacer(Modifier.height(6.dp)); AscDescToggle(sortAsc) { sortAsc = it }
            }
                    }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlbumDetailFullScreen(
    album: AlbumGroup,
    currentSongId: Long?,
    isPlaying: Boolean = false,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: (List<Song>) -> Unit,
    onShuffleAll: (List<Song>) -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onPlayNext: (Song) -> Unit,
    onPlayNextMultiple: (List<Song>) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddMultipleToQueue: (List<Song>) -> Unit,
    onAddMultipleToPlaylist: (List<Song>) -> Unit,
    onShareMultiple: (List<Song>) -> Unit,
    onDeleteMultiple: (List<Song>) -> Unit,
    onSongMoreClick: (Song) -> Unit
) {
    var dragY by remember { mutableFloatStateOf(0f) }
    var isAlbDragging by remember { mutableStateOf(false) }
    val animatedAlbDragY by animateFloatAsState(
        targetValue = dragY,
        animationSpec = if (isAlbDragging) spring(stiffness = Spring.StiffnessHigh) else spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "AlbScreenDragY"
    )
    var sortOption by remember { mutableStateOf(PlaylistSortOption.NAME) }
    var sortAsc by remember { mutableStateOf(true) }
    var customOrder by remember { mutableStateOf(true) }
    var showSortSheet by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showMultiSelectSheet by remember { mutableStateOf(false) }
    val isSelecting = selectedIds.isNotEmpty()
    val albHaptic = LocalHapticFeedback.current
    val sortedSongs = remember(album.songs, sortOption, sortAsc, customOrder) {
        if (customOrder) album.songs
        else {
            val base = when (sortOption) {
                PlaylistSortOption.NAME -> album.songs.sortedBy { it.title.lowercase() }
                PlaylistSortOption.DATE -> album.songs.sortedBy { it.dateAdded }
                PlaylistSortOption.DURATION -> album.songs.sortedBy { it.durationMs }
            }
            if (sortAsc) base else base.reversed()
        }
    }
    LaunchedEffect(sortedSongs) {
        val validIds = sortedSongs.mapTo(mutableSetOf()) { it.id }
        val filtered = selectedIds.intersect(validIds)
        if (filtered.size != selectedIds.size) selectedIds = filtered
    }
    val selectedSongs = remember(selectedIds, sortedSongs) {
        sortedSongs.filter { selectedIds.contains(it.id) }
    }
    BackHandler(enabled = isSelecting) {
        selectedIds = emptySet()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = animatedAlbDragY
                val dragP = (animatedAlbDragY / 420f).coerceIn(0f, 1f)
                val topR = (24f * dragP).dp
                shadowElevation = if (animatedAlbDragY > 1f) 24.dp.toPx() * dragP else 0f
                shape = RoundedCornerShape(topStart = topR, topEnd = topR)
                clip = animatedAlbDragY > 1f
            }
            .background(BgMatte)
    ) {
    // Tombol back: lapisan tetap (overlay), tidak ikut ter-scroll
    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .zIndex(1f)
            .statusBarsPadding()
            .padding(start = 20.dp, top = 10.dp)
            .size(40.dp)
            .clip(activeButtonShape())
            .bounceClick(onBack)
            .background(if (ExpressiveEnabled) SecondaryContainer else GlassFill)
            .border(GlassBorderWidth, glassBorderBrush(), activeButtonShape()),
        contentAlignment = Alignment.Center
    ) {
        ChevronLeftIcon(tint = TextPrimary, size = 18.dp)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item(key = "alb_hero") {
            Column(
                modifier = Modifier.fillMaxWidth().statusBarsPadding()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { isAlbDragging = true },
                            onDragEnd = { isAlbDragging = false; if (dragY > 56.dp.toPx()) onBack() else dragY = 0f },
                            onDragCancel = { isAlbDragging = false; dragY = 0f },
                            onVerticalDrag = { _, delta -> dragY = (dragY + delta).coerceAtLeast(0f) }
                        )
                    }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(52.dp))
                AlbumArtBox(uri = album.artUri, size = 196.dp, radius = AppRadius.thumbLg)
                Spacer(Modifier.height(14.dp))
                BalancedTitle(
                    album.name,
                    style = LocalTextStyle.current.merge(TextStyle(fontSize = AppType.Headline, fontWeight = FontWeight.Bold)),
                    color = TextPrimary,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(tr(R.string.songs_2, album.artist, album.songs.size), color = TextMuted, fontSize = AppType.Body)
                Spacer(Modifier.height(16.dp))
                // Satu baris: "Tracks • Track order ▾" (kiri) dan Shuffle bulat + Play pill (kanan)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).bounceClick { showSortSheet = true },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(tr(R.string.tracks_2), color = TextPrimary, fontSize = AppType.Title, fontWeight = FontWeight.SemiBold)
                        Text("•", color = TextMuted, fontSize = AppType.Body)
                        Text(
                            if (customOrder) tr(R.string.track_order) else sortOption.label,
                            color = TextMuted, fontSize = AppType.Body, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        ChevronDownIcon(tint = TextMuted, size = 12.dp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier.size(48.dp).bounceClick { onShuffleAll(sortedSongs) },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier.size(42.dp).clip(CircleShape)
                                    .background(if (ExpressiveEnabled) SecondaryContainer else GlassFill)
                                    .border(GlassBorderWidth, glassBorderBrush(), CircleShape),
                                contentAlignment = Alignment.Center
                            ) { ShuffleIcon(tint = TextPrimary, size = 18.dp) }
                        }
                        Box(
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).bounceClick { onPlayAll(sortedSongs) },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.height(42.dp).clip(RoundedCornerShape(AppRadius.pill))
                                    .background(AccentMint).padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlayFillIcon(tint = OnAccent, size = 14.dp)
                                Spacer(Modifier.width(6.dp))
                                Text(tr(R.string.play), color = OnAccent, fontWeight = FontWeight.SemiBold, fontSize = AppType.BodyLarge)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
        items(sortedSongs.size, key = { "albs_${sortedSongs[it].id}" }) { idx ->
            val s = sortedSongs[idx]
            val isActive = s.id == currentSongId
            val checked = selectedIds.contains(s.id)
            Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                if (isSelecting) {
                    val rowBg by animateColorAsState(
                        targetValue = if (checked) TextPrimary.copy(alpha = 0.08f) else if (isActive && ExpressiveEnabled) PrimaryContainer else Color.Transparent,
                        animationSpec = tween(160),
                        label = "AlbSelRowBg"
                    )
                    val rowBorder by animateColorAsState(
                        targetValue = if (checked) TextPrimary.copy(alpha = 0.22f) else Color.Transparent,
                        animationSpec = tween(160),
                        label = "AlbSelRowBorder"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(AppRadius.control))
                            .background(rowBg)
                            .border(1.dp, rowBorder, RoundedCornerShape(AppRadius.control))
                            .clickable {
                                selectedIds = if (checked) selectedIds - s.id else selectedIds + s.id
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CheckCircleIcon(checked = checked, size = 22.dp)
                        TrackNumberSlot(number = idx + 1, isActive = isActive, isPlaying = isPlaying)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                s.title,
                                color = if (isActive && ExpressiveEnabled) AccentMint else if (checked || isActive) TextPrimary else TextPrimary.copy(alpha = 0.9f),
                                fontSize = AppType.BodyLarge,
                                fontWeight = if (checked || isActive) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(s.artist, color = if (isActive && ExpressiveEnabled) TextPrimary else TextMuted, fontSize = AppType.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(formatTime(s.durationMs), color = TextMuted, fontSize = AppType.Label)
                    }
                } else {
                    SwipeableSongRow(
                        song = s,
                        isActive = isActive,
                        isPlaying = isPlaying,
                        onClick = { onSongClick(sortedSongs, idx) },
                        onLongClick = {
                            albHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedIds = setOf(s.id)
                        },
                        onSwipeRightPlayNext = { onPlayNext(s) },
                        onSwipeLeftAddQueue = { onAddToQueue(s) },
                        onMoreClick = { onSongMoreClick(s) },
                        leadingContent = { TrackNumberSlot(number = idx + 1, isActive = isActive, isPlaying = isPlaying) },
                        trailingContent = {
                            Text(formatTime(s.durationMs), color = TextMuted, fontSize = AppType.Label)
                        }
                    )
                }
            }
        }
    }
    StatusBarTopScrim(modifier = Modifier.align(Alignment.TopCenter))
    AnimatedVisibility(
        visible = isSelecting,
        enter = FadeInTween + slideInVertically { -it / 2 },
        exit = FadeOutTween + slideOutVertically { -it / 2 },
        modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding()
    ) {
        MultiSelectTopBar(
            selectedCount = selectedIds.size,
            allSelected = sortedSongs.isNotEmpty() && selectedIds.size == sortedSongs.size,
            onClear = { selectedIds = emptySet() },
            onToggleSelectAll = {
                selectedIds = if (selectedIds.size == sortedSongs.size) emptySet() else sortedSongs.map { it.id }.toSet()
            },
            onPlaySelected = {
                if (selectedSongs.isNotEmpty()) {
                    onPlayAll(selectedSongs)
                    selectedIds = emptySet()
                }
            },
            onOpenMore = { showMultiSelectSheet = true }
        )
    }
    }

    if (showMultiSelectSheet && selectedSongs.isNotEmpty()) {
        MultiSelectActionSheet(
            selectedSongs = selectedSongs,
            onDismiss = { showMultiSelectSheet = false },
            onPlayNextMultiple = onPlayNextMultiple,
            onAddMultipleToQueue = onAddMultipleToQueue,
            onAddMultipleToPlaylist = onAddMultipleToPlaylist,
            onShareMultiple = onShareMultiple,
            onDeleteMultiple = onDeleteMultiple,
            onDone = { selectedIds = emptySet() }
        )
    }

    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.Transparent,
            scrimColor = SheetScrim,
            shape = FloatingSheetShape,
            dragHandle = null,
            tonalElevation = 0.dp
        ) {
            GlassFloatingSheet {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr(R.string.sort_album_tracks), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold)
                    SortOptionRow(tr(R.string.track_order), customOrder) { customOrder = true }
                    PlaylistSortOption.values().forEach { opt ->
                        SortOptionRow(opt.label, !customOrder && sortOption == opt) { customOrder = false; sortOption = opt }
                    }
                    Spacer(Modifier.height(6.dp)); AscDescToggle(sortAsc) { customOrder = false; sortAsc = it }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongShelfLimited(
    title: String,
    currentSongId: Long?,
    songs: List<Song>,
    totalCount: Int,
    onSongClick: (Int) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onArtistClick: (String) -> Unit,
    onViewAll: () -> Unit
) {
    val shelfHaptic = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                title, color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).padding(end = 12.dp)
            )
            Row(
                modifier = Modifier.defaultMinSize(minHeight = 44.dp).bounceClick(onViewAll),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(tr(R.string.see_all_link), color = TextMuted, fontSize = AppType.Body, fontWeight = FontWeight.Medium)
                ChevronRightIcon(tint = TextMuted, size = 14.dp)
            }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(songs.size, key = { "${title}_${songs[it].id}" }) { idx ->
                val song = songs[idx]
                val isActive = song.id == currentSongId
                val cardInteraction = remember { MutableInteractionSource() }
                val cardPressed by cardInteraction.collectIsPressedAsState()
                val cardScale by animateFloatAsState(
                    targetValue = if (cardPressed) 0.95f else 1f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                    label = "ShelfCardScale"
                )
                Column(modifier = Modifier.width(132.dp)) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer { scaleX = cardScale; scaleY = cardScale }
                            .clip(RoundedCornerShape(AppRadius.control))
                            .border(if (isActive) 1.5.dp else 0.dp, if (isActive) AccentMint else Color.Transparent, RoundedCornerShape(AppRadius.control))
                            .combinedClickable(
                                interactionSource = cardInteraction,
                                indication = null,
                                onClick = { onSongClick(idx) },
                                onLongClick = { shelfHaptic.performHapticFeedback(HapticFeedbackType.LongPress); onSongLongClick(song) }
                            )
                    ) {
                        AlbumArtBox(uri = song.albumArtUri, size = 132.dp, radius = AppRadius.thumbMd, seedText = song.title)
                        if (isActive) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(AccentMint)
                                    .border(1.5.dp, Color.Black.copy(alpha = 0.45f), CircleShape)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(song.title, color = if (isActive) AccentMint else TextPrimary, fontSize = AppType.Body, fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.noRippleClickable { onSongClick(idx) })
                    Text(song.artist, color = TextMuted, fontSize = AppType.Body, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.noRippleClickable { onArtistClick(song.artist) })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullSongListSheet(
    title: String,
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean = false,
    onDismiss: () -> Unit,
    onPlayAll: (List<Song>) -> Unit,
    onShuffleAll: (List<Song>) -> Unit,
    onPlayNext: (Song) -> Unit,
    onPlayNextMultiple: (List<Song>) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddMultipleToQueue: (List<Song>) -> Unit,
    onAddMultipleToPlaylist: (List<Song>) -> Unit,
    onShareMultiple: (List<Song>) -> Unit,
    onDeleteMultiple: (List<Song>) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onSongClick: (Int) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        scrimColor = SheetScrim,
        shape = FloatingSheetShape,
        dragHandle = null,
        tonalElevation = 0.dp
    ) {
        GlassFloatingSheet {
            var sortOption by remember { mutableStateOf<PlaylistSortOption?>(null) }
            var sortAsc by remember { mutableStateOf(true) }
            var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
            var showMultiSelectSheet by remember { mutableStateOf(false) }
            val isSelecting = selectedIds.isNotEmpty()

            val displayed = remember(songs, sortOption, sortAsc) {
                val opt = sortOption ?: return@remember songs
                val base = when (opt) {
                    PlaylistSortOption.NAME -> songs.sortedBy { it.title.lowercase() }
                    PlaylistSortOption.DATE -> songs.sortedBy { it.dateAdded }
                    PlaylistSortOption.DURATION -> songs.sortedBy { it.durationMs }
                }
                if (sortAsc) base else base.reversed()
            }
            val selectedSongs = remember(displayed, selectedIds) {
                displayed.filter { selectedIds.contains(it.id) }
            }

            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                if (isSelecting) {
                    MultiSelectTopBar(
                        selectedCount = selectedIds.size,
                        allSelected = displayed.isNotEmpty() && selectedIds.size == displayed.size,
                        onClear = { selectedIds = emptySet() },
                        onToggleSelectAll = {
                            selectedIds = if (selectedIds.size == displayed.size) emptySet() else displayed.map { it.id }.toSet()
                        },
                        onPlaySelected = {
                            if (selectedSongs.isNotEmpty()) {
                                onPlayAll(selectedSongs)
                                selectedIds = emptySet()
                            }
                        },
                        onOpenMore = { showMultiSelectSheet = true }
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp).padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("$title (${songs.size})", color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Row(
                            modifier = Modifier.bounceClick {
                                when {
                                    sortOption == null -> { sortOption = PlaylistSortOption.NAME; sortAsc = true }
                                    sortAsc -> sortAsc = false
                                    else -> { sortOption = null; sortAsc = true }
                                }
                            }.defaultMinSize(minHeight = 44.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (sortOption == null) SortIcon(tint = TextPrimary, size = 13.dp) else ArrowIcon(tint = TextPrimary, size = 11.dp, up = sortAsc)
                            Text(sortOption?.label ?: tr(R.string.label_default), color = TextPrimary, fontSize = AppType.Label)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                .bounceClick { if (displayed.isNotEmpty()) onPlayAll(displayed) },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(42.dp)
                                    .clip(RoundedCornerShape(AppRadius.pill))
                                    .background(AccentMint),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                PlayFillIcon(tint = OnAccent, size = 14.dp)
                                Spacer(Modifier.width(7.dp))
                                Text(tr(R.string.play), color = OnAccent, fontWeight = FontWeight.SemiBold, fontSize = AppType.Body)
                            }
                        }
                        Box(
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                .bounceClick { if (displayed.isNotEmpty()) onShuffleAll(displayed) },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(42.dp)
                                    .clip(RoundedCornerShape(AppRadius.pill))
                                    .background(GlassFill)
                                    .border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(AppRadius.pill)),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                ShuffleIcon(tint = TextPrimary, size = 15.dp)
                                Spacer(Modifier.width(7.dp))
                                Text(tr(R.string.shuffle), color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = AppType.Body)
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.heightIn(max = 520.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(displayed.size, key = { "sh_${displayed[it].id}" }) { idx ->
                        val s = displayed[idx]
                        val origIdx = songs.indexOfFirst { it.id == s.id }.coerceAtLeast(0)
                        val isSelected = selectedIds.contains(s.id)
                        if (isSelecting) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(AppRadius.control))
                                    .background(if (isSelected) TextPrimary.copy(alpha = 0.08f) else Color.Transparent)
                                    .clickable {
                                        selectedIds = if (isSelected) selectedIds - s.id else selectedIds + s.id
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CheckCircleIcon(checked = isSelected, size = 22.dp)
                                AlbumArtBox(uri = s.albumArtUri, size = 44.dp, radius = AppRadius.thumbSm, seedText = s.title)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.title, color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(s.artist, color = TextMuted, fontSize = AppType.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        } else {
                            SwipeableSongRow(
                                song = s,
                                isActive = currentSongId == s.id,
                                isPlaying = isPlaying,
                                onClick = { onSongClick(origIdx) },
                                onLongClick = { selectedIds = setOf(s.id) },
                                onSwipeRightPlayNext = { onPlayNext(s) },
                                onSwipeLeftAddQueue = { onAddToQueue(s) },
                                onMoreClick = { onSongMoreClick(s) }
                            )
                        }
                    }
                }
            }

            if (showMultiSelectSheet && selectedSongs.isNotEmpty()) {
                MultiSelectActionSheet(
                    selectedSongs = selectedSongs,
                    onDismiss = { showMultiSelectSheet = false },
                    onPlayNextMultiple = onPlayNextMultiple,
                    onAddMultipleToQueue = onAddMultipleToQueue,
                    onAddMultipleToPlaylist = onAddMultipleToPlaylist,
                    onShareMultiple = onShareMultiple,
                    onDeleteMultiple = onDeleteMultiple,
                    onDone = { selectedIds = emptySet() }
                )
            }
        }
    }
}

@Composable
private fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    songs: List<Song>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    currentSongId: Long?,
    isPlaying: Boolean = false,
    bottomPadding: Dp,
    onSongClick: (List<Song>, Int) -> Unit,
    onPlaySelected: (List<Song>) -> Unit,
    onPlayNext: (Song) -> Unit,
    onPlayNextMultiple: (List<Song>) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddMultipleToQueue: (List<Song>) -> Unit,
    onAddMultipleToPlaylist: (List<Song>) -> Unit,
    onShareMultiple: (List<Song>) -> Unit,
    onDeleteMultiple: (List<Song>) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    onArtistClick: (ArtistGroup) -> Unit,
    onArtistNameClick: (String) -> Unit
) {
    var input by rememberSaveable { mutableStateOf(query) }
    val debouncedQuery by produceState(initialValue = query, key1 = input) {
        delay(150)
        value = input
    }
    LaunchedEffect(debouncedQuery) { onQueryChange(debouncedQuery) }
    val trimmed = debouncedQuery.trim()
    var showAllSongs by remember(trimmed) { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val matchedArtists = remember(trimmed, artists) {
        if (trimmed.isEmpty()) emptyList()
        else artists.filter { it.name.contains(trimmed, true) }.sortedBy { it.name.lowercase() }
    }
    val matchedAlbums = remember(trimmed, albums) {
        if (trimmed.isEmpty()) emptyList()
        else albums.filter { it.name.contains(trimmed, true) || it.artist.contains(trimmed, true) }.sortedBy { it.name.lowercase() }
    }
    val matchedSongs = remember(trimmed, songs) {
        if (trimmed.isEmpty()) emptyList()
        else songs.filter { it.title.contains(trimmed, true) || it.artist.contains(trimmed, true) || it.album.contains(trimmed, true) }
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        Text(tr(R.string.search), color = TextPrimary, fontSize = AppType.Hero, fontWeight = m3eHeaderWeight(), letterSpacing = m3eHeaderTracking(), modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            singleLine = true,
            leadingIcon = { SearchFillIcon(tint = TextMuted, size = 18.dp) },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrect = false,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            placeholder = { Text(tr(R.string.type_song_artist_or_album), color = TextMuted, fontSize = AppType.BodyLarge) },
            trailingIcon = {
                if (input.isNotEmpty()) {
                    Box(
                        modifier = Modifier.size(34.dp).bounceClick { input = "" }.clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) { CloseIcon(tint = TextMuted, size = 14.dp) }
                }
            },
            shape = activeControlShape(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = if (NeuEnabled) Color.Transparent else if (ExpressiveEnabled) SurfaceElevated else GlassFill,
                unfocusedContainerColor = if (NeuEnabled) Color.Transparent else GlassFill,
                focusedBorderColor = AccentMint,
                unfocusedBorderColor = if (NeuEnabled) Color.Transparent else GlassBorder,
                focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .let { if (NeuEnabled) it.neumorphicSurface(NeuSurfaceType.PRESSED, cornerRadius = AppRadius.control, offset = 4.dp) else it }
        )
        Spacer(Modifier.height(16.dp))

        if (trimmed.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding), contentAlignment = Alignment.Center) {
                Text(tr(R.string.start_typing_to_search_songs_albums), color = TextMuted, fontSize = AppType.BodyLarge)
            }
        } else if (matchedSongs.isEmpty() && matchedAlbums.isEmpty() && matchedArtists.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding), contentAlignment = Alignment.Center) {
                Text(tr(R.string.no_results_for, trimmed), color = TextMuted, fontSize = AppType.BodyLarge)
            }
        } else {
            val visibleSongs = if (showAllSongs) matchedSongs else matchedSongs.take(8)
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (matchedArtists.isNotEmpty()) item(key = "sa") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(tr(R.string.artists_2), color = TextPrimary, fontSize = AppType.Title, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(matchedArtists, key = { "sa_${it.name}" }) { art ->
                                Column(modifier = Modifier.width(88.dp).bounceClick { focusManager.clearFocus(); onArtistClick(art) }, horizontalAlignment = Alignment.CenterHorizontally) {
                                    AlbumArtBox(uri = art.artUri, size = 78.dp, radius = 39.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(art.name, color = TextPrimary, fontSize = AppType.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                if (matchedAlbums.isNotEmpty()) item(key = "sal") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(tr(R.string.albums_2), color = TextPrimary, fontSize = AppType.Title, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(matchedAlbums, key = { "sal_${it.name}_${it.artist}" }) { alb ->
                                Column(modifier = Modifier.width(108.dp).bounceClick { focusManager.clearFocus(); onAlbumClick(alb) }) {
                                    AlbumArtBox(uri = alb.artUri, size = 108.dp, radius = AppRadius.thumbMd)
                                    Spacer(Modifier.height(6.dp))
                                    Text(alb.name, color = TextPrimary, fontSize = AppType.Body, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(alb.artist, color = TextMuted, fontSize = AppType.Label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                if (matchedSongs.isNotEmpty()) {
                    item(key = "ss_hdr") { Text(tr(R.string.songs_5, matchedSongs.size), color = TextPrimary, fontSize = AppType.Title, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp)) }
                    items(visibleSongs.size, key = { "ss_${visibleSongs[it].id}" }) { idx ->
                        val song = visibleSongs[idx]
                        val active = song.id == currentSongId
                        Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                            SwipeableSongRow(
                                song = song,
                                isActive = active,
                                isPlaying = isPlaying,
                                onClick = { focusManager.clearFocus(); onSongClick(matchedSongs, idx) },
                                onLongClick = { focusManager.clearFocus(); onSongMoreClick(song) },
                                onSwipeRightPlayNext = { onPlayNext(song) },
                                onSwipeLeftAddQueue = { onAddToQueue(song) },
                                onMoreClick = { onSongMoreClick(song) },
                                trailingContent = {
                                    Text(formatTime(song.durationMs), color = TextMuted, fontSize = AppType.Label)
                                }
                            )
                        }
                    }
                    if (!showAllSongs && matchedSongs.size > 8) {
                        item(key = "ss_more") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(44.dp)
                                    
                                    .clip(RoundedCornerShape(AppRadius.control)).bounceClick { showAllSongs = true }
                                    .background(GlassFill).border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(AppRadius.control)),
                                contentAlignment = Alignment.Center
                            ) { Text(tr(R.string.show_more, matchedSongs.size - 8), color = TextPrimary, fontSize = AppType.Body, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MiniPlayerBar(
    song: Song,
    controller: MediaController?,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    var progress by remember(song.id) { mutableFloatStateOf(0f) }
    DisposableEffect(controller, song.id) {
        val ctrl = controller
        val listener = object : Player.Listener {
            override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                val dur = ctrl?.duration?.takeIf { it > 0L } ?: song.durationMs
                val pos = newPosition.positionMs.coerceAtLeast(0L)
                progress = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
            }
        }
        ctrl?.addListener(listener)
        onDispose { ctrl?.removeListener(listener) }
    }
    LaunchedEffect(controller, isPlaying, song.id) {
        while (controller != null) {
            val dur = controller.duration.takeIf { it > 0L } ?: song.durationMs
            val pos = controller.currentPosition.coerceAtLeast(0L)
            progress = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
            if (!isPlaying) break
            delay(350)
        }
    }
    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "MiniRingProgress"
    )

    val miniHaptic = LocalHapticFeedback.current
    var miniDragX by remember { mutableFloatStateOf(0f) }
    val miniAnimX by animateFloatAsState(miniDragX, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow), label = "MiniSwipe")
    val miniSwipeAlpha = 1f - (abs(miniAnimX) / 360f).coerceIn(0f, 0.25f)
    val miniSwipeScale = 1f - (abs(miniAnimX) / 1400f).coerceIn(0f, 0.03f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Swiss, Cassette, Zine, Terminal, Blueprint: progres selebar dock di tepi atas, warna aksen tema
            .drawWithContent {
                drawContent()
                if (SwissEnabled || CassetteEnabled || ZineEnabled || sharpCorners) {
                    val bleed = 14.dp.toPx()
                    val h = 3.dp.toPx()
                    val top = -2.dp.toPx()
                    val fullW = size.width + bleed * 2
                    drawRect(AccentMint.copy(alpha = 0.22f), Offset(-bleed, top), Size(fullW, h))
                    drawRect(AccentMint, Offset(-bleed, top), Size(fullW * smoothProgress.coerceIn(0f, 1f), h))
                }
            }
            .graphicsLayer {
                translationX = miniAnimX
                alpha = miniSwipeAlpha
                scaleX = miniSwipeScale
                scaleY = miniSwipeScale
            }
            .height(if (navAttached()) 64.dp else 68.dp)
            .pointerInput(song.id) {
                val hThreshold = 34.dp.toPx()
                val hMax = 46.dp.toPx()
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (miniDragX < -hThreshold) {
                            miniHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNext()
                        } else if (miniDragX > hThreshold) {
                            miniHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPrev()
                        }
                        miniDragX = 0f
                    },
                    onDragCancel = { miniDragX = 0f },
                    onHorizontalDrag = { _, delta -> miniDragX = (miniDragX + delta).coerceIn(-hMax, hMax) }
                )
            }
            .pointerInput(song.id) {
                val vThreshold = 24.dp.toPx()
                var miniDragY = 0f
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (miniDragY < -vThreshold) onClick()
                        miniDragY = 0f
                    },
                    onDragCancel = { miniDragY = 0f },
                    onVerticalDrag = { _, delta -> miniDragY += delta }
                )
            }
            .bounceClick(onClick)
            .padding(start = 12.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val miniVinylTransition = rememberInfiniteTransition(label = "MiniVinylSpin")
        val miniVinylAngle by miniVinylTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "MiniVinylAngle"
        )
        val miniInset = with(LocalDensity.current) { 4.dp.toPx() }
        Box(
            modifier = Modifier.size(48.dp).onGloballyPositioned { npMorph.miniBounds = it.boundsInRoot().deflate(miniInset) },
            contentAlignment = Alignment.Center
        ) {
            if (SwissEnabled || CassetteEnabled || ZineEnabled || sharpCorners) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(if (CassetteEnabled) 4.dp else 0.dp))
                        .border(1.dp, GlassBorder, RoundedCornerShape(if (CassetteEnabled) 4.dp else 0.dp))
                        .background(SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = song.albumArtUri,
                        transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(90)) },
                        label = "MiniArtSwiss"
                    ) { artUri ->
                        if (artUri != null) AsyncImage(model = rememberArtworkRequest(artUri, targetSize = 48.dp), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            DiscIcon(tint = TextMuted.copy(alpha = 0.65f), size = 16.dp)
                        }
                    }
                }
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 2.dp.toPx()
                    drawArc(TextMuted.copy(alpha = 0.28f), 0f, 360f, false, style = Stroke(width = stroke))
                    drawArc(AccentMint, -90f, smoothProgress * 360f, false, style = Stroke(width = stroke, cap = StrokeCap.Round))
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .graphicsLayer { rotationZ = if (VinylEnabled && isPlaying) miniVinylAngle else 0f }
                        .clip(CircleShape)
                        .background(SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = song.albumArtUri,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220))) togetherWith
                                fadeOut(tween(160))
                        },
                        label = "MiniArtCrossfade"
                    ) { artUri ->
                        if (artUri != null) AsyncImage(model = rememberArtworkRequest(artUri, targetSize = 40.dp), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            DiscIcon(tint = TextMuted.copy(alpha = 0.55f), size = 16.dp)
                        }
                    }
                }
            }
        }
        AnimatedContent(
            targetState = song,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            modifier = Modifier.weight(1f),
            label = "MiniTrackText"
        ) { current ->
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    current.title,
                    color = TextPrimary,
                    fontSize = AppType.BodyLarge,
                    fontWeight = if (SwissEnabled) FontWeight.Black else FontWeight.SemiBold,
                    letterSpacing = if (SwissEnabled) (-0.2).sp else 0.sp,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee()
                )
                Text(
                    current.artist,
                    color = TextMuted,
                    fontSize = AppType.Body,
                    letterSpacing = 0.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            val miniM3eRadius by animateDpAsState(
                targetValue = if (isPlaying) 13.dp else 21.dp,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "MiniM3eBtnRadius"
            )
            val miniPlayShape = if (ExpressiveEnabled) RoundedCornerShape(miniM3eRadius) else activeButtonShape()
            val miniPlayBg = if (ExpressiveEnabled || BraunEnabled || ZineEnabled) AccentMint else SurfaceElevated
            val miniPlayTint = if (ExpressiveEnabled || BraunEnabled || ZineEnabled) OnAccent else TextPrimary
            Box(modifier = Modifier.size(42.dp).clip(miniPlayShape).background(miniPlayBg).let { if (ZineEnabled || SwissEnabled || VinylEnabled || CassetteEnabled) it.border(GlassBorderWidth, if (CassetteEnabled && isPlaying) AccentMint else GlassBorder, miniPlayShape) else it }.bounceClick(onPlayPause), contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = {
                        (scaleIn(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(140))) togetherWith
                            (scaleOut(tween(110)) + fadeOut(tween(110)))
                    },
                    label = "MiniPlayPauseMorph"
                ) { playing ->
                    if (playing) PauseFillIcon(miniPlayTint, 16.dp) else PlayFillIcon(miniPlayTint, 15.dp)
                }
            }
            val miniNextShape = if (ExpressiveEnabled) RoundedCornerShape(14.dp) else activeButtonShape()
            val miniNextBg = SurfaceElevated
            val miniNextTint = TextPrimary
            Box(modifier = Modifier.size(42.dp).clip(miniNextShape).background(miniNextBg).let { if (ZineEnabled || SwissEnabled || VinylEnabled || CassetteEnabled) it.border(GlassBorderWidth, GlassBorder, miniNextShape) else it }.bounceClick(onNext), contentAlignment = Alignment.Center) {
                NextFillIcon(miniNextTint, 16.dp)
            }
        }
    }
}

@Composable
private fun BottomNavBar(activeTab: AppTab, onSelect: (AppTab) -> Unit) {
    val navTabs = remember { listOf(AppTab.HOME, AppTab.LIBRARY, AppTab.PLAYLISTS, AppTab.SEARCH) }
    val navHaptic = LocalHapticFeedback.current
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val currentTabState by rememberUpdatedState(activeTab)
    val onSelectState by rememberUpdatedState(onSelect)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (navAttached()) 52.dp else 64.dp)
            .padding(horizontal = if (navAttached()) 12.dp else 8.dp, vertical = if (navAttached()) 4.dp else 7.dp)
            .pointerInput(navTabs) {
                fun selectFromX(x: Float) {
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val clamped = (x / w).coerceIn(0f, 1f)
                    val segF = (clamped * navTabs.size - 0.5f).coerceIn(0f, (navTabs.size - 1).toFloat())
                    dragFraction = segF
                }
                fun commitDrag() {
                    val f = dragFraction
                    dragFraction = null
                    if (f != null) {
                        val targetTab = navTabs[f.roundToInt().coerceIn(0, navTabs.lastIndex)]
                        if (targetTab != currentTabState) {
                            navHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectState(targetTab)
                        }
                    }
                }
                detectHorizontalDragGestures(
                    onDragStart = { offset -> selectFromX(offset.x) },
                    onDragEnd = { commitDrag() },
                    onDragCancel = { commitDrag() },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        selectFromX(change.position.x)
                    }
                )
            }
    ) {
        val itemWidth = maxWidth / 4
        val indicatorOffset by animateDpAsState(
            targetValue = itemWidth * (dragFraction ?: activeTab.index.toFloat()),
            animationSpec = if (dragFraction != null) {
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
            } else {
                spring(
                    dampingRatio = if (ExpressiveEnabled) Spring.DampingRatioMediumBouncy else 0.78f,
                    stiffness = Spring.StiffnessMediumLow
                )
            },
            label = "BottomNavPill"
        )
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = indicatorOffset.toPx() }
                .width(itemWidth)
                .fillMaxHeight()
                .let {
                    when {
                        NeuEnabled -> it.neumorphicSurface(NeuSurfaceType.PRESSED, cornerRadius = AppRadius.dockInner, offset = 3.dp, accentBorder = true, borderWidth = 1.dp)
                        SwissEnabled -> it
                            .clip(RoundedCornerShape(0.dp))
                            .background(AccentMint)
                        ZineEnabled -> it
                            .clip(RoundedCornerShape(0.dp))
                            .background(AccentMint)
                        BraunEnabled -> it
                            .clip(RoundedCornerShape(14.dp))
                            .background(AccentMint)
                        CassetteEnabled -> it
                            .clip(RoundedCornerShape(4.dp))
                            .background(AccentMint.copy(alpha = 0.16f))
                            .border(1.dp, AccentMint, RoundedCornerShape(4.dp))
                        VinylEnabled -> it
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentMint.copy(alpha = 0.14f))
                            .border(1.dp, AccentMint.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                        TerminalEnabled -> it
                            .clip(RoundedCornerShape(0.dp))
                            .background(TextPrimary.copy(alpha = 0.14f))
                            .border(1.dp, TextPrimary, RoundedCornerShape(0.dp))
                        BlueprintEnabled -> it
                            .clip(RoundedCornerShape(0.dp))
                            .background(TextPrimary.copy(alpha = 0.14f))
                            .border(1.dp, TextPrimary, RoundedCornerShape(0.dp))
                        else -> it
                            .clip(RoundedCornerShape(AppRadius.dockInner))
                            .background(if (ExpressiveEnabled) PrimaryContainer else TextPrimary.copy(alpha = 0.08f))
                            .let { m -> if (ExpressiveEnabled) m else m.border(GlassBorderWidth, AccentMint.copy(alpha = 0.18f), RoundedCornerShape(AppRadius.dockInner)) }
                    }
                }
        )
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val textTabs = TerminalEnabled || BlueprintEnabled
            NavIconItem(activeTab == AppTab.HOME, { onSelect(AppTab.HOME) }, Modifier.weight(1f)) { c ->
                if (textTabs) NavTextLabel(tr(R.string.home), c) else HomeFillIcon(c, if (navAttached()) 24.dp else 21.dp)
            }
            NavIconItem(activeTab == AppTab.LIBRARY, { onSelect(AppTab.LIBRARY) }, Modifier.weight(1f)) { c ->
                if (textTabs) NavTextLabel(tr(R.string.lib), c) else LibraryFillIcon(c, if (navAttached()) 24.dp else 21.dp)
            }
            NavIconItem(activeTab == AppTab.PLAYLISTS, { onSelect(AppTab.PLAYLISTS) }, Modifier.weight(1f)) { c ->
                if (textTabs) NavTextLabel(tr(R.string.list), c) else PlaylistFillIcon(c, if (navAttached()) 24.dp else 21.dp)
            }
            NavIconItem(activeTab == AppTab.SEARCH, { onSelect(AppTab.SEARCH) }, Modifier.weight(1f)) { c ->
                if (textTabs) NavTextLabel(tr(R.string.find), c) else SearchFillIcon(c, if (navAttached()) 24.dp else 21.dp)
            }
        }
    }
}

@Composable
private fun NavTextLabel(label: String, color: Color) {
    Text(label, color = color, fontFamily = InterFontFamily, fontSize = AppType.Caption, fontWeight = FontWeight.Bold, maxLines = 1)
}

@Composable
private fun NavIconItem(active: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, icon: @Composable (Color) -> Unit) {
    val dotScale by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "NavDot"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (active) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "NavIconScale"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            active && (SwissEnabled || BraunEnabled || ZineEnabled) -> OnAccent
            active -> if (ExpressiveEnabled) TextPrimary else AccentMint
            else -> TextMuted
        },
        animationSpec = tween(if (SwissEnabled) 90 else 180),
        label = "NavIconTint"
    )
    Column(
        modifier = modifier.fillMaxHeight().bounceClick(onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale }) {
            icon(iconTint)
        }
        if (!SwissEnabled && !ZineEnabled) {
            Spacer(Modifier.height(4.dp))
            Box(modifier = Modifier.size(4.dp).graphicsLayer { scaleX = dotScale; scaleY = dotScale }.clip(CircleShape).background(AccentMint))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NowPlayingFullScreen(
    song: Song,
    controller: MediaController?,
    sourceName: String,
    queue: List<Song>,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    useDynamicColor: Boolean,
    lyrics: List<LyricLine>,
    sleepTimerActive: Boolean,
    onDismiss: () -> Unit,
    onSeek: (Long) -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onOpenMoreSheet: () -> Unit,
    onQueueSongClick: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onClearQueue: () -> Unit,
    onArtistClick: () -> Unit,
    onAlbumClick: () -> Unit,
    onOpenSleepTimer: () -> Unit
) {
    var positionMs by remember(song.id) { mutableLongStateOf(controller?.currentPosition?.coerceAtLeast(0L) ?: 0L) }
    var durationMs by remember(song.id) { mutableLongStateOf(controller?.duration?.takeIf { it > 0L } ?: song.durationMs) }

    DisposableEffect(controller, song.id) {
        val ctrl = controller
        val listener = object : Player.Listener {
            override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                positionMs = newPosition.positionMs.coerceAtLeast(0L)
                durationMs = ctrl?.duration?.takeIf { d -> d > 0L } ?: song.durationMs
            }
        }
        ctrl?.addListener(listener)
        onDispose { ctrl?.removeListener(listener) }
    }
    val showLyricsState = remember { mutableStateOf(false) }
    var showLyrics by showLyricsState
    val showUpNextState = remember { mutableStateOf(false) }
    var showUpNext by showUpNextState

    LaunchedEffect(controller, isPlaying, song.id, showUpNext) {
        if (controller != null) {
            positionMs = controller.currentPosition.coerceAtLeast(0L)
            durationMs = controller.duration.takeIf { d -> d > 0L } ?: song.durationMs
        }
        while (controller != null && !showUpNext) {
            positionMs = controller.currentPosition.coerceAtLeast(0L)
            durationMs = controller.duration.takeIf { d -> d > 0L } ?: song.durationMs
            if (!isPlaying) break
            delay(250)
        }
    }
    var confirmClearQueue by remember { mutableStateOf(false) }
    BackHandler(enabled = showUpNext) { showUpNext = false }
    val npDragYState = remember { mutableFloatStateOf(0f) }
    var npDragY by npDragYState
    val isNpDraggingState = remember { mutableStateOf(false) }
    var isNpDragging by isNpDraggingState
    val animatedNpDragY by animateFloatAsState(
        targetValue = npDragY,
        animationSpec = if (isNpDragging) androidx.compose.animation.core.snap() else tween(320, easing = NpOpenEasing),
        label = "NpDragY"
    )
    var upNextDragY by remember { mutableFloatStateOf(0f) }
    var isUpNextDragging by remember { mutableStateOf(false) }
    val animatedUpNextDragY by animateFloatAsState(
        targetValue = upNextDragY,
        animationSpec = if (isUpNextDragging) spring(stiffness = Spring.StiffnessHigh) else if (ExpressiveEnabled) spring(dampingRatio = 0.8f, stiffness = 380f) else spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "UpNextDragY"
    )

    LaunchedEffect(showUpNext) {
        if (!showUpNext) {
            delay(300)
            upNextDragY = 0f
        }
    }

    // Reliable drag-to-reorder state for Up Next queue (key-tracked, local reorder, single IPC commit on drop)
    val upNextDensity = LocalDensity.current
    val defaultQRowHeightPx = with(upNextDensity) { 64.dp.toPx() }
    val qRowSpacingPx = with(upNextDensity) { 2.dp.toPx() }
    val autoScrollEdgePx = with(upNextDensity) { 56.dp.toPx() }
    val upNextListState = rememberLazyListState()
    val upNextScope = rememberCoroutineScope()
    var localQueue by remember { mutableStateOf(queue) }
    var pendingQueueOrder by remember { mutableStateOf<List<Long>?>(null) }
    var dragStartIdx by remember { mutableStateOf<Int?>(null) }
    var draggingQueueIdx by remember { mutableStateOf<Int?>(null) }
    var draggingQueueKey by remember { mutableStateOf<String?>(null) }
    var queueDragOffsetY by remember { mutableFloatStateOf(0f) }
    val activeQueueIdx = remember(localQueue, song.id) { localQueue.indexOfFirst { it.id == song.id } }
    val queueKeys = remember(localQueue) {
        val seen = HashMap<Long, Int>(localQueue.size)
        localQueue.map { item ->
            val occ = seen.getOrDefault(item.id, 0)
            seen[item.id] = occ + 1
            "q_${item.id}_$occ"
        }
    }
    val localQueueState = rememberUpdatedState(localQueue)
    val queueKeysState = rememberUpdatedState(queueKeys)
    val queueRefState = rememberUpdatedState(queue)
    LaunchedEffect(showUpNext) {
        if (showUpNext) {
            localQueue = queue
            if (activeQueueIdx >= 0) {
                upNextListState.scrollToItem((activeQueueIdx - 2).coerceAtLeast(0))
            }
        } else {
            dragStartIdx = null
            draggingQueueIdx = null
            draggingQueueKey = null
            queueDragOffsetY = 0f
        }
    }
    // Sync list from player only when no drag is running and no move is waiting for confirmation
    LaunchedEffect(queue, draggingQueueKey) {
        if (draggingQueueKey != null) return@LaunchedEffect
        val pending = pendingQueueOrder
        if (pending == null) {
            localQueue = queue
        } else if (queue.map { it.id } == pending) {
            localQueue = queue
            pendingQueueOrder = null
        }
    }
    // Fallback: if the player never confirms the move, show the player's order again
    LaunchedEffect(pendingQueueOrder) {
        if (pendingQueueOrder != null) {
            delay(1500)
            localQueue = queueRefState.value
            pendingQueueOrder = null
        }
    }
    val onMoveQueueState = rememberUpdatedState(onMoveQueueItem)
    val qHaptic = LocalHapticFeedback.current

    val synced = remember(lyrics) { lyrics.any { it.timeMs > 0L } }
    val activeLyricIndex = remember(positionMs, lyrics) {
        if (!synced) 0 else lyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    }
    val npDragProgress = (animatedNpDragY / 420f).coerceIn(0f, 1f)
    val npTopRadius = (24f * npDragProgress).dp
    val npShape = RoundedCornerShape(topStart = npTopRadius, topEnd = npTopRadius)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = animatedNpDragY
                shadowElevation = if (animatedNpDragY > 1f) 24.dp.toPx() * npDragProgress else 0f
                shape = npShape
                clip = animatedNpDragY > 1f
            }
            .background(BgMatte, npShape)
    ) {
        SideEffect {
            if (SwissEnabled || ZineEnabled || BraunEnabled || CassetteEnabled || VinylEnabled || ExpressiveEnabled || TerminalEnabled || BlueprintEnabled) npMorph.coverBounds = null
        }
        if (SwissEnabled) {
            SwissNowPlaying(
                song = song,
                queue = queue,
                isPlaying = isPlaying,
                isFavorite = isFavorite,
                isShuffle = isShuffle,
                repeatMode = repeatMode,
                lyrics = lyrics,
                positionMs = positionMs,
                durationMs = durationMs,
                synced = synced,
                activeLyricIndex = activeLyricIndex,
                qHaptic = qHaptic,
                onSeek = onSeek,
                onQueueSongClick = onQueueSongClick,
                onDismiss = onDismiss,
                onPlayPause = onPlayPause,
                onPrev = onPrev,
                onNext = onNext,
                onToggleFavorite = onToggleFavorite,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat,
                onOpenMoreSheet = onOpenMoreSheet,
                onArtistClick = onArtistClick,
                showLyricsState = showLyricsState,
                showUpNextState = showUpNextState,
                npDragYState = npDragYState,
                isNpDraggingState = isNpDraggingState
            )
        } else if (ZineEnabled) {
            ZineNowPlaying(
                song, sourceName, lyrics, isPlaying, isFavorite, isShuffle, repeatMode,
                positionMs, durationMs, synced, activeLyricIndex,
                showLyricsState, showUpNextState, npDragYState, isNpDraggingState,
                onDismiss, onSeek, onPlayPause, onPrev, onNext, onToggleFavorite,
                onToggleShuffle, onToggleRepeat, onOpenMoreSheet, onArtistClick
            )
        } else if (BraunEnabled) {
            BraunNowPlaying(
                song, sourceName, lyrics, isPlaying, isFavorite, isShuffle, repeatMode,
                positionMs, durationMs, synced, activeLyricIndex,
                showLyricsState, showUpNextState, npDragYState, isNpDraggingState,
                onDismiss, onSeek, onPlayPause, onPrev, onNext, onToggleFavorite,
                onToggleShuffle, onToggleRepeat, onOpenMoreSheet, onArtistClick
            )
        } else if (CassetteEnabled) {
            CassetteNowPlaying(
                song = song, queue = queue, lyrics = lyrics, isPlaying = isPlaying,
                isFavorite = isFavorite, isShuffle = isShuffle, repeatMode = repeatMode,
                positionMs = positionMs, durationMs = durationMs, synced = synced,
                activeLyricIndex = activeLyricIndex, qHaptic = qHaptic,
                showLyricsState = showLyricsState, showUpNextState = showUpNextState,
                npDragYState = npDragYState, isNpDraggingState = isNpDraggingState,
                onDismiss = onDismiss, onSeek = onSeek, onPlayPause = onPlayPause,
                onPrev = onPrev, onNext = onNext, onToggleFavorite = onToggleFavorite,
                onToggleShuffle = onToggleShuffle, onToggleRepeat = onToggleRepeat,
                onOpenMoreSheet = onOpenMoreSheet, onArtistClick = onArtistClick
            )
        } else if (VinylEnabled) {
            VinylNowPlaying(
                song = song,
                queue = queue,
                isPlaying = isPlaying,
                isFavorite = isFavorite,
                isShuffle = isShuffle,
                repeatMode = repeatMode,
                lyrics = lyrics,
                positionMs = positionMs,
                durationMs = durationMs,
                synced = synced,
                activeLyricIndex = activeLyricIndex,
                qHaptic = qHaptic,
                onSeek = onSeek,
                onQueueSongClick = onQueueSongClick,
                onDismiss = onDismiss,
                onPlayPause = onPlayPause,
                onPrev = onPrev,
                onNext = onNext,
                onToggleFavorite = onToggleFavorite,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat,
                onOpenMoreSheet = onOpenMoreSheet,
                onArtistClick = onArtistClick,
                onAlbumClick = onAlbumClick,
                showLyricsState = showLyricsState,
                showUpNextState = showUpNextState,
                npDragYState = npDragYState,
                isNpDraggingState = isNpDraggingState
            )
        } else if (ExpressiveEnabled) {
            ExpressiveNowPlaying(
                song = song,
                sourceName = sourceName,
                queue = queue,
                isPlaying = isPlaying,
                isFavorite = isFavorite,
                isShuffle = isShuffle,
                repeatMode = repeatMode,
                lyrics = lyrics,
                sleepTimerActive = sleepTimerActive,
                positionMs = positionMs,
                durationMs = durationMs,
                synced = synced,
                activeLyricIndex = activeLyricIndex,
                qHaptic = qHaptic,
                onSeek = onSeek,
                onDismiss = onDismiss,
                onPlayPause = onPlayPause,
                onPrev = onPrev,
                onNext = onNext,
                onToggleFavorite = onToggleFavorite,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat,
                onAddToPlaylistClick = onAddToPlaylistClick,
                onOpenMoreSheet = onOpenMoreSheet,
                onArtistClick = onArtistClick,
                onOpenSleepTimer = onOpenSleepTimer,
                showLyricsState = showLyricsState,
                showUpNextState = showUpNextState,
                npDragYState = npDragYState,
                isNpDraggingState = isNpDraggingState
            )
        } else if (TerminalEnabled) {
            TerminalNowPlaying(
                song = song,
                sourceName = sourceName,
                isPlaying = isPlaying,
                isFavorite = isFavorite,
                isShuffle = isShuffle,
                repeatMode = repeatMode,
                lyrics = lyrics,
                sleepTimerActive = sleepTimerActive,
                positionMs = positionMs,
                durationMs = durationMs,
                synced = synced,
                activeLyricIndex = activeLyricIndex,
                qHaptic = qHaptic,
                onSeek = onSeek,
                onDismiss = onDismiss,
                onPlayPause = onPlayPause,
                onPrev = onPrev,
                onNext = onNext,
                onToggleFavorite = onToggleFavorite,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat,
                onAddToPlaylistClick = onAddToPlaylistClick,
                onOpenMoreSheet = onOpenMoreSheet,
                onArtistClick = onArtistClick,
                onAlbumClick = onAlbumClick,
                onOpenSleepTimer = onOpenSleepTimer,
                showLyricsState = showLyricsState,
                showUpNextState = showUpNextState,
                npDragYState = npDragYState,
                isNpDraggingState = isNpDraggingState
            )
        } else if (BlueprintEnabled) {
            BlueprintNowPlaying(
                song = song,
                sourceName = sourceName,
                isPlaying = isPlaying,
                isFavorite = isFavorite,
                isShuffle = isShuffle,
                repeatMode = repeatMode,
                lyrics = lyrics,
                sleepTimerActive = sleepTimerActive,
                positionMs = positionMs,
                durationMs = durationMs,
                synced = synced,
                activeLyricIndex = activeLyricIndex,
                qHaptic = qHaptic,
                onSeek = onSeek,
                onDismiss = onDismiss,
                onPlayPause = onPlayPause,
                onPrev = onPrev,
                onNext = onNext,
                onToggleFavorite = onToggleFavorite,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat,
                onAddToPlaylistClick = onAddToPlaylistClick,
                onOpenMoreSheet = onOpenMoreSheet,
                onArtistClick = onArtistClick,
                onAlbumClick = onAlbumClick,
                onOpenSleepTimer = onOpenSleepTimer,
                showLyricsState = showLyricsState,
                showUpNextState = showUpNextState,
                npDragYState = npDragYState,
                isNpDraggingState = isNpDraggingState
            )
        } else {
            if (!NeuEnabled && NP_PALETTE_BACKGROUND_ENABLED) {
                NowPlayingPaletteBackground(
                    songId = song.id,
                    artworkUri = song.albumArtUri?.toString(),
                    baseColor = BgMatte,
                    light = BgMatte.luminance() > 0.5f
                )
            }
            DefaultNowPlaying(
                song = song,
                sourceName = sourceName,
                isPlaying = isPlaying,
                isFavorite = isFavorite,
                isShuffle = isShuffle,
                repeatMode = repeatMode,
                lyrics = lyrics,
                sleepTimerActive = sleepTimerActive,
                positionMs = positionMs,
                durationMs = durationMs,
                synced = synced,
                activeLyricIndex = activeLyricIndex,
                qHaptic = qHaptic,
                onSeek = onSeek,
                onDismiss = onDismiss,
                onPlayPause = onPlayPause,
                onPrev = onPrev,
                onNext = onNext,
                onToggleFavorite = onToggleFavorite,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat,
                onAddToPlaylistClick = onAddToPlaylistClick,
                onOpenMoreSheet = onOpenMoreSheet,
                onArtistClick = onArtistClick,
                onAlbumClick = onAlbumClick,
                onOpenSleepTimer = onOpenSleepTimer,
                showLyricsState = showLyricsState,
                showUpNextState = showUpNextState,
                npDragYState = npDragYState,
                isNpDraggingState = isNpDraggingState
            )
        }

        // Up Next & dialog antrean tetap Inter; font tema hanya untuk antarmuka Now Playing
        MaterialTheme(colorScheme = MaterialTheme.colorScheme, shapes = MaterialTheme.shapes, typography = activeTypography().allInter()) {
        ProvideTextStyle(LocalTextStyle.current.copy(fontFamily = InterFontFamily)) {
        // Glass Up Next Panel with dimmed scrim above
        AnimatedVisibility(
            visible = showUpNext,
            enter = FadeInTween,
            exit = FadeOutTween,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SheetScrim)
                    .noRippleClickable { showUpNext = false }
            )
        }

        AnimatedVisibility(
            visible = showUpNext,
            enter = slideInVertically(MotionTween) { it } + FadeInTween,
            exit = slideOutVertically(MotionTween) { it } + FadeOutTween,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.76f)
                    .graphicsLayer { translationY = animatedUpNextDragY }
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .clip(FloatingSheetShape)
                    .background(if (ExpressiveEnabled) SurfaceSolid else SheetGlassBg.copy(alpha = SHEET_GLASS_ALPHA))
                    .border(GlassBorderWidth, glassBorderBrush(), FloatingSheetShape)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp).pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { isUpNextDragging = true },
                            onDragEnd = { isUpNextDragging = false; if (upNextDragY > 48.dp.toPx()) showUpNext = false else upNextDragY = 0f },
                            onDragCancel = { isUpNextDragging = false; upNextDragY = 0f },
                            onVerticalDrag = { change, delta -> change.consume(); upNextDragY = (upNextDragY + delta).coerceAtLeast(0f) }
                        )
                    }
                ) {
                    Box(modifier = Modifier.align(Alignment.CenterHorizontally).width(42.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (ExpressiveEnabled) M3eOutline else TextMuted.copy(alpha = 0.45f)))
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(tr(R.string.up_next), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(
                                tr(R.string.up_next_count, queue.size),
                                color = TextMuted,
                                fontSize = AppType.Body,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (activeQueueIdx >= 0) {
                                Text(
                                    tr(R.string.current),
                                    color = AccentMint,
                                    fontSize = AppType.Body,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.noRippleClickable {
                                        upNextScope.launch {
                                            val target = (activeQueueIdx - 2).coerceAtLeast(0)
                                            val firstVisible = upNextListState.firstVisibleItemIndex
                                            if (abs(target - firstVisible) > 25) {
                                                val pre = if (target > firstVisible) (target - 12).coerceAtLeast(0) else (target + 12).coerceAtMost(queue.lastIndex)
                                                upNextListState.scrollToItem(pre)
                                            }
                                            upNextListState.animateScrollToItem(target)
                                        }
                                    }
                                )
                            }
                            Text(
                                tr(R.string.clear),
                                color = TextPrimary,
                                fontSize = AppType.Body,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.noRippleClickable { confirmClearQueue = true }
                            )
                            ZineButton(
                                onClick = { showUpNext = false },
                                modifier = Modifier.size(40.dp),
                                borderWidth = 0.dp
                            ) {
                                CloseIcon(tint = TextMuted, size = 16.dp)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                LazyColumn(
                    state = upNextListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(
                        count = localQueue.size,
                        key = { idx -> queueKeys[idx] },
                        contentType = { "queue_row" }
                    ) { idx ->
                        val qSong = localQueue[idx]
                        val rowKey = queueKeys[idx]
                        val current = qSong.id == song.id
                        val isDragging = draggingQueueKey == rowKey
                        val qDragScale by animateFloatAsState(
                            targetValue = if (isDragging) (if (ExpressiveEnabled) 1.02f else 1.025f) else 1f,
                            animationSpec = spring(dampingRatio = if (ExpressiveEnabled) Spring.DampingRatioNoBouncy else 0.82f, stiffness = Spring.StiffnessMediumLow),
                            label = "QDragScale"
                        )
                        val qRowRadius by animateDpAsState(
                            targetValue = if (isDragging && ExpressiveEnabled) 20.dp else AppRadius.control,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                            label = "QRowRadius"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragging) 2f else 0f)
                                .graphicsLayer {
                                    scaleX = qDragScale
                                    scaleY = qDragScale
                                    translationY = if (isDragging) queueDragOffsetY else 0f
                                }
                                .clip(RoundedCornerShape(qRowRadius))
                                .background(
                                    when {
                                        isDragging && ExpressiveEnabled -> SurfaceContainerHighest
                                        isDragging -> SurfaceElevated
                                        current && ExpressiveEnabled -> PrimaryContainer
                                        current -> TextPrimary.copy(alpha = 0.08f)
                                        else -> Color.Transparent
                                    }
                                )
                                .border(
                                    width = if (isDragging) 1.dp else 0.dp,
                                    color = if (isDragging) AccentMint.copy(alpha = 0.45f) else Color.Transparent,
                                    shape = RoundedCornerShape(AppRadius.control)
                                )
                                .clickable {
                                    if (draggingQueueKey == null) onQueueSongClick(idx)
                                }
                                .padding(start = 8.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AlbumArtBox(uri = qSong.albumArtUri, size = 44.dp, radius = AppRadius.thumbSm, seedText = qSong.title)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    qSong.title,
                                    color = if (current) AccentMint else TextPrimary,
                                    fontSize = AppType.BodyLarge,
                                    fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${qSong.artist} • ${qSong.album}",
                                    color = TextMuted,
                                    fontSize = AppType.Body,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (current && !isDragging) {
                                MiniEqualizerBars(
                                    isPlaying = isPlaying,
                                    color = AccentMint,
                                    modifier = Modifier.padding(end = 2.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(width = 42.dp, height = 42.dp)
                                    .pointerInput(rowKey) {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                val startIdx = queueKeysState.value.indexOf(rowKey)
                                                if (startIdx >= 0 && startIdx in localQueueState.value.indices) {
                                                    qHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    dragStartIdx = startIdx
                                                    draggingQueueIdx = startIdx
                                                    draggingQueueKey = rowKey
                                                    queueDragOffsetY = 0f
                                                }
                                            },
                                            onDragEnd = {
                                                val from = dragStartIdx
                                                val to = draggingQueueIdx
                                                dragStartIdx = null
                                                draggingQueueIdx = null
                                                draggingQueueKey = null
                                                queueDragOffsetY = 0f
                                                if (from != null && to != null && from != to) {
                                                    pendingQueueOrder = localQueueState.value.map { it.id }
                                                    onMoveQueueState.value(from, to)
                                                }
                                            },
                                            onDragCancel = {
                                                val from = dragStartIdx
                                                val to = draggingQueueIdx
                                                dragStartIdx = null
                                                draggingQueueIdx = null
                                                draggingQueueKey = null
                                                queueDragOffsetY = 0f
                                                if (from != null && to != null && from != to) {
                                                    pendingQueueOrder = localQueueState.value.map { it.id }
                                                    onMoveQueueState.value(from, to)
                                                } else {
                                                    localQueue = queueRefState.value
                                                }
                                            },
                                            onVerticalDrag = { change, delta ->
                                                change.consume()
                                                val liveList = localQueueState.value
                                                val liveIdx = draggingQueueIdx ?: return@detectVerticalDragGestures
                                                if (liveIdx !in liveList.indices) return@detectVerticalDragGestures
                                                queueDragOffsetY += delta

                                                val layoutInfo = upNextListState.layoutInfo
                                                val rowStepPx = (layoutInfo.visibleItemsInfo
                                                    .find { it.index == liveIdx }
                                                    ?.size
                                                    ?.toFloat()
                                                    ?.takeIf { it > 0f }
                                                    ?.plus(qRowSpacingPx))
                                                    ?: defaultQRowHeightPx

                                                val threshold = rowStepPx * 0.50f
                                                if (queueDragOffsetY > threshold && liveIdx < liveList.lastIndex) {
                                                    qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val updated = liveList.toMutableList()
                                                    val moved = updated.removeAt(liveIdx)
                                                    updated.add(liveIdx + 1, moved)
                                                    localQueue = updated
                                                    draggingQueueIdx = liveIdx + 1
                                                    queueDragOffsetY -= rowStepPx
                                                } else if (queueDragOffsetY < -threshold && liveIdx > 0) {
                                                    qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val updated = liveList.toMutableList()
                                                    val moved = updated.removeAt(liveIdx)
                                                    updated.add(liveIdx - 1, moved)
                                                    localQueue = updated
                                                    draggingQueueIdx = liveIdx - 1
                                                    queueDragOffsetY += rowStepPx
                                                }

                                                val updatedIdx = draggingQueueIdx ?: return@detectVerticalDragGestures
                                                val visible = layoutInfo.visibleItemsInfo.find { it.index == updatedIdx }
                                                if (visible != null) {
                                                    val itemCenter = visible.offset + visible.size / 2f + queueDragOffsetY
                                                    val vpStart = layoutInfo.viewportStartOffset.toFloat()
                                                    val vpEnd = layoutInfo.viewportEndOffset.toFloat()
                                                    if (itemCenter < vpStart + autoScrollEdgePx && upNextListState.canScrollBackward) {
                                                        upNextScope.launch {
                                                            upNextListState.scrollToItem(
                                                                (upNextListState.firstVisibleItemIndex - 1).coerceAtLeast(0)
                                                            )
                                                        }
                                                    } else if (itemCenter > vpEnd - autoScrollEdgePx && upNextListState.canScrollForward) {
                                                        upNextScope.launch {
                                                            upNextListState.scrollToItem(
                                                                (upNextListState.firstVisibleItemIndex + 1).coerceAtMost(liveList.lastIndex)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                DragHandleIcon(tint = if (isDragging) AccentMint else TextMuted, size = 16.dp)
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .bounceClick { onRemoveQueueItem(idx) },
                                contentAlignment = Alignment.Center
                            ) {
                                CloseIcon(tint = TextMuted.copy(alpha = 0.75f), size = 10.dp)
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = confirmClearQueue,
            enter = FadeInTween,
            exit = FadeOutTween,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SheetScrim)
                    .noRippleClickable { confirmClearQueue = false },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .clip(FloatingSheetShape)
                        .background(if (ExpressiveEnabled) SurfaceSolid else SheetGlassBg.copy(alpha = 0.98f))
                        .border(GlassBorderWidth, glassBorderBrush(), FloatingSheetShape)
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(tr(R.string.clear_queue), color = TextPrimary, fontSize = AppType.Title, fontWeight = FontWeight.Bold)
                    Text(tr(R.string.all_songs_will_be_removed_from, queue.size), color = TextMuted, fontSize = AppType.Body)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(AppRadius.control)).bounceClick { confirmClearQueue = false }.background(SurfaceElevated), contentAlignment = Alignment.Center) {
                            Text(tr(R.string.cancel), color = TextMuted, fontSize = AppType.Body)
                        }
                        Box(modifier = Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(AppRadius.control)).bounceClick { confirmClearQueue = false; onClearQueue(); showUpNext = false }.background(DangerRed), contentAlignment = Alignment.Center) {
                            Text(tr(R.string.clear), color = Color.White, fontSize = AppType.Body, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        }
        }
    }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CassetteNowPlaying(
    song: Song,
    queue: List<Song>,
    lyrics: List<LyricLine>,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    positionMs: Long,
    durationMs: Long,
    synced: Boolean,
    activeLyricIndex: Int,
    qHaptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    showLyricsState: MutableState<Boolean>,
    showUpNextState: MutableState<Boolean>,
    npDragYState: MutableState<Float>,
    isNpDraggingState: MutableState<Boolean>,
    onDismiss: () -> Unit,
    onSeek: (Long) -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onOpenMoreSheet: () -> Unit,
    onArtistClick: () -> Unit
) {
    var showLyrics by showLyricsState
    var showUpNext by showUpNextState
    var npDragY by npDragYState
    var isNpDragging by isNpDraggingState
    val activePosInQueue = remember(queue, song.id) { queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0) }
    val totalInQueue = queue.size.coerceAtLeast(1)
    val cassetteFormatBadge = remember(song.filePath) {
        val ext = song.filePath?.substringAfterLast('.', "")?.uppercase().orEmpty()
        when {
            ext == "FLAC" -> "FLAC 96kHz"
            ext == "WAV" -> "WAV 48kHz"
            ext == "MP3" -> "MP3 320k"
            ext.isNotBlank() && ext.length <= 4 -> "$ext HI-RES"
            else -> "OFFLINE"
        }
    }
    val tapeReelTransition = rememberInfiniteTransition(label = "CassetteReelSpin")
    val reelAngle by tapeReelTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "CassetteReelAngle"
    )
    var isDraggingSlider by remember(song.id) { mutableStateOf(false) }
    var sliderDragValue by remember(song.id) { mutableFloatStateOf(0f) }
    val playbackProgress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val shownProgress = if (isDraggingSlider) sliderDragValue else playbackProgress
    val shownPositionMs = if (isDraggingSlider) (sliderDragValue * durationMs).toLong() else positionMs
    val deckLabelMins = remember(durationMs) {
        val mins = (durationMs / 60_000L).coerceAtLeast(1L)
        if (mins >= 60) "90 MIN" else "${mins.toString().padStart(2, '0')} MIN"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMatte)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .pointerInput(showLyrics) {
                if (!showLyrics) {
                    detectVerticalDragGestures(
                        onDragStart = { isNpDragging = true },
                        onDragEnd = { isNpDragging = false; if (npDragY > 56.dp.toPx() || npLastDragDelta > 18.dp.toPx()) onDismiss() else npDragY = 0f },
                        onDragCancel = { isNpDragging = false; npDragY = 0f },
                        onVerticalDrag = { _, delta -> npLastDragDelta = delta; npDragY = (npDragY + delta).coerceAtLeast(0f) }
                    )
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Walkman Top Status Bar: WM-90 // DECK A  •  ● RUN
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
                        .bounceClick(onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    ChevronDownIcon(TextPrimary, 17.dp)
                }
                Text(
                    text = "WM-90 // DECK A",
                    color = TextMuted,
                    fontSize = AppType.Label,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.4.sp
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) AccentMint else TextMuted.copy(alpha = 0.5f))
                    )
                    Text(
                        text = if (isPlaying) "RUN" else "IDLE",
                        color = if (isPlaying) AccentMint else TextMuted,
                        fontSize = AppType.Label,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
                        .bounceClick(onOpenMoreSheet),
                    contentAlignment = Alignment.Center
                ) {
                    MoreDotsIcon(TextPrimary, 16.dp)
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = GlassBorder.copy(alpha = 0.7f))

        Spacer(Modifier.weight(0.55f))

        // 2. Transparent Cassette Shell Card (or Lyrics inside cassette window)
        AnimatedContent(
            targetState = showLyrics,
            transitionSpec = { lyricsSwapTransform() },
            label = "CassetteArtLyrics"
        ) { lyricsMode ->
            if (!lyricsMode) {
                var coverDragX by remember(song.id) { mutableFloatStateOf(0f) }
                val coverAnimX by animateFloatAsState(
                    targetValue = coverDragX,
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
                    label = "CassetteSwipeX"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationX = coverAnimX
                            alpha = 1f - (abs(coverAnimX) / 900f).coerceIn(0f, 0.25f)
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF131519))
                        .border(1.5.dp, GlassBorder, RoundedCornerShape(8.dp))
                        .pointerInput(song.id) {
                            val skipThreshold = 72.dp.toPx()
                            val maxCoverDrag = 110.dp.toPx()
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (coverDragX < -skipThreshold) {
                                        qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNext()
                                    } else if (coverDragX > skipThreshold) {
                                        qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPrev()
                                    }
                                    coverDragX = 0f
                                },
                                onDragCancel = { coverDragX = 0f },
                                onHorizontalDrag = { _, delta ->
                                    coverDragX = (coverDragX + delta).coerceIn(-maxCoverDrag, maxCoverDrag)
                                }
                            )
                        }
                        .padding(14.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Vintage sticker label
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFECEAE4))
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "SIDE A • ${String.format("%02d/%02d", activePosInQueue + 1, totalInQueue)}",
                                    color = Color(0xFF214A4D),
                                    fontSize = AppType.Caption,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                )
                                Text(
                                    text = "TYPE II CrO2",
                                    color = Color(0xFF4A4F57),
                                    fontSize = AppType.Caption,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.6.sp
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            HorizontalDivider(thickness = 1.dp, color = Color(0xFFD2CEC4))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = song.title,
                                color = Color(0xFF141518),
                                fontSize = AppType.BodyLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.fillMaxWidth().basicMarquee()
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${song.artist} — ${song.album}",
                                color = Color(0xFF4A4F57),
                                fontSize = AppType.Label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.noRippleClickable(onArtistClick)
                            )
                            Spacer(Modifier.height(12.dp))

                            // Transparent dark cassette window with synchronized rotating reels & dynamic tape thickness
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF111215))
                                    .border(1.dp, Color(0xFF2A2E35), RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val cy = size.height / 2f
                                    val leftCx = size.width * 0.22f
                                    val rightCx = size.width * 0.78f
                                    val hubRadius = 17.dp.toPx()
                                    val minTape = hubRadius + 3.dp.toPx()
                                    val maxTape = 34.dp.toPx()

                                    // Dynamic magnetic tape spool thickness synced with playback progress
                                    val leftTapeR = maxTape - (maxTape - minTape) * shownProgress
                                    val rightTapeR = minTape + (maxTape - minTape) * shownProgress

                                    // Magnetic tape coils (warm dark oxide brown)
                                    drawCircle(color = Color(0xFF2C1E16), radius = leftTapeR, center = Offset(leftCx, cy))
                                    drawCircle(color = Color(0xFF2C1E16), radius = rightTapeR, center = Offset(rightCx, cy))
                                    drawCircle(color = Color(0xFF3E2A1E), radius = leftTapeR, center = Offset(leftCx, cy), style = Stroke(1.dp.toPx()))
                                    drawCircle(color = Color(0xFF3E2A1E), radius = rightTapeR, center = Offset(rightCx, cy), style = Stroke(1.dp.toPx()))

                                    val angleDeg = if (isPlaying) reelAngle else 0f
                                    val angleRad = Math.toRadians(angleDeg.toDouble())

                                    fun drawReelHub(cx: Float) {
                                        // Outer hub ring
                                        drawCircle(color = Color(0xFFEAE8E1), radius = hubRadius, center = Offset(cx, cy))
                                        drawCircle(color = Color(0xFF111215), radius = hubRadius - 3.5.dp.toPx(), center = Offset(cx, cy))
                                        // 4 rotating mechanical spokes
                                        for (k in 0..3) {
                                            val theta = angleRad + (k * Math.PI / 2.0)
                                            val sx = cx + (kotlin.math.cos(theta) * (hubRadius - 2.dp.toPx())).toFloat()
                                            val sy = cy + (kotlin.math.sin(theta) * (hubRadius - 2.dp.toPx())).toFloat()
                                            drawLine(
                                                color = Color(0xFFEAE8E1),
                                                start = Offset(cx, cy),
                                                end = Offset(sx, sy),
                                                strokeWidth = 3.2.dp.toPx(),
                                                cap = StrokeCap.Round
                                            )
                                        }
                                        // Center spindle
                                        drawCircle(color = Color(0xFFEAE8E1), radius = 4.dp.toPx(), center = Offset(cx, cy))
                                    }

                                    drawReelHub(leftCx)
                                    drawReelHub(rightCx)
                                }

                                // Center amber indicator dash + tape length
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(22.dp)
                                            .height(2.5.dp)
                                            .background(AccentMint)
                                    )
                                    Text(
                                        text = deckLabelMins,
                                        color = TextMuted,
                                        fontSize = AppType.Caption,
                                        fontFamily = FontFamily.Monospace,
                                        letterSpacing = 1.sp,
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                        }

                        // Lower trapezoidal mechanical bridge with pin holes
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp)
                                .height(20.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF1A1D22))
                                .border(1.dp, Color(0xFF2C3038), RoundedCornerShape(4.dp)),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF3A3F47)))
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF3A3F47)))
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(264.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (lyrics.isEmpty()) {
                        Text(
                            tr(R.string.no_lyrics_data_found),
                            color = TextMuted,
                            fontSize = AppType.Label,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )
                    } else {
                        Column(Modifier.fillMaxSize()) {
    Text("LYRICS • TAPE A", color = TextMuted, fontFamily = PlexMonoFamily, fontSize = 9.sp, letterSpacing = 1.sp, modifier = Modifier.padding(start = 12.dp, top = 8.dp))
    Box(Modifier.weight(1f)) { ThemedLyricList(lyrics, activeLyricIndex, synced, onSeek, LyricStyle.CASSETTE)}
}
                    }
                }
            }
        }

        Spacer(Modifier.weight(0.55f))

        // 3. Mini LCD Status & Progress Window
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(SurfaceSolid)
                .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isPlaying) "▶ PLAYING" else "❚❚ PAUSED",
                    color = AccentMint,
                    fontSize = AppType.Caption,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = cassetteFormatBadge,
                    color = AccentMint.copy(alpha = 0.85f),
                    fontSize = AppType.Caption,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTime(shownPositionMs),
                    color = AccentMint,
                    fontSize = AppType.Hero,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
                Text(
                    text = "/ ${formatTime(durationMs)}",
                    color = AccentMint.copy(alpha = 0.58f),
                    fontSize = AppType.BodyLarge,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 5.dp),
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
            Spacer(Modifier.height(12.dp))
            // Interactive Glowing Amber Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .pointerInput(song.id, durationMs) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSeek((frac * durationMs).toLong())
                        }
                    }
                    .pointerInput(song.id, durationMs) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDraggingSlider = true
                                sliderDragValue = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDragEnd = {
                                onSeek((sliderDragValue * durationMs).toLong())
                                isDraggingSlider = false
                            },
                            onDragCancel = { isDraggingSlider = false },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                sliderDragValue = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1F2227))
                        .border(1.dp, Color(0xFF2D3138), RoundedCornerShape(4.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(shownProgress.coerceIn(0f, 1f))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFFE66A00), AccentMint, Color(0xFFFFB259))
                                )
                            )
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // 4. Three Chamfered Mechanical Transport Buttons (REW / PAUSE|PLAY / FWD)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(74.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(blendColors(BgMatte, TextPrimary, 0.12f))
                    .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
                    .bounceClick(onPrev),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                PrevFillIcon(TextPrimary, 20.dp)
                Spacer(Modifier.height(6.dp))
                Text("REW", color = TextPrimary.copy(alpha = 0.8f), fontSize = AppType.Caption, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(74.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isPlaying) AccentMint.copy(alpha = 0.14f) else blendColors(BgMatte, TextPrimary, 0.12f))
                    .border(if (isPlaying) 1.5.dp else 1.dp, if (isPlaying) AccentMint else GlassBorder, RoundedCornerShape(6.dp))
                    .bounceClick(onPlayPause),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (isPlaying) PauseFillIcon(AccentMint, 20.dp) else PlayFillIcon(TextPrimary, 20.dp)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (isPlaying) "PAUSE" else "PLAY",
                    color = if (isPlaying) AccentMint else TextPrimary.copy(alpha = 0.8f),
                    fontSize = AppType.Caption,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(74.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(blendColors(BgMatte, TextPrimary, 0.12f))
                    .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
                    .bounceClick(onNext),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                NextFillIcon(TextPrimary, 20.dp)
                Spacer(Modifier.height(6.dp))
                Text("FWD", color = TextPrimary.copy(alpha = 0.8f), fontSize = AppType.Caption, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            }
        }

        Spacer(Modifier.height(14.dp))

        // 5. Compact Utility Controls (keep all app actions accessible)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(38.dp).bounceClick(onToggleFavorite).clip(RoundedCornerShape(6.dp)).background(if (isFavorite) AccentMint.copy(alpha = 0.14f) else SurfaceSolid).border(1.dp, if (isFavorite) AccentMint else GlassBorder, RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                HeartOutlineIcon(if (isFavorite) AccentMint else TextMuted, isFavorite, 18.dp)
            }
            Box(modifier = Modifier.size(38.dp).bounceClick(onToggleShuffle).clip(RoundedCornerShape(6.dp)).background(if (isShuffle) AccentMint.copy(alpha = 0.14f) else SurfaceSolid).border(1.dp, if (isShuffle) AccentMint else GlassBorder, RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                ShuffleIcon(if (isShuffle) AccentMint else TextMuted, 18.dp)
            }
            Box(modifier = Modifier.size(38.dp).bounceClick(onToggleRepeat).clip(RoundedCornerShape(6.dp)).background(if (repeatMode != Player.REPEAT_MODE_OFF) AccentMint.copy(alpha = 0.14f) else SurfaceSolid).border(1.dp, if (repeatMode != Player.REPEAT_MODE_OFF) AccentMint else GlassBorder, RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                RepeatIcon(if (repeatMode != Player.REPEAT_MODE_OFF) AccentMint else TextMuted, 18.dp, repeatMode == Player.REPEAT_MODE_ONE)
            }
            Box(modifier = Modifier.size(38.dp).bounceClick { showLyrics = !showLyrics }.clip(RoundedCornerShape(6.dp)).background(if (showLyrics) AccentMint.copy(alpha = 0.14f) else SurfaceSolid).border(1.dp, if (showLyrics) AccentMint else GlassBorder, RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                LyricsMinimalIcon(if (showLyrics) AccentMint else TextMuted, 18.dp)
            }
            Box(modifier = Modifier.size(38.dp).bounceClick { showUpNext = true }.clip(RoundedCornerShape(6.dp)).background(if (showUpNext) AccentMint.copy(alpha = 0.14f) else SurfaceSolid).border(1.dp, if (showUpNext) AccentMint else GlassBorder, RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                QueueMinimalIcon(if (showUpNext) AccentMint else TextMuted, 18.dp)
            }
        }
    }
}


// Baris menu tanpa lingkaran/border di ikon (dipakai di menu ⋮ halaman Playlist)
@Composable
private fun PlainMenuRow(
    label: String,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    icon: (@Composable () -> Unit)? = null,
    iconBorderColor: Color? = null,
    onClick: () -> Unit
) = ConceptMenuRow(label, color, weight, icon, iconBorderColor, plainIcon = true, onClick = onClick)

@Composable
private fun ConceptMenuRow(
    label: String,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    icon: (@Composable () -> Unit)? = null,
    iconBorderColor: Color? = null,
    plainIcon: Boolean = false,
    rowPadding: Dp = 6.dp,
    rowVertical: Dp = 9.dp,
    textSize: androidx.compose.ui.unit.TextUnit? = null,
    onClick: () -> Unit
) {
    val rowInteraction = remember { MutableInteractionSource() }
    val rowPressed by rowInteraction.collectIsPressedAsState()
    val rowScale by animateFloatAsState(
        targetValue = if (rowPressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "MenuRowScale"
    )
    val rowBg by animateColorAsState(
        targetValue = if (rowPressed) TextPrimary.copy(alpha = 0.07f) else Color.Transparent,
        animationSpec = tween(120),
        label = "MenuRowBg"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = rowScale; scaleY = rowScale }
            .clip(RoundedCornerShape(AppRadius.control))
            .background(rowBg)
            .clickable(interactionSource = rowInteraction, indication = null, onClick = onClick)
            .padding(horizontal = rowPadding, vertical = rowVertical),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (icon != null) {
            Box(
                modifier = if (plainIcon) Modifier.size(24.dp) else Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (!ExpressiveEnabled) GlassFill else if (color == DangerRed) M3eDangerContainer else SurfaceElevated)
                    .border(GlassBorderWidth, iconBorderColor?.takeUnless { ExpressiveEnabled }?.let { Brush.verticalGradient(listOf(it, it)) } ?: glassBorderBrush(), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
        }
        Text(
            label,
            color = color,
            fontSize = textSize ?: AppType.BodyLarge,
            fontWeight = weight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SongActionSheet(
    song: Song,
    isFavorite: Boolean,
    fromNowPlaying: Boolean = false,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleFavorite: () -> Unit,
    onGoToAlbum: () -> Unit,
    onGoToArtist: () -> Unit,
    onTrackInfo: () -> Unit,
    onSleepTimer: () -> Unit,
    onSettings: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val sidePad = 20.dp
    val menuText = 15.sp
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        scrimColor = SheetScrim,
        shape = FloatingSheetShape,
        dragHandle = null,
        tonalElevation = 0.dp
    ) {
        GlassFloatingSheet {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 10.dp, bottom = 24.dp)
            ) {
                // Header: cover sejajar sidePad
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = sidePad).padding(bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AlbumArtBox(uri = song.albumArtUri, size = 56.dp, radius = AppRadius.thumbMd)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            song.title,
                            color = TextPrimary,
                            fontSize = AppType.Title,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${song.artist} · ${song.album}",
                            color = TextMuted,
                            fontSize = AppType.Body,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                HorizontalDivider(color = GlassBorder, thickness = GlassBorderWidth, modifier = Modifier.padding(horizontal = sidePad))

                // Quick actions (Track List saja)
                if (!fromNowPlaying) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = sidePad).padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        QuickCircleAction(tr(R.string.play_next), { PlayNextIcon(TextPrimary, 21.dp) }, Modifier.weight(1f)) { onDismiss(); onPlayNext() }
                        QuickCircleAction(tr(R.string.add_to_queue), { QueueMinimalIcon(TextPrimary, 21.dp) }, Modifier.weight(1f)) { onDismiss(); onAddToQueue() }
                        QuickCircleAction(tr(R.string.playlist), { PlusIcon(TextPrimary, 21.dp) }, Modifier.weight(1f)) { onDismiss(); onAddToPlaylist() }
                        QuickCircleAction(
                            if (isFavorite) tr(R.string.liked) else tr(R.string.like),
                            { HeartOutlineIcon(if (isFavorite) AccentMint else TextPrimary, isFavorite, 21.dp) },
                            Modifier.weight(1f)
                        ) { onDismiss(); onToggleFavorite() }
                    }
                    HorizontalDivider(color = GlassBorder, thickness = GlassBorderWidth, modifier = Modifier.padding(horizontal = sidePad))
                }

                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = sidePad).padding(top = 6.dp)
                ) {
                    // Grup 1: Navigasi
                    ConceptMenuRow(tr(R.string.go_to_album), TextPrimary, icon = { DiscIcon(TextPrimary, 17.dp) }, plainIcon = true, rowPadding = 0.dp, rowVertical = 13.dp, textSize = menuText) { onDismiss(); onGoToAlbum() }
                    ConceptMenuRow(tr(R.string.go_to_artist), TextPrimary, icon = { UserIcon(TextPrimary, 17.dp) }, plainIcon = true, rowPadding = 0.dp, rowVertical = 13.dp, textSize = menuText) { onDismiss(); onGoToArtist() }
                    ConceptMenuRow(tr(R.string.track_info), TextPrimary, icon = { InfoIcon(TextPrimary, 17.dp) }, plainIcon = true, rowPadding = 0.dp, rowVertical = 13.dp, textSize = menuText) { onDismiss(); onTrackInfo() }
                }
                HorizontalDivider(color = GlassBorder, thickness = GlassBorderWidth, modifier = Modifier.padding(horizontal = sidePad))

                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = sidePad).padding(vertical = 6.dp)
                ) {
                    // Grup 2: Utilitas
                    ConceptMenuRow(tr(R.string.sleep_timer), TextPrimary, icon = { SleepTimerIcon(TextPrimary, 17.dp) }, plainIcon = true, rowPadding = 0.dp, rowVertical = 13.dp, textSize = menuText) { onDismiss(); onSleepTimer() }
                    if (fromNowPlaying) {
                        ConceptMenuRow(tr(R.string.equalizer_settings), TextPrimary, icon = { SettingsOutlineIcon(TextPrimary, 17.dp) }, plainIcon = true, rowPadding = 0.dp, rowVertical = 13.dp, textSize = menuText) { onDismiss(); onSettings() }
                    }
                    ConceptMenuRow(tr(R.string.share_file), TextPrimary, icon = { ShareIcon(TextPrimary, 17.dp) }, plainIcon = true, rowPadding = 0.dp, rowVertical = 13.dp, textSize = menuText) { onDismiss(); onShare() }
                }
                HorizontalDivider(color = GlassBorder, thickness = GlassBorderWidth, modifier = Modifier.padding(horizontal = sidePad))

                // Grup 3: Destruktif
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = sidePad).padding(vertical = 6.dp)
                ) {
                    ConceptMenuRow(tr(R.string.delete_from_device), DangerRed, FontWeight.Medium, { TrashIcon(DangerRed, 17.dp) }, iconBorderColor = DangerRed.copy(alpha = 0.35f), plainIcon = true, rowPadding = 0.dp, rowVertical = 13.dp, textSize = menuText) { onDismiss(); onDelete() }
                }
            }
        }
    }
}

@Composable
private fun PlayNextIcon(tint: Color, iconSize: Dp) {
    Canvas(Modifier.size(iconSize)) {
        val s = this.size.minDimension
        val stroke = s * 0.09f
        val tri = Path().apply {
            moveTo(s * 0.06f, s * 0.22f)
            lineTo(s * 0.40f, s * 0.50f)
            lineTo(s * 0.06f, s * 0.78f)
            close()
        }
        drawPath(tri, tint, style = Stroke(stroke, join = StrokeJoin.Round))
        listOf(0.25f, 0.50f, 0.75f).forEach { y ->
            drawLine(tint, Offset(s * 0.56f, s * y), Offset(s * 0.94f, s * y), stroke, StrokeCap.Round)
        }
    }
}

@Composable
private fun TrackNumberSlot(number: Int, isActive: Boolean, isPlaying: Boolean) {
    Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
        if (isActive) {
            MiniEqualizerBars(isPlaying = isPlaying, color = AccentMint, modifier = Modifier)
        } else {
            Text(
                number.toString().padStart(2, '0'),
                color = TextMuted,
                fontSize = AppType.Body,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun QuickCircleAction(label: String, icon: @Composable () -> Unit, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val actionInteraction = remember { MutableInteractionSource() }
    val actionPressed by actionInteraction.collectIsPressedAsState()
    val actionScale by animateFloatAsState(
        targetValue = if (actionPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "QuickActionScale"
    )
    val circleBg by animateColorAsState(
        targetValue = if (actionPressed || ExpressiveEnabled) SurfaceElevated else GlassFill,
        animationSpec = tween(120),
        label = "QuickActionBg"
    )
    val circleBorder by animateColorAsState(
        targetValue = if (actionPressed) AccentMint.copy(alpha = 0.45f) else GlassBorder.copy(alpha = 0.55f),
        animationSpec = tween(120),
        label = "QuickActionBorder"
    )
    Column(
        modifier = modifier
            .graphicsLayer { scaleX = actionScale; scaleY = actionScale }
            .clickable(interactionSource = actionInteraction, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier.size(54.dp).clip(CircleShape).background(circleBg).border(GlassBorderWidth, circleBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) { icon() }
        Text(label, color = if (actionPressed) TextPrimary else TextMuted, fontSize = AppType.Label, maxLines = 1, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepTimerSheet(
    activeEndMs: Long?,
    atEndOfTrack: Boolean,
    onDismiss: () -> Unit,
    onSelectMinutes: (Int) -> Unit,
    onSelectEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        scrimColor = SheetScrim,
        shape = FloatingSheetShape,
        dragHandle = null,
        tonalElevation = 0.dp
    ) {
            GlassFloatingSheet {
        var remainingMs by remember(activeEndMs) {
            mutableLongStateOf(activeEndMs?.let { (it - System.currentTimeMillis()).coerceAtLeast(0L) } ?: 0L)
        }
        LaunchedEffect(activeEndMs) {
            val end = activeEndMs ?: return@LaunchedEffect
            while (true) {
                remainingMs = (end - System.currentTimeMillis()).coerceAtLeast(0L)
                if (remainingMs <= 0L) break
                delay(1000)
            }
        }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr(R.string.sleep_timer), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold)
            if (activeEndMs != null) {
                Text(tr(R.string.stops_in, formatTime(remainingMs)), color = AccentMint, fontSize = AppType.Body, fontWeight = FontWeight.Medium)
            } else if (atEndOfTrack) {
                Text(tr(R.string.stops_at_end_of_this_track), color = AccentMint, fontSize = AppType.Body, fontWeight = FontWeight.Medium)
            }
            listOf(15, 30, 45, 60).forEach { mins ->
                SortOptionRow(tr(R.string.minutes, mins), false) { onSelectMinutes(mins) }
            }
            SortOptionRow(tr(R.string.end_of_this_track), atEndOfTrack) { onSelectEndOfTrack() }
            if (activeEndMs != null || atEndOfTrack) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(AppRadius.control)).background(SurfaceElevated).bounceClick(onCancelTimer),
                    contentAlignment = Alignment.Center
                ) { Text(tr(R.string.turn_off_timer), color = DangerRed, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold) }
            }
        }
                }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackInfoSheet(song: Song, onDismiss: () -> Unit) {
    val file = song.filePath?.let { File(it) }
    val ext = file?.extension?.uppercase()?.ifBlank { tr(R.string.unknown) } ?: tr(R.string.unknown)
    val mime = when (ext) {
        "MP3" -> "audio/mpeg"
        "M4A", "AAC" -> "audio/mp4"
        "FLAC" -> "audio/flac"
        "WAV" -> "audio/wav"
        "OGG", "OPUS" -> "audio/ogg"
        else -> "audio/*"
    }
    val sizeBytes = file?.takeIf { it.exists() }?.length() ?: 0L
    val sizeStr = if (sizeBytes > 0L) formatFileSize(sizeBytes) else tr(R.string.unknown)
    val bitrateStr = if (sizeBytes > 0L && song.durationMs > 0L) {
        val kbps = ((sizeBytes * 8L) / song.durationMs).coerceAtLeast(1L)
        tr(R.string.kbps, kbps)
    } else tr(R.string.unknown)

    var sampleRateLabel by remember(song.filePath) { mutableStateOf(tr(R.string.reading)) }
    LaunchedEffect(song.filePath) {
        val hz = readRealSampleRateHz(song.filePath)
        sampleRateLabel = if (hz != null && hz > 0) {
            if (hz % 1000 == 0) "${hz / 1000} kHz" else "${"%.1f".format(hz / 1000.0)} kHz"
        } else tr(R.string.unknown)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        scrimColor = SheetScrim,
        shape = FloatingSheetShape,
        dragHandle = null,
        tonalElevation = 0.dp
    ) {
            GlassFloatingSheet {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(tr(R.string.track_info), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold)
            Surface(
                modifier = Modifier.fillMaxWidth().border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(AppRadius.card)),
                shape = RoundedCornerShape(AppRadius.card),
                color = GlassFill
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    InfoRow(tr(R.string.title), song.title)
                    InfoRow(tr(R.string.artist), song.artist)
                    InfoRow(tr(R.string.album), song.album)
                    InfoRow(tr(R.string.duration), formatTime(song.durationMs))
                    InfoRow(tr(R.string.bitrate), bitrateStr)
                    InfoRow(tr(R.string.format), "$ext • $mime")
                    InfoRow(tr(R.string.sample_rate), sampleRateLabel)
                    InfoRow(tr(R.string.size), sizeStr)
                    InfoRow(tr(R.string.file_path), song.filePath ?: tr(R.string.unavailable))
                }
            }
        }
                }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeleteConfirmSheet(songs: List<Song>, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val message = if (songs.size == 1) {
        tr(R.string.will_be_permanently_removed_from_your, songs.first().title)
    } else {
        tr(R.string.selected_songs_will_be_permanently_removed, songs.size)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        scrimColor = SheetScrim,
        shape = FloatingSheetShape,
        dragHandle = null,
        tonalElevation = 0.dp
    ) {
            GlassFloatingSheet {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tr(R.string.delete_permanently), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold)
            Text(message, color = TextMuted, fontSize = AppType.BodyLarge)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(AppRadius.control)).bounceClick(onDismiss).background(SurfaceElevated), contentAlignment = Alignment.Center) { Text(tr(R.string.cancel), color = TextMuted, fontSize = AppType.BodyLarge) }
                Box(modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(AppRadius.control)).bounceClick(onConfirm).background(DangerRed), contentAlignment = Alignment.Center) { Text(tr(R.string.delete), color = if (ExpressiveEnabled) OnAccent else Color.White, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold) }
            }
        }
                }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddToPlaylistSheet(
    playlists: List<CustomPlaylist>,
    count: Int,
    onDismiss: () -> Unit,
    onAddToExisting: (String) -> Unit,
    onCreateAndAdd: (String) -> Unit
) {
    var newPlName by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        scrimColor = SheetScrim,
        shape = FloatingSheetShape,
        dragHandle = null,
        tonalElevation = 0.dp
    ) {
            GlassFloatingSheet {
        Column(modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(if (count == 1) tr(R.string.add_to_playlist) else tr(R.string.add_songs_to_playlist_2, count), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newPlName, onValueChange = { newPlName = it }, singleLine = true,
                    placeholder = { Text(tr(R.string.create_new_playlist), color = TextMuted, fontSize = AppType.Body) },
                    shape = RoundedCornerShape(AppRadius.control), modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceElevated, unfocusedContainerColor = SurfaceElevated,
                        focusedBorderColor = AccentMint, unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                    )
                )
                val canAdd = newPlName.isNotBlank()
                Box(
                    modifier = Modifier.height(52.dp).clip(RoundedCornerShape(AppRadius.control))
                        .background(if (canAdd) AccentMint else AccentMint.copy(alpha = 0.35f))
                        .let { if (canAdd) it.bounceClick { onCreateAndAdd(newPlName); newPlName = "" } else it }
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center
                ) { Text(tr(R.string.add), color = OnAccent.copy(alpha = if (canAdd) 1f else 0.55f), fontWeight = FontWeight.SemiBold, fontSize = AppType.BodyLarge) }
            }
            if (playlists.isNotEmpty()) {
                LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                    items(playlists, key = { it.id }) { pl ->
                        ConceptMenuRow(pl.name, TextPrimary, FontWeight.Medium, { PlaylistFillIcon(TextPrimary, 16.dp) }) { onAddToExisting(pl.id) }
                    }
                }
            }
        }
                }
        }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = TextMuted, fontSize = AppType.Label, fontWeight = FontWeight.Medium)
        Text(value, color = TextPrimary, fontSize = AppType.Body)
    }
}

@Composable
private fun themedSwitchColors() = if (ExpressiveEnabled) {
    SwitchDefaults.colors(
        checkedThumbColor = OnAccent, checkedTrackColor = AccentMint,
        uncheckedThumbColor = TextMuted, uncheckedTrackColor = SurfaceElevated,
        uncheckedBorderColor = M3eOutline
    )
} else {
    SwitchDefaults.colors(checkedThumbColor = OnAccent, checkedTrackColor = AccentMint)
}

@Composable
private fun ThemedEqSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    enabled: Boolean = true,
    steps: Int = 0
) {
    if (!SwissEnabled && !VinylEnabled && !sharpCorners) {
        Slider(
            value = value,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = AccentMint,
                activeTrackColor = AccentMint,
                inactiveTrackColor = SurfaceElevated,
                inactiveTickColor = if (ExpressiveEnabled) M3eOutline else Color.Unspecified
            )
        )
        return
    }
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    fun rawToValue(xFrac: Float): Float {
        val raw = valueRange.start + xFrac.coerceIn(0f, 1f) * span
        return if (steps > 0) {
            val stepCount = steps + 1
            val idx = ((raw - valueRange.start) / span * stepCount).roundToInt().coerceIn(0, stepCount)
            valueRange.start + (idx.toFloat() / stepCount.toFloat()) * span
        } else raw
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .let { m ->
                if (!enabled) m else m
                    .pointerInput(valueRange, steps) {
                        detectTapGestures { offset ->
                            onValueChange(rawToValue(offset.x / size.width.coerceAtLeast(1)))
                        }
                    }
                    .pointerInput(valueRange, steps) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            onValueChange(rawToValue(change.position.x / size.width.coerceAtLeast(1)))
                        }
                    }
            },
        contentAlignment = Alignment.Center
    ) {
        val activeColor = if (enabled) AccentMint else TextMuted.copy(alpha = 0.35f)
        if (SwissEnabled || sharpCorners) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .border(1.dp, if (enabled) TextPrimary else GlassBorder, RoundedCornerShape(0.dp))
                    .padding(1.5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(frac)
                        .background(activeColor)
                )
            }
        } else {
            Canvas(modifier = Modifier.fillMaxWidth().height(24.dp)) {
                val cy = size.height / 2f
                val trackW = size.width
                val trackH = 4.dp.toPx()
                val activeW = frac * trackW
                drawRoundRect(
                    color = GlassBorder,
                    topLeft = Offset(0f, cy - trackH / 2f),
                    size = Size(trackW, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
                if (activeW > 0f) {
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(activeW, trackH),
                        cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                    )
                }
                val thumbW = 10.dp.toPx()
                val thumbH = 18.dp.toPx()
                val tx = activeW.coerceIn(thumbW / 2f, (trackW - thumbW / 2f).coerceAtLeast(thumbW / 2f))
                drawRoundRect(
                    color = if (enabled) TextPrimary else TextMuted.copy(alpha = 0.5f),
                    topLeft = Offset(tx - thumbW / 2f, cy - thumbH / 2f),
                    size = Size(thumbW, thumbH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                drawLine(
                    color = BgMatte,
                    start = Offset(tx - thumbW * 0.28f, cy),
                    end = Offset(tx + thumbW * 0.28f, cy),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsEqualizerSheet(
    themeMode: ThemeMode,
    useDynamicColor: Boolean,
    uiStyleMode: UiStyleMode,
    crossfadeSec: Int,
    eqEnabled: Boolean,
    hideShortAudio: Boolean,
    songCount: Int,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onUiStyleModeChange: (UiStyleMode) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onEqToggle: (Boolean) -> Unit,
    onHideShortChange: (Boolean) -> Unit,
    onRescan: () -> Unit,
    onDismiss: () -> Unit
) {
    var eqRefreshKey by remember { mutableIntStateOf(0) }
    val bandCount = remember(eqRefreshKey) { EqualizerController.getBandCount() }
    val range = remember(eqRefreshKey) { EqualizerController.getBandLevelRange() }
    val presets = remember(eqRefreshKey) { EqualizerController.getPresets() }
    var refreshTick by remember { mutableIntStateOf(0) }
    var eqExpanded by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        scrimColor = SheetScrim,
        shape = FloatingSheetShape,
        dragHandle = null,
        tonalElevation = 0.dp
    ) {
            GlassFloatingSheet {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(tr(R.string.settings), color = TextPrimary, fontSize = AppType.Headline, fontWeight = FontWeight.Bold)
            Surface(modifier = Modifier.fillMaxWidth().border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(AppRadius.card)), shape = RoundedCornerShape(AppRadius.control), color = if (ExpressiveEnabled) BgMatte else GlassFill) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr(R.string.theme), color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(ThemeMode.DARK to tr(R.string.dark), ThemeMode.AMOLED to tr(R.string.amoled), ThemeMode.LIGHT to tr(R.string.light)).forEach { (mode, label) ->
                            val selected = themeMode == mode
                            Box(
                                modifier = Modifier.weight(1f).height(40.dp)
                                    
                                    .clip(RoundedCornerShape(AppRadius.control)).bounceClick { onThemeModeChange(mode) }
                                    .background(if (!selected) SurfaceElevated else if (ExpressiveEnabled) PrimaryContainer else TextPrimary.copy(alpha = 0.16f))
                                    .border(0.75.dp, if (selected && !ExpressiveEnabled) TextPrimary.copy(alpha = 0.45f) else Color.Transparent, RoundedCornerShape(AppRadius.control)),
                                contentAlignment = Alignment.Center
                            ) { Text(label, color = if (selected) TextPrimary else TextMuted, fontSize = AppType.Body, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr(R.string.ui_style), color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            when (uiStyleMode) {
                                UiStyleMode.DEFAULT -> tr(R.string.minimal_glass_monochrome_hairlines)
                                UiStyleMode.M3_EXPRESSIVE -> tr(R.string.slate_steel_blue_organic_shapes_floating)
                                UiStyleMode.NEUMORPHISM -> tr(R.string.warm_greige_taupe_soft_ui_135)
                                UiStyleMode.SWISS_BRUTALIST -> tr(R.string.sharp_0dp_grid_bold_typography_signal)
                                UiStyleMode.VINYL_ANALOG -> tr(R.string.warm_charcoal_brass_hi_fi_with)
                                UiStyleMode.CASSETTE_DECK -> tr(R.string.gunmetal_walkman_retro_spinning_reels_amber)
                                UiStyleMode.BRAUN_SWISS_MINIMAL -> tr(R.string.industrial_minimal_hairline_signal_orange)
                                UiStyleMode.ZINE_PHOTOCOPY -> tr(R.string.photocopy_zine_bold_ink_toner_specks)
                                UiStyleMode.TERMINAL_CRT -> tr(R.string.green_phosphor_text_scanlines_log_style)
                                UiStyleMode.BLUEPRINT -> tr(R.string.technical_blue_grid_crosshair_corners_ruler)
                            },
                            color = TextMuted,
                            fontSize = AppType.Label
                        )
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(UiStyleMode.values(), key = { it.key }) { style ->
                                val selected = uiStyleMode == style
                                Box(
                                    modifier = Modifier
                                        .height(40.dp)
                                        .let {
                                            if (NeuEnabled) it.neumorphicSurface(
                                                type = if (selected) NeuSurfaceType.PRESSED else NeuSurfaceType.FLAT,
                                                cornerRadius = AppRadius.control,
                                                offset = 3.dp,
                                                accentBorder = selected,
                                                borderWidth = 1.dp
                                            ) else it
                                                .clip(activeControlShape())
                                                .background(if (!selected) SurfaceElevated else if (ExpressiveEnabled) PrimaryContainer else TextPrimary.copy(alpha = 0.16f))
                                                .border(
                                                    if (SwissEnabled || CassetteEnabled) 1.dp else 0.75.dp,
                                                    if (selected && !ExpressiveEnabled) AccentMint.copy(alpha = 0.8f) else Color.Transparent,
                                                    activeControlShape()
                                                )
                                        }
                                        .bounceClick { onUiStyleModeChange(style) }
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = when (style) {
                                            UiStyleMode.DEFAULT -> "Glass"
                                            UiStyleMode.M3_EXPRESSIVE -> "M3"
                                            UiStyleMode.NEUMORPHISM -> "Soft UI"
                                            UiStyleMode.SWISS_BRUTALIST -> "Swiss"
                                            UiStyleMode.VINYL_ANALOG -> "Vinyl"
                                            UiStyleMode.CASSETTE_DECK -> "Cassette"
                                            UiStyleMode.BRAUN_SWISS_MINIMAL -> "Braun"
                                            UiStyleMode.ZINE_PHOTOCOPY -> "Zine"
                                            UiStyleMode.TERMINAL_CRT -> "Terminal"
                                            UiStyleMode.BLUEPRINT -> "Blueprint"
                                        },
                                        color = if (selected) (if (NeuEnabled || SwissEnabled || VinylEnabled) AccentMint else TextPrimary) else TextMuted,
                                        fontSize = AppType.Body,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(tr(R.string.dynamic_color), color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.Medium)
                            Text(tr(R.string.follow_playing_song_cover), color = TextMuted, fontSize = AppType.Label)
                        }
                        FlatToggleSwitch(checked = useDynamicColor, onCheckedChange = onDynamicColorChange)
                    }
                }
            }

            Surface(modifier = Modifier.fillMaxWidth().border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(AppRadius.card)), shape = RoundedCornerShape(AppRadius.control), color = if (ExpressiveEnabled) BgMatte else GlassFill) {
                Column {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr(R.string.hide_short_audio), color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold)
                        Text(tr(R.string.skip_clips_shorter_than_30_seconds), color = TextMuted, fontSize = AppType.Body)
                    }
                    FlatToggleSwitch(checked = hideShortAudio, onCheckedChange = onHideShortChange)
                }
                    HorizontalDivider(color = GlassBorder, thickness = GlassBorderWidth)
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr(R.string.crossfade_blend), color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold)
                        Text(if (crossfadeSec == 0) tr(R.string.off) else "${crossfadeSec}s", color = TextPrimary, fontSize = AppType.Body, fontWeight = FontWeight.SemiBold)
                    }
                    ThemedEqSlider(
                        value = crossfadeSec.toFloat(),
                        valueRange = 0f..12f,
                        steps = 11,
                        onValueChange = { onCrossfadeChange(it.roundToInt()) }
                    )
                }
                    HorizontalDivider(color = GlassBorder, thickness = GlassBorderWidth)
                Column(
                    modifier = Modifier.padding(16.dp).animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Area kiri (judul, status, chevron): tap untuk expand/collapse
                        Row(
                            modifier = Modifier.weight(1f).noRippleClickable { eqExpanded = !eqExpanded },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr(R.string.equalizer), color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.SemiBold)
                                Text(if (eqEnabled) tr(R.string.active) else tr(R.string.bypassed_original_audio), color = TextMuted, fontSize = AppType.Body)
                            }
                            val eqChevronRot by animateFloatAsState(if (eqExpanded) 180f else 0f, tween(180), label = "EqChevron")
                            Box(modifier = Modifier.padding(start = 10.dp).graphicsLayer { rotationZ = eqChevronRot }) {
                                ChevronDownIcon(tint = TextMuted, size = 14.dp)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        // Toggle terpisah: tidak ikut memicu expand
                        FlatToggleSwitch(checked = eqEnabled, onCheckedChange = onEqToggle)
                    }
                    if (eqExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (bandCount > 0) {
                                if (presets.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(presets.size, key = { "pre_$it" }) { idx ->
                                            Box(
                                                modifier = Modifier.clip(RoundedCornerShape(AppRadius.pill))
                                                    .background(SurfaceElevated.copy(alpha = if (eqEnabled) 1f else 0.45f))
                                                    .let { if (eqEnabled) it.bounceClick { EqualizerController.usePreset(idx.toShort()); refreshTick++ } else it }
                                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                                            ) { Text(presets[idx], color = TextPrimary.copy(alpha = if (eqEnabled) 1f else 0.45f), fontSize = AppType.Body) }
                                        }
                                    }
                                }
                                key(refreshTick) {
                                    for (i in 0 until bandCount) {
                                        val band = i.toShort()
                                        val freq = EqualizerController.getCenterFreqHz(band)
                                        var level by remember { mutableFloatStateOf(EqualizerController.getBandLevel(band).toFloat()) }
                                        Column {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(
                                                    when {
                                                        freq >= 1000 && freq % 1000 == 0 -> "${freq / 1000} kHz"
                                                        freq >= 1000 -> "${"%.1f".format(freq / 1000.0)} kHz"
                                                        else -> "$freq Hz"
                                                    },
                                                    color = TextMuted.copy(alpha = if (eqEnabled) 1f else 0.45f),
                                                    fontSize = AppType.Body
                                                )
                                                Text("${(level / 100).toInt()} dB", color = TextPrimary.copy(alpha = if (eqEnabled) 1f else 0.45f), fontSize = AppType.Body)
                                            }
                                            ThemedEqSlider(
                                                value = level,
                                                valueRange = range.first.toFloat()..range.second.toFloat(),
                                                enabled = eqEnabled,
                                                onValueChange = { level = it; EqualizerController.setBandLevel(band, it.toInt().toShort()) }
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(tr(R.string.play_any_song_once_to_initialize), color = TextMuted, fontSize = AppType.Body)
                                    Box(
                                        modifier = Modifier.clip(RoundedCornerShape(AppRadius.pill)).background(SurfaceElevated).bounceClick { eqRefreshKey++ }.padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) { Text(tr(R.string.check_again), color = TextPrimary, fontSize = AppType.Label, fontWeight = FontWeight.Medium) }
                                }
                            }
                        }
                    }
                }
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth().height(48.dp)
                    
                    .clip(RoundedCornerShape(AppRadius.control)).bounceClick { onRescan(); onDismiss() }
                    .background(if (ExpressiveEnabled) SurfaceElevated else GlassFill).border(GlassBorderWidth, glassBorderBrush(), RoundedCornerShape(AppRadius.control)),
                contentAlignment = Alignment.Center
            ) { Text(tr(R.string.rescan_local_library), color = TextPrimary, fontSize = AppType.BodyLarge, fontWeight = FontWeight.Medium) }
            Text("$songCount songs indexed", color = TextMuted, fontSize = AppType.Label, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
                }
        }
}

@Composable
private fun rememberArtworkRequest(uri: Uri?, targetSize: Dp? = null, crossfade: Boolean = targetSize == null): ImageRequest? {
    val context = LocalContext.current
    val density = LocalDensity.current
    val sizePx = remember(density, targetSize) {
        targetSize?.let { with(density) { (it.toPx() * 2f).roundToInt().coerceAtLeast(64) } }
    }
    return remember(context, uri, sizePx, crossfade) {
        uri?.let {
            ImageRequest.Builder(context)
                .data(it)
                .apply { if (sizePx != null) size(sizePx) }
                .crossfade(crossfade)
                .build()
        }
    }
}

@Composable
private fun AlbumArtBox(uri: Uri?, size: Dp, radius: Dp, seedText: String = "default") {
    val request = rememberArtworkRequest(uri, targetSize = size)
    val artShape = RoundedCornerShape(if (ExpressiveEnabled && size >= 48.dp) radius.coerceAtLeast(14.dp) else radius)
    Box(
        modifier = Modifier.size(size).clip(artShape).background(SurfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        if (request != null) AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        else DynamicCoverPlaceholder(seedText = seedText, modifier = Modifier.fillMaxSize(), iconSize = size * 0.40f)
    }
}

/* ========================================================================
 * Integrated Motion, Ambient Glow & Gesture Components (no external Palette dep)
 * ======================================================================== */

@Composable
private fun MiniEqualizerBars(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val bars: List<State<Float>> = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "eq")
        listOf(
            transition.animateFloat(
                initialValue = 0.25f, targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b1"
            ),
            transition.animateFloat(
                initialValue = 0.9f, targetValue = 0.3f,
                animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b2"
            ),
            transition.animateFloat(
                initialValue = 0.4f, targetValue = 0.95f,
                animationSpec = infiniteRepeatable(tween(500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b3"
            )
        )
    } else {
        remember {
            listOf(mutableFloatStateOf(0.3f), mutableFloatStateOf(0.5f), mutableFloatStateOf(0.25f))
        }
    }
    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEach { state ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleY = state.value
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}



@Composable
private fun AmbientGradientBackground(
    dominantColor: Color,
    baseBackground: Color,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val animatedColorState = animateColorAsState(
        targetValue = dominantColor,
        animationSpec = tween(700),
        label = "ambientColor"
    )
    val driftState: State<Float> = if (animate) {
        val transition = rememberInfiniteTransition(label = "ambientDrift")
        transition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "drift"
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBackground)
            .drawBehind {
                val drift = driftState.value
                val animatedColor = animatedColorState.value
                val primaryCenter = Offset(
                    x = size.width * (0.22f + drift * 0.42f),
                    y = size.height * (0.14f + drift * 0.18f)
                )
                val primaryRadius = maxOf(size.width, size.height) * 0.65f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedColor.copy(alpha = 0.32f),
                            animatedColor.copy(alpha = 0.11f),
                            Color.Transparent
                        ),
                        center = primaryCenter,
                        radius = primaryRadius
                    )
                )
                val secondaryCenter = Offset(
                    x = size.width * (0.85f - drift * 0.25f),
                    y = size.height * (0.78f - drift * 0.14f)
                )
                val secondaryRadius = maxOf(size.width, size.height) * 0.50f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedColor.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = secondaryCenter,
                        radius = secondaryRadius
                    )
                )
            }
    )
}

@Composable
private fun DynamicCoverPlaceholder(
    seedText: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp
) {
    val hash = abs(seedText.hashCode())
    val palettePairs = remember {
        listOf(
            Color(0xFF16171A) to Color(0xFF2C2E33),
            Color(0xFF1A1A1C) to Color(0xFF34363C),
            Color(0xFF121316) to Color(0xFF282A2F),
            Color(0xFF1D1E22) to Color(0xFF3A3D44),
            Color(0xFF141518) to Color(0xFF2F3136)
        )
    }
    val (c1, c2) = palettePairs[hash % palettePairs.size]
    Box(
        modifier = modifier.background(Brush.linearGradient(listOf(c1, c2))),
        contentAlignment = Alignment.Center
    ) {
        DiscIcon(tint = Color.White.copy(alpha = 0.78f), size = iconSize)
    }
}

@Composable
private fun BreathingCoverArt(
    trackKey: Any,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (Any) -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.92f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "breathingCover"
    )
    AnimatedContent(
        targetState = trackKey,
        transitionSpec = {
            (fadeIn(tween(260)) + slideInHorizontally { it / 10 }) togetherWith
                (fadeOut(tween(220)) + slideOutHorizontally { -it / 10 })
        },
        modifier = modifier.graphicsLayer { scaleX = scale; scaleY = scale },
        label = "coverTransition"
    ) { key -> content(key) }
}

@Composable
private fun MorphingPlayPauseButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    containerColor: Color,
    iconTint: Color,
    size: Dp = 72.dp
) {
    val morphRadius by animateDpAsState(
        targetValue = if (ExpressiveEnabled && !isPlaying) 20.dp else size / 2f,
        animationSpec = spring(
            dampingRatio = if (ExpressiveEnabled) Spring.DampingRatioLowBouncy else 0.85f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "MorphPlayRadius"
    )
    val morphShape = RoundedCornerShape(morphRadius)
    val animatedBg by animateColorAsState(
        targetValue = containerColor,
        animationSpec = tween(220),
        label = "MorphPlayBg"
    )
    Box(
        modifier = Modifier
            .size(size)
            .let {
                if (NeuEnabled) it.neumorphicSurface(
                    type = NeuSurfaceType.CONVEX,
                    cornerRadius = size / 2f,
                    offset = 7.dp,
                    accentBorder = isPlaying,
                    borderWidth = 1.dp
                ) else it
                    .clip(morphShape)
                    .background(animatedBg)
                    .let { m -> if (ExpressiveEnabled) m else m.border(GlassBorderWidth, glassBorderBrush(), morphShape) }
            }
            .bounceClick(onClick),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = {
                (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(150))) togetherWith
                    (scaleOut(tween(120)) + fadeOut(tween(120)))
            },
            label = "playPauseMorph"
        ) { playing ->
            Box(modifier = Modifier.graphicsLayer { rotationZ = if (playing) 0f else -2f }) {
                if (playing) PauseFillIcon(iconTint, 34.dp) else PlayFillIcon(iconTint, 32.dp)
            }
        }
    }
}

@Composable
private fun JumpToPlayingIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val sw = w * 0.095f
        val r = w * 0.25f
        drawCircle(color = tint, radius = r, center = Offset(cx, cy), style = Stroke(width = sw))
        drawCircle(color = tint, radius = w * 0.065f, center = Offset(cx, cy))
        drawLine(color = tint, start = Offset(cx, h * 0.12f), end = Offset(cx, cy - r), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(cx, cy + r), end = Offset(cx, h * 0.88f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(w * 0.12f, cy), end = Offset(cx - r, cy), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(cx + r, cy), end = Offset(w * 0.88f, cy), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

/* ========================================================================
 * Consistent Minimalist Canvas Icons (uniform 0.095f monoline stroke)
 * ======================================================================== */

@Composable private fun HomeFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.12f)
            lineTo(w * 0.88f, h * 0.44f)
            lineTo(w * 0.88f, h * 0.86f)
            lineTo(w * 0.62f, h * 0.86f)
            lineTo(w * 0.62f, h * 0.58f)
            lineTo(w * 0.38f, h * 0.58f)
            lineTo(w * 0.38f, h * 0.86f)
            lineTo(w * 0.12f, h * 0.86f)
            lineTo(w * 0.12f, h * 0.44f)
            close()
        }
        drawPath(path, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable private fun LibraryFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.22f, h * 0.20f), Offset(w * 0.22f, h * 0.80f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, h * 0.20f), Offset(w * 0.50f, h * 0.80f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.78f, h * 0.28f), Offset(w * 0.78f, h * 0.80f), sw, StrokeCap.Round)
    }
}

@Composable private fun PlaylistFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.14f, h * 0.30f), Offset(w * 0.74f, h * 0.30f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.14f, h * 0.56f), Offset(w * 0.50f, h * 0.56f), sw, StrokeCap.Round)
        drawCircle(tint, w * 0.11f, Offset(w * 0.67f, h * 0.72f), style = Stroke(sw))
        drawLine(tint, Offset(w * 0.78f, h * 0.72f), Offset(w * 0.78f, h * 0.42f), sw, StrokeCap.Round)
    }
}

@Composable private fun SearchFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val sw = w * 0.095f
        drawCircle(tint, w * 0.30f, Offset(w * 0.44f, w * 0.44f), style = Stroke(sw))
        drawLine(tint, Offset(w * 0.66f, w * 0.66f), Offset(w * 0.88f, w * 0.88f), sw, StrokeCap.Round)
    }
}

// Toggle custom: track + thumb solid, tanpa halo / state layer
@Composable
private fun FlatToggleSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val progress by animateFloatAsState(if (checked) 1f else 0f, tween(160), label = "FlatSwitchProgress")
    val trackColor by animateColorAsState(if (checked) TextPrimary else Color.Transparent, tween(160), label = "FlatSwitchTrack")
    val thumbColor by animateColorAsState(if (checked) BgMatte else TextMuted, tween(160), label = "FlatSwitchThumb")
    val trackShape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(trackShape)
            .background(trackColor)
            .border(1.dp, if (checked) Color.Transparent else TextPrimary.copy(alpha = 0.5f), trackShape)
            .noRippleClickable { onCheckedChange(!checked) }
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = 4.dp)
                .offset(x = 22.dp * progress)
                .size(22.dp)
                .background(thumbColor, CircleShape)
        )
    }
}

@Composable private fun PlayFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.14f)
            lineTo(w * 0.86f, h * 0.5f)
            lineTo(w * 0.24f, h * 0.86f)
            close()
        }
        drawPath(path, tint)
    }
}

@Composable private fun PlayOutlineIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.26f, h * 0.18f)
            lineTo(w * 0.84f, h * 0.5f)
            lineTo(w * 0.26f, h * 0.82f)
            close()
        }
        drawPath(path, tint, style = Stroke(w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable private fun PauseFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.20f, h * 0.16f), Size(w * 0.22f, h * 0.68f), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(w * 0.58f, h * 0.16f), Size(w * 0.22f, h * 0.68f), CornerRadius(w * 0.06f))
    }
}

@Composable private fun NextFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawPath(Path().apply { moveTo(w * 0.16f, h * 0.20f); lineTo(w * 0.68f, h * 0.5f); lineTo(w * 0.16f, h * 0.80f); close() }, tint)
        drawLine(tint, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.78f, h * 0.78f), w * 0.095f, StrokeCap.Round)
    }
}

@Composable private fun PrevFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawPath(Path().apply { moveTo(w * 0.84f, h * 0.20f); lineTo(w * 0.32f, h * 0.5f); lineTo(w * 0.84f, h * 0.80f); close() }, tint)
        drawLine(tint, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.22f, h * 0.78f), w * 0.095f, StrokeCap.Round)
    }
}

@Composable private fun ShuffleIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        val stroke = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.72f), Offset(w * 0.82f, h * 0.28f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.82f, h * 0.72f), sw, StrokeCap.Round)
        drawPath(Path().apply { moveTo(w * 0.68f, h * 0.24f); lineTo(w * 0.84f, h * 0.26f); lineTo(w * 0.80f, h * 0.42f) }, tint, style = stroke)
        drawPath(Path().apply { moveTo(w * 0.80f, h * 0.58f); lineTo(w * 0.84f, h * 0.74f); lineTo(w * 0.68f, h * 0.76f) }, tint, style = stroke)
    }
}

@Composable private fun RepeatIcon(tint: Color, size: Dp, isRepeatOne: Boolean = false) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
            val stroke = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(tint, Offset(w * 0.14f, h * 0.26f), Size(w * 0.72f, h * 0.48f), CornerRadius(w * 0.18f), style = stroke)
            drawPath(Path().apply { moveTo(w * 0.44f, h * 0.16f); lineTo(w * 0.56f, h * 0.26f); lineTo(w * 0.44f, h * 0.36f) }, tint, style = stroke)
        }
        if (isRepeatOne) {
            Text("1", color = tint, fontSize = AppType.Caption, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable private fun SettingsOutlineIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val stroke = s * 0.09f
        val r = s * 0.13f
        listOf(0.22f to 0.30f, 0.50f to 0.68f, 0.78f to 0.42f).forEach { (y, k) ->
            val kx = s * k
            drawLine(tint, Offset(0f, s * y), Offset(kx - r, s * y), stroke, StrokeCap.Round)
            drawLine(tint, Offset(kx + r, s * y), Offset(s, s * y), stroke, StrokeCap.Round)
            drawCircle(tint, radius = r, center = Offset(kx, s * y), style = Stroke(stroke))
        }
    }
}

/* Clean, minimalist Thumb Up matching the uniform 0.095f stroke style */
@Composable private fun HeartOutlineIcon(tint: Color, filled: Boolean, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Bentuk hati: dua lengkung atas bertemu di lekuk tengah, meruncing di bawah
        val heart = Path().apply {
            moveTo(w * 0.50f, h * 0.84f)
            cubicTo(w * 0.16f, h * 0.60f, w * 0.10f, h * 0.44f, w * 0.10f, h * 0.32f)
            cubicTo(w * 0.10f, h * 0.18f, w * 0.20f, h * 0.12f, w * 0.31f, h * 0.12f)
            cubicTo(w * 0.40f, h * 0.12f, w * 0.47f, h * 0.17f, w * 0.50f, h * 0.24f)
            cubicTo(w * 0.53f, h * 0.17f, w * 0.60f, h * 0.12f, w * 0.69f, h * 0.12f)
            cubicTo(w * 0.80f, h * 0.12f, w * 0.90f, h * 0.18f, w * 0.90f, h * 0.32f)
            cubicTo(w * 0.90f, h * 0.44f, w * 0.84f, h * 0.60f, w * 0.50f, h * 0.84f)
            close()
        }
        if (filled) drawPath(heart, tint) else drawPath(heart, tint, style = stroke)
    }
}

@Composable private fun PlusIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.5f, h * 0.82f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.5f), Offset(w * 0.82f, h * 0.5f), sw, StrokeCap.Round)
    }
}

@Composable private fun CloseIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.78f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.22f, h * 0.78f), sw, StrokeCap.Round)
    }
}

@Composable private fun CheckIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.54f)
            lineTo(w * 0.40f, h * 0.76f)
            lineTo(w * 0.84f, h * 0.26f)
        }
        drawPath(path, tint, style = Stroke(w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable private fun CheckCircleIcon(checked: Boolean, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (checked) AccentMint else Color.Transparent)
            .border(
                width = 1.5.dp,
                color = if (checked) AccentMint else TextMuted.copy(alpha = 0.6f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            CheckIcon(tint = OnAccent, size = size * 0.58f)
        }
    }
}

@Composable private fun SelectAllIcon(tint: Color, checked: Boolean, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawRoundRect(tint, Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), CornerRadius(w * 0.18f), style = Stroke(sw))
        if (checked) {
            val path = Path().apply {
                moveTo(w * 0.30f, h * 0.52f)
                lineTo(w * 0.45f, h * 0.66f)
                lineTo(w * 0.72f, h * 0.34f)
            }
            drawPath(path, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable private fun ArrowIcon(tint: Color, size: Dp, up: Boolean) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        val stroke = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(tint, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.5f, h * 0.82f), sw, StrokeCap.Round)
        if (up) {
            drawPath(Path().apply { moveTo(w * 0.24f, h * 0.42f); lineTo(w * 0.5f, h * 0.16f); lineTo(w * 0.76f, h * 0.42f) }, tint, style = stroke)
        } else {
            drawPath(Path().apply { moveTo(w * 0.24f, h * 0.58f); lineTo(w * 0.5f, h * 0.84f); lineTo(w * 0.76f, h * 0.58f) }, tint, style = stroke)
        }
    }
}

@Composable private fun ChevronDownIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawPath(Path().apply { moveTo(w * 0.2f, h * 0.35f); lineTo(w * 0.5f, h * 0.68f); lineTo(w * 0.8f, h * 0.35f) }, tint, style = Stroke(w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable private fun ChevronLeftIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawPath(Path().apply { moveTo(w * 0.65f, h * 0.2f); lineTo(w * 0.32f, h * 0.5f); lineTo(w * 0.65f, h * 0.8f) }, tint, style = Stroke(w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable private fun ChevronRightIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawPath(Path().apply { moveTo(w * 0.35f, h * 0.2f); lineTo(w * 0.68f, h * 0.5f); lineTo(w * 0.35f, h * 0.8f) }, tint, style = Stroke(w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable private fun MoreDotsIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val cx = this.size.width / 2f; val r = this.size.width * 0.115f
        drawCircle(tint, r, Offset(cx, this.size.height * 0.20f))
        drawCircle(tint, r, Offset(cx, this.size.height * 0.50f))
        drawCircle(tint, r, Offset(cx, this.size.height * 0.80f))
    }
}

@Composable private fun DragHandleIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.18f, h * 0.38f), Offset(w * 0.82f, h * 0.38f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.62f), Offset(w * 0.82f, h * 0.62f), sw, StrokeCap.Round)
    }
}

@Composable private fun LyricsMinimalIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.18f, h * 0.74f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.36f, h * 0.36f), Offset(w * 0.84f, h * 0.36f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.36f, h * 0.64f), Offset(w * 0.68f, h * 0.64f), sw, StrokeCap.Round)
    }
}

@Composable private fun QueueMinimalIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.84f, h * 0.28f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.40f, h * 0.72f), Offset(w * 0.84f, h * 0.72f), sw, StrokeCap.Round)
        drawPath(Path().apply { moveTo(w * 0.16f, h * 0.63f); lineTo(w * 0.30f, h * 0.72f); lineTo(w * 0.16f, h * 0.81f); close() }, tint)
    }
}

@Composable private fun SortIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.14f, h * 0.28f), Offset(w * 0.86f, h * 0.28f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.26f, h * 0.50f), Offset(w * 0.74f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.38f, h * 0.72f), Offset(w * 0.62f, h * 0.72f), sw, StrokeCap.Round)
    }
}

@Composable private fun UserIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawCircle(tint, w * 0.18f, Offset(w * 0.5f, h * 0.30f), style = Stroke(sw))
        drawArc(tint, 180f, 180f, false, Offset(w * 0.18f, h * 0.54f), Size(w * 0.64f, h * 0.54f), style = Stroke(sw, cap = StrokeCap.Round))
    }
}

@Composable private fun DiscIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val sw = w * 0.095f
        drawCircle(tint, w * 0.38f, style = Stroke(sw))
        drawCircle(tint, w * 0.11f, style = Stroke(sw))
    }
}

@Composable private fun ImportIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        val stroke = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(tint, Offset(w * 0.5f, h * 0.14f), Offset(w * 0.5f, h * 0.62f), sw, StrokeCap.Round)
        drawPath(Path().apply { moveTo(w * 0.3f, h * 0.46f); lineTo(w * 0.5f, h * 0.66f); lineTo(w * 0.7f, h * 0.46f) }, tint, style = stroke)
        drawPath(Path().apply { moveTo(w * 0.14f, h * 0.66f); lineTo(w * 0.14f, h * 0.86f); lineTo(w * 0.86f, h * 0.86f); lineTo(w * 0.86f, h * 0.66f) }, tint, style = stroke)
    }
}

@Composable private fun ExportIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        val stroke = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(tint, Offset(w * 0.5f, h * 0.62f), Offset(w * 0.5f, h * 0.14f), sw, StrokeCap.Round)
        drawPath(Path().apply { moveTo(w * 0.3f, h * 0.34f); lineTo(w * 0.5f, h * 0.14f); lineTo(w * 0.7f, h * 0.34f) }, tint, style = stroke)
        drawPath(Path().apply { moveTo(w * 0.14f, h * 0.66f); lineTo(w * 0.14f, h * 0.86f); lineTo(w * 0.86f, h * 0.86f); lineTo(w * 0.86f, h * 0.66f) }, tint, style = stroke)
    }
}

@Composable private fun ShareIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.34f, h * 0.44f), Offset(w * 0.66f, h * 0.27f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.34f, h * 0.56f), Offset(w * 0.66f, h * 0.73f), sw, StrokeCap.Round)
        drawCircle(tint, w * 0.11f, Offset(w * 0.24f, h * 0.5f), style = Stroke(sw))
        drawCircle(tint, w * 0.11f, Offset(w * 0.76f, h * 0.22f), style = Stroke(sw))
        drawCircle(tint, w * 0.11f, Offset(w * 0.76f, h * 0.78f), style = Stroke(sw))
    }
}

@Composable private fun InfoIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawCircle(tint, w * 0.38f, style = Stroke(sw))
        drawCircle(tint, w * 0.06f, Offset(w * 0.5f, h * 0.32f))
        drawLine(tint, Offset(w * 0.5f, h * 0.47f), Offset(w * 0.5f, h * 0.70f), sw, StrokeCap.Round)
    }
}

@Composable private fun SleepTimerIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawCircle(tint, w * 0.34f, Offset(w * 0.5f, h * 0.56f), style = Stroke(sw))
        drawLine(tint, Offset(w * 0.5f, h * 0.56f), Offset(w * 0.5f, h * 0.38f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.5f, h * 0.56f), Offset(w * 0.64f, h * 0.62f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.38f, h * 0.14f), Offset(w * 0.62f, h * 0.14f), sw, StrokeCap.Round)
    }
}

@Composable private fun TrashIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.82f, h * 0.26f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.38f, h * 0.16f), Offset(w * 0.62f, h * 0.16f), sw, StrokeCap.Round)
        drawRoundRect(tint, Offset(w * 0.26f, h * 0.30f), Size(w * 0.48f, h * 0.54f), CornerRadius(w * 0.08f), style = Stroke(sw))
    }
}

@Composable private fun EditIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        val pencil = Path().apply {
            moveTo(w * 0.20f, h * 0.80f)
            lineTo(w * 0.26f, h * 0.58f)
            lineTo(w * 0.68f, h * 0.16f)
            lineTo(w * 0.84f, h * 0.32f)
            lineTo(w * 0.42f, h * 0.74f)
            close()
        }
        drawPath(pencil, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable private fun PinIcon(tint: Color, filled: Boolean = false, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        val head = Path().apply {
            moveTo(w * 0.32f, h * 0.16f)
            lineTo(w * 0.68f, h * 0.16f)
            lineTo(w * 0.62f, h * 0.44f)
            lineTo(w * 0.78f, h * 0.56f)
            lineTo(w * 0.22f, h * 0.56f)
            lineTo(w * 0.38f, h * 0.44f)
            close()
        }
        if (filled) {
            drawPath(head, tint)
        } else {
            drawPath(head, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        drawLine(tint, Offset(w * 0.50f, h * 0.56f), Offset(w * 0.50f, h * 0.88f), sw, StrokeCap.Round)
    }
}

// Sel grid Swiss: aktif = latar hitam dengan ikon putih (dibalik), nonaktif = latar polos dengan ikon hitam
@Composable
private fun SwissUtilCell(
    modifier: Modifier,
    active: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit
) {
    val bg by animateColorAsState(if (active) TextPrimary else BgMatte, tween(150), label = "SwissUtilBg")
    val tint by animateColorAsState(if (active) BgMatte else TextPrimary, tween(150), label = "SwissUtilTint")
    Box(
        modifier = modifier.background(bg).bounceClick(onClick),
        contentAlignment = Alignment.Center
    ) { icon(tint) }
}

// ===== Lirik bertema: satu komponen untuk semua tema =====
private enum class LyricStyle(
    val activeSp: Int, val otherSp: Int, val farAlpha: Float,
    val fadeTop: Float, val fadeBottom: Float,
    val gapDp: Int, val padDp: Int, val center: Boolean
) {
    GLASS(22, 17, 0.28f, 0.12f, 0.18f, 14, 24, false),
    M3(22, 17, 0.28f, 0.12f, 0.18f, 13, 20, false),
    SOFT(22, 16, 0.35f, 0.14f, 0.18f, 14, 20, true),
    SWISS(18, 15, 0.30f, 0.08f, 0.14f, 8, 12, false),
    VINYL(22, 16, 0.38f, 0.14f, 0.18f, 12, 20, true),
    CASSETTE(17, 14, 0.32f, 0.10f, 0.16f, 10, 18, false),
    BRAUN(20, 16, 0.35f, 0.10f, 0.18f, 10, 0, false),
    ZINE(19, 16, 0.32f, 0.10f, 0.15f, 8, 4, false),
    TERMINAL(16, 14, 0.30f, 0.10f, 0.14f, 10, 0, false),
    BLUEPRINT(16, 14, 0.35f, 0.12f, 0.18f, 10, 4, false)
}

// Tema yang panduannya memberi satu opasitas untuk semua baris tidak aktif
private val FlatAlphaStyles = setOf(
    LyricStyle.SOFT, LyricStyle.VINYL, LyricStyle.CASSETTE, LyricStyle.BRAUN, LyricStyle.BLUEPRINT
)

// Aksen dinamis dicerahkan hanya di latar gelap; di tema terang justru akan hilang
private fun readableAccent(accent: Color): Color {
    if (TextPrimary.luminance() < 0.5f || accent.luminance() >= 0.55f) return accent
    for (f in floatArrayOf(0.4f, 0.5f, 0.6f)) {
        val c = androidx.compose.ui.graphics.lerp(accent, Color.White, f)
        if (c.luminance() >= 0.55f) return c
    }
    return Color(0xFFF5F2E1)
}

private fun sentenceCase(t: String): String =
    if (t.any { it.isLetter() } && t == t.uppercase()) t.lowercase().replaceFirstChar { it.uppercase() } else t

// Judul berjalan (marquee) dengan fading halus di tepi kiri & kanan
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MarqueeTitle(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val fadePx = with(density) { 16.dp.toPx() }
    val gapPx = with(density) { 32.dp.toPx() }
    val velocityPx = with(density) { 30.dp.toPx() }

    var boxW by remember { mutableFloatStateOf(0f) }
    var textW by remember(text) { mutableFloatStateOf(0f) }
    val overflowing = boxW > 0f && textW > boxW
    val cycle = textW + gapPx
    val scroll = remember(text) { androidx.compose.animation.core.Animatable(0f) }

    LaunchedEffect(text, overflowing, cycle) {
        scroll.snapTo(0f)
        if (!overflowing) return@LaunchedEffect
        delay(2500)
        while (true) {
            scroll.animateTo(cycle, tween((cycle / velocityPx * 1000f).toInt(), easing = LinearEasing))
            scroll.snapTo(0f)
            delay(2000)
        }
    }

    val x = scroll.value
    // Fade kiri = 0 saat offset 0, naik mengikuti pergeseran teks
    val leftFadePx = (x / fadePx).coerceIn(0f, 1f) * fadePx
    val rightFadePx = if (overflowing) fadePx else 0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { boxW = it.width.toFloat() }
            .clipToBounds()
            .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val w = size.width
                val lf = (leftFadePx / w).coerceIn(0f, 0.45f)
                val rf = (rightFadePx / w).coerceIn(0f, 0.45f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to (if (lf > 0f) Color.Transparent else Color.Black),
                        lf to Color.Black,
                        (1f - rf) to Color.Black,
                        1f to (if (rf > 0f) Color.Transparent else Color.Black)
                    ),
                    blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
                )
            }
    ) {
        Text(
            text = text,
            color = color,
            style = style,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            onTextLayout = { textW = it.size.width.toFloat() },
            modifier = Modifier.graphicsLayer { translationX = -x }
        )
        if (overflowing) {
            Text(
                text = text,
                color = color,
                style = style,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
                modifier = Modifier.graphicsLayer { translationX = cycle - x }
            )
        }
    }
}

private fun Modifier.verticalFade(top: Float, bottom: Float): Modifier = this
    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent, top to Color.Black,
                (1f - bottom) to Color.Black, 1f to Color.Transparent
            ),
            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
        )
    }

@Composable
private fun ThemedLyricList(
    lyrics: List<LyricLine>,
    activeIndex: Int,
    synced: Boolean,
    onSeek: (Long) -> Unit,
    style: LyricStyle
) {
    if (lyrics.isEmpty()) return
    val active = activeIndex.coerceIn(0, lyrics.lastIndex)
    val state = rememberLazyListState()
    val dragged by state.interactionSource.collectIsDraggedAsState()
    var holding by remember { mutableStateOf(false) }

    // Scroll manual menahan auto-scroll selama 3,5 detik
    LaunchedEffect(dragged) {
        if (dragged) holding = true
        else if (holding) {
            delay(3500)
            holding = false
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val height = maxHeight
        LaunchedEffect(active, synced, holding, height, lyrics) {
            if (!synced || holding) return@LaunchedEffect
            val item = state.layoutInfo.visibleItemsInfo.firstOrNull { it.index == active }
            if (item != null) {
                state.animateScrollBy(item.offset.toFloat(), spring(stiffness = Spring.StiffnessLow))
            } else {
                state.animateScrollToItem(active)
            }
        }
        LazyColumn(
            state = state,
            modifier = Modifier.fillMaxSize().verticalFade(style.fadeTop, style.fadeBottom),
            // Padding atas 30% membuat baris aktif berhenti di sekitar sepertiga area
            contentPadding = PaddingValues(
                start = style.padDp.dp,
                end = style.padDp.dp,
                top = if (synced) height * 0.30f else height * style.fadeTop,
                bottom = if (synced) height * 0.65f else height * 0.35f
            ),
            verticalArrangement = Arrangement.spacedBy(style.gapDp.dp)
        ) {
            items(lyrics.size) { i ->
                LyricRow(
                    line = lyrics[i],
                    index = i,
                    distance = i - active,
                    synced = synced,
                    blurFar = !holding && (style == LyricStyle.GLASS || style == LyricStyle.M3),
                    style = style,
                    onClick = {
                        holding = false
                        onSeek(lyrics[i].timeMs)
                    }
                )
            }
        }
    }
}

@Composable
private fun LyricRow(
    line: LyricLine,
    index: Int,
    distance: Int,
    synced: Boolean,
    blurFar: Boolean,
    style: LyricStyle,
    onClick: () -> Unit
) {
    val isActive = synced && distance == 0
    val isNear = distance == -1 || distance == 1 || distance == 2
    val alpha by animateFloatAsState(
        targetValue = when {
            !synced -> 0.9f
            isActive -> 1f
            isNear && style !in FlatAlphaStyles -> 0.52f
            else -> style.farAlpha
        },
        animationSpec = tween(250), label = "lyricAlpha"
    )
    val scale by animateFloatAsState(if (isActive) 1.03f else 1f, tween(250), label = "lyricScale")

    val accent = readableAccent(AccentMint)
    val onStrip = if (AccentMint.luminance() > 0.35f) Color(0xFF111111) else Color(0xFFF5F2E1)
    val onInvert = if (TextPrimary.luminance() > 0.5f) Color(0xFF111111) else Color(0xFFF5F2E1)
    val color = when (style) {
        LyricStyle.TERMINAL -> TermGreen
        LyricStyle.BLUEPRINT -> Color.White
        LyricStyle.SWISS -> if (isActive) onInvert else TextPrimary
        LyricStyle.ZINE -> if (isActive) onStrip else TextPrimary
        LyricStyle.GLASS, LyricStyle.SOFT, LyricStyle.BRAUN ->
            if (isActive && style == LyricStyle.GLASS && TextPrimary.luminance() > 0.5f) Color(0xFFF5F2E1) else TextPrimary
        else -> if (isActive) accent else TextPrimary
    }
    val family = when (style) {
        LyricStyle.GLASS -> InterFontFamily
        LyricStyle.VINYL -> SourceSerifFamily
        LyricStyle.CASSETTE, LyricStyle.TERMINAL, LyricStyle.BLUEPRINT -> PlexMonoFamily
        LyricStyle.M3 -> JakartaFamily
        LyricStyle.SWISS -> ArchivoFamily
        else -> null
    }
    val size = if (!synced) 16 else if (isActive) style.activeSp else style.otherSp
    val textStyle = LocalTextStyle.current.copy(
        fontFamily = family ?: LocalTextStyle.current.fontFamily,
        fontSize = size.sp,
        lineHeight = (size * if (style == LyricStyle.VINYL) 1.45f else 1.3f).sp,
        fontWeight = when {
            isActive -> FontWeight.Bold
            style == LyricStyle.M3 -> FontWeight.Medium
            else -> FontWeight.Normal
        },
        textAlign = if (style.center) TextAlign.Center else TextAlign.Start,
        shadow = if (isActive && style == LyricStyle.GLASS && TextPrimary.luminance() > 0.5f)
            androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 2f), 8f) else null
    )

    val rowModifier = Modifier
        .fillMaxWidth()
        .clickable(enabled = synced, onClick = onClick)
        .graphicsLayer {
            this.alpha = alpha
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(if (style.center) 0.5f else 0f, 0.5f)
        }
        .then(
            if (synced && blurFar && !isNear && !isActive) Modifier.blur(1.dp, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded)
            else Modifier
        )

    when (style) {
        LyricStyle.M3 -> Row(rowModifier.height(IntrinsicSize.Min)) {
            Box(
                Modifier.width(3.dp).fillMaxHeight().clip(RoundedCornerShape(99.dp))
                    .background(if (isActive) accent else Color.Transparent)
            )
            Spacer(Modifier.width(12.dp))
            Text(line.text, color = color, style = textStyle, modifier = Modifier.weight(1f))
        }

        LyricStyle.SWISS -> Row(
            rowModifier.background(if (isActive) TextPrimary else Color.Transparent)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                (index + 1).toString().padStart(2, '0'),
                color = color, fontFamily = PlexMonoFamily, fontSize = 11.sp,
                modifier = Modifier.width(30.dp).padding(top = 3.dp)
            )
            Text(sentenceCase(line.text), color = color, style = textStyle, modifier = Modifier.weight(1f))
        }

        LyricStyle.ZINE -> Box(rowModifier) {
            Text(
                line.text, color = color, style = textStyle.copy(textAlign = TextAlign.Start),
                modifier = Modifier
                    .background(if (isActive) AccentMint else Color.Transparent)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }

        LyricStyle.TERMINAL -> {
            var cursorOn by remember { mutableStateOf(true) }
            if (isActive) LaunchedEffect(Unit) {
                while (true) {
                    delay(500)
                    cursorOn = !cursorOn
                }
            }
            val bright = androidx.compose.ui.graphics.lerp(TermGreen, Color.White, 0.55f)
            Row(rowModifier) {
                Text(
                    "[" + formatClock(line.timeMs) + "]",
                    color = TermGreen.copy(alpha = 0.7f), fontFamily = PlexMonoFamily, fontSize = AppType.Label
                )
                Spacer(Modifier.width(10.dp))
                if (isActive) {
                    Text("> ", color = bright, style = textStyle)
                }
                Text(line.text, color = color, style = textStyle, modifier = Modifier.weight(1f, fill = false))
                if (isActive) {
                    Text("_", color = if (cursorOn) bright else Color.Transparent, style = textStyle)
                }
            }
        }

        LyricStyle.SOFT -> Box(
            rowModifier.clip(RoundedCornerShape(99.dp))
                .background(if (isActive) TextPrimary.copy(alpha = 0.07f) else Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(line.text, color = color, style = textStyle, modifier = Modifier.fillMaxWidth())
        }

        else -> Text(line.text, color = color, style = textStyle, modifier = rowModifier)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxScope.SwissNowPlaying(
    song: Song,
    queue: List<Song>,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    lyrics: List<LyricLine>,
    positionMs: Long,
    durationMs: Long,
    synced: Boolean,
    activeLyricIndex: Int,
    qHaptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    onSeek: (Long) -> Unit,
    onQueueSongClick: (Int) -> Unit,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onOpenMoreSheet: () -> Unit,
    onArtistClick: () -> Unit,
    showLyricsState: MutableState<Boolean>,
    showUpNextState: MutableState<Boolean>,
    npDragYState: MutableState<Float>,
    isNpDraggingState: MutableState<Boolean>
) {
    var showLyrics by showLyricsState
    var showUpNext by showUpNextState
    var npDragY by npDragYState
    var isNpDragging by isNpDraggingState
            val activePosInQueue = remember(queue, song.id) { queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0) }
            val totalInQueue = queue.size.coerceAtLeast(1)
            val formatBadge = remember(song.filePath) {
                val ext = song.filePath?.substringAfterLast('.', "")?.uppercase().orEmpty()
                when {
                    ext.isNotBlank() && ext.length <= 4 -> "$ext · HI"
                    else -> "OFFLINE"
                }
            }
            val previewItems = remember(queue, activePosInQueue) {
                if (queue.isEmpty()) listOf(song)
                else {
                    val start = activePosInQueue.coerceIn(0, queue.lastIndex)
                    queue.subList(start, (start + 3).coerceAtMost(queue.size))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .pointerInput(showLyrics) {
                        if (!showLyrics) {
                            detectVerticalDragGestures(
                                onDragStart = { isNpDragging = true },
                                onDragEnd = { isNpDragging = false; if (npDragY > 56.dp.toPx() || npLastDragDelta > 18.dp.toPx()) onDismiss() else npDragY = 0f },
                                onDragCancel = { isNpDragging = false; npDragY = 0f },
                                onVerticalDrag = { _, delta -> npLastDragDelta = delta; npDragY = (npDragY + delta).coerceAtLeast(0f) }
                            )
                        }
                    }
            ) {
                // 1. Swiss Top Status Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .border(1.dp, GlassBorder, RoundedCornerShape(0.dp))
                                .bounceClick(onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            ChevronDownIcon(TextPrimary, 18.dp)
                        }
                        Text(
                            text = "NOW PLAYING",
                            color = TextPrimary,
                            fontSize = AppType.Body,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .background(AccentMint)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = formatBadge,
                                color = OnAccent,
                                fontSize = AppType.Caption,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .border(1.dp, GlassBorder, RoundedCornerShape(0.dp))
                                .bounceClick(onOpenMoreSheet),
                            contentAlignment = Alignment.Center
                        ) {
                            MoreDotsIcon(TextPrimary, 16.dp)
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = GlassBorder)

                // 2. Swiss Sharp Square Cover / Lyrics Container
                var coverDragX by remember(song.id) { mutableFloatStateOf(0f) }
                val coverAnimX by animateFloatAsState(
                    targetValue = coverDragX,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    label = "SwissCoverSwipeX"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = showLyrics,
                        transitionSpec = { lyricsSwapTransform() },
                        label = "SwissArtLyrics"
                    ) { lyricsMode ->
                        if (!lyricsMode) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .aspectRatio(1f, matchHeightConstraintsFirst = true)
                                    .widthIn(max = 320.dp)
                                    .graphicsLayer {
                                        translationX = coverAnimX
                                        alpha = 1f - (abs(coverAnimX) / 900f).coerceIn(0f, 0.28f)
                                    }
                                    .border(1.dp, TextPrimary, RoundedCornerShape(0.dp))
                                    .background(SurfaceSolid)
                                    .pointerInput(song.id) {
                                        val skipThreshold = 72.dp.toPx()
                                        val maxCoverDrag = 110.dp.toPx()
                                        detectHorizontalDragGestures(
                                            onDragEnd = {
                                                if (coverDragX < -skipThreshold) {
                                                    qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onNext()
                                                } else if (coverDragX > skipThreshold) {
                                                    qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onPrev()
                                                }
                                                coverDragX = 0f
                                            },
                                            onDragCancel = { coverDragX = 0f },
                                            onHorizontalDrag = { _, delta ->
                                                coverDragX = (coverDragX + delta).coerceIn(-maxCoverDrag, maxCoverDrag)
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (song.albumArtUri != null) {
                                    AsyncImage(
                                        model = rememberArtworkRequest(song.albumArtUri),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    // Brutalist geometric placeholder inspired by Swiss reference
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(0.62f)
                                                .background(Color(0xFF111111)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(72.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFF4F3EF)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFF111111))
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(0.38f)
                                                .background(AccentMint)
                                                .padding(14.dp),
                                            contentAlignment = Alignment.BottomStart
                                        ) {
                                            Text(
                                                text = song.title.take(12).uppercase(),
                                                color = OnAccent,
                                                fontSize = AppType.Title,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = (-0.5).sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(1.dp, TextPrimary, RoundedCornerShape(0.dp))
                                    .background(SurfaceSolid),
                                contentAlignment = Alignment.Center
                            ) {
                                if (lyrics.isEmpty()) {
                                    Text(tr(R.string.no_lyrics_found), color = TextMuted, fontSize = AppType.Body, letterSpacing = 1.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
                                } else {
                                    ThemedLyricList(lyrics, activeLyricIndex, synced, onSeek, LyricStyle.SWISS)
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = GlassBorder)

                // 3. Swiss Track Info Band
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = song.title.uppercase(),
                            color = TextPrimary,
                            fontSize = AppType.Headline,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.6).sp,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee()
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${song.artist} — ${song.album}".uppercase(),
                            color = TextMuted,
                            fontSize = AppType.Label,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.noRippleClickable(onArtistClick)
                        )
                    }
                    Text(
                        text = String.format("%02d/%02d", activePosInQueue + 1, totalInQueue),
                        color = AccentMint,
                        fontSize = AppType.Body,
                        fontWeight = FontWeight.Bold,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = GlassBorder)

                // 4. Swiss Sharp Hollow Rectangular Seekbar Band
                var isDraggingSlider by remember(song.id) { mutableStateOf(false) }
                var sliderDragValue by remember(song.id) { mutableFloatStateOf(0f) }
                val playbackProgress = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                val shownProgress = if (isDraggingSlider) sliderDragValue else playbackProgress
                val shownPositionMs = if (isDraggingSlider) (sliderDragValue * durationMs).toLong() else positionMs

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .pointerInput(song.id, durationMs) {
                                detectTapGestures { offset ->
                                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSeek((frac * durationMs).toLong())
                                }
                            }
                            .pointerInput(song.id, durationMs) {
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        isDraggingSlider = true
                                        sliderDragValue = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    onDragEnd = {
                                        onSeek((sliderDragValue * durationMs).toLong())
                                        isDraggingSlider = false
                                    },
                                    onDragCancel = { isDraggingSlider = false },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        sliderDragValue = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .border(1.dp, TextPrimary, RoundedCornerShape(0.dp))
                                .padding(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(shownProgress.coerceIn(0f, 1f))
                                    .background(AccentMint)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = formatTime(shownPositionMs),
                            color = TextPrimary,
                            fontSize = AppType.Label,
                            fontWeight = FontWeight.Medium,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = formatTime(durationMs),
                            color = TextPrimary,
                            fontSize = AppType.Label,
                            fontWeight = FontWeight.Medium,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = GlassBorder)

                // 5. Swiss 3-Cell Full-Bleed Transport Controls Band
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(BgMatte)
                            .bounceClick(onPrev),
                        contentAlignment = Alignment.Center
                    ) {
                        PrevFillIcon(TextPrimary, 24.dp)
                    }
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(GlassBorder))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(TextPrimary)
                            .bounceClick(onPlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isPlaying) PauseFillIcon(BgMatte, 24.dp) else PlayFillIcon(BgMatte, 24.dp)
                    }
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(GlassBorder))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(BgMatte)
                            .bounceClick(onNext),
                        contentAlignment = Alignment.Center
                    ) {
                        NextFillIcon(TextPrimary, 24.dp)
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = GlassBorder)

                // 6. Swiss Up Next / Catalog Inline Band + Compact Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "UP NEXT / CATALOG",
                        color = TextPrimary,
                        fontSize = AppType.Caption,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        modifier = Modifier.noRippleClickable { showUpNext = true }
                    )
                    Row(
                        modifier = Modifier.height(34.dp).border(1.dp, GlassBorder, RoundedCornerShape(0.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SwissUtilCell(Modifier.size(width = 40.dp, height = 34.dp), isFavorite, onToggleFavorite) { c -> HeartOutlineIcon(c, isFavorite, 16.dp) }
                        Box(Modifier.width(1.dp).fillMaxHeight().background(GlassBorder))
                        SwissUtilCell(Modifier.size(width = 40.dp, height = 34.dp), isShuffle, onToggleShuffle) { c -> ShuffleIcon(c, 16.dp) }
                        Box(Modifier.width(1.dp).fillMaxHeight().background(GlassBorder))
                        SwissUtilCell(Modifier.size(width = 40.dp, height = 34.dp), repeatMode != Player.REPEAT_MODE_OFF, onToggleRepeat) { c ->
                            RepeatIcon(c, 16.dp, repeatMode == Player.REPEAT_MODE_ONE)
                        }
                        Box(Modifier.width(1.dp).fillMaxHeight().background(GlassBorder))
                        SwissUtilCell(Modifier.size(width = 40.dp, height = 34.dp), showLyrics, { showLyrics = !showLyrics }) { c -> LyricsMinimalIcon(c, 16.dp) }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = GlassBorder)

                previewItems.forEachIndexed { offset, item ->
                    val globalIdx = activePosInQueue + offset
                    val isCurrentRow = offset == 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isCurrentRow) TextPrimary else BgMatte)
                            .noRippleClickable {
                                if (isCurrentRow) showUpNext = true
                                else if (globalIdx in queue.indices) onQueueSongClick(globalIdx)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = String.format("%02d", globalIdx + 1),
                                color = if (isCurrentRow) AccentMint else TextMuted,
                                fontSize = AppType.Label,
                                fontWeight = FontWeight.Bold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = item.title.uppercase(),
                                color = if (isCurrentRow) BgMatte else TextPrimary,
                                fontSize = AppType.Body,
                                fontWeight = if (isCurrentRow) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = formatTime(item.durationMs),
                            color = if (isCurrentRow) BgMatte else TextMuted,
                            fontSize = AppType.Label,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = GlassBorder)
                }
            }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxScope.VinylNowPlaying(
    song: Song,
    queue: List<Song>,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    lyrics: List<LyricLine>,
    positionMs: Long,
    durationMs: Long,
    synced: Boolean,
    activeLyricIndex: Int,
    qHaptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    onSeek: (Long) -> Unit,
    onQueueSongClick: (Int) -> Unit,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onOpenMoreSheet: () -> Unit,
    onArtistClick: () -> Unit,
    onAlbumClick: () -> Unit,
    showLyricsState: MutableState<Boolean>,
    showUpNextState: MutableState<Boolean>,
    npDragYState: MutableState<Float>,
    isNpDraggingState: MutableState<Boolean>
) {
    var showLyrics by showLyricsState
    var showUpNext by showUpNextState
    var npDragY by npDragYState
    var isNpDragging by isNpDraggingState
            val activePosInQueue = remember(queue, song.id) { queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0) }
            val previewItems = remember(queue, activePosInQueue) {
                if (queue.isEmpty()) listOf(song)
                else {
                    val start = activePosInQueue.coerceIn(0, queue.lastIndex)
                    queue.subList(start, (start + 3).coerceAtMost(queue.size))
                }
            }
            val vinylTransition = rememberInfiniteTransition(label = "VinylTurntableSpin")
            val vinylAngle by vinylTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 12000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "VinylTurntableAngle"
            )
            val armAngle by animateFloatAsState(
                targetValue = if (isPlaying) 24f else 0f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
                label = "TonearmSwing"
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 10.dp)
                    .pointerInput(showLyrics) {
                        if (!showLyrics) {
                            detectVerticalDragGestures(
                                onDragStart = { isNpDragging = true },
                                onDragEnd = { isNpDragging = false; if (npDragY > 56.dp.toPx() || npLastDragDelta > 18.dp.toPx()) onDismiss() else npDragY = 0f },
                                onDragCancel = { isNpDragging = false; npDragY = 0f },
                                onVerticalDrag = { _, delta -> npLastDragDelta = delta; npDragY = (npDragY + delta).coerceAtLeast(0f) }
                            )
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Minimal Analog Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.size(38.dp).bounceClick(onDismiss), contentAlignment = Alignment.Center) {
                        ChevronDownIcon(TextMuted, 20.dp)
                    }
                    Text(
                        text = "HI-FI  33⅓  RPM",
                        color = AccentMint.copy(alpha = 0.85f),
                        fontSize = AppType.Caption,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.0.sp
                    )
                    Box(modifier = Modifier.size(38.dp).bounceClick(onOpenMoreSheet), contentAlignment = Alignment.Center) {
                        MoreDotsIcon(TextMuted, 18.dp)
                    }
                }

                Spacer(Modifier.weight(0.6f))

                // 2. Vinyl Turntable & Animated Tonearm / Lyrics
                AnimatedContent(
                    targetState = showLyrics,
                    transitionSpec = { lyricsSwapTransform() },
                    label = "VinylArtLyrics"
                ) { lyricsMode ->
                    if (!lyricsMode) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .widthIn(max = 310.dp)
                                .aspectRatio(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            // Spinning vinyl disc
                            Box(
                                modifier = Modifier
                                    .fillMaxSize(0.92f)
                                    .graphicsLayer { rotationZ = if (isPlaying) vinylAngle else 0f }
                                    .clip(CircleShape)
                                    .background(Color(0xFF141210))
                                    .border(1.5.dp, GlassBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val maxR = size.minDimension / 2f
                                    val grooveStep = maxR * 0.045f
                                    var r = maxR * 0.44f
                                    while (r < maxR * 0.96f) {
                                        drawCircle(
                                            color = Color(0xFFFFFFFF).copy(alpha = 0.045f),
                                            radius = r,
                                            style = Stroke(width = 0.9.dp.toPx())
                                        )
                                        r += grooveStep
                                    }
                                    drawArc(
                                        color = Color(0xFFD49A45).copy(alpha = 0.10f),
                                        startAngle = -60f,
                                        sweepAngle = 50f,
                                        useCenter = false,
                                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                // Warm amber center label
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize(0.39f)
                                        .clip(CircleShape)
                                        .background(AccentMint)
                                        .border(2.dp, Color(0xFF1A1613).copy(alpha = 0.35f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (song.albumArtUri != null) {
                                        AsyncImage(
                                            model = rememberArtworkRequest(song.albumArtUri),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.88f }
                                        )
                                    } else {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = song.artist.take(10).uppercase(),
                                                color = OnAccent,
                                                fontSize = AppType.Caption,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp,
                                                maxLines = 1
                                            )
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                text = "SIDE A",
                                                color = OnAccent.copy(alpha = 0.8f),
                                                fontSize = AppType.Caption,
                                                fontWeight = FontWeight.SemiBold,
                                                letterSpacing = 1.sp
                                            )
                                        }
                                    }
                                    // Center spindle hole
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF141210))
                                    )
                                }
                            }
                            // Articulated classic brass/ivory tonearm
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        transformOrigin = TransformOrigin(0.90f, 0.10f)
                                        rotationZ = armAngle
                                    }
                            ) {
                                val pivot = Offset(size.width * 0.90f, size.height * 0.10f)
                                val elbow = Offset(size.width * 0.74f, size.height * 0.34f)
                                val headshell = Offset(size.width * 0.67f, size.height * 0.42f)

                                // Pivot ring & center nut
                                drawCircle(color = AccentMint, radius = 13.dp.toPx(), center = pivot)
                                drawCircle(color = Color(0xFF1A1613), radius = 6.dp.toPx(), center = pivot)
                                // Tonearm shaft
                                drawLine(
                                    color = Color(0xFFE6DEC8),
                                    start = pivot,
                                    end = elbow,
                                    strokeWidth = 3.8.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                // Angled headshell cartridge
                                drawLine(
                                    color = AccentMint,
                                    start = elbow,
                                    end = headshell,
                                    strokeWidth = 8.dp.toPx(),
                                    cap = StrokeCap.Butt
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .widthIn(max = 310.dp)
                                .aspectRatio(1f)
                                ,
                            contentAlignment = Alignment.Center
                        ) {
                            if (lyrics.isEmpty()) {
                                Text(tr(R.string.no_lyrics_found_for_this_record), color = TextMuted, fontSize = AppType.Body, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
                            } else {
                                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
    Box(Modifier.width(36.dp).height(1.dp).background(TextMuted.copy(alpha = 0.5f)))
    Box(Modifier.weight(1f)) { ThemedLyricList(lyrics, activeLyricIndex, synced, onSeek, LyricStyle.VINYL)}
    Box(Modifier.width(36.dp).height(1.dp).background(TextMuted.copy(alpha = 0.5f)))
}
                            }
                        }
                    }
                }

                Spacer(Modifier.weight(0.6f))

                // 3. Centered Classic Vinyl Sleeve Typography
                Text(
                    text = song.album.uppercase(),
                    color = AccentMint,
                    fontSize = AppType.Caption,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.noRippleClickable(onAlbumClick)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = song.title,
                    color = TextPrimary,
                    fontSize = AppType.Display,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth().basicMarquee()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = song.artist,
                    color = TextMuted,
                    fontSize = AppType.Body,
                    fontFamily = FontFamily.Serif,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.noRippleClickable(onArtistClick)
                )

                Spacer(Modifier.height(18.dp))

                // 4. Amplifier Fader Seekbar
                var isDraggingSlider by remember(song.id) { mutableStateOf(false) }
                var sliderDragValue by remember(song.id) { mutableFloatStateOf(0f) }
                val playbackProgress = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                val shownProgress = if (isDraggingSlider) sliderDragValue else playbackProgress
                val shownPositionMs = if (isDraggingSlider) (sliderDragValue * durationMs).toLong() else positionMs

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .pointerInput(song.id, durationMs) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSeek((frac * durationMs).toLong())
                            }
                        }
                        .pointerInput(song.id, durationMs) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    isDraggingSlider = true
                                    sliderDragValue = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onDragEnd = {
                                    onSeek((sliderDragValue * durationMs).toLong())
                                    isDraggingSlider = false
                                },
                                onDragCancel = { isDraggingSlider = false },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    sliderDragValue = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(28.dp)) {
                        val cy = size.height / 2f
                        val trackW = size.width
                        val trackH = 5.dp.toPx()
                        val activeW = (shownProgress.coerceIn(0f, 1f) * trackW)

                        // Recessed track
                        drawRoundRect(
                            color = GlassBorder,
                            topLeft = Offset(0f, cy - trackH / 2f),
                            size = Size(trackW, trackH),
                            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                        )
                        // Active warm brass fill
                        if (activeW > 0f) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(AccentMint.copy(alpha = 0.7f), AccentMint)
                                ),
                                topLeft = Offset(0f, cy - trackH / 2f),
                                size = Size(activeW, trackH),
                                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                            )
                        }
                        // Rectangular analog amplifier fader thumb
                        val thumbW = 11.dp.toPx()
                        val thumbH = 22.dp.toPx()
                        val tx = activeW.coerceIn(thumbW / 2f, (trackW - thumbW / 2f).coerceAtLeast(thumbW / 2f))
                        drawRoundRect(
                            color = Color(0xFFEAE3D5),
                            topLeft = Offset(tx - thumbW / 2f, cy - thumbH / 2f),
                            size = Size(thumbW, thumbH),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                        // Dark center notch on fader thumb
                        drawLine(
                            color = Color(0xFF1A1613),
                            start = Offset(tx - thumbW * 0.30f, cy),
                            end = Offset(tx + thumbW * 0.30f, cy),
                            strokeWidth = 1.8.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = formatTime(shownPositionMs),
                        color = TextMuted,
                        fontSize = AppType.Label,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = formatTime(durationMs),
                        color = TextMuted,
                        fontSize = AppType.Label,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }

                Spacer(Modifier.height(16.dp))

                // 5. Classic Round Brass Transport Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(SurfaceSolid)
                            .border(1.dp, GlassBorder, CircleShape)
                            .bounceClick(onPrev),
                        contentAlignment = Alignment.Center
                    ) {
                        PrevFillIcon(TextPrimary, 20.dp)
                    }
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(blendColors(AccentMint, Color.White, 0.2f), AccentMint)
                                )
                            )
                            .bounceClick(onPlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isPlaying) PauseFillIcon(OnAccent, 26.dp) else PlayFillIcon(OnAccent, 26.dp)
                    }
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(SurfaceSolid)
                            .border(1.dp, GlassBorder, CircleShape)
                            .bounceClick(onNext),
                        contentAlignment = Alignment.Center
                    ) {
                        NextFillIcon(TextPrimary, 20.dp)
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Compact utility strip (Favorite / Shuffle / Repeat / Lyrics / Queue)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(34.dp).bounceClick(onToggleFavorite).clip(CircleShape).background(if (isFavorite) AccentMint.copy(alpha = 0.14f) else SurfaceSolid).border(1.dp, if (isFavorite) AccentMint else GlassBorder, CircleShape), contentAlignment = Alignment.Center) {
                        HeartOutlineIcon(if (isFavorite) AccentMint else TextMuted, isFavorite, 18.dp)
                    }
                    Box(modifier = Modifier.size(34.dp).bounceClick(onToggleShuffle).clip(CircleShape).background(if (isShuffle) AccentMint.copy(alpha = 0.14f) else SurfaceSolid).border(1.dp, if (isShuffle) AccentMint else GlassBorder, CircleShape), contentAlignment = Alignment.Center) {
                        ShuffleIcon(if (isShuffle) AccentMint else TextMuted, 18.dp)
                    }
                    Box(modifier = Modifier.size(34.dp).bounceClick(onToggleRepeat).clip(CircleShape).background(if (repeatMode != Player.REPEAT_MODE_OFF) AccentMint.copy(alpha = 0.14f) else SurfaceSolid).border(1.dp, if (repeatMode != Player.REPEAT_MODE_OFF) AccentMint else GlassBorder, CircleShape), contentAlignment = Alignment.Center) {
                        RepeatIcon(if (repeatMode != Player.REPEAT_MODE_OFF) AccentMint else TextMuted, 18.dp, repeatMode == Player.REPEAT_MODE_ONE)
                    }
                    Box(modifier = Modifier.size(34.dp).bounceClick { showLyrics = !showLyrics }.clip(CircleShape).background(if (showLyrics) AccentMint.copy(alpha = 0.14f) else SurfaceSolid).border(1.dp, if (showLyrics) AccentMint else GlassBorder, CircleShape), contentAlignment = Alignment.Center) {
                        LyricsMinimalIcon(if (showLyrics) AccentMint else TextMuted, 18.dp)
                    }
                    Box(modifier = Modifier.size(34.dp).bounceClick { showUpNext = true }.clip(CircleShape).background(if (showUpNext) AccentMint.copy(alpha = 0.14f) else SurfaceSolid).border(1.dp, if (showUpNext) AccentMint else GlassBorder, CircleShape), contentAlignment = Alignment.Center) {
                        QueueMinimalIcon(if (showUpNext) AccentMint else TextMuted, 18.dp)
                    }
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(thickness = 1.dp, color = GlassBorder)

                // 6. Side A Vinyl Tracklist Preview
                previewItems.forEachIndexed { offset, item ->
                    val globalIdx = activePosInQueue + offset
                    val isCurrentRow = offset == 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .noRippleClickable {
                                if (isCurrentRow) showUpNext = true
                                else if (globalIdx in queue.indices) onQueueSongClick(globalIdx)
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "A${globalIdx + 1}.  ${item.title}",
                            color = if (isCurrentRow) AccentMint else TextMuted,
                            fontSize = AppType.Body,
                            fontWeight = if (isCurrentRow) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Text(
                            text = formatTime(item.durationMs),
                            color = if (isCurrentRow) AccentMint else TextMuted.copy(alpha = 0.75f),
                            fontSize = AppType.Label,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxScope.ExpressiveNowPlaying(
    song: Song,
    sourceName: String,
    queue: List<Song>,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    lyrics: List<LyricLine>,
    sleepTimerActive: Boolean,
    positionMs: Long,
    durationMs: Long,
    synced: Boolean,
    activeLyricIndex: Int,
    qHaptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onOpenMoreSheet: () -> Unit,
    onArtistClick: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    showLyricsState: MutableState<Boolean>,
    showUpNextState: MutableState<Boolean>,
    npDragYState: MutableState<Float>,
    isNpDraggingState: MutableState<Boolean>
) {
    var showLyrics by showLyricsState
    var showUpNext by showUpNextState
    var npDragY by npDragYState
    var isNpDragging by isNpDraggingState
    // Cover dibatasi juga oleh tinggi layar agar jarak di sekitarnya tetap terjaga
    val coverMaxSize = minOf(304f, LocalConfiguration.current.screenHeightDp * 0.36f).dp
    // Latar halaman yang sebenarnya (sama dengan Box utama), lalu nada permukaan yang kontras terhadapnya
    val tonalSurface = SurfaceElevated
            val activePosInQueue = remember(queue, song.id) { queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0) }
            val totalInQueue = queue.size.coerceAtLeast(1)
            var playPressed by remember { mutableStateOf(false) }
            val playBtnCorner by animateDpAsState(
                targetValue = if (isPlaying) 24.dp else 44.dp,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "M3ePlayMorph"
            )
            val playPressMorph by animateFloatAsState(
                targetValue = if (playPressed) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                label = "M3ePlayPressMorph"
            )
            val playShownCorner = androidx.compose.ui.unit.lerp(playBtnCorner, 16.dp, playPressMorph)
            val coverScale by animateFloatAsState(
                targetValue = if (isPlaying) 1f else 0.93f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                label = "M3eCoverScale"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgMatte)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 22.dp, vertical = 16.dp)
                        .pointerInput(showLyrics) {
                            if (!showLyrics) {
                                detectVerticalDragGestures(
                                    onDragStart = { isNpDragging = true },
                                    onDragEnd = { isNpDragging = false; if (npDragY > 56.dp.toPx() || npLastDragDelta > 18.dp.toPx()) onDismiss() else npDragY = 0f },
                                    onDragCancel = { isNpDragging = false; npDragY = 0f },
                                    onVerticalDrag = { _, delta -> npLastDragDelta = delta; npDragY = (npDragY + delta).coerceAtLeast(0f) }
                                )
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 1. M3E Tonal Pill Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(tonalSurface)
                                .bounceClick(onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            ChevronDownIcon(TextPrimary, 20.dp)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(PrimaryContainer)
                                .noRippleClickable { if (sleepTimerActive) onOpenSleepTimer() }
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = sourceName.ifBlank { tr(R.string.now_playing) },
                                color = TextPrimary,
                                fontSize = AppType.Label,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${activePosInQueue + 1}/$totalInQueue",
                                color = TextPrimary,
                                fontSize = AppType.Caption,
                                fontWeight = FontWeight.SemiBold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                            if (sleepTimerActive) {
                                SleepTimerIcon(TextPrimary, 14.dp)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(tonalSurface)
                                .bounceClick(onOpenMoreSheet),
                            contentAlignment = Alignment.Center
                        ) {
                            MoreDotsIcon(TextPrimary, 18.dp)
                        }
                    }

                    Spacer(Modifier.weight(1f).heightIn(min = 20.dp))

                    // 2. M3E Organic Morphing Cover Art / Borderless Tonal Lyrics
                    var coverDragX by remember(song.id) { mutableFloatStateOf(0f) }
                    val coverAnimX by animateFloatAsState(
                        targetValue = coverDragX,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "M3eCoverSwipeX"
                    )
                    AnimatedContent(
                        targetState = showLyrics,
                        transitionSpec = { lyricsSwapTransform() },
                        label = "M3eArtLyrics"
                    ) { lyricsMode ->
                        if (!lyricsMode) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.84f)
                                    .widthIn(max = coverMaxSize)
                                    .aspectRatio(1f)
                                    .graphicsLayer {
                                        translationX = coverAnimX
                                        scaleX = coverScale
                                        scaleY = coverScale
                                        rotationZ = (coverAnimX / 55f).coerceIn(-4f, 4f)
                                        alpha = 1f - (abs(coverAnimX) / 900f).coerceIn(0f, 0.28f)
                                    }
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(PrimaryContainer)
                                    .pointerInput(song.id) {
                                        val skipThreshold = 72.dp.toPx()
                                        val maxCoverDrag = 110.dp.toPx()
                                        detectHorizontalDragGestures(
                                            onDragEnd = {
                                                if (coverDragX < -skipThreshold) {
                                                    qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onNext()
                                                } else if (coverDragX > skipThreshold) {
                                                    qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onPrev()
                                                }
                                                coverDragX = 0f
                                            },
                                            onDragCancel = { coverDragX = 0f },
                                            onHorizontalDrag = { _, delta ->
                                                coverDragX = (coverDragX + delta).coerceIn(-maxCoverDrag, maxCoverDrag)
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (song.albumArtUri != null) {
                                    AsyncImage(
                                        model = rememberArtworkRequest(song.albumArtUri),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    DynamicCoverPlaceholder(seedText = song.title, modifier = Modifier.fillMaxSize(), iconSize = 72.dp)
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .widthIn(max = 348.dp)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(32.dp))
                                    .background(SurfaceContainerLow.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (lyrics.isEmpty()) {
                                    Text(tr(R.string.no_lyrics_found_for_this_song), color = TextMuted, fontSize = AppType.BodyLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
                                } else {
                                    ThemedLyricList(lyrics, activeLyricIndex, synced, onSeek, LyricStyle.M3)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f).heightIn(min = 20.dp))

                    // 3. Judul & artis di tengah
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = song.title,
                            color = TextPrimary,
                            fontSize = AppType.Display,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = song.artist,
                            color = TextPrimary.copy(alpha = 0.9f),
                            fontSize = AppType.BodyLarge,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().noRippleClickable(onArtistClick)
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    // 4. Progress bar gaya referensi: track tebal, thumb vertikal, sisa waktu di kanan
                    var isDraggingSlider by remember(song.id) { mutableStateOf(false) }
                    var sliderDragValue by remember(song.id) { mutableFloatStateOf(0f) }
                    val playbackProgress = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                    val shownProgress = if (isDraggingSlider) sliderDragValue else playbackProgress
                    val shownPositionMs = if (isDraggingSlider) (sliderDragValue * durationMs).toLong() else positionMs

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .height(36.dp)
                            .pointerInput(song.id, durationMs) {
                                detectTapGestures { offset ->
                                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSeek((frac * durationMs).toLong())
                                }
                            }
                            .pointerInput(song.id, durationMs) {
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        isDraggingSlider = true
                                        sliderDragValue = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    onDragEnd = {
                                        onSeek((sliderDragValue * durationMs).toLong())
                                        isDraggingSlider = false
                                    },
                                    onDragCancel = { isDraggingSlider = false },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        sliderDragValue = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxWidth().height(32.dp)) {
                            val cy = size.height / 2f
                            val trackW = size.width
                            val trackH = 14.dp.toPx()
                            val thumbW = 4.dp.toPx()
                            val thumbH = 40.dp.toPx()
                            val gap = 5.dp.toPx()
                            val activeW = shownProgress.coerceIn(0f, 1f) * trackW
                            val thumbX = activeW.coerceIn(thumbW / 2f, (trackW - thumbW / 2f).coerceAtLeast(thumbW / 2f))
                            val radius = CornerRadius(trackH / 2f, trackH / 2f)

                            // Track sisa (terang): dimulai setelah celah di kanan thumb
                            val remainingStart = (thumbX + thumbW / 2f + gap).coerceAtMost(trackW)
                            if (remainingStart < trackW) {
                                drawRoundRect(
                                    color = SurfaceElevated,
                                    topLeft = Offset(remainingStart, cy - trackH / 2f),
                                    size = Size(trackW - remainingStart, trackH),
                                    cornerRadius = radius
                                )
                            }
                            // Bagian terputar (gelap), berhenti sebelum thumb dengan celah
                            val playedEnd = (thumbX - thumbW / 2f - gap).coerceAtLeast(0f)
                            if (playedEnd > 0f) {
                                drawRoundRect(
                                    color = AccentMint,
                                    topLeft = Offset(0f, cy - trackH / 2f),
                                    size = Size(playedEnd, trackH),
                                    cornerRadius = radius
                                )
                            }
                            // Titik akhir pada bagian sisa, seperti referensi
                            if (remainingStart < trackW - 8.dp.toPx()) {
                                drawCircle(
                                    color = AccentMint,
                                    radius = 3.dp.toPx(),
                                    center = Offset(trackW - 6.dp.toPx(), cy)
                                )
                            }
                            // Thumb vertikal
                            drawRoundRect(
                                color = AccentMint,
                                topLeft = Offset(thumbX - thumbW / 2f, cy - thumbH / 2f),
                                size = Size(thumbW, thumbH),
                                cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatTime(shownPositionMs),
                            color = TextMuted,
                            fontSize = AppType.Label,
                            fontWeight = FontWeight.SemiBold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = "-" + formatTime((durationMs - shownPositionMs).coerceAtLeast(0L)),
                            color = TextMuted,
                            fontSize = AppType.Label,
                            fontWeight = FontWeight.SemiBold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    // 5. Transport: previous - play - next (tonal untuk prev/next, primer untuk play)
                    Row(
                        modifier = Modifier.fillMaxWidth().height(84.dp).padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(28.dp))
                                .background(tonalSurface)
                                .bounceClick(onPrev),
                            contentAlignment = Alignment.Center
                        ) {
                            PrevFillIcon(TextPrimary, 26.dp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1.35f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(playShownCorner))
                                .background(AccentMint)
                                .bounceClickPressable(onPlayPause, { playPressed = it }),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = isPlaying,
                                transitionSpec = {
                                    (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(150))) togetherWith
                                        (scaleOut(tween(110)) + fadeOut(tween(110)))
                                },
                                label = "M3ePlayPauseMorph"
                            ) { playing ->
                                if (playing) PauseFillIcon(OnAccent, 30.dp) else PlayFillIcon(OnAccent, 30.dp)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(28.dp))
                                .background(tonalSurface)
                                .bounceClick(onNext),
                            contentAlignment = Alignment.Center
                        ) {
                            NextFillIcon(TextPrimary, 26.dp)
                        }
                    }

                    // 6. Shuffle & repeat sebagai pill tonal
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val repeatOn = repeatMode != Player.REPEAT_MODE_OFF
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(28.dp))
                                .background(if (isShuffle) AccentMint else tonalSurface)
                                .bounceClick(onToggleShuffle),
                            contentAlignment = Alignment.Center
                        ) {
                            ShuffleIcon(if (isShuffle) OnAccent else TextMuted, 22.dp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(28.dp))
                                .background(if (repeatOn) AccentMint else tonalSurface)
                                .bounceClick(onToggleRepeat),
                            contentAlignment = Alignment.Center
                        ) {
                            RepeatIcon(if (repeatOn) OnAccent else TextMuted, 22.dp, repeatMode == Player.REPEAT_MODE_ONE)
                        }
                    }

                    // 7. Balok bawah: like, tambah playlist, lirik, antrean
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(SurfaceSolid)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .bounceClick(onToggleFavorite),
                            contentAlignment = Alignment.Center
                        ) {
                            HeartOutlineIcon(if (isFavorite) AccentMint else TextMuted, isFavorite, 21.dp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .bounceClick(onAddToPlaylistClick),
                            contentAlignment = Alignment.Center
                        ) {
                            PlusIcon(TextMuted, 21.dp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .bounceClick { showLyrics = !showLyrics },
                            contentAlignment = Alignment.Center
                        ) {
                            LyricsMinimalIcon(if (showLyrics) AccentMint else TextMuted, 21.dp)
                            if (showLyrics) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(4.dp).clip(CircleShape).background(AccentMint))
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .bounceClick { showUpNext = true },
                            contentAlignment = Alignment.Center
                        ) {
                            QueueMinimalIcon(if (showUpNext) AccentMint else TextMuted, 21.dp)
                            if (showUpNext) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(4.dp).clip(CircleShape).background(AccentMint))
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                }
            }
}

// ===== Tema Terminal CRT =====
private val TermBg = Color(0xFF060A07)
private val TermCard = Color(0xFF0A0F0B)
private val TermGreen = Color(0xFF7CFF8A)
private val TermDim = Color(0xFF7CFF8A).copy(alpha = 0.45f)

private fun formatClock(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(total / 60, total % 60)
}

@Composable
private fun TermBox(label: String, filled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(48.dp)
            .border(1.dp, TermGreen)
            .background(if (filled) TermGreen.copy(alpha = 0.14f) else Color.Transparent)
            .noRippleClickable(onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = TermGreen, fontFamily = PlexMonoFamily, fontSize = AppType.Body, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxScope.TerminalNowPlaying(
    song: Song,
    sourceName: String,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    lyrics: List<LyricLine>,
    sleepTimerActive: Boolean,
    positionMs: Long,
    durationMs: Long,
    synced: Boolean,
    activeLyricIndex: Int,
    qHaptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onOpenMoreSheet: () -> Unit,
    onArtistClick: () -> Unit,
    onAlbumClick: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    showLyricsState: MutableState<Boolean>,
    showUpNextState: MutableState<Boolean>,
    npDragYState: MutableState<Float>,
    isNpDraggingState: MutableState<Boolean>
) {
    var showUpNext by showUpNextState
    val cursor by rememberInfiniteTransition(label = "term_cursor").animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(animation = tween(500), repeatMode = RepeatMode.Reverse),
        label = "term_blink"
    )
    val frac = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val cIdx = activeLyricIndex.coerceIn(0, (lyrics.size - 1).coerceAtLeast(0))
    val mono = PlexMonoFamily

    Box(
        Modifier
            .fillMaxSize()
            .background(TermBg)
            .drawWithCache {
                // Scanline dibangun sekali per ukuran layar
                val step = 4.dp.toPx()
                val path = Path()
                var y = 0f
                while (y < size.height) {
                    path.moveTo(0f, y)
                    path.lineTo(size.width, y)
                    y += step
                }
                onDrawWithContent {
                    drawContent()
                    drawPath(path, Color.Black.copy(alpha = 0.35f), style = Stroke(width = 1f))
                }
            }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp)
                .border(1.dp, TermDim, RoundedCornerShape(20.dp))
                .background(TermCard, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            // Header meta
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "02 · SYS://AUDIO_TERM.EXE",
                    color = TermGreen,
                    fontFamily = mono,
                    fontSize = AppType.Caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(if (isPlaying) "[STATUS: PLAYING]" else "[STATUS: PAUSED]", color = TermGreen, fontFamily = mono, fontSize = AppType.Caption)
                Spacer(Modifier.width(12.dp))
                Text("[X]", color = TermGreen, fontFamily = mono, fontSize = AppType.Caption, modifier = Modifier.noRippleClickable(onDismiss))
                Spacer(Modifier.width(12.dp))
                Text("[...]", color = TermGreen, fontFamily = mono, fontSize = AppType.Caption, modifier = Modifier.noRippleClickable(onOpenMoreSheet))
            }
            Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(1.dp).background(TermDim))

            // Info lagu + artwork
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text("> NOW_PLAYING:", color = TermDim, fontFamily = mono, fontSize = AppType.Caption)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            song.title,
                            color = TermGreen,
                            fontFamily = mono,
                            fontSize = AppType.Headline,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            "_",
                            color = TermGreen,
                            fontFamily = mono,
                            fontSize = AppType.Headline,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.graphicsLayer { alpha = cursor }
                        )
                    }
                    Text(
                        "ARTIST=\"" + song.artist + "\" |",
                        color = TermDim,
                        fontFamily = mono,
                        fontSize = AppType.Label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp).noRippleClickable(onArtistClick)
                    )
                    Text(
                        "ALBUM=\"" + song.album + "\"",
                        color = TermDim,
                        fontFamily = mono,
                        fontSize = AppType.Label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.noRippleClickable(onAlbumClick)
                    )
                }
                Spacer(Modifier.width(12.dp))
                song.albumArtUri?.let { uri ->
                    AsyncImage(
                        model = rememberArtworkRequest(uri, targetSize = 240.dp),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(72.dp).border(1.dp, TermGreen)
                    )
                }
            }

            // Log lirik dengan timestamp dalam kotak
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .border(1.dp, TermDim, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                if (lyrics.isEmpty()) {
                    Text(tr(R.string.no_lyrics_available), color = TermDim, fontFamily = mono, fontSize = AppType.Body, modifier = Modifier.align(Alignment.Center))
                } else {
                    ThemedLyricList(lyrics, activeLyricIndex, synced, onSeek, LyricStyle.TERMINAL)
                }
            }

            // Progress bar dalam bingkai
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .border(1.dp, TermGreen)
                    .padding(3.dp)
                    .pointerInput(song.id, durationMs) {
                        detectTapGestures { o ->
                            val f = o.x / size.width.coerceAtLeast(1)
                            onSeek((f * durationMs.toFloat()).toLong())
                        }
                    }
            ) {
                Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(TermGreen))
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text("POS: " + formatClock(positionMs), color = TermDim, fontFamily = mono, fontSize = AppType.Caption)
                Spacer(Modifier.weight(1f))
                Text("LEN: " + formatClock(durationMs), color = TermDim, fontFamily = mono, fontSize = AppType.Caption)
            }

            // Transport dalam kotak
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TermBox("[<< PREV]", false, onPrev, Modifier.weight(1f))
                TermBox(if (isPlaying) "[ || ]" else "[> PLAY]", true, onPlayPause, Modifier.weight(1f))
                TermBox("[NEXT >>]", false, onNext, Modifier.weight(1f))
            }

            // Utilitas
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val repeatOn = repeatMode != Player.REPEAT_MODE_OFF
                Text(if (isShuffle) "[SHF:1]" else "[SHF]", color = if (isShuffle) TermGreen else TermDim, fontFamily = mono, fontSize = AppType.Label, modifier = Modifier.noRippleClickable(onToggleShuffle))
                Text(if (isFavorite) "[FAV:1]" else "[FAV]", color = if (isFavorite) TermGreen else TermDim, fontFamily = mono, fontSize = AppType.Label, modifier = Modifier.noRippleClickable(onToggleFavorite))
                Text("[+PL]", color = TermDim, fontFamily = mono, fontSize = AppType.Label, modifier = Modifier.noRippleClickable(onAddToPlaylistClick))
                Text(if (repeatOn) "[RPT:1]" else "[RPT]", color = if (repeatOn) TermGreen else TermDim, fontFamily = mono, fontSize = AppType.Label, modifier = Modifier.noRippleClickable(onToggleRepeat))
            }

            Text(
                "> UP_NEXT  ^",
                color = TermGreen,
                fontFamily = mono,
                fontSize = AppType.Body,
                modifier = Modifier.padding(top = 12.dp).fillMaxWidth().noRippleClickable { showUpNext = true }
            )
        }
    }
}

// ===== Tema Blueprint =====
private val BpBg = Color(0xFF0B2A4A)
private val BpLine = Color.White.copy(alpha = 0.85f)
private val BpDim = Color.White.copy(alpha = 0.55f)
private val BpAccent = Color(0xFFF5B841)

@Composable
private fun BpButton(label: String, filled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, compact: Boolean = false) {
    Box(
        modifier
            .height(if (compact) 34.dp else 44.dp)
            .border(1.dp, BpLine, RoundedCornerShape(0.dp))
            .background(if (filled) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .noRippleClickable(onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = Color.White,
            fontFamily = PlexMonoFamily,
            fontSize = if (compact) AppType.Caption else AppType.Label,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxScope.BlueprintNowPlaying(
    song: Song,
    sourceName: String,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    lyrics: List<LyricLine>,
    sleepTimerActive: Boolean,
    positionMs: Long,
    durationMs: Long,
    synced: Boolean,
    activeLyricIndex: Int,
    qHaptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onOpenMoreSheet: () -> Unit,
    onArtistClick: () -> Unit,
    onAlbumClick: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    showLyricsState: MutableState<Boolean>,
    showUpNextState: MutableState<Boolean>,
    npDragYState: MutableState<Float>,
    isNpDraggingState: MutableState<Boolean>
) {
    var showLyrics by showLyricsState
    var showUpNext by showUpNextState
    val frac = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val cIdx = activeLyricIndex.coerceIn(0, (lyrics.size - 1).coerceAtLeast(0))
    val mono = PlexMonoFamily
    val currentLine = if (synced && lyrics.isNotEmpty()) lyrics[cIdx].text else "—"

    Box(
        Modifier
            .fillMaxSize()
            .background(BpBg)
            .drawWithCache {
                // Grid tipis dibangun sekali per ukuran layar
                val step = 24.dp.toPx()
                val path = Path()
                var x = 0f
                while (x <= size.width) { path.moveTo(x, 0f); path.lineTo(x, size.height); x += step }
                var y = 0f
                while (y <= size.height) { path.moveTo(0f, y); path.lineTo(size.width, y); y += step }
                onDrawBehind {
                    drawPath(path, Color.White.copy(alpha = 0.08f), style = Stroke(width = 1f))
                }
            }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Header
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "FIG. 06 · AUDIO_SPEC",
                    color = BpDim,
                    fontFamily = mono,
                    fontSize = AppType.Caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text("REV. 2.4", color = BpDim, fontFamily = mono, fontSize = AppType.Caption)
                Spacer(Modifier.width(12.dp))
                Text("[X]", color = BpLine, fontFamily = mono, fontSize = AppType.Label, modifier = Modifier.noRippleClickable(onDismiss))
                Spacer(Modifier.width(12.dp))
                Text("[...]", color = BpLine, fontFamily = mono, fontSize = AppType.Label, modifier = Modifier.noRippleClickable(onOpenMoreSheet))
            }
            Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(1.dp).background(BpDim))

            // Cover bingkai putus-putus + info
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier
                        .size(108.dp)
                        .drawBehind {
                            drawRect(
                                BpLine,
                                style = Stroke(width = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)))
                            )
                        }
                        .padding(6.dp)
                ) {
                    song.albumArtUri?.let { uri ->
                        AsyncImage(
                            model = rememberArtworkRequest(uri, targetSize = 240.dp),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("OBJ_TITLE:", color = BpDim, fontFamily = mono, fontSize = AppType.Caption)
                    Text(
                        song.title,
                        color = Color.White,
                        fontFamily = mono,
                        fontSize = AppType.Title,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        song.artist + " // " + song.album,
                        color = BpDim,
                        fontFamily = mono,
                        fontSize = AppType.Caption,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp).noRippleClickable(onArtistClick)
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.fillMaxWidth().border(1.dp, BpDim).padding(8.dp)) {
                        Text(
                            "REF: \"" + currentLine + "\"",
                            color = BpLine,
                            fontFamily = mono,
                            fontSize = AppType.Caption,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Lirik (opsional, lewat tombol LYRICS)
            Spacer(Modifier.height(12.dp))
            Box(Modifier.weight(1f).fillMaxWidth().padding(top = 6.dp, bottom = 10.dp)) {
                if (showLyrics) {
                    if (lyrics.isEmpty()) {
                        Text(tr(R.string.no_lyrics), color = BpDim, fontFamily = mono, fontSize = AppType.Label, modifier = Modifier.align(Alignment.Center))
                    } else {
                        ThemedLyricList(lyrics, activeLyricIndex, synced, onSeek, LyricStyle.BLUEPRINT)
                    }
                }
            }

            // Seekbar bersegmen dengan label persen
            Row(Modifier.fillMaxWidth()) {
                Text("00:00", color = BpDim, fontFamily = mono, fontSize = AppType.Caption)
                Spacer(Modifier.weight(1f))
                Text("25%", color = BpDim, fontFamily = mono, fontSize = AppType.Caption)
                Spacer(Modifier.weight(1f))
                Text("50%", color = BpDim, fontFamily = mono, fontSize = AppType.Caption)
                Spacer(Modifier.weight(1f))
                Text("75%", color = BpDim, fontFamily = mono, fontSize = AppType.Caption)
                Spacer(Modifier.weight(1f))
                Text(formatClock(durationMs), color = BpDim, fontFamily = mono, fontSize = AppType.Caption)
            }
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .padding(top = 4.dp)
                    .pointerInput(song.id, durationMs) {
                        detectTapGestures { o ->
                            val f = o.x / size.width.coerceAtLeast(1)
                            onSeek((f * durationMs.toFloat()).toLong())
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val segs = 6
                val segW = w / segs
                drawRect(BpLine, style = Stroke(width = 1f))
                drawRect(Color.White.copy(alpha = 0.18f), size = size.copy(width = w * frac))
                for (s in 1 until segs) {
                    drawLine(BpLine, Offset(s * segW, 0f), Offset(s * segW, h), strokeWidth = 1f)
                }
                for (s in 0 until segs) {
                    for (t in 1..4) {
                        val tx = s * segW + t * segW / 5f
                        drawLine(BpDim, Offset(tx, h * 0.6f), Offset(tx, h), strokeWidth = 1f)
                    }
                }
                val cx = w * frac
                drawLine(BpAccent, Offset(cx, 0f), Offset(cx, h), strokeWidth = 2f)
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text("CURSOR: " + formatClock(positionMs), color = BpLine, fontFamily = mono, fontSize = AppType.Caption)
                Spacer(Modifier.weight(1f))
                Text("DIM: " + (durationMs / 1000) + "s", color = BpDim, fontFamily = mono, fontSize = AppType.Caption)
            }

            // Transport kotak
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BpButton("< PREV", false, onPrev, Modifier.weight(1f))
                BpButton(if (isPlaying) "PAUSE" else "PLAY", true, onPlayPause, Modifier.weight(1f))
                BpButton("NEXT >", false, onNext, Modifier.weight(1f))
            }

            // Pill utilitas
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BpButton("[LIKE]", isFavorite, onToggleFavorite, Modifier.weight(1f), compact = true)
                BpButton("[LYRICS]", showLyrics, { showLyrics = !showLyrics }, Modifier.weight(1f), compact = true)
                BpButton("[+LIST]", false, onAddToPlaylistClick, Modifier.weight(1f), compact = true)
                BpButton("[SHF]", isShuffle, onToggleShuffle, Modifier.weight(1f), compact = true)
                BpButton(if (repeatMode == Player.REPEAT_MODE_ONE) "[RPT 1]" else "[RPT]", repeatMode != Player.REPEAT_MODE_OFF, onToggleRepeat, Modifier.weight(1f), compact = true)
            }

            // Footer Up Next
            Spacer(Modifier.height(14.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .noRippleClickable { showUpNext = true }
                    .padding(bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(BpDim))
                Spacer(Modifier.height(8.dp))
                Text("UP NEXT  ^", color = BpLine, fontFamily = mono, fontSize = AppType.Caption, letterSpacing = 1.sp)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxScope.DefaultNowPlaying(
    song: Song,
    sourceName: String,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    lyrics: List<LyricLine>,
    sleepTimerActive: Boolean,
    positionMs: Long,
    durationMs: Long,
    synced: Boolean,
    activeLyricIndex: Int,
    qHaptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onOpenMoreSheet: () -> Unit,
    onArtistClick: () -> Unit,
    onAlbumClick: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    showLyricsState: MutableState<Boolean>,
    showUpNextState: MutableState<Boolean>,
    npDragYState: MutableState<Float>,
    isNpDraggingState: MutableState<Boolean>
) {
    var showLyrics by showLyricsState
    var showUpNext by showUpNextState
    var npDragY by npDragYState
    var isNpDragging by isNpDraggingState

        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(showLyrics) {
                        if (!showLyrics) {
                            detectVerticalDragGestures(
                                onDragStart = { isNpDragging = true },
                                onDragEnd = { isNpDragging = false; if (npDragY > 56.dp.toPx() || npLastDragDelta > 18.dp.toPx()) onDismiss() else npDragY = 0f },
                                onDragCancel = { isNpDragging = false; npDragY = 0f },
                                onVerticalDrag = { _, delta -> npLastDragDelta = delta; npDragY = (npDragY + delta).coerceAtLeast(0f) }
                            )
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.size(44.dp).npSurface(CircleShape, 22.dp).bounceClick(onDismiss), contentAlignment = Alignment.Center) {
                        ChevronDownIcon(TextPrimary, 22.dp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(sourceName, color = TextMuted, fontSize = AppType.Body, fontWeight = FontWeight.Medium, maxLines = 1)
                        if (sleepTimerActive) {
                            Box(modifier = Modifier.noRippleClickable(onOpenSleepTimer)) {
                                SleepTimerIcon(TextPrimary, 15.dp)
                            }
                        }
                    }
                    Box(modifier = Modifier.size(44.dp).npSurface(CircleShape, 22.dp).bounceClick(onOpenMoreSheet), contentAlignment = Alignment.Center) {
                        MoreDotsIcon(TextPrimary, 20.dp)
                    }
                }

                Spacer(Modifier.weight(1f))

                var coverDragX by remember(song.id) { mutableFloatStateOf(0f) }
                val coverAnimX by animateFloatAsState(
                    targetValue = coverDragX,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    label = "CoverSwipeX"
                )
                AnimatedContent(targetState = showLyrics, transitionSpec = { lyricsSwapTransform() }, label = "ArtLyrics") { lyricsMode ->
                    if (!lyricsMode) {
                        BreathingCoverArt(
                            trackKey = song.id,
                            isPlaying = isPlaying,
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .widthIn(max = 360.dp)
                                .aspectRatio(1f)
                                .onGloballyPositioned { npMorph.coverBounds = it.boundsInRoot() }
                                .graphicsLayer { alpha = if (npMorph.progress.value >= 0.98f) 1f else 0f }
                                .graphicsLayer {
                                    translationX = coverAnimX
                                    rotationZ = (coverAnimX / 48f).coerceIn(-4f, 4f)
                                    alpha = 1f - (abs(coverAnimX) / 900f).coerceIn(0f, 0.28f)
                                }
                                .pointerInput(song.id) {
                                    val skipThreshold = 72.dp.toPx()
                                    val maxCoverDrag = 110.dp.toPx()
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            if (coverDragX < -skipThreshold) {
                                                qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onNext()
                                            } else if (coverDragX > skipThreshold) {
                                                qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onPrev()
                                            }
                                            coverDragX = 0f
                                        },
                                        onDragCancel = { coverDragX = 0f },
                                        onHorizontalDrag = { _, delta ->
                                            coverDragX = (coverDragX + delta).coerceIn(-maxCoverDrag, maxCoverDrag)
                                        }
                                    )
                                }
                        ) { _ ->
                            if (VinylEnabled) {
                                val vinylTransition = rememberInfiniteTransition(label = "VinylSpin")
                                val vinylAngle by vinylTransition.animateFloat(
                                    initialValue = 0f,
                                    targetValue = 360f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(durationMillis = 12000, easing = LinearEasing),
                                        repeatMode = RepeatMode.Restart
                                    ),
                                    label = "VinylAngle"
                                )
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize(0.96f)
                                            .graphicsLayer { rotationZ = if (isPlaying) vinylAngle else 0f }
                                            .clip(CircleShape)
                                            .background(Color(0xFF12100E))
                                            .border(2.dp, GlassBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val maxR = size.minDimension / 2f
                                            val rings = listOf(0.92f, 0.84f, 0.76f, 0.68f, 0.60f, 0.52f)
                                            rings.forEach { frac ->
                                                drawCircle(
                                                    color = Color(0xFFFFFFFF).copy(alpha = 0.055f),
                                                    radius = maxR * frac,
                                                    style = Stroke(width = 1.dp.toPx())
                                                )
                                            }
                                            drawArc(
                                                color = Color(0xFFFFFFFF).copy(alpha = 0.08f),
                                                startAngle = -55f,
                                                sweepAngle = 48f,
                                                useCenter = false,
                                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize(0.46f)
                                                .clip(CircleShape)
                                                .border(2.dp, AccentMint.copy(alpha = 0.65f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (song.albumArtUri != null) {
                                                AsyncImage(
                                                    model = rememberArtworkRequest(song.albumArtUri),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                DynamicCoverPlaceholder(seedText = song.title, modifier = Modifier.fillMaxSize(), iconSize = 36.dp)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(BgMatte)
                                                    .border(1.5.dp, AccentMint, CircleShape)
                                            )
                                        }
                                    }
                                    // Minimal brushed-brass tonearm indicator
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val pivot = Offset(size.width * 0.90f, size.height * 0.10f)
                                        val tip = if (isPlaying) Offset(size.width * 0.72f, size.height * 0.42f)
                                        else Offset(size.width * 0.92f, size.height * 0.44f)
                                        drawLine(
                                            color = AccentMint,
                                            start = pivot,
                                            end = tip,
                                            strokeWidth = 3.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                        drawCircle(color = AccentMint, radius = 6.dp.toPx(), center = pivot)
                                        drawCircle(color = TextPrimary, radius = 3.dp.toPx(), center = tip)
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize()
                                        .let {
                                            if (NeuEnabled) it.neumorphicSurface(NeuSurfaceType.FLAT, cornerRadius = AppRadius.thumbLg, offset = 8.dp)
                                            else if (SwissEnabled) it.clip(RoundedCornerShape(0.dp)).background(SurfaceSolid).border(1.dp, GlassBorder, RoundedCornerShape(0.dp))
                                            else if (ExpressiveEnabled) it.clip(RoundedCornerShape(20.dp)).background(SurfaceContainerLow)
                                            else it.clip(RoundedCornerShape(AppRadius.thumbLg)).background(SurfaceSolid)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (song.albumArtUri != null) AsyncImage(model = rememberArtworkRequest(song.albumArtUri), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    else DynamicCoverPlaceholder(seedText = song.title, modifier = Modifier.fillMaxSize(), iconSize = 72.dp)
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxWidth(0.88f).widthIn(max = 360.dp).aspectRatio(1f)
                                .then(if (NeuEnabled) Modifier.npSurface(RoundedCornerShape(AppRadius.thumbLg), AppRadius.thumbLg, NeuSurfaceType.CONCAVE, 8.dp) else Modifier),
                            contentAlignment = Alignment.Center
                        ) {
                            if (lyrics.isEmpty()) {
                                Text(tr(R.string.no_lyrics_found_for_this_song), color = TextMuted, fontSize = AppType.BodyLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
                            } else {
                                ThemedLyricList(lyrics, activeLyricIndex, synced, onSeek, if (NeuEnabled) LyricStyle.SOFT else LyricStyle.GLASS)
                            }
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    AnimatedContent(
                        targetState = song,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 4 }) togetherWith
                                (fadeOut(tween(170)) + slideOutVertically(tween(170, easing = FastOutSlowInEasing)) { -it / 4 })
                        },
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        label = "NpTrackInfo"
                    ) { current ->
                        Column {
                            MarqueeTitle(current.title, style = TextStyle(fontSize = if (ExpressiveEnabled) AppType.Display else AppType.Headline, fontWeight = m3eHeaderWeight(), letterSpacing = m3eHeaderTracking()), color = TextPrimary, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(current.artist, color = TextMuted, fontSize = AppType.BodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.noRippleClickable(onArtistClick))
                                Text(" • ", color = TextMuted, fontSize = AppType.BodyLarge)
                                Text(current.album, color = TextMuted, fontSize = AppType.BodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.noRippleClickable(onAlbumClick))
                            }
                        }
                    }
                    val favTint by animateColorAsState(
                        targetValue = if (isFavorite) (if (ExpressiveEnabled) TertiaryAccent else AccentMint) else TextPrimary,
                        animationSpec = tween(200),
                        label = "FavTint"
                    )
                    val favPop by animateFloatAsState(
                        targetValue = if (isFavorite) (if (ExpressiveEnabled) 1.22f else 1.12f) else 1f,
                        animationSpec = spring(
                            dampingRatio = if (ExpressiveEnabled) Spring.DampingRatioLowBouncy else 0.55f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "FavPop"
                    )
                    Box(modifier = Modifier.size(44.dp).clip(if (ExpressiveEnabled && isFavorite) RoundedCornerShape(15.dp) else CircleShape).background(if (ExpressiveEnabled && isFavorite) TertiaryContainer else GlassFill).let { if (ExpressiveEnabled) it else it.border(GlassBorderWidth, glassBorderBrush(), CircleShape) }.bounceClick(onToggleFavorite), contentAlignment = Alignment.Center) {
                        Box(modifier = Modifier.graphicsLayer { scaleX = favPop; scaleY = favPop }) {
                            HeartOutlineIcon(favTint, isFavorite, 22.dp)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.size(44.dp).npSurface(CircleShape, 22.dp).bounceClick(onAddToPlaylistClick), contentAlignment = Alignment.Center) {
                        PlusIcon(TextPrimary, 21.dp)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            var isDraggingSlider by remember(song.id) { mutableStateOf(false) }
            var sliderDragValue by remember(song.id) { mutableFloatStateOf(0f) }
            val playbackProgress = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
            val shownProgress = if (isDraggingSlider) sliderDragValue else playbackProgress
            val shownPositionMs = if (isDraggingSlider) (sliderDragValue * durationMs).toLong() else positionMs
            val trackHeight by animateDpAsState(
                targetValue = if (isDraggingSlider) 8.dp else 5.5.dp,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                label = "SeekTrackHeight"
            )
            val thumbRadius by animateDpAsState(
                targetValue = if (isDraggingSlider) 9.5.dp else 7.5.dp,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
                label = "SeekThumbRadius"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .pointerInput(song.id, durationMs) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSeek((frac * durationMs).toLong())
                        }
                    }
                    .pointerInput(song.id, durationMs) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDraggingSlider = true
                                sliderDragValue = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                qHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDragEnd = {
                                onSeek((sliderDragValue * durationMs).toLong())
                                isDraggingSlider = false
                            },
                            onDragCancel = { isDraggingSlider = false },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                sliderDragValue = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val isLightSurface = BgMatte.luminance() > 0.5f
                val m3InactiveTrackColor = if (isLightSurface) Color(0xFFDFE4DA) else Color(0xFF31362E)
                val m3WaveAmplitudeDp by animateDpAsState(
                    targetValue = if (ExpressiveEnabled && isPlaying) 3.5.dp else 0.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "M3WaveAmplitude"
                )
                val waveTransition = rememberInfiniteTransition(label = "M3WavePhase")
                val wavePhase by waveTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = (2.0 * Math.PI).toFloat(),
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1600, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "M3WavePhaseShift"
                )

                Canvas(modifier = Modifier.fillMaxWidth().height(32.dp)) {
                    val cy = size.height / 2f
                    val trackW = size.width
                    val clampedProgress = shownProgress.coerceIn(0f, 1f)
                    val activeW = (clampedProgress * trackW).coerceIn(0f, trackW)

                    if (ExpressiveEnabled) {
                        // Material 3 Expressive Wavy Slider (6dp-8dp bold track)
                        val activeStrokePx = (if (isDraggingSlider) 8.dp else 7.dp).toPx()
                        val inactiveStrokePx = 6.dp.toPx()
                        val ampPx = m3WaveAmplitudeDp.toPx()
                        val gapPx = 5.dp.toPx()
                        val thumbW = 4.dp.toPx()
                        val thumbH = 24.dp.toPx()
                        val thumbX = activeW.coerceIn(thumbW / 2f, (trackW - thumbW / 2f).coerceAtLeast(thumbW / 2f))

                        // Active wavy track (sine wave moving gently to the right when playing)
                        val waveEnd = (thumbX - thumbW / 2f - gapPx).coerceAtLeast(0f)
                        if (waveEnd > 1f) {
                            val wavelengthPx = 28.dp.toPx()
                            val path = Path()
                            val stepPx = 2.dp.toPx().coerceAtLeast(1f)
                            var x = 0f
                            while (x <= waveEnd) {
                                val phaseAngle = (x / wavelengthPx) * (2.0 * Math.PI).toFloat() - wavePhase
                                val y = cy + sin(phaseAngle) * ampPx
                                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                                x += stepPx
                            }
                            val endAngle = (waveEnd / wavelengthPx) * (2.0 * Math.PI).toFloat() - wavePhase
                            path.lineTo(waveEnd, cy + sin(endAngle) * ampPx)
                            drawPath(
                                path = path,
                                color = AccentMint,
                                style = Stroke(
                                    width = activeStrokePx,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }

                        // Inactive straight track with gap right next to thumb
                        val inactiveStart = (thumbX + thumbW / 2f + gapPx).coerceAtMost(trackW)
                        if (inactiveStart < trackW - 1f) {
                            drawLine(
                                color = m3InactiveTrackColor,
                                start = Offset(inactiveStart, cy),
                                end = Offset(trackW, cy),
                                strokeWidth = inactiveStrokePx,
                                cap = StrokeCap.Round
                            )
                        }

                        // Vertical rounded capsule thumb (4dp x 24dp)
                        if (isDraggingSlider) {
                            drawRoundRect(
                                color = AccentMint.copy(alpha = 0.22f),
                                topLeft = Offset(thumbX - thumbW * 1.4f, cy - thumbH * 0.6f),
                                size = Size(thumbW * 2.8f, thumbH * 1.2f),
                                cornerRadius = CornerRadius(thumbW * 1.4f, thumbW * 1.4f)
                            )
                        }
                        drawRoundRect(
                            color = AccentMint,
                            topLeft = Offset(thumbX - thumbW / 2f, cy - thumbH / 2f),
                            size = Size(thumbW, thumbH),
                            cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f)
                        )
                    } else if (NeuEnabled) {
                        // Neumorphic Recessed Groove Track (inner shadow: dark top-left, light bottom-right)
                        val hPx = (if (isDraggingSlider) 10.dp else 8.dp).toPx()
                        val rPx = (if (isDraggingSlider) 10.5.dp else 8.5.dp).toPx()
                        val trackTop = cy - hPx / 2f
                        val rad = hPx / 2f

                        drawIntoCanvas { canvas ->
                            val nc = canvas.nativeCanvas
                            val basePaint = AndroidPaint().apply {
                                isAntiAlias = true
                                color = BgMatte.toArgb()
                            }
                            nc.drawRoundRect(0f, trackTop, trackW, trackTop + hPx, rad, rad, basePaint)

                            nc.save()
                            val clipPath = android.graphics.Path().apply {
                                addRoundRect(
                                    android.graphics.RectF(0f, trackTop, trackW, trackTop + hPx),
                                    rad, rad,
                                    android.graphics.Path.Direction.CW
                                )
                            }
                            nc.clipPath(clipPath)

                            val innerBlur = 3.dp.toPx().coerceAtLeast(1f)
                            val innerStroke = 4.dp.toPx()
                            val innerOffset = 1.6.dp.toPx()

                            val darkInner = AndroidPaint().apply {
                                isAntiAlias = true
                                color = NeuDarkShadow.toArgb()
                                style = AndroidPaint.Style.STROKE
                                strokeWidth = innerStroke
                                maskFilter = BlurMaskFilter(innerBlur, BlurMaskFilter.Blur.NORMAL)
                            }
                            val lightInner = AndroidPaint().apply {
                                isAntiAlias = true
                                color = NeuLightShadow.toArgb()
                                style = AndroidPaint.Style.STROKE
                                strokeWidth = innerStroke
                                maskFilter = BlurMaskFilter(innerBlur, BlurMaskFilter.Blur.NORMAL)
                            }
                            val half = innerStroke / 2f
                            nc.drawRoundRect(
                                -half + innerOffset, trackTop - half + innerOffset,
                                trackW + half + innerOffset, trackTop + hPx + half + innerOffset,
                                rad + half * 0.35f, rad + half * 0.35f, darkInner
                            )
                            nc.drawRoundRect(
                                -half - innerOffset, trackTop - half - innerOffset,
                                trackW + half - innerOffset, trackTop + hPx + half - innerOffset,
                                rad + half * 0.35f, rad + half * 0.35f, lightInner
                            )
                            nc.restore()
                        }

                        // Active Fill: Convex rounded capsule with soft warm accent gradient
                        if (activeW > 0f) {
                            val activeBrush = Brush.verticalGradient(
                                colors = listOf(
                                    blendColors(AccentMint, NeuLightShadow, 0.25f),
                                    AccentMint,
                                    blendColors(AccentMint, NeuDarkShadow, 0.18f)
                                ),
                                startY = trackTop,
                                endY = trackTop + hPx
                            )
                            drawRoundRect(
                                brush = activeBrush,
                                topLeft = Offset(0f, trackTop),
                                size = Size(activeW.coerceAtLeast(hPx), hPx),
                                cornerRadius = CornerRadius(rad, rad)
                            )
                        }

                        // Convex Neumorphic Thumb
                        val thumbX = activeW.coerceIn(rPx, (trackW - rPx).coerceAtLeast(rPx))
                        drawIntoCanvas { canvas ->
                            val nc = canvas.nativeCanvas
                            val tOff = 2.dp.toPx()
                            val tBlur = 3.5.dp.toPx().coerceAtLeast(1f)
                            val lightP = AndroidPaint().apply {
                                isAntiAlias = true
                                color = NeuLightShadow.toArgb()
                                maskFilter = BlurMaskFilter(tBlur, BlurMaskFilter.Blur.NORMAL)
                            }
                            val darkP = AndroidPaint().apply {
                                isAntiAlias = true
                                color = NeuDarkShadow.toArgb()
                                maskFilter = BlurMaskFilter(tBlur, BlurMaskFilter.Blur.NORMAL)
                            }
                            nc.drawCircle(thumbX - tOff, cy - tOff, rPx, lightP)
                            nc.drawCircle(thumbX + tOff, cy + tOff, rPx, darkP)
                        }
                        drawCircle(
                            brush = Brush.linearGradient(
                                colors = listOf(NeuGradientLight, NeuGradientDark),
                                start = Offset(thumbX - rPx, cy - rPx),
                                end = Offset(thumbX + rPx, cy + rPx)
                            ),
                            radius = rPx,
                            center = Offset(thumbX, cy)
                        )
                        drawCircle(
                            color = AccentMint,
                            radius = rPx * 0.42f,
                            center = Offset(thumbX, cy)
                        )
                    } else {
                        // Default Glass Monochrome Slider
                        val hPx = trackHeight.toPx()
                        val rPx = thumbRadius.toPx()
                        drawRoundRect(
                            color = TextMuted.copy(alpha = 0.28f),
                            topLeft = Offset(0f, cy - hPx / 2f),
                            size = Size(trackW, hPx),
                            cornerRadius = CornerRadius(hPx / 2f, hPx / 2f)
                        )
                        if (activeW > 0f) {
                            drawRoundRect(
                                color = AccentMint,
                                topLeft = Offset(0f, cy - hPx / 2f),
                                size = Size(activeW, hPx),
                                cornerRadius = CornerRadius(hPx / 2f, hPx / 2f)
                            )
                        }
                        val thumbX = activeW.coerceIn(rPx, (trackW - rPx).coerceAtLeast(rPx))
                        if (isDraggingSlider) {
                            drawCircle(
                                color = AccentMint.copy(alpha = 0.22f),
                                radius = rPx * 1.95f,
                                center = Offset(thumbX, cy)
                            )
                        }
                        drawCircle(
                            color = TextPrimary,
                            radius = rPx,
                            center = Offset(thumbX, cy)
                        )
                    }
                }
            }
            val timeColor by animateColorAsState(
                targetValue = if (isDraggingSlider) TextPrimary else TextMuted,
                animationSpec = tween(150),
                label = "SeekTimeColor"
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    formatTime(shownPositionMs),
                    color = timeColor,
                    fontSize = AppType.Body,
                    fontWeight = if (isDraggingSlider) FontWeight.SemiBold else FontWeight.Normal,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = m3eNumFeature())
                )
                Text(
                    "-${formatTime((durationMs - shownPositionMs).coerceAtLeast(0L))}",
                    color = timeColor,
                    fontSize = AppType.Body,
                    fontWeight = if (isDraggingSlider) FontWeight.SemiBold else FontWeight.Normal,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = m3eNumFeature())
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (ExpressiveEnabled) 4.dp else 22.dp, Alignment.CenterHorizontally)
            ) {
                val prevShape = if (ExpressiveEnabled) RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 7.dp, bottomEnd = 7.dp) else CircleShape
                val nextShape = if (ExpressiveEnabled) RoundedCornerShape(topStart = 7.dp, bottomStart = 7.dp, topEnd = 28.dp, bottomEnd = 28.dp) else CircleShape
                Box(
                    modifier = Modifier
                        .size(width = if (ExpressiveEnabled) 72.dp else 64.dp, height = 64.dp)
                        .let {
                            if (NeuEnabled) it.neumorphicSurface(NeuSurfaceType.CONCAVE, cornerRadius = 32.dp, offset = 5.dp)
                            else it
                                .clip(prevShape)
                                .background(if (ExpressiveEnabled) SecondaryContainer else GlassFill)
                                .let { m -> if (ExpressiveEnabled) m else m.border(GlassBorderWidth, glassBorderBrush(), prevShape) }
                        }
                        .bounceClick(onPrev),
                    contentAlignment = Alignment.Center
                ) { PrevFillIcon(if (ExpressiveEnabled) OnSecondaryContainer else TextPrimary, 28.dp) }
                MorphingPlayPauseButton(
                    isPlaying = isPlaying,
                    onClick = onPlayPause,
                    containerColor = if (ExpressiveEnabled) AccentMint else GlassFill,
                    iconTint = if (ExpressiveEnabled) OnAccent else TextPrimary,
                    size = 82.dp
                )
                Box(
                    modifier = Modifier
                        .size(width = if (ExpressiveEnabled) 72.dp else 64.dp, height = 64.dp)
                        .let {
                            if (NeuEnabled) it.neumorphicSurface(NeuSurfaceType.CONCAVE, cornerRadius = 32.dp, offset = 5.dp)
                            else it
                                .clip(nextShape)
                                .background(if (ExpressiveEnabled) SecondaryContainer else GlassFill)
                                .let { m -> if (ExpressiveEnabled) m else m.border(GlassBorderWidth, glassBorderBrush(), nextShape) }
                        }
                        .bounceClick(onNext),
                    contentAlignment = Alignment.Center
                ) { NextFillIcon(if (ExpressiveEnabled) OnSecondaryContainer else TextPrimary, 28.dp) }
            }

            Spacer(Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                val shuffleTint by animateColorAsState(if (isShuffle) (if (NeuEnabled) SecondaryAccent else AccentMint) else TextMuted, tween(180), label = "ShuffleTint")
                val repeatTint by animateColorAsState(if (repeatMode != Player.REPEAT_MODE_OFF) (if (NeuEnabled) SecondaryAccent else AccentMint) else TextMuted, tween(180), label = "RepeatTint")
                val lyricsTint by animateColorAsState(if (showLyrics) (if (NeuEnabled) SecondaryAccent else AccentMint) else TextMuted, tween(180), label = "LyricsTint")
                val queueTint by animateColorAsState(if (showUpNext) (if (NeuEnabled) SecondaryAccent else AccentMint) else TextMuted, tween(180), label = "QueueTint")
                Row(
                    modifier = Modifier.height(48.dp).let { if (ExpressiveEnabled) it.clip(RoundedCornerShape(AppRadius.pill)).background(SecondaryContainer) else it.npSurface(RoundedCornerShape(AppRadius.pill), AppRadius.pill.dp, NeuSurfaceType.CONCAVE, 4.dp) }.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(44.dp).clip(CircleShape).bounceClick(onToggleShuffle), contentAlignment = Alignment.Center) { ShuffleIcon(shuffleTint, 21.dp) }
                    Box(Modifier.width(activeBorderWidth()).height(20.dp).background(GlassBorder))
                    Box(modifier = Modifier.size(44.dp).clip(CircleShape).bounceClick(onToggleRepeat), contentAlignment = Alignment.Center) {
                        RepeatIcon(
                            tint = repeatTint,
                            size = 21.dp,
                            isRepeatOne = repeatMode == Player.REPEAT_MODE_ONE
                        )
                    }
                }
                Row(
                    modifier = Modifier.height(48.dp).let { if (ExpressiveEnabled) it.clip(RoundedCornerShape(AppRadius.pill)).background(TertiaryContainer) else it.npSurface(RoundedCornerShape(AppRadius.pill), AppRadius.pill.dp, NeuSurfaceType.CONCAVE, 4.dp) }.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(44.dp).clip(CircleShape).bounceClick { showLyrics = !showLyrics }, contentAlignment = Alignment.Center) { LyricsMinimalIcon(lyricsTint, 21.dp) }
                    Box(Modifier.width(activeBorderWidth()).height(20.dp).background(GlassBorder))
                    Box(modifier = Modifier.size(44.dp).clip(CircleShape).bounceClick { showUpNext = true }, contentAlignment = Alignment.Center) { QueueMinimalIcon(queueTint, 21.dp) }
                }
            }
        }

}

private fun formatBraunTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "${min.toString().padStart(2, '0')}:${sec.toString().padStart(2, '0')}"
}

@Composable
private fun BraunButton(
    size: Dp,
    onClick: () -> Unit,
    fill: Color = Color.Transparent,
    line: Color = Color.Transparent,
    icon: @Composable () -> Unit
) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(fill)
            .then(if (line != Color.Transparent) Modifier.border(1.dp, line, CircleShape) else Modifier)
            .bounceClick(onClick),
        contentAlignment = Alignment.Center
    ) { icon() }
}

@Composable
private fun BraunTickSeekbar(progress: Float, onDrag: (Float) -> Unit, onDone: () -> Unit) {
    val drag by rememberUpdatedState(onDrag)
    val done by rememberUpdatedState(onDone)
    val past = TextPrimary
    val future = GlassBorder
    val head = AccentMint
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .pointerInput(Unit) {
                detectTapGestures {
                    drag((it.x / size.width).coerceIn(0f, 1f))
                    done()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = { done() },
                    onDragCancel = { done() }
                ) { change, _ ->
                    change.consume()
                    drag((change.position.x / size.width).coerceIn(0f, 1f))
                }
            }
    ) {
        val count = (this.size.width / 5.dp.toPx()).toInt().coerceAtLeast(10)
        val gap = this.size.width / (count - 1)
        val activeX = progress.coerceIn(0f, 1f) * this.size.width
        val centerY = this.size.height / 2f

        repeat(count) { i ->
            val x = i * gap
            val isMajor = i % 5 == 0
            val halfH = when {
                isMajor -> 12.dp.toPx()
                i % 2 == 0 -> 7.5.dp.toPx()
                else -> 4.5.dp.toPx()
            }
            val color = if (x <= activeX) past else future
            val stroke = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx()
            drawLine(color, Offset(x, centerY - halfH), Offset(x, centerY + halfH), stroke)
        }
        drawLine(head, Offset(activeX, 2.dp.toPx()), Offset(activeX, this.size.height - 2.dp.toPx()), 2.5.dp.toPx())
    }
}

@Composable
private fun BraunSwitch(
    active: Boolean,
    onClick: () -> Unit,
    icon: (@Composable (Color) -> Unit)? = null
) {
    val iconTint by animateColorAsState(if (active) AccentMint else TextMuted, tween(200), label = "BraunSwitchIcon")
    val trackColor = if (active) AccentMint else SurfaceElevated
    val knobAlign = if (active) Alignment.CenterEnd else Alignment.CenterStart
    Box(
        Modifier
            .width(66.dp)
            .height(34.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, if (active) AccentMint else GlassBorder, CircleShape)
            .bounceClick(onClick)
            .padding(4.dp),
        contentAlignment = knobAlign
    ) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (active) OnAccent else SurfaceSolid)
                .border(1.dp, if (active) Color.Transparent else GlassBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            icon?.invoke(iconTint)
        }
    }
}

@Composable
private fun BraunNowPlaying(
    song: Song, sourceName: String, lyrics: List<LyricLine>, isPlaying: Boolean, isFavorite: Boolean,
    isShuffle: Boolean, repeatMode: Int, positionMs: Long, durationMs: Long, synced: Boolean, activeLyricIndex: Int,
    showLyricsState: MutableState<Boolean>, showUpNextState: MutableState<Boolean>,
    npDragYState: MutableState<Float>, isNpDraggingState: MutableState<Boolean>,
    onDismiss: () -> Unit, onSeek: (Long) -> Unit, onPlayPause: () -> Unit, onPrev: () -> Unit, onNext: () -> Unit,
    onToggleFavorite: () -> Unit, onToggleShuffle: () -> Unit, onToggleRepeat: () -> Unit,
    onOpenMoreSheet: () -> Unit, onArtistClick: () -> Unit
) {
    var showLyrics by showLyricsState
    var showUpNext by showUpNextState
    var npDragY by npDragYState
    var isNpDragging by isNpDraggingState
    var seek by remember(song.id) { mutableStateOf<Float?>(null) }
    val progress = seek ?: if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val shownMs = seek?.let { (it * durationMs).toLong() } ?: positionMs
    val tnum = LocalTextStyle.current.copy(
        fontFamily = FontFamily.Monospace,
        fontFeatureSettings = "tnum"
    )
    val format = song.filePath?.substringAfterLast('.', "")?.uppercase()?.takeIf { it.length in 1..4 } ?: "AUDIO"

    Column(
        Modifier
            .fillMaxSize()
            .background(BgMatte)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { isNpDragging = true },
                    onDragEnd = { isNpDragging = false; if (npDragY > 56.dp.toPx() || npLastDragDelta > 18.dp.toPx()) onDismiss() else npDragY = 0f },
                    onDragCancel = { isNpDragging = false; npDragY = 0f },
                    onVerticalDrag = { _, d -> npDragY = (npDragY + d).coerceAtLeast(0f) }
                )
            }
    ) {
        // 1. Top bar
        Box(Modifier.fillMaxWidth().height(48.dp)) {
            Box(Modifier.align(Alignment.CenterStart)) {
                BraunButton(44.dp, onDismiss) { ChevronDownIcon(TextPrimary, 20.dp) }
            }
            Text(
                sourceName,
                color = TextPrimary,
                fontSize = AppType.BodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 92.dp)
            )
            Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    format,
                    color = TextMuted,
                    fontSize = AppType.Caption,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(SurfaceElevated)
                        .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
                BraunButton(44.dp, onOpenMoreSheet) { MoreDotsIcon(TextPrimary, 20.dp) }
            }
        }

        // 2. Header lagu
        Row(
            Modifier.fillMaxWidth().padding(top = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SurfaceElevated)
                    .border(1.dp, GlassBorder, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                DiscIcon(TextMuted, 28.dp)
                song.albumArtUri?.let {
                    AsyncImage(
                        model = rememberArtworkRequest(it, targetSize = 104.dp),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Column(Modifier.weight(1f).padding(start = 18.dp)) {
                Text(
                    song.title,
                    color = TextPrimary,
                    fontSize = AppType.Headline,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    song.artist,
                    color = TextMuted,
                    fontSize = AppType.BodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp).noRippleClickable(onArtistClick)
                )
            }
        }

        // 3. Area kosong / lirik ringkas
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(vertical = 20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            if (showLyrics) {
                if (lyrics.isEmpty()) Text(tr(R.string.no_lyrics_found_2), color = TextMuted, fontSize = AppType.BodyLarge)
                else ThemedLyricList(lyrics, activeLyricIndex, synced, onSeek, LyricStyle.BRAUN)
            }
        }

        // 4. Readout waktu besar rata tengah (persis referensi)
        HorizontalDivider(thickness = 1.dp, color = GlassBorder.copy(alpha = 0.6f))
        Row(
            Modifier.fillMaxWidth().padding(vertical = 26.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                formatBraunTime(shownMs),
                color = TextPrimary,
                fontSize = AppType.Huge,
                fontWeight = FontWeight.Light,
                letterSpacing = (-1).sp,
                style = tnum
            )
            Text(
                " / ",
                color = TextMuted,
                fontSize = AppType.Hero,
                fontWeight = FontWeight.Light,
                style = tnum
            )
            Text(
                formatBraunTime(durationMs),
                color = TextMuted,
                fontSize = AppType.Huge,
                fontWeight = FontWeight.Light,
                letterSpacing = (-1).sp,
                style = tnum
            )
        }
        HorizontalDivider(thickness = 1.dp, color = GlassBorder.copy(alpha = 0.6f))

        // 5. Tick seekbar
        Spacer(Modifier.height(20.dp))
        BraunTickSeekbar(progress, { seek = it }) {
            seek?.let { onSeek((it * durationMs).toLong()) }
            seek = null
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatBraunTime(shownMs), color = TextMuted, fontSize = AppType.Label, style = tnum)
            Text(formatBraunTime(durationMs), color = TextMuted, fontSize = AppType.Label, style = tnum)
        }

        // 6. Kontrol utama (besar dan lega)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 32.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Sisi kiri-kanan sama ukuran (54dp) supaya simetris; play sebagai pusat yang lebih besar
            BraunButton(
                54.dp,
                onToggleShuffle,
                fill = if (isShuffle) AccentMint.copy(alpha = 0.14f) else Color.Transparent,
                line = if (isShuffle) AccentMint else Color.Transparent
            ) { ShuffleIcon(if (isShuffle) AccentMint else TextPrimary, 22.dp) }
            BraunButton(54.dp, onPrev) { PrevFillIcon(TextPrimary, 24.dp) }
            BraunButton(78.dp, onPlayPause, fill = AccentMint) {
                if (isPlaying) PauseFillIcon(OnAccent, 30.dp) else PlayFillIcon(OnAccent, 30.dp)
            }
            BraunButton(54.dp, onNext) { NextFillIcon(TextPrimary, 24.dp) }
            val repeatOn = repeatMode != Player.REPEAT_MODE_OFF
            BraunButton(
                54.dp,
                onToggleRepeat,
                fill = if (repeatOn) AccentMint.copy(alpha = 0.14f) else Color.Transparent,
                line = if (repeatOn) AccentMint else Color.Transparent
            ) {
                RepeatIcon(if (repeatOn) AccentMint else TextPrimary, 22.dp, repeatMode == Player.REPEAT_MODE_ONE)
            }
        }

        // 7. Baris status hardware (polos & proporsional)
        Row(
            Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Kiri: ikon like lalu switch. Kanan: switch lalu ikon lirik (simetris)
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BraunSwitch(isFavorite, onToggleFavorite) { c -> HeartOutlineIcon(c, isFavorite, 14.dp) }
            }
            Text(
                tr(R.string.up_next_2),
                color = TextMuted,
                fontSize = AppType.Caption,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.2.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(SurfaceElevated)
                    .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
                    .bounceClick { showUpNext = true }
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            )
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                BraunSwitch(showLyrics, { showLyrics = !showLyrics }) { c -> LyricsMinimalIcon(c, 14.dp) }
            }
        }
    }
}

/* ========================================================================
 * Zine Photocopy
 * ======================================================================== */

private fun formatZineTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = (totalSec / 60L).toString().padStart(2, '0')
    val sec = (totalSec % 60L).toString().padStart(2, '0')
    return "$min:$sec"
}

// Bintik toner khas mesin fotokopi. Posisi dihitung sekali per ukuran layar.
private fun Modifier.tonerGrain(ink: Color): Modifier = drawWithCache {
    val random = kotlin.random.Random(7)
    val dots = List(2600) { Offset(random.nextFloat() * size.width, random.nextFloat() * size.height) }
    val dotSize = 1.dp.toPx()
    onDrawBehind {
        drawPoints(dots, PointMode.Points, ink.copy(alpha = 0.14f), strokeWidth = dotSize)
    }
}

// Tombol kotak datar khas zine cetak
@Composable
private fun ZineButton(
    onClick: () -> Unit,
    modifier: Modifier,
    fill: Color = Color.Transparent,
    borderWidth: Dp = 2.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .bounceClick(onClick) // lebih dulu, agar kotak dan garis ikut mengecil saat ditekan
            .background(fill)
            .then(if (borderWidth > 0.dp) Modifier.border(borderWidth, TextPrimary) else Modifier),
        contentAlignment = Alignment.Center
    ) { content() }
}

// Seekbar balok solid dengan border tebal & playhead vertikal
@Composable
private fun ZineBarSeekbar(progress: Float, onDrag: (Float) -> Unit, onDone: () -> Unit) {
    val drag by rememberUpdatedState(onDrag)
    val done by rememberUpdatedState(onDone)
    val fill = AccentMint
    val ink = TextPrimary
    val trackBg = BgMatte

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(Unit) {
                detectTapGestures {
                    drag((it.x / size.width).coerceIn(0f, 1f))
                    done()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = { done() },
                    onDragCancel = { done() }
                ) { change, _ ->
                    change.consume()
                    drag((change.position.x / size.width).coerceIn(0f, 1f))
                }
            }
    ) {
        val outline = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
        val barH = 12.dp.toPx()
        val barTop = (this.size.height - barH) / 2f
        val activeW = progress.coerceIn(0f, 1f) * this.size.width

        drawRect(trackBg, Offset(0f, barTop), Size(this.size.width, barH))
        drawRect(fill, Offset(0f, barTop), Size(activeW, barH))
        drawRect(ink, Offset(0f, barTop), Size(this.size.width, barH), style = outline)

        val thumb = Size(9.dp.toPx(), 26.dp.toPx())
        val thumbAt = Offset(
            (activeW - thumb.width / 2f).coerceIn(0f, this.size.width - thumb.width),
            (this.size.height - thumb.height) / 2f
        )
        drawRect(fill, thumbAt, thumb)
        drawRect(ink, thumbAt, thumb, style = outline)
    }
}

@Composable
private fun ZineNowPlaying(
    song: Song, sourceName: String, lyrics: List<LyricLine>, isPlaying: Boolean, isFavorite: Boolean,
    isShuffle: Boolean, repeatMode: Int, positionMs: Long, durationMs: Long, synced: Boolean, activeLyricIndex: Int,
    showLyricsState: MutableState<Boolean>, showUpNextState: MutableState<Boolean>,
    npDragYState: MutableState<Float>, isNpDraggingState: MutableState<Boolean>,
    onDismiss: () -> Unit, onSeek: (Long) -> Unit, onPlayPause: () -> Unit, onPrev: () -> Unit, onNext: () -> Unit,
    onToggleFavorite: () -> Unit, onToggleShuffle: () -> Unit, onToggleRepeat: () -> Unit,
    onOpenMoreSheet: () -> Unit, onArtistClick: () -> Unit
) {
    var showLyrics by showLyricsState
    var showUpNext by showUpNextState
    var npDragY by npDragYState
    var isNpDragging by isNpDraggingState
    var seek by remember(song.id) { mutableStateOf<Float?>(null) }
    val progress = seek ?: if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val shownMs = seek?.let { (it * durationMs).toLong() } ?: positionMs
    val tnum = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontFeatureSettings = "tnum")
    val format = song.filePath?.substringAfterLast('.', "")?.uppercase()?.takeIf { it.length in 1..4 } ?: "AUDIO"
    val repeatOn = repeatMode != Player.REPEAT_MODE_OFF
    val tint = AccentMint.copy(alpha = 0.16f).compositeOver(BgMatte)

    // Grayscale kontras tinggi seperti hasil fotokopi
    val photocopyFilter = remember {
        val c = 1.6f
        val r = 0.2126f * c
        val g = 0.7152f * c
        val b = 0.0722f * c
        val t = -60f
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    r, g, b, 0f, t,
                    r, g, b, 0f, t,
                    r, g, b, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(BgMatte)
            .tonerGrain(TextPrimary)
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { isNpDragging = true },
                    onDragEnd = { isNpDragging = false; if (npDragY > 56.dp.toPx() || npLastDragDelta > 18.dp.toPx()) onDismiss() else npDragY = 0f },
                    onDragCancel = { isNpDragging = false; npDragY = 0f },
                    onVerticalDrag = { _, d -> npDragY = (npDragY + d).coerceAtLeast(0f) }
                )
            }
    ) {
        // 1. Top bar + divider penuh
        Box(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 16.dp)) {
            ZineButton(onDismiss, Modifier.align(Alignment.CenterStart).size(40.dp), borderWidth = 0.dp) {
                ChevronDownIcon(TextPrimary, 22.dp)
            }
            Text(
                sourceName,
                color = TextPrimary,
                fontSize = AppType.Title,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 88.dp)
            )
            Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                ZineButton({ showUpNext = true }, Modifier.size(40.dp), borderWidth = 0.dp) {
                    QueueMinimalIcon(TextPrimary, 22.dp)
                }
                ZineButton(onOpenMoreSheet, Modifier.size(40.dp), borderWidth = 0.dp) {
                    MoreDotsIcon(TextPrimary, 22.dp)
                }
            }
        }
        HorizontalDivider(thickness = 1.5.dp, color = TextPrimary)

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            // 2. Cover (tumpukan kertas zine) atau lirik
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (!showLyrics) {
                    // Sisi mengikuti ruang tersempit agar cover tidak meluber di layar pendek
                    val side = minOf(maxWidth * 0.92f, maxHeight - 8.dp).coerceAtLeast(0.dp)
                    Box(Modifier.size(side)) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationZ = -2.2f }
                                .offset(x = (-2).dp, y = 4.dp)
                                .background(BgMatte)
                                .border(1.5.dp, TextPrimary.copy(alpha = 0.65f))
                        )
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(BgMatte)
                                .border(1.5.dp, TextPrimary)
                                .padding(10.dp)
                                .background(TextPrimary.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            DiscIcon(TextPrimary, 56.dp)
                            song.albumArtUri?.let {
                                AsyncImage(
                                    model = rememberArtworkRequest(it, targetSize = 180.dp),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                } else {
                    Box(Modifier.fillMaxSize().padding(top = 14.dp), contentAlignment = Alignment.Center) {
                        if (lyrics.isEmpty()) {
                            Text(tr(R.string.no_lyrics_found_2), color = TextMuted, fontFamily = FontFamily.Monospace)
                        } else {
                            ThemedLyricList(lyrics, activeLyricIndex, synced, onSeek, LyricStyle.ZINE)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // 3. Judul besar uppercase + artis rata kiri
            Text(
                song.title.uppercase(),
                color = TextPrimary,
                fontSize = AppType.Hero,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.5).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                song.artist,
                color = TextPrimary.copy(alpha = 0.85f),
                fontSize = AppType.Title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp).noRippleClickable(onArtistClick)
            )

            Spacer(Modifier.height(18.dp))

            // 4. Seekbar balok + waktu
            ZineBarSeekbar(progress, { seek = it }) {
                seek?.let { onSeek((it * durationMs).toLong()) }
                seek = null
            }
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatZineTime(shownMs), color = TextPrimary, fontSize = AppType.Body, style = tnum)
                Text(formatZineTime(durationMs), color = TextPrimary, fontSize = AppType.Body, style = tnum)
            }

            // 5. Lima kotak sejajar; lebarnya berbagi ruang sesuai layar
            Row(
                Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val cell = Modifier.weight(1f).height(46.dp)
                ZineButton(onToggleShuffle, cell, fill = if (isShuffle) tint else Color.Transparent) {
                    ShuffleIcon(if (isShuffle) AccentMint else TextPrimary, 20.dp)
                }
                ZineButton(onPrev, cell) { PrevFillIcon(TextPrimary, 22.dp) }
                ZineButton(onPlayPause, Modifier.weight(1.5f).height(46.dp), fill = AccentMint) {
                    if (isPlaying) PauseFillIcon(OnAccent, 24.dp) else PlayFillIcon(OnAccent, 24.dp)
                }
                ZineButton(onNext, cell) { NextFillIcon(TextPrimary, 22.dp) }
                ZineButton(onToggleRepeat, cell, fill = if (repeatOn) tint else Color.Transparent) {
                    RepeatIcon(if (repeatOn) AccentMint else TextPrimary, 20.dp, repeatMode == Player.REPEAT_MODE_ONE)
                }
            }

            // 6. Baris bawah
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZineButton(onToggleFavorite, Modifier.size(40.dp, 36.dp), fill = if (isFavorite) AccentMint.copy(alpha = 0.14f) else Color.Transparent) {
                    HeartOutlineIcon(if (isFavorite) AccentMint else TextPrimary, isFavorite, 20.dp)
                }
                Text(
                    format,
                    color = TextPrimary,
                    fontSize = AppType.Caption,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp,
                    modifier = Modifier
                        .border(1.dp, TextPrimary.copy(alpha = 0.5f))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
                ZineButton({ showLyrics = !showLyrics }, Modifier.size(40.dp, 36.dp), fill = if (showLyrics) AccentMint.copy(alpha = 0.14f) else Color.Transparent) {
                    LyricsMinimalIcon(if (showLyrics) AccentMint else TextPrimary, 20.dp)
                }
            }
        }
    }
}
