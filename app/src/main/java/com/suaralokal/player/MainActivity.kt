package com.suaralokal.player

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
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
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.compose.AsyncImage
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import kotlin.math.roundToInt

// Default clean monochrome black & white palette (no mint default)
private var BgMatte by mutableStateOf(Color(0xFF0A0A0B))
private var SurfaceSolid by mutableStateOf(Color(0xFF141517))
private var SurfaceElevated by mutableStateOf(Color(0xFF1E2024))
private var GlassFill by mutableStateOf(Color(0xFF141518))
private var SheetGlassBg by mutableStateOf(Color(0xFF111214))
private var AccentMint by mutableStateOf(Color(0xFFF2F2F2))
private var OnAccent by mutableStateOf(Color(0xFF0A0A0B))
private var GlassBorder by mutableStateOf(Color.White.copy(alpha = 0.14f))
private var TextPrimary by mutableStateOf(Color(0xFFF5F5F5))
private var TextMuted by mutableStateOf(Color(0xFF9499A0))
private val DangerRed = Color(0xFFFF6B6B)
private val SheetScrim = Color.Black.copy(alpha = 0.62f)
private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val FloatingSheetShape = RoundedCornerShape(28.dp)

@Composable
private fun GlassFloatingSheet(
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .clip(FloatingSheetShape)
            .background(SheetGlassBg.copy(alpha = 0.96f))
            .border(1.dp, GlassBorder, FloatingSheetShape)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 12.dp, bottom = 6.dp)
                .align(Alignment.CenterHorizontally)
                .width(42.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(TextMuted.copy(alpha = 0.45f))
        )
        content()
    }
}

private val MotionTween = tween<IntOffset>(durationMillis = 280, easing = FastOutSlowInEasing)
private val FadeInTween = fadeIn(tween(200, easing = FastOutSlowInEasing))
private val FadeOutTween = fadeOut(tween(170, easing = FastOutSlowInEasing))

private fun applyThemePalette(
    mode: ThemeMode,
    useDynamic: Boolean,
    preset: AccentPreset,
    artworkAccent: Color?
) {
    val defaultMono = if (mode == ThemeMode.LIGHT) Color(0xFF121316) else Color(0xFFF2F2F2)
    val accent = when {
        useDynamic && artworkAccent != null -> artworkAccent
        preset == AccentPreset.values().first() -> defaultMono
        else -> defaultMono
    }
    val onAcc = if (accent.luminance() > 0.45f) Color(0xFF0A0A0B) else Color(0xFFF7F7F7)

    when (mode) {
        ThemeMode.DARK -> {
            BgMatte = Color(0xFF0A0A0B)
            SurfaceSolid = Color(0xFF141517)
            SurfaceElevated = Color(0xFF1E2024)
            GlassFill = Color(0xFF141518)
            SheetGlassBg = Color(0xFF111214)
            GlassBorder = Color.White.copy(alpha = 0.14f)
            TextPrimary = Color(0xFFF5F5F5)
            TextMuted = Color(0xFF9499A0)
        }
        ThemeMode.AMOLED -> {
            BgMatte = Color(0xFF000000)
            SurfaceSolid = Color(0xFF0B0C0E)
            SurfaceElevated = Color(0xFF16171B)
            GlassFill = Color(0xFF0C0D10)
            SheetGlassBg = Color(0xFF0A0B0D)
            GlassBorder = Color.White.copy(alpha = 0.13f)
            TextPrimary = Color(0xFFF7F7F7)
            TextMuted = Color(0xFF8C9197)
        }
        ThemeMode.LIGHT -> {
            BgMatte = Color(0xFFF5F6F8)
            SurfaceSolid = Color(0xFFFFFFFF)
            SurfaceElevated = Color(0xFFECEEF2)
            GlassFill = Color(0xFFFFFFFF)
            SheetGlassBg = Color(0xFFF8F9FB)
            GlassBorder = Color.Black.copy(alpha = 0.10f)
            TextPrimary = Color(0xFF121316)
            TextMuted = Color(0xFF636A72)
        }
    }
    AccentMint = accent
    OnAccent = onAcc
}

/** Penyimpanan lokal tambahan untuk sesi terakhir & filter audio pendek. */
private object SessionStore {
    private const val PREF = "suaralokal_session_pref"
    private const val KEY_LAST_SONG = "last_song_id"
    private const val KEY_LAST_POS = "last_pos_ms"
    private const val KEY_LAST_QUEUE = "last_queue_ids"
    private const val KEY_LAST_SOURCE = "last_source_name"
    private const val KEY_HIDE_SHORT = "hide_short_audio"

    fun saveSession(context: Context, songId: Long, positionMs: Long, queueIds: List<Long>, source: String) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putLong(KEY_LAST_SONG, songId)
            .putLong(KEY_LAST_POS, positionMs.coerceAtLeast(0L))
            .putString(KEY_LAST_QUEUE, queueIds.joinToString(","))
            .putString(KEY_LAST_SOURCE, source)
            .apply()
    }

    fun getLastSongId(context: Context): Long =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getLong(KEY_LAST_SONG, -1L)

    fun getLastPositionMs(context: Context): Long =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getLong(KEY_LAST_POS, 0L)

    fun getLastQueueIds(context: Context): List<Long> =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY_LAST_QUEUE, "")
            .orEmpty()
            .split(",")
            .mapNotNull { it.toLongOrNull() }

    fun getLastSource(context: Context): String =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY_LAST_SOURCE, "Library") ?: "Library"

    fun getHideShortAudio(context: Context): Boolean =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean(KEY_HIDE_SHORT, false)

    fun setHideShortAudio(context: Context, value: Boolean) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_HIDE_SHORT, value).apply()
    }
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

private suspend fun extractDominantColor(context: Context, uri: Uri?): Color? = withContext(Dispatchers.IO) {
    if (uri == null) return@withContext null
    runCatching {
        val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
        val bmp: Bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return@withContext null

        val w = bmp.width
        val h = bmp.height
        val step = (minOf(w, h) / 14).coerceAtLeast(1)
        var rSum = 0L; var gSum = 0L; var bSum = 0L; var count = 0L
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
        bmp.recycle()
        if (count == 0L) null
        else Color(
            (rSum / count).toInt().coerceIn(70, 235),
            (gSum / count).toInt().coerceIn(70, 235),
            (bSum / count).toInt().coerceIn(70, 235)
        )
    }.getOrNull()
}

private fun Modifier.bounceClick(onClick: () -> Unit): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "BounceScale"
    )
    this
        .scale(scale)
        .pointerInput(onClick) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    val released = tryAwaitRelease()
                    pressed = false
                    if (released) onClick()
                }
            )
        }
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        enableHighRefreshRate()
        setContent {
            val context = LocalContext.current
            val view = LocalView.current
            var themeMode by remember { mutableStateOf(LocalStore.getThemeMode(context)) }
            var useDynamicColor by remember { mutableStateOf(LocalStore.getUseDynamicColor(context)) }
            var accentPreset by remember { mutableStateOf(LocalStore.getAccentPreset(context)) }
            var artworkAccent by remember { mutableStateOf<Color?>(null) }

            applyThemePalette(themeMode, useDynamicColor, accentPreset, artworkAccent)

            LaunchedEffect(themeMode) {
                val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
                val isLight = themeMode == ThemeMode.LIGHT
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = isLight
                controller.isAppearanceLightNavigationBars = isLight
            }

            val scheme = if (themeMode == ThemeMode.LIGHT) {
                lightColorScheme(
                    primary = AccentMint, onPrimary = OnAccent,
                    background = BgMatte, onBackground = TextPrimary,
                    surface = SurfaceSolid, onSurface = TextPrimary,
                    surfaceVariant = SurfaceElevated, onSurfaceVariant = TextMuted
                )
            } else {
                darkColorScheme(
                    primary = AccentMint, onPrimary = OnAccent,
                    background = BgMatte, onBackground = TextPrimary,
                    surface = SurfaceSolid, onSurface = TextPrimary,
                    surfaceVariant = SurfaceElevated, onSurfaceVariant = TextMuted
                )
            }

            MaterialTheme(colorScheme = scheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = BgMatte) {
                    MusicAppRoot(
                        themeMode = themeMode,
                        useDynamicColor = useDynamicColor,
                        accentPreset = accentPreset,
                        onArtworkAccentChange = { artworkAccent = it },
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
                        }
                    )
                }
            }
        }
    }

    private fun enableHighRefreshRate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display
                else @Suppress("DEPRECATION") windowManager.defaultDisplay
                val modes = activeDisplay?.supportedModes ?: return
                val preferred = modes.maxByOrNull { it.refreshRate } ?: return
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = preferred.modeId
                }
            }
        }
    }
}

