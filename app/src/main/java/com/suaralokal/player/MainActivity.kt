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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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

private val BgMatte = Color(0xFF0E1012)
private val SurfaceSolid = Color(0xFF171A1F)
private val SurfaceElevated = Color(0xFF1E2228)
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
    var searchQuery by remember { mutableStateOf("") }

    var controller by remember { mutableStateOf<MediaController?>(null) }
    var currentSong by remember { mutableStateOf<Song?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isShuffle by remember { mutableStateOf(false) }
    var eqEnabled by remember { mutableStateOf(EqualizerController.isEnabled) }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            songs = loadDeviceSongs(context)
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
        onDispose {
            runCatching { controller?.release() }
        }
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
            delay(400)
        }
    }

    fun playQueue(queue: List<Song>, startIndex: Int, shuffle: Boolean = false) {
        val ctrl = controller ?: return
        if (queue.isEmpty()) return
        val items = queue.map { song ->
            MediaItem.Builder()
                .setMediaId(song.id.toString())
                .setUri(song.uri)
                .build()
        }
        ctrl.setMediaItems(items, startIndex.coerceIn(0, queue.lastIndex), 0L)
        ctrl.shuffleModeEnabled = shuffle
        isShuffle = shuffle
        ctrl.prepare()
        ctrl.play()
        val chosen = queue[startIndex.coerceIn(0, queue.lastIndex)]
        currentSong = chosen
        recentIds = LocalStore.addRecentlyPlayed(context, chosen.id)
    }

    val recentSongs = remember(recentIds, songs) {
        recentIds.mapNotNull { id -> songs.find { it.id == id } }.take(12)
    }
    val recentlyAddedSongs = remember(songs) {
        songs.sortedByDescending { it.dateAdded }.take(12)
    }
    val todayMixSongs = remember(songs) {
        val daySeed = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        songs.shuffled(kotlin.random.Random(daySeed)).take(12)
    }
    val favoriteSongs = remember(favoriteIds, songs) {
        songs.filter { favoriteIds.contains(it.id) }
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
        val bottomInset = if (currentSong != null) 168.dp else 96.dp

        when (activeTab) {
            AppTab.HOME -> HomeScreen(
                totalSongs = songs.size,
                recentSongs = recentSongs.ifEmpty { songs.take(10) },
                recentlyAdded = recentlyAddedSongs,
                todayMix = todayMixSongs,
                favorites = favoriteSongs,
                bottomPadding = bottomInset,
                onSettingsClick = { showSettings = true },
                onShuffleAll = { playQueue(songs, 0, shuffle = true) },
                onPlayNow = { playQueue(songs, 0, shuffle = false) },
                onSongClick = { list, idx -> playQueue(list, idx, shuffle = false) }
            )

            AppTab.PLAYLISTS -> PlaylistsScreen(
                playlists = playlists,
                allSongs = songs,
                favorites = favoriteSongs,
                bottomPadding = bottomInset,
                onCreatePlaylist = { name -> playlists = LocalStore.createPlaylist(context, name) },
                onAddSong = { plId, songId -> playlists = LocalStore.addSongToPlaylist(context, plId, songId) },
                onPlayList = { list, idx -> playQueue(list, idx, shuffle = false) }
            )

            AppTab.SEARCH -> SearchScreen(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                songs = songs,
                currentSongId = currentSong?.id,
                bottomPadding = bottomInset,
                onSongClick = { list, idx -> playQueue(list, idx, shuffle = false) }
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            currentSong?.let { song ->
                MiniPlayerBar(
                    song = song,
                    isPlaying = isPlaying,
                    onClick = { showNowPlaying = true },
                    onPlayPause = {
                        controller?.let { if (it.isPlaying) it.pause() else it.play() }
                    },
                    onNext = { controller?.seekToNext() }
                )
            }

            BottomNavBar(
                activeTab = activeTab,
                onSelect = { activeTab = it }
            )
        }
    }

    if (showNowPlaying && currentSong != null) {
        val song = currentSong!!
        val isFav = favoriteIds.contains(song.id)
        val lyrics = remember(song.filePath) { loadLrcLyrics(song.filePath) }
        NowPlayingSheet(
            song = song,
            isPlaying = isPlaying,
            isFavorite = isFav,
            isShuffle = isShuffle,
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
            onToggleFavorite = {
                favoriteIds = LocalStore.toggleFavorite(context, song.id)
            }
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
    todayMix: List<Song>,
    favorites: List<Song>,
    bottomPadding: Dp,
    onSettingsClick: () -> Unit,
    onShuffleAll: () -> Unit,
    onPlayNow: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 28.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp)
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
                        Text(
                            text = "$totalSongs songs",
                            color = TextMuted,
                            fontSize = 14.sp
                        )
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
                SongShelf(
                    title = "Recently played",
                    songs = recentSongs,
                    onSongClick = { idx -> onSongClick(recentSongs, idx) }
                )
            }
        }

        if (recentlyAdded.isNotEmpty()) {
            item {
                SongShelf(
                    title = "Recently added",
                    songs = recentlyAdded,
                    onSongClick = { idx -> onSongClick(recentlyAdded, idx) }
                )
            }
        }

        if (todayMix.isNotEmpty()) {
            item {
                SongShelf(
                    title = "Today's mix",
                    songs = todayMix,
                    onSongClick = { idx -> onSongClick(todayMix, idx) }
                )
            }
        }

        if (favorites.isNotEmpty()) {
            item {
                SongShelf(
                    title = "Favorites",
                    songs = favorites,
                    onSongClick = { idx -> onSongClick(favorites, idx) }
                )
            }
        }
    }
}

