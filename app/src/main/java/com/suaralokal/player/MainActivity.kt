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
import android.media.MediaMetadataRetriever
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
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
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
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
            var themeMode by remember { mutableStateOf(LocalStore.getThemeMode(context)) }
            var useDynamicColor by remember { mutableStateOf(LocalStore.getUseDynamicColor(context)) }
            var accentPreset by remember { mutableStateOf(LocalStore.getAccentPreset(context)) }
            var artworkAccent by remember { mutableStateOf<Color?>(null) }

            applyThemePalette(themeMode, useDynamicColor, accentPreset, artworkAccent)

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
private enum class LibraryFilter { SONGS, ARTISTS, ALBUMS }
private enum class SongSortOption(val label: String) { NAME("Name"), DATE("Date"), PLAYS("Plays") }
private enum class GroupSortOption(val label: String) { NAME("Name"), COUNT("Song count") }
private enum class PlaylistSortOption(val label: String) { NAME("Name"), DATE("Date"), DURATION("Duration") }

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
    var selectedPlaylist by remember { mutableStateOf<CustomPlaylist?>(null) }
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
    var pendingDeleteSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var infoSong by remember { mutableStateOf<Song?>(null) }
    var addPlaylistSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var confirmDeleteSong by remember { mutableStateOf<Song?>(null) }
    var homeActionSong by remember { mutableStateOf<Song?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    // Smart Back navigation (never closes app prematurely)
    BackHandler(
        enabled = showNowPlaying || showSettings || selectedPlaylist != null ||
            selectedArtist != null || selectedAlbum != null || expandedShelf != null ||
            infoSong != null || addPlaylistSongs.isNotEmpty() || confirmDeleteSong != null ||
            homeActionSong != null || activeTab != AppTab.HOME
    ) {
        when {
            homeActionSong != null -> homeActionSong = null
            confirmDeleteSong != null -> confirmDeleteSong = null
            addPlaylistSongs.isNotEmpty() -> addPlaylistSongs = emptyList()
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
            delay(1800)
            statusMessage = null
        }
    }

    LaunchedEffect(currentSong?.albumArtUri, useDynamicColor) {
        if (useDynamicColor && currentSong?.albumArtUri != null) {
            onArtworkAccentChange(extractDominantColor(context, currentSong?.albumArtUri))
        } else onArtworkAccentChange(null)
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) songs = loadDeviceSongs(context)
    }

    fun removeSongsFromState(targets: List<Song>) {
        val targetIds = targets.map { it.id }.toSet()
        songs = songs.filterNot { targetIds.contains(it.id) }
        val newQueue = activeQueue.filterNot { targetIds.contains(it.id) }
        activeQueue = newQueue
        if (currentSong != null && targetIds.contains(currentSong!!.id)) {
            controller?.seekToNext()
            if (newQueue.isEmpty()) {
                controller?.clearMediaItems()
                currentSong = null
                showNowPlaying = false
            }
        }
        pendingDeleteSongs = emptyList()
    }

    val deleteSenderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (pendingDeleteSongs.isNotEmpty()) removeSongsFromState(pendingDeleteSongs)
        } else {
            pendingDeleteSongs = emptyList()
        }
    }

    fun deleteSongsPermanently(targets: List<Song>) {
        if (targets.isEmpty()) return
        pendingDeleteSongs = targets
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val pi = MediaStore.createDeleteRequest(context.contentResolver, targets.map { it.uri })
                deleteSenderLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
            }.onFailure { pendingDeleteSongs = emptyList() }
        } else {
            val deleted = targets.filter { song ->
                runCatching {
                    context.contentResolver.delete(song.uri, null, null) > 0 ||
                        (song.filePath != null && File(song.filePath).delete())
                }.getOrDefault(false)
            }
            if (deleted.isNotEmpty()) removeSongsFromState(deleted) else pendingDeleteSongs = emptyList()
        }
    }

    fun deleteSongPermanently(song: Song) = deleteSongsPermanently(listOf(song))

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

    fun shareSongs(targets: List<Song>) {
        if (targets.isEmpty()) return
        if (targets.size == 1) {
            shareSong(targets.first())
            return
        }
        runCatching {
            val uris = ArrayList(targets.map { it.uri })
            val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "audio/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share ${targets.size} tracks"))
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
                    val fadeMs = (crossfadeSec * 1000L).coerceAtMost(dur / 3L)
                    val remaining = (dur - pos).coerceAtLeast(0L)
                    val targetVol = when {
                        fadeMs > 0 && pos < fadeMs -> (pos.toFloat() / fadeMs.toFloat()).coerceIn(0.05f, 1f)
                        fadeMs > 0 && remaining < fadeMs -> (remaining.toFloat() / fadeMs.toFloat()).coerceIn(0.05f, 1f)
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
            delay(100)
        }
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
                Text("Storage access required", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text("Allow audio access to scan and play your local music offline.", color = TextMuted, fontSize = 14.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(20.dp))
                Box(
                    modifier = Modifier.height(48.dp).clip(RoundedCornerShape(50)).background(AccentMint)
                        .bounceClick { permissionLauncher.launch(requiredPermission) }.padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center
                ) { Text("Allow access", color = OnAccent, fontWeight = FontWeight.SemiBold) }
            }
        }
        return
    }

    val progressFraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomInset = (if (currentSong != null) 172.dp else 98.dp) + navBottomInset

    Box(modifier = Modifier.fillMaxSize().background(BgMatte)) {
        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                val forward = targetState.index >= initialState.index
                if (forward) {
                    (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 5 } + fadeIn(tween(200)))
                        .togetherWith(slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 6 } + fadeOut(tween(150)))
                } else {
                    (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 5 } + fadeIn(tween(200)))
                        .togetherWith(slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(150)))
                }
            },
            label = "TabTransition"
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
                    onCoverClick = { song -> homeActionSong = song },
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
                    onAddToPlaylist = { addPlaylistSongs = listOf(it) },
                    onAddMultipleToPlaylist = { addPlaylistSongs = it },
                    onShareSong = { shareSong(it) },
                    onShareMultiple = { shareSongs(it) },
                    onTrackInfo = { infoSong = it },
                    onDeleteRequest = { confirmDeleteSong = it },
                    onDeleteMultiple = { deleteSongsPermanently(it) },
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
                    onAlbumClick = { selectedAlbum = it },
                    onArtistClick = { selectedArtist = it },
                    onArtistNameClick = { openArtistByName(it) }
                )
            }
        }

        // Toast pill
        AnimatedVisibility(
            visible = statusMessage != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 14.dp)
        ) {
            statusMessage?.let { msg ->
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(SurfaceElevated)
                        .border(1.dp, AccentMint.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) { Text(msg, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
            }
        }

        // Balanced edge-to-edge mini player + bottom nav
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
                    isPlaying = isPlaying,
                    progress = progressFraction,
                    onClick = { showNowPlaying = true },
                    onPlayPause = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                    onNext = { controller?.seekToNext() }
                )
            }
            BottomNavBar(activeTab = activeTab, onSelect = { activeTab = it })
        }

        // Fullscreen Playlist Detail
        AnimatedVisibility(
            visible = selectedPlaylist != null,
            enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(150))
        ) {
            selectedPlaylist?.let { pl ->
                val isFavPl = pl.id == "__favorites__"
                val livePl = if (isFavPl) pl.copy(songIds = favoriteSongs.map { it.id }) else (playlists.find { it.id == pl.id } ?: pl)
                val plSongs = livePl.songIds.mapNotNull { id -> songs.find { it.id == id } }
                PlaylistDetailFullScreen(
                    playlist = livePl,
                    songs = plSongs,
                    allSongs = songs,
                    isFavorites = isFavPl,
                    bottomPadding = bottomInset,
                    onBack = { selectedPlaylist = null },
                    onPlayAll = { if (plSongs.isNotEmpty()) playQueue(plSongs, 0, livePl.name, shuffle = false) },
                    onShuffleAll = { if (plSongs.isNotEmpty()) playQueue(plSongs, 0, livePl.name, shuffle = true) },
                    onSongClick = { list, idx -> playQueue(list, idx, livePl.name, shuffle = false) },
                    onAddSong = { songId ->
                        if (isFavPl) favoriteIds = LocalStore.toggleFavorite(context, songId)
                        else playlists = LocalStore.addSongToPlaylist(context, livePl.id, songId)
                    },
                    onAddMultipleToPlaylist = { targets -> addPlaylistSongs = targets },
                    onRename = { newName ->
                        if (!isFavPl && newName.isNotBlank()) {
                            val updated = playlists.map { if (it.id == livePl.id) it.copy(name = newName.trim()) else it }
                            playlists = updated
                            selectedPlaylist = livePl.copy(name = newName.trim())
                        }
                    },
                    onDeletePlaylist = {
                        if (!isFavPl) {
                            playlists = playlists.filterNot { it.id == livePl.id }
                            selectedPlaylist = null
                        }
                    },
                    onPlayNext = { playNextSong(it) },
                    onAddToQueue = { addToQueueSong(it) },
                    onShareSong = { shareSong(it) },
                    onShareMultiple = { shareSongs(it) },
                    onDeleteMultiple = { deleteSongsPermanently(it) },
                    onTrackInfo = { infoSong = it }
                )
            }
        }

        // Fullscreen Artist Detail (swipe down to dismiss)
        AnimatedVisibility(
            visible = selectedArtist != null,
            enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(150))
        ) {
            selectedArtist?.let { artist ->
                ArtistDetailFullScreen(
                    artist = artist,
                    bottomPadding = bottomInset,
                    onBack = { selectedArtist = null },
                    onPlayAll = { playQueue(artist.songs, 0, artist.name, shuffle = false); selectedArtist = null },
                    onAlbumClick = { alb -> selectedArtist = null; selectedAlbum = alb },
                    onSongClick = { idx -> playQueue(artist.songs, idx, artist.name, shuffle = false); selectedArtist = null }
                )
            }
        }

        // Fullscreen Album Detail (swipe down to dismiss)
        AnimatedVisibility(
            visible = selectedAlbum != null,
            enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(150))
        ) {
            selectedAlbum?.let { album ->
                AlbumDetailFullScreen(
                    album = album,
                    bottomPadding = bottomInset,
                    onBack = { selectedAlbum = null },
                    onPlayAll = { playQueue(album.songs, 0, album.name, shuffle = false); selectedAlbum = null },
                    onSongClick = { idx -> playQueue(album.songs, idx, album.name, shuffle = false); selectedAlbum = null }
                )
            }
        }

        // Fullscreen Now Playing (swipe down to dismiss)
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
                    onAddToPlaylist = { plId -> playlists = LocalStore.addSongToPlaylist(context, plId, song.id) },
                    onCreatePlaylistAndAdd = { name -> playlists = LocalStore.createPlaylist(context, name, listOf(song.id)) },
                    onQueueSongClick = { idx -> playQueue(activeQueue, idx, currentSourceName, shuffle = isShuffle) },
                    onClearQueue = { controller?.clearMediaItems(); activeQueue = emptyList() },
                    onArtistClick = { openArtistByName(song.artist) },
                    onAlbumClick = { openAlbumByName(song.album) },
                    onShareSong = { shareSong(song) },
                    onDeleteSong = { deleteSongPermanently(song) },
                    onOpenSettings = { showSettings = true }
                )
            }
        }
    }

    homeActionSong?.let { song ->
        val isFav = favoriteIds.contains(song.id)
        SongActionSheet(
            song = song,
            isFavorite = isFav,
            onDismiss = { homeActionSong = null },
            onPlayNext = { playNextSong(song) },
            onAddToQueue = { addToQueueSong(song) },
            onAddToPlaylist = { addPlaylistSongs = listOf(song) },
            onToggleFavorite = { favoriteIds = LocalStore.toggleFavorite(context, song.id) },
            onGoToAlbum = { openAlbumByName(song.album) },
            onGoToArtist = { openArtistByName(song.artist) },
            onTrackInfo = { infoSong = song },
            onShare = { shareSong(song) },
            onDelete = { confirmDeleteSong = song }
        )
    }
    infoSong?.let { song -> TrackInfoSheet(song = song, onDismiss = { infoSong = null }) }
    confirmDeleteSong?.let { song ->
        DeleteConfirmDialog(song = song, onDismiss = { confirmDeleteSong = null }, onConfirm = {
            confirmDeleteSong = null; deleteSongPermanently(song)
        })
    }
    if (addPlaylistSongs.isNotEmpty()) {
        val targets = addPlaylistSongs
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { addPlaylistSongs = emptyList() },
            onAddToExisting = { plId ->
                var updated = playlists
                targets.forEach { s -> updated = LocalStore.addSongToPlaylist(context, plId, s.id) }
                playlists = updated
                addPlaylistSongs = emptyList()
                statusMessage = if (targets.size == 1) "Added to playlist" else "Added ${targets.size} songs"
            },
            onCreateAndAdd = { name ->
                playlists = LocalStore.createPlaylist(context, name, targets.map { it.id })
                addPlaylistSongs = emptyList()
                statusMessage = "Created \"$name\""
            }
        )
    }
    expandedShelf?.let { (title, list) ->
        FullSongListSheet(title = title, songs = list, onDismiss = { expandedShelf = null }) { idx ->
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
            onThemeModeChange = onThemeModeChange,
            onDynamicColorChange = onDynamicColorChange,
            onAccentPresetChange = onAccentPresetChange,
            onCrossfadeChange = { crossfadeSec = it; LocalStore.setCrossfadeSeconds(context, it) },
            onEqToggle = { enabled -> eqEnabled = enabled; EqualizerController.setEnabled(enabled) },
            onRescan = { songs = loadDeviceSongs(context) },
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
    onCoverClick: (Song) -> Unit,
    onArtistClick: (String) -> Unit,
    onMixClick: (MixPlaylist) -> Unit,
    onOpenFullList: (String, List<Song>) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item(key = "home_header") {
            Column(modifier = Modifier.statusBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(greetingText(), color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Text("$totalSongs songs", color = TextMuted, fontSize = 14.sp)
                    }
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(SurfaceSolid)
                            .border(1.dp, GlassBorder, CircleShape).bounceClick(onSettingsClick),
                        contentAlignment = Alignment.Center
                    ) { SettingsFillIcon(tint = AccentMint, size = 20.dp) }
                }

                Spacer(Modifier.height(18.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(50)).background(AccentMint)
                            .bounceClick(onShuffleAll),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                    ) {
                        ShuffleIcon(tint = OnAccent, size = 18.dp); Spacer(Modifier.width(8.dp))
                        Text("Shuffle", color = OnAccent, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                    Row(
                        modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(50)).background(SurfaceSolid)
                            .border(1.dp, GlassBorder, RoundedCornerShape(50)).bounceClick(onPlayNow),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                    ) {
                        PlayFillIcon(tint = TextPrimary, size = 16.dp); Spacer(Modifier.width(8.dp))
                        Text("Play now", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                }
            }
        }

        todayMix?.let { mix ->
            item(key = "home_mix") {
                Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Today's Mix", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(SurfaceSolid)
                            .border(1.dp, GlassBorder, RoundedCornerShape(18.dp)).bounceClick { onMixClick(mix) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AlbumArtBox(uri = mix.songs.firstOrNull()?.albumArtUri, size = 64.dp, radius = 14.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mix.title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(mix.subtitle, color = TextMuted, fontSize = 12.sp)
                        }
                        Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(AccentMint), contentAlignment = Alignment.Center) {
                            PlayFillIcon(tint = OnAccent, size = 16.dp)
                        }
                    }
                }
            }
        }

        if (favorites.isNotEmpty()) item(key = "home_fav") {
            SongShelfLimited("Favorites", favorites.take(5), favorites.size, { onSongClick(favorites, it, "Favorites") }, onCoverClick, onArtistClick) {
                onOpenFullList("Favorites", favorites)
            }
        }
        if (mostPlayed.isNotEmpty()) item(key = "home_most") {
            SongShelfLimited("Most played", mostPlayed.take(5), mostPlayed.size, { onSongClick(mostPlayed, it, "Most played") }, onCoverClick, onArtistClick) {
                onOpenFullList("Most played", mostPlayed)
            }
        }
        if (recentSongs.isNotEmpty()) item(key = "home_recent") {
            SongShelfLimited("Recently played", recentSongs.take(5), recentSongs.size, { onSongClick(recentSongs, it, "Recently played") }, onCoverClick, onArtistClick) {
                onOpenFullList("Recently played", recentSongs)
            }
        }
        if (recentlyAdded.isNotEmpty()) item(key = "home_added") {
            SongShelfLimited("Recently added", recentlyAdded.take(5), recentlyAdded.size, { onSongClick(recentlyAdded, it, "Recently added") }, onCoverClick, onArtistClick) {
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
    favoriteIds: Set<Long>,
    currentSongId: Long?,
    bottomPadding: Dp,
    onSongClick: (List<Song>, Int, String) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onAddMultipleToPlaylist: (List<Song>) -> Unit,
    onShareSong: (Song) -> Unit,
    onShareMultiple: (List<Song>) -> Unit,
    onTrackInfo: (Song) -> Unit,
    onDeleteRequest: (Song) -> Unit,
    onDeleteMultiple: (List<Song>) -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    onArtistClick: (ArtistGroup) -> Unit,
    onOpenArtistByName: (String) -> Unit,
    onOpenAlbumByName: (String) -> Unit
) {
    var filter by remember { mutableStateOf(LibraryFilter.SONGS) }
    var songSort by remember { mutableStateOf(SongSortOption.NAME) }
    var songAsc by remember { mutableStateOf(true) }
    var artistSort by remember { mutableStateOf(GroupSortOption.NAME) }
    var artistAsc by remember { mutableStateOf(true) }
    var albumSort by remember { mutableStateOf(GroupSortOption.NAME) }
    var albumAsc by remember { mutableStateOf(true) }
    var showSortSheet by remember { mutableStateOf(false) }
    var menuSong by remember { mutableStateOf<Song?>(null) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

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
    val inSelection = filter == LibraryFilter.SONGS && selectedIds.isNotEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            if (inSelection) {
                MultiSelectTopBar(count = selectedIds.size, onCancel = { selectedIds = emptySet() })
            } else {
                Text(
                    "Library",
                    color = TextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }

            // Unified segmented pill matching bottom navigation style
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(SurfaceSolid)
                    .border(1.dp, GlassBorder, RoundedCornerShape(23.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    LibraryFilter.SONGS to "Songs",
                    LibraryFilter.ARTISTS to "Artists",
                    LibraryFilter.ALBUMS to "Albums"
                ).forEach { (tab, label) ->
                    val active = filter == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (active) SurfaceElevated else Color.Transparent)
                            .border(1.dp, if (active) AccentMint.copy(alpha = 0.45f) else Color.Transparent, RoundedCornerShape(20.dp))
                            .bounceClick {
                                filter = tab
                                if (tab != LibraryFilter.SONGS) selectedIds = emptySet()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (active) AccentMint else TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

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
                Text(countText, color = TextMuted, fontSize = 13.sp)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, RoundedCornerShape(50))
                        .bounceClick { showSortSheet = true }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SortIcon(tint = AccentMint, size = 14.dp)
                    Text(sortText, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            AnimatedContent(targetState = filter, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) }, label = "LibTab") { activeFilter ->
                when (activeFilter) {
                    LibraryFilter.SONGS -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 20.dp, end = if (songSort == SongSortOption.NAME) 34.dp else 20.dp, bottom = bottomPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(sortedSongs.size, key = { sortedSongs[it].id }) { idx ->
                                    val song = sortedSongs[idx]
                                    val isSelected = selectedIds.contains(song.id)
                                    SwipeableSongRow(
                                        song = song,
                                        isActive = song.id == currentSongId,
                                        isSelected = isSelected,
                                        inSelectionMode = inSelection,
                                        onClick = {
                                            if (inSelection) {
                                                selectedIds = if (isSelected) selectedIds - song.id else selectedIds + song.id
                                            } else {
                                                onSongClick(sortedSongs, idx, "Library")
                                            }
                                        },
                                        onLongClick = { selectedIds = selectedIds + song.id },
                                        onSwipeRightPlayNext = { onPlayNext(song) },
                                        onSwipeLeftAddQueue = { onAddToQueue(song) },
                                        onMoreClick = { menuSong = song }
                                    )
                                }
                            }

                            if (songSort == SongSortOption.NAME && sortedSongs.isNotEmpty() && !inSelection) {
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 4.dp, bottom = bottomPadding / 2)
                                        .pointerInput(sortedSongs) {
                                            detectVerticalDragGestures { change, _ ->
                                                change.consume()
                                                val frac = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 0.999f)
                                                val ch = alphabet[(frac * alphabet.size).toInt().coerceIn(0, alphabet.lastIndex)]
                                                val target = sortedSongs.indexOfFirst { s ->
                                                    val first = s.title.firstOrNull()?.uppercaseChar() ?: '#'
                                                    if (ch == "#") !first.isLetter() else first.toString() == ch
                                                }
                                                if (target >= 0) scope.launch { listState.scrollToItem(target) }
                                            }
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    alphabet.forEach { ch ->
                                        Text(
                                            text = ch,
                                            color = TextMuted.copy(alpha = 0.8f),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.noRippleClickable {
                                                val target = sortedSongs.indexOfFirst { s ->
                                                    val first = s.title.firstOrNull()?.uppercaseChar() ?: '#'
                                                    if (ch == "#") !first.isLetter() else first.toString() == ch
                                                }
                                                if (target >= 0) scope.launch { listState.scrollToItem(target) }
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
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(sortedArtists, key = { it.name }) { art ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SurfaceSolid)
                                        .border(1.dp, GlassBorder, RoundedCornerShape(16.dp)).bounceClick { onArtistClick(art) }.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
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

                    LibraryFilter.ALBUMS -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(sortedAlbums, key = { "${it.name}_${it.artist}" }) { alb ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SurfaceSolid)
                                        .border(1.dp, GlassBorder, RoundedCornerShape(16.dp)).bounceClick { onAlbumClick(alb) }.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                }
            }
        }

        AnimatedVisibility(
            visible = inSelection,
            enter = slideInVertically(tween(220)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            val selectedSongs = remember(selectedIds, sortedSongs) {
                sortedSongs.filter { selectedIds.contains(it.id) }
            }
            val allSelected = sortedSongs.isNotEmpty() && selectedIds.size == sortedSongs.size
            MultiSelectBottomBar(
                allSelected = allSelected,
                onPlay = {
                    if (selectedSongs.isNotEmpty()) {
                        onSongClick(selectedSongs, 0, "Selected")
                        selectedIds = emptySet()
                    }
                },
                onAdd = {
                    if (selectedSongs.isNotEmpty()) {
                        onAddMultipleToPlaylist(selectedSongs)
                        selectedIds = emptySet()
                    }
                },
                onSelectAll = {
                    selectedIds = if (allSelected) emptySet() else sortedSongs.map { it.id }.toSet()
                },
                onShare = {
                    if (selectedSongs.isNotEmpty()) {
                        onShareMultiple(selectedSongs)
                        selectedIds = emptySet()
                    }
                },
                onDelete = {
                    if (selectedSongs.isNotEmpty()) {
                        onDeleteMultiple(selectedSongs)
                        selectedIds = emptySet()
                    }
                }
            )
        }
    }

    if (showSortSheet) {
        ModalBottomSheet(onDismissRequest = { showSortSheet = false }, containerColor = SurfaceSolid, tonalElevation = 0.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Sort by", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
                when (filter) {
                    LibraryFilter.SONGS -> {
                        SongSortOption.values().forEach { opt ->
                            SortOptionRow(opt.label, songSort == opt) { songSort = opt }
                        }
                        Spacer(Modifier.height(6.dp))
                        AscDescToggle(songAsc) { songAsc = it }
                    }
                    LibraryFilter.ARTISTS -> {
                        GroupSortOption.values().forEach { opt ->
                            SortOptionRow(opt.label, artistSort == opt) { artistSort = opt }
                        }
                        Spacer(Modifier.height(6.dp))
                        AscDescToggle(artistAsc) { artistAsc = it }
                    }
                    LibraryFilter.ALBUMS -> {
                        GroupSortOption.values().forEach { opt ->
                            SortOptionRow(opt.label, albumSort == opt) { albumSort = opt }
                        }
                        Spacer(Modifier.height(6.dp))
                        AscDescToggle(albumAsc) { albumAsc = it }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    menuSong?.let { song ->
        val isFav = favoriteIds.contains(song.id)
        Dialog(onDismissRequest = { menuSong = null }) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = SurfaceSolid,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(song.title, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 8.dp))
                    ConceptMenuRow("Play next", AccentMint, FontWeight.SemiBold, { PlayFillIcon(AccentMint, 15.dp) }) { menuSong = null; onPlayNext(song) }
                    ConceptMenuRow("Add to queue", TextPrimary, icon = { QueueMinimalIcon(TextMuted, 16.dp) }) { menuSong = null; onAddToQueue(song) }
                    ConceptMenuRow(if (isFav) "Remove favorite" else "Add to favorites", TextPrimary, icon = { HeartFillIcon(if (isFav) AccentMint else TextMuted, 16.dp) }) { menuSong = null; onToggleFavorite(song.id) }
                    ConceptMenuRow("Add to playlist", TextPrimary, icon = { PlusIcon(TextMuted, 16.dp) }) { menuSong = null; onAddToPlaylist(song) }
                    HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 6.dp))
                    ConceptMenuRow("Go to artist", TextPrimary, icon = { UserIcon(TextMuted, 16.dp) }) { menuSong = null; onOpenArtistByName(song.artist) }
                    ConceptMenuRow("Go to album", TextPrimary, icon = { DiscIcon(TextMuted, 16.dp) }) { menuSong = null; onOpenAlbumByName(song.album) }
                    ConceptMenuRow("Share", TextPrimary, icon = { ShareIcon(TextMuted, 16.dp) }) { menuSong = null; onShareSong(song) }
                    ConceptMenuRow("Track info", TextPrimary, icon = { InfoIcon(TextMuted, 16.dp) }) { menuSong = null; onTrackInfo(song) }
                    HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 6.dp))
                    ConceptMenuRow("Delete permanently", Color(0xFFFF6B6B), FontWeight.Medium, { TrashIcon(Color(0xFFFF6B6B), 16.dp) }) { menuSong = null; onDeleteRequest(song) }
                }
            }
        }
    }
}

