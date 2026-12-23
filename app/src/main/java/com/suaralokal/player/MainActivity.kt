package com.suaralokal.player

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.compose.AsyncImage
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.sin

private val BgMatte = Color(0xFF0E1012)
private val SurfaceSolid = Color(0xFF171A1F)
private val SurfaceElevated = Color(0xFF20242B)
private val AccentMint = Color(0xFF82D1B2)
private val GlassBorder = Color.White.copy(alpha = 0.14f)
private val TextPrimary = Color(0xFFF2F4F3)
private val TextMuted = Color(0xFF8E969A)

private val SuaraColorScheme = darkColorScheme(
    primary = AccentMint,
    onPrimary = Color(0xFF0B1410),
    background = BgMatte,
    onBackground = TextPrimary,
    surface = SurfaceSolid,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextMuted
)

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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableHighRefreshRate()
        setContent {
            MaterialTheme(
                colorScheme = SuaraColorScheme,
                typography = SystemTypography
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = BgMatte) {
                    MusicAppRoot()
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

private enum class AppTab { HOME, PLAYLISTS, SEARCH }

@Composable
private fun MusicAppRoot() {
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
    var playlists by remember { mutableStateOf(LocalStore.getPlaylists(context)) }

    var activeTab by remember { mutableStateOf(AppTab.HOME) }
    var showSettings by remember { mutableStateOf(false) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var expandedShelf by remember { mutableStateOf<Pair<String, List<Song>>?>(null) }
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
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var sleepTimerMinutes by remember { mutableIntStateOf(0) }
    var eqEnabled by remember { mutableStateOf(EqualizerController.isEnabled) }

    LaunchedEffect(hasPermission) {
        if (hasPermission) songs = loadDeviceSongs(context)
    }

    LaunchedEffect(sleepTimerMinutes) {
        if (sleepTimerMinutes > 0) {
            delay(sleepTimerMinutes * 60_000L)
            controller?.pause()
            sleepTimerMinutes = 0
        }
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
                        }
                    }
                })
            }
        }, MoreExecutors.directExecutor())
        onDispose { runCatching { controller?.release() } }
    }

    LaunchedEffect(controller, isPlaying, currentSong) {
        while (true) {
            controller?.let { ctrl ->
                positionMs = ctrl.currentPosition.coerceAtLeast(0L)
                durationMs = ctrl.duration.takeIf { it > 0L } ?: (currentSong?.durationMs ?: 0L)
                isPlaying = ctrl.isPlaying
                if (currentSong == null && ctrl.currentMediaItem != null) {
                    val id = ctrl.currentMediaItem?.mediaId?.toLongOrNull()
                    currentSong = songs.find { it.id == id }
                }
            }
            delay(250)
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
        ctrl.setPlaybackSpeed(playbackSpeed)
        isShuffle = shuffle
        ctrl.prepare()
        ctrl.play()
        val chosen = queue[startIndex.coerceIn(0, queue.lastIndex)]
        currentSong = chosen
        recentIds = LocalStore.addRecentlyPlayed(context, chosen.id)
    }

    val recent100 = remember(recentIds, songs) {
        recentIds.mapNotNull { id -> songs.find { it.id == id } }.take(100)
    }
    val added100 = remember(songs) {
        songs.sortedByDescending { it.dateAdded }.take(100)
    }
    val todayMixes = remember(songs) { buildTodayMixes(songs) }
    val favoriteSongs = remember(favoriteIds, songs) {
        songs.filter { favoriteIds.contains(it.id) }
    }

    // M3U / JSON Import & Export launchers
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
                Button(
                    onClick = { permissionLauncher.launch(requiredPermission) },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentMint, contentColor = Color(0xFF0B1410))
                ) {
                    Text("Allow access", fontWeight = FontWeight.SemiBold)
                }
            }
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize().background(BgMatte)) {
        val bottomInset = if (currentSong != null) 176.dp else 104.dp

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
            label = "TabTransition"
        ) { tab ->
            when (tab) {
                AppTab.HOME -> HomeScreen(
                    totalSongs = songs.size,
                    recentSongs = recent100.ifEmpty { songs.take(100) },
                    recentlyAdded = added100,
                    todayMixes = todayMixes,
                    favorites = favoriteSongs,
                    bottomPadding = bottomInset,
                    onSettingsClick = { showSettings = true },
                    onShuffleAll = { playQueue(songs, 0, "All Songs", shuffle = true) },
                    onPlayNow = { playQueue(songs, 0, "All Songs", shuffle = false) },
                    onSongClick = { list, idx, src -> playQueue(list, idx, src, shuffle = false) },
                    onMixClick = { mix -> playQueue(mix.songs, 0, mix.title, shuffle = false) },
                    onOpenFullList = { title, fullList -> expandedShelf = Pair(title, fullList) }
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
                    currentSongId = currentSong?.id,
                    bottomPadding = bottomInset,
                    onSongClick = { list, idx -> playQueue(list, idx, "Search", shuffle = false) }
                )
            }
        }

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

    if (showNowPlaying && currentSong != null) {
        val song = currentSong!!
        val lyrics = remember(song.filePath) { loadLyricsForSong(song.filePath) }
        NowPlayingSheet(
            song = song,
            sourceName = currentSourceName,
            queue = activeQueue,
            playlists = playlists,
            isPlaying = isPlaying,
            isShuffle = isShuffle,
            repeatMode = repeatMode,
            playbackSpeed = playbackSpeed,
            sleepTimerMinutes = sleepTimerMinutes,
            positionMs = positionMs,
            durationMs = durationMs,
            lyrics = lyrics,
            onDismiss = { showNowPlaying = false },
            onSeek = { controller?.seekTo(it) },
            onPlayPause = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
            onPrev = { controller?.seekToPrevious() },
            onNext = { controller?.seekToNext() },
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
            onCycleSpeed = {
                val next = when (playbackSpeed) {
                    1f -> 1.25f
                    1.25f -> 1.5f
                    1.5f -> 0.75f
                    else -> 1f
                }
                playbackSpeed = next
                controller?.setPlaybackSpeed(next)
            },
            onCycleSleepTimer = {
                sleepTimerMinutes = when (sleepTimerMinutes) {
                    0 -> 15
                    15 -> 30
                    30 -> 60
                    else -> 0
                }
            },
            onAddToPlaylist = { plId -> playlists = LocalStore.addSongToPlaylist(context, plId, song.id) },
            onQueueSongClick = { idx -> playQueue(activeQueue, idx, currentSourceName, shuffle = isShuffle) },
            onOpenSettings = { showSettings = true }
        )
    }

    if (showSettings) {
        SettingsEqualizerSheet(
            eqEnabled = eqEnabled,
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
    recentlyAdded: List<Song>,
    todayMixes: List<MixPlaylist>,
    favorites: List<Song>,
    bottomPadding: Dp,
    onSettingsClick: () -> Unit,
    onShuffleAll: () -> Unit,
    onPlayNow: () -> Unit,
    onSongClick: (List<Song>, Int, String) -> Unit,
    onMixClick: (MixPlaylist) -> Unit,
    onOpenFullList: (String, List<Song>) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 28.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        item {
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
                            .clickable(onClick = onSettingsClick),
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
                            .clickable(onClick = onShuffleAll),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        ShuffleIcon(tint = Color(0xFF0B1410), size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Shuffle", color = Color(0xFF0B1410), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(SurfaceSolid)
                            .border(1.dp, GlassBorder, RoundedCornerShape(50))
                            .clickable(onClick = onPlayNow),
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

        if (recentSongs.isNotEmpty()) {
            item {
                SongShelfLimited(
                    title = "Recently played",
                    songs = recentSongs.take(5),
                    totalCount = recentSongs.size,
                    onSongClick = { idx -> onSongClick(recentSongs, idx, "Recently played") },
                    onViewAll = { onOpenFullList("Recently played", recentSongs) }
                )
            }
        }

        if (recentlyAdded.isNotEmpty()) {
            item {
                SongShelfLimited(
                    title = "Recently added",
                    songs = recentlyAdded.take(5),
                    totalCount = recentlyAdded.size,
                    onSongClick = { idx -> onSongClick(recentlyAdded, idx, "Recently added") },
                    onViewAll = { onOpenFullList("Recently added", recentlyAdded) }
                )
            }
        }

        if (todayMixes.isNotEmpty()) {
            item {
                MixShelf(
                    title = "Today's mix",
                    mixes = todayMixes,
                    onMixClick = onMixClick
                )
            }
        }

        if (favorites.isNotEmpty()) {
            item {
                SongShelfLimited(
                    title = "Favorites",
                    songs = favorites.take(5),
                    totalCount = favorites.size,
                    onSongClick = { idx -> onSongClick(favorites, idx, "Favorites") },
                    onViewAll = { onOpenFullList("Favorites", favorites) }
                )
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
            items(songs.indices.toList()) { idx ->
                val song = songs[idx]
                Column(
                    modifier = Modifier
                        .width(126.dp)
                        .clickable { onSongClick(idx) }
                ) {
                    AlbumArtBox(uri = song.albumArtUri, size = 126.dp, radius = 14.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = song.title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = song.artist,
                        color = TextMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (totalCount > 5 || totalCount > 0) {
                item {
                    Column(
                        modifier = Modifier
                            .width(108.dp)
                            .height(126.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceSolid)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                            .clickable(onClick = onViewAll),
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

@Composable
private fun MixShelf(
    title: String,
    mixes: List<MixPlaylist>,
    onMixClick: (MixPlaylist) -> Unit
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
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(mixes, key = { it.id }) { mix ->
                Column(
                    modifier = Modifier
                        .width(136.dp)
                        .clickable { onMixClick(mix) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(136.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceSolid)
                            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                    ) {
                        val cover = mix.songs.firstOrNull()?.albumArtUri
                        if (cover != null) {
                            AsyncImage(
                                model = cover,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.42f))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AccentMint)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("MIX", color = Color(0xFF0B1410), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(mix.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(mix.subtitle, color = TextMuted, fontSize = 12.sp, maxLines = 1)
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
                items(songs.indices.toList()) { idx ->
                    val s = songs[idx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSongClick(idx) }
                            .padding(vertical = 6.dp),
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
    var newName by remember { mutableStateOf("") }
    var selectedPlaylist by remember { mutableStateOf<CustomPlaylist?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Playlists", color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = { showCreate = true }) {
                    Text("+ New", color = AccentMint, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f).height(40.dp).clickable(onClick = onImportClick),
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceSolid,
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Import", color = AccentMint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f).height(40.dp).clickable(onClick = onExportM3uClick),
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceSolid,
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Export M3U", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f).height(40.dp).clickable(onClick = onExportJsonClick),
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceSolid,
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Export JSON", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { if (favorites.isNotEmpty()) onPlayList(favorites, 0, "Favorites") },
                shape = RoundedCornerShape(16.dp),
                color = SurfaceSolid,
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(AccentMint.copy(alpha = 0.16f)),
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
        }

        items(playlists, key = { it.id }) { pl ->
            val plSongs = pl.songIds.mapNotNull { id -> allSongs.find { it.id == id } }
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { selectedPlaylist = pl },
                shape = RoundedCornerShape(16.dp),
                color = SurfaceSolid,
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(SurfaceElevated),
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
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        onCreatePlaylist(newName)
                        newName = ""
                    }
                    showCreate = false
                }) { Text("Create", color = AccentMint) }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Cancel", color = TextMuted) }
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
                        items(plSongs.indices.toList()) { idx ->
                            val s = plSongs[idx]
                            Text(
                                text = "▶  ${s.title} • ${s.artist}",
                                color = AccentMint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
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
                                .clickable { onAddSong(updated.id, s.id) }
                                .padding(vertical = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedPlaylist = null }) { Text("Done", color = AccentMint) }
            }
        )
    }
}

@Composable
private fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    songs: List<Song>,
    currentSongId: Long?,
    bottomPadding: Dp,
    onSongClick: (List<Song>, Int) -> Unit
) {
    val trimmed = query.trim()
    val filtered = remember(trimmed, songs) {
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
                Text("Start typing to search your library", color = TextMuted, fontSize = 14.sp)
            }
        } else if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding), contentAlignment = Alignment.Center) {
                Text("No results for \"$trimmed\"", color = TextMuted, fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered.indices.toList()) { idx ->
                    val song = filtered[idx]
                    val active = song.id == currentSongId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) SurfaceElevated else Color.Transparent)
                            .clickable { onSongClick(filtered, idx) }
                            .padding(8.dp),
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
                            Text(song.artist, color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(formatTime(song.durationMs), color = TextMuted, fontSize = 12.sp)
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
    onClick: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceSolid,
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AlbumArtBox(uri = song.albumArtUri, size = 44.dp, radius = 10.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(song.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${song.artist} (${song.album})", color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onPlayPause), contentAlignment = Alignment.Center) {
                if (isPlaying) PauseFillIcon(tint = TextPrimary, size = 20.dp)
                else PlayFillIcon(tint = TextPrimary, size = 18.dp)
            }
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onNext), contentAlignment = Alignment.Center) {
                NextFillIcon(tint = TextPrimary, size = 20.dp)
            }
        }
    }
}

@Composable
private fun BottomNavBar(
    activeTab: AppTab,
    onSelect: (AppTab) -> Unit
) {
    // Proportional centered floating pill
    Surface(
        modifier = Modifier
            .width(232.dp)
            .height(62.dp),
        shape = RoundedCornerShape(31.dp),
        color = SurfaceSolid,
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavIconItem(active = activeTab == AppTab.HOME, onClick = { onSelect(AppTab.HOME) }) { tint ->
                HomeFillIcon(tint = tint, size = 23.dp)
            }
            NavIconItem(active = activeTab == AppTab.PLAYLISTS, onClick = { onSelect(AppTab.PLAYLISTS) }) { tint ->
                PlaylistFillIcon(tint = tint, size = 23.dp)
            }
            NavIconItem(active = activeTab == AppTab.SEARCH, onClick = { onSelect(AppTab.SEARCH) }) { tint ->
                SearchFillIcon(tint = tint, size = 23.dp)
            }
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
        targetValue = if (active) 1.1f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "NavScale"
    )
    Column(
        modifier = Modifier
            .width(62.dp)
            .fillMaxHeight()
            .scale(scale)
            .clickable(onClick = onClick),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NowPlayingSheet(
    song: Song,
    sourceName: String,
    queue: List<Song>,
    playlists: List<CustomPlaylist>,
    isPlaying: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    playbackSpeed: Float,
    sleepTimerMinutes: Int,
    positionMs: Long,
    durationMs: Long,
    lyrics: List<LyricLine>,
    onDismiss: () -> Unit,
    onSeek: (Long) -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onAddToPlaylist: (String) -> Unit,
    onQueueSongClick: (Int) -> Unit,
    onOpenSettings: () -> Unit
) {
    var showLyrics by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BgMatte,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar matching screenshot
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    ChevronDownIcon(tint = TextPrimary, size = 18.dp)
                }

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, RoundedCornerShape(50))
                        .padding(horizontal = 18.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("PLAYING FROM", color = TextMuted, fontSize = 9.sp, letterSpacing = 1.sp)
                    Text(sourceName, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, CircleShape)
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    MoreDotsIcon(tint = TextPrimary, size = 18.dp)
                }
            }

            Spacer(Modifier.height(22.dp))

            AnimatedContent(
                targetState = showLyrics,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                label = "ArtLyrics"
            ) { lyricsMode ->
                if (!lyricsMode) {
                    Box(
                        modifier = Modifier
                            .size(270.dp)
                            .clip(CircleShape)
                            .background(SurfaceSolid)
                            .border(1.dp, GlassBorder, CircleShape),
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
                            PlaylistFillIcon(tint = TextMuted.copy(alpha = 0.5f), size = 80.dp)
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(270.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceSolid,
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        if (lyrics.isEmpty()) {
                            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    "No lyrics found inside this audio file or matching .lrc file.",
                                    color = TextMuted,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(lyrics.indices.toList()) { idx ->
                                    val active = synced && idx == activeLyricIndex
                                    Text(
                                        text = lyrics[idx].text,
                                        color = if (active || !synced) AccentMint.takeIf { active } ?: TextPrimary else TextMuted,
                                        fontSize = if (active) 17.sp else 14.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = song.title,
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = TextMuted, fontWeight = FontWeight.Normal)) { append("artist  ") }
                    withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.SemiBold)) { append(song.artist) }
                },
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = TextMuted, fontWeight = FontWeight.Normal)) { append("album  ") }
                    withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.SemiBold)) { append(song.album) }
                },
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(22.dp))

            // Waveform Seekbar
            val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
            WaveformSeekBar(
                seed = song.id,
                progress = progress,
                onSeekFraction = { frac -> onSeek((frac * durationMs).toLong()) }
            )
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(positionMs), color = TextMuted, fontSize = 12.sp)
                Text("-${formatTime((durationMs - positionMs).coerceAtLeast(0L))}", color = TextMuted, fontSize = 12.sp)
            }

            Spacer(Modifier.height(16.dp))

            // Main Transport Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(SurfaceSolid)
                            .border(1.dp, if (isShuffle) AccentMint else GlassBorder, CircleShape)
                            .clickable(onClick = onToggleShuffle),
                        contentAlignment = Alignment.Center
                    ) {
                        ShuffleIcon(tint = if (isShuffle) AccentMint else TextPrimary, size = 19.dp)
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.size(4.dp).clip(CircleShape).background(if (isShuffle) AccentMint else Color.Transparent))
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, CircleShape)
                        .clickable(onClick = onPrev),
                    contentAlignment = Alignment.Center
                ) {
                    PrevFillIcon(tint = TextPrimary, size = 22.dp)
                }

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                        .border(1.5.dp, AccentMint.copy(alpha = 0.7f), CircleShape)
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPlaying) PauseFillIcon(tint = TextPrimary, size = 26.dp)
                    else PlayFillIcon(tint = TextPrimary, size = 24.dp)
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(SurfaceSolid)
                        .border(1.dp, GlassBorder, CircleShape)
                        .clickable(onClick = onNext),
                    contentAlignment = Alignment.Center
                ) {
                    NextFillIcon(tint = TextPrimary, size = 22.dp)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(SurfaceSolid)
                            .border(1.dp, if (repeatMode != Player.REPEAT_MODE_OFF) AccentMint else GlassBorder, CircleShape)
                            .clickable(onClick = onToggleRepeat),
                        contentAlignment = Alignment.Center
                    ) {
                        RepeatIcon(tint = if (repeatMode != Player.REPEAT_MODE_OFF) AccentMint else TextPrimary, size = 19.dp)
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (repeatMode != Player.REPEAT_MODE_OFF) AccentMint else Color.Transparent)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Bottom Action Bar Pill (Queue, Sleep, Lyrics, Add to Playlist, Speed)
            Surface(
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(27.dp),
                color = SurfaceSolid,
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(40.dp).clip(CircleShape).clickable { showQueue = true }, contentAlignment = Alignment.Center) {
                        QueueFillIcon(tint = TextPrimary, size = 20.dp)
                    }
                    Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onCycleSleepTimer), contentAlignment = Alignment.Center) {
                        if (sleepTimerMinutes > 0) {
                            Text("${sleepTimerMinutes}m", color = AccentMint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        } else {
                            MoonIcon(tint = TextPrimary, size = 19.dp)
                        }
                    }
                    Box(Modifier.size(40.dp).clip(CircleShape).clickable { showLyrics = !showLyrics }, contentAlignment = Alignment.Center) {
                        LyricsFillIcon(tint = if (showLyrics) AccentMint else TextPrimary, size = 20.dp)
                    }
                    Box(Modifier.size(40.dp).clip(CircleShape).clickable { showAddMenu = true }, contentAlignment = Alignment.Center) {
                        AddToPlaylistIcon(tint = TextPrimary, size = 20.dp)
                    }
                    Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onCycleSpeed), contentAlignment = Alignment.Center) {
                        val label = if (playbackSpeed % 1f == 0f) "${playbackSpeed.toInt()}×" else "${playbackSpeed}×"
                        Text(label, color = if (playbackSpeed != 1f) AccentMint else TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }

    if (showQueue) {
        AlertDialog(
            onDismissRequest = { showQueue = false },
            containerColor = SurfaceSolid,
            title = { Text("Up Next (${queue.size})", color = TextPrimary) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(queue.indices.toList()) { idx ->
                        val s = queue[idx]
                        Text(
                            text = "${idx + 1}. ${s.title} — ${s.artist}",
                            color = if (s.id == song.id) AccentMint else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onQueueSongClick(idx)
                                    showQueue = false
                                }
                                .padding(vertical = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQueue = false }) { Text("Close", color = AccentMint) }
            }
        )
    }

    if (showAddMenu) {
        AlertDialog(
            onDismissRequest = { showAddMenu = false },
            containerColor = SurfaceSolid,
            title = { Text("Add to playlist", color = TextPrimary) },
            text = {
                if (playlists.isEmpty()) {
                    Text("No playlists yet. Create one in the Playlists tab.", color = TextMuted, fontSize = 14.sp)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(playlists, key = { it.id }) { pl ->
                            Text(
                                text = pl.name,
                                color = TextPrimary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddToPlaylist(pl.id)
                                        showAddMenu = false
                                    }
                                    .padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddMenu = false }) { Text("Close", color = AccentMint) }
            }
        )
    }
}