private enum class AppTab(val index: Int) { HOME(0), LIBRARY(1), PLAYLISTS(2), SEARCH(3) }
private enum class LibraryFilter(val index: Int, val label: String) {
    SONGS(0, "Songs"),
    ARTISTS(1, "Artists"),
    ALBUMS(2, "Albums")
}
private enum class SongSortOption(val label: String) { NAME("Name"), DATE("Date"), PLAYS("Plays") }
private enum class GroupSortOption(val label: String) { NAME("Name"), COUNT("Song count") }
private enum class PlaylistSortOption(val label: String) { NAME("Name"), DATE("Date"), DURATION("Duration") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MusicAppRoot(
    themeMode: ThemeMode,
    useDynamicColor: Boolean,
    accentPreset: AccentPreset,
    onArtworkAccentChange: (Color?) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onAccentPresetChange: (AccentPreset) -> Unit
) {
    val context = LocalContext.current
    val requiredPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else Manifest.permission.READ_EXTERNAL_STORAGE

    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, requiredPermission) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }
    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(requiredPermission)
    }

    var rawSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var hideShortAudio by remember { mutableStateOf(SessionStore.getHideShortAudio(context)) }
    val songs = remember(rawSongs, hideShortAudio) {
        if (hideShortAudio) rawSongs.filter { it.durationMs >= 30_000L } else rawSongs
    }

    var favoriteIds by remember { mutableStateOf(LocalStore.getFavorites(context)) }
    var recentIds by remember { mutableStateOf(LocalStore.getRecentlyPlayed(context)) }
    var playCounts by remember { mutableStateOf(LocalStore.getPlayCounts(context)) }
    var playlists by remember { mutableStateOf(LocalStore.getPlaylists(context)) }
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
    var searchQuery by remember { mutableStateOf("") }

    var controller by remember { mutableStateOf<MediaController?>(null) }
    var currentSong by remember { mutableStateOf<Song?>(null) }
    var activeQueue by remember { mutableStateOf<List<Song>>(emptyList()) }
    var currentSourceName by remember { mutableStateOf("Library") }
    var isPlaying by remember { mutableStateOf(false) }
    var isShuffle by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var eqEnabled by remember { mutableStateOf(EqualizerController.isEnabled) }
    var sessionRestored by remember { mutableStateOf(false) }

    var sleepTimerEndMs by remember { mutableStateOf<Long?>(null) }
    var sleepAtEndOfTrack by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var clearedQueueBackup by remember { mutableStateOf<List<Song>?>(null) }

    var pendingDeleteQueue by remember { mutableStateOf<List<Song>>(emptyList()) }
    var infoSong by remember { mutableStateOf<Song?>(null) }
    var addPlaylistSongs by remember { mutableStateOf<List<Song>?>(null) }
    var confirmDeleteSongs by remember { mutableStateOf<List<Song>?>(null) }
    var actionSheetSong by remember { mutableStateOf<Song?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    BackHandler(
        enabled = showNowPlaying || showSettings || selectedPlaylist != null ||
            selectedArtist != null || selectedAlbum != null ||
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
            selectedAlbum != null -> selectedAlbum = null
            selectedArtist != null -> selectedArtist = null
            selectedPlaylist != null -> selectedPlaylist = null
            expandedShelf != null -> expandedShelf = null
            activeTab != AppTab.HOME -> activeTab = AppTab.HOME
        }
    }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(2000)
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
                statusMessage = "Sleep timer paused playback"
                break
            }
            delay(1000)
        }
    }

    LaunchedEffect(currentSong?.id, activeQueue, currentSourceName, isPlaying) {
        while (currentSong != null) {
            val pos = controller?.currentPosition ?: 0L
            SessionStore.saveSession(
                context = context,
                songId = currentSong!!.id,
                positionMs = pos,
                queueIds = activeQueue.map { it.id },
                source = currentSourceName
            )
            if (!isPlaying) break
            delay(4000)
        }
    }

    LaunchedEffect(currentSong?.albumArtUri, useDynamicColor) {
        if (useDynamicColor && currentSong?.albumArtUri != null) {
            onArtworkAccentChange(extractDominantColor(context, currentSong?.albumArtUri))
        } else onArtworkAccentChange(null)
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) rawSongs = loadDeviceSongs(context)
    }

    LaunchedEffect(songs, controller) {
        val ctrl = controller ?: return@LaunchedEffect
        if (sessionRestored || songs.isEmpty() || currentSong != null) return@LaunchedEffect
        sessionRestored = true
        val savedSongId = SessionStore.getLastSongId(context)
        val savedQueueIds = SessionStore.getLastQueueIds(context)
        val savedPos = SessionStore.getLastPositionMs(context)
        val savedSource = SessionStore.getLastSource(context)
        val restoredQueue = savedQueueIds.mapNotNull { id -> songs.find { it.id == id } }
        val targetSong = restoredQueue.find { it.id == savedSongId } ?: songs.find { it.id == savedSongId }
        if (targetSong != null) {
            val queueToUse = if (restoredQueue.isNotEmpty()) restoredQueue else listOf(targetSong)
            val startIdx = queueToUse.indexOfFirst { it.id == targetSong.id }.coerceAtLeast(0)
            activeQueue = queueToUse
            currentSong = targetSong
            currentSourceName = savedSource
            ctrl.setMediaItems(queueToUse.map { buildMediaItem(it) }, startIdx, savedPos)
            ctrl.prepare()
        }
    }

    fun removeSongsFromState(targets: List<Song>) {
        val ids = targets.map { it.id }.toSet()
        rawSongs = rawSongs.filterNot { ids.contains(it.id) }
        val newQueue = activeQueue.filterNot { ids.contains(it.id) }
        activeQueue = newQueue
        if (currentSong != null && ids.contains(currentSong!!.id)) {
            if (newQueue.isNotEmpty()) {
                controller?.setMediaItems(newQueue.map { buildMediaItem(it) }, 0, 0L)
                controller?.prepare()
                currentSong = newQueue.first()
            } else {
                controller?.clearMediaItems()
                currentSong = null
                showNowPlaying = false
            }
        }
        pendingDeleteQueue = emptyList()
        statusMessage = if (targets.size == 1) "Deleted 1 song" else "Deleted ${targets.size} songs"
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
            context.startActivity(Intent.createChooser(intent, "Share track"))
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
            context.startActivity(Intent.createChooser(intent, "Share ${list.size} tracks"))
        }
    }

    fun playNextSong(song: Song) {
        val ctrl = controller ?: return
        val item = buildMediaItem(song)
        if (activeQueue.isEmpty() || ctrl.mediaItemCount == 0) {
            activeQueue = listOf(song)
            ctrl.setMediaItem(item); ctrl.prepare(); ctrl.play()
            currentSong = song
        } else {
            val insertIdx = (ctrl.currentMediaItemIndex + 1).coerceIn(0, ctrl.mediaItemCount)
            ctrl.addMediaItem(insertIdx, item)
            val updated = activeQueue.toMutableList()
            updated.add(insertIdx.coerceIn(0, updated.size), song)
            activeQueue = updated
        }
        statusMessage = "Playing next: ${song.title}"
    }

    fun playNextMultiple(songsToAdd: List<Song>) {
        if (songsToAdd.isEmpty()) return
        songsToAdd.asReversed().forEach { playNextSong(it) }
        statusMessage = "Playing ${songsToAdd.size} songs next"
    }

    fun addToQueueSong(song: Song) {
        val ctrl = controller ?: return
        val item = buildMediaItem(song)
        if (activeQueue.isEmpty() || ctrl.mediaItemCount == 0) {
            activeQueue = listOf(song)
            ctrl.setMediaItem(item); ctrl.prepare(); ctrl.play()
            currentSong = song
        } else {
            ctrl.addMediaItem(item)
            activeQueue = activeQueue + song
        }
        statusMessage = "Added to queue: ${song.title}"
    }

    fun addToQueueMultiple(songsToAdd: List<Song>) {
        if (songsToAdd.isEmpty()) return
        songsToAdd.forEach { addToQueueSong(it) }
        statusMessage = "Added ${songsToAdd.size} songs to queue"
    }

    fun moveQueueItem(fromIdx: Int, toIdx: Int) {
        if (fromIdx == toIdx || fromIdx !in activeQueue.indices || toIdx !in activeQueue.indices) return
        val updated = activeQueue.toMutableList()
        val moved = updated.removeAt(fromIdx)
        updated.add(toIdx, moved)
        activeQueue = updated
        runCatching { controller?.moveMediaItem(fromIdx, toIdx) }
    }

    DisposableEffect(context) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            runCatching {
                val ctrl = future.get()
                controller = ctrl
                ctrl.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        if (sleepAtEndOfTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                            ctrl.pause()
                            sleepAtEndOfTrack = false
                            statusMessage = "Sleep timer stopped at end of track"
                        }
                        val id = mediaItem?.mediaId?.toLongOrNull()
                        val matched = rawSongs.find { it.id == id }
                        if (matched != null) {
                            currentSong = matched
                            recentIds = LocalStore.addRecentlyPlayed(context, matched.id)
                            playCounts = LocalStore.incrementPlayCount(context, matched.id)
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
        onDispose { runCatching { controller?.release() } }
    }

    fun playQueue(queue: List<Song>, startIndex: Int, sourceName: String, shuffle: Boolean = false) {
        val ctrl = controller ?: return
        if (queue.isEmpty()) return
        val items = queue.map { buildMediaItem(it) }
        activeQueue = queue
        currentSourceName = sourceName
        ctrl.setMediaItems(items, startIndex.coerceIn(0, queue.lastIndex), 0L)
        ctrl.shuffleModeEnabled = shuffle
        isShuffle = shuffle
        ctrl.prepare()
        ctrl.play()
        val chosen = queue[startIndex.coerceIn(0, queue.lastIndex)]
        currentSong = chosen
        recentIds = LocalStore.addRecentlyPlayed(context, chosen.id)
        playCounts = LocalStore.incrementPlayCount(context, chosen.id)
    }

    val recent100 = remember(recentIds, songs) { recentIds.mapNotNull { id -> songs.find { it.id == id } }.take(100) }
    val mostPlayed100 = remember(playCounts, songs) {
        playCounts.entries.filter { it.value > 0 }.sortedByDescending { it.value }
            .mapNotNull { entry -> songs.find { it.id == entry.key } }.take(100)
    }
    val added100 = remember(songs) { songs.sortedByDescending { it.dateAdded }.take(100) }
    val todayMix = remember(songs) { buildTodayMix(songs) }
    val favoriteSongs = remember(favoriteIds, songs) { songs.filter { favoriteIds.contains(it.id) } }
    val albums = remember(songs) { buildAlbumGroups(songs) }
    val artists = remember(songs) { buildArtistGroups(songs) }

    fun openArtistByName(name: String) {
        artists.find { it.name.equals(name, ignoreCase = true) }?.let {
            selectedArtist = it; showNowPlaying = false
        }
    }

    fun openAlbumByName(name: String) {
        albums.find { it.name.equals(name, ignoreCase = true) }?.let {
            selectedAlbum = it; showNowPlaying = false
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                val name = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Imported Playlist"
                playlists = LocalStore.importPlaylistsFromText(context, text, name, songs)
            }
        }
    }
    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            val json = LocalStore.exportPlaylistsToJson(playlists, songs)
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
        }
    }
    val exportM3uLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
        if (uri != null) runCatching {
            val m3u = LocalStore.exportPlaylistsToM3u(playlists, songs)
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(m3u) }
        }
    }

    if (!hasPermission) {
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(32.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Storage access required", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Text("Allow audio access to scan and play your local music offline.", color = TextMuted, fontSize = 15.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                Box(
                    modifier = Modifier.height(50.dp).clip(RoundedCornerShape(50)).background(AccentMint)
                        .bounceClick { permissionLauncher.launch(requiredPermission) }.padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) { Text("Allow access", color = OnAccent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
        return
    }

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomInset = (if (currentSong != null) 158.dp else 88.dp) + navBottomInset
    val detailBottomInset = (if (currentSong != null) 92.dp else 24.dp) + navBottomInset

    Box(modifier = Modifier.fillMaxSize().background(BgMatte)) {
        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                val forward = targetState.index >= initialState.index
                if (forward) {
                    (slideInHorizontally(MotionTween) { it / 6 } + FadeInTween)
                        .togetherWith(slideOutHorizontally(MotionTween) { -it / 7 } + FadeOutTween)
                } else {
                    (slideInHorizontally(MotionTween) { -it / 6 } + FadeInTween)
                        .togetherWith(slideOutHorizontally(MotionTween) { it / 7 } + FadeOutTween)
                }
            },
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
                    onShuffleAll = { playQueue(songs, 0, "All Songs", shuffle = true) },
                    onPlayNow = { playQueue(songs, 0, "All Songs", shuffle = false) },
                    onSongClick = { list, idx, src -> playQueue(list, idx, src, shuffle = false) },
                    onSongLongClick = { actionSheetSong = it },
                    onArtistClick = { openArtistByName(it) },
                    onOpenMixPage = { mix ->
                        selectedPlaylist = CustomPlaylist(id = "__today_mix__", name = mix.title, songIds = mix.songs.map { it.id })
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
                    bottomPadding = bottomInset,
                    onSongClick = { list, idx, src -> playQueue(list, idx, src, shuffle = false) },
                    onPlaySelected = { list -> playQueue(list, 0, "Selected Songs", shuffle = false) },
                    onPlayNext = { playNextSong(it) },
                    onPlayNextMultiple = { playNextMultiple(it) },
                    onAddToQueue = { addToQueueSong(it) },
                    onAddMultipleToQueue = { addToQueueMultiple(it) },
                    onAddMultipleToPlaylist = { list -> addPlaylistSongs = list },
                    onShareMultiple = { shareMultipleSongs(it) },
                    onDeleteMultiple = { list -> confirmDeleteSongs = list },
                    onOpenActionSheet = { actionSheetSong = it },
                    onAlbumClick = { selectedAlbum = it },
                    onArtistClick = { selectedArtist = it }
                )

                AppTab.PLAYLISTS -> PlaylistsScreen(
                    playlists = playlists,
                    allSongs = songs,
                    favorites = favoriteSongs,
                    bottomPadding = bottomInset,
                    onCreatePlaylist = { name -> playlists = LocalStore.createPlaylist(context, name) },
                    onOpenFavorites = {
                        selectedPlaylist = CustomPlaylist(id = "__favorites__", name = "Favorites", songIds = favoriteSongs.map { it.id })
                    },
                    onOpenPlaylist = { selectedPlaylist = it },
                    onImportClick = { importLauncher.launch(arrayOf("*/*")) },
                    onExportJsonClick = { exportJsonLauncher.launch("playlists.json") },
                    onExportM3uClick = { exportM3uLauncher.launch("playlist.m3u") }
                )

                AppTab.SEARCH -> SearchScreen(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    songs = songs,
                    albums = albums,
                    artists = artists,
                    currentSongId = currentSong?.id,
                    bottomPadding = bottomInset,
                    onSongClick = { list, idx -> playQueue(list, idx, "Search", shuffle = false) },
                    onSongMoreClick = { actionSheetSong = it },
                    onAlbumClick = { selectedAlbum = it },
                    onArtistClick = { selectedArtist = it },
                    onArtistNameClick = { openArtistByName(it) }
                )
            }
        }

        // Toast / Status & Undo Clear Queue banner
        AnimatedVisibility(
            visible = statusMessage != null || clearedQueueBackup != null,
            enter = FadeInTween + slideInVertically { -it / 2 },
            exit = FadeOutTween + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 14.dp, start = 20.dp, end = 20.dp)
        ) {
            if (clearedQueueBackup != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(GlassFill)
                        .border(1.dp, GlassBorder, RoundedCornerShape(50))
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Queue cleared", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "Undo",
                        color = AccentMint,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.noRippleClickable {
                            val backup = clearedQueueBackup ?: return@noRippleClickable
                            activeQueue = backup
                            controller?.setMediaItems(backup.map { buildMediaItem(it) }, 0, 0L)
                            controller?.prepare()
                            clearedQueueBackup = null
                        }
                    )
                }
            } else {
                statusMessage?.let { msg ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(GlassFill)
                            .border(1.dp, GlassBorder, RoundedCornerShape(50))
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) { Text(msg, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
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
                    isReadOnly = isSpecial,
                    bottomPadding = detailBottomInset,
                    onBack = { selectedPlaylist = null },
                    onPlayAll = { if (plSongs.isNotEmpty()) playQueue(plSongs, 0, livePl.name, shuffle = false) },
                    onShuffleAll = { if (plSongs.isNotEmpty()) playQueue(plSongs, 0, livePl.name, shuffle = true) },
                    onSongClick = { list, idx -> playQueue(list, idx, livePl.name, shuffle = false) },
                    onSongMoreClick = { actionSheetSong = it },
                    onAddSong = { songId ->
                        if (!isSpecial) playlists = LocalStore.addSongToPlaylist(context, livePl.id, songId)
                    },
                    onRemoveSong = { songId ->
                        if (!isSpecial) {
                            playlists = LocalStore.removeSongFromPlaylist(context, livePl.id, songId)
                            statusMessage = "Removed from ${livePl.name}"
                        }
                    },
                    onMoveSong = { from, to ->
                        if (!isSpecial && from != to) {
                            val current = playlists.find { it.id == livePl.id }
                            if (current != null) {
                                val mutable = current.songIds.toMutableList()
                                if (from in mutable.indices && to in mutable.indices) {
                                    val moved = mutable.removeAt(from)
                                    mutable.add(to, moved)
                                    playlists = LocalStore.reorderPlaylistSongs(context, livePl.id, mutable)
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
                            selectedPlaylist = livePl.copy(name = trimmed)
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
                    bottomPadding = detailBottomInset,
                    onBack = { selectedArtist = null },
                    onPlayAll = { list -> playQueue(list, 0, artist.name, shuffle = false); selectedArtist = null },
                    onShuffleAll = { list -> playQueue(list, 0, artist.name, shuffle = true); selectedArtist = null },
                    onAlbumClick = { alb -> selectedArtist = null; selectedAlbum = alb },
                    onSongClick = { list, idx -> playQueue(list, idx, artist.name, shuffle = false); selectedArtist = null },
                    onSongMoreClick = { actionSheetSong = it }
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
                    bottomPadding = detailBottomInset,
                    onBack = { selectedAlbum = null },
                    onPlayAll = { playQueue(album.songs, 0, album.name, shuffle = false); selectedAlbum = null },
                    onShuffleAll = { playQueue(album.songs, 0, album.name, shuffle = true); selectedAlbum = null },
                    onSongClick = { idx -> playQueue(album.songs, idx, album.name, shuffle = false); selectedAlbum = null },
                    onSongMoreClick = { actionSheetSong = it }
                )
            }
        }

        val isDetailOpen = selectedPlaylist != null || selectedArtist != null || selectedAlbum != null
        // Floating MiniPlayer (always visible including detail pages) & BottomNavBar (main tabs only)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            currentSong?.let { song ->
                MiniPlayerBar(
                    song = song,
                    controller = controller,
                    isPlaying = isPlaying,
                    onClick = { showNowPlaying = true },
                    onPlayPause = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                    onNext = { controller?.seekToNext() }
                )
            }
            AnimatedVisibility(
                visible = !isDetailOpen,
                enter = FadeInTween + slideInVertically { it / 2 },
                exit = FadeOutTween + slideOutVertically { it / 2 }
            ) {
                BottomNavBar(activeTab = activeTab, onSelect = { activeTab = it })
            }
        }

        AnimatedVisibility(
            visible = showNowPlaying && currentSong != null,
            enter = slideInVertically(MotionTween) { it } + FadeInTween,
            exit = slideOutVertically(MotionTween) { it } + FadeOutTween
        ) {
            currentSong?.let { song ->
                val isFav = favoriteIds.contains(song.id)
                val lyrics = remember(song.filePath) { loadLyricsForSong(song.filePath) }
                NowPlayingFullScreen(
                    song = song,
                    controller = controller,
                    sourceName = currentSourceName,
                    queue = activeQueue,
                    isPlaying = isPlaying,
                    isFavorite = isFav,
                    isShuffle = isShuffle,
                    repeatMode = repeatMode,
                    lyrics = lyrics,
                    sleepTimerActive = sleepTimerEndMs != null || sleepAtEndOfTrack,
                    onDismiss = { showNowPlaying = false },
                    onSeek = { controller?.seekTo(it) },
                    onPlayPause = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                    onPrev = { controller?.seekToPrevious() },
                    onNext = { controller?.seekToNext() },
                    onToggleFavorite = { favoriteIds = LocalStore.toggleFavorite(context, song.id) },
                    onToggleShuffle = {
                        val next = !isShuffle; isShuffle = next; controller?.shuffleModeEnabled = next
                    },
                    onToggleRepeat = {
                        val next = when (repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                        repeatMode = next; controller?.repeatMode = next
                    },
                    onAddToPlaylistClick = { addPlaylistSongs = listOf(song) },
                    onOpenMoreSheet = { actionSheetSong = song },
                    onQueueSongClick = { idx -> playQueue(activeQueue, idx, currentSourceName, shuffle = isShuffle) },
                    onMoveQueueItem = { from, to -> moveQueueItem(from, to) },
                    onPlayNext = { playNextSong(it) },
                    onAddToQueue = { addToQueueSong(it) },
                    onClearQueue = {
                        clearedQueueBackup = activeQueue
                        controller?.clearMediaItems()
                        activeQueue = emptyList()
                    },
                    onArtistClick = { openArtistByName(song.artist) },
                    onAlbumClick = { openAlbumByName(song.album) },
                    onOpenSleepTimer = { showSleepTimerSheet = true }
                )
            }
        }
    }

    actionSheetSong?.let { song ->
        SongActionSheet(
            song = song,
            isFavorite = favoriteIds.contains(song.id),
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
                statusMessage = "Sleep timer set: $mins min"
                showSleepTimerSheet = false
            },
            onSelectEndOfTrack = {
                sleepTimerEndMs = null
                sleepAtEndOfTrack = true
                statusMessage = "Sleep timer: end of this track"
                showSleepTimerSheet = false
            },
            onCancelTimer = {
                sleepTimerEndMs = null
                sleepAtEndOfTrack = false
                statusMessage = "Sleep timer off"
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
                var updated = playlists
                targets.forEach { s ->
                    updated = LocalStore.addSongToPlaylist(context, plId, s.id)
                }
                playlists = updated
                addPlaylistSongs = null
                statusMessage = "Added ${targets.size} song(s) to playlist"
            },
            onCreateAndAdd = { name ->
                playlists = LocalStore.createPlaylist(context, name, targets.map { it.id })
                addPlaylistSongs = null
                statusMessage = "Created \"$name\" (${targets.size})"
            }
        )
    }

    expandedShelf?.let { (title, list) ->
        FullSongListSheet(
            title = title,
            songs = list,
            currentSongId = currentSong?.id,
            onDismiss = { expandedShelf = null },
            onSongMoreClick = { actionSheetSong = it }
        ) { idx ->
            playQueue(list, idx, title, shuffle = false); expandedShelf = null
        }
    }

    if (showSettings) {
        SettingsEqualizerSheet(
            themeMode = themeMode,
            useDynamicColor = useDynamicColor,
            accentPreset = accentPreset,
            crossfadeSec = crossfadeSec,
            eqEnabled = eqEnabled,
            hideShortAudio = hideShortAudio,
            onThemeModeChange = onThemeModeChange,
            onDynamicColorChange = onDynamicColorChange,
            onAccentPresetChange = onAccentPresetChange,
            onCrossfadeChange = {
                crossfadeSec = it
                CrossfadeConfig.seconds = it
                LocalStore.setCrossfadeSeconds(context, it)
            },
            onEqToggle = { enabled -> eqEnabled = enabled; EqualizerController.setEnabled(enabled) },
            onHideShortChange = { hide ->
                hideShortAudio = hide
                SessionStore.setHideShortAudio(context, hide)
            },
            onRescan = { rawSongs = loadDeviceSongs(context) },
            onDismiss = { showSettings = false }
        )
    }
}