@Composable
private fun MultiSelectTopBar(
    count: Int,
    onCancel: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(SurfaceSolid)
                .border(1.dp, GlassBorder, CircleShape)
                .bounceClick(onCancel),
            contentAlignment = Alignment.Center
        ) {
            Text("✕", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Text("$count selected", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MultiSelectBottomBar(
    allSelected: Boolean,
    onPlay: () -> Unit,
    onAdd: () -> Unit,
    onSelectAll: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(66.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(SurfaceElevated)
            .border(1.dp, GlassBorder, RoundedCornerShape(28.dp)),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MultiActionBtn("Play", { PlayFillIcon(TextPrimary, 17.dp) }, onPlay)
        MultiActionBtn("Add", { PlusIcon(TextPrimary, 17.dp) }, onAdd)
        MultiActionBtn(
            if (allSelected) "Clear" else "Select All",
            { DiscIcon(if (allSelected) AccentMint else TextPrimary, 17.dp) },
            onSelectAll
        )
        MultiActionBtn("Share", { ShareIcon(TextPrimary, 17.dp) }, onShare)
        MultiActionBtn("Delete", { TrashIcon(Color(0xFFFF6B6B), 17.dp) }, onDelete, Color(0xFFFF6B6B))
    }
}

@Composable
private fun MultiActionBtn(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    textColor: Color = TextPrimary
) {
    Column(
        modifier = Modifier.bounceClick(onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        icon()
        Text(label, color = textColor, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SortOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(if (selected) SurfaceElevated else Color.Transparent)
            .bounceClick(onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = if (selected) AccentMint else TextPrimary, fontSize = 15.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        Box(
            modifier = Modifier.size(18.dp).clip(CircleShape)
                .border(2.dp, if (selected) AccentMint else TextMuted.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AccentMint))
        }
    }
}

@Composable
private fun AscDescToggle(isAsc: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(22.dp))
            .background(SurfaceElevated).border(1.dp, GlassBorder, RoundedCornerShape(22.dp)).padding(4.dp)
    ) {
        Box(
            modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp))
                .background(if (isAsc) AccentMint else Color.Transparent).bounceClick { onChange(true) },
            contentAlignment = Alignment.Center
        ) { Text("↑ Ascending", color = if (isAsc) OnAccent else TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
        Box(
            modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp))
                .background(if (!isAsc) AccentMint else Color.Transparent).bounceClick { onChange(false) },
            contentAlignment = Alignment.Center
        ) { Text("↓ Descending", color = if (!isAsc) OnAccent else TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SwipeableSongRow(
    song: Song,
    isActive: Boolean,
    isSelected: Boolean = false,
    inSelectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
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
                animatedOffset > 20f -> AccentMint.copy(alpha = 0.22f)
                animatedOffset < -20f -> SurfaceElevated
                else -> Color.Transparent
            }
        )
    ) {
        if (animatedOffset > 25f) {
            Text("Play next", color = AccentMint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp))
        } else if (animatedOffset < -25f) {
            Text("Queue +", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp))
        }

        Row(
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isSelected || isActive) SurfaceElevated else SurfaceSolid)
                .border(1.dp, if (isSelected || isActive) AccentMint.copy(alpha = 0.55f) else GlassBorder, RoundedCornerShape(14.dp))
                .then(
                    if (!inSelectionMode) {
                        Modifier.pointerInput(song.id) {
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
                    } else Modifier
                )
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(modifier = Modifier.size(46.dp)) {
                AlbumArtBox(uri = song.albumArtUri, size = 46.dp, radius = 10.dp)
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✓", color = AccentMint, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(song.title, color = if (isSelected || isActive) AccentMint else TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!inSelectionMode) {
                Box(modifier = Modifier.size(34.dp).bounceClick(onMoreClick), contentAlignment = Alignment.Center) {
                    MoreDotsIcon(tint = TextMuted, size = 14.dp)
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
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceSolid)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp)).bounceClick { showCreate = true },
                contentAlignment = Alignment.Center
            ) { Text("New", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
            Box(
                modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceSolid)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp)).bounceClick(onImportClick),
                contentAlignment = Alignment.Center
            ) { Text("Import", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
            Box(
                modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceSolid)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp)).bounceClick { showExportChoice = true },
                contentAlignment = Alignment.Center
            ) { Text("Export", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
        }

        Spacer(Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "pl_favs") {
                val favArt = favorites.firstOrNull()?.albumArtUri
                Column(modifier = Modifier.bounceClick(onOpenFavorites), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                            .background(SurfaceSolid).border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (favArt != null) AsyncImage(model = favArt, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else HeartFillIcon(tint = AccentMint, size = 32.dp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Favorites", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${favorites.size} songs", color = TextMuted, fontSize = 11.sp)
                }
            }

            items(playlists, key = { it.id }) { pl ->
                val plSongs = pl.songIds.mapNotNull { id -> allSongs.find { it.id == id } }
                val firstArt = plSongs.firstOrNull()?.albumArtUri
                Column(modifier = Modifier.bounceClick { onOpenPlaylist(pl) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                            .background(SurfaceSolid).border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (firstArt != null) AsyncImage(model = firstArt, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else PlaylistFillIcon(tint = TextMuted.copy(alpha = 0.6f), size = 32.dp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(pl.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${plSongs.size} songs", color = TextMuted, fontSize = 11.sp)
                }
            }
        }
    }

    if (showExportChoice) {
        Dialog(onDismissRequest = { showExportChoice = false }) {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = SurfaceSolid, tonalElevation = 0.dp, border = BorderStroke(1.dp, GlassBorder)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Export format", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceElevated)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp)).bounceClick { showExportChoice = false; onExportM3uClick() },
                        contentAlignment = Alignment.Center
                    ) { Text("Export as M3U", color = TextPrimary, fontWeight = FontWeight.Medium) }
                    Box(
                        modifier = Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceElevated)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp)).bounceClick { showExportChoice = false; onExportJsonClick() },
                        contentAlignment = Alignment.Center
                    ) { Text("Export as JSON", color = TextPrimary, fontWeight = FontWeight.Medium) }
                }
            }
        }
    }

    if (showCreate) {
        Dialog(onDismissRequest = { showCreate = false }) {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = SurfaceSolid, tonalElevation = 0.dp, border = BorderStroke(1.dp, GlassBorder)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("New playlist", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        placeholder = { Text("Playlist name", color = TextMuted) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceElevated, unfocusedContainerColor = SurfaceElevated,
                            focusedBorderColor = AccentMint, unfocusedBorderColor = GlassBorder,
                            focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceElevated)
                                .bounceClick { showCreate = false },
                            contentAlignment = Alignment.Center
                        ) { Text("Cancel", color = TextMuted) }
                        Box(
                            modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(14.dp)).background(AccentMint)
                                .bounceClick {
                                    if (newName.isNotBlank()) { onCreatePlaylist(newName.trim()); newName = "" }
                                    showCreate = false
                                },
                            contentAlignment = Alignment.Center
                        ) { Text("Create", color = OnAccent, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun PlaylistDetailFullScreen(
    playlist: CustomPlaylist,
    songs: List<Song>,
    allSongs: List<Song>,
    isFavorites: Boolean,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onAddSong: (Long) -> Unit,
    onAddMultipleToPlaylist: (List<Song>) -> Unit,
    onRename: (String) -> Unit,
    onDeletePlaylist: () -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onShareSong: (Song) -> Unit,
    onShareMultiple: (List<Song>) -> Unit,
    onDeleteMultiple: (List<Song>) -> Unit,
    onTrackInfo: (Song) -> Unit
) {
    var sortOption by remember { mutableStateOf(PlaylistSortOption.NAME) }
    var sortAsc by remember { mutableStateOf(true) }
    var showMenu by remember { mutableStateOf(false) }
    var showAddSongs by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember(playlist.name) { mutableStateOf(playlist.name) }
    var songMenuTarget by remember { mutableStateOf<Song?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

    val sortedSongs = remember(songs, sortOption, sortAsc) {
        val base = when (sortOption) {
            PlaylistSortOption.NAME -> songs.sortedBy { it.title.lowercase() }
            PlaylistSortOption.DATE -> songs.sortedBy { it.dateAdded }
            PlaylistSortOption.DURATION -> songs.sortedBy { it.durationMs }
        }
        if (sortAsc) base else base.reversed()
    }
    val totalDurationMs = remember(songs) { songs.sumOf { it.durationMs } }
    val totalHrs = totalDurationMs / 3600000L
    val totalMins = (totalDurationMs % 3600000L) / 60000L
    val durationLabel = if (totalHrs > 0) "$totalHrs h $totalMins min" else "$totalMins min"
    val inSelection = selectedIds.isNotEmpty()

    Box(modifier = Modifier.fillMaxSize().offset { IntOffset(0, dragY.roundToInt()) }.background(BgMatte)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding)
        ) {
            item(key = "pl_header") {
                if (inSelection) {
                    Column(modifier = Modifier.statusBarsPadding()) {
                        MultiSelectTopBar(count = selectedIds.size, onCancel = { selectedIds = emptySet() })
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(SurfaceSolid)
                                    .border(1.dp, GlassBorder, CircleShape).bounceClick(onBack),
                                contentAlignment = Alignment.Center
                            ) { ChevronLeftIcon(tint = TextPrimary, size = 18.dp) }

                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(SurfaceSolid)
                                    .border(1.dp, GlassBorder, CircleShape).bounceClick { showMenu = true },
                                contentAlignment = Alignment.Center
                            ) { MoreDotsIcon(tint = TextPrimary, size = 16.dp) }
                        }

                        Spacer(Modifier.height(14.dp))
                        AlbumArtBox(uri = songs.firstOrNull()?.albumArtUri, size = 196.dp, radius = 24.dp)
                        Spacer(Modifier.height(16.dp))
                        Text(playlist.name, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(4.dp))
                        Text("${songs.size} songs • $durationLabel", color = TextMuted, fontSize = 13.sp)
                        Spacer(Modifier.height(18.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(50)).background(AccentMint)
                                    .bounceClick(onPlayAll),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                            ) {
                                PlayFillIcon(tint = OnAccent, size = 15.dp); Spacer(Modifier.width(8.dp))
                                Text("Play", color = OnAccent, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            }
                            Row(
                                modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(50)).background(SurfaceSolid)
                                    .border(1.dp, GlassBorder, RoundedCornerShape(50)).bounceClick(onShuffleAll),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                            ) {
                                ShuffleIcon(tint = TextPrimary, size = 16.dp); Spacer(Modifier.width(8.dp))
                                Text("Shuffle", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                }
            }

            items(sortedSongs.size, key = { "pld_${sortedSongs[it].id}" }) { idx ->
                val s = sortedSongs[idx]
                val isSelected = selectedIds.contains(s.id)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) SurfaceElevated else SurfaceSolid)
                        .border(1.dp, if (isSelected) AccentMint.copy(alpha = 0.55f) else GlassBorder, RoundedCornerShape(14.dp))
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (inSelection) {
                                    selectedIds = if (isSelected) selectedIds - s.id else selectedIds + s.id
                                } else onSongClick(sortedSongs, idx)
                            },
                            onLongClick = { selectedIds = selectedIds + s.id }
                        )
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.size(46.dp)) {
                        AlbumArtBox(uri = s.albumArtUri, size = 46.dp, radius = 10.dp)
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✓", color = AccentMint, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.title, color = if (isSelected) AccentMint else TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${s.artist} • ${s.album}", color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(formatTime(s.durationMs), color = TextMuted, fontSize = 12.sp)
                    if (!inSelection) {
                        Box(modifier = Modifier.size(30.dp).bounceClick { songMenuTarget = s }, contentAlignment = Alignment.Center) {
                            MoreDotsIcon(tint = TextMuted, size = 13.dp)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = inSelection,
            enter = slideInVertically(tween(220)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            val selectedSongs = remember(selectedIds, sortedSongs) {
                sortedSongs.filter { selectedIds.contains(it.id) }
            }
            val allSelected = sortedSongs.isNotEmpty() && selectedIds.size == sortedSongs.size
            MultiSelectBottomBar(
                allSelected = allSelected,
                onPlay = {
                    if (selectedSongs.isNotEmpty()) {
                        onSongClick(selectedSongs, 0)
                        selectedIds = emptySet()
                    }
                },
                onAdd = {
                    if (selectedSongs.isNotEmpty()) {
                        onAddMultipleToPlaylist(selectedSongs)
                        selectedIds = emptySet()
                    }
                },
                onSelectAll = {
                    selectedIds = if (allSelected) emptySet() else sortedSongs.map { it.id }.toSet()
                },
                onShare = {
                    if (selectedSongs.isNotEmpty()) {
                        onShareMultiple(selectedSongs)
                        selectedIds = emptySet()
                    }
                },
                onDelete = {
                    if (selectedSongs.isNotEmpty()) {
                        onDeleteMultiple(selectedSongs)
                        selectedIds = emptySet()
                    }
                }
            )
        }
    }

    if (showMenu) {
        Dialog(onDismissRequest = { showMenu = false }) {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = SurfaceSolid, tonalElevation = 0.dp, border = BorderStroke(1.dp, GlassBorder)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(playlist.name, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                    ConceptMenuRow("Add songs to playlist", AccentMint, FontWeight.SemiBold, { PlusIcon(AccentMint, 16.dp) }) { showMenu = false; showAddSongs = true }
                    ConceptMenuRow("Sort songs", TextPrimary, icon = { SortIcon(TextMuted, 16.dp) }) { showMenu = false; showSortSheet = true }
                    if (!isFavorites) {
                        ConceptMenuRow("Rename playlist", TextPrimary, icon = { EditIcon(TextMuted, 16.dp) }) { showMenu = false; showRename = true }
                        HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 6.dp))
                        ConceptMenuRow("Delete playlist", Color(0xFFFF6B6B), FontWeight.Medium, { TrashIcon(Color(0xFFFF6B6B), 16.dp) }) { showMenu = false; onDeletePlaylist() }
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        ModalBottomSheet(onDismissRequest = { showSortSheet = false }, containerColor = SurfaceSolid, tonalElevation = 0.dp) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sort playlist", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                PlaylistSortOption.values().forEach { opt -> SortOptionRow(opt.label, sortOption == opt) { sortOption = opt } }
                Spacer(Modifier.height(6.dp))
                AscDescToggle(sortAsc) { sortAsc = it }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (showAddSongs) {
        ModalBottomSheet(onDismissRequest = { showAddSongs = false }, containerColor = SurfaceSolid, tonalElevation = 0.dp) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
                Text("Add songs", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp), contentPadding = PaddingValues(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val candidates = allSongs.filterNot { playlist.songIds.contains(it.id) }
                    items(candidates, key = { "add_${it.id}" }) { s ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SurfaceElevated)
                                .bounceClick { onAddSong(s.id) }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AlbumArtBox(uri = s.albumArtUri, size = 40.dp, radius = 8.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.title, color = TextPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(s.artist, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            PlusIcon(tint = AccentMint, size = 16.dp)
                        }
                    }
                }
            }
        }
    }

    if (showRename) {
        Dialog(onDismissRequest = { showRename = false }) {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = SurfaceSolid, tonalElevation = 0.dp, border = BorderStroke(1.dp, GlassBorder)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Rename playlist", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = renameText, onValueChange = { renameText = it }, singleLine = true,
                        shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceElevated, unfocusedContainerColor = SurfaceElevated,
                            focusedBorderColor = AccentMint, unfocusedBorderColor = GlassBorder,
                            focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                        )
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceElevated).bounceClick { showRename = false }, contentAlignment = Alignment.Center) {
                            Text("Cancel", color = TextMuted)
                        }
                        Box(modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(14.dp)).background(AccentMint).bounceClick { onRename(renameText); showRename = false }, contentAlignment = Alignment.Center) {
                            Text("Save", color = OnAccent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    songMenuTarget?.let { s ->
        Dialog(onDismissRequest = { songMenuTarget = null }) {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = SurfaceSolid, tonalElevation = 0.dp, border = BorderStroke(1.dp, GlassBorder)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(s.title, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 8.dp))
                    ConceptMenuRow("Play next", AccentMint, FontWeight.SemiBold, { PlayFillIcon(AccentMint, 15.dp) }) { songMenuTarget = null; onPlayNext(s) }
                    ConceptMenuRow("Add to queue", TextPrimary, icon = { QueueMinimalIcon(TextMuted, 16.dp) }) { songMenuTarget = null; onAddToQueue(s) }
                    ConceptMenuRow("Share", TextPrimary, icon = { ShareIcon(TextMuted, 16.dp) }) { songMenuTarget = null; onShareSong(s) }
                    ConceptMenuRow("Track info", TextPrimary, icon = { InfoIcon(TextMuted, 16.dp) }) { songMenuTarget = null; onTrackInfo(s) }
                }
            }
        }
    }
}