@Composable
private fun SongShelf(
    title: String,
    songs: List<Song>,
    onSongClick: (Int) -> Unit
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
    onPlayList: (List<Song>, Int) -> Unit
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
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { if (favorites.isNotEmpty()) onPlayList(favorites, 0) },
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
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentMint.copy(alpha = 0.16f)),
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
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedPlaylist = pl },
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
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceElevated),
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
                }) {
                    Text("Create", color = AccentMint)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) {
                    Text("Cancel", color = TextMuted)
                }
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
                                        onPlayList(plSongs, idx)
                                        selectedPlaylist = null
                                    }
                                    .padding(vertical = 8.dp)
                            )
                        }
                        item { HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 8.dp)) }
                    }
                    item {
                        Text("Add songs", color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    items(allSongs.filterNot { updated.songIds.contains(it.id) }.take(30), key = { it.id }) { s ->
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
                TextButton(onClick = { selectedPlaylist = null }) {
                    Text("Done", color = AccentMint)
                }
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
    val filtered = remember(query, songs) {
        if (query.isBlank()) songs
        else songs.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true)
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
            placeholder = { Text("Songs, artists, albums", color = TextMuted) },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceSolid,
                unfocusedContainerColor = SurfaceSolid,
                focusedBorderColor = AccentMint,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        )
        Spacer(Modifier.height(14.dp))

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
                        Text(
                            song.artist,
                            color = TextMuted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(formatTime(song.durationMs), color = TextMuted, fontSize = 12.sp)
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
            .height(62.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceSolid,
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AlbumArtBox(uri = song.albumArtUri, size = 42.dp, radius = 10.dp)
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
                    color = TextMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center
            ) {
                if (isPlaying) PauseFillIcon(tint = TextPrimary, size = 20.dp)
                else PlayFillIcon(tint = TextPrimary, size = 18.dp)
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onNext),
                contentAlignment = Alignment.Center
            ) {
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceSolid,
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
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
    Column(
        modifier = Modifier
            .width(72.dp)
            .fillMaxHeight()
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
    isPlaying: Boolean,
    isFavorite: Boolean,
    isShuffle: Boolean,
    positionMs: Long,
    durationMs: Long,
    lyrics: List<LyricLine>,
    onDismiss: () -> Unit,
    onSeek: (Long) -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var showLyrics by remember { mutableStateOf(false) }
    val activeLyricIndex = remember(positionMs, lyrics) {
        lyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState()
    LaunchedEffect(activeLyricIndex, showLyrics) {
        if (showLyrics && lyrics.isNotEmpty()) {
            listState.animateScrollToItem((activeLyricIndex - 1).coerceAtLeast(0))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BgMatte
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!showLyrics) {
                AlbumArtBox(uri = song.albumArtUri, size = 256.dp, radius = 20.dp)
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth().height(256.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceSolid,
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    if (lyrics.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "No offline .lrc file found.\nPlace a matching .lrc file in the same folder as this song.",
                                color = TextMuted,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(lyrics.indices.toList()) { idx ->
                                val active = idx == activeLyricIndex
                                Text(
                                    text = lyrics[idx].text,
                                    color = if (active) AccentMint else TextMuted,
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

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(song.title, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, color = TextMuted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleFavorite),
                    contentAlignment = Alignment.Center
                ) {
                    HeartFillIcon(tint = if (isFavorite) AccentMint else TextMuted, size = 22.dp)
                }
            }

            Spacer(Modifier.height(14.dp))

            Slider(
                value = if (durationMs > 0) positionMs.toFloat() / durationMs.toFloat() else 0f,
                onValueChange = { fraction -> onSeek((fraction * durationMs).toLong()) },
                colors = SliderDefaults.colors(
                    thumbColor = AccentMint,
                    activeTrackColor = AccentMint,
                    inactiveTrackColor = SurfaceElevated
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(positionMs), color = TextMuted, fontSize = 12.sp)
                Text(formatTime(durationMs), color = TextMuted, fontSize = 12.sp)
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onToggleShuffle),
                    contentAlignment = Alignment.Center
                ) {
                    ShuffleIcon(tint = if (isShuffle) AccentMint else TextMuted, size = 20.dp)
                }
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onPrev),
                    contentAlignment = Alignment.Center
                ) {
                    PrevFillIcon(tint = TextPrimary, size = 24.dp)
                }
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(AccentMint)
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPlaying) PauseFillIcon(tint = Color(0xFF0B1410), size = 26.dp)
                    else PlayFillIcon(tint = Color(0xFF0B1410), size = 24.dp)
                }
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onNext),
                    contentAlignment = Alignment.Center
                ) {
                    NextFillIcon(tint = TextPrimary, size = 24.dp)
                }
                TextButton(onClick = { showLyrics = !showLyrics }) {
                    Text(
                        if (showLyrics) "Art" else "Lyrics",
                        color = if (showLyrics) AccentMint else TextMuted,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BgMatte
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 8.dp),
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
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF0B1410),
                                checkedTrackColor = AccentMint
                            )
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
                                        Text(
                                            presets[idx],
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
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
                        Text(
                            "Play any song once to initialize the device equalizer.",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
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
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.94f, h * 0.44f)
            lineTo(w * 0.94f, h * 0.92f)
            lineTo(w * 0.62f, h * 0.92f)
            lineTo(w * 0.62f, h * 0.62f)
            lineTo(w * 0.38f, h * 0.62f)
            lineTo(w * 0.38f, h * 0.92f)
            lineTo(w * 0.06f, h * 0.92f)
            lineTo(w * 0.06f, h * 0.44f)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
private fun PlaylistFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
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
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.1f)
            lineTo(w * 0.9f, h * 0.5f)
            lineTo(w * 0.18f, h * 0.9f)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
private fun PauseFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.18f, h * 0.14f), Size(w * 0.24f, h * 0.72f), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(w * 0.58f, h * 0.14f), Size(w * 0.24f, h * 0.72f), CornerRadius(w * 0.06f))
    }
}