@Composable
private fun WaveformSeekBar(
    seed: Long,
    progress: Float,
    onSeekFraction: (Float) -> Unit
) {
    val barCount = 56
    val bars = remember(seed) {
        List(barCount) { idx ->
            val v = abs(sin((seed % 100 + idx * 0.65f).toDouble())).toFloat()
            0.22f + v * 0.78f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onSeekFraction((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    onSeekFraction((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val step = w / barCount
            val barW = step * 0.45f
            val activeBars = (progress * barCount).toInt()

            bars.forEachIndexed { idx, amp ->
                val barH = h * amp
                val x = idx * step
                val y = (h - barH) / 2f
                val color = if (idx <= activeBars) TextPrimary else TextMuted.copy(alpha = 0.28f)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }
            val thumbX = (progress * w).coerceIn(0f, w)
            drawLine(
                color = AccentMint,
                start = Offset(thumbX, 0f),
                end = Offset(thumbX, h),
                strokeWidth = 2.5f
            )
            drawCircle(color = AccentMint, radius = 6f, center = Offset(thumbX, h / 2f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsEqualizerSheet(
    eqEnabled: Boolean,
    onEqToggle: (Boolean) -> Unit,
    onRescan: () -> Unit,
    onDismiss: () -> Unit
) {
    val bandCount = remember { EqualizerController.getBandCount() }
    val range = remember { EqualizerController.getBandLevelRange() }
    val presets = remember { EqualizerController.getPresets() }
    var refreshTick by remember { mutableIntStateOf(0) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = BgMatte) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Settings", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = SurfaceSolid,
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Equalizer", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text("System audio effect", color = TextMuted, fontSize = 12.sp)
                        }
                        Switch(
                            checked = eqEnabled,
                            onCheckedChange = onEqToggle,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF0B1410), checkedTrackColor = AccentMint)
                        )
                    }

                    if (bandCount > 0) {
                        if (presets.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(presets.indices.toList()) { idx ->
                                    Surface(
                                        modifier = Modifier.clickable {
                                            EqualizerController.usePreset(idx.toShort())
                                            refreshTick++
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = SurfaceElevated,
                                        border = BorderStroke(1.dp, GlassBorder)
                                    ) {
                                        Text(presets[idx], color = TextPrimary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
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

            Button(
                onClick = {
                    onRescan()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceSolid, contentColor = TextPrimary),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Text("Rescan local library", fontWeight = FontWeight.Medium)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AlbumArtBox(uri: android.net.Uri?, size: Dp, radius: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(SurfaceElevated)
            .border(1.dp, GlassBorder.copy(alpha = 0.08f), RoundedCornerShape(radius)),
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

/* Custom minimalist solid-fill icons */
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
        val path = Path().apply { moveTo(w * 0.18f, h * 0.1f); lineTo(w * 0.9f, h * 0.5f); lineTo(w * 0.18f, h * 0.9f); close() }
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
        val path = Path().apply { moveTo(w * 0.14f, h * 0.16f); lineTo(w * 0.68f, h * 0.5f); lineTo(w * 0.14f, h * 0.84f); close() }
        drawPath(path, color = tint)
        drawRoundRect(tint, Offset(w * 0.72f, h * 0.16f), Size(w * 0.14f, h * 0.68f), CornerRadius(w * 0.04f))
    }
}

@Composable
private fun PrevFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.14f, h * 0.16f), Size(w * 0.14f, h * 0.68f), CornerRadius(w * 0.04f))
        val path = Path().apply { moveTo(w * 0.86f, h * 0.16f); lineTo(w * 0.32f, h * 0.5f); lineTo(w * 0.86f, h * 0.84f); close() }
        drawPath(path, color = tint)
    }
}

@Composable
private fun ShuffleIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.12f
        drawLine(tint, Offset(w * 0.1f, h * 0.72f), Offset(w * 0.86f, h * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.1f, h * 0.28f), Offset(w * 0.86f, h * 0.72f), strokeWidth = sw, cap = StrokeCap.Round)
        drawCircle(tint, radius = sw * 0.7f, center = Offset(w * 0.88f, h * 0.28f))
        drawCircle(tint, radius = sw * 0.7f, center = Offset(w * 0.88f, h * 0.72f))
    }
}

@Composable
private fun RepeatIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.12f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.12f, h * 0.24f),
            size = Size(w * 0.76f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.16f),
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
private fun ChevronDownIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val path = Path().apply { moveTo(w * 0.2f, h * 0.35f); lineTo(w * 0.5f, h * 0.68f); lineTo(w * 0.8f, h * 0.35f) }
        drawPath(path, color = tint, style = Stroke(width = w * 0.14f, cap = StrokeCap.Round))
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
private fun QueueFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.1f, h * 0.2f), Size(w * 0.8f, h * 0.12f), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(w * 0.1f, h * 0.44f), Size(w * 0.8f, h * 0.12f), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(w * 0.1f, h * 0.68f), Size(w * 0.52f, h * 0.12f), CornerRadius(w * 0.06f))
    }
}

@Composable
private fun MoonIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawCircle(tint, radius = w * 0.36f, center = Offset(w * 0.5f, h * 0.5f))
        drawCircle(SurfaceSolid, radius = w * 0.3f, center = Offset(w * 0.66f, h * 0.38f))
    }
}

