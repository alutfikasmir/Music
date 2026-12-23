package com.suaralokal.player
import androidx.compose.ui.window.Dialog
import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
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

private var BgMatte by mutableStateOf(Color(0xFF0E1012))
private var SurfaceSolid by mutableStateOf(Color(0xFF171A1F))
private var SurfaceElevated by mutableStateOf(Color(0xFF20242B))
private var AccentMint by mutableStateOf(Color(0xFF82D1B2))
private var OnAccent by mutableStateOf(Color(0xFF0B1410))
private var GlassBorder by mutableStateOf(Color.White.copy(alpha = 0.14f))
private var TextPrimary by mutableStateOf(Color(0xFFF2F4F3))
private var TextMuted by mutableStateOf(Color(0xFF8E969A))

private fun applyThemePalette(
    mode: ThemeMode,
    useDynamic: Boolean,
    preset: AccentPreset,
    artworkAccent: Color?
) {
    val accent = if (useDynamic && artworkAccent != null) artworkAccent else Color(preset.colorHex)
    val onAcc = if (accent.luminance() > 0.45f) Color(0xFF0B1410) else Color(0xFFF5F7F6)

    when (mode) {
        ThemeMode.DARK -> {
            BgMatte = Color(0xFF0E1012)
            SurfaceSolid = Color(0xFF171A1F)
            SurfaceElevated = Color(0xFF20242B)
            GlassBorder = Color.White.copy(alpha = 0.14f)
            TextPrimary = Color(0xFFF2F4F3)
            TextMuted = Color(0xFF8E969A)
        }
        ThemeMode.AMOLED -> {
            BgMatte = Color(0xFF000000)
            SurfaceSolid = Color(0xFF0E0F12)
            SurfaceElevated = Color(0xFF181A1F)
            GlassBorder = Color.White.copy(alpha = 0.12f)
            TextPrimary = Color(0xFFF5F7F6)
            TextMuted = Color(0xFF858C91)
        }
        ThemeMode.LIGHT -> {
            BgMatte = Color(0xFFF5F6F8)
            SurfaceSolid = Color(0xFFFFFFFF)
            SurfaceElevated = Color(0xFFECEFF3)
            GlassBorder = Color.Black.copy(alpha = 0.09f)
            TextPrimary = Color(0xFF14171A)
            TextMuted = Color(0xFF636B73)
        }
    }
    AccentMint = accent
    OnAccent = onAcc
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
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L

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
                // Skip overly dark/white/muddy pixels to get vibrant album accent
                if (maxC in 45..245 && (maxC - minC) >= 18) {
                    rSum += r
                    gSum += g
                    bSum += b
                    count++
                }
                x += step
            }
            y += step
        }
        bmp.recycle()
        if (count == 0L) null
        else {
            val r = (rSum / count).toInt().coerceIn(70, 235)
            val g = (gSum / count).toInt().coerceIn(70, 235)
            val b = (bSum / count).toInt().coerceIn(70, 235)
            Color(r, g, b)
        }
    }.getOrNull()
}

private val SystemTypography = Typography(
    headlineLarge = Typography().headlineLarge.copy(fontFamily = FontFamily.Default),
    headlineMedium = Typography().headlineMedium.copy(fontFamily = FontFamily.Default),
    titleLarge = Typography().titleLarge.copy(fontFamily = FontFamily.Default),
    titleMedium = Typography().titleMedium.copy(fontFamily = FontFamily.Default),
    bodyLarge = Typography().bodyLarge.copy(fontFamily = FontFamily.Default),
    bodyMedium = Typography().bodyMedium.copy(fontFamily = FontFamily.Default),
    labelLarge = Typography().labelLarge.copy(fontFamily = FontFamily.Default),
    labelMedium = Typography().labelMedium.copy(fontFamily = FontFamily.Default)
)

private fun Modifier.noRippleClickable(onClick: () -> Unit): Modifier = composed {
    this.clickable(
        indication = null,
        interactionSource = remember { MutableInteractionSource() },
        onClick = onClick
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableHighRefreshRate()
        setContent {
            val context = LocalContext.current
            var themeMode by remember { mutableStateOf(LocalStore.getThemeMode(context)) }
            var useDynamicColor by remember { mutableStateOf(LocalStore.getUseDynamicColor(context)) }
            var accentPreset by remember { mutableStateOf(LocalStore.getAccentPreset(context)) }
            var artworkAccent by remember { mutableStateOf<Color?>(null) }

            applyThemePalette(themeMode, useDynamicColor, accentPreset, artworkAccent)

            val scheme = if (themeMode == ThemeMode.LIGHT) {
                lightColorScheme(
                    primary = AccentMint,
                    onPrimary = OnAccent,
                    background = BgMatte,
                    onBackground = TextPrimary,
                    surface = SurfaceSolid,
                    onSurface = TextPrimary,
                    surfaceVariant = SurfaceElevated,
                    onSurfaceVariant = TextMuted
                )
            } else {
                darkColorScheme(
                    primary = AccentMint,
                    onPrimary = OnAccent,
                    background = BgMatte,
                    onBackground = TextPrimary,
                    surface = SurfaceSolid,
                    onSurface = TextPrimary,
                    surfaceVariant = SurfaceElevated,
                    onSurfaceVariant = TextMuted
                )
            }

            MaterialTheme(
                colorScheme = scheme,
                typography = SystemTypography
            ) {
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
                val preferred = modes
                    .filter { it.refreshRate >= 89f }
                    .maxByOrNull { it.refreshRate }
                    ?: modes.maxByOrNull { it.refreshRate }
                if (preferred != null) {
                    window.attributes = window.attributes.apply {
                        preferredDisplayModeId = preferred.modeId
                    }
                }
            }
        }
    }
}