@Composable
private fun NextFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.16f)
            lineTo(w * 0.68f, h * 0.5f)
            lineTo(w * 0.14f, h * 0.84f)
            close()
        }
        drawPath(path, color = tint)
        drawRoundRect(tint, Offset(w * 0.72f, h * 0.16f), Size(w * 0.14f, h * 0.68f), CornerRadius(w * 0.04f))
    }
}

@Composable
private fun PrevFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.14f, h * 0.16f), Size(w * 0.14f, h * 0.68f), CornerRadius(w * 0.04f))
        val path = Path().apply {
            moveTo(w * 0.86f, h * 0.16f)
            lineTo(w * 0.32f, h * 0.5f)
            lineTo(w * 0.86f, h * 0.84f)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
private fun ShuffleIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.12f
        drawLine(tint, Offset(w * 0.1f, h * 0.72f), Offset(w * 0.86f, h * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.1f, h * 0.28f), Offset(w * 0.86f, h * 0.72f), strokeWidth = sw, cap = StrokeCap.Round)
        drawCircle(tint, radius = sw * 0.7f, center = Offset(w * 0.88f, h * 0.28f))
        drawCircle(tint, radius = sw * 0.7f, center = Offset(w * 0.88f, h * 0.72f))
    }
}

@Composable
private fun SettingsFillIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.1f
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
        val w = this.size.width
        val h = this.size.height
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
