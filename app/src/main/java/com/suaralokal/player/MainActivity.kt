package com.suaralokal.player

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.LruCache
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

// ---------------- Dynamic Theme Palette ----------------
var BgDark = Color(0xFF0A0F12)
var SurfaceSolid = Color(0xFF141B20)
var SurfaceElevated = Color(0xFF1D262D)
var GlassBorder = Color(0x22FFFFFF)
var AccentMint = Color(0xFF82D1B2)
var TextPrimary = Color(0xFFF3F6F4)
var TextSecondary = Color(0xFF9AA5A0)
var ActiveGlowColor = Color(0xFF285549)

private fun applyThemePalette(
    mode: ThemeMode,
    useDynamicColor: Boolean,
    accentPreset: AccentPreset,
    context: Context
) {
    val accent = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val colorRes = if (mode == ThemeMode.LIGHT) {
            android.R.color.system_accent1_600
        } else {
            android.R.color.system_accent1_200
        }
        Color(ContextCompat.getColor(context, colorRes))
    } else {
        Color(accentPreset.colorHex)
    }

    AccentMint = accent

    when (mode) {
        ThemeMode.DARK -> {
            BgDark = Color(0xFF0A0F12)
            SurfaceSolid = Color(0xFF141B20)
            SurfaceElevated = Color(0xFF1D262D)
            GlassBorder = Color(0x22FFFFFF)
            TextPrimary = Color(0xFFF3F6F4)
            TextSecondary = Color(0xFF9AA5A0)
            ActiveGlowColor = accent.copy(alpha = 0.45f)
        }
        ThemeMode.AMOLED -> {
            BgDark = Color(0xFF000000)
            SurfaceSolid = Color(0xFF0E0E0E)
            SurfaceElevated = Color(0xFF181818)
            GlassBorder = Color(0x1FFFFFFF)
            TextPrimary = Color(0xFFF5F5F5)
            TextSecondary = Color(0xFF8F8F8F)
            ActiveGlowColor = accent.copy(alpha = 0.38f)
        }
        ThemeMode.LIGHT -> {
            BgDark = Color(0xFFF4F6F5)
            SurfaceSolid = Color(0xFFFFFFFF)
            SurfaceElevated = Color(0xFFE7ECEA)
            GlassBorder = Color(0x18000000)
            TextPrimary = Color(0xFF121816)
            TextSecondary = Color(0xFF5F6C67)
            ActiveGlowColor = accent.copy(alpha = 0.35f)
        }
    }
}

private fun Modifier.glassSurface(
    shape: Shape,
    alpha: Float = 0.78f
): Modifier = this
    .clip(shape)
    .background(SurfaceSolid.copy(alpha = alpha))
    .border(1.dp, GlassBorder, shape)

// ---------------- Fast In-Memory Cache ----------------
private val artBitmapCache = object : LruCache<Long, Bitmap>(64) {}
private val artColorCache = mutableMapOf<Long, Color>()

private suspend fun loadSongBitmap(context: Context, song: Song): Bitmap? = withContext(Dispatchers.IO) {
    artBitmapCache.get(song.id)?.let { return@withContext it }
    runCatching {
        song.albumArtUri?.let { uri ->
            context.contentResolver.openInputStream(uri)?.use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream)?.also { bmp ->
                    artBitmapCache.put(song.id, bmp)
                    return@withContext bmp
                }
            }
        }
        val mmr = MediaMetadataRetriever()
        mmr.setDataSource(context, song.uri)
        val bytes = mmr.embeddedPicture
        mmr.release()
        if (bytes != null) {
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.also { bmp ->
                artBitmapCache.put(song.id, bmp)
                return@withContext bmp
            }
        }
        null
    }.getOrNull()
}

private suspend fun extractDominantColor(context: Context, song: Song?): Color {
    if (song == null) return ActiveGlowColor
    artColorCache[song.id]?.let { return it }
    val bmp = loadSongBitmap(context, song) ?: return ActiveGlowColor
    return withContext(Dispatchers.Default) {
        val p = Palette.from(bmp).generate()
        val rgb = p.getDarkVibrantColor(p.getMutedColor(p.getDominantColor(0xFF285549.toInt())))
        Color(rgb).also { artColorCache[song.id] = it }
    }
}

enum class LibraryFilter { ALL, PLAYLISTS, ARTISTS, ALBUMS, FOLDERS }
enum class SortOption(val label: String) {
    TITLE("Title A–Z"),
    ARTIST("Artist"),
    DURATION("Duration"),
    RECENT("Recently added")
}

// ---------------- MainActivity ----------------
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            val context = LocalContext.current
            var themeMode by remember { mutableStateOf(LocalStore.getThemeMode(context)) }
            var useDynamicColor by remember { mutableStateOf(LocalStore.getUseDynamicColor(context)) }
            var accentPreset by remember { mutableStateOf(LocalStore.getAccentPreset(context)) }
            var crossfadeSec by remember { mutableStateOf(LocalStore.getCrossfadeSeconds(context)) }
            var hideShortAudio by remember { mutableStateOf(LocalStore.getHideShortAudio(context)) }

            applyThemePalette(themeMode, useDynamicColor, accentPreset, context)

            LaunchedEffect(themeMode) {
                val barStyle = if (themeMode == ThemeMode.LIGHT) {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            MaterialTheme(
                colorScheme = if (themeMode == ThemeMode.LIGHT) {
                    lightColorScheme(
                        background = BgDark,
                        surface = SurfaceSolid,
                        primary = AccentMint,
                        onBackground = TextPrimary,
                        onSurface = TextPrimary
                    )
                } else {
                    darkColorScheme(
                        background = BgDark,
                        surface = SurfaceSolid,
                        primary = AccentMint,
                        onBackground = TextPrimary,
                        onSurface = TextPrimary
                    )
                }
            ) {
                MusicAppRoot(
                    themeMode = themeMode,
                    useDynamicColor = useDynamicColor,
                    accentPreset = accentPreset,
                    crossfadeSec = crossfadeSec,
                    hideShortAudio = hideShortAudio,
                    onThemeModeChange = {
                        themeMode = it
                        LocalStore.setThemeMode(context, it)
                    },
                    onDynamicColorChange = {
                        useDynamicColor = it
                        LocalStore.setUseDynamicColor(context, it)
                    },
                    onAccentPresetChange = {
                        accentPreset = it
                        LocalStore.setAccentPreset(context, it)
                    },
                    onCrossfadeChange = { sec ->
                        crossfadeSec = sec
                        CrossfadeConfig.seconds = sec
                        LocalStore.setCrossfadeSeconds(context, sec)
                    },
                    onHideShortAudioChange = { hide ->
                        hideShortAudio = hide
                        LocalStore.setHideShortAudio(context, hide)
                    }
                )
            }
        }
    }
}

// ---------------- Vector Icons ----------------
@Composable
fun HomeIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.46f); lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.86f, h * 0.46f); lineTo(w * 0.86f, h * 0.84f)
            lineTo(w * 0.62f, h * 0.84f); lineTo(w * 0.62f, h * 0.58f)
            lineTo(w * 0.38f, h * 0.58f); lineTo(w * 0.38f, h * 0.84f)
            lineTo(w * 0.14f, h * 0.84f); close()
        }
        drawPath(path, tint, style = Stroke(w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun LibraryIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.085f
        drawLine(tint, Offset(w * 0.18f, h * 0.22f), Offset(w * 0.18f, h * 0.82f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.42f, h * 0.22f), Offset(w * 0.42f, h * 0.82f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.64f, h * 0.26f), Offset(w * 0.84f, h * 0.82f), sw, StrokeCap.Round)
    }
}

@Composable
fun SearchIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val sw = w * 0.09f
        drawCircle(tint, radius = w * 0.27f, center = Offset(w * 0.43f, w * 0.43f), style = Stroke(sw))
        drawLine(tint, Offset(w * 0.63f, w * 0.63f), Offset(w * 0.84f, w * 0.84f), sw, StrokeCap.Round)
    }
}

@Composable
fun SettingsIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val sw = w * 0.085f
        val c = Offset(w * 0.5f, w * 0.5f)
        drawCircle(tint, radius = w * 0.18f, center = c, style = Stroke(sw))
        drawCircle(tint, radius = w * 0.34f, center = c, style = Stroke(sw * 0.85f))
        for (i in 0 until 8) {
            val angle = i * (Math.PI / 4.0)
            val cos = kotlin.math.cos(angle).toFloat()
            val sin = kotlin.math.sin(angle).toFloat()
            drawLine(
                tint,
                Offset(c.x + cos * w * 0.35f, c.y + sin * w * 0.35f),
                Offset(c.x + cos * w * 0.46f, c.y + sin * w * 0.46f),
                sw, StrokeCap.Round
            )
        }
    }
}

@Composable
fun PlayIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.26f, h * 0.16f); lineTo(w * 0.84f, h * 0.50f)
            lineTo(w * 0.26f, h * 0.84f); close()
        }
        drawPath(path, tint)
    }
}

@Composable
fun PauseIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.22f, h * 0.16f), Size(w * 0.20f, h * 0.68f), CornerRadius(w * 0.08f))
        drawRoundRect(tint, Offset(w * 0.58f, h * 0.16f), Size(w * 0.20f, h * 0.68f), CornerRadius(w * 0.08f))
    }
}

@Composable
fun PrevIcon(tint: Color, size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.18f, h * 0.20f), Size(w * 0.11f, h * 0.60f), CornerRadius(4f))
        val path = Path().apply {
            moveTo(w * 0.82f, h * 0.20f); lineTo(w * 0.34f, h * 0.50f)
            lineTo(w * 0.82f, h * 0.80f); close()
        }
        drawPath(path, tint)
    }
}

@Composable
fun NextIcon(tint: Color, size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.71f, h * 0.20f), Size(w * 0.11f, h * 0.60f), CornerRadius(4f))
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.20f); lineTo(w * 0.66f, h * 0.50f)
            lineTo(w * 0.18f, h * 0.80f); close()
        }
        drawPath(path, tint)
    }
}

@Composable
fun ShuffleIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.09f
        drawLine(tint, Offset(w * 0.15f, h * 0.72f), Offset(w * 0.84f, h * 0.28f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.15f, h * 0.28f), Offset(w * 0.84f, h * 0.72f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.70f, h * 0.20f), Offset(w * 0.85f, h * 0.28f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.70f, h * 0.80f), Offset(w * 0.85f, h * 0.72f), sw, StrokeCap.Round)
    }
}