@Composable
private fun ArtistDetailFullScreen(
    artist: ArtistGroup,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    onSongClick: (Int) -> Unit
) {
    var dragY by remember { mutableFloatStateOf(0f) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().offset { IntOffset(0, dragY.roundToInt()) }.background(BgMatte),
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
                        .background(Color.Black.copy(alpha = 0.5f)).border(1.dp, GlassBorder, CircleShape).bounceClick(onBack),
                    contentAlignment = Alignment.Center
                ) { ChevronLeftIcon(tint = Color.White, size = 18.dp) }
                Row(
                    modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(artist.name, color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${artist.albums.size} albums • ${artist.songs.size} songs", color = TextMuted, fontSize = 13.sp)
                    }
                    Box(modifier = Modifier.size(50.dp).clip(CircleShape).background(AccentMint).bounceClick(onPlayAll), contentAlignment = Alignment.Center) {
                        PlayFillIcon(tint = OnAccent, size = 18.dp)
                    }
                }
            }
        }
        if (artist.albums.isNotEmpty()) {
            item(key = "artist_albums") {
                Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Albums", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(artist.albums, key = { it.name }) { alb ->
                            Column(modifier = Modifier.width(124.dp).bounceClick { onAlbumClick(alb) }) {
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
        item(key = "art_songs_hdr") {
            Text("Songs", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp))
        }
        items(artist.songs.size, key = { "as_${artist.songs[it].id}" }) { idx ->
            val s = artist.songs[idx]
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp).clip(RoundedCornerShape(14.dp))
                    .background(SurfaceSolid).border(1.dp, GlassBorder, RoundedCornerShape(14.dp)).bounceClick { onSongClick(idx) }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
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
private fun AlbumDetailFullScreen(
    album: AlbumGroup,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onSongClick: (Int) -> Unit
) {
    var dragY by remember { mutableFloatStateOf(0f) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().offset { IntOffset(0, dragY.roundToInt()) }.background(BgMatte),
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
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(SurfaceSolid)
                            .border(1.dp, GlassBorder, CircleShape).bounceClick(onBack),
                        contentAlignment = Alignment.Center
                    ) { ChevronLeftIcon(tint = TextPrimary, size = 18.dp) }
                }
                Spacer(Modifier.height(10.dp))
                AlbumArtBox(uri = album.artUri, size = 190.dp, radius = 22.dp)
                Spacer(Modifier.height(14.dp))
                Text(album.name, color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text("${album.artist} • ${album.songs.size} songs", color = TextMuted, fontSize = 13.sp)
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(50)).background(AccentMint).bounceClick(onPlayAll),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                ) {
                    PlayFillIcon(tint = OnAccent, size = 15.dp); Spacer(Modifier.width(8.dp))
                    Text("Play album", color = OnAccent, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        items(album.songs.size, key = { "albs_${album.songs[it].id}" }) { idx ->
            val s = album.songs[idx]
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp).clip(RoundedCornerShape(14.dp))
                    .background(SurfaceSolid).border(1.dp, GlassBorder, RoundedCornerShape(14.dp)).bounceClick { onSongClick(idx) }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("${idx + 1}", color = TextMuted, fontSize = 13.sp, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.artist, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    onCoverClick: (Song) -> Unit,
    onArtistClick: (String) -> Unit,
    onViewAll: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(songs.size, key = { "${title}_${songs[it].id}" }) { idx ->
                val song = songs[idx]
                Column(modifier = Modifier.width(126.dp)) {
                    Box(modifier = Modifier.bounceClick { onCoverClick(song) }) {
                        AlbumArtBox(uri = song.albumArtUri, size = 126.dp, radius = 14.dp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(song.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.noRippleClickable { onSongClick(idx) })
                    Text(song.artist, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.noRippleClickable { onArtistClick(song.artist) })
                }
            }
            if (totalCount > 5) {
                item(key = "${title}_all") {
                    Column(
                        modifier = Modifier.width(108.dp).height(126.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceSolid)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp)).bounceClick(onViewAll),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                    ) {
                        NextFillIcon(tint = AccentMint, size = 24.dp); Spacer(Modifier.height(8.dp))
                        Text("See all $totalCount", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullSongListSheet(title: String, songs: List<Song>, onDismiss: () -> Unit, onSongClick: (Int) -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = BgMatte, tonalElevation = 0.dp) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
            Text("$title (${songs.size})", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
            LazyColumn(modifier = Modifier.heightIn(max = 520.dp), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(songs.size, key = { "sh_${songs[it].id}" }) { idx ->
                    val s = songs[idx]
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(SurfaceSolid)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp)).bounceClick { onSongClick(idx) }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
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

    val matchedArtists = remember(trimmed, artists) { if (trimmed.isEmpty()) emptyList() else artists.filter { it.name.contains(trimmed, true) } }
    val matchedAlbums = remember(trimmed, albums) { if (trimmed.isEmpty()) emptyList() else albums.filter { it.name.contains(trimmed, true) || it.artist.contains(trimmed, true) } }
    val matchedSongs = remember(trimmed, songs) {
        if (trimmed.isEmpty()) emptyList() else songs.filter { it.title.contains(trimmed, true) || it.artist.contains(trimmed, true) || it.album.contains(trimmed, true) }
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Text("Search", color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
        OutlinedTextField(
            value = query, onValueChange = onQueryChange, singleLine = true,
            placeholder = { Text("Type song, artist, or album...", color = TextMuted) },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceSolid, unfocusedContainerColor = SurfaceSolid,
                focusedBorderColor = AccentMint, unfocusedBorderColor = GlassBorder,
                focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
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
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (matchedArtists.isNotEmpty()) item(key = "sa") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Artists", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(matchedArtists, key = { "sa_${it.name}" }) { art ->
                                Column(modifier = Modifier.width(86.dp).bounceClick { onArtistClick(art) }, horizontalAlignment = Alignment.CenterHorizontally) {
                                    AlbumArtBox(uri = art.artUri, size = 76.dp, radius = 38.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(art.name, color = TextPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                if (matchedAlbums.isNotEmpty()) item(key = "sal") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Albums", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(matchedAlbums, key = { "sal_${it.name}_${it.artist}" }) { alb ->
                                Column(modifier = Modifier.width(104.dp).bounceClick { onAlbumClick(alb) }) {
                                    AlbumArtBox(uri = alb.artUri, size = 104.dp, radius = 12.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(alb.name, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(alb.artist, color = TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                if (matchedSongs.isNotEmpty()) {
                    item(key = "ss_hdr") { Text("Songs (${matchedSongs.size})", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp)) }
                    items(visibleSongs.size, key = { "ss_${visibleSongs[it].id}" }) { idx ->
                        val song = visibleSongs[idx]
                        val active = song.id == currentSongId
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(RoundedCornerShape(14.dp))
                                .background(if (active) SurfaceElevated else SurfaceSolid)
                                .border(1.dp, if (active) AccentMint.copy(alpha = 0.55f) else GlassBorder, RoundedCornerShape(14.dp))
                                .bounceClick { onSongClick(matchedSongs, idx) }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AlbumArtBox(uri = song.albumArtUri, size = 46.dp, radius = 10.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(song.title, color = if (active) AccentMint else TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(song.artist, color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.noRippleClickable { onArtistNameClick(song.artist) })
                            }
                            Text(formatTime(song.durationMs), color = TextMuted, fontSize = 12.sp)
                        }
                    }
                    if (!showAllSongs && matchedSongs.size > 8) {
                        item(key = "ss_more") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(42.dp).clip(RoundedCornerShape(14.dp))
                                    .background(SurfaceSolid).border(1.dp, GlassBorder, RoundedCornerShape(14.dp)).bounceClick { showAllSongs = true },
                                contentAlignment = Alignment.Center
                            ) { Text("Show more (${matchedSongs.size - 8})", color = AccentMint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(song: Song, isPlaying: Boolean, progress: Float, onClick: () -> Unit, onPlayPause: () -> Unit, onNext: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(32.dp)).background(SurfaceSolid)
            .border(1.dp, GlassBorder, RoundedCornerShape(32.dp)).bounceClick(onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 2.5.dp.toPx()
                drawArc(TextMuted.copy(alpha = 0.25f), 0f, 360f, false, style = Stroke(width = stroke))
                drawArc(AccentMint, -90f, progress.coerceIn(0f, 1f) * 360f, false, style = Stroke(width = stroke, cap = StrokeCap.Round))
            }
            Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(SurfaceElevated), contentAlignment = Alignment.Center) {
                if (song.albumArtUri != null) AsyncImage(model = song.albumArtUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else PlaylistFillIcon(tint = TextMuted.copy(alpha = 0.5f), size = 16.dp)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(song.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(SurfaceElevated).border(1.dp, GlassBorder, CircleShape).bounceClick(onPlayPause), contentAlignment = Alignment.Center) {
            if (isPlaying) PauseFillIcon(TextPrimary, 16.dp) else PlayFillIcon(TextPrimary, 15.dp)
        }
        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(SurfaceElevated).border(1.dp, GlassBorder, CircleShape).bounceClick(onNext), contentAlignment = Alignment.Center) {
            NextFillIcon(TextPrimary, 16.dp)
        }
    }
}

@Composable
private fun BottomNavBar(activeTab: AppTab, onSelect: (AppTab) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(62.dp).clip(RoundedCornerShape(31.dp)).background(SurfaceSolid)
            .border(1.dp, GlassBorder, RoundedCornerShape(31.dp)).padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically
    ) {
        NavIconItem(activeTab == AppTab.HOME, { onSelect(AppTab.HOME) }) { HomeFillIcon(it, 22.dp) }
        NavIconItem(activeTab == AppTab.LIBRARY, { onSelect(AppTab.LIBRARY) }) { LibraryFillIcon(it, 22.dp) }
        NavIconItem(activeTab == AppTab.PLAYLISTS, { onSelect(AppTab.PLAYLISTS) }) { PlaylistFillIcon(it, 22.dp) }
        NavIconItem(activeTab == AppTab.SEARCH, { onSelect(AppTab.SEARCH) }) { SearchFillIcon(it, 22.dp) }
    }
}

@Composable
private fun NavIconItem(active: Boolean, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    Column(
        modifier = Modifier.width(64.dp).fillMaxHeight().bounceClick(onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        icon(if (active) AccentMint else TextMuted)
        Spacer(Modifier.height(5.dp))
        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(if (active) AccentMint else Color.Transparent))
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

    Box(modifier = Modifier.fillMaxSize().offset { IntOffset(0, npDragY.roundToInt()) }.background(BgMatte)) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { if (npDragY > 140f) onDismiss(); npDragY = 0f },
                        onDragCancel = { npDragY = 0f },
                        onVerticalDrag = { _, delta -> npDragY = (npDragY + delta).coerceAtLeast(0f) }
                    )
                },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(SurfaceSolid).border(1.dp, GlassBorder, CircleShape).bounceClick(onDismiss), contentAlignment = Alignment.Center) {
                    ChevronDownIcon(TextPrimary, 18.dp)
                }
                Text(sourceName, color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(SurfaceSolid).border(1.dp, GlassBorder, CircleShape).bounceClick { showMoreMenu = true }, contentAlignment = Alignment.Center) {
                    MoreDotsIcon(TextPrimary, 16.dp)
                }
            }

            Spacer(Modifier.weight(1f))

            AnimatedContent(targetState = showLyrics, transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) }, label = "ArtLyrics") { lyricsMode ->
                if (!lyricsMode) {
                    Box(
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(22.dp)).background(SurfaceSolid).border(1.dp, GlassBorder, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (song.albumArtUri != null) AsyncImage(model = song.albumArtUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else PlaylistFillIcon(TextMuted.copy(alpha = 0.5f), 90.dp)
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(22.dp)).background(SurfaceSolid).border(1.dp, GlassBorder, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (lyrics.isEmpty()) {
                            Text("No lyrics found for this song.", color = TextMuted, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
                        } else {
                            // 3-line large typography lyrics inside existing card style
                            val centerIdx = if (synced) activeLyricIndex.coerceIn(0, lyrics.lastIndex) else 0
                            val prevLine = lyrics.getOrNull(centerIdx - 1)
                            val currLine = lyrics.getOrNull(centerIdx)
                            val nextLine = lyrics.getOrNull(centerIdx + 1)

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 22.dp, vertical = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterVertically),
                                horizontalAlignment = Alignment.Start
                            ) {
                                if (prevLine != null) {
                                    Text(
                                        text = prevLine.text,
                                        color = TextMuted.copy(alpha = 0.45f),
                                        fontSize = 20.sp,
                                        lineHeight = 26.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .alpha(0.65f)
                                            .noRippleClickable { if (synced && prevLine.timeMs >= 0L) onSeek(prevLine.timeMs) }
                                    )
                                }
                                if (currLine != null) {
                                    Text(
                                        text = currLine.text,
                                        color = AccentMint,
                                        fontSize = 26.sp,
                                        lineHeight = 32.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .noRippleClickable { if (synced && currLine.timeMs >= 0L) onSeek(currLine.timeMs) }
                                    )
                                }
                                if (nextLine != null) {
                                    Text(
                                        text = nextLine.text,
                                        color = TextMuted.copy(alpha = 0.45f),
                                        fontSize = 20.sp,
                                        lineHeight = 26.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .alpha(0.65f)
                                            .noRippleClickable { if (synced && nextLine.timeMs >= 0L) onSeek(nextLine.timeMs) }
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
                    Text(song.title, color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(song.artist, color = TextMuted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.noRippleClickable(onArtistClick))
                        Text(" • ", color = TextMuted, fontSize = 14.sp)
                        Text(song.album, color = TextMuted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.noRippleClickable(onAlbumClick))
                    }
                }
                Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(SurfaceSolid).border(1.dp, GlassBorder, CircleShape).bounceClick(onToggleFavorite), contentAlignment = Alignment.Center) {
                    HeartFillIcon(if (isFavorite) AccentMint else TextPrimary, 17.dp)
                }
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(SurfaceSolid).border(1.dp, GlassBorder, CircleShape).bounceClick { showAddDialog = true }, contentAlignment = Alignment.Center) {
                    PlusIcon(TextPrimary, 16.dp)
                }
            }

            Spacer(Modifier.height(18.dp))
            val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
            Slider(
                value = progress, onValueChange = { onSeek((it * durationMs).toLong()) },
                colors = SliderDefaults.colors(thumbColor = TextPrimary, activeTrackColor = TextPrimary, inactiveTrackColor = TextMuted.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth().height(20.dp)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(positionMs), color = TextMuted, fontSize = 12.sp)
                Text("-${formatTime((durationMs - positionMs).coerceAtLeast(0L))}", color = TextMuted, fontSize = 12.sp)
            }

            Spacer(Modifier.height(20.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Box(modifier = Modifier.size(54.dp).clip(CircleShape).background(SurfaceSolid).border(1.dp, GlassBorder, CircleShape).bounceClick(onPrev), contentAlignment = Alignment.Center) { PrevFillIcon(TextPrimary, 20.dp) }
                Spacer(Modifier.width(24.dp))
                Box(modifier = Modifier.size(72.dp).clip(CircleShape).background(SurfaceElevated).border(1.dp, GlassBorder, CircleShape).bounceClick(onPlayPause), contentAlignment = Alignment.Center) {
                    if (isPlaying) PauseFillIcon(TextPrimary, 26.dp) else PlayFillIcon(TextPrimary, 24.dp)
                }
                Spacer(Modifier.width(24.dp))
                Box(modifier = Modifier.size(54.dp).clip(CircleShape).background(SurfaceSolid).border(1.dp, GlassBorder, CircleShape).bounceClick(onNext), contentAlignment = Alignment.Center) { NextFillIcon(TextPrimary, 20.dp) }
            }

            Spacer(Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(SurfaceSolid).border(1.dp, GlassBorder, RoundedCornerShape(22.dp)).padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(40.dp).bounceClick(onToggleShuffle), contentAlignment = Alignment.Center) { ShuffleIcon(if (isShuffle) AccentMint else TextMuted, 18.dp) }
                    Box(Modifier.width(1.dp).height(18.dp).background(GlassBorder))
                    Box(modifier = Modifier.size(40.dp).bounceClick(onToggleRepeat), contentAlignment = Alignment.Center) { RepeatIcon(if (repeatMode != Player.REPEAT_MODE_OFF) AccentMint else TextMuted, 18.dp) }
                }
                Row(
                    modifier = Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(SurfaceSolid).border(1.dp, GlassBorder, RoundedCornerShape(22.dp)).padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(40.dp).bounceClick { showLyrics = !showLyrics }, contentAlignment = Alignment.Center) { LyricsMinimalIcon(if (showLyrics) AccentMint else TextMuted, 18.dp) }
                    Box(Modifier.width(1.dp).height(18.dp).background(GlassBorder))
                    Box(modifier = Modifier.size(40.dp).bounceClick { showUpNext = true }, contentAlignment = Alignment.Center) { QueueMinimalIcon(if (showUpNext) AccentMint else TextMuted, 18.dp) }
                }
            }
        }

        AnimatedVisibility(
            visible = showUpNext,
            enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.76f).offset { IntOffset(0, upNextDragY.roundToInt()) }
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(SurfaceSolid)
                    .border(1.dp, GlassBorder, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .navigationBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { if (upNextDragY > 120f) showUpNext = false; upNextDragY = 0f },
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
                            Text("${queue.size} songs", color = TextMuted, fontSize = 13.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Clear", color = AccentMint, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.noRippleClickable { onClearQueue(); showUpNext = false })
                            Text("Close", color = TextMuted, fontSize = 13.sp, modifier = Modifier.noRippleClickable { showUpNext = false })
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(queue.size, key = { "q_${it}_${queue[it].id}" }) { idx ->
                        val qSong = queue[idx]
                        val current = qSong.id == song.id
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(if (current) AccentMint.copy(alpha = 0.14f) else Color.Transparent)
                                .bounceClick { onQueueSongClick(idx) }.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AlbumArtBox(uri = qSong.albumArtUri, size = 44.dp, radius = 10.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(qSong.title, color = if (current) AccentMint else TextPrimary, fontSize = 15.sp, fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${qSong.artist} • ${qSong.album}", color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMoreMenu) {
        Dialog(onDismissRequest = { showMoreMenu = false }) {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = SurfaceSolid, tonalElevation = 0.dp, border = BorderStroke(1.dp, GlassBorder)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(song.title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 8.dp))
                    ConceptMenuRow("Go to artist (${song.artist})", TextPrimary, icon = { UserIcon(TextMuted, 16.dp) }) { showMoreMenu = false; onArtistClick() }
                    ConceptMenuRow("Go to album (${song.album})", TextPrimary, icon = { DiscIcon(TextMuted, 16.dp) }) { showMoreMenu = false; onAlbumClick() }
                    ConceptMenuRow("Add to playlist", AccentMint, FontWeight.SemiBold, { PlusIcon(AccentMint, 16.dp) }) { showMoreMenu = false; showAddDialog = true }
                    HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 6.dp))
                    ConceptMenuRow("Share", TextPrimary, icon = { ShareIcon(TextMuted, 16.dp) }) { showMoreMenu = false; onShareSong() }
                    ConceptMenuRow("Track info", TextPrimary, icon = { InfoIcon(TextMuted, 16.dp) }) { showMoreMenu = false; showTrackInfo = true }
                    ConceptMenuRow("Equalizer & Settings", TextPrimary, icon = { SettingsFillIcon(TextMuted, 16.dp) }) { showMoreMenu = false; onOpenSettings() }
                    HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 6.dp))
                    ConceptMenuRow("Delete permanently", Color(0xFFFF6B6B), FontWeight.Medium, { TrashIcon(Color(0xFFFF6B6B), 16.dp) }) { showMoreMenu = false; showDeleteConfirm = true }
                }
            }
        }
    }

    if (showTrackInfo) TrackInfoSheet(song, { showTrackInfo = false })
    if (showDeleteConfirm) DeleteConfirmDialog(song, { showDeleteConfirm = false }, { showDeleteConfirm = false; onDeleteSong() })
    if (showAddDialog) AddToPlaylistDialog(playlists, { showAddDialog = false }, { onAddToPlaylist(it); showAddDialog = false }, { onCreatePlaylistAndAdd(it); showAddDialog = false })
}

@Composable
private fun ConceptMenuRow(
    label: String,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).bounceClick(onClick).padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        icon?.invoke()
        Text(label, color = color, fontSize = 14.sp, fontWeight = weight, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private data class AudioTechInfo(
    val bitrate: String = "Unknown",
    val format: String = "Unknown",
    val sampleRate: String = "Unknown",
    val size: String = "Unknown"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackInfoSheet(song: Song, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val techInfo by produceState(initialValue = AudioTechInfo(), key1 = song.id) {
        value = withContext(Dispatchers.IO) {
            val file = song.filePath?.let { File(it) }
            val ext = file?.extension?.uppercase()?.ifBlank { "AUDIO" } ?: "AUDIO"
            val sizeStr = file?.takeIf { it.exists() }?.length()?.let { formatFileSize(it) } ?: "Unknown"
            var bitrateStr = "Unknown"
            var mimeStr = ""
            var sampleRateStr = "Unknown"

            val retriever = MediaMetadataRetriever()
            runCatching {
                retriever.setDataSource(context, song.uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                    ?.toLongOrNull()?.let { bitrateStr = "${it / 1000} kbps" }
                mimeStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE).orEmpty()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                        ?.toDoubleOrNull()?.let { hz ->
                            sampleRateStr = if (hz % 1000.0 == 0.0) "${(hz / 1000).toInt()} kHz"
                            else String.format("%.1f kHz", hz / 1000.0)
                        }
                }
            }
            runCatching { retriever.release() }

            val formatLabel = if (mimeStr.isNotBlank()) "$ext · $mimeStr" else ext
            AudioTechInfo(bitrateStr, formatLabel, sampleRateStr, sizeStr)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = SurfaceSolid, tonalElevation = 0.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Track info", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(BgMatte)
                    .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfoRow("Title", song.title)
                InfoRow("Artist", song.artist)
                InfoRow("Album", song.album)
                InfoRow("Duration", formatTime(song.durationMs))
                InfoRow("Bitrate", techInfo.bitrate)
                InfoRow("Format", techInfo.format)
                InfoRow("Sample rate", techInfo.sampleRate)
                InfoRow("Size", techInfo.size)
                InfoRow("File path", song.filePath ?: "Unavailable")
            }
            Spacer(Modifier.height(6.dp))
        }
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
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = SurfaceSolid, tonalElevation = 0.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AlbumArtBox(uri = song.albumArtUri, size = 52.dp, radius = 12.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(song.title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${song.artist} · ${song.album}", color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                QuickCircleAction("Play next", { PlayFillIcon(AccentMint, 17.dp) }) { onDismiss(); onPlayNext() }
                QuickCircleAction("Add to queue", { QueueMinimalIcon(TextPrimary, 17.dp) }) { onDismiss(); onAddToQueue() }
                QuickCircleAction("Add to playlist", { PlusIcon(TextPrimary, 17.dp) }) { onDismiss(); onAddToPlaylist() }
                QuickCircleAction(
                    if (isFavorite) "Favorited" else "Favorite",
                    { HeartFillIcon(if (isFavorite) AccentMint else TextPrimary, 17.dp) }
                ) { onToggleFavorite() }
            }

            HorizontalDivider(color = GlassBorder)

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ConceptMenuRow("Go to album", TextPrimary, icon = { DiscIcon(AccentMint, 18.dp) }) { onDismiss(); onGoToAlbum() }
                ConceptMenuRow("Go to artist", TextPrimary, icon = { UserIcon(AccentMint, 18.dp) }) { onDismiss(); onGoToArtist() }
                ConceptMenuRow("Track info", TextPrimary, icon = { InfoIcon(AccentMint, 18.dp) }) { onDismiss(); onTrackInfo() }
                ConceptMenuRow("Share file", TextPrimary, icon = { ShareIcon(AccentMint, 18.dp) }) { onDismiss(); onShare() }
                ConceptMenuRow("Delete from device", Color(0xFFFF6B6B), FontWeight.Medium, { TrashIcon(Color(0xFFFF6B6B), 18.dp) }) { onDismiss(); onDelete() }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun QuickCircleAction(label: String, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(74.dp).bounceClick(onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier.size(48.dp).clip(CircleShape).background(SurfaceElevated).border(1.dp, GlassBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) { icon() }
        Text(label, color = TextPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun DeleteConfirmDialog(song: Song, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = SurfaceSolid, tonalElevation = 0.dp, border = BorderStroke(1.dp, GlassBorder)) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Delete permanently?", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("\"${song.title}\" will be permanently removed from your device.", color = TextMuted, fontSize = 14.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceElevated).bounceClick(onDismiss), contentAlignment = Alignment.Center) { Text("Cancel", color = TextMuted) }
                    Box(modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFF6B6B)).bounceClick(onConfirm), contentAlignment = Alignment.Center) { Text("Delete", color = Color.White, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun AddToPlaylistDialog(playlists: List<CustomPlaylist>, onDismiss: () -> Unit, onAddToExisting: (String) -> Unit, onCreateAndAdd: (String) -> Unit) {
    var newPlName by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = SurfaceSolid, tonalElevation = 0.dp, border = BorderStroke(1.dp, GlassBorder)) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Add to playlist", color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPlName, onValueChange = { newPlName = it }, singleLine = true,
                        placeholder = { Text("Create new playlist", color = TextMuted, fontSize = 13.sp) },
                        shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceElevated, unfocusedContainerColor = SurfaceElevated,
                            focusedBorderColor = AccentMint, unfocusedBorderColor = GlassBorder,
                            focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                        )
                    )
                    Box(
                        modifier = Modifier.height(52.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceElevated)
                            .border(1.dp, AccentMint.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .bounceClick { if (newPlName.isNotBlank()) { onCreateAndAdd(newPlName); newPlName = "" } }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) { Text("Add", color = AccentMint, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
                }
                if (playlists.isNotEmpty()) {
                    HorizontalDivider(color = GlassBorder)
                    LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                        items(playlists, key = { it.id }) { pl ->
                            ConceptMenuRow(pl.name, TextPrimary, FontWeight.Medium, { PlaylistFillIcon(TextMuted, 16.dp) }) { onAddToExisting(pl.id) }
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceElevated).bounceClick(onDismiss), contentAlignment = Alignment.Center) {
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

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = BgMatte, tonalElevation = 0.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Settings", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = SurfaceSolid, border = BorderStroke(1.dp, GlassBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Theme", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(ThemeMode.DARK to "Dark", ThemeMode.AMOLED to "AMOLED", ThemeMode.LIGHT to "Light").forEach { (mode, label) ->
                            val selected = themeMode == mode
                            Box(
                                modifier = Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) AccentMint else SurfaceElevated)
                                    .border(1.dp, if (selected) AccentMint else GlassBorder, RoundedCornerShape(12.dp))
                                    .bounceClick { onThemeModeChange(mode) },
                                contentAlignment = Alignment.Center
                            ) { Text(label, color = if (selected) OnAccent else TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Dynamic color", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Follow playing song cover", color = TextMuted, fontSize = 11.sp)
                        }
                        Switch(checked = useDynamicColor, onCheckedChange = onDynamicColorChange, colors = SwitchDefaults.colors(checkedThumbColor = OnAccent, checkedTrackColor = AccentMint))
                    }
                    if (!useDynamicColor) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            AccentPreset.values().forEach { preset ->
                                val selected = accentPreset == preset
                                Box(
                                    modifier = Modifier.size(38.dp).clip(CircleShape).background(Color(preset.colorHex))
                                        .border(if (selected) 2.5.dp else 1.dp, if (selected) TextPrimary else GlassBorder, CircleShape)
                                        .bounceClick { onAccentPresetChange(preset) }
                                )
                            }
                        }
                    }
                }
            }

            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = SurfaceSolid, border = BorderStroke(1.dp, GlassBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Crossfade", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (crossfadeSec == 0) "Off" else "${crossfadeSec}s", color = AccentMint, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Slider(
                        value = crossfadeSec.toFloat(), valueRange = 0f..12f, steps = 11,
                        onValueChange = { onCrossfadeChange(it.toInt()) },
                        colors = SliderDefaults.colors(thumbColor = AccentMint, activeTrackColor = AccentMint, inactiveTrackColor = SurfaceElevated)
                    )
                }
            }

            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = SurfaceSolid, border = BorderStroke(1.dp, GlassBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().noRippleClickable { eqExpanded = !eqExpanded },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Equalizer", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(if (eqEnabled) "Active" else "Bypassed (original audio)", color = TextMuted, fontSize = 12.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(if (eqExpanded) "▲" else "▼", color = TextMuted, fontSize = 12.sp)
                            Switch(checked = eqEnabled, onCheckedChange = onEqToggle, colors = SwitchDefaults.colors(checkedThumbColor = OnAccent, checkedTrackColor = AccentMint))
                        }
                    }
                    AnimatedVisibility(visible = eqExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (bandCount > 0) {
                                if (presets.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(presets.size, key = { "pre_$it" }) { idx ->
                                            Box(
                                                modifier = Modifier.clip(RoundedCornerShape(50)).background(SurfaceElevated).border(1.dp, GlassBorder, RoundedCornerShape(50))
                                                    .bounceClick { EqualizerController.usePreset(idx.toShort()); refreshTick++ }.padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) { Text(presets[idx], color = TextPrimary, fontSize = 12.sp) }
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
                                                value = level, valueRange = range.first.toFloat()..range.second.toFloat(), enabled = eqEnabled,
                                                onValueChange = { level = it; EqualizerController.setBandLevel(band, it.toInt().toShort()) },
                                                colors = SliderDefaults.colors(thumbColor = AccentMint, activeTrackColor = AccentMint, inactiveTrackColor = SurfaceElevated)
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
                modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceSolid)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp)).bounceClick { onRescan(); onDismiss() },
                contentAlignment = Alignment.Center
            ) { Text("Rescan local library", color = TextPrimary, fontWeight = FontWeight.Medium) }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AlbumArtBox(uri: Uri?, size: Dp, radius: Dp) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(radius)).background(SurfaceElevated).border(1.dp, GlassBorder, RoundedCornerShape(radius)),
        contentAlignment = Alignment.Center
    ) {
        if (uri != null) AsyncImage(model = uri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else PlaylistFillIcon(TextMuted.copy(alpha = 0.5f), size * 0.35f)
    }
}

/* Minimalist Canvas Icons */
@Composable private fun HomeFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.08f); lineTo(w * 0.94f, h * 0.44f); lineTo(w * 0.94f, h * 0.92f)
            lineTo(w * 0.62f, h * 0.92f); lineTo(w * 0.62f, h * 0.62f); lineTo(w * 0.38f, h * 0.62f)
            lineTo(w * 0.38f, h * 0.92f); lineTo(w * 0.06f, h * 0.92f); lineTo(w * 0.06f, h * 0.44f); close()
        }; drawPath(path, tint)
    }
}
@Composable private fun LibraryFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.1f, h * 0.14f), Size(w * 0.2f, h * 0.72f), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(w * 0.38f, h * 0.14f), Size(w * 0.2f, h * 0.72f), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(w * 0.66f, h * 0.22f), Size(w * 0.22f, h * 0.64f), CornerRadius(w * 0.06f))
    }
}
@Composable private fun PlaylistFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.14f, h * 0.1f), Size(w * 0.72f, h * 0.12f), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(w * 0.08f, h * 0.28f), Size(w * 0.84f, h * 0.62f), CornerRadius(w * 0.14f))
        drawCircle(BgMatte, w * 0.1f, Offset(w * 0.42f, h * 0.68f))
        drawRect(BgMatte, Offset(w * 0.48f, h * 0.42f), Size(w * 0.07f, h * 0.26f))
        drawRect(BgMatte, Offset(w * 0.48f, h * 0.42f), Size(w * 0.18f, h * 0.08f))
    }
}
@Composable private fun SearchFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        drawCircle(tint, w * 0.34f, Offset(w * 0.42f, w * 0.42f))
        drawCircle(BgMatte, w * 0.18f, Offset(w * 0.42f, w * 0.42f))
        drawLine(tint, Offset(w * 0.66f, w * 0.66f), Offset(w * 0.9f, w * 0.9f), w * 0.14f, StrokeCap.Round)
    }
}
@Composable private fun PlayFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawPath(Path().apply { moveTo(w * 0.2f, h * 0.1f); lineTo(w * 0.9f, h * 0.5f); lineTo(w * 0.2f, h * 0.9f); close() }, tint)
    }
}
@Composable private fun PauseFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.18f, h * 0.14f), Size(w * 0.24f, h * 0.72f), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(w * 0.58f, h * 0.14f), Size(w * 0.24f, h * 0.72f), CornerRadius(w * 0.06f))
    }
}
@Composable private fun NextFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawPath(Path().apply { moveTo(w * 0.12f, h * 0.18f); lineTo(w * 0.52f, h * 0.5f); lineTo(w * 0.12f, h * 0.82f); close() }, tint)
        drawPath(Path().apply { moveTo(w * 0.5f, h * 0.18f); lineTo(w * 0.9f, h * 0.5f); lineTo(w * 0.5f, h * 0.82f); close() }, tint)
    }
}
@Composable private fun PrevFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawPath(Path().apply { moveTo(w * 0.5f, h * 0.18f); lineTo(w * 0.1f, h * 0.5f); lineTo(w * 0.5f, h * 0.82f); close() }, tint)
        drawPath(Path().apply { moveTo(w * 0.88f, h * 0.18f); lineTo(w * 0.48f, h * 0.5f); lineTo(w * 0.88f, h * 0.82f); close() }, tint)
    }
}
@Composable private fun ShuffleIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.11f
        drawLine(tint, Offset(w * 0.12f, h * 0.72f), Offset(w * 0.86f, h * 0.28f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.12f, h * 0.28f), Offset(w * 0.86f, h * 0.72f), sw, StrokeCap.Round)
        drawCircle(tint, sw * 0.65f, Offset(w * 0.88f, h * 0.28f))
        drawCircle(tint, sw * 0.65f, Offset(w * 0.88f, h * 0.72f))
    }
}
@Composable private fun RepeatIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.12f, h * 0.24f), Size(w * 0.76f, h * 0.52f), CornerRadius(w * 0.18f), style = Stroke(w * 0.11f))
    }
}
@Composable private fun SettingsFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.1f
        drawLine(tint, Offset(w * 0.2f, h * 0.14f), Offset(w * 0.2f, h * 0.86f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.5f, h * 0.14f), Offset(w * 0.5f, h * 0.86f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.8f, h * 0.14f), Offset(w * 0.8f, h * 0.86f), sw, StrokeCap.Round)
        drawCircle(tint, w * 0.13f, Offset(w * 0.2f, h * 0.34f))
        drawCircle(tint, w * 0.13f, Offset(w * 0.5f, h * 0.66f))
        drawCircle(tint, w * 0.13f, Offset(w * 0.8f, h * 0.42f))
    }
}
@Composable private fun HeartFillIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawPath(Path().apply {
            moveTo(w * 0.5f, h * 0.88f)
            cubicTo(w * 0.1f, h * 0.62f, w * 0.06f, h * 0.22f, w * 0.3f, h * 0.18f)
            cubicTo(w * 0.42f, h * 0.16f, w * 0.48f, h * 0.28f, w * 0.5f, h * 0.34f)
            cubicTo(w * 0.52f, h * 0.28f, w * 0.58f, h * 0.16f, w * 0.7f, h * 0.18f)
            cubicTo(w * 0.94f, h * 0.22f, w * 0.9f, h * 0.62f, w * 0.5f, h * 0.88f); close()
        }, tint)
    }
}
@Composable private fun PlusIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.12f
        drawLine(tint, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.5f, h * 0.82f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.5f), Offset(w * 0.82f, h * 0.5f), sw, StrokeCap.Round)
    }
}
@Composable private fun ChevronDownIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawPath(Path().apply { moveTo(w * 0.2f, h * 0.35f); lineTo(w * 0.5f, h * 0.68f); lineTo(w * 0.8f, h * 0.35f) }, tint, style = Stroke(w * 0.13f, cap = StrokeCap.Round))
    }
}
@Composable private fun ChevronLeftIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawPath(Path().apply { moveTo(w * 0.65f, h * 0.2f); lineTo(w * 0.32f, h * 0.5f); lineTo(w * 0.65f, h * 0.8f) }, tint, style = Stroke(w * 0.13f, cap = StrokeCap.Round))
    }
}
@Composable private fun MoreDotsIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val cx = this.size.width / 2f; val r = this.size.width * 0.1f
        drawCircle(tint, r, Offset(cx, this.size.height * 0.22f))
        drawCircle(tint, r, Offset(cx, this.size.height * 0.5f))
        drawCircle(tint, r, Offset(cx, this.size.height * 0.78f))
    }
}
@Composable private fun LyricsMinimalIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.11f
        drawLine(tint, Offset(w * 0.18f, h * 0.34f), Offset(w * 0.82f, h * 0.34f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.64f), Offset(w * 0.58f, h * 0.64f), sw, StrokeCap.Round)
    }
}
@Composable private fun QueueMinimalIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.1f
        drawLine(tint, Offset(w * 0.14f, h * 0.26f), Offset(w * 0.86f, h * 0.26f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.14f, h * 0.50f), Offset(w * 0.86f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.14f, h * 0.74f), Offset(w * 0.62f, h * 0.74f), sw, StrokeCap.Round)
    }
}
@Composable private fun SortIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.12f
        drawLine(tint, Offset(w * 0.14f, h * 0.26f), Offset(w * 0.86f, h * 0.26f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.26f, h * 0.50f), Offset(w * 0.74f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.38f, h * 0.74f), Offset(w * 0.62f, h * 0.74f), sw, StrokeCap.Round)
    }
}
@Composable private fun UserIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawCircle(tint, w * 0.2f, Offset(w * 0.5f, h * 0.32f))
        drawArc(tint, 180f, 180f, true, Offset(w * 0.16f, h * 0.56f), Size(w * 0.68f, h * 0.56f))
    }
}
@Composable private fun DiscIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        drawCircle(tint, w * 0.4f, style = Stroke(w * 0.11f))
        drawCircle(tint, w * 0.12f)
    }
}
@Composable private fun ShareIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.1f
        drawLine(tint, Offset(w * 0.25f, h * 0.5f), Offset(w * 0.75f, h * 0.22f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.25f, h * 0.5f), Offset(w * 0.75f, h * 0.78f), sw, StrokeCap.Round)
        drawCircle(tint, w * 0.12f, Offset(w * 0.25f, h * 0.5f))
        drawCircle(tint, w * 0.12f, Offset(w * 0.75f, h * 0.22f))
        drawCircle(tint, w * 0.12f, Offset(w * 0.75f, h * 0.78f))
    }
}
@Composable private fun InfoIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawCircle(tint, w * 0.42f, style = Stroke(w * 0.1f))
        drawCircle(tint, w * 0.07f, Offset(w * 0.5f, h * 0.3f))
        drawLine(tint, Offset(w * 0.5f, h * 0.46f), Offset(w * 0.5f, h * 0.74f), w * 0.11f, StrokeCap.Round)
    }
}
@Composable private fun TrashIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.1f
        drawLine(tint, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.82f, h * 0.26f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.38f, h * 0.16f), Offset(w * 0.62f, h * 0.16f), sw, StrokeCap.Round)
        drawRoundRect(tint, Offset(w * 0.26f, h * 0.3f), Size(w * 0.48f, h * 0.56f), CornerRadius(w * 0.08f), style = Stroke(sw))
    }
}
@Composable private fun EditIcon(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawLine(tint, Offset(w * 0.22f, h * 0.78f), Offset(w * 0.76f, h * 0.24f), w * 0.14f, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.84f), Offset(w * 0.34f, h * 0.8f), w * 0.1f, StrokeCap.Round)
    }
}