private enum class AppTab(val index: Int) { HOME(0), LIBRARY(1), PLAYLISTS(2), SEARCH(3) }
private enum class LibraryFilter { SONGS, ALBUMS, ARTISTS }
private enum class SongSortOption(val label: String) { NAME("Name"), DATE("Date"), PLAYS("Plays") }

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
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, requiredPermission) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(requiredPermission)
    }

    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var favoriteIds by remember { mutableStateOf(LocalStore.getFavorites(context)) }
    var recentIds by remember { mutableStateOf(LocalStore.getRecentlyPlayed(context)) }
    var playCounts by remember { mutableStateOf(LocalStore.getPlayCounts(context)) }
    var playlists by remember { mutableStateOf(LocalStore.getPlaylists(context)) }
    var crossfadeSec by remember { mutableIntStateOf(LocalStore.getCrossfadeSeconds(context)) }

    var activeTab by remember { mutableStateOf(AppTab.HOME) }
    var showSettings by remember { mutableStateOf(false) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var expandedShelf by remember { mutableStateOf<Pair<String, List<Song>>?>(null) }
    var selectedArtist by remember { mutableStateOf<ArtistGroup?>(null) }
    var selectedAlbum by remember { mutableStateOf<AlbumGroup?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    var controller by remember { mutableStateOf<MediaController?>(null) }
    var currentSong by remember { mutableStateOf<Song?>(null) }
    var activeQueue by remember { mutableStateOf<List<Song>>(emptyList()) }
    var currentSourceName by remember { mutableStateOf("Library") }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isShuffle by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var eqEnabled by remember { mutableStateOf(EqualizerController.isEnabled) }
    var pendingDeleteSong by remember { mutableStateOf<Song?>(null) }
    var infoSong by remember { mutableStateOf<Song?>(null) }
    var addPlaylistSong by remember { mutableStateOf<Song?>(null) }
    var confirmDeleteSong by remember { mutableStateOf<Song?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(1800)
            statusMessage = null
        }
    }

    // Extract dominant color from currently playing album art for Dynamic Theme
    LaunchedEffect(currentSong?.albumArtUri, useDynamicColor) {
        if (useDynamicColor && currentSong?.albumArtUri != null) {
            onArtworkAccentChange(extractDominantColor(context, currentSong?.albumArtUri))
        } else {
            onArtworkAccentChange(null)
        }
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) songs = loadDeviceSongs(context)
    }

    fun removeSongFromState(target: Song) {
        songs = songs.filterNot { it.id == target.id }
        val newQueue = activeQueue.filterNot { it.id == target.id }
        activeQueue = newQueue
        if (currentSong?.id == target.id) {
            controller?.seekToNext()
            if (newQueue.isEmpty()) {
                controller?.clearMediaItems()
                currentSong = null
                showNowPlaying = false
            }
        }
        pendingDeleteSong = null
    }

    val deleteSenderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            pendingDeleteSong?.let { removeSongFromState(it) }
        } else {
            pendingDeleteSong = null
        }
    }

    fun deleteSongPermanently(song: Song) {
        pendingDeleteSong = song
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val pi = MediaStore.createDeleteRequest(context.contentResolver, listOf(song.uri))
                deleteSenderLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
            }.onFailure { pendingDeleteSong = null }
        } else {
            val deleted = runCatching {
                context.contentResolver.delete(song.uri, null, null) > 0 ||
                    (song.filePath != null && File(song.filePath).delete())
            }.getOrDefault(false)
            if (deleted) removeSongFromState(song) else pendingDeleteSong = null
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

    fun playNextSong(song: Song) {
        val ctrl = controller ?: return
        val item = MediaItem.Builder().setMediaId(song.id.toString()).setUri(song.uri).build()
        if (activeQueue.isEmpty() || ctrl.mediaItemCount == 0) {
            activeQueue = listOf(song)
            ctrl.setMediaItem(item)
            ctrl.prepare()
            ctrl.play()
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

    fun addToQueueSong(song: Song) {
        val ctrl = controller ?: return
        val item = MediaItem.Builder().setMediaId(song.id.toString()).setUri(song.uri).build()
        if (activeQueue.isEmpty() || ctrl.mediaItemCount == 0) {
            activeQueue = listOf(song)
            ctrl.setMediaItem(item)
            ctrl.prepare()
            ctrl.play()
            currentSong = song
        } else {
            ctrl.addMediaItem(item)
            activeQueue = activeQueue + song
        }
        statusMessage = "Added to queue: ${song.title}"
    }

    DisposableEffect(context) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            runCatching {
                val ctrl = future.get()
                controller = ctrl
                ctrl.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) {
                        isPlaying = playing
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        val id = mediaItem?.mediaId?.toLongOrNull()
                        val matched = songs.find { it.id == id }
                        if (matched != null) {
                            currentSong = matched
                            recentIds = LocalStore.addRecentlyPlayed(context, matched.id)
                            playCounts = LocalStore.incrementPlayCount(context, matched.id)
                        }
                    }
                })
            }
        }, MoreExecutors.directExecutor())
        onDispose { runCatching { controller?.release() } }
    }

    LaunchedEffect(controller, isPlaying, currentSong, crossfadeSec) {
        while (true) {
            controller?.let { ctrl ->
                val pos = ctrl.currentPosition.coerceAtLeast(0L)
                val dur = ctrl.duration.takeIf { it > 0L } ?: (currentSong?.durationMs ?: 0L)
                positionMs = pos
                durationMs = dur
                isPlaying = ctrl.isPlaying

                if (crossfadeSec > 0 && dur > 0L && ctrl.isPlaying) {
                    val fadeMs = crossfadeSec * 1000L
                    val remaining = (dur - pos).coerceAtLeast(0L)
                    val targetVol = when {
                        pos < fadeMs -> (pos.toFloat() / fadeMs.toFloat()).coerceIn(0.08f, 1f)
                        remaining < fadeMs -> (remaining.toFloat() / fadeMs.toFloat()).coerceIn(0.08f, 1f)
                        else -> 1f
                    }
                    ctrl.volume = targetVol
                } else if (ctrl.volume != 1f) {
                    ctrl.volume = 1f
                }

                if (currentSong == null && ctrl.currentMediaItem != null) {
                    val id = ctrl.currentMediaItem?.mediaId?.toLongOrNull()
                    currentSong = songs.find { it.id == id }
                }
            }
            delay(200)
        }
    }

    fun playQueue(queue: List<Song>, startIndex: Int, sourceName: String, shuffle: Boolean = false) {
        val ctrl = controller ?: return
        if (queue.isEmpty()) return
        val items = queue.map { song ->
            MediaItem.Builder()
                .setMediaId(song.id.toString())
                .setUri(song.uri)
                .build()
        }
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

    val recent100 = remember(recentIds, songs) {
        recentIds.mapNotNull { id -> songs.find { it.id == id } }.take(100)
    }
    val mostPlayed100 = remember(playCounts, songs) {
        playCounts.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
            .mapNotNull { entry -> songs.find { it.id == entry.key } }
            .take(100)
    }
    val added100 = remember(songs) {
        songs.sortedByDescending { it.dateAdded }.take(100)
    }
    val todayMix = remember(songs) { buildTodayMix(songs) }
    val favoriteSongs = remember(favoriteIds, songs) {
        songs.filter { favoriteIds.contains(it.id) }
    }
    val albums = remember(songs) { buildAlbumGroups(songs) }
    val artists = remember(songs) { buildArtistGroups(songs) }

    fun openArtistByName(name: String) {
        artists.find { it.name.equals(name, ignoreCase = true) }?.let {
            selectedArtist = it
            showNowPlaying = false
        }
    }

    fun openAlbumByName(name: String) {
        albums.find { it.name.equals(name, ignoreCase = true) }?.let {
            selectedAlbum = it
            showNowPlaying = false
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                val name = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Imported Playlist"
                playlists = LocalStore.importPlaylistsFromText(context, text, name, songs)
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = LocalStore.exportPlaylistsToJson(playlists, songs)
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
            }
        }
    }

    val exportM3uLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val m3u = LocalStore.exportPlaylistsToM3u(playlists, songs)
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(m3u) }
            }
        }
    }

    if (!hasPermission) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Storage access required", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Allow audio access to scan and play your local music offline.",
                    color = TextMuted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(AccentMint)
                        .noRippleClickable { permissionLauncher.launch(requiredPermission) }
                        .padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Allow access", color = OnAccent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        return
    }

    val progressFraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Box(modifier = Modifier.fillMaxSize().background(BgMatte)) {
        val bottomInset = if (currentSong != null) 182.dp else 108.dp

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                val forward = targetState.index >= initialState.index
                if (forward) {
                    (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 5 } + fadeOut(tween(160)))
                } else {
                    (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 4 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 5 } + fadeOut(tween(160)))
                }
            },
            label = "FluidTabTransition"
        ) { tab ->
            when (tab) {
                AppTab.HOME -> HomeScreen(
                    totalSongs = songs.size,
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
                    onArtistClick = { openArtistByName(it) },
                    onMixClick = { mix -> playQueue(mix.songs, 0, mix.title, shuffle = false) },
                    onOpenFullList = { title, fullList -> expandedShelf = Pair(title, fullList) }
                )

                AppTab.LIBRARY -> LibraryScreen(
                    songs = songs,
                    albums = albums,
                    artists = artists,
                    playCounts = playCounts,
                    favoriteIds = favoriteIds,
                    currentSongId = currentSong?.id,
                    bottomPadding = bottomInset,
                    onSongClick = { list, idx, src -> playQueue(list, idx, src, shuffle = false) },
                    onPlayNext = { playNextSong(it) },
                    onAddToQueue = { addToQueueSong(it) },
                    onToggleFavorite = { songId -> favoriteIds = LocalStore.toggleFavorite(context, songId) },
                    onAddToPlaylist = { addPlaylistSong = it },
                    onShareSong = { shareSong(it) },
                    onTrackInfo = { infoSong = it },
                    onDeleteRequest = { confirmDeleteSong = it },
                    onAlbumClick = { selectedAlbum = it },
                    onArtistClick = { selectedArtist = it },
                    onOpenArtistByName = { openArtistByName(it) },
                    onOpenAlbumByName = { openAlbumByName(it) }
                )

                AppTab.PLAYLISTS -> PlaylistsScreen(
                    playlists = playlists,
                    allSongs = songs,
                    favorites = favoriteSongs,
                    bottomPadding = bottomInset,
                    onCreatePlaylist = { name -> playlists = LocalStore.createPlaylist(context, name) },
                    onAddSong = { plId, songId -> playlists = LocalStore.addSongToPlaylist(context, plId, songId) },
                    onPlayList = { list, idx, src -> playQueue(list, idx, src, shuffle = false) },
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
                    onAlbumClick = { selectedAlbum = it },
                    onArtistClick = { selectedArtist = it },
                    onArtistNameClick = { openArtistByName(it) }
                )
            }
        }

        // Transient action toast
        AnimatedVisibility(
            visible = statusMessage != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 42.dp)
        ) {
            statusMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SurfaceElevated)
                        .border(1.dp, AccentMint.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(msg, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        // Balanced full-width mini player & bottom navigation bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            currentSong?.let { song ->
                MiniPlayerBar(
                    song = song,
                    isPlaying = isPlaying,
                    progress = progressFraction,
                    onClick = { showNowPlaying = true },
                    onPlayPause = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                    onNext = { controller?.seekToNext() }
                )
            }

            BottomNavBar(
                activeTab = activeTab,
                onSelect = { activeTab = it }
            )
        }

        AnimatedVisibility(
            visible = showNowPlaying && currentSong != null,
            enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(180))
        ) {
            currentSong?.let { song ->
                val isFav = favoriteIds.contains(song.id)
                val lyrics = remember(song.filePath) { loadLyricsForSong(song.filePath) }
                NowPlayingFullScreen(
                    song = song,
                    sourceName = currentSourceName,
                    queue = activeQueue,
                    playlists = playlists,
                    isPlaying = isPlaying,
                    isFavorite = isFav,
                    isShuffle = isShuffle,
                    repeatMode = repeatMode,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    lyrics = lyrics,
                    onDismiss = { showNowPlaying = false },
                    onSeek = { controller?.seekTo(it) },
                    onPlayPause = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                    onPrev = { controller?.seekToPrevious() },
                    onNext = { controller?.seekToNext() },
                    onToggleFavorite = { favoriteIds = LocalStore.toggleFavorite(context, song.id) },
                    onToggleShuffle = {
                        val next = !isShuffle
                        isShuffle = next
                        controller?.shuffleModeEnabled = next
                    },
                    onToggleRepeat = {
                        val next = when (repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                        repeatMode = next
                        controller?.repeatMode = next
                    },
                    onAddToPlaylist = { plId -> playlists = LocalStore.addSongToPlaylist(context, plId, song.id) },
                    onCreatePlaylistAndAdd = { name ->
                        playlists = LocalStore.createPlaylist(context, name, listOf(song.id))
                    },
                    onQueueSongClick = { idx -> playQueue(activeQueue, idx, currentSourceName, shuffle = isShuffle) },
                    onClearQueue = {
                        controller?.clearMediaItems()
                        activeQueue = emptyList()
                    },
                    onArtistClick = { openArtistByName(song.artist) },
                    onAlbumClick = { openAlbumByName(song.album) },
                    onShareSong = { shareSong(song) },
                    onDeleteSong = { deleteSongPermanently(song) },
                    onOpenSettings = { showSettings = true }
                )
            }
        }

        AnimatedVisibility(
            visible = selectedArtist != null,
            enter = slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200)),
            exit = slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(160))
        ) {
            selectedArtist?.let { artist ->
                ArtistDetailFullScreen(
                    artist = artist,
                    onBack = { selectedArtist = null },
                    onPlayAll = {
                        playQueue(artist.songs, 0, artist.name, shuffle = false)
                        selectedArtist = null
                    },
                    onAlbumClick = { alb ->
                        selectedArtist = null
                        selectedAlbum = alb
                    },
                    onSongClick = { idx ->
                        playQueue(artist.songs, idx, artist.name, shuffle = false)
                        selectedArtist = null
                    }
                )
            }
        }
    }

    infoSong?.let { song ->
        TrackInfoDialog(song = song, onDismiss = { infoSong = null })
    }

    confirmDeleteSong?.let { song ->
        DeleteConfirmDialog(
            song = song,
            onDismiss = { confirmDeleteSong = null },
            onConfirm = {
                confirmDeleteSong = null
                deleteSongPermanently(song)
            }
        )
    }

    addPlaylistSong?.let { song ->
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { addPlaylistSong = null },
            onAddToExisting = { plId ->
                playlists = LocalStore.addSongToPlaylist(context, plId, song.id)
                addPlaylistSong = null
                statusMessage = "Added to playlist"
            },
            onCreateAndAdd = { name ->
                playlists = LocalStore.createPlaylist(context, name, listOf(song.id))
                addPlaylistSong = null
                statusMessage = "Created \"$name\""
            }
        )
    }

    selectedAlbum?.let { album ->
        FullSongListSheet(
            title = "${album.name} • ${album.artist}",
            songs = album.songs,
            onDismiss = { selectedAlbum = null },
            onSongClick = { idx ->
                playQueue(album.songs, idx, album.name, shuffle = false)
                selectedAlbum = null
            }
        )
    }

    expandedShelf?.let { (title, list) ->
        FullSongListSheet(
            title = title,
            songs = list,
            onDismiss = { expandedShelf = null },
            onSongClick = { idx ->
                playQueue(list, idx, title, shuffle = false)
                expandedShelf = null
            }
        )
    }

    if (showSettings) {
        SettingsEqualizerSheet(
            themeMode = themeMode,
            useDynamicColor = useDynamicColor,
            accentPreset = accentPreset,
            crossfadeSec = crossfadeSec,
            eqEnabled = eqEnabled,
            onThemeModeChange = onThemeModeChange,
            onDynamicColorChange = onDynamicColorChange,
            onAccentPresetChange = onAccentPresetChange,
            onCrossfadeChange = {
                crossfadeSec = it
                LocalStore.setCrossfadeSeconds(context, it)
            },
            onEqToggle = { enabled ->
                eqEnabled = enabled
                EqualizerController.setEnabled(enabled)
            },
            onRescan = { songs = loadDeviceSongs(context) },
            onDismiss = { showSettings = false }
        )
    }
}