@Composable
fun RepeatIcon(tint: Color, isOne: Boolean, size: Dp = 20.dp) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width; val h = this.size.height; val sw = w * 0.09f
            drawRoundRect(
                tint, Offset(w * 0.16f, h * 0.24f), Size(w * 0.68f, h * 0.52f),
                CornerRadius(w * 0.16f), style = Stroke(sw)
            )
            if (isOne) {
                drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.5f, h * 0.5f))
            }
        }
        if (isOne) {
            Text(
                text = "1",
                color = BgDark,
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 8.sp
            )
        }
    }
}

@Composable
fun HeartIcon(tint: Color, filled: Boolean, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.84f)
            cubicTo(w * 0.12f, h * 0.58f, w * 0.12f, h * 0.22f, w * 0.34f, h * 0.22f)
            cubicTo(w * 0.44f, h * 0.22f, w * 0.5f, h * 0.32f, w * 0.5f, h * 0.32f)
            cubicTo(w * 0.5f, h * 0.32f, w * 0.56f, h * 0.22f, w * 0.66f, h * 0.22f)
            cubicTo(w * 0.88f, h * 0.22f, w * 0.88f, h * 0.58f, w * 0.5f, h * 0.84f)
            close()
        }
        if (filled) drawPath(path, tint)
        else drawPath(path, tint, style = Stroke(w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ChevronDownIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        val path = Path().apply {
            moveTo(w * 0.20f, h * 0.36f); lineTo(w * 0.50f, h * 0.66f); lineTo(w * 0.80f, h * 0.36f)
        }
        drawPath(path, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun BackArrowIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        val path = Path().apply {
            moveTo(w * 0.60f, h * 0.22f); lineTo(w * 0.30f, h * 0.50f); lineTo(w * 0.60f, h * 0.78f)
        }
        drawPath(path, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun MoreDotsIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val r = this.size.width * 0.085f; val cx = this.size.width * 0.5f
        drawCircle(tint, r, Offset(cx, this.size.height * 0.22f))
        drawCircle(tint, r, Offset(cx, this.size.height * 0.50f))
        drawCircle(tint, r, Offset(cx, this.size.height * 0.78f))
    }
}

@Composable
fun PlusIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.5f, w * 0.18f), Offset(w * 0.5f, w * 0.82f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, w * 0.5f), Offset(w * 0.82f, w * 0.5f), sw, StrokeCap.Round)
    }
}

@Composable
fun QueueIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.09f
        drawLine(tint, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.84f, h * 0.28f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.52f), Offset(w * 0.68f, h * 0.52f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.76f), Offset(w * 0.52f, h * 0.76f), sw, StrokeCap.Round)
    }
}

@Composable
fun TrashIcon(tint: Color, size: Dp = 19.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.085f
        drawLine(tint, Offset(w * 0.20f, h * 0.26f), Offset(w * 0.80f, h * 0.26f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.38f, h * 0.16f), Offset(w * 0.62f, h * 0.16f), sw, StrokeCap.Round)
        drawRoundRect(
            tint, Offset(w * 0.26f, h * 0.26f), Size(w * 0.48f, h * 0.58f),
            CornerRadius(w * 0.08f), style = Stroke(sw)
        )
    }
}

@Composable
fun CloseIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val sw = w * 0.10f
        drawLine(tint, Offset(w * 0.24f, w * 0.24f), Offset(w * 0.76f, w * 0.76f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.76f, w * 0.24f), Offset(w * 0.24f, w * 0.76f), sw, StrokeCap.Round)
    }
}

@Composable
fun FolderIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.085f
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.28f)
            lineTo(w * 0.42f, h * 0.28f)
            lineTo(w * 0.52f, h * 0.40f)
            lineTo(w * 0.86f, h * 0.40f)
            lineTo(w * 0.86f, h * 0.80f)
            lineTo(w * 0.14f, h * 0.80f)
            close()
        }
        drawPath(path, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun TimerIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val sw = w * 0.085f
        val c = Offset(w * 0.5f, w * 0.55f)
        drawCircle(tint, radius = w * 0.34f, center = c, style = Stroke(sw))
        drawLine(tint, Offset(w * 0.38f, w * 0.14f), Offset(w * 0.62f, w * 0.14f), sw, StrokeCap.Round)
        drawLine(tint, c, Offset(w * 0.5f, w * 0.34f), sw, StrokeCap.Round)
        drawLine(tint, c, Offset(w * 0.66f, w * 0.55f), sw, StrokeCap.Round)
    }
}

@Composable
fun DragHandleIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.09f
        drawLine(tint, Offset(w * 0.20f, h * 0.32f), Offset(w * 0.80f, h * 0.32f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.20f, h * 0.50f), Offset(w * 0.80f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.20f, h * 0.68f), Offset(w * 0.80f, h * 0.68f), sw, StrokeCap.Round)
    }
}

@Composable
fun ArrowUpDownIcon(tint: Color, up: Boolean, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.11f
        val p = Path().apply {
            if (up) {
                moveTo(w * 0.22f, h * 0.62f); lineTo(w * 0.50f, h * 0.34f); lineTo(w * 0.78f, h * 0.62f)
            } else {
                moveTo(w * 0.22f, h * 0.38f); lineTo(w * 0.50f, h * 0.66f); lineTo(w * 0.78f, h * 0.38f)
            }
        }
        drawPath(p, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun MusicNoteGlyph(tint: Color, size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.09f
        drawLine(tint, Offset(w * 0.62f, h * 0.22f), Offset(w * 0.62f, h * 0.72f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.62f, h * 0.22f), Offset(w * 0.82f, h * 0.30f), sw, StrokeCap.Round)
        drawCircle(tint, w * 0.16f, Offset(w * 0.44f, h * 0.74f))
    }
}

// ---------------- Helpers ----------------
private fun Song.toMediaItem(): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .setArtworkUri(albumArtUri)
        .build()
    return MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setMediaMetadata(metadata)
        .build()
}

private fun requiredPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

private fun readRealSampleRateHz(filePath: String?): Int? {
    if (filePath.isNullOrBlank()) return null
    val extractor = MediaExtractor()
    return try {
        extractor.setDataSource(filePath)
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/") && format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                return format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            }
        }
        null
    } catch (_: Exception) {
        null
    } finally {
        runCatching { extractor.release() }
    }
}