private fun greetingText(): String {
    return when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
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
                        Text(greetingText(), color = TextPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                        Text("$totalSongs songs", color = TextMuted, fontSize = 14.sp)
                    }
                    Box(
                        modifier = Modifier.size(44.dp)
                            .bounceClick(onSettingsClick)
                            .clip(CircleShape)
                            .background(GlassFill)
                            .border(1.dp, GlassBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { SettingsOutlineIcon(tint = TextPrimary, size = 20.dp) }
                }

                Spacer(Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.weight(1f).height(48.dp)
                            .bounceClick(onShuffleAll)
                            .clip(RoundedCornerShape(50)).background(AccentMint),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                    ) {
                        ShuffleIcon(tint = OnAccent, size = 18.dp); Spacer(Modifier.width(8.dp))
                        Text("Shuffle", color = OnAccent, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                    Row(
                        modifier = Modifier.weight(1f).height(48.dp)
                            .bounceClick(onPlayNow)
                            .clip(RoundedCornerShape(50))
                            .background(GlassFill).border(1.dp, GlassBorder, RoundedCornerShape(50)),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                    ) {
                        PlayOutlineIcon(tint = TextPrimary, size = 17.dp); Spacer(Modifier.width(8.dp))
                        Text("Play now", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                }
            }
        }

        todayMix?.let { mix ->
            item(key = "home_mix") {
                Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Today's Mix", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .bounceClick { onOpenMixPage(mix) }
                            .clip(RoundedCornerShape(18.dp))
                            .background(GlassFill).border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AlbumArtBox(uri = mix.songs.firstOrNull()?.albumArtUri, size = 64.dp, radius = 14.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(mix.title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(mix.subtitle, color = TextMuted, fontSize = 13.sp)
                        }
                        Box(
                            modifier = Modifier.size(44.dp)
                                .bounceClick { onPlayMix(mix) }
                                .clip(CircleShape)
                                .background(AccentMint),
                            contentAlignment = Alignment.Center
                        ) {
                            PlayFillIcon(tint = OnAccent, size = 16.dp)
                        }
                    }
                }
            }
        }

        if (favorites.isNotEmpty()) item(key = "home_fav") {
            SongShelfLimited("Favorites", currentSongId, favorites.take(5), favorites.size, { onSongClick(favorites, it, "Favorites") }, onSongLongClick, onArtistClick) {
                onOpenFullList("Favorites", favorites)
            }
        }
        if (mostPlayed.isNotEmpty()) item(key = "home_most") {
            SongShelfLimited("Most played", currentSongId, mostPlayed.take(5), mostPlayed.size, { onSongClick(mostPlayed, it, "Most played") }, onSongLongClick, onArtistClick) {
                onOpenFullList("Most played", mostPlayed)
            }
        }
        if (recentSongs.isNotEmpty()) item(key = "home_recent") {
            SongShelfLimited("Recently played", currentSongId, recentSongs.take(5), recentSongs.size, { onSongClick(recentSongs, it, "Recently played") }, onSongLongClick, onArtistClick) {
                onOpenFullList("Recently played", recentSongs)
            }
        }
        if (recentlyAdded.isNotEmpty()) item(key = "home_added") {
            SongShelfLimited("Recently added", currentSongId, recentlyAdded.take(5), recentlyAdded.size, { onSongClick(recentlyAdded, it, "Recently added") }, onSongLongClick, onArtistClick) {
                onOpenFullList("Recently added", recentlyAdded)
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
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val isSelecting = selectedIds.isNotEmpty()

    val sortedSongs = remember(songs, songSort, songAsc, playCounts) {
        val base = when (songSort) {
            SongSortOption.NAME -> songs.sortedBy { it.title.lowercase() }
            SongSortOption.DATE -> songs.sortedBy { it.dateAdded }
            SongSortOption.PLAYS -> songs.sortedBy { playCounts[it.id] ?: 0 }
        }
        if (songAsc) base else base.reversed()
    }
    val sortedArtists = remember(artists, artistSort, artistAsc) {
        val base = when (artistSort) {
            GroupSortOption.NAME -> artists.sortedBy { it.name.lowercase() }
            GroupSortOption.COUNT -> artists.sortedBy { it.songs.size }
        }
        if (artistAsc) base else base.reversed()
    }
    val sortedAlbums = remember(albums, albumSort, albumAsc) {
        val base = when (albumSort) {
            GroupSortOption.NAME -> albums.sortedBy { it.name.lowercase() }
            GroupSortOption.COUNT -> albums.sortedBy { it.songs.size }
        }
        if (albumAsc) base else base.reversed()
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val alphabet = remember { listOf("#") + ('A'..'Z').map { it.toString() } }
    val tabs = remember { listOf(LibraryFilter.SONGS, LibraryFilter.ARTISTS, LibraryFilter.ALBUMS) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            Text(
                "Library",
                color = TextPrimary,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            )

            // Unified 3-tab segmented pill with sliding thin-border indicator
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(GlassFill)
                    .border(1.dp, GlassBorder, RoundedCornerShape(50))
                    .padding(4.dp)
            ) {
                val segmentWidth = maxWidth / tabs.size
                val indicatorOffset by animateDpAsState(
                    targetValue = segmentWidth * filter.index,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "LibraryTabSlide"
                )

                // Thin border active indicator
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(TextPrimary.copy(alpha = 0.06f))
                        .border(1.dp, TextPrimary.copy(alpha = 0.65f), RoundedCornerShape(50))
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
                                .clip(RoundedCornerShape(50))
                                .noRippleClickable {
                                    if (isSelecting && tab != LibraryFilter.SONGS) selectedIds = emptySet()
                                    filter = tab
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                color = textColor,
                                fontSize = 14.sp,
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
                            .clip(RoundedCornerShape(26.dp))
                            .background(GlassFill)
                            .border(1.dp, GlassBorder, RoundedCornerShape(26.dp))
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(36.dp).clip(CircleShape).bounceClick { selectedIds = emptySet() },
                                contentAlignment = Alignment.Center
                            ) { CloseIcon(tint = TextPrimary, size = 16.dp) }
                            Text(
                                "${selectedIds.size} selected",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(CircleShape).bounceClick {
                                    selectedIds = if (allSelected) emptySet() else sortedSongs.map { it.id }.toSet()
                                },
                                contentAlignment = Alignment.Center
                            ) { SelectAllIcon(tint = if (allSelected) TextPrimary else TextMuted, checked = allSelected, size = 19.dp) }
                            Box(
                                modifier = Modifier.size(38.dp).clip(CircleShape).bounceClick {
                                    onPlaySelected(selectedSongs)
                                    selectedIds = emptySet()
                                },
                                contentAlignment = Alignment.Center
                            ) { PlayFillIcon(tint = TextPrimary, size = 16.dp) }
                            Box(
                                modifier = Modifier.size(38.dp).clip(CircleShape).bounceClick { showMultiSelectSheet = true },
                                contentAlignment = Alignment.Center
                            ) { MoreDotsIcon(tint = TextPrimary, size = 16.dp) }
                        }
                    }
                } else {
                    val countText = when (filter) {
                        LibraryFilter.SONGS -> "${sortedSongs.size} songs"
                        LibraryFilter.ARTISTS -> "${sortedArtists.size} artists"
                        LibraryFilter.ALBUMS -> "${sortedAlbums.size} albums"
                    }
                    val sortText = when (filter) {
                        LibraryFilter.SONGS -> "${if (songAsc) "↑" else "↓"} ${songSort.label}"
                        LibraryFilter.ARTISTS -> "${if (artistAsc) "↑" else "↓"} ${artistSort.label}"
                        LibraryFilter.ALBUMS -> "${if (albumAsc) "↑" else "↓"} ${albumSort.label}"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(countText, color = TextMuted, fontSize = 14.sp)
                        Row(
                            modifier = Modifier
                                .bounceClick { showSortSheet = true }
                                .clip(RoundedCornerShape(50))
                                .background(GlassFill)
                                .border(1.dp, GlassBorder, RoundedCornerShape(50))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            SortIcon(tint = TextPrimary, size = 14.dp)
                            Text(sortText, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            // Smooth horizontal slide animation between Songs, Artists, Albums
            AnimatedContent(
                targetState = filter,
                transitionSpec = {
                    val forward = targetState.index >= initialState.index
                    if (forward) {
                        (slideInHorizontally(MotionTween) { it / 5 } + FadeInTween)
                            .togetherWith(slideOutHorizontally(MotionTween) { -it / 5 } + FadeOutTween)
                    } else {
                        (slideInHorizontally(MotionTween) { -it / 5 } + FadeInTween)
                            .togetherWith(slideOutHorizontally(MotionTween) { it / 5 } + FadeOutTween)
                    }
                },
                label = "LibTabContent"
            ) { activeFilter ->
                when (activeFilter) {
                    LibraryFilter.SONGS -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    end = if (songSort == SongSortOption.NAME && !isSelecting) 28.dp else 12.dp,
                                    bottom = bottomPadding
                                ),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                items(sortedSongs.size, key = { sortedSongs[it].id }) { idx ->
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
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(rowBg)
                                                .border(1.dp, rowBorder, RoundedCornerShape(16.dp))
                                                .combinedClickable(
                                                    onClick = { selectedIds = if (checked) selectedIds - song.id else selectedIds + song.id },
                                                    onLongClick = { selectedIds = if (checked) selectedIds - song.id else selectedIds + song.id }
                                                )
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                AlbumArtBox(uri = song.albumArtUri, size = 48.dp, radius = 12.dp)
                                                if (checked) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .clip(RoundedCornerShape(12.dp))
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
                                                    fontSize = 15.sp,
                                                    fontWeight = if (checked || isActive) FontWeight.SemiBold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    "${song.artist} · ${song.album}",
                                                    color = TextMuted,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(formatTime(song.durationMs), color = TextMuted, fontSize = 12.sp)
                                        }
                                    } else {
                                        SwipeableSongRow(
                                            song = song,
                                            isActive = isActive,
                                            onClick = { onSongClick(sortedSongs, idx, "Library") },
                                            onLongClick = { selectedIds = setOf(song.id) },
                                            onSwipeRightPlayNext = { onPlayNext(song) },
                                            onSwipeLeftAddQueue = { onAddToQueue(song) },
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
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(GlassFill)
                                        .border(1.dp, TextPrimary.copy(alpha = 0.45f), RoundedCornerShape(22.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(draggingLetter.orEmpty(), color = TextPrimary, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (songSort == SongSortOption.NAME && sortedSongs.isNotEmpty() && !isSelecting) {
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 4.dp, bottom = bottomPadding / 2)
                                        .pointerInput(sortedSongs) {
                                            detectVerticalDragGestures(
                                                onDragEnd = { draggingLetter = null },
                                                onDragCancel = { draggingLetter = null },
                                                onVerticalDrag = { change, _ ->
                                                    change.consume()
                                                    val frac = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 0.999f)
                                                    val ch = alphabet[(frac * alphabet.size).toInt().coerceIn(0, alphabet.lastIndex)]
                                                    draggingLetter = ch
                                                    val target = sortedSongs.indexOfFirst { s ->
                                                        val first = s.title.firstOrNull()?.uppercaseChar() ?: '#'
                                                        if (ch == "#") !first.isLetter() else first.toString() == ch
                                                    }
                                                    if (target >= 0) scope.launch { listState.scrollToItem(target) }
                                                }
                                            )
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    alphabet.forEach { ch ->
                                        val isCurrent = draggingLetter == ch
                                        Text(
                                            text = ch,
                                            color = if (isCurrent) TextPrimary else TextMuted.copy(alpha = 0.8f),
                                            fontSize = if (isCurrent) 11.sp else 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.noRippleClickable {
                                                draggingLetter = ch
                                                val target = sortedSongs.indexOfFirst { s ->
                                                    val first = s.title.firstOrNull()?.uppercaseChar() ?: '#'
                                                    if (ch == "#") !first.isLetter() else first.toString() == ch
                                                }
                                                if (target >= 0) scope.launch { listState.scrollToItem(target) }
                                                scope.launch { delay(550); if (draggingLetter == ch) draggingLetter = null }
                                            }.padding(horizontal = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    LibraryFilter.ARTISTS -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = bottomPadding),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(sortedArtists, key = { it.name }) { art ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                        .bounceClick { onArtistClick(art) }.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    AlbumArtBox(uri = art.artUri, size = 52.dp, radius = 26.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(art.name, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${art.albums.size} albums • ${art.songs.size} songs", color = TextMuted, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }

                    LibraryFilter.ALBUMS -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = bottomPadding),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(sortedAlbums, key = { "${it.name}_${it.artist}" }) { alb ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                        .bounceClick { onAlbumClick(alb) }.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    AlbumArtBox(uri = alb.artUri, size = 52.dp, radius = 12.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(alb.name, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${alb.artist} • ${alb.songs.size} songs", color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    "${selectedSongs.size} selected",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )
                ConceptMenuRow("Play next", TextPrimary, icon = { PlayOutlineIcon(TextPrimary, 17.dp) }) {
                    showMultiSelectSheet = false
                    onPlayNextMultiple(selectedSongs)
                    selectedIds = emptySet()
                }
                ConceptMenuRow("Add to queue", TextPrimary, icon = { QueueMinimalIcon(TextPrimary, 17.dp) }) {
                    showMultiSelectSheet = false
                    onAddMultipleToQueue(selectedSongs)
                    selectedIds = emptySet()
                }
                ConceptMenuRow("Add to playlist", TextPrimary, icon = { PlusIcon(TextPrimary, 17.dp) }) {
                    showMultiSelectSheet = false
                    onAddMultipleToPlaylist(selectedSongs)
                    selectedIds = emptySet()
                }
                ConceptMenuRow("Share", TextPrimary, icon = { ShareIcon(TextPrimary, 17.dp) }) {
                    showMultiSelectSheet = false
                    onShareMultiple(selectedSongs)
                    selectedIds = emptySet()
                }
                ConceptMenuRow("Delete from device", DangerRed, FontWeight.Medium, icon = { TrashIcon(DangerRed, 17.dp) }, iconBorderColor = DangerRed.copy(alpha = 0.35f)) {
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
                Text("Sort by", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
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
    Row(
        modifier = Modifier.fillMaxWidth()
            .bounceClick(onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) TextPrimary.copy(alpha = 0.08f) else Color.Transparent)
            .border(1.dp, if (selected) TextPrimary.copy(alpha = 0.25f) else Color.Transparent, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = if (selected) TextPrimary else TextMuted, fontSize = 15.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        Box(
            modifier = Modifier.size(18.dp).clip(CircleShape)
                .border(1.5.dp, if (selected) AccentMint else TextMuted.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AccentMint))
        }
    }
}

@Composable
private fun AscDescToggle(isAsc: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(50))
            .background(SurfaceElevated).padding(4.dp)
    ) {
        Box(
            modifier = Modifier.weight(1f).fillMaxHeight()
                .bounceClick { onChange(true) }
                .clip(RoundedCornerShape(50))
                .background(if (isAsc) TextPrimary.copy(alpha = 0.08f) else Color.Transparent)
                .border(1.dp, if (isAsc) TextPrimary.copy(alpha = 0.65f) else Color.Transparent, RoundedCornerShape(50)),
            contentAlignment = Alignment.Center
        ) { Text("↑ Ascending", color = if (isAsc) TextPrimary else TextMuted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        Box(
            modifier = Modifier.weight(1f).fillMaxHeight()
                .bounceClick { onChange(false) }
                .clip(RoundedCornerShape(50))
                .background(if (!isAsc) TextPrimary.copy(alpha = 0.08f) else Color.Transparent)
                .border(1.dp, if (!isAsc) TextPrimary.copy(alpha = 0.65f) else Color.Transparent, RoundedCornerShape(50)),
            contentAlignment = Alignment.Center
        ) { Text("↓ Descending", color = if (!isAsc) TextPrimary else TextMuted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SwipeableSongRow(
    song: Song,
    isActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeRightPlayNext: () -> Unit,
    onSwipeLeftAddQueue: () -> Unit,
    onMoreClick: () -> Unit
) {
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(dragOffset, spring(stiffness = Spring.StiffnessMediumLow), label = "SwipeRow")
    val threshold = 130f

    Box(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(
            when {
                animatedOffset > 20f -> TextPrimary.copy(alpha = 0.14f)
                animatedOffset < -20f -> SurfaceElevated.copy(alpha = 0.7f)
                else -> Color.Transparent
            }
        )
    ) {
        if (animatedOffset > 25f) {
            Text("Play next", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp))
        } else if (animatedOffset < -25f) {
            Text("Queue +", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp))
        }

        Row(
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isActive) TextPrimary.copy(alpha = 0.08f) else Color.Transparent)
                .pointerInput(song.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragOffset >= threshold) onSwipeRightPlayNext()
                            else if (dragOffset <= -threshold) onSwipeLeftAddQueue()
                            dragOffset = 0f
                        },
                        onDragCancel = { dragOffset = 0f },
                        onHorizontalDrag = { _, delta -> dragOffset = (dragOffset + delta).coerceIn(-180f, 180f) }
                    )
                }
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AlbumArtBox(uri = song.albumArtUri, size = 48.dp, radius = 11.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(song.title, color = if (isActive) AccentMint else TextPrimary, fontSize = 15.sp, fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(modifier = Modifier.size(36.dp).bounceClick(onMoreClick), contentAlignment = Alignment.Center) {
                MoreDotsIcon(tint = TextMuted, size = 15.dp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistsScreen(
    playlists: List<CustomPlaylist>,
    allSongs: List<Song>,
    favorites: List<Song>,
    bottomPadding: Dp,
    onCreatePlaylist: (String) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenPlaylist: (CustomPlaylist) -> Unit,
    onImportClick: () -> Unit,
    onExportJsonClick: () -> Unit,
    onExportM3uClick: () -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var showExportChoice by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Text(
            "Playlists",
            color = TextPrimary,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
        )

        // Unified segmented pill matching Library tab bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(50))
                .background(GlassFill)
                .border(1.dp, GlassBorder, RoundedCornerShape(50))
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).bounceClick { showCreate = true },
                contentAlignment = Alignment.Center
            ) { Text("New", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
            Box(Modifier.width(1.dp).height(18.dp).background(GlassBorder))
            Box(
                modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).bounceClick(onImportClick),
                contentAlignment = Alignment.Center
            ) { Text("Import", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
            Box(Modifier.width(1.dp).height(18.dp).background(GlassBorder))
            Box(
                modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).bounceClick { showExportChoice = true },
                contentAlignment = Alignment.Center
            ) { Text("Export", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
        }

        Spacer(Modifier.height(18.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "pl_favs") {
                val favArt = favorites.firstOrNull()?.albumArtUri
                Column(modifier = Modifier.bounceClick(onOpenFavorites), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(18.dp)).background(SurfaceSolid),
                        contentAlignment = Alignment.Center
                    ) {
                        if (favArt != null) AsyncImage(model = favArt, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else HeartOutlineIcon(tint = TextPrimary, filled = true, size = 40.dp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Favorites", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${favorites.size} songs", color = TextMuted, fontSize = 13.sp)
                }
            }

            items(playlists, key = { it.id }) { pl ->
                val plSongs = pl.songIds.mapNotNull { id -> allSongs.find { it.id == id } }
                val firstArt = plSongs.firstOrNull()?.albumArtUri
                Column(modifier = Modifier.bounceClick { onOpenPlaylist(pl) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(18.dp)).background(SurfaceSolid),
                        contentAlignment = Alignment.Center
                    ) {
                        if (firstArt != null) AsyncImage(model = firstArt, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else PlaylistFillIcon(tint = TextMuted.copy(alpha = 0.6f), size = 40.dp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(pl.name, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${plSongs.size} songs", color = TextMuted, fontSize = 13.sp)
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
                Text("Export format", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceElevated)
                        .bounceClick { showExportChoice = false; onExportM3uClick() },
                    contentAlignment = Alignment.Center
                ) { Text("Export as M3U", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
                Box(
                    modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceElevated)
                        .bounceClick { showExportChoice = false; onExportJsonClick() },
                    contentAlignment = Alignment.Center
                ) { Text("Export as JSON", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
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
                Text("New playlist", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = newName, onValueChange = { newName = it }, singleLine = true,
                    placeholder = { Text("Playlist name", color = TextMuted) },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceElevated, unfocusedContainerColor = SurfaceElevated,
                        focusedBorderColor = AccentMint, unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.weight(1f).height(46.dp).bounceClick { showCreate = false }.clip(RoundedCornerShape(14.dp)).background(SurfaceElevated), contentAlignment = Alignment.Center) {
                        Text("Cancel", color = TextMuted, fontSize = 15.sp)
                    }
                    Box(
                        modifier = Modifier.weight(1f).height(46.dp)
                            .bounceClick {
                                if (newName.isNotBlank()) { onCreatePlaylist(newName.trim()); newName = "" }
                                showCreate = false
                            }
                            .clip(RoundedCornerShape(14.dp)).background(AccentMint),
                        contentAlignment = Alignment.Center
                    ) { Text("Create", color = OnAccent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
                }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistDetailFullScreen(
    playlist: CustomPlaylist,
    songs: List<Song>,
    allSongs: List<Song>,
    currentSongId: Long?,
    isReadOnly: Boolean,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onAddSong: (Long) -> Unit,
    onRemoveSong: (Long) -> Unit,
    onMoveSong: (Int, Int) -> Unit,
    onRename: (String) -> Unit,
    onDeletePlaylist: () -> Unit
) {
    var sortOption by remember { mutableStateOf(PlaylistSortOption.NAME) }
    var sortAsc by remember { mutableStateOf(true) }
    var customOrder by remember { mutableStateOf(!isReadOnly) }
    var showMenu by remember { mutableStateOf(false) }
    var showAddSongs by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember(playlist.name) { mutableStateOf(playlist.name) }
    var songToRemove by remember { mutableStateOf<Song?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }

    // Continuous reorder state so dragging works repeatedly to any position
    val rowHeightPx = with(LocalDensity.current) { 68.dp.toPx() }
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
    val currentSongsState = rememberUpdatedState(displayedSongs)
    val onMoveSongState = rememberUpdatedState(onMoveSong)

    val totalDurationMs = remember(songs) { songs.sumOf { it.durationMs } }
    val totalHrs = totalDurationMs / 3600000L
    val totalMins = (totalDurationMs % 3600000L) / 60000L
    val durationLabel = if (totalHrs > 0) "$totalHrs h $totalMins min" else "$totalMins min"

    Box(modifier = Modifier.fillMaxSize().offset { IntOffset(0, dragY.roundToInt()) }.background(BgMatte)) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item(key = "pl_header") {
            Column(
                modifier = Modifier.fillMaxWidth().statusBarsPadding()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { if (dragY > 140f) onBack(); dragY = 0f },
                            onDragCancel = { dragY = 0f },
                            onVerticalDrag = { _, delta -> dragY = (dragY + delta).coerceAtLeast(0f) }
                        )
                    }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Box(modifier = Modifier.size(40.dp).bounceClick(onBack).clip(CircleShape).background(GlassFill).border(1.dp, GlassBorder, CircleShape), contentAlignment = Alignment.Center) {
                        ChevronLeftIcon(tint = TextPrimary, size = 18.dp)
                    }
                    Box(modifier = Modifier.size(40.dp).bounceClick { showMenu = true }.clip(CircleShape).background(GlassFill).border(1.dp, GlassBorder, CircleShape), contentAlignment = Alignment.Center) {
                        MoreDotsIcon(tint = TextPrimary, size = 16.dp)
                    }
                }

                Spacer(Modifier.height(14.dp))
                AlbumArtBox(uri = songs.firstOrNull()?.albumArtUri, size = 196.dp, radius = 24.dp)
                Spacer(Modifier.height(16.dp))
                Text(playlist.name, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text("${songs.size} songs • $durationLabel", color = TextMuted, fontSize = 14.sp)
                Spacer(Modifier.height(18.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.weight(1f).height(48.dp).bounceClick(onPlayAll).clip(RoundedCornerShape(50)).background(AccentMint),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                    ) {
                        PlayFillIcon(tint = OnAccent, size = 15.dp); Spacer(Modifier.width(8.dp))
                        Text("Play", color = OnAccent, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                    Row(
                        modifier = Modifier.weight(1f).height(48.dp)
                            .bounceClick(onShuffleAll)
                            .clip(RoundedCornerShape(50))
                            .background(GlassFill).border(1.dp, GlassBorder, RoundedCornerShape(50)),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                    ) {
                        ShuffleIcon(tint = TextPrimary, size = 16.dp); Spacer(Modifier.width(8.dp))
                        Text("Shuffle", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        items(displayedSongs.size, key = { idx -> "pld_${idx}_${displayedSongs[idx].id}" }) { idx ->
            val s = displayedSongs[idx]
            val isActive = s.id == currentSongId
            val isDragging = draggingIdx == idx

            Row(
                modifier = Modifier
                    .zIndex(if (isDragging) 1f else 0f)
                    .offset { IntOffset(0, if (isDragging) dragOffsetY.roundToInt() else 0) }
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        when {
                            isDragging -> SurfaceElevated
                            isActive -> TextPrimary.copy(alpha = 0.08f)
                            else -> Color.Transparent
                        }
                    )
                    .bounceClick { onSongClick(displayedSongs, idx) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AlbumArtBox(uri = s.albumArtUri, size = 48.dp, radius = 11.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(s.title, color = if (isActive) AccentMint else TextPrimary, fontSize = 15.sp, fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${s.artist} • ${s.album}", color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(formatTime(s.durationMs), color = TextMuted, fontSize = 12.sp)
                if (!isReadOnly) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .pointerInput(s.id) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        customOrder = true
                                        val liveIdx = currentSongsState.value.indexOfFirst { it.id == s.id }
                                        if (liveIdx >= 0) {
                                            draggingIdx = liveIdx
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
                                    onVerticalDrag = { change, delta ->
                                        change.consume()
                                        val currentIdx = draggingIdx ?: return@detectVerticalDragGestures
                                        dragOffsetY += delta
                                        val list = currentSongsState.value
                                        if (dragOffsetY > rowHeightPx * 0.65f && currentIdx < list.lastIndex) {
                                            onMoveSongState.value(currentIdx, currentIdx + 1)
                                            draggingIdx = currentIdx + 1
                                            dragOffsetY -= rowHeightPx
                                        } else if (dragOffsetY < -rowHeightPx * 0.65f && currentIdx > 0) {
                                            onMoveSongState.value(currentIdx, currentIdx - 1)
                                            draggingIdx = currentIdx - 1
                                            dragOffsetY += rowHeightPx
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) { DragHandleIcon(tint = if (isDragging) TextPrimary else TextMuted, size = 16.dp) }
                }
                Box(modifier = Modifier.size(32.dp).bounceClick { if (!isReadOnly) songToRemove = s else onSongMoreClick(s) }, contentAlignment = Alignment.Center) {
                    MoreDotsIcon(tint = TextMuted, size = 14.dp)
                }
            }
        }
    }
    StatusBarTopScrim(modifier = Modifier.align(Alignment.TopCenter))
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
                Text(s.title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp))
                ConceptMenuRow("Remove from playlist", DangerRed, FontWeight.Medium, { TrashIcon(DangerRed, 17.dp) }, iconBorderColor = DangerRed.copy(alpha = 0.35f)) {
                    songToRemove = null
                    onRemoveSong(s.id)
                }
                ConceptMenuRow("More actions", TextPrimary, icon = { InfoIcon(TextPrimary, 17.dp) }) {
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
                Text(playlist.name, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp))
                if (!isReadOnly) {
                    ConceptMenuRow("Add songs to playlist", TextPrimary, FontWeight.SemiBold, { PlusIcon(TextPrimary, 17.dp) }) { showMenu = false; showAddSongs = true }
                }
                ConceptMenuRow("Sort songs", TextPrimary, icon = { SortIcon(TextPrimary, 17.dp) }) { showMenu = false; showSortSheet = true }
                if (!isReadOnly) {
                    ConceptMenuRow("Rename playlist", TextPrimary, icon = { EditIcon(TextPrimary, 17.dp) }) { showMenu = false; showRename = true }
                    ConceptMenuRow("Delete playlist", DangerRed, FontWeight.Medium, { TrashIcon(DangerRed, 17.dp) }, iconBorderColor = DangerRed.copy(alpha = 0.35f)) { showMenu = false; onDeletePlaylist() }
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
                Text("Sort playlist", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                if (!isReadOnly) SortOptionRow("Custom order", customOrder) { customOrder = true }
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
                Text("Add songs", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    val candidates = allSongs.filterNot { playlist.songIds.contains(it.id) }
                    items(candidates, key = { "add_${it.id}" }) { s ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .bounceClick { onAddSong(s.id) }.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AlbumArtBox(uri = s.albumArtUri, size = 44.dp, radius = 10.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.title, color = TextPrimary, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(s.artist, color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                Text("Rename playlist", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = renameText, onValueChange = { renameText = it }, singleLine = true,
                    shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceElevated, unfocusedContainerColor = SurfaceElevated,
                        focusedBorderColor = AccentMint, unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                    )
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.weight(1f).height(46.dp).bounceClick { showRename = false }.clip(RoundedCornerShape(14.dp)).background(SurfaceElevated), contentAlignment = Alignment.Center) {
                        Text("Cancel", color = TextMuted, fontSize = 15.sp)
                    }
                    Box(modifier = Modifier.weight(1f).height(46.dp).bounceClick { onRename(renameText); showRename = false }.clip(RoundedCornerShape(14.dp)).background(AccentMint), contentAlignment = Alignment.Center) {
                        Text("Save", color = OnAccent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
                    }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArtistDetailFullScreen(
    artist: ArtistGroup,
    currentSongId: Long?,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: (List<Song>) -> Unit,
    onShuffleAll: (List<Song>) -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongMoreClick: (Song) -> Unit
) {
    var dragY by remember { mutableFloatStateOf(0f) }
    var sortOption by remember { mutableStateOf(PlaylistSortOption.NAME) }
    var sortAsc by remember { mutableStateOf(true) }
    var showSortSheet by remember { mutableStateOf(false) }

    val sortedSongs = remember(artist.songs, sortOption, sortAsc) {
        val base = when (sortOption) {
            PlaylistSortOption.NAME -> artist.songs.sortedBy { it.title.lowercase() }
            PlaylistSortOption.DATE -> artist.songs.sortedBy { it.dateAdded }
            PlaylistSortOption.DURATION -> artist.songs.sortedBy { it.durationMs }
        }
        if (sortAsc) base else base.reversed()
    }

    Box(modifier = Modifier.fillMaxSize().offset { IntOffset(0, dragY.roundToInt()) }.background(BgMatte)) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item(key = "artist_hero") {
            Box(
                modifier = Modifier.fillMaxWidth().height(300.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { if (dragY > 140f) onBack(); dragY = 0f },
                            onDragCancel = { dragY = 0f },
                            onVerticalDrag = { _, delta -> dragY = (dragY + delta).coerceAtLeast(0f) }
                        )
                    }
            ) {
                if (artist.artUri != null) AsyncImage(model = artist.artUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else Box(modifier = Modifier.fillMaxSize().background(SurfaceElevated))
                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.2f), BgMatte))))
                Box(
                    modifier = Modifier.statusBarsPadding().padding(start = 18.dp, top = 10.dp).size(42.dp).clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f)).bounceClick(onBack),
                    contentAlignment = Alignment.Center
                ) { ChevronLeftIcon(tint = Color.White, size = 18.dp) }
                Column(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Text(artist.name, color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${artist.albums.size} albums • ${artist.songs.size} songs", color = TextMuted, fontSize = 14.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.weight(1f).height(46.dp).bounceClick { onPlayAll(sortedSongs) }
                                .clip(RoundedCornerShape(50)).background(AccentMint),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                        ) {
                            PlayFillIcon(tint = OnAccent, size = 15.dp); Spacer(Modifier.width(6.dp))
                            Text("Play", color = OnAccent, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                        Row(
                            modifier = Modifier.weight(1f).height(46.dp)
                                .bounceClick { onShuffleAll(sortedSongs) }
                                .clip(RoundedCornerShape(50))
                                .background(GlassFill).border(1.dp, GlassBorder, RoundedCornerShape(50)),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                        ) {
                            ShuffleIcon(tint = TextPrimary, size = 15.dp); Spacer(Modifier.width(6.dp))
                            Text("Shuffle", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
        if (artist.albums.isNotEmpty()) {
            item(key = "artist_albums") {
                Column(modifier = Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Albums", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(artist.albums, key = { it.name }) { alb ->
                            Column(modifier = Modifier.width(128.dp).bounceClick { onAlbumClick(alb) }) {
                                AlbumArtBox(uri = alb.artUri, size = 128.dp, radius = 14.dp)
                                Spacer(Modifier.height(6.dp))
                                Text(alb.name, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${alb.songs.size} tracks", color = TextMuted, fontSize = 12.sp)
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
                Text("Songs", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.bounceClick { showSortSheet = true }.clip(RoundedCornerShape(50)).background(GlassFill).border(1.dp, GlassBorder, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SortIcon(tint = TextPrimary, size = 14.dp)
                    Text("${if (sortAsc) "↑" else "↓"} ${sortOption.label}", color = TextPrimary, fontSize = 13.sp)
                }
            }
        }
        items(sortedSongs.size, key = { "as_${sortedSongs[it].id}" }) { idx ->
            val s = sortedSongs[idx]
            val isActive = s.id == currentSongId
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (isActive) TextPrimary.copy(alpha = 0.08f) else Color.Transparent)
                    .bounceClick { onSongClick(sortedSongs, idx) }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AlbumArtBox(uri = s.albumArtUri, size = 46.dp, radius = 10.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.title, color = if (isActive) AccentMint else TextPrimary, fontSize = 15.sp, fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.album, color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(formatTime(s.durationMs), color = TextMuted, fontSize = 12.sp)
                Box(modifier = Modifier.size(32.dp).bounceClick { onSongMoreClick(s) }, contentAlignment = Alignment.Center) {
                    MoreDotsIcon(tint = TextMuted, size = 14.dp)
                }
            }
        }
    }
    StatusBarTopScrim(modifier = Modifier.align(Alignment.TopCenter))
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
                Text("Sort artist songs", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                PlaylistSortOption.values().forEach { opt -> SortOptionRow(opt.label, sortOption == opt) { sortOption = opt } }
                Spacer(Modifier.height(6.dp)); AscDescToggle(sortAsc) { sortAsc = it }
            }
                    }
        }
    }
}

@Composable
private fun AlbumDetailFullScreen(
    album: AlbumGroup,
    currentSongId: Long?,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSongClick: (Int) -> Unit,
    onSongMoreClick: (Song) -> Unit
) {
    var dragY by remember { mutableFloatStateOf(0f) }
    Box(modifier = Modifier.fillMaxSize().offset { IntOffset(0, dragY.roundToInt()) }.background(BgMatte)) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item(key = "alb_hero") {
            Column(
                modifier = Modifier.fillMaxWidth().statusBarsPadding()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { if (dragY > 140f) onBack(); dragY = 0f },
                            onDragCancel = { dragY = 0f },
                            onVerticalDrag = { _, delta -> dragY = (dragY + delta).coerceAtLeast(0f) }
                        )
                    }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(40.dp).bounceClick(onBack).clip(CircleShape).background(GlassFill).border(1.dp, GlassBorder, CircleShape), contentAlignment = Alignment.Center) {
                        ChevronLeftIcon(tint = TextPrimary, size = 18.dp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                AlbumArtBox(uri = album.artUri, size = 196.dp, radius = 22.dp)
                Spacer(Modifier.height(14.dp))
                Text(album.name, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text("${album.artist} • ${album.songs.size} songs", color = TextMuted, fontSize = 14.sp)
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.weight(1f).height(48.dp).bounceClick(onPlayAll).clip(RoundedCornerShape(50)).background(AccentMint),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                    ) {
                        PlayFillIcon(tint = OnAccent, size = 15.dp); Spacer(Modifier.width(8.dp))
                        Text("Play", color = OnAccent, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                    Row(
                        modifier = Modifier.weight(1f).height(48.dp)
                            .bounceClick(onShuffleAll)
                            .clip(RoundedCornerShape(50))
                            .background(GlassFill).border(1.dp, GlassBorder, RoundedCornerShape(50)),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                    ) {
                        ShuffleIcon(tint = TextPrimary, size = 16.dp); Spacer(Modifier.width(8.dp))
                        Text("Shuffle", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        items(album.songs.size, key = { "albs_${album.songs[it].id}" }) { idx ->
            val s = album.songs[idx]
            val isActive = s.id == currentSongId
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (isActive) TextPrimary.copy(alpha = 0.08f) else Color.Transparent)
                    .bounceClick { onSongClick(idx) }.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("${idx + 1}", color = if (isActive) AccentMint else TextMuted, fontSize = 14.sp, modifier = Modifier.width(26.dp), textAlign = TextAlign.Center)
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.title, color = if (isActive) AccentMint else TextPrimary, fontSize = 15.sp, fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.artist, color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(formatTime(s.durationMs), color = TextMuted, fontSize = 12.sp)
                Box(modifier = Modifier.size(32.dp).bounceClick { onSongMoreClick(s) }, contentAlignment = Alignment.Center) {
                    MoreDotsIcon(tint = TextMuted, size = 14.dp)
                }
            }
        }
    }
    StatusBarTopScrim(modifier = Modifier.align(Alignment.TopCenter))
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
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(songs.size, key = { "${title}_${songs[it].id}" }) { idx ->
                val song = songs[idx]
                val isActive = song.id == currentSongId
                Column(modifier = Modifier.width(132.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .border(if (isActive) 1.5.dp else 0.dp, if (isActive) AccentMint else Color.Transparent, RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = { onSongClick(idx) },
                                onLongClick = { onSongLongClick(song) }
                            )
                    ) {
                        AlbumArtBox(uri = song.albumArtUri, size = 132.dp, radius = 14.dp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(song.title, color = if (isActive) AccentMint else TextPrimary, fontSize = 14.sp, fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.noRippleClickable { onSongClick(idx) })
                    Text(song.artist, color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.noRippleClickable { onArtistClick(song.artist) })
                }
            }
            if (totalCount > 5) {
                item(key = "${title}_all") {
                    Column(
                        modifier = Modifier.width(114.dp).height(132.dp)
                            .bounceClick(onViewAll)
                            .clip(RoundedCornerShape(14.dp))
                            .background(GlassFill).border(1.dp, GlassBorder, RoundedCornerShape(14.dp)),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                    ) {
                        NextFillIcon(tint = TextPrimary, size = 24.dp); Spacer(Modifier.height(8.dp))
                        Text("See all $totalCount", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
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
    onDismiss: () -> Unit,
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
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(
                "$title (${songs.size})",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp).padding(bottom = 12.dp)
            )
            LazyColumn(
                modifier = Modifier.heightIn(max = 520.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(songs.size, key = { "sh_${songs[it].id}" }) { idx ->
                    val s = songs[idx]
                    val isActive = s.id == currentSongId
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(if (isActive) TextPrimary.copy(alpha = 0.08f) else Color.Transparent)
                            .bounceClick { onSongClick(idx) }.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AlbumArtBox(uri = s.albumArtUri, size = 48.dp, radius = 11.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.title, color = if (isActive) AccentMint else TextPrimary, fontSize = 15.sp, fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(s.artist, color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(formatTime(s.durationMs), color = TextMuted, fontSize = 12.sp)
                        Box(modifier = Modifier.size(32.dp).bounceClick { onSongMoreClick(s) }, contentAlignment = Alignment.Center) {
                            MoreDotsIcon(tint = TextMuted, size = 14.dp)
                        }
                    }
                }
            }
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
    bottomPadding: Dp,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    onArtistClick: (ArtistGroup) -> Unit,
    onArtistNameClick: (String) -> Unit
) {
    val trimmed = query.trim()
    var showAllSongs by remember(trimmed) { mutableStateOf(false) }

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

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Text("Search", color = TextPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text("Type song, artist, or album...", color = TextMuted, fontSize = 15.sp) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).bounceClick { onQueryChange("") },
                        contentAlignment = Alignment.Center
                    ) { CloseIcon(tint = TextMuted, size = 14.dp) }
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassFill, unfocusedContainerColor = GlassFill,
                focusedBorderColor = AccentMint, unfocusedBorderColor = GlassBorder,
                focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
        )
        Spacer(Modifier.height(16.dp))

        if (trimmed.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding), contentAlignment = Alignment.Center) {
                Text("Start typing to search songs, albums & artists", color = TextMuted, fontSize = 15.sp)
            }
        } else if (matchedSongs.isEmpty() && matchedAlbums.isEmpty() && matchedArtists.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding), contentAlignment = Alignment.Center) {
                Text("No results for \"$trimmed\"", color = TextMuted, fontSize = 15.sp)
            }
        } else {
            val visibleSongs = if (showAllSongs) matchedSongs else matchedSongs.take(8)
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (matchedArtists.isNotEmpty()) item(key = "sa") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Artists", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(matchedArtists, key = { "sa_${it.name}" }) { art ->
                                Column(modifier = Modifier.width(88.dp).bounceClick { onArtistClick(art) }, horizontalAlignment = Alignment.CenterHorizontally) {
                                    AlbumArtBox(uri = art.artUri, size = 78.dp, radius = 39.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(art.name, color = TextPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                if (matchedAlbums.isNotEmpty()) item(key = "sal") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Albums", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(matchedAlbums, key = { "sal_${it.name}_${it.artist}" }) { alb ->
                                Column(modifier = Modifier.width(108.dp).bounceClick { onAlbumClick(alb) }) {
                                    AlbumArtBox(uri = alb.artUri, size = 108.dp, radius = 12.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(alb.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(alb.artist, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                if (matchedSongs.isNotEmpty()) {
                    item(key = "ss_hdr") { Text("Songs (${matchedSongs.size})", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp)) }
                    items(visibleSongs.size, key = { "ss_${visibleSongs[it].id}" }) { idx ->
                        val song = visibleSongs[idx]
                        val active = song.id == currentSongId
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(14.dp))
                                .background(if (active) TextPrimary.copy(alpha = 0.08f) else Color.Transparent)
                                .bounceClick { onSongClick(matchedSongs, idx) }.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AlbumArtBox(uri = song.albumArtUri, size = 48.dp, radius = 11.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(song.title, color = if (active) AccentMint else TextPrimary, fontSize = 15.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(song.artist, color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.noRippleClickable { onArtistNameClick(song.artist) })
                            }
                            Text(formatTime(song.durationMs), color = TextMuted, fontSize = 12.sp)
                            Box(modifier = Modifier.size(32.dp).bounceClick { onSongMoreClick(song) }, contentAlignment = Alignment.Center) {
                                MoreDotsIcon(tint = TextMuted, size = 14.dp)
                            }
                        }
                    }
                    if (!showAllSongs && matchedSongs.size > 8) {
                        item(key = "ss_more") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(44.dp)
                                    .bounceClick { showAllSongs = true }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GlassFill).border(1.dp, GlassBorder, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) { Text("Show more (${matchedSongs.size - 8})", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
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
    onNext: () -> Unit
) {
    var progress by remember(song.id) { mutableFloatStateOf(0f) }
    LaunchedEffect(controller, isPlaying, song.id) {
        while (controller != null) {
            val dur = controller.duration.takeIf { it > 0L } ?: song.durationMs
            val pos = controller.currentPosition.coerceAtLeast(0L)
            progress = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
            if (!isPlaying) break
            delay(350)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .bounceClick(onClick)
            .clip(RoundedCornerShape(31.dp))
            .background(GlassFill)
            .border(1.dp, GlassBorder, RoundedCornerShape(31.dp))
            .padding(start = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 2.dp.toPx()
                drawArc(TextMuted.copy(alpha = 0.28f), 0f, 360f, false, style = Stroke(width = stroke))
                drawArc(AccentMint, -90f, progress.coerceIn(0f, 1f) * 360f, false, style = Stroke(width = stroke, cap = StrokeCap.Round))
            }
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(SurfaceElevated), contentAlignment = Alignment.Center) {
                if (song.albumArtUri != null) AsyncImage(model = song.albumArtUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else PlaylistFillIcon(tint = TextMuted.copy(alpha = 0.5f), size = 15.dp)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(song.title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.basicMarquee())
            Text(song.artist, color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(SurfaceElevated).bounceClick(onPlayPause), contentAlignment = Alignment.Center) {
                if (isPlaying) PauseFillIcon(TextPrimary, 15.dp) else PlayFillIcon(TextPrimary, 14.dp)
            }
            Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(SurfaceElevated).bounceClick(onNext), contentAlignment = Alignment.Center) {
                NextFillIcon(TextPrimary, 15.dp)
            }
        }
    }
}

@Composable
private fun BottomNavBar(activeTab: AppTab, onSelect: (AppTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(29.dp))
            .background(GlassFill)
            .border(1.dp, GlassBorder, RoundedCornerShape(29.dp))
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavIconItem(activeTab == AppTab.HOME, { onSelect(AppTab.HOME) }) { HomeFillIcon(it, 21.dp) }
        NavIconItem(activeTab == AppTab.LIBRARY, { onSelect(AppTab.LIBRARY) }) { LibraryFillIcon(it, 21.dp) }
        NavIconItem(activeTab == AppTab.PLAYLISTS, { onSelect(AppTab.PLAYLISTS) }) { PlaylistFillIcon(it, 21.dp) }
        NavIconItem(activeTab == AppTab.SEARCH, { onSelect(AppTab.SEARCH) }) { SearchFillIcon(it, 21.dp) }
    }
}

@Composable
private fun NavIconItem(active: Boolean, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val dotScale by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "NavDot"
    )
    Column(
        modifier = Modifier.width(64.dp).fillMaxHeight().bounceClick(onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        icon(if (active) AccentMint else TextMuted)
        Spacer(Modifier.height(4.dp))
        Box(modifier = Modifier.size(4.dp).scale(dotScale).clip(CircleShape).background(AccentMint))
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
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onClearQueue: () -> Unit,
    onArtistClick: () -> Unit,
    onAlbumClick: () -> Unit,
    onOpenSleepTimer: () -> Unit
) {
    var positionMs by remember(song.id) { mutableLongStateOf(controller?.currentPosition?.coerceAtLeast(0L) ?: 0L) }
    var durationMs by remember(song.id) { mutableLongStateOf(controller?.duration?.takeIf { it > 0L } ?: song.durationMs) }

    LaunchedEffect(controller, isPlaying, song.id) {
        while (true) {
            controller?.let {
                positionMs = it.currentPosition.coerceAtLeast(0L)
                durationMs = it.duration.takeIf { d -> d > 0L } ?: song.durationMs
            }
            delay(250)
        }
    }

    var showLyrics by remember { mutableStateOf(false) }
    var showUpNext by remember { mutableStateOf(false) }
    var npDragY by remember { mutableFloatStateOf(0f) }
    var upNextDragY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(showUpNext) {
        if (!showUpNext) {
            delay(300)
            upNextDragY = 0f
        }
    }

    // Continuous drag-to-reorder state for Up Next queue
    val qRowHeightPx = with(LocalDensity.current) { 64.dp.toPx() }
    var draggingQueueIdx by remember { mutableStateOf<Int?>(null) }
    var queueDragOffsetY by remember { mutableFloatStateOf(0f) }
    val currentQueueState = rememberUpdatedState(queue)
    val onMoveQueueState = rememberUpdatedState(onMoveQueueItem)

    val synced = remember(lyrics) { lyrics.any { it.timeMs > 0L } }
    val activeLyricIndex = remember(positionMs, lyrics) {
        if (!synced) 0 else lyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    }

    Box(modifier = Modifier.fillMaxSize().offset { IntOffset(0, npDragY.roundToInt()) }.background(BgMatte)) {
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
                                onDragEnd = { if (npDragY > 140f) onDismiss(); npDragY = 0f },
                                onDragCancel = { npDragY = 0f },
                                onVerticalDrag = { _, delta -> npDragY = (npDragY + delta).coerceAtLeast(0f) }
                            )
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.size(42.dp).bounceClick(onDismiss).clip(CircleShape).background(GlassFill).border(1.dp, GlassBorder, CircleShape), contentAlignment = Alignment.Center) {
                        ChevronDownIcon(TextPrimary, 18.dp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(sourceName, color = TextMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        if (sleepTimerActive) {
                            Box(modifier = Modifier.noRippleClickable(onOpenSleepTimer)) {
                                SleepTimerIcon(TextPrimary, 15.dp)
                            }
                        }
                    }
                    Box(modifier = Modifier.size(42.dp).bounceClick(onOpenMoreSheet).clip(CircleShape).background(GlassFill).border(1.dp, GlassBorder, CircleShape), contentAlignment = Alignment.Center) {
                        MoreDotsIcon(TextPrimary, 16.dp)
                    }
                }

                Spacer(Modifier.weight(1f))

                AnimatedContent(targetState = showLyrics, transitionSpec = { FadeInTween togetherWith FadeOutTween }, label = "ArtLyrics") { lyricsMode ->
                    if (!lyricsMode) {
                        Box(
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(22.dp)).background(SurfaceSolid),
                            contentAlignment = Alignment.Center
                        ) {
                            if (song.albumArtUri != null) AsyncImage(model = song.albumArtUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            else PlaylistFillIcon(TextMuted.copy(alpha = 0.5f), 90.dp)
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(22.dp))
                                .background(GlassFill).border(1.dp, GlassBorder, RoundedCornerShape(22.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (lyrics.isEmpty()) {
                                Text("No lyrics found for this song.", color = TextMuted, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
                            } else if (!synced) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(lyrics.size, key = { "ly_$it" }) { idx ->
                                        Text(
                                            text = lyrics[idx].text,
                                            color = TextPrimary.copy(alpha = 0.9f),
                                            fontSize = 17.sp,
                                            lineHeight = 24.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            } else {
                                val centerIdx = activeLyricIndex.coerceIn(0, lyrics.lastIndex)
                                val prevLine = if (centerIdx > 0) lyrics[centerIdx - 1] else null
                                val currLine = lyrics[centerIdx]
                                val nextLine = if (centerIdx < lyrics.lastIndex) lyrics[centerIdx + 1] else null

                                Column(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    prevLine?.let {
                                        Text(
                                            text = it.text,
                                            color = TextMuted.copy(alpha = 0.55f),
                                            fontSize = 20.sp,
                                            lineHeight = 26.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth().noRippleClickable { onSeek(it.timeMs) }
                                        )
                                    }
                                    Text(
                                        text = currLine.text,
                                        color = AccentMint,
                                        fontSize = 28.sp,
                                        lineHeight = 35.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth().noRippleClickable { onSeek(currLine.timeMs) }
                                    )
                                    nextLine?.let {
                                        Text(
                                            text = it.text,
                                            color = TextMuted.copy(alpha = 0.55f),
                                            fontSize = 20.sp,
                                            lineHeight = 26.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth().noRippleClickable { onSeek(it.timeMs) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(song.title, color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.basicMarquee())
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(song.artist, color = TextMuted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.noRippleClickable(onArtistClick))
                            Text(" • ", color = TextMuted, fontSize = 14.sp)
                            Text(song.album, color = TextMuted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.noRippleClickable(onAlbumClick))
                        }
                    }
                    Box(modifier = Modifier.size(40.dp).bounceClick(onToggleFavorite).clip(CircleShape).background(GlassFill).border(1.dp, GlassBorder, CircleShape), contentAlignment = Alignment.Center) {
                        HeartOutlineIcon(if (isFavorite) AccentMint else TextPrimary, isFavorite, 18.dp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.size(40.dp).bounceClick(onAddToPlaylistClick).clip(CircleShape).background(GlassFill).border(1.dp, GlassBorder, CircleShape), contentAlignment = Alignment.Center) {
                        PlusIcon(TextPrimary, 17.dp)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            var isDraggingSlider by remember(song.id) { mutableStateOf(false) }
            var sliderDragValue by remember(song.id) { mutableFloatStateOf(0f) }
            val playbackProgress = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
            val shownProgress = if (isDraggingSlider) sliderDragValue else playbackProgress
            val shownPositionMs = if (isDraggingSlider) (sliderDragValue * durationMs).toLong() else positionMs
            Slider(
                value = shownProgress,
                onValueChange = {
                    isDraggingSlider = true
                    sliderDragValue = it
                },
                onValueChangeFinished = {
                    onSeek((sliderDragValue * durationMs).toLong())
                    isDraggingSlider = false
                },
                colors = SliderDefaults.colors(thumbColor = TextPrimary, activeTrackColor = TextPrimary, inactiveTrackColor = TextMuted.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth().height(20.dp)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(shownPositionMs), color = TextMuted, fontSize = 12.sp)
                Text("-${formatTime((durationMs - shownPositionMs).coerceAtLeast(0L))}", color = TextMuted, fontSize = 12.sp)
            }

            Spacer(Modifier.height(20.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Box(modifier = Modifier.size(54.dp).bounceClick(onPrev).clip(CircleShape).background(GlassFill).border(1.dp, GlassBorder, CircleShape), contentAlignment = Alignment.Center) { PrevFillIcon(TextPrimary, 20.dp) }
                Spacer(Modifier.width(24.dp))
                Box(modifier = Modifier.size(72.dp).bounceClick(onPlayPause).clip(CircleShape).background(SurfaceElevated).border(1.dp, GlassBorder, CircleShape), contentAlignment = Alignment.Center) {
                    if (isPlaying) PauseFillIcon(TextPrimary, 26.dp) else PlayFillIcon(TextPrimary, 24.dp)
                }
                Spacer(Modifier.width(24.dp))
                Box(modifier = Modifier.size(54.dp).bounceClick(onNext).clip(CircleShape).background(GlassFill).border(1.dp, GlassBorder, CircleShape), contentAlignment = Alignment.Center) { NextFillIcon(TextPrimary, 20.dp) }
            }

            Spacer(Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(GlassFill).border(1.dp, GlassBorder, RoundedCornerShape(22.dp)).padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(40.dp).bounceClick(onToggleShuffle), contentAlignment = Alignment.Center) { ShuffleIcon(if (isShuffle) AccentMint else TextMuted, 18.dp) }
                    Box(Modifier.width(1.dp).height(18.dp).background(GlassBorder))
                    Box(modifier = Modifier.size(40.dp).bounceClick(onToggleRepeat), contentAlignment = Alignment.Center) {
                        RepeatIcon(
                            tint = if (repeatMode != Player.REPEAT_MODE_OFF) AccentMint else TextMuted,
                            size = 18.dp,
                            isRepeatOne = repeatMode == Player.REPEAT_MODE_ONE
                        )
                    }
                }
                Row(
                    modifier = Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(GlassFill).border(1.dp, GlassBorder, RoundedCornerShape(22.dp)).padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(40.dp).bounceClick { showLyrics = !showLyrics }, contentAlignment = Alignment.Center) { LyricsMinimalIcon(if (showLyrics) AccentMint else TextMuted, 18.dp) }
                    Box(Modifier.width(1.dp).height(18.dp).background(GlassBorder))
                    Box(modifier = Modifier.size(40.dp).bounceClick { showUpNext = true }, contentAlignment = Alignment.Center) { QueueMinimalIcon(if (showUpNext) AccentMint else TextMuted, 18.dp) }
                }
            }
        }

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
                    .offset { IntOffset(0, upNextDragY.roundToInt()) }
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .clip(FloatingSheetShape)
                    .background(SheetGlassBg.copy(alpha = 0.96f))
                    .border(1.dp, GlassBorder, FloatingSheetShape)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp).pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { if (upNextDragY > 120f) showUpNext = false else upNextDragY = 0f },
                            onDragCancel = { upNextDragY = 0f },
                            onVerticalDrag = { change, delta -> change.consume(); upNextDragY = (upNextDragY + delta).coerceAtLeast(0f) }
                        )
                    }
                ) {
                    Box(modifier = Modifier.align(Alignment.CenterHorizontally).width(42.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(TextMuted.copy(alpha = 0.45f)))
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Up next", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text("${queue.size} songs • Drag handle to reorder", color = TextMuted, fontSize = 13.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("Clear", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.noRippleClickable { onClearQueue(); showUpNext = false })
                            Text("Close", color = TextMuted, fontSize = 14.sp, modifier = Modifier.noRippleClickable { showUpNext = false })
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 18.dp)
                ) {
                    items(queue.size, key = { idx -> "q_${idx}_${queue[idx].id}" }) { idx ->
                        val qSong = queue[idx]
                        val current = qSong.id == song.id
                        val isDragging = draggingQueueIdx == idx
                        var hDrag by remember { mutableFloatStateOf(0f) }

                        Row(
                            modifier = Modifier
                                .zIndex(if (isDragging) 1f else 0f)
                                .fillMaxWidth()
                                .offset { IntOffset(hDrag.roundToInt(), if (isDragging) queueDragOffsetY.roundToInt() else 0) }
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        isDragging -> SurfaceElevated
                                        current -> TextPrimary.copy(alpha = 0.08f)
                                        else -> Color.Transparent
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (isDragging) TextPrimary.copy(alpha = 0.35f) else Color.Transparent,
                                    RoundedCornerShape(14.dp)
                                )
                                .pointerInput(qSong.id) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            if (hDrag > 120f) onPlayNext(qSong)
                                            else if (hDrag < -120f) onAddToQueue(qSong)
                                            hDrag = 0f
                                        },
                                        onDragCancel = { hDrag = 0f },
                                        onHorizontalDrag = { _, delta -> hDrag = (hDrag + delta).coerceIn(-160f, 160f) }
                                    )
                                }
                                .bounceClick { onQueueSongClick(idx) }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AlbumArtBox(uri = qSong.albumArtUri, size = 46.dp, radius = 10.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(qSong.title, color = if (current) AccentMint else TextPrimary, fontSize = 15.sp, fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${qSong.artist} • ${qSong.album}", color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .pointerInput(qSong.id) {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                val liveIdx = currentQueueState.value.indexOfFirst { it.id == qSong.id }
                                                if (liveIdx >= 0) {
                                                    draggingQueueIdx = liveIdx
                                                    queueDragOffsetY = 0f
                                                }
                                            },
                                            onDragEnd = {
                                                draggingQueueIdx = null
                                                queueDragOffsetY = 0f
                                            },
                                            onDragCancel = {
                                                draggingQueueIdx = null
                                                queueDragOffsetY = 0f
                                            },
                                            onVerticalDrag = { change, delta ->
                                                change.consume()
                                                val liveIdx = draggingQueueIdx ?: return@detectVerticalDragGestures
                                                queueDragOffsetY += delta
                                                val liveQueue = currentQueueState.value
                                                if (queueDragOffsetY > qRowHeightPx * 0.65f && liveIdx < liveQueue.lastIndex) {
                                                    onMoveQueueState.value(liveIdx, liveIdx + 1)
                                                    draggingQueueIdx = liveIdx + 1
                                                    queueDragOffsetY -= qRowHeightPx
                                                } else if (queueDragOffsetY < -qRowHeightPx * 0.65f && liveIdx > 0) {
                                                    onMoveQueueState.value(liveIdx, liveIdx - 1)
                                                    draggingQueueIdx = liveIdx - 1
                                                    queueDragOffsetY += qRowHeightPx
                                                }
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) { DragHandleIcon(tint = if (isDragging) TextPrimary else TextMuted, size = 16.dp) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConceptMenuRow(
    label: String,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    icon: (@Composable () -> Unit)? = null,
    iconBorderColor: Color? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .bounceClick(onClick)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(GlassFill)
                    .border(1.dp, iconBorderColor ?: GlassBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
        }
        Text(
            label,
            color = color,
            fontSize = 15.sp,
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
                .padding(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AlbumArtBox(uri = song.albumArtUri, size = 56.dp, radius = 14.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(song.title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${song.artist} · ${song.album}", color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                QuickCircleAction("Play next", { PlayOutlineIcon(TextPrimary, 18.dp) }) { onDismiss(); onPlayNext() }
                QuickCircleAction("Add to queue", { QueueMinimalIcon(TextPrimary, 18.dp) }) { onDismiss(); onAddToQueue() }
                QuickCircleAction("Playlist", { PlusIcon(TextPrimary, 18.dp) }) { onDismiss(); onAddToPlaylist() }
                QuickCircleAction(if (isFavorite) "Liked" else "Like", { HeartOutlineIcon(if (isFavorite) AccentMint else TextPrimary, isFavorite, 18.dp) }) { onDismiss(); onToggleFavorite() }
            }

            HorizontalDivider(color = GlassBorder, thickness = 0.8.dp)

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ConceptMenuRow("Go to album", TextPrimary, icon = { DiscIcon(TextPrimary, 17.dp) }) { onDismiss(); onGoToAlbum() }
                ConceptMenuRow("Go to artist", TextPrimary, icon = { UserIcon(TextPrimary, 17.dp) }) { onDismiss(); onGoToArtist() }
                ConceptMenuRow("Track info", TextPrimary, icon = { InfoIcon(TextPrimary, 17.dp) }) { onDismiss(); onTrackInfo() }
                ConceptMenuRow("Sleep timer", TextPrimary, icon = { SleepTimerIcon(TextPrimary, 17.dp) }) { onDismiss(); onSleepTimer() }
                ConceptMenuRow("Equalizer & Settings", TextPrimary, icon = { SettingsOutlineIcon(TextPrimary, 17.dp) }) { onDismiss(); onSettings() }
                ConceptMenuRow("Share file", TextPrimary, icon = { ShareIcon(TextPrimary, 17.dp) }) { onDismiss(); onShare() }
                ConceptMenuRow("Delete from device", DangerRed, FontWeight.Medium, { TrashIcon(DangerRed, 17.dp) }, iconBorderColor = DangerRed.copy(alpha = 0.35f)) { onDismiss(); onDelete() }
            }
        }
                }
        }
}

@Composable
private fun QuickCircleAction(label: String, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(78.dp).bounceClick(onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier.size(54.dp).clip(CircleShape).background(GlassFill).border(1.dp, GlassBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) { icon() }
        Text(label, color = TextMuted, fontSize = 12.sp, maxLines = 1, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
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
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sleep timer", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            listOf(15, 30, 45, 60).forEach { mins ->
                SortOptionRow("$mins minutes", false) { onSelectMinutes(mins) }
            }
            SortOptionRow("End of this track", atEndOfTrack) { onSelectEndOfTrack() }
            if (activeEndMs != null || atEndOfTrack) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceElevated).bounceClick(onCancelTimer),
                    contentAlignment = Alignment.Center
                ) { Text("Turn off timer", color = DangerRed, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
                }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackInfoSheet(song: Song, onDismiss: () -> Unit) {
    val file = song.filePath?.let { File(it) }
    val ext = file?.extension?.uppercase()?.ifBlank { "Unknown" } ?: "Unknown"
    val mime = when (ext) {
        "MP3" -> "audio/mpeg"
        "M4A", "AAC" -> "audio/mp4"
        "FLAC" -> "audio/flac"
        "WAV" -> "audio/wav"
        "OGG", "OPUS" -> "audio/ogg"
        else -> "audio/*"
    }
    val sizeBytes = file?.takeIf { it.exists() }?.length() ?: 0L
    val sizeStr = if (sizeBytes > 0L) formatFileSize(sizeBytes) else "Unknown"
    val bitrateStr = if (sizeBytes > 0L && song.durationMs > 0L) {
        val kbps = ((sizeBytes * 8L) / song.durationMs).coerceAtLeast(1L)
        "$kbps kbps"
    } else "Unknown"

    var sampleRateLabel by remember(song.filePath) { mutableStateOf("Reading...") }
    LaunchedEffect(song.filePath) {
        val hz = readRealSampleRateHz(song.filePath)
        sampleRateLabel = if (hz != null && hz > 0) {
            if (hz % 1000 == 0) "${hz / 1000} kHz" else "${"%.1f".format(hz / 1000.0)} kHz"
        } else "Unknown"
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
            Text("Track info", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Surface(
                modifier = Modifier.fillMaxWidth().border(1.dp, GlassBorder, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                color = GlassFill
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    InfoRow("Title", song.title)
                    InfoRow("Artist", song.artist)
                    InfoRow("Album", song.album)
                    InfoRow("Duration", formatTime(song.durationMs))
                    InfoRow("Bitrate", bitrateStr)
                    InfoRow("Format", "$ext • $mime")
                    InfoRow("Sample rate", sampleRateLabel)
                    InfoRow("Size", sizeStr)
                    InfoRow("File path", song.filePath ?: "Unavailable")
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
        "\"${songs.first().title}\" will be permanently removed from your device."
    } else {
        "${songs.size} selected songs will be permanently removed from your device."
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
            Text("Delete permanently?", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(message, color = TextMuted, fontSize = 15.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1f).height(46.dp).bounceClick(onDismiss).clip(RoundedCornerShape(14.dp)).background(SurfaceElevated), contentAlignment = Alignment.Center) { Text("Cancel", color = TextMuted, fontSize = 15.sp) }
                Box(modifier = Modifier.weight(1f).height(46.dp).bounceClick(onConfirm).clip(RoundedCornerShape(14.dp)).background(DangerRed), contentAlignment = Alignment.Center) { Text("Delete", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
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
            Text(if (count == 1) "Add to playlist" else "Add $count songs to playlist", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newPlName, onValueChange = { newPlName = it }, singleLine = true,
                    placeholder = { Text("Create new playlist", color = TextMuted, fontSize = 14.sp) },
                    shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceElevated, unfocusedContainerColor = SurfaceElevated,
                        focusedBorderColor = AccentMint, unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                    )
                )
                Box(
                    modifier = Modifier.height(52.dp).clip(RoundedCornerShape(14.dp)).background(AccentMint)
                        .bounceClick { if (newPlName.isNotBlank()) { onCreateAndAdd(newPlName); newPlName = "" } }
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center
                ) { Text("Add", color = OnAccent, fontWeight = FontWeight.SemiBold, fontSize = 15.sp) }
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
        Text(label, color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Text(value, color = TextPrimary, fontSize = 14.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsEqualizerSheet(
    themeMode: ThemeMode,
    useDynamicColor: Boolean,
    accentPreset: AccentPreset,
    crossfadeSec: Int,
    eqEnabled: Boolean,
    hideShortAudio: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onAccentPresetChange: (AccentPreset) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onEqToggle: (Boolean) -> Unit,
    onHideShortChange: (Boolean) -> Unit,
    onRescan: () -> Unit,
    onDismiss: () -> Unit
) {
    val bandCount = remember { EqualizerController.getBandCount() }
    val range = remember { EqualizerController.getBandLevelRange() }
    val presets = remember { EqualizerController.getPresets() }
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
            Text("Settings", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Surface(modifier = Modifier.fillMaxWidth().border(1.dp, GlassBorder, RoundedCornerShape(16.dp)), shape = RoundedCornerShape(16.dp), color = GlassFill) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Theme", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(ThemeMode.DARK to "Dark", ThemeMode.AMOLED to "AMOLED", ThemeMode.LIGHT to "Light").forEach { (mode, label) ->
                            val selected = themeMode == mode
                            Box(
                                modifier = Modifier.weight(1f).height(40.dp)
                                    .bounceClick { onThemeModeChange(mode) }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) TextPrimary.copy(alpha = 0.08f) else SurfaceElevated)
                                    .border(1.dp, if (selected) TextPrimary.copy(alpha = 0.65f) else Color.Transparent, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) { Text(label, color = if (selected) TextPrimary else TextMuted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Dynamic color", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text("Follow playing song cover", color = TextMuted, fontSize = 12.sp)
                        }
                        Switch(checked = useDynamicColor, onCheckedChange = onDynamicColorChange, colors = SwitchDefaults.colors(checkedThumbColor = OnAccent, checkedTrackColor = AccentMint))
                    }
                }
            }

            Surface(modifier = Modifier.fillMaxWidth().border(1.dp, GlassBorder, RoundedCornerShape(16.dp)), shape = RoundedCornerShape(16.dp), color = GlassFill) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hide short audio", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("Skip clips shorter than 30 seconds", color = TextMuted, fontSize = 13.sp)
                    }
                    Switch(checked = hideShortAudio, onCheckedChange = onHideShortChange, colors = SwitchDefaults.colors(checkedThumbColor = OnAccent, checkedTrackColor = AccentMint))
                }
            }

            Surface(modifier = Modifier.fillMaxWidth().border(1.dp, GlassBorder, RoundedCornerShape(16.dp)), shape = RoundedCornerShape(16.dp), color = GlassFill) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Crossfade (Blend)", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (crossfadeSec == 0) "Off" else "${crossfadeSec}s", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Slider(
                        value = crossfadeSec.toFloat(), valueRange = 0f..12f, steps = 11,
                        onValueChange = { onCrossfadeChange(it.toInt()) },
                        colors = SliderDefaults.colors(thumbColor = AccentMint, activeTrackColor = AccentMint, inactiveTrackColor = SurfaceElevated)
                    )
                }
            }

            Surface(modifier = Modifier.fillMaxWidth().border(1.dp, GlassBorder, RoundedCornerShape(16.dp)), shape = RoundedCornerShape(16.dp), color = GlassFill) {
                Column(
                    modifier = Modifier.padding(16.dp).animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().noRippleClickable { eqExpanded = !eqExpanded },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Equalizer", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(if (eqEnabled) "Active" else "Bypassed (original audio)", color = TextMuted, fontSize = 13.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(if (eqExpanded) "▲" else "▼", color = TextMuted, fontSize = 12.sp)
                            Switch(checked = eqEnabled, onCheckedChange = onEqToggle, colors = SwitchDefaults.colors(checkedThumbColor = OnAccent, checkedTrackColor = AccentMint))
                        }
                    }
                    if (eqExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (bandCount > 0) {
                                if (presets.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(presets.size, key = { "pre_$it" }) { idx ->
                                            Box(
                                                modifier = Modifier.clip(RoundedCornerShape(50)).background(SurfaceElevated)
                                                    .bounceClick { EqualizerController.usePreset(idx.toShort()); refreshTick++ }.padding(horizontal = 14.dp, vertical = 7.dp)
                                            ) { Text(presets[idx], color = TextPrimary, fontSize = 13.sp) }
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
                                                Text(if (freq >= 1000) "${freq / 1000} kHz" else "$freq Hz", color = TextMuted, fontSize = 13.sp)
                                                Text("${(level / 100).toInt()} dB", color = TextPrimary, fontSize = 13.sp)
                                            }
                                            Slider(
                                                value = level, valueRange = range.first.toFloat()..range.second.toFloat(), enabled = eqEnabled,
                                                onValueChange = { level = it; EqualizerController.setBandLevel(band, it.toInt().toShort()) },
                                                colors = SliderDefaults.colors(thumbColor = AccentMint, activeTrackColor = AccentMint, inactiveTrackColor = SurfaceElevated)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text("Play any song once to initialize the device equalizer.", color = TextMuted, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth().height(48.dp)
                    .bounceClick { onRescan(); onDismiss() }
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassFill).border(1.dp, GlassBorder, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) { Text("Rescan local library", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
        }
                }
        }
}

@Composable
private fun AlbumArtBox(uri: Uri?, size: Dp, radius: Dp) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(radius)).background(SurfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        if (uri != null) AsyncImage(model = uri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else PlaylistFillIcon(TextMuted.copy(alpha = 0.5f), size * 0.35f)
    }
}

/* ========================================================================
 * Consistent Minimalist Canvas Icons (uniform stroke weight & style)
 * ======================================================================== */

@Composable private fun HomeFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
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
        drawPath(path, tint, style = Stroke(w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable private fun LibraryFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.11f
        drawLine(tint, Offset(w * 0.22f, h * 0.20f), Offset(w * 0.22f, h * 0.80f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, h * 0.20f), Offset(w * 0.50f, h * 0.80f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.78f, h * 0.28f), Offset(w * 0.78f, h * 0.80f), sw, StrokeCap.Round)
    }
}

@Composable private fun PlaylistFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.14f, h * 0.26f), Offset(w * 0.82f, h * 0.26f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.14f, h * 0.50f), Offset(w * 0.58f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.14f, h * 0.74f), Offset(w * 0.44f, h * 0.74f), sw, StrokeCap.Round)
        drawCircle(tint, w * 0.10f, Offset(w * 0.66f, h * 0.74f), style = Stroke(sw))
        drawLine(tint, Offset(w * 0.76f, h * 0.74f), Offset(w * 0.76f, h * 0.44f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.76f, h * 0.44f), Offset(w * 0.88f, h * 0.49f), sw, StrokeCap.Round)
    }
}

@Composable private fun SearchFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val sw = w * 0.095f
        drawCircle(tint, w * 0.30f, Offset(w * 0.44f, w * 0.44f), style = Stroke(sw))
        drawLine(tint, Offset(w * 0.66f, w * 0.66f), Offset(w * 0.88f, w * 0.88f), sw, StrokeCap.Round)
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
        drawLine(tint, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.78f, h * 0.78f), w * 0.11f, StrokeCap.Round)
    }
}

@Composable private fun PrevFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawPath(Path().apply { moveTo(w * 0.84f, h * 0.20f); lineTo(w * 0.32f, h * 0.5f); lineTo(w * 0.84f, h * 0.80f); close() }, tint)
        drawLine(tint, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.22f, h * 0.78f), w * 0.11f, StrokeCap.Round)
    }
}

@Composable private fun ShuffleIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.1f
        drawLine(tint, Offset(w * 0.14f, h * 0.72f), Offset(w * 0.84f, h * 0.28f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.14f, h * 0.28f), Offset(w * 0.84f, h * 0.72f), sw, StrokeCap.Round)
        drawCircle(tint, sw * 0.6f, Offset(w * 0.86f, h * 0.28f))
        drawCircle(tint, sw * 0.6f, Offset(w * 0.86f, h * 0.72f))
    }
}

@Composable private fun RepeatIcon(tint: Color, size: Dp, isRepeatOne: Boolean = false) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width; val h = this.size.height
            drawRoundRect(tint, Offset(w * 0.12f, h * 0.24f), Size(w * 0.76f, h * 0.52f), CornerRadius(w * 0.18f), style = Stroke(w * 0.1f))
        }
        if (isRepeatOne) {
            Text("1", color = tint, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable private fun SettingsOutlineIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.09f
        drawLine(tint, Offset(w * 0.22f, h * 0.16f), Offset(w * 0.22f, h * 0.84f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.84f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.78f, h * 0.16f), Offset(w * 0.78f, h * 0.84f), sw, StrokeCap.Round)
        drawCircle(SheetGlassBg, w * 0.11f, Offset(w * 0.22f, h * 0.36f))
        drawCircle(tint, w * 0.11f, Offset(w * 0.22f, h * 0.36f), style = Stroke(sw))
        drawCircle(SheetGlassBg, w * 0.11f, Offset(w * 0.50f, h * 0.64f))
        drawCircle(tint, w * 0.11f, Offset(w * 0.50f, h * 0.64f), style = Stroke(sw))
        drawCircle(SheetGlassBg, w * 0.11f, Offset(w * 0.78f, h * 0.42f))
        drawCircle(tint, w * 0.11f, Offset(w * 0.78f, h * 0.42f), style = Stroke(sw))
    }
}

/* Clean, minimalist Thumb Up matching the uniform stroke style of other icons */
@Composable private fun HeartOutlineIcon(tint: Color, filled: Boolean, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thumb = Path().apply {
            moveTo(w * 0.30f, h * 0.46f)
            lineTo(w * 0.47f, h * 0.17f)
            cubicTo(w * 0.50f, h * 0.12f, w * 0.59f, h * 0.14f, w * 0.58f, h * 0.23f)
            lineTo(w * 0.55f, h * 0.42f)
            lineTo(w * 0.77f, h * 0.42f)
            cubicTo(w * 0.85f, h * 0.42f, w * 0.87f, h * 0.49f, w * 0.84f, h * 0.57f)
            lineTo(w * 0.79f, h * 0.76f)
            cubicTo(w * 0.77f, h * 0.81f, w * 0.73f, h * 0.83f, w * 0.66f, h * 0.83f)
            lineTo(w * 0.30f, h * 0.83f)
            close()
        }
        val cuffLineX = w * 0.16f
        if (filled) {
            drawRoundRect(tint, Offset(cuffLineX - w * 0.045f, h * 0.46f), Size(w * 0.09f, h * 0.37f), CornerRadius(w * 0.04f))
            drawPath(thumb, tint)
        } else {
            drawLine(tint, Offset(cuffLineX, h * 0.46f), Offset(cuffLineX, h * 0.83f), w * 0.085f, StrokeCap.Round)
            drawPath(thumb, tint, style = stroke)
        }
    }
}

@Composable private fun PlusIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.10f
        drawLine(tint, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.5f, h * 0.82f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.5f), Offset(w * 0.82f, h * 0.5f), sw, StrokeCap.Round)
    }
}

@Composable private fun CloseIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.11f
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
        drawPath(path, tint, style = Stroke(w * 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round))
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

@Composable private fun ChevronDownIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawPath(Path().apply { moveTo(w * 0.2f, h * 0.35f); lineTo(w * 0.5f, h * 0.68f); lineTo(w * 0.8f, h * 0.35f) }, tint, style = Stroke(w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable private fun ChevronLeftIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawPath(Path().apply { moveTo(w * 0.65f, h * 0.2f); lineTo(w * 0.32f, h * 0.5f); lineTo(w * 0.65f, h * 0.8f) }, tint, style = Stroke(w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable private fun MoreDotsIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val cx = this.size.width / 2f; val r = this.size.width * 0.10f
        drawCircle(tint, r, Offset(cx, this.size.height * 0.22f))
        drawCircle(tint, r, Offset(cx, this.size.height * 0.5f))
        drawCircle(tint, r, Offset(cx, this.size.height * 0.78f))
    }
}

@Composable private fun DragHandleIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.10f
        drawLine(tint, Offset(w * 0.18f, h * 0.32f), Offset(w * 0.82f, h * 0.32f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.52f), Offset(w * 0.82f, h * 0.52f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.72f), Offset(w * 0.82f, h * 0.72f), sw, StrokeCap.Round)
    }
}

@Composable private fun LyricsMinimalIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.10f
        drawLine(tint, Offset(w * 0.18f, h * 0.34f), Offset(w * 0.82f, h * 0.34f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.64f), Offset(w * 0.58f, h * 0.64f), sw, StrokeCap.Round)
    }
}

@Composable private fun QueueMinimalIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.84f, h * 0.28f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.72f), Offset(w * 0.60f, h * 0.72f), sw, StrokeCap.Round)
    }
}

@Composable private fun SortIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.10f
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
        val w = this.size.width; val h = this.size.height; val sw = w * 0.10f
        drawLine(tint, Offset(w * 0.24f, h * 0.76f), Offset(w * 0.76f, h * 0.24f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.82f), Offset(w * 0.34f, h * 0.78f), sw, StrokeCap.Round)
    }
}