private fun greetingText(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }
}

@Composable
private fun HomeScreen(
    totalSongs: Int,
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
    onArtistClick: (String) -> Unit,
    onMixClick: (MixPlaylist) -> Unit,
    onOpenFullList: (String, List<Song>) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 28.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item(key = "home_header") {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = greetingText(),
                            color = TextPrimary,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(text = "$totalSongs songs", color = TextMuted, fontSize = 14.sp)
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SurfaceSolid)
                            .border(1.dp, GlassBorder, CircleShape)
                            .noRippleClickable(onSettingsClick),
                        contentAlignment = Alignment.Center
                    ) {
                        SettingsFillIcon(tint = AccentMint, size = 20.dp)
                    }
                }

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(AccentMint)
                            .border(1.dp, GlassBorder.copy(alpha = 0.2f), RoundedCornerShape(50))
                            .noRippleClickable(onShuffleAll),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        ShuffleIcon(tint = OnAccent, size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Shuffle", color = OnAccent, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(SurfaceSolid)
                            .border(1.dp, GlassBorder, RoundedCornerShape(50))
                            .noRippleClickable(onPlayNow),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        PlayFillIcon(tint = TextPrimary, size = 16.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Play now", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                }
            }
        }

        todayMix?.let { mix ->
            item(key = "home_today_mix") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Today's Mix", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(SurfaceSolid)
                            .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
                            .noRippleClickable { onMixClick(mix) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AlbumArtBox(uri = mix.songs.firstOrNull()?.albumArtUri, size = 64.dp, radius = 14.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mix.title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(mix.subtitle, color = TextMuted, fontSize = 12.sp)
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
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

        item(key = "home_favs") {
            if (favorites.isNotEmpty()) {
                SongShelfLimited(
                    title = "Favorites",
                    songs = favorites.take(5),
                    totalCount = favorites.size,
                    onSongClick = { idx -> onSongClick(favorites, idx, "Favorites") },
                    onArtistClick = onArtistClick,
                    onViewAll = { onOpenFullList("Favorites", favorites) }
                )
            } else {
                Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Favorites", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceSolid,
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Text(
                            "Tap the heart icon on any song to pin it here.",
                            color = TextMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }

        if (mostPlayed.isNotEmpty()) {
            item(key = "home_most") {
                SongShelfLimited(
                    title = "Most played",
                    songs = mostPlayed.take(5),
                    totalCount = mostPlayed.size,
                    onSongClick = { idx -> onSongClick(mostPlayed, idx, "Most played") },
                    onArtistClick = onArtistClick,
                    onViewAll = { onOpenFullList("Most played", mostPlayed) }
                )
            }
        }

        if (recentSongs.isNotEmpty()) {
            item(key = "home_recent") {
                SongShelfLimited(
                    title = "Recently played",
                    songs = recentSongs.take(5),
                    totalCount = recentSongs.size,
                    onSongClick = { idx -> onSongClick(recentSongs, idx, "Recently played") },
                    onArtistClick = onArtistClick,
                    onViewAll = { onOpenFullList("Recently played", recentSongs) }
                )
            }
        }

        if (recentlyAdded.isNotEmpty()) {
            item(key = "home_added") {
                SongShelfLimited(
                    title = "Recently added",
                    songs = recentlyAdded.take(5),
                    totalCount = recentlyAdded.size,
                    onSongClick = { idx -> onSongClick(recentlyAdded, idx, "Recently added") },
                    onArtistClick = onArtistClick,
                    onViewAll = { onOpenFullList("Recently added", recentlyAdded) }
                )
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    songs: List<Song>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    playCounts: Map<Long, Int>,
    favoriteIds: Set<Long>,
    currentSongId: Long?,
    bottomPadding: Dp,
    onSongClick: (List<Song>, Int, String) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onShareSong: (Song) -> Unit,
    onTrackInfo: (Song) -> Unit,
    onDeleteRequest: (Song) -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    onArtistClick: (ArtistGroup) -> Unit,
    onOpenArtistByName: (String) -> Unit,
    onOpenAlbumByName: (String) -> Unit
) {
    var filter by remember { mutableStateOf(LibraryFilter.SONGS) }
    var sortOption by remember { mutableStateOf(SongSortOption.NAME) }
    var sortAscending by remember { mutableStateOf(true) }
    var menuSong by remember { mutableStateOf<Song?>(null) }

    val sortedSongs = remember(songs, sortOption, sortAscending, playCounts) {
        val base = when (sortOption) {
            SongSortOption.NAME -> songs.sortedBy { it.title.lowercase() }
            SongSortOption.DATE -> songs.sortedBy { it.dateAdded }
            SongSortOption.PLAYS -> songs.sortedBy { playCounts[it.id] ?: 0 }
        }
        if (sortAscending) base else base.reversed()
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val alphabet = remember { ('A'..'Z').map { it.toString() } + "#" }

    Column(modifier = Modifier.fillMaxSize().padding(top = 28.dp)) {
        Text(
            "Library",
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(
                LibraryFilter.SONGS to "Songs",
                LibraryFilter.ALBUMS to "Albums",
                LibraryFilter.ARTISTS to "Artists"
            ).forEach { (tab, label) ->
                val active = filter == tab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (active) AccentMint else SurfaceSolid)
                        .border(1.dp, if (active) AccentMint else GlassBorder, RoundedCornerShape(50))
                        .noRippleClickable { filter = tab }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        label,
                        color = if (active) OnAccent else TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (filter == LibraryFilter.SONGS) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SongSortOption.values().forEach { opt ->
                    val active = sortOption == opt
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) SurfaceElevated else Color.Transparent)
                            .border(1.dp, if (active) AccentMint.copy(alpha = 0.6f) else GlassBorder, RoundedCornerShape(10.dp))
                            .noRippleClickable {
                                if (sortOption == opt) sortAscending = !sortAscending
                                else {
                                    sortOption = opt
                                    sortAscending = opt == SongSortOption.NAME
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        val arrow = if (active) (if (sortAscending) " ↑" else " ↓") else ""
                        Text(
                            "${opt.label}$arrow",
                            color = if (active) AccentMint else TextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        AnimatedContent(
            targetState = filter,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "LibrarySubTab"
        ) { activeFilter ->
            when (activeFilter) {
                LibraryFilter.SONGS -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = if (sortOption == SongSortOption.NAME) 34.dp else 20.dp,
                                bottom = bottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(sortedSongs.size, key = { sortedSongs[it].id }) { idx ->
                                val song = sortedSongs[idx]
                                val isActive = song.id == currentSongId
                                SwipeableSongRow(
                                    song = song,
                                    isActive = isActive,
                                    onClick = { onSongClick(sortedSongs, idx, "Library") },
                                    onSwipeRightPlayNext = { onPlayNext(song) },
                                    onSwipeLeftAddQueue = { onAddToQueue(song) },
                                    onMoreClick = { menuSong = song }
                                )
                            }
                        }

                        // Alphabet fast-scroller on the right edge when sorted by Name
                        if (sortOption == SongSortOption.NAME && sortedSongs.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 4.dp, bottom = bottomPadding / 2)
                                    .pointerInput(sortedSongs) {
                                        detectVerticalDragGestures { change, _ ->
                                            change.consume()
                                            val frac = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 0.999f)
                                            val letterIdx = (frac * alphabet.size).toInt().coerceIn(0, alphabet.lastIndex)
                                            val ch = alphabet[letterIdx]
                                            val target = sortedSongs.indexOfFirst { s ->
                                                val first = s.title.firstOrNull()?.uppercaseChar() ?: '#'
                                                if (ch == "#") !first.isLetter() else first.toString() == ch
                                            }
                                            if (target >= 0) {
                                                scope.launch { listState.scrollToItem(target) }
                                            }
                                        }
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                alphabet.forEach { ch ->
                                    Text(
                                        text = ch,
                                        color = TextMuted.copy(alpha = 0.78f),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .noRippleClickable {
                                                val target = sortedSongs.indexOfFirst { s ->
                                                    val first = s.title.firstOrNull()?.uppercaseChar() ?: '#'
                                                    if (ch == "#") !first.isLetter() else first.toString() == ch
                                                }
                                                if (target >= 0) scope.launch { listState.scrollToItem(target) }
                                            }
                                            .padding(horizontal = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                LibraryFilter.ALBUMS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(albums, key = { "${it.name}_${it.artist}" }) { alb ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(SurfaceSolid)
                                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                                    .noRippleClickable { onAlbumClick(alb) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AlbumArtBox(uri = alb.artUri, size = 54.dp, radius = 12.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(alb.name, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${alb.artist} • ${alb.songs.size} songs", color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                LibraryFilter.ARTISTS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(artists, key = { it.name }) { art ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(SurfaceSolid)
                                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                                    .noRippleClickable { onArtistClick(art) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AlbumArtBox(uri = art.artUri, size = 54.dp, radius = 27.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(art.name, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${art.albums.size} albums • ${art.songs.size} songs", color = TextMuted, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    menuSong?.let { song ->
        val isFav = favoriteIds.contains(song.id)
        AlertDialog(
            onDismissRequest = { menuSong = null },
            containerColor = SurfaceSolid,
            title = { Text(song.title, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Play next", color = AccentMint, fontWeight = FontWeight.Medium, modifier = Modifier.noRippleClickable {
                        menuSong = null; onPlayNext(song)
                    }.padding(vertical = 3.dp))
                    Text("Add to queue", color = TextPrimary, modifier = Modifier.noRippleClickable {
                        menuSong = null; onAddToQueue(song)
                    }.padding(vertical = 3.dp))
                    Text(if (isFav) "Remove from favorites" else "Add to favorites", color = TextPrimary, modifier = Modifier.noRippleClickable {
                        menuSong = null; onToggleFavorite(song.id)
                    }.padding(vertical = 3.dp))
                    Text("Add to playlist", color = TextPrimary, modifier = Modifier.noRippleClickable {
                        menuSong = null; onAddToPlaylist(song)
                    }.padding(vertical = 3.dp))
                    HorizontalDivider(color = GlassBorder)
                    Text("Go to artist (${song.artist})", color = TextPrimary, modifier = Modifier.noRippleClickable {
                        menuSong = null; onOpenArtistByName(song.artist)
                    }.padding(vertical = 3.dp))
                    Text("Go to album (${song.album})", color = TextPrimary, modifier = Modifier.noRippleClickable {
                        menuSong = null; onOpenAlbumByName(song.album)
                    }.padding(vertical = 3.dp))
                    Text("Share", color = TextPrimary, modifier = Modifier.noRippleClickable {
                        menuSong = null; onShareSong(song)
                    }.padding(vertical = 3.dp))
                    Text("Track info", color = TextPrimary, modifier = Modifier.noRippleClickable {
                        menuSong = null; onTrackInfo(song)
                    }.padding(vertical = 3.dp))
                    HorizontalDivider(color = GlassBorder)
                    Text("Delete permanently", color = Color(0xFFFF6B6B), fontWeight = FontWeight.Medium, modifier = Modifier.noRippleClickable {
                        menuSong = null; onDeleteRequest(song)
                    }.padding(vertical = 3.dp))
                }
            },
            confirmButton = {
                Text("Close", color = TextMuted, modifier = Modifier.noRippleClickable { menuSong = null }.padding(8.dp))
            }
        )
    }
}

@Composable
private fun SwipeableSongRow(
    song: Song,
    isActive: Boolean,
    onClick: () -> Unit,
    onSwipeRightPlayNext: () -> Unit,
    onSwipeLeftAddQueue: () -> Unit,
    onMoreClick: () -> Unit
) {
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffset,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "SwipeRow"
    )
    val threshold = 130f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    animatedOffset > 20f -> AccentMint.copy(alpha = 0.25f)
                    animatedOffset < -20f -> SurfaceElevated
                    else -> Color.Transparent
                }
            )
    ) {
        if (animatedOffset > 25f) {
            Text(
                "Play next",
                color = AccentMint,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp)
            )
        } else if (animatedOffset < -25f) {
            Text(
                "Queue +",
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp)
            )
        }

        Row(
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isActive) SurfaceElevated else SurfaceSolid)
                .border(1.dp, if (isActive) AccentMint.copy(alpha = 0.55f) else GlassBorder, RoundedCornerShape(14.dp))
                .pointerInput(song.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragOffset >= threshold) onSwipeRightPlayNext()
                            else if (dragOffset <= -threshold) onSwipeLeftAddQueue()
                            dragOffset = 0f
                        },
                        onDragCancel = { dragOffset = 0f },
                        onHorizontalDrag = { _, delta ->
                            dragOffset = (dragOffset + delta).coerceIn(-180f, 180f)
                        }
                    )
                }
                .noRippleClickable(onClick)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AlbumArtBox(uri = song.albumArtUri, size = 46.dp, radius = 10.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    song.title,
                    color = if (isActive) AccentMint else TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(song.artist, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .noRippleClickable(onMoreClick),
                contentAlignment = Alignment.Center
            ) {
                MoreDotsIcon(tint = TextMuted, size = 14.dp)
            }
        }
    }
}

@Composable
private fun ArtistDetailFullScreen(
    artist: ArtistGroup,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    onSongClick: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMatte),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item(key = "artist_hero") {
            Box(modifier = Modifier.fillMaxWidth().height(290.dp)) {
                if (artist.artUri != null) {
                    AsyncImage(
                        model = artist.artUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(SurfaceElevated))
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.25f), BgMatte)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .padding(start = 18.dp, top = 28.dp)
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(1.dp, GlassBorder, CircleShape)
                        .noRippleClickable(onBack),
                    contentAlignment = Alignment.Center
                ) {
                    ChevronLeftIcon(tint = Color.White, size = 18.dp)
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(artist.name, color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${artist.albums.size} albums • ${artist.songs.size} songs", color = TextMuted, fontSize = 13.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(AccentMint)
                            .noRippleClickable(onPlayAll),
                        contentAlignment = Alignment.Center
                    ) {
                        PlayFillIcon(tint = OnAccent, size = 18.dp)
                    }
                }
            }
        }

        if (artist.albums.isNotEmpty()) {
            item(key = "artist_albums") {
                Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Albums",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(artist.albums, key = { it.name }) { alb ->
                            Column(
                                modifier = Modifier
                                    .width(124.dp)
                                    .noRippleClickable { onAlbumClick(alb) }
                            ) {
                                AlbumArtBox(uri = alb.artUri, size = 124.dp, radius = 14.dp)
                                Spacer(Modifier.height(6.dp))
                                Text(alb.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${alb.songs.size} tracks", color = TextMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        item(key = "artist_songs_header") {
            Text(
                "Songs",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp)
            )
        }

        items(artist.songs.size, key = { "art_s_${artist.songs[it].id}" }) { idx ->
            val s = artist.songs[idx]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 5.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceSolid)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                    .noRippleClickable { onSongClick(idx) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AlbumArtBox(uri = s.albumArtUri, size = 44.dp, radius = 10.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.album, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(formatTime(s.durationMs), color = TextMuted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SongShelfLimited(
    title: String,
    songs: List<Song>,
    totalCount: Int,
    onSongClick: (Int) -> Unit,
    onArtistClick: (String) -> Unit,
    onViewAll: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            items(songs.size, key = { "${title}_${songs[it].id}" }) { idx ->
                val song = songs[idx]
                Column(modifier = Modifier.width(126.dp)) {
                    Box(modifier = Modifier.noRippleClickable { onSongClick(idx) }) {
                        AlbumArtBox(uri = song.albumArtUri, size = 126.dp, radius = 14.dp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = song.title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.noRippleClickable { onSongClick(idx) }
                    )
                    Text(
                        text = song.artist,
                        color = TextMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.noRippleClickable { onArtistClick(song.artist) }
                    )
                }
            }

            if (totalCount > 5 || totalCount > 0) {
                item(key = "${title}_see_all") {
                    Column(
                        modifier = Modifier
                            .width(108.dp)
                            .height(126.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceSolid)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                            .noRippleClickable(onViewAll),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        NextFillIcon(tint = AccentMint, size = 24.dp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "See all $totalCount",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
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
    onDismiss: () -> Unit,
    onSongClick: (Int) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = BgMatte) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text(
                "$title (${songs.size})",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            LazyColumn(
                modifier = Modifier.heightIn(max = 520.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(songs.size, key = { "sheet_${songs[it].id}" }) { idx ->
                    val s = songs[idx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceSolid)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                            .noRippleClickable { onSongClick(idx) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AlbumArtBox(uri = s.albumArtUri, size = 46.dp, radius = 10.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(s.artist, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(formatTime(s.durationMs), color = TextMuted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistsScreen(
    playlists: List<CustomPlaylist>,
    allSongs: List<Song>,
    favorites: List<Song>,
    bottomPadding: Dp,
    onCreatePlaylist: (String) -> Unit,
    onAddSong: (String, Long) -> Unit,
    onPlayList: (List<Song>, Int, String) -> Unit,
    onImportClick: () -> Unit,
    onExportJsonClick: () -> Unit,
    onExportM3uClick: () -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var showExportChoice by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var selectedPlaylist by remember { mutableStateOf<CustomPlaylist?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(top = 28.dp)) {
        Text(
            "Playlists",
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(Modifier.height(14.dp))
Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceSolid)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                    .noRippleClickable { showCreate = true },
                contentAlignment = Alignment.Center
            ) {
                Text("New", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceSolid)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                    .noRippleClickable(onImportClick),
                contentAlignment = Alignment.Center
            ) {
                Text("Import", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceSolid)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                    .noRippleClickable { showExportChoice = true },
                contentAlignment = Alignment.Center
            ) {
                Text("Export", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(14.dp))
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "pl_favs") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                        .noRippleClickable { if (favorites.isNotEmpty()) onPlayList(favorites, 0, "Favorites") }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentMint.copy(alpha = 0.16f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        HeartFillIcon(tint = AccentMint, size = 22.dp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Favorites", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text("${favorites.size} songs", color = TextMuted, fontSize = 13.sp)
                    }
                }
            }

            items(playlists, key = { it.id }) { pl ->
                val plSongs = pl.songIds.mapNotNull { id -> allSongs.find { it.id == id } }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                        .noRippleClickable { selectedPlaylist = pl }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceElevated)
                            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        PlaylistFillIcon(tint = TextPrimary, size = 22.dp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pl.name, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text("${plSongs.size} songs", color = TextMuted, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    if (showExportChoice) {
        AlertDialog(
            onDismissRequest = { showExportChoice = false },
            containerColor = SurfaceSolid,
            title = { Text("Export format", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceElevated)
                            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                            .noRippleClickable {
                                showExportChoice = false
                                onExportM3uClick()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Export as M3U", color = TextPrimary, fontWeight = FontWeight.Medium)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceElevated)
                            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                            .noRippleClickable {
                                showExportChoice = false
                                onExportJsonClick()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Export as JSON", color = TextPrimary, fontWeight = FontWeight.Medium)
                    }
                }
            },
            confirmButton = {
                Text("Cancel", color = TextMuted, modifier = Modifier.noRippleClickable { showExportChoice = false }.padding(8.dp))
            }
        )
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = SurfaceSolid,
            title = { Text("New playlist", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    placeholder = { Text("Playlist name", color = TextMuted) }
                )
            },
            confirmButton = {
                Text(
                    "Create",
                    color = AccentMint,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.noRippleClickable {
                        if (newName.isNotBlank()) {
                            onCreatePlaylist(newName)
                            newName = ""
                        }
                        showCreate = false
                    }.padding(8.dp)
                )
            },
            dismissButton = {
                Text("Cancel", color = TextMuted, modifier = Modifier.noRippleClickable { showCreate = false }.padding(8.dp))
            }
        )
    }

    selectedPlaylist?.let { pl ->
        val updated = playlists.find { it.id == pl.id } ?: pl
        val plSongs = updated.songIds.mapNotNull { id -> allSongs.find { it.id == id } }
        AlertDialog(
            onDismissRequest = { selectedPlaylist = null },
            containerColor = SurfaceSolid,
            title = { Text(updated.name, color = TextPrimary) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    if (plSongs.isNotEmpty()) {
                        items(plSongs.size, key = { "pl_s_${plSongs[it].id}" }) { idx ->
                            val s = plSongs[idx]
                            Text(
                                text = "▶  ${s.title} • ${s.artist}",
                                color = AccentMint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .noRippleClickable {
                                        onPlayList(plSongs, idx, updated.name)
                                        selectedPlaylist = null
                                    }
                                    .padding(vertical = 8.dp)
                            )
                        }
                        item { HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 8.dp)) }
                    }
                    item { Text("Add songs", color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp)) }
                    items(allSongs.filterNot { updated.songIds.contains(it.id) }.take(40), key = { it.id }) { s ->
                        Text(
                            text = "+  ${s.title}",
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .noRippleClickable { onAddSong(updated.id, s.id) }
                                .padding(vertical = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Text("Done", color = AccentMint, modifier = Modifier.noRippleClickable { selectedPlaylist = null }.padding(8.dp))
            }
        )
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
    onAlbumClick: (AlbumGroup) -> Unit,
    onArtistClick: (ArtistGroup) -> Unit,
    onArtistNameClick: (String) -> Unit
) {
    val trimmed = query.trim()
    var showAllSongs by remember(trimmed) { mutableStateOf(false) }

    val matchedArtists = remember(trimmed, artists) {
        if (trimmed.isEmpty()) emptyList()
        else artists.filter { it.name.contains(trimmed, ignoreCase = true) }
    }
    val matchedAlbums = remember(trimmed, albums) {
        if (trimmed.isEmpty()) emptyList()
        else albums.filter {
            it.name.contains(trimmed, ignoreCase = true) || it.artist.contains(trimmed, ignoreCase = true)
        }
    }
    val matchedSongs = remember(trimmed, songs) {
        if (trimmed.isEmpty()) emptyList()
        else songs.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.artist.contains(trimmed, ignoreCase = true) ||
                it.album.contains(trimmed, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(top = 28.dp)) {
        Text(
            "Search",
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text("Type song, artist, or album...", color = TextMuted) },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceSolid,
                unfocusedContainerColor = SurfaceSolid,
                focusedBorderColor = AccentMint,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
        )
        Spacer(Modifier.height(16.dp))

        if (trimmed.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding), contentAlignment = Alignment.Center) {
                Text("Start typing to search songs, albums & artists", color = TextMuted, fontSize = 14.sp)
            }
        } else if (matchedSongs.isEmpty() && matchedAlbums.isEmpty() && matchedArtists.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding), contentAlignment = Alignment.Center) {
                Text("No results for \"$trimmed\"", color = TextMuted, fontSize = 14.sp)
            }
        } else {
            val visibleSongs = if (showAllSongs) matchedSongs else matchedSongs.take(8)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (matchedArtists.isNotEmpty()) {
                    item(key = "srch_artists") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Artists", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
                            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(matchedArtists, key = { "sa_${it.name}" }) { art ->
                                    Column(
                                        modifier = Modifier.width(86.dp).noRippleClickable { onArtistClick(art) },
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        AlbumArtBox(uri = art.artUri, size = 76.dp, radius = 38.dp)
                                        Spacer(Modifier.height(6.dp))
                                        Text(art.name, color = TextPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }

                if (matchedAlbums.isNotEmpty()) {
                    item(key = "srch_albums") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Albums", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
                            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(matchedAlbums, key = { "sal_${it.name}_${it.artist}" }) { alb ->
                                    Column(modifier = Modifier.width(104.dp).noRippleClickable { onAlbumClick(alb) }) {
                                        AlbumArtBox(uri = alb.artUri, size = 104.dp, radius = 12.dp)
                                        Spacer(Modifier.height(6.dp))
                                        Text(alb.name, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(alb.artist, color = TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }

                if (matchedSongs.isNotEmpty()) {
                    item(key = "srch_songs_hdr") {
                        Text(
                            "Songs (${matchedSongs.size})",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                    items(visibleSongs.size, key = { "srch_${visibleSongs[it].id}" }) { idx ->
                        val song = visibleSongs[idx]
                        val active = song.id == currentSongId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) SurfaceElevated else SurfaceSolid)
                                .border(1.dp, if (active) AccentMint.copy(alpha = 0.55f) else GlassBorder, RoundedCornerShape(14.dp))
                                .noRippleClickable { onSongClick(matchedSongs, idx) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AlbumArtBox(uri = song.albumArtUri, size = 46.dp, radius = 10.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    song.title,
                                    color = if (active) AccentMint else TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    song.artist,
                                    color = TextMuted,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.noRippleClickable { onArtistNameClick(song.artist) }
                                )
                            }
                            Text(formatTime(song.durationMs), color = TextMuted, fontSize = 12.sp)
                        }
                    }

                    if (!showAllSongs && matchedSongs.size > 8) {
                        item(key = "srch_show_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(SurfaceSolid)
                                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                                    .noRippleClickable { showAllSongs = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Tampilkan selengkapnya (${matchedSongs.size - 8})",
                                    color = AccentMint,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    song: Song,
    isPlaying: Boolean,
    progress: Float,
    onClick: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(SurfaceSolid)
            .border(1.dp, GlassBorder, RoundedCornerShape(32.dp))
            .noRippleClickable(onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 2.5.dp.toPx()
                drawArc(
                    color = TextMuted.copy(alpha = 0.25f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke)
                )
                drawArc(
                    color = AccentMint,
                    startAngle = -90f,
                    sweepAngle = (progress.coerceIn(0f, 1f)) * 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                if (song.albumArtUri != null) {
                    AsyncImage(
                        model = song.albumArtUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    PlaylistFillIcon(tint = TextMuted.copy(alpha = 0.5f), size = 16.dp)
                }
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(song.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(SurfaceElevated)
                .border(1.dp, GlassBorder, CircleShape)
                .noRippleClickable(onPlayPause),
            contentAlignment = Alignment.Center
        ) {
            if (isPlaying) PauseFillIcon(tint = TextPrimary, size = 16.dp)
            else PlayFillIcon(tint = TextPrimary, size = 15.dp)
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(SurfaceElevated)
                .border(1.dp, GlassBorder, CircleShape)
                .noRippleClickable(onNext),
            contentAlignment = Alignment.Center
        ) {
            NextFillIcon(tint = TextPrimary, size = 16.dp)
        }
    }
}

@Composable
private fun BottomNavBar(
    activeTab: AppTab,
    onSelect: (AppTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .clip(RoundedCornerShape(31.dp))
            .background(SurfaceSolid)
            .border(1.dp, GlassBorder, RoundedCornerShape(31.dp))
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavIconItem(active = activeTab == AppTab.HOME, onClick = { onSelect(AppTab.HOME) }) { tint ->
            HomeFillIcon(tint = tint, size = 22.dp)
        }
        NavIconItem(active = activeTab == AppTab.LIBRARY, onClick = { onSelect(AppTab.LIBRARY) }) { tint ->
            LibraryFillIcon(tint = tint, size = 22.dp)
        }
        NavIconItem(active = activeTab == AppTab.PLAYLISTS, onClick = { onSelect(AppTab.PLAYLISTS) }) { tint ->
            PlaylistFillIcon(tint = tint, size = 22.dp)
        }
        NavIconItem(active = activeTab == AppTab.SEARCH, onClick = { onSelect(AppTab.SEARCH) }) { tint ->
            SearchFillIcon(tint = tint, size = 22.dp)
        }
    }
}

@Composable
private fun NavIconItem(
    active: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (active) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "NavScale"
    )
    Column(
        modifier = Modifier
            .width(64.dp)
            .fillMaxHeight()
            .scale(scale)
            .noRippleClickable(onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon(if (active) AccentMint else TextMuted)
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (active) AccentMint else Color.Transparent)
        )
    }
}

@Composable
private fun NowPlayingFullScreen(
    song: Song,
    sourceName: String,
    queue: List<Song>,
    playlists: List<CustomPlaylist>,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    positionMs: Long,
    durationMs: Long,
    lyrics: List<LyricLine>,
    onDismiss: () -> Unit,
    onSeek: (Long) -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onAddToPlaylist: (String) -> Unit,
    onCreatePlaylistAndAdd: (String) -> Unit,
    onQueueSongClick: (Int) -> Unit,
    onClearQueue: () -> Unit,
    onArtistClick: () -> Unit,
    onAlbumClick: () -> Unit,
    onShareSong: () -> Unit,
    onDeleteSong: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var showLyrics by remember { mutableStateOf(false) }
    var showUpNext by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showTrackInfo by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var npDragY by remember { mutableFloatStateOf(0f) }
    var upNextDragY by remember { mutableFloatStateOf(0f) }

    val synced = remember(lyrics) { lyrics.any { it.timeMs > 0L } }
    val activeLyricIndex = remember(positionMs, lyrics) {
        if (!synced) -1 else lyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState()
    LaunchedEffect(activeLyricIndex, showLyrics) {
        if (showLyrics && synced && lyrics.isNotEmpty() && activeLyricIndex >= 0) {
            listState.animateScrollToItem((activeLyricIndex - 1).coerceAtLeast(0))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, npDragY.roundToInt()) }
            .background(BgMatte)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Drag down on top bar to dismiss Now Playing
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (npDragY > 140f) onDismiss()
                                npDragY = 0f
                            },
                            onDragCancel = { npDragY = 0f },
                            onVerticalDrag = { _, delta ->
                                npDragY = (npDragY + delta).coerceAtLeast(0f)
                            }
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, CircleShape)
                        .noRippleClickable(onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    ChevronDownIcon(tint = TextPrimary, size = 18.dp)
                }

                Text(
                    text = sourceName,
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, CircleShape)
                        .noRippleClickable { showMoreMenu = true },
                    contentAlignment = Alignment.Center
                ) {
                    MoreDotsIcon(tint = TextPrimary, size = 16.dp)
                }
            }

            Spacer(Modifier.weight(1f))

            AnimatedContent(
                targetState = showLyrics,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                label = "ArtLyrics"
            ) { lyricsMode ->
                if (!lyricsMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(SurfaceSolid)
                            .border(1.dp, GlassBorder, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (song.albumArtUri != null) {
                            AsyncImage(
                                model = song.albumArtUri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            PlaylistFillIcon(tint = TextMuted.copy(alpha = 0.5f), size = 90.dp)
                        }
                    }
} else {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(22.dp))
            .background(SurfaceSolid)
            .border(1.dp, GlassBorder, RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (lyrics.isEmpty()) {
            Text(
                "No lyrics found for this song.",
                color = TextMuted,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(24.dp)
            )
        } else if (synced) {
            val startIdx = (activeLyricIndex - 2).coerceAtLeast(0)
            val endIdx = (startIdx + 4).coerceAtMost(lyrics.lastIndex)
            val adjustedStart = (endIdx - 4).coerceAtLeast(0)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                for (idx in adjustedStart..endIdx) {
                    val dist = kotlin.math.abs(idx - activeLyricIndex)
                    val active = dist == 0
                    Text(
                        text = lyrics[idx].text,
                        color = if (active) AccentMint else TextMuted.copy(alpha = if (dist == 1) 0.72f else 0.36f),
                        fontSize = if (active) 22.sp else 17.sp,
                        lineHeight = if (active) 28.sp else 22.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(lyrics.size, key = { "lyr_$it" }) { idx ->
                    Text(
                        text = lyrics[idx].text,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
}
            Spacer(Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = song.title,
                        color = TextPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = song.artist,
                            color = TextMuted,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.noRippleClickable(onArtistClick)
                        )
                        Text(" • ", color = TextMuted, fontSize = 14.sp)
                        Text(
                            text = song.album,
                            color = TextMuted,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.noRippleClickable(onAlbumClick)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, CircleShape)
                        .noRippleClickable(onToggleFavorite),
                    contentAlignment = Alignment.Center
                ) {
                    HeartFillIcon(tint = if (isFavorite) AccentMint else TextPrimary, size = 17.dp)
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, CircleShape)
                        .noRippleClickable { showAddDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    PlusIcon(tint = TextPrimary, size = 16.dp)
                }
            }

            Spacer(Modifier.height(18.dp))

            val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
            Slider(
                value = progress,
                onValueChange = { frac -> onSeek((frac * durationMs).toLong()) },
                colors = SliderDefaults.colors(
                    thumbColor = TextPrimary,
                    activeTrackColor = TextPrimary,
                    inactiveTrackColor = TextMuted.copy(alpha = 0.28f)
                ),
                modifier = Modifier.fillMaxWidth().height(20.dp)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(positionMs), color = TextMuted, fontSize = 12.sp)
                Text("-${formatTime((durationMs - positionMs).coerceAtLeast(0L))}", color = TextMuted, fontSize = 12.sp)
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, CircleShape)
                        .noRippleClickable(onPrev),
                    contentAlignment = Alignment.Center
                ) {
                    PrevFillIcon(tint = TextPrimary, size = 20.dp)
                }
                Spacer(Modifier.width(24.dp))
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                        .border(1.dp, GlassBorder, CircleShape)
                        .noRippleClickable(onPlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPlaying) PauseFillIcon(tint = TextPrimary, size = 26.dp)
                    else PlayFillIcon(tint = TextPrimary, size = 24.dp)
                }
                Spacer(Modifier.width(24.dp))
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, CircleShape)
                        .noRippleClickable(onNext),
                    contentAlignment = Alignment.Center
                ) {
                    NextFillIcon(tint = TextPrimary, size = 20.dp)
                }
            }

            Spacer(Modifier.height(26.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).noRippleClickable(onToggleShuffle),
                        contentAlignment = Alignment.Center
                    ) {
                        ShuffleIcon(tint = if (isShuffle) AccentMint else TextMuted, size = 18.dp)
                    }
                    Box(Modifier.width(1.dp).height(18.dp).background(GlassBorder))
                    Box(
                        modifier = Modifier.size(40.dp).noRippleClickable(onToggleRepeat),
                        contentAlignment = Alignment.Center
                    ) {
                        RepeatIcon(tint = if (repeatMode != Player.REPEAT_MODE_OFF) AccentMint else TextMuted, size = 18.dp)
                    }
                }

                Row(
                    modifier = Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).noRippleClickable { showLyrics = !showLyrics },
                        contentAlignment = Alignment.Center
                    ) {
                        LyricsMinimalIcon(tint = if (showLyrics) AccentMint else TextMuted, size = 18.dp)
                    }
                    Box(Modifier.width(1.dp).height(18.dp).background(GlassBorder))
                    Box(
                        modifier = Modifier.size(40.dp).noRippleClickable { showUpNext = true },
                        contentAlignment = Alignment.Center
                    ) {
                        QueueMinimalIcon(tint = if (showUpNext) AccentMint else TextMuted, size = 18.dp)
                    }
                }
            }
        }

        // Docked "Up next" with dedicated drag-to-dismiss header (never triggers song tap)
        AnimatedVisibility(
            visible = showUpNext,
            enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.76f)
                    .offset { IntOffset(0, upNextDragY.roundToInt()) }
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .background(SurfaceSolid)
                    .border(1.dp, GlassBorder, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (upNextDragY > 120f) showUpNext = false
                                    upNextDragY = 0f
                                },
                                onDragCancel = { upNextDragY = 0f },
                                onVerticalDrag = { change, delta ->
                                    change.consume()
                                    upNextDragY = (upNextDragY + delta).coerceAtLeast(0f)
                                }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(42.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(TextMuted.copy(alpha = 0.45f))
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Up next", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text("${queue.size} songs", color = TextMuted, fontSize = 13.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "Clear queue",
                                color = AccentMint,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.noRippleClickable {
                                    onClearQueue()
                                    showUpNext = false
                                }
                            )
                            Text(
                                "Close",
                                color = TextMuted,
                                fontSize = 13.sp,
                                modifier = Modifier.noRippleClickable { showUpNext = false }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(queue.size, key = { "q_${it}_${queue[it].id}" }) { idx ->
                        val qSong = queue[idx]
                        val current = qSong.id == song.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (current) AccentMint.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() }
                                ) { onQueueSongClick(idx) }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AlbumArtBox(uri = qSong.albumArtUri, size = 44.dp, radius = 10.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    qSong.title,
                                    color = if (current) AccentMint else TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${qSong.artist} • ${qSong.album}",
                                    color = TextMuted,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text("=", color = TextMuted.copy(alpha = 0.6f), fontSize = 18.sp)
                        }
                    }
                }
            }
        }
    }

   if (showMoreMenu) {
        Dialog(onDismissRequest = { showMoreMenu = false }) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = SurfaceSolid,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = song.title,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    ConceptMenuRow("Go to artist (${song.artist})", TextPrimary) { showMoreMenu = false; onArtistClick() }
                    ConceptMenuRow("Go to album (${song.album})", TextPrimary) { showMoreMenu = false; onAlbumClick() }
                    ConceptMenuRow("Add to playlist", AccentMint, FontWeight.SemiBold) { showMoreMenu = false; showAddDialog = true }
                    HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 6.dp))
                    ConceptMenuRow("Share", TextPrimary) { showMoreMenu = false; onShareSong() }
                    ConceptMenuRow("Track info", TextPrimary) { showMoreMenu = false; showTrackInfo = true }
                    ConceptMenuRow("Equalizer & Settings", TextPrimary) { showMoreMenu = false; onOpenSettings() }
                    HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 6.dp))
                    ConceptMenuRow("Delete permanently", Color(0xFFFF6B6B), FontWeight.Medium) { showMoreMenu = false; showDeleteConfirm = true }
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceElevated)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                            .noRippleClickable { showMoreMenu = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Close", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
    if (showTrackInfo) {
        TrackInfoDialog(song = song, onDismiss = { showTrackInfo = false })
    }

    if (showDeleteConfirm) {
        DeleteConfirmDialog(
            song = song,
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
                onDeleteSong()
            }
        )
    }

    if (showAddDialog) {
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { showAddDialog = false },
            onAddToExisting = {
                onAddToPlaylist(it)
                showAddDialog = false
            },
            onCreateAndAdd = {
                onCreatePlaylistAndAdd(it)
                showAddDialog = false
            }
        )
    }
}
@Composable
private fun ConceptMenuRow(
    label: String,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .noRippleClickable(onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp)
    ) {
        Text(label, color = color, fontSize = 14.sp, fontWeight = weight, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
@Composable
private fun TrackInfoDialog(song: Song, onDismiss: () -> Unit) {
    val file = song.filePath?.let { File(it) }
    val ext = file?.extension?.uppercase()?.ifBlank { "Unknown" } ?: "Unknown"
    val sizeStr = file?.takeIf { it.exists() }?.length()?.let { formatFileSize(it) } ?: "Unknown"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceSolid,
        title = { Text("Track info", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoRow("Title", song.title)
                InfoRow("Artist", song.artist)
                InfoRow("Album", song.album)
                InfoRow("Duration", formatTime(song.durationMs))
                InfoRow("Format", ext)
                InfoRow("File size", sizeStr)
                InfoRow("Path", song.filePath ?: "Unavailable")
            }
        },
        confirmButton = {
            Text("Close", color = AccentMint, modifier = Modifier.noRippleClickable(onDismiss).padding(8.dp))
        }
    )
}

@Composable
private fun DeleteConfirmDialog(song: Song, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceSolid,
        title = { Text("Delete permanently?", color = TextPrimary) },
        text = {
            Text(
                "\"${song.title}\" will be permanently removed from your device.",
                color = TextMuted,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            Text("Delete", color = Color(0xFFFF6B6B), fontWeight = FontWeight.SemiBold, modifier = Modifier.noRippleClickable(onConfirm).padding(8.dp))
        },
        dismissButton = {
            Text("Cancel", color = TextMuted, modifier = Modifier.noRippleClickable(onDismiss).padding(8.dp))
        }
    )
}

@Composable
private fun AddToPlaylistDialog(
    playlists: List<CustomPlaylist>,
    onDismiss: () -> Unit,
    onAddToExisting: (String) -> Unit,
    onCreateAndAdd: (String) -> Unit
) {
    var newPlName by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceSolid,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, GlassBorder)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Add to playlist", color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newPlName,
                        onValueChange = { newPlName = it },
                        singleLine = true,
                        placeholder = { Text("Create new playlist", color = TextMuted, fontSize = 13.sp) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceElevated,
                            unfocusedContainerColor = SurfaceElevated,
                            focusedBorderColor = AccentMint,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceElevated)
                            .border(1.dp, AccentMint.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .noRippleClickable {
                                if (newPlName.isNotBlank()) {
                                    onCreateAndAdd(newPlName)
                                    newPlName = ""
                                }
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Add", color = AccentMint, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }

                if (playlists.isNotEmpty()) {
                    HorizontalDivider(color = GlassBorder)
                    LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                        items(playlists, key = { it.id }) { pl ->
                            ConceptMenuRow(pl.name, TextPrimary, FontWeight.Medium) {
                                onAddToExisting(pl.id)
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceElevated)
                        .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                        .noRippleClickable(onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Close", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Text(value, color = TextPrimary, fontSize = 13.sp)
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
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onAccentPresetChange: (AccentPreset) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onEqToggle: (Boolean) -> Unit,
    onRescan: () -> Unit,
    onDismiss: () -> Unit
) {
    val bandCount = remember { EqualizerController.getBandCount() }
    val range = remember { EqualizerController.getBandLevelRange() }
    val presets = remember { EqualizerController.getPresets() }
    var refreshTick by remember { mutableIntStateOf(0) }
    var eqExpanded by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = BgMatte) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Settings", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = SurfaceSolid,
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Theme", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            ThemeMode.DARK to "Dark",
                            ThemeMode.AMOLED to "AMOLED",
                            ThemeMode.LIGHT to "Light"
                        ).forEach { (mode, label) ->
                            val selected = themeMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) AccentMint else SurfaceElevated)
                                    .border(1.dp, if (selected) AccentMint else GlassBorder, RoundedCornerShape(12.dp))
                                    .noRippleClickable { onThemeModeChange(mode) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    color = if (selected) OnAccent else TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Dynamic color", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Follow playing song cover", color = TextMuted, fontSize = 11.sp)
                        }
                        Switch(
                            checked = useDynamicColor,
                            onCheckedChange = onDynamicColorChange,
                            colors = SwitchDefaults.colors(checkedThumbColor = OnAccent, checkedTrackColor = AccentMint)
                        )
                    }

                    if (!useDynamicColor) {
                        Text("Accent color", color = TextMuted, fontSize = 12.sp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AccentPreset.values().forEach { preset ->
                                val selected = accentPreset == preset
                                val c = Color(preset.colorHex)
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) TextPrimary else GlassBorder,
                                            shape = CircleShape
                                        )
                                        .noRippleClickable { onAccentPresetChange(preset) }
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = SurfaceSolid,
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Crossfade", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (crossfadeSec == 0) "Off" else "${crossfadeSec}s",
                            color = AccentMint,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = crossfadeSec.toFloat(),
                        valueRange = 0f..12f,
                        steps = 11,
                        onValueChange = { onCrossfadeChange(it.toInt()) },
                        colors = SliderDefaults.colors(
                            thumbColor = AccentMint,
                            activeTrackColor = AccentMint,
                            inactiveTrackColor = SurfaceElevated
                        )
                    )
                }
            }

           Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = SurfaceSolid,
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .noRippleClickable { eqExpanded = !eqExpanded },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Equalizer", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (eqExpanded) "Tap to collapse" else "Tap to expand",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (eqExpanded) "▲" else "▼",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                            Switch(
                                checked = eqEnabled,
                                onCheckedChange = onEqToggle,
                                colors = SwitchDefaults.colors(checkedThumbColor = OnAccent, checkedTrackColor = AccentMint)
                            )
                        }
                    }

                    AnimatedVisibility(visible = eqExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (bandCount > 0) {
                                if (presets.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(presets.size, key = { "pre_$it" }) { idx ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(SurfaceElevated)
                                                    .border(1.dp, GlassBorder, RoundedCornerShape(50))
                                                    .noRippleClickable {
                                                        EqualizerController.usePreset(idx.toShort())
                                                        refreshTick++
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(presets[idx], color = TextPrimary, fontSize = 12.sp)
                                            }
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
                                                Text(if (freq >= 1000) "${freq / 1000} kHz" else "$freq Hz", color = TextMuted, fontSize = 12.sp)
                                                Text("${(level / 100).toInt()} dB", color = AccentMint, fontSize = 12.sp)
                                            }
                                            Slider(
                                                value = level,
                                                valueRange = range.first.toFloat()..range.second.toFloat(),
                                                enabled = eqEnabled,
                                                onValueChange = {
                                                    level = it
                                                    EqualizerController.setBandLevel(band, it.toInt().toShort())
                                                },
                                                colors = SliderDefaults.colors(
                                                    thumbColor = AccentMint,
                                                    activeTrackColor = AccentMint,
                                                    inactiveTrackColor = SurfaceElevated
                                                )
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text("Play any song once to initialize the device equalizer.", color = TextMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceSolid)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                    .noRippleClickable {
                        onRescan()
                        onDismiss()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Rescan local library", color = TextPrimary, fontWeight = FontWeight.Medium)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AlbumArtBox(uri: Uri?, size: Dp, radius: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(SurfaceElevated)
            .border(1.dp, GlassBorder, RoundedCornerShape(radius)),
        contentAlignment = Alignment.Center
    ) {
        if (uri != null) {
            AsyncImage(
                model = uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            PlaylistFillIcon(tint = TextMuted.copy(alpha = 0.5f), size = size * 0.35f)
        }
    }
}

/* Crisp minimalist icons */
@Composable
private fun HomeFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.08f); lineTo(w * 0.94f, h * 0.44f); lineTo(w * 0.94f, h * 0.92f)
            lineTo(w * 0.62f, h * 0.92f); lineTo(w * 0.62f, h * 0.62f); lineTo(w * 0.38f, h * 0.62f)
            lineTo(w * 0.38f, h * 0.92f); lineTo(w * 0.06f, h * 0.92f); lineTo(w * 0.06f, h * 0.44f); close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
private fun LibraryFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.1f, h * 0.14f), Size(w * 0.2f, h * 0.72f), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(w * 0.38f, h * 0.14f), Size(w * 0.2f, h * 0.72f), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(w * 0.66f, h * 0.22f), Size(w * 0.22f, h * 0.64f), CornerRadius(w * 0.06f))
    }
}

@Composable
private fun PlaylistFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.14f, h * 0.1f), Size(w * 0.72f, h * 0.12f), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(w * 0.08f, h * 0.28f), Size(w * 0.84f, h * 0.62f), CornerRadius(w * 0.14f))
        drawCircle(BgMatte, radius = w * 0.1f, center = Offset(w * 0.42f, h * 0.68f))
        drawRect(BgMatte, Offset(w * 0.48f, h * 0.42f), Size(w * 0.07f, h * 0.26f))
        drawRect(BgMatte, Offset(w * 0.48f, h * 0.42f), Size(w * 0.18f, h * 0.08f))
    }
}

@Composable
private fun SearchFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        drawCircle(tint, radius = w * 0.34f, center = Offset(w * 0.42f, w * 0.42f))
        drawCircle(BgMatte, radius = w * 0.18f, center = Offset(w * 0.42f, w * 0.42f))
        drawLine(tint, Offset(w * 0.66f, w * 0.66f), Offset(w * 0.90f, w * 0.90f), strokeWidth = w * 0.14f, cap = StrokeCap.Round)
    }
}

@Composable
private fun PlayFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val path = Path().apply { moveTo(w * 0.2f, h * 0.1f); lineTo(w * 0.9f, h * 0.5f); lineTo(w * 0.2f, h * 0.9f); close() }
        drawPath(path, color = tint)
    }
}

@Composable
private fun PauseFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.18f, h * 0.14f), Size(w * 0.24f, h * 0.72f), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(w * 0.58f, h * 0.14f), Size(w * 0.24f, h * 0.72f), CornerRadius(w * 0.06f))
    }
}