// ---------------- Root App ----------------
@Composable
fun MusicAppRoot(
    themeMode: ThemeMode,
    useDynamicColor: Boolean,
    accentPreset: AccentPreset,
    crossfadeSec: Int,
    hideShortAudio: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onAccentPresetChange: (AccentPreset) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onHideShortAudioChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, requiredPermission()) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var favoriteIds by remember { mutableStateOf(LocalStore.getFavorites(context)) }
    var recentIds by remember { mutableStateOf(LocalStore.getRecentlyPlayed(context)) }
    var playCounts by remember { mutableStateOf(LocalStore.getPlayCounts(context)) }
    var playlists by remember { mutableStateOf(LocalStore.getPlaylists(context)) }

    var activeTab by remember { mutableStateOf(0) } // 0=Home, 1=Library, 2=Search, 3=Settings
    var selectedPlaylist by remember { mutableStateOf<CustomPlaylist?>(null) }
    var selectedArtist by remember { mutableStateOf<ArtistGroup?>(null) }
    var selectedAlbum by remember { mutableStateOf<AlbumGroup?>(null) }
    var selectedFolder by remember { mutableStateOf<FolderGroup?>(null) }
    var showFullPlayer by remember { mutableStateOf(false) }

    var activeQueue by remember { mutableStateOf<List<Song>>(emptyList()) }
    var queueSourceName by remember { mutableStateOf("Library") }
    var lastClearedQueue by remember { mutableStateOf<List<Song>?>(null) }
    var currentSong by remember { mutableStateOf<Song?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(0L) }
    var shuffleEnabled by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableStateOf(Player.REPEAT_MODE_OFF) }

    // Sleep timer state
    var sleepTimerRemainingSec by remember { mutableStateOf<Int?>(null) }
    var sleepAtEndOfSong by remember { mutableStateOf(false) }

    // Sheets state
    var actionTargetSong by remember { mutableStateOf<Song?>(null) }
    var playlistPickerSongs by remember { mutableStateOf<List<Song>?>(null) }
    var infoTargetSong by remember { mutableStateOf<Song?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var fullListSheet by remember { mutableStateOf<Pair<String, List<Song>>?>(null) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var pendingDeleteSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var sessionRestored by remember { mutableStateOf(false) }

    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { res ->
        if (res.resultCode == ComponentActivity.RESULT_OK && pendingDeleteSongs.isNotEmpty()) {
            val deletedIds = pendingDeleteSongs.map { it.id }.toSet()
            songs = songs.filterNot { it.id in deletedIds }
            activeQueue = activeQueue.filterNot { it.id in deletedIds }
            Toast.makeText(context, "Deleted ${deletedIds.size} track(s)", Toast.LENGTH_SHORT).show()
        }
        pendingDeleteSongs = emptyList()
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching {
            val json = LocalStore.exportPlaylistsToJson(playlists, songs)
            context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            Toast.makeText(context, "Playlists exported as JSON", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
        }
    }

    val exportM3uLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching {
            val m3u = LocalStore.exportPlaylistsToM3u(playlists, songs)
            context.contentResolver.openOutputStream(uri)?.use { it.write(m3u.toByteArray()) }
            Toast.makeText(context, "Playlists exported as M3U", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
        }
    }

    val importPlaylistLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val updated = LocalStore.importPlaylistsFromText(context, text, "Imported Playlist", songs)
            playlists = updated
            Toast.makeText(context, "Import complete", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Import failed", Toast.LENGTH_SHORT).show()
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    var mediaController by remember { mutableStateOf<MediaController?>(null) }

    DisposableEffect(context) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            runCatching {
                val c = future.get()
                mediaController = c
                isPlaying = c.isPlaying
                shuffleEnabled = c.shuffleModeEnabled
                repeatMode = c.repeatMode
                c.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
                    override fun onShuffleModeEnabledChanged(enabled: Boolean) { shuffleEnabled = enabled }
                    override fun onRepeatModeChanged(mode: Int) { repeatMode = mode }
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        if (sleepAtEndOfSong) {
                            sleepAtEndOfSong = false
                            c.pause()
                            Toast.makeText(context, "Sleep timer stopped playback", Toast.LENGTH_SHORT).show()
                        }
                        val id = mediaItem?.mediaId?.toLongOrNull() ?: return
                        val matched = songs.find { it.id == id } ?: activeQueue.find { it.id == id }
                        if (matched != null) {
                            currentSong = matched
                            recentIds = LocalStore.addRecentlyPlayed(context, matched.id)
                            playCounts = LocalStore.incrementPlayCount(context, matched.id)
                            val qIds = activeQueue.map { it.id }.ifEmpty { listOf(matched.id) }
                            LocalStore.saveLastSession(context, matched.id, c.currentPosition.coerceAtLeast(0L), qIds, queueSourceName)
                        }
                    }
                })
            }
        }, MoreExecutors.directExecutor())

        onDispose {
            mediaController?.release()
            mediaController = null
        }
    }

    LaunchedEffect(hasPermission, hideShortAudio) {
        if (hasPermission) {
            val minDur = if (hideShortAudio) 30_000L else 0L
            songs = withContext(Dispatchers.IO) { loadDeviceSongs(context, minDur) }
        }
    }

    // Restore last playback session once after songs & controller are ready
    LaunchedEffect(songs, mediaController, sessionRestored) {
        val c = mediaController ?: return@LaunchedEffect
        if (sessionRestored || songs.isEmpty()) return@LaunchedEffect
        sessionRestored = true
        if (c.currentMediaItem != null) {
            val id = c.currentMediaItem?.mediaId?.toLongOrNull()
            currentSong = songs.find { it.id == id }
            return@LaunchedEffect
        }
        val last = LocalStore.getLastSession(context) ?: return@LaunchedEffect
        val songMap = songs.associateBy { it.id }
        val restoredQueue = last.queueIds.mapNotNull { songMap[it] }.ifEmpty {
            listOfNotNull(songMap[last.songId])
        }
        if (restoredQueue.isNotEmpty()) {
            val startIdx = restoredQueue.indexOfFirst { it.id == last.songId }.coerceAtLeast(0)
            activeQueue = restoredQueue
            queueSourceName = last.sourceName
            currentSong = restoredQueue[startIdx]
            positionMs = last.positionMs
            durationMs = restoredQueue[startIdx].durationMs
            c.setMediaItems(restoredQueue.map { it.toMediaItem() }, startIdx, last.positionMs)
            c.prepare()
        }
    }

    // Position ticker + periodic session save
    LaunchedEffect(mediaController, isPlaying) {
        var tickCount = 0
        while (true) {
            val c = mediaController
            if (c != null) {
                positionMs = c.currentPosition.coerceAtLeast(0L)
                durationMs = c.duration.takeIf { it > 0L } ?: (currentSong?.durationMs ?: 0L)
                tickCount++
                if (isPlaying && tickCount % 10 == 0 && currentSong != null) {
                    val qIds = activeQueue.map { it.id }.ifEmpty { listOf(currentSong!!.id) }
                    LocalStore.saveLastSession(context, currentSong!!.id, positionMs, qIds, queueSourceName)
                }
            }
            delay(if (isPlaying) 300 else 800)
        }
    }

    // Sleep timer countdown
    LaunchedEffect(sleepTimerRemainingSec) {
        val rem = sleepTimerRemainingSec ?: return@LaunchedEffect
        if (rem <= 0) {
            sleepTimerRemainingSec = null
            mediaController?.pause()
            Toast.makeText(context, "Sleep timer finished", Toast.LENGTH_SHORT).show()
            return@LaunchedEffect
        }
        delay(1000L)
        sleepTimerRemainingSec = rem - 1
    }

    fun playSongFromQueue(song: Song, queue: List<Song>, sourceName: String = "Library") {
        val c = mediaController ?: return
        val safeQueue = if (queue.isEmpty()) listOf(song) else queue
        val idx = safeQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        activeQueue = safeQueue
        queueSourceName = sourceName
        currentSong = safeQueue[idx]
        c.setMediaItems(safeQueue.map { it.toMediaItem() }, idx, 0L)
        c.prepare()
        c.play()
        recentIds = LocalStore.addRecentlyPlayed(context, song.id)
        playCounts = LocalStore.incrementPlayCount(context, song.id)
        LocalStore.saveLastSession(context, song.id, 0L, safeQueue.map { it.id }, sourceName)
    }

    fun playNextInQueue(song: Song) {
        val c = mediaController
        if (c == null || currentSong == null) {
            playSongFromQueue(song, listOf(song), "Queue")
            return
        }
        val insertIdx = (c.currentMediaItemIndex + 1).coerceAtMost(c.mediaItemCount)
        c.addMediaItem(insertIdx, song.toMediaItem())
        val list = activeQueue.toMutableList()
        list.add(insertIdx.coerceAtMost(list.size), song)
        activeQueue = list
        Toast.makeText(context, "Playing next: ${song.title}", Toast.LENGTH_SHORT).show()
    }

    fun addToQueue(song: Song) {
        val c = mediaController
        if (c == null || currentSong == null) {
            playSongFromQueue(song, listOf(song), "Queue")
            return
        }
        c.addMediaItem(song.toMediaItem())
        activeQueue = activeQueue + song
        Toast.makeText(context, "Added to queue", Toast.LENGTH_SHORT).show()
    }

    fun removeFromQueueAt(index: Int) {
        val c = mediaController ?: return
        if (index in activeQueue.indices && index < c.mediaItemCount) {
            c.removeMediaItem(index)
            activeQueue = activeQueue.toMutableList().also { it.removeAt(index) }
        }
    }

    fun clearQueueAfterCurrent() {
        val c = mediaController ?: return
        val curIdx = c.currentMediaItemIndex
        val keep = if (curIdx in activeQueue.indices) listOf(activeQueue[curIdx]) else emptyList()
        lastClearedQueue = activeQueue
        if (c.mediaItemCount > curIdx + 1) {
            c.removeMediaItems(curIdx + 1, c.mediaItemCount)
        }
        if (curIdx > 0) {
            c.removeMediaItems(0, curIdx)
        }
        activeQueue = keep
        Toast.makeText(context, "Queue cleared (tap Undo in Up Next)", Toast.LENGTH_SHORT).show()
    }

    fun undoClearQueue() {
        val prev = lastClearedQueue ?: return
        val c = mediaController ?: return
        val cur = currentSong ?: return
        val curPos = c.currentPosition.coerceAtLeast(0L)
        val wasPlaying = c.isPlaying
        val idx = prev.indexOfFirst { it.id == cur.id }.coerceAtLeast(0)
        activeQueue = prev
        c.setMediaItems(prev.map { it.toMediaItem() }, idx, curPos)
        c.prepare()
        if (wasPlaying) c.play()
        lastClearedQueue = null
    }

    fun requestDeleteSongs(targets: List<Song>) {
        if (targets.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val uris = targets.map { it.uri }
                val pi = MediaStore.createDeleteRequest(context.contentResolver, uris)
                pendingDeleteSongs = targets
                deleteLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
            }.onFailure {
                Toast.makeText(context, "Cannot delete selected file(s)", Toast.LENGTH_SHORT).show()
            }
        } else {
            var count = 0
            val deleted = mutableSetOf<Long>()
            targets.forEach { song ->
                runCatching {
                    val rows = context.contentResolver.delete(song.uri, null, null)
                    if (rows > 0) { count++; deleted.add(song.id) }
                }
            }
            if (deleted.isNotEmpty()) {
                songs = songs.filterNot { it.id in deleted }
                activeQueue = activeQueue.filterNot { it.id in deleted }
                Toast.makeText(context, "Deleted $count track(s)", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Delete denied on this device", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val dominantGlow by produceState(initialValue = ActiveGlowColor, currentSong) {
        value = extractDominantColor(context, currentSong)
    }

    val albums = remember(songs) { buildAlbumGroups(songs) }
    val artists = remember(songs) { buildArtistGroups(songs) }
    val folders = remember(songs) { buildFolderGroups(songs) }
    val todayMix = remember(songs) { buildTodayMix(songs) }

    BackHandler(
        enabled = showFullPlayer || selectedPlaylist != null || selectedArtist != null ||
            selectedAlbum != null || selectedFolder != null
    ) {
        when {
            showFullPlayer -> showFullPlayer = false
            selectedAlbum != null -> selectedAlbum = null
            selectedArtist != null -> selectedArtist = null
            selectedFolder != null -> selectedFolder = null
            selectedPlaylist != null -> selectedPlaylist = null
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(BgDark)) {
        // Subtle ambient glow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(dominantGlow.copy(alpha = 0.24f), BgDark.copy(alpha = 0f))
                    )
                )
        )

        if (!hasPermission) {
            PermissionScreen { permLauncher.launch(requiredPermission()) }
        } else {
            val bottomPadding = if (currentSong != null) 172.dp else 98.dp

            when {
                selectedPlaylist != null -> {
                    val pl = selectedPlaylist!!
                    val isSpecial = pl.id == "__FAV__" || pl.id == "__RECENT__" || pl.id == "__MOST__"
                    val livePl = if (isSpecial) pl else playlists.find { it.id == pl.id } ?: pl
                    val songMap = songs.associateBy { it.id }
                    val plSongs = when (livePl.id) {
                        "__FAV__" -> songs.filter { it.id in favoriteIds }
                        "__RECENT__" -> recentIds.mapNotNull { songMap[it] }
                        "__MOST__" -> songs.filter { (playCounts[it.id] ?: 0) > 0 }
                            .sortedByDescending { playCounts[it.id] ?: 0 }
                        else -> livePl.songIds.mapNotNull { songMap[it] }
                    }
                    PlaylistDetailFullScreen(
                        playlist = livePl,
                        songs = plSongs,
                        currentSongId = currentSong?.id,
                        isSpecial = isSpecial,
                        bottomPadding = bottomPadding,
                        onBack = { selectedPlaylist = null },
                        onPlayAll = { if (plSongs.isNotEmpty()) playSongFromQueue(plSongs.first(), plSongs, livePl.name) },
                        onShuffleAll = {
                            if (plSongs.isNotEmpty()) {
                                val shuffled = plSongs.shuffled()
                                playSongFromQueue(shuffled.first(), shuffled, livePl.name)
                            }
                        },
                        onSongClick = { playSongFromQueue(it, plSongs, livePl.name) },
                        onSongMore = { actionTargetSong = it },
                        onRemoveSong = if (!isSpecial) { song ->
                            val updated = LocalStore.removeSongFromPlaylist(context, livePl.id, song.id)
                            playlists = updated
                        } else null,
                        onMoveSong = if (!isSpecial) { fromIdx, toIdx ->
                            val ids = livePl.songIds.toMutableList()
                            if (fromIdx in ids.indices && toIdx in ids.indices) {
                                val item = ids.removeAt(fromIdx)
                                ids.add(toIdx, item)
                                playlists = LocalStore.reorderPlaylistSongs(context, livePl.id, ids)
                            }
                        } else null,
                        onRename = { newName ->
                            val clean = newName.trim()
                            if (!isSpecial && clean.isNotEmpty()) {
                                val updated = playlists.map { if (it.id == livePl.id) it.copy(name = clean) else it }
                                playlists = updated
                                LocalStore.savePlaylists(context, updated)
                                selectedPlaylist = livePl.copy(name = clean)
                            }
                        },
                        onDeletePlaylist = {
                            if (!isSpecial) {
                                val updated = playlists.filterNot { it.id == livePl.id }
                                playlists = updated
                                LocalStore.savePlaylists(context, updated)
                                selectedPlaylist = null
                            }
                        }
                    )
                }

                selectedAlbum != null -> {
                    val alb = selectedAlbum!!
                    AlbumDetailFullScreen(
                        album = alb,
                        currentSongId = currentSong?.id,
                        bottomPadding = bottomPadding,
                        onBack = { selectedAlbum = null },
                        onPlayAll = { if (alb.songs.isNotEmpty()) playSongFromQueue(alb.songs.first(), alb.songs, alb.name) },
                        onShuffleAll = {
                            if (alb.songs.isNotEmpty()) {
                                val sh = alb.songs.shuffled()
                                playSongFromQueue(sh.first(), sh, alb.name)
                            }
                        },
                        onSongClick = { playSongFromQueue(it, alb.songs, alb.name) },
                        onSongMore = { actionTargetSong = it }
                    )
                }

                selectedArtist != null -> {
                    val art = selectedArtist!!
                    ArtistDetailFullScreen(
                        artist = art,
                        currentSongId = currentSong?.id,
                        bottomPadding = bottomPadding,
                        onBack = { selectedArtist = null },
                        onPlayAll = { if (art.songs.isNotEmpty()) playSongFromQueue(art.songs.first(), art.songs, art.name) },
                        onAlbumClick = { selectedAlbum = it },
                        onSongClick = { playSongFromQueue(it, art.songs, art.name) },
                        onSongMore = { actionTargetSong = it }
                    )
                }

                selectedFolder != null -> {
                    val fld = selectedFolder!!
                    FolderDetailFullScreen(
                        folder = fld,
                        currentSongId = currentSong?.id,
                        bottomPadding = bottomPadding,
                        onBack = { selectedFolder = null },
                        onPlayAll = { if (fld.songs.isNotEmpty()) playSongFromQueue(fld.songs.first(), fld.songs, fld.name) },
                        onShuffleAll = {
                            if (fld.songs.isNotEmpty()) {
                                val sh = fld.songs.shuffled()
                                playSongFromQueue(sh.first(), sh, fld.name)
                            }
                        },
                        onSongClick = { playSongFromQueue(it, fld.songs, fld.name) },
                        onSongMore = { actionTargetSong = it }
                    )
                }

                else -> {
                    when (activeTab) {
                        0 -> HomeScreen(
                            songs = songs,
                            favoriteIds = favoriteIds,
                            recentIds = recentIds,
                            playCounts = playCounts,
                            todayMix = todayMix,
                            currentSongId = currentSong?.id,
                            bottomPadding = bottomPadding,
                            onSongClick = { s, list, src -> playSongFromQueue(s, list, src) },
                            onSongMore = { actionTargetSong = it },
                            onSeeAll = { title, list -> fullListSheet = title to list },
                            onOpenPlaylist = { selectedPlaylist = it }
                        )

                        1 -> LibraryScreen(
                            songs = songs,
                            playlists = playlists,
                            artists = artists,
                            albums = albums,
                            folders = folders,
                            favoriteIds = favoriteIds,
                            recentIds = recentIds,
                            playCounts = playCounts,
                            currentSongId = currentSong?.id,
                            bottomPadding = bottomPadding,
                            onSongClick = { s, list, src -> playSongFromQueue(s, list, src) },
                            onPlayNext = { playNextInQueue(it) },
                            onSongMore = { actionTargetSong = it },
                            onToggleFav = { favoriteIds = LocalStore.toggleFavorite(context, it.id) },
                            onCreatePlaylist = { showCreatePlaylistDialog = true },
                            onOpenPlaylist = { selectedPlaylist = it },
                            onOpenArtist = { selectedArtist = it },
                            onOpenAlbum = { selectedAlbum = it },
                            onOpenFolder = { selectedFolder = it },
                            onAddMultipleToPlaylist = { playlistPickerSongs = it },
                            onDeleteMultipleRequest = { requestDeleteSongs(it) }
                        )

                        2 -> SearchScreen(
                            songs = songs,
                            artists = artists,
                            albums = albums,
                            currentSongId = currentSong?.id,
                            bottomPadding = bottomPadding,
                            onSongClick = { s, list -> playSongFromQueue(s, list, "Search") },
                            onSongMore = { actionTargetSong = it },
                            onArtistClick = { selectedArtist = it },
                            onAlbumClick = { selectedAlbum = it }
                        )

                        3 -> SettingsScreen(
                            themeMode = themeMode,
                            useDynamicColor = useDynamicColor,
                            accentPreset = accentPreset,
                            crossfadeSec = crossfadeSec,
                            hideShortAudio = hideShortAudio,
                            sleepTimerRemainingSec = sleepTimerRemainingSec,
                            sleepAtEndOfSong = sleepAtEndOfSong,
                            bottomPadding = bottomPadding,
                            onThemeModeChange = onThemeModeChange,
                            onDynamicColorChange = onDynamicColorChange,
                            onAccentPresetChange = onAccentPresetChange,
                            onCrossfadeChange = onCrossfadeChange,
                            onHideShortAudioChange = onHideShortAudioChange,
                            onOpenSleepTimer = { showSleepTimerSheet = true },
                            onExportJson = { exportJsonLauncher.launch("suaralokal_playlists.json") },
                            onExportM3u = { exportM3uLauncher.launch("suaralokal_playlists.m3u") },
                            onImportPlaylists = { importPlaylistLauncher.launch(arrayOf("*/*")) }
                        )
                    }
                }
            }

            // Floating Mini Player + Bottom Navigation (Glassmorphism)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (currentSong != null) {
                    val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
                    MiniPlayerBar(
                        song = currentSong!!,
                        isPlaying = isPlaying,
                        progress = progress,
                        onOpenFull = { showFullPlayer = true },
                        onTogglePlay = {
                            mediaController?.let { if (it.isPlaying) it.pause() else it.play() }
                        },
                        onNext = { mediaController?.seekToNextMediaItem() },
                        onPrev = { mediaController?.seekToPreviousMediaItem() }
                    )
                }

                BottomNavBar(
                    activeTab = activeTab,
                    onTabSelected = {
                        activeTab = it
                        selectedPlaylist = null
                        selectedArtist = null
                        selectedAlbum = null
                        selectedFolder = null
                    }
                )
            }
        }

        // Full Now Playing Screen
        AnimatedVisibility(
            visible = showFullPlayer && currentSong != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            currentSong?.let { song ->
                NowPlayingFullScreen(
                    song = song,
                    queue = activeQueue,
                    hasUndoQueue = lastClearedQueue != null,
                    sourceName = queueSourceName,
                    isPlaying = isPlaying,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    shuffleEnabled = shuffleEnabled,
                    repeatMode = repeatMode,
                    isFavorite = song.id in favoriteIds,
                    glowColor = dominantGlow,
                    sleepTimerRemainingSec = sleepTimerRemainingSec,
                    sleepAtEndOfSong = sleepAtEndOfSong,
                    onDismiss = { showFullPlayer = false },
                    onTogglePlay = {
                        mediaController?.let { if (it.isPlaying) it.pause() else it.play() }
                    },
                    onSeek = { mediaController?.seekTo(it) },
                    onNext = { mediaController?.seekToNextMediaItem() },
                    onPrev = { mediaController?.seekToPreviousMediaItem() },
                    onToggleShuffle = {
                        mediaController?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
                    },
                    onCycleRepeat = {
                        mediaController?.let {
                            it.repeatMode = when (it.repeatMode) {
                                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                else -> Player.REPEAT_MODE_OFF
                            }
                        }
                    },
                    onToggleFav = { favoriteIds = LocalStore.toggleFavorite(context, song.id) },
                    onJumpToQueueIndex = { idx ->
                        mediaController?.seekTo(idx, 0L)
                    },
                    onRemoveQueueIndex = { removeFromQueueAt(it) },
                    onClearQueue = { clearQueueAfterCurrent() },
                    onUndoClearQueue = { undoClearQueue() },
                    onOpenSleepTimer = { showSleepTimerSheet = true },
                    onMore = { actionTargetSong = song }
                )
            }
        }
    }

    // Unified SongActionSheet
    actionTargetSong?.let { song ->
        SongActionSheet(
            song = song,
            isFavorite = song.id in favoriteIds,
            onDismiss = { actionTargetSong = null },
            onPlayNext = { playNextInQueue(song); actionTargetSong = null },
            onAddToQueue = { addToQueue(song); actionTargetSong = null },
            onAddToPlaylist = { playlistPickerSongs = listOf(song); actionTargetSong = null },
            onToggleFavorite = { favoriteIds = LocalStore.toggleFavorite(context, song.id); actionTargetSong = null },
            onTrackInfo = { infoTargetSong = song; actionTargetSong = null },
            onDelete = { requestDeleteSongs(listOf(song)); actionTargetSong = null }
        )
    }

    // Playlist Picker Sheet (supports single & multi-select)
    playlistPickerSongs?.let { targets ->
        PlaylistPickerSheet(
            playlists = playlists,
            selectedCount = targets.size,
            onDismiss = { playlistPickerSongs = null },
            onPick = { pl ->
                playlists = LocalStore.addSongsToPlaylist(context, pl.id, targets.map { it.id })
                Toast.makeText(context, "Added ${targets.size} track(s) to ${pl.name}", Toast.LENGTH_SHORT).show()
                playlistPickerSongs = null
            },
            onCreateNew = { name ->
                playlists = LocalStore.createPlaylist(context, name, targets.map { it.id })
                Toast.makeText(context, "Created $name", Toast.LENGTH_SHORT).show()
                playlistPickerSongs = null
            }
        )
    }

    // Track Info Sheet with real sample rate
    infoTargetSong?.let { song ->
        TrackInfoSheet(song = song, onDismiss = { infoTargetSong = null })
    }

    // Sleep Timer Sheet
    if (showSleepTimerSheet) {
        SleepTimerSheet(
            remainingSec = sleepTimerRemainingSec,
            endOfSong = sleepAtEndOfSong,
            onDismiss = { showSleepTimerSheet = false },
            onSetMinutes = { mins ->
                sleepAtEndOfSong = false
                sleepTimerRemainingSec = mins * 60
                showSleepTimerSheet = false
                Toast.makeText(context, "Sleep timer: $mins min", Toast.LENGTH_SHORT).show()
            },
            onSetEndOfSong = {
                sleepTimerRemainingSec = null
                sleepAtEndOfSong = true
                showSleepTimerSheet = false
                Toast.makeText(context, "Sleep timer: End of song", Toast.LENGTH_SHORT).show()
            },
            onCancel = {
                sleepTimerRemainingSec = null
                sleepAtEndOfSong = false
                showSleepTimerSheet = false
                Toast.makeText(context, "Sleep timer turned off", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Create Playlist Dialog
    if (showCreatePlaylistDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = SurfaceSolid,
            title = { Text("New Playlist", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Playlist name", color = TextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentMint,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        playlists = LocalStore.createPlaylist(context, name)
                        showCreatePlaylistDialog = false
                    }
                }) { Text("Create", color = AccentMint) }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Full Song List Sheet
    fullListSheet?.let { (title, list) ->
        FullSongListSheet(
            title = title,
            songs = list,
            currentSongId = currentSong?.id,
            onDismiss = { fullListSheet = null },
            onSongClick = { playSongFromQueue(it, list, title); fullListSheet = null },
            onSongMore = { actionTargetSong = it }
        )
    }
}

// ---------------- Shared Components ----------------
@Composable
fun PermissionScreen(onGrant: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MusicNoteGlyph(AccentMint, 48.dp)
        Spacer(Modifier.height(16.dp))
        Text("Local Music Access", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "Allow storage permission so your offline library can be scanned and played.",
            color = TextSecondary,
            textAlign = TextAlign.Center,
            fontSize = 14.sp
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onGrant,
            colors = ButtonDefaults.buttonColors(containerColor = AccentMint, contentColor = BgDark),
            shape = RoundedCornerShape(24.dp)
        ) {
            Text("Grant Permission", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun AlbumArt(song: Song?, size: Dp, cornerRadius: Dp = 12.dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bmp by produceState<Bitmap?>(initialValue = song?.let { artBitmapCache.get(it.id) }, song?.id) {
        value = if (song == null) null else loadSongBitmap(context, song)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(SurfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp!!.asImageBitmap(),
                contentDescription = song?.album,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            MusicNoteGlyph(TextSecondary.copy(alpha = 0.6f), size * 0.44f)
        }
    }
}

@Composable
fun MiniPlayerBar(
    song: Song,
    isPlaying: Boolean,
    progress: Float,
    onOpenFull: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit
) {
    var dragX by remember { mutableStateOf(0f) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(RoundedCornerShape(32.dp), alpha = 0.80f)
            .clickable(onClick = onOpenFull)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragX < -60f) onNext()
                        else if (dragX > 60f) onPrev()
                        dragX = 0f
                    },
                    onHorizontalDrag = { _, delta -> dragX += delta }
                )
            }
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArt(song, 44.dp, 12.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        song.title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        song.artist,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onTogglePlay) {
                    if (isPlaying) PauseIcon(TextPrimary, 20.dp) else PlayIcon(TextPrimary, 20.dp)
                }
                IconButton(onClick = onNext) {
                    NextIcon(TextPrimary, 20.dp)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(TextSecondary.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.dp)
                        .background(AccentMint)
                )
            }
        }
    }
}