@Composable
private fun LyricsFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.12f, h * 0.14f), Size(w * 0.76f, h * 0.56f), CornerRadius(w * 0.14f))
        val tail = Path().apply { moveTo(w * 0.3f, h * 0.68f); lineTo(w * 0.24f, h * 0.88f); lineTo(w * 0.48f, h * 0.68f); close() }
        drawPath(tail, color = tint)
        drawRoundRect(SurfaceSolid, Offset(w * 0.24f, h * 0.3f), Size(w * 0.52f, h * 0.08f), CornerRadius(w * 0.04f))
        drawRoundRect(SurfaceSolid, Offset(w * 0.24f, h * 0.46f), Size(w * 0.34f, h * 0.08f), CornerRadius(w * 0.04f))
    }
}

@Composable
private fun AddToPlaylistIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.1f, h * 0.24f), Size(w * 0.56f, h * 0.12f), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(w * 0.1f, h * 0.48f), Size(w * 0.56f, h * 0.12f), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(w * 0.1f, h * 0.72f), Size(w * 0.42f, h * 0.12f), CornerRadius(w * 0.06f))
        drawLine(tint, Offset(w * 0.78f, h * 0.46f), Offset(w * 0.78f, h * 0.82f), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.6f, h * 0.64f), Offset(w * 0.96f, h * 0.64f), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
    }
}