@Composable
private fun NextFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val path = Path().apply { moveTo(w * 0.12f, h * 0.18f); lineTo(w * 0.52f, h * 0.5f); lineTo(w * 0.12f, h * 0.82f); close() }
        val path2 = Path().apply { moveTo(w * 0.5f, h * 0.18f); lineTo(w * 0.9f, h * 0.5f); lineTo(w * 0.5f, h * 0.82f); close() }
        drawPath(path, color = tint)
        drawPath(path2, color = tint)
    }
}

@Composable
private fun PrevFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val path = Path().apply { moveTo(w * 0.5f, h * 0.18f); lineTo(w * 0.1f, h * 0.5f); lineTo(w * 0.5f, h * 0.82f); close() }
        val path2 = Path().apply { moveTo(w * 0.88f, h * 0.18f); lineTo(w * 0.48f, h * 0.5f); lineTo(w * 0.88f, h * 0.82f); close() }
        drawPath(path, color = tint)
        drawPath(path2, color = tint)
    }
}

@Composable
private fun ShuffleIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.11f
        drawLine(tint, Offset(w * 0.12f, h * 0.72f), Offset(w * 0.86f, h * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.12f, h * 0.28f), Offset(w * 0.86f, h * 0.72f), strokeWidth = sw, cap = StrokeCap.Round)
        drawCircle(tint, radius = sw * 0.65f, center = Offset(w * 0.88f, h * 0.28f))
        drawCircle(tint, radius = sw * 0.65f, center = Offset(w * 0.88f, h * 0.72f))
    }
}