@Composable
fun BottomNavBar(activeTab: Int, onTabSelected: (Int) -> Unit) {
    val items = listOf("Home", "Library", "Search", "Settings")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .glassSurface(RoundedCornerShape(31.dp), alpha = 0.80f)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { idx, label ->
            val selected = activeTab == idx
            val tint = if (selected) AccentMint else TextSecondary
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { onTabSelected(idx) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                when (idx) {
                    0 -> HomeIcon(tint, 20.dp)
                    1 -> LibraryIcon(tint, 20.dp)
                    2 -> SearchIcon(tint, 20.dp)
                    else -> SettingsIcon(tint, 20.dp)
                }
                Spacer(Modifier.height(2.dp))
                Text(label, color = tint, fontSize = 10.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}

@Composable
fun CleanSongRow(
    song: Song,
    isActive: Boolean,
    isSelected: Boolean = false,
    showTrailingMore: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onMore: () -> Unit,
    trailingExtra: (@Composable () -> Unit)? = null
) {
    val bg = when {
        isSelected -> AccentMint.copy(alpha = 0.18f)
        isActive -> AccentMint.copy(alpha = 0.11f)
        else -> Color.Transparent
    }
    @OptIn(ExperimentalFoundationApi::class)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArt(song, 48.dp, 10.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                song.title,
                color = if (isActive) AccentMint else TextPrimary,
                fontSize = 14.5.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "${song.artist} • ${formatTime(song.durationMs)}",
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailingExtra?.invoke()
        if (showTrailingMore) {
            IconButton(onClick = onMore) {
                MoreDotsIcon(TextSecondary, 18.dp)
            }
        }
    }
}

// ---------------- Screens ----------------
@Composable
fun HomeScreen(
    songs: List<Song>,
    favoriteIds: Set<Long>,
    recentIds: List<Long>,
    playCounts: Map<Long, Int>,
    todayMix: MixPlaylist?,
    currentSongId: Long?,
    bottomPadding: Dp,
    onSongClick: (Song, List<Song>, String) -> Unit,
    onSongMore: (Song) -> Unit,
    onSeeAll: (String, List<Song>) -> Unit,
    onOpenPlaylist: (CustomPlaylist) -> Unit
) {
    val songMap = remember(songs) { songs.associateBy { it.id } }
    val recentSongs = remember(recentIds, songMap) { recentIds.mapNotNull { songMap[it] }.take(12) }
    val topSongs = remember(songs, playCounts) {
        songs.filter { (playCounts[it.id] ?: 0) > 0 }
            .sortedByDescending { playCounts[it.id] ?: 0 }
            .take(10)
    }
    val favSongs = remember(songs, favoriteIds) { songs.filter { it.id in favoriteIds } }
    val newlyAdded = remember(songs) { songs.sortedByDescending { it.dateAdded }.take(10) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(top = 18.dp, bottom = bottomPadding)
    ) {
        item {
            Text(
                "Home",
                color = TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(16.dp))
        }

        // Quick shortcuts
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickCard("Favorites", "${favSongs.size} tracks", Modifier.weight(1f)) {
                    onOpenPlaylist(CustomPlaylist("__FAV__", "Favorites", favSongs.map { it.id }))
                }
                QuickCard("Recent", "${recentSongs.size} tracks", Modifier.weight(1f)) {
                    onOpenPlaylist(CustomPlaylist("__RECENT__", "Recently Played", recentIds))
                }
                QuickCard("Most Played", "${topSongs.size} tracks", Modifier.weight(1f)) {
                    onOpenPlaylist(CustomPlaylist("__MOST__", "Most Played", topSongs.map { it.id }))
                }
            }
            Spacer(Modifier.height(20.dp))
        }

        if (todayMix != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .glassSurface(RoundedCornerShape(22.dp), alpha = 0.72f)
                        .clickable { onSongClick(todayMix.songs.first(), todayMix.songs, todayMix.title) }
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("DAILY MIX", color = AccentMint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(todayMix.title, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text(todayMix.subtitle, color = TextSecondary, fontSize = 12.5.sp)
                        }
                        Box(
                            modifier = Modifier.size(46.dp).clip(CircleShape).background(AccentMint),
                            contentAlignment = Alignment.Center
                        ) {
                            PlayIcon(BgDark, 20.dp)
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            }
        }

        if (recentSongs.isNotEmpty()) {
            item {
                SectionHeader("Recently Played") { onSeeAll("Recently Played", recentIds.mapNotNull { songMap[it] }) }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentSongs) { s ->
                        Column(
                            modifier = Modifier
                                .width(116.dp)
                                .clickable { onSongClick(s, recentSongs, "Recently Played") }
                        ) {
                            AlbumArt(s, 116.dp, 14.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                s.title,
                                color = if (s.id == currentSongId) AccentMint else TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                s.artist,
                                color = TextSecondary,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            }
        }

        if (topSongs.isNotEmpty()) {
            item {
                SectionHeader("Most Played") { onSeeAll("Most Played", topSongs) }
            }
            items(topSongs.take(5)) { s ->
                CleanSongRow(
                    song = s,
                    isActive = s.id == currentSongId,
                    onClick = { onSongClick(s, topSongs, "Most Played") },
                    onMore = { onSongMore(s) }
                )
            }
            item { Spacer(Modifier.height(16.dp)) }
        }

        if (newlyAdded.isNotEmpty()) {
            item {
                SectionHeader("Recently Added") { onSeeAll("Recently Added", songs.sortedByDescending { it.dateAdded }) }
            }
            items(newlyAdded.take(6)) { s ->
                CleanSongRow(
                    song = s,
                    isActive = s.id == currentSongId,
                    onClick = { onSongClick(s, newlyAdded, "Recently Added") },
                    onMore = { onSongMore(s) }
                )
            }
        }
    }
}

@Composable
private fun QuickCard(title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .glassSurface(RoundedCornerShape(16.dp), alpha = 0.70f)
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, color = TextSecondary, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun SectionHeader(title: String, onSeeAll: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        if (onSeeAll != null) {
            Text(
                "See all",
                color = AccentMint,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable(onClick = onSeeAll)
            )
        }
    }
}

@Composable
fun LibraryScreen(
    songs: List<Song>,
    playlists: List<CustomPlaylist>,
    artists: List<ArtistGroup>,
    albums: List<AlbumGroup>,
    folders: List<FolderGroup>,
    favoriteIds: Set<Long>,
    recentIds: List<Long>,
    playCounts: Map<Long, Int>,
    currentSongId: Long?,
    bottomPadding: Dp,
    onSongClick: (Song, List<Song>, String) -> Unit,
    onPlayNext: (Song) -> Unit,
    onSongMore: (Song) -> Unit,
    onToggleFav: (Song) -> Unit,
    onCreatePlaylist: () -> Unit,
    onOpenPlaylist: (CustomPlaylist) -> Unit,
    onOpenArtist: (ArtistGroup) -> Unit,
    onOpenAlbum: (AlbumGroup) -> Unit,
    onOpenFolder: (FolderGroup) -> Unit,
    onAddMultipleToPlaylist: (List<Song>) -> Unit,
    onDeleteMultipleRequest: (List<Song>) -> Unit
) {
    var filter by remember { mutableStateOf(LibraryFilter.ALL) }
    var sortOption by remember { mutableStateOf(SortOption.TITLE) }
    var showSortMenu by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val sortedSongs = remember(songs, sortOption) {
        when (sortOption) {
            SortOption.TITLE -> songs.sortedBy { it.title.lowercase() }
            SortOption.ARTIST -> songs.sortedBy { it.artist.lowercase() }
            SortOption.DURATION -> songs.sortedByDescending { it.durationMs }
            SortOption.RECENT -> songs.sortedByDescending { it.dateAdded }
        }
    }

    val selectedSongs = remember(selectedIds, sortedSongs) {
        sortedSongs.filter { it.id in selectedIds }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Library", color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Box {
                    Text(
                        sortOption.label,
                        color = AccentMint,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceSolid.copy(alpha = 0.72f))
                            .clickable { showSortMenu = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        containerColor = SurfaceSolid
                    ) {
                        SortOption.values().forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt.label, color = if (opt == sortOption) AccentMint else TextPrimary) },
                                onClick = { sortOption = opt; showSortMenu = false }
                            )
                        }
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    LibraryFilter.ALL to "Songs",
                    LibraryFilter.PLAYLISTS to "Playlists",
                    LibraryFilter.ARTISTS to "Artists",
                    LibraryFilter.ALBUMS to "Albums",
                    LibraryFilter.FOLDERS to "Folders"
                )
                items(tabs) { (f, label) ->
                    val active = filter == f
                    Text(
                        label,
                        color = if (active) BgDark else TextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (active) AccentMint else SurfaceSolid.copy(alpha = 0.72f))
                            .clickable { filter = f; selectedIds = emptySet() }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            when (filter) {
                LibraryFilter.ALL -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = bottomPadding)) {
                        items(sortedSongs, key = { it.id }) { song ->
                            val isSel = song.id in selectedIds
                            CleanSongRow(
                                song = song,
                                isActive = song.id == currentSongId,
                                isSelected = isSel,
                                onClick = {
                                    if (selectedIds.isNotEmpty()) {
                                        selectedIds = if (isSel) selectedIds - song.id else selectedIds + song.id
                                    } else {
                                        onSongClick(song, sortedSongs, "Library")
                                    }
                                },
                                onLongClick = {
                                    selectedIds = if (isSel) selectedIds - song.id else selectedIds + song.id
                                },
                                onMore = { onSongMore(song) }
                            )
                        }
                    }
                }

                LibraryFilter.PLAYLISTS -> {
                    LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glassSurface(RoundedCornerShape(16.dp), alpha = 0.72f)
                                    .clickable(onClick = onCreatePlaylist)
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlusIcon(AccentMint, 20.dp)
                                Spacer(Modifier.width(12.dp))
                                Text("Create New Playlist", color = AccentMint, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        item {
                            PlaylistRowItem("Favorites", "${favoriteIds.size} tracks") {
                                onOpenPlaylist(CustomPlaylist("__FAV__", "Favorites", favoriteIds.toList()))
                            }
                            PlaylistRowItem("Recently Played", "${recentIds.size} tracks") {
                                onOpenPlaylist(CustomPlaylist("__RECENT__", "Recently Played", recentIds))
                            }
                            PlaylistRowItem("Most Played", "${playCounts.count { it.value > 0 }} tracks") {
                                onOpenPlaylist(CustomPlaylist("__MOST__", "Most Played", emptyList()))
                            }
                        }
                        items(playlists, key = { it.id }) { pl ->
                            PlaylistRowItem(pl.name, "${pl.songIds.size} tracks") {
                                onOpenPlaylist(pl)
                            }
                        }
                        item { Spacer(Modifier.height(bottomPadding)) }
                    }
                }

                LibraryFilter.ARTISTS -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = bottomPadding)) {
                        items(artists) { art ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenArtist(art) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AlbumArt(art.songs.firstOrNull(), 48.dp, 24.dp)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(art.name, color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text("${art.songs.size} tracks • ${art.albums.size} albums", color = TextSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                LibraryFilter.ALBUMS -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(albums) { alb ->
                            Column(modifier = Modifier.clickable { onOpenAlbum(alb) }) {
                                AlbumArt(alb.songs.firstOrNull(), 170.dp, 16.dp, Modifier.fillMaxWidth().aspectRatio(1f))
                                Spacer(Modifier.height(6.dp))
                                Text(alb.name, color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(alb.artist, color = TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                LibraryFilter.FOLDERS -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = bottomPadding)) {
                        items(folders) { fld ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenFolder(fld) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(SurfaceElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    FolderIcon(AccentMint, 20.dp)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fld.name, color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text("${fld.songs.size} tracks • ${fld.path}", color = TextSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Glass Multi-Select Bar
        AnimatedVisibility(
            visible = selectedIds.isNotEmpty(),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = bottomPadding - 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(RoundedCornerShape(32.dp), alpha = 0.88f)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${selectedIds.size} selected", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Add",
                        color = AccentMint,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            onAddMultipleToPlaylist(selectedSongs)
                            selectedIds = emptySet()
                        }
                    )
                    Text(
                        "Delete",
                        color = Color(0xFFFF6B6B),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            onDeleteMultipleRequest(selectedSongs)
                            selectedIds = emptySet()
                        }
                    )
                    Text(
                        "Cancel",
                        color = TextSecondary,
                        modifier = Modifier.clickable { selectedIds = emptySet() }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistRowItem(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            MusicNoteGlyph(AccentMint, 20.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(subtitle, color = TextSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
fun SearchScreen(
    songs: List<Song>,
    artists: List<ArtistGroup>,
    albums: List<AlbumGroup>,
    currentSongId: Long?,
    bottomPadding: Dp,
    onSongClick: (Song, List<Song>) -> Unit,
    onSongMore: (Song) -> Unit,
    onArtistClick: (ArtistGroup) -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var sortAlpha by remember { mutableStateOf(true) }
    val q = query.trim().lowercase()

    val matchedSongs = remember(songs, q) {
        if (q.isEmpty()) emptyList()
        else songs.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q)
        }
    }
    val matchedArtists = remember(artists, q, sortAlpha) {
        if (q.isEmpty()) emptyList()
        else artists.filter { it.name.lowercase().contains(q) }
            .let { if (sortAlpha) it.sortedBy { a -> a.name.lowercase() } else it.sortedByDescending { a -> a.songs.size } }
    }
    val matchedAlbums = remember(albums, q, sortAlpha) {
        if (q.isEmpty()) emptyList()
        else albums.filter { it.name.lowercase().contains(q) || it.artist.lowercase().contains(q) }
            .let { if (sortAlpha) it.sortedBy { a -> a.name.lowercase() } else it.sortedByDescending { a -> a.songs.size } }
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Search", color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            if (q.isNotEmpty()) {
                Text(
                    if (sortAlpha) "A–Z" else "Most tracks",
                    color = AccentMint,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { sortAlpha = !sortAlpha }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .glassSurface(RoundedCornerShape(24.dp), alpha = 0.78f)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SearchIcon(TextSecondary, 18.dp)
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text("Songs, artists, albums...", color = TextSecondary, fontSize = 14.sp)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                    cursorBrush = SolidColor(AccentMint),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                CloseIcon(
                    TextSecondary,
                    16.dp
                )
                Box(modifier = Modifier.size(22.dp).offset(x = (-18).dp).clickable { query = "" })
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(contentPadding = PaddingValues(bottom = bottomPadding)) {
            if (matchedArtists.isNotEmpty()) {
                item { SectionHeader("Artists") }
                items(matchedArtists.take(5)) { art ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onArtistClick(art) }.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AlbumArt(art.songs.firstOrNull(), 42.dp, 21.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(art.name, color = TextPrimary, fontWeight = FontWeight.Medium)
                    }
                }
            }
            if (matchedAlbums.isNotEmpty()) {
                item { SectionHeader("Albums") }
                items(matchedAlbums.take(5)) { alb ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onAlbumClick(alb) }.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AlbumArt(alb.songs.firstOrNull(), 42.dp, 10.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(alb.name, color = TextPrimary, fontWeight = FontWeight.Medium)
                            Text(alb.artist, color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
            if (matchedSongs.isNotEmpty()) {
                item { SectionHeader("Songs") }
                items(matchedSongs) { song ->
                    CleanSongRow(
                        song = song,
                        isActive = song.id == currentSongId,
                        onClick = { onSongClick(song, matchedSongs) },
                        onMore = { onSongMore(song) }
                    )
                }
            }
        }
    }
}

@Composable
fun PlaylistDetailFullScreen(
    playlist: CustomPlaylist,
    songs: List<Song>,
    currentSongId: Long?,
    isSpecial: Boolean,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongMore: (Song) -> Unit,
    onRemoveSong: ((Song) -> Unit)?,
    onMoveSong: ((Int, Int) -> Unit)?,
    onRename: (String) -> Unit,
    onDeletePlaylist: () -> Unit
) {
    var showRename by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { BackArrowIcon(TextPrimary) }
            Text(playlist.name, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
            if (!isSpecial) {
                Text("Rename", color = AccentMint, fontSize = 13.sp, modifier = Modifier.clickable { showRename = true }.padding(8.dp))
                IconButton(onClick = onDeletePlaylist) { TrashIcon(Color(0xFFFF6B6B)) }
            }
        }

        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onPlayAll,
                colors = ButtonDefaults.buttonColors(containerColor = AccentMint, contentColor = BgDark),
                shape = RoundedCornerShape(22.dp)
            ) { Text("Play All", fontWeight = FontWeight.SemiBold) }
            OutlinedButton(onClick = onShuffleAll, shape = RoundedCornerShape(22.dp)) {
                Text("Shuffle", color = TextPrimary)
            }
        }

        LazyColumn(contentPadding = PaddingValues(bottom = bottomPadding)) {
            itemsIndexed(songs, key = { idx, s -> "${s.id}_$idx" }) { idx, song ->
                CleanSongRow(
                    song = song,
                    isActive = song.id == currentSongId,
                    onClick = { onSongClick(song) },
                    onMore = { onSongMore(song) },
                    trailingExtra = if (!isSpecial) {
                        {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (onMoveSong != null && idx > 0) {
                                    IconButton(onClick = { onMoveSong(idx, idx - 1) }, modifier = Modifier.size(30.dp)) {
                                        ArrowUpDownIcon(TextSecondary, up = true)
                                    }
                                }
                                if (onMoveSong != null && idx < songs.lastIndex) {
                                    IconButton(onClick = { onMoveSong(idx, idx + 1) }, modifier = Modifier.size(30.dp)) {
                                        ArrowUpDownIcon(TextSecondary, up = false)
                                    }
                                }
                                if (onRemoveSong != null) {
                                    IconButton(onClick = { onRemoveSong(song) }, modifier = Modifier.size(30.dp)) {
                                        CloseIcon(TextSecondary, 14.dp)
                                    }
                                }
                            }
                        }
                    } else null
                )
            }
        }
    }

    if (showRename) {
        var newName by remember { mutableStateOf(playlist.name) }
        AlertDialog(
            onDismissRequest = { showRename = false },
            containerColor = SurfaceSolid,
            title = { Text("Rename Playlist", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentMint,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = { onRename(newName); showRename = false }) { Text("Save", color = AccentMint) }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
fun AlbumDetailFullScreen(
    album: AlbumGroup,
    currentSongId: Long?,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongMore: (Song) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { BackArrowIcon(TextPrimary) }
            Column(modifier = Modifier.weight(1f)) {
                Text(album.name, color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text("${album.artist} • ${album.songs.size} tracks", color = TextSecondary, fontSize = 12.sp)
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onPlayAll,
                colors = ButtonDefaults.buttonColors(containerColor = AccentMint, contentColor = BgDark),
                shape = RoundedCornerShape(22.dp)
            ) { Text("Play All", fontWeight = FontWeight.SemiBold) }
            OutlinedButton(onClick = onShuffleAll, shape = RoundedCornerShape(22.dp)) {
                Text("Shuffle", color = TextPrimary)
            }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = bottomPadding)) {
            items(album.songs) { song ->
                CleanSongRow(
                    song = song,
                    isActive = song.id == currentSongId,
                    onClick = { onSongClick(song) },
                    onMore = { onSongMore(song) }
                )
            }
        }
    }
}

@Composable
fun ArtistDetailFullScreen(
    artist: ArtistGroup,
    currentSongId: Long?,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    onSongClick: (Song) -> Unit,
    onSongMore: (Song) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { BackArrowIcon(TextPrimary) }
            Column(modifier = Modifier.weight(1f)) {
                Text(artist.name, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text("${artist.songs.size} tracks • ${artist.albums.size} albums", color = TextSecondary, fontSize = 12.sp)
            }
            TextButton(onClick = onPlayAll) { Text("Play All", color = AccentMint) }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = bottomPadding)) {
            if (artist.albums.isNotEmpty()) {
                item {
                    SectionHeader("Albums")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(artist.albums) { alb ->
                            Column(modifier = Modifier.width(120.dp).clickable { onAlbumClick(alb) }) {
                                AlbumArt(alb.songs.firstOrNull(), 120.dp, 12.dp)
                                Spacer(Modifier.height(4.dp))
                                Text(alb.name, color = TextPrimary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
            item { SectionHeader("Songs") }
            items(artist.songs) { song ->
                CleanSongRow(
                    song = song,
                    isActive = song.id == currentSongId,
                    onClick = { onSongClick(song) },
                    onMore = { onSongMore(song) }
                )
            }
        }
    }
}

@Composable
fun FolderDetailFullScreen(
    folder: FolderGroup,
    currentSongId: Long?,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongMore: (Song) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { BackArrowIcon(TextPrimary) }
            Column(modifier = Modifier.weight(1f)) {
                Text(folder.name, color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(folder.path, color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onPlayAll,
                colors = ButtonDefaults.buttonColors(containerColor = AccentMint, contentColor = BgDark),
                shape = RoundedCornerShape(22.dp)
            ) { Text("Play All", fontWeight = FontWeight.SemiBold) }
            OutlinedButton(onClick = onShuffleAll, shape = RoundedCornerShape(22.dp)) {
                Text("Shuffle", color = TextPrimary)
            }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = bottomPadding)) {
            items(folder.songs) { song ->
                CleanSongRow(
                    song = song,
                    isActive = song.id == currentSongId,
                    onClick = { onSongClick(song) },
                    onMore = { onSongMore(song) }
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    useDynamicColor: Boolean,
    accentPreset: AccentPreset,
    crossfadeSec: Int,
    hideShortAudio: Boolean,
    sleepTimerRemainingSec: Int?,
    sleepAtEndOfSong: Boolean,
    bottomPadding: Dp,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onAccentPresetChange: (AccentPreset) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onHideShortAudioChange: (Boolean) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onExportJson: () -> Unit,
    onExportM3u: () -> Unit,
    onImportPlaylists: () -> Unit
) {
    var eqExpanded by remember { mutableStateOf(false) }
    var eqEnabled by remember { mutableStateOf(EqualizerController.isEnabled) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomPadding)
    ) {
        Text("Settings", color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp))

        // Theme Mode
        SettingsCard("Theme") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.values().forEach { mode ->
                    val active = themeMode == mode
                    Text(
                        mode.name.lowercase().replaceFirstChar { it.uppercase() },
                        color = if (active) BgDark else TextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (active) AccentMint else SurfaceElevated)
                            .clickable { onThemeModeChange(mode) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Material You Dynamic Color", color = TextPrimary, fontSize = 14.sp)
                Switch(checked = useDynamicColor, onCheckedChange = onDynamicColorChange)
            }
            if (!useDynamicColor) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccentPreset.values().forEach { preset ->
                        val active = accentPreset == preset
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(preset.colorHex))
                                .border(if (active) 2.dp else 0.dp, TextPrimary, CircleShape)
                                .clickable { onAccentPresetChange(preset) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Playback & Library Filter
        SettingsCard("Playback & Library") {
            Text("Crossfade: ${if (crossfadeSec == 0) "Off" else "${crossfadeSec}s"}", color = TextPrimary, fontSize = 14.sp)
            Slider(
                value = crossfadeSec.toFloat(),
                onValueChange = { onCrossfadeChange(it.roundToInt()) },
                valueRange = 0f..12f,
                colors = SliderDefaults.colors(thumbColor = AccentMint, activeTrackColor = AccentMint)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Hide short audio (< 30s)", color = TextPrimary, fontSize = 14.sp)
                    Text("Skip ringtones & voice notes", color = TextSecondary, fontSize = 11.5.sp)
                }
                Switch(checked = hideShortAudio, onCheckedChange = onHideShortAudioChange)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSleepTimer).padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TimerIcon(AccentMint, 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Sleep Timer", color = TextPrimary, fontSize = 14.sp)
                }
                val label = when {
                    sleepAtEndOfSong -> "End of song"
                    sleepTimerRemainingSec != null -> "${sleepTimerRemainingSec / 60}m ${sleepTimerRemainingSec % 60}s"
                    else -> "Off"
                }
                Text(label, color = AccentMint, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }

        Spacer(Modifier.height(12.dp))

        // Equalizer with smooth animateContentSize
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(RoundedCornerShape(18.dp), alpha = 0.72f)
                .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { eqExpanded = !eqExpanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Equalizer", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(if (eqExpanded) "Hide" else "Show", color = AccentMint, fontSize = 12.5.sp)
            }
            if (eqExpanded) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Equalizer", color = TextPrimary, fontSize = 13.5.sp)
                    Switch(checked = eqEnabled, onCheckedChange = {
                        eqEnabled = it
                        EqualizerController.setEnabled(it)
                    })
                }
                val bandCount = EqualizerController.getBandCount()
                val range = EqualizerController.getBandLevelRange()
                if (bandCount > 0) {
                    for (b in 0 until bandCount) {
                        var level by remember { mutableStateOf(EqualizerController.getBandLevel(b.toShort()).toFloat()) }
                        val hz = EqualizerController.getCenterFreqHz(b.toShort())
                        Text("${if (hz >= 1000) "${hz / 1000} kHz" else "$hz Hz"}", color = TextSecondary, fontSize = 11.5.sp)
                        Slider(
                            value = level,
                            onValueChange = {
                                level = it
                                EqualizerController.setBandLevel(b.toShort(), it.roundToInt().toShort())
                            },
                            valueRange = range.first.toFloat()..range.second.toFloat(),
                            enabled = eqEnabled,
                            colors = SliderDefaults.colors(thumbColor = AccentMint, activeTrackColor = AccentMint)
                        )
                    }
                } else {
                    Text("Play a song first to initialize audio equalizer bands.", color = TextSecondary, fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Backup & Restore
        SettingsCard("Playlists Backup") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExportJson, shape = RoundedCornerShape(18.dp)) {
                    Text("Export JSON", color = TextPrimary, fontSize = 12.sp)
                }
                OutlinedButton(onClick = onExportM3u, shape = RoundedCornerShape(18.dp)) {
                    Text("Export M3U", color = TextPrimary, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onImportPlaylists) {
                Text("Import Playlist (.json / .m3u)", color = AccentMint)
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(RoundedCornerShape(18.dp), alpha = 0.72f)
            .padding(16.dp)
    ) {
        Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

// ---------------- Full Now Playing Screen ----------------
@Composable
fun NowPlayingFullScreen(
    song: Song,
    queue: List<Song>,
    hasUndoQueue: Boolean,
    sourceName: String,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    isFavorite: Boolean,
    glowColor: Color,
    sleepTimerRemainingSec: Int?,
    sleepAtEndOfSong: Boolean,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFav: () -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveQueueIndex: (Int) -> Unit,
    onClearQueue: () -> Unit,
    onUndoClearQueue: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onMore: () -> Unit
) {
    val lyrics = remember(song.filePath) { loadLyricsForSong(song.filePath) }
    val hasSynced = remember(lyrics) { lyrics.any { it.timeMs > 0L } }
    var showLyrics by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(glowColor.copy(alpha = 0.42f), BgDark)))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss) { ChevronDownIcon(TextPrimary, 24.dp) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("PLAYING FROM", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(sourceName, color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
                IconButton(onClick = onMore) { MoreDotsIcon(TextPrimary, 20.dp) }
            }

            Spacer(Modifier.height(14.dp))

            // Center Art or Lyrics
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (!showLyrics) {
                    AlbumArt(song, 300.dp, 26.dp, Modifier.fillMaxWidth(0.9f).aspectRatio(1f))
                } else if (lyrics.isEmpty()) {
                    Text("No .lrc lyrics file found next to this track.", color = TextSecondary, textAlign = TextAlign.Center)
                } else if (hasSynced) {
                    val activeIdx = remember(lyrics, positionMs) {
                        lyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
                    }
                    val listState = rememberLazyListState()
                    LaunchedEffect(activeIdx) {
                        listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 40.dp)
                    ) {
                        itemsIndexed(lyrics) { idx, line ->
                            val active = idx == activeIdx
                            Text(
                                line.text,
                                color = if (active) AccentMint else TextSecondary.copy(alpha = 0.7f),
                                fontSize = if (active) 20.sp else 16.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSeek(line.timeMs) }
                                    .padding(vertical = 8.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    // Fallback non-synced lyrics in scrollable LazyColumn
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 24.dp)
                    ) {
                        items(lyrics) { line ->
                            Text(
                                line.text,
                                color = TextPrimary.copy(alpha = 0.9f),
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Title & favorite
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(song.title, color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${song.artist} • ${song.album}", color = TextSecondary, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onToggleFav) {
                    HeartIcon(if (isFavorite) AccentMint else TextSecondary, isFavorite, 24.dp)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Seekbar
            val dur = durationMs.coerceAtLeast(1L)
            Slider(
                value = positionMs.coerceIn(0L, dur).toFloat(),
                onValueChange = { onSeek(it.toLong()) },
                valueRange = 0f..dur.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = AccentMint,
                    activeTrackColor = AccentMint,
                    inactiveTrackColor = TextSecondary.copy(alpha = 0.25f)
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(positionMs), color = TextSecondary, fontSize = 11.5.sp)
                Text(formatTime(durationMs), color = TextSecondary, fontSize = 11.5.sp)
            }

            Spacer(Modifier.height(10.dp))

            // Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    ShuffleIcon(if (shuffleEnabled) AccentMint else TextSecondary, 22.dp)
                }
                IconButton(onClick = onPrev) { PrevIcon(TextPrimary, 30.dp) }
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(AccentMint)
                        .clickable(onClick = onTogglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPlaying) PauseIcon(BgDark, 28.dp) else PlayIcon(BgDark, 28.dp)
                }
                IconButton(onClick = onNext) { NextIcon(TextPrimary, 30.dp) }
                IconButton(onClick = onCycleRepeat) {
                    RepeatIcon(
                        tint = if (repeatMode != Player.REPEAT_MODE_OFF) AccentMint else TextSecondary,
                        isOne = repeatMode == Player.REPEAT_MODE_ONE,
                        size = 22.dp
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Bottom utilities
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (showLyrics) "Artwork" else "Lyrics",
                    color = if (showLyrics) AccentMint else TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { showLyrics = !showLyrics }.padding(8.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onOpenSleepTimer).padding(8.dp)
                ) {
                    val activeTimer = sleepAtEndOfSong || sleepTimerRemainingSec != null
                    TimerIcon(if (activeTimer) AccentMint else TextSecondary, 18.dp)
                    if (sleepTimerRemainingSec != null) {
                        Spacer(Modifier.width(4.dp))
                        Text("${sleepTimerRemainingSec / 60}:${(sleepTimerRemainingSec % 60).toString().padStart(2, '0')}", color = AccentMint, fontSize = 11.sp)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { showQueue = true }.padding(8.dp)
                ) {
                    QueueIcon(TextSecondary, 18.dp)
                    Spacer(Modifier.width(4.dp))
                    Text("Up Next", color = TextSecondary, fontSize = 13.sp)
                }
            }
        }

        // Glass Up Next Panel
        AnimatedVisibility(
            visible = showQueue,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.62f)
                    .glassSurface(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp), alpha = 0.90f)
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Up Next (${queue.size})", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (hasUndoQueue) {
                            Text("Undo", color = AccentMint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onUndoClearQueue))
                        }
                        Text("Clear", color = Color(0xFFFF6B6B), fontSize = 13.sp, modifier = Modifier.clickable(onClick = onClearQueue))
                        IconButton(onClick = { showQueue = false }, modifier = Modifier.size(28.dp)) { CloseIcon(TextSecondary, 16.dp) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                LazyColumn {
                    itemsIndexed(queue, key = { idx, s -> "${s.id}_$idx" }) { idx, s ->
                        val active = s.id == song.id
                        CleanSongRow(
                            song = s,
                            isActive = active,
                            showTrailingMore = false,
                            onClick = { onJumpToQueueIndex(idx) },
                            onMore = {},
                            trailingExtra = {
                                if (!active) {
                                    IconButton(onClick = { onRemoveQueueIndex(idx) }) {
                                        CloseIcon(TextSecondary, 14.dp)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

// ---------------- Glass Bottom Sheets ----------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongActionSheet(
    song: Song,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTrackInfo: () -> Unit,
    onDelete: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceSolid.copy(alpha = 0.94f),
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AlbumArt(song, 48.dp, 10.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(song.title, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, color = TextSecondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(14.dp))
            SheetActionRow("Play Next", onPlayNext)
            SheetActionRow("Add to Queue", onAddToQueue)
            SheetActionRow("Add to Playlist", onAddToPlaylist)
            SheetActionRow(if (isFavorite) "Remove from Favorites" else "Add to Favorites", onToggleFavorite)
            SheetActionRow("Track Info", onTrackInfo)
            SheetActionRow("Delete from Device", onDelete, tint = Color(0xFFFF6B6B))
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SheetActionRow(label: String, onClick: () -> Unit, tint: Color = TextPrimary) {
    Text(
        label,
        color = tint,
        fontSize = 15.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistPickerSheet(
    playlists: List<CustomPlaylist>,
    selectedCount: Int,
    onDismiss: () -> Unit,
    onPick: (CustomPlaylist) -> Unit,
    onCreateNew: (String) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceSolid.copy(alpha = 0.94f),
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text("Add $selectedCount track(s) to playlist", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("New playlist name", color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentMint,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { if (newName.isNotBlank()) onCreateNew(newName) },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentMint, contentColor = BgDark)
                ) { Text("Create") }
            }
            Spacer(Modifier.height(10.dp))
            playlists.forEach { pl ->
                SheetActionRow("${pl.name} (${pl.songIds.size})", { onPick(pl) })
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackInfoSheet(song: Song, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val info by produceState(initialValue = emptyList<Pair<String, String>>(), song.id) {
        value = withContext(Dispatchers.IO) {
            val file = song.filePath?.let { File(it) }
            val bitrateKbps = runCatching {
                val mmr = MediaMetadataRetriever()
                mmr.setDataSource(context, song.uri)
                val br = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()
                mmr.release()
                br?.div(1000)
            }.getOrNull()
            val sampleRateHz = readRealSampleRateHz(song.filePath)
            listOf(
                "Title" to song.title,
                "Artist" to song.artist,
                "Album" to song.album,
                "Duration" to formatTime(song.durationMs),
                "Bitrate" to (bitrateKbps?.let { "$it kbps" } ?: "Unknown"),
                "Sample Rate" to (sampleRateHz?.let { "$it Hz" } ?: "Unknown"),
                "Size" to (file?.takeIf { it.exists() }?.let { formatFileSize(it.length()) } ?: "Unknown"),
                "Path" to (song.filePath ?: song.uri.toString())
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceSolid.copy(alpha = 0.94f),
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text("Track Info", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            info.forEach { (k, v) ->
                Column(modifier = Modifier.padding(vertical = 5.dp)) {
                    Text(k, color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(v, color = TextPrimary, fontSize = 13.5.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    remainingSec: Int?,
    endOfSong: Boolean,
    onDismiss: () -> Unit,
    onSetMinutes: (Int) -> Unit,
    onSetEndOfSong: () -> Unit,
    onCancel: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceSolid.copy(alpha = 0.94f),
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text("Sleep Timer", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            listOf(15, 30, 45, 60).forEach { mins ->
                SheetActionRow("$mins minutes", { onSetMinutes(mins) })
            }
            SheetActionRow("End of this song", onSetEndOfSong)
            if (remainingSec != null || endOfSong) {
                SheetActionRow("Turn Off Timer", onCancel, tint = Color(0xFFFF6B6B))
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullSongListSheet(
    title: String,
    songs: List<Song>,
    currentSongId: Long?,
    onDismiss: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongMore: (Song) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceSolid.copy(alpha = 0.94f),
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
            LazyColumn {
                items(songs) { s ->
                    CleanSongRow(
                        song = s,
                        isActive = s.id == currentSongId,
                        onClick = { onSongClick(s) },
                        onMore = { onSongMore(s) }
                    )
                }
            }
        }
    }
}