@Composable
private fun RepeatIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.11f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.12f, h * 0.24f),
            size = Size(w * 0.76f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.18f),
            style = Stroke(width = sw)
        )
    }
}

@Composable
private fun SettingsFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.1f
        drawLine(tint, Offset(w * 0.2f, h * 0.14f), Offset(w * 0.2f, h * 0.86f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.5f, h * 0.14f), Offset(w * 0.5f, h * 0.86f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.8f, h * 0.14f), Offset(w * 0.8f, h * 0.86f), strokeWidth = sw, cap = StrokeCap.Round)
        drawCircle(tint, radius = w * 0.13f, center = Offset(w * 0.2f, h * 0.34f))
        drawCircle(tint, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.66f))
        drawCircle(tint, radius = w * 0.13f, center = Offset(w * 0.8f, h * 0.42f))
    }
}

@Composable
private fun HeartFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.88f)
            cubicTo(w * 0.1f, h * 0.62f, w * 0.06f, h * 0.22f, w * 0.3f, h * 0.18f)
            cubicTo(w * 0.42f, h * 0.16f, w * 0.48f, h * 0.28f, w * 0.5f, h * 0.34f)
            cubicTo(w * 0.52f, h * 0.28f, w * 0.58f, h * 0.16f, w * 0.7f, h * 0.18f)
            cubicTo(w * 0.94f, h * 0.22f, w * 0.9f, h * 0.62f, w * 0.5f, h * 0.88f)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
private fun PlusIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.12f
        drawLine(tint, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.5f, h * 0.82f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.5f), Offset(w * 0.82f, h * 0.5f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
private fun ChevronDownIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val path = Path().apply { moveTo(w * 0.2f, h * 0.35f); lineTo(w * 0.5f, h * 0.68f); lineTo(w * 0.8f, h * 0.35f) }
        drawPath(path, color = tint, style = Stroke(width = w * 0.13f, cap = StrokeCap.Round))
    }
}

@Composable
private fun ChevronLeftIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val path = Path().apply { moveTo(w * 0.65f, h * 0.2f); lineTo(w * 0.32f, h * 0.5f); lineTo(w * 0.65f, h * 0.8f) }
        drawPath(path, color = tint, style = Stroke(width = w * 0.13f, cap = StrokeCap.Round))
    }
}

@Composable
private fun MoreDotsIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val cx = this.size.width / 2f; val r = this.size.width * 0.1f
        drawCircle(tint, r, Offset(cx, this.size.height * 0.22f))
        drawCircle(tint, r, Offset(cx, this.size.height * 0.5f))
        drawCircle(tint, r, Offset(cx, this.size.height * 0.78f))
    }
}

@Composable
private fun LyricsMinimalIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.1f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.16f),
            size = Size(w * 0.72f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.16f),
            style = Stroke(width = sw)
        )
        drawLine(tint, Offset(w * 0.3f, h * 0.38f), Offset(w * 0.7f, h * 0.38f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.3f, h * 0.54f), Offset(w * 0.54f, h * 0.54f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
private fun QueueMinimalIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.1f
        drawLine(tint, Offset(w * 0.14f, h * 0.26f), Offset(w * 0.86f, h * 0.26f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.14f, h * 0.50f), Offset(w * 0.86f, h * 0.50f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.14f, h * 0.74f), Offset(w * 0.62f, h * 0.74f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}
