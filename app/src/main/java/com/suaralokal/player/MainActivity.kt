package com.suaralokal.player

import android.Manifest
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val uri: Uri
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val darkColors = darkColorScheme(
                primary = Color(0xFF7C5CFF),
                background = Color(0xFF0F1117),
                surface = Color(0xFF191C26),
                onPrimary = Color.White,
                onBackground = Color(0xFFF3F4F6),
                onSurface = Color(0xFFF3F4F6)
            )
            MaterialTheme(colorScheme = darkColors) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MusicPlayerScreen()
                }
            }
        }
    }
}

@Composable
fun MusicPlayerScreen() {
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
    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var controller by remember { mutableStateOf<MediaController?>(null) }

    var isPlaying by remember { mutableStateOf(false) }
    var currentTitle by remember { mutableStateOf("Pilih lagu untuk memutar") }
    var currentArtist by remember { mutableStateOf("SuaraLokal Offline") }
    var currentMediaId by remember { mutableStateOf("") }
    var currentPosition by remember { mutableStateOf(0L) }
    var totalDuration by remember { mutableStateOf(0L) }
    var shuffleEnabled by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableStateOf(Player.REPEAT_MODE_OFF) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasPermission = results[requiredPermission] == true
    }

    DisposableEffect(Unit) {
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        future.addListener({
            val mc = future.get()
            controller = mc
            isPlaying = mc.isPlaying
            shuffleEnabled = mc.shuffleModeEnabled
            repeatMode = mc.repeatMode
            currentMediaId = mc.currentMediaItem?.mediaId ?: ""
            currentTitle = mc.currentMediaItem?.mediaMetadata?.title?.toString() ?: "Pilih lagu untuk memutar"
            currentArtist = mc.currentMediaItem?.mediaMetadata?.artist?.toString() ?: "SuaraLokal Offline"
            totalDuration = mc.duration.coerceAtLeast(0L)

            mc.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    currentMediaId = mediaItem?.mediaId ?: ""
                    currentTitle = mediaItem?.mediaMetadata?.title?.toString() ?: "Tidak diketahui"
                    currentArtist = mediaItem?.mediaMetadata?.artist?.toString() ?: "Artis tidak diketahui"
                    totalDuration = mc.duration.coerceAtLeast(0L)
                }
                override fun onPlaybackStateChanged(state: Int) {
                    totalDuration = mc.duration.coerceAtLeast(0L)
                }
            })
        }, MoreExecutors.directExecutor())

        onDispose {
            MediaController.releaseFuture(future)
        }
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            songs = loadDeviceSongs(context)
        } else {
            val perms = mutableListOf(requiredPermission)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                perms.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            permissionLauncher.launch(perms.toTypedArray())
        }
    }

    LaunchedEffect(controller, isPlaying) {
        while (true) {
            controller?.let {
                currentPosition = it.currentPosition.coerceAtLeast(0L)
                if (it.duration > 0) totalDuration = it.duration
            }
            delay(500)
        }
    }

    val filteredSongs = remember(songs, searchQuery) {
        if (searchQuery.isBlank()) songs
        else songs.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.artist.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("SuaraLokal", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("${songs.size} lagu tersimpan di perangkat", fontSize = 13.sp, color = Color(0xFF9CA3AF))
            }
            if (hasPermission) {
                IconButton(onClick = { songs = loadDeviceSongs(context) }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Pindai Ulang")
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Cari judul atau artis...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (!hasPermission) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.FolderOff, contentDescription = null, modifier = Modifier.size(48.dp), tint = Color(0xFF9CA3AF))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Izin akses audio diperlukan untuk membaca lagu.")
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = {
                        val perms = mutableListOf(requiredPermission)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            perms.add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        permissionLauncher.launch(perms.toTypedArray())
                    }) {
                        Text("Berikan Izin")
                    }
                }
            }
        } else if (filteredSongs.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Tidak ada file audio ditemukan.", color = Color(0xFF9CA3AF))
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(filteredSongs, key = { _, s -> s.id }) { index, song ->
                    val isCurrent = currentMediaId == song.id.toString()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isCurrent) Color(0xFF23273A) else Color(0xFF191C26))
                            .clickable {
                                val mc = controller ?: return@clickable
                                val mediaItems = filteredSongs.map { s ->
                                    MediaItem.Builder()
                                        .setMediaId(s.id.toString())
                                        .setUri(s.uri)
                                        .setMediaMetadata(
                                            MediaMetadata.Builder()
                                                .setTitle(s.title)
                                                .setArtist(s.artist)
                                                .build()
                                        )
                                        .build()
                                }
                                mc.setMediaItems(mediaItems, index, 0L)
                                mc.prepare()
                                mc.play()
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isCurrent) MaterialTheme.colorScheme.primary else Color(0xFF282C3D)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (isCurrent && isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                song.title,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (isCurrent) Color(0xFFB6A4FF) else Color.White
                            )
                            Text(
                                song.artist,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = Color(0xFF9CA3AF)
                            )
                        }
                        Text(formatTime(song.durationMs), fontSize = 12.sp, color = Color(0xFF9CA3AF))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Panel Kontrol Pemutar
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF191C26)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(currentTitle, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(currentArtist, fontSize = 12.sp, color = Color(0xFF9CA3AF), maxLines = 1, overflow = TextOverflow.Ellipsis)

                Spacer(modifier = Modifier.height(6.dp))

                Slider(
                    value = if (totalDuration > 0) currentPosition.toFloat() else 0f,
                    valueRange = 0f..totalDuration.coerceAtLeast(1L).toFloat(),
                    onValueChange = { controller?.seekTo(it.toLong()) }
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime(currentPosition), fontSize = 11.sp, color = Color(0xFF9CA3AF))
                    Text(formatTime(totalDuration), fontSize = 11.sp, color = Color(0xFF9CA3AF))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        val next = !shuffleEnabled
                        shuffleEnabled = next
                        controller?.shuffleModeEnabled = next
                    }) {
                        Icon(
                            Icons.Rounded.Shuffle,
                            contentDescription = "Acak",
                            tint = if (shuffleEnabled) MaterialTheme.colorScheme.primary else Color(0xFF9CA3AF)
                        )
                    }
                    IconButton(onClick = { controller?.seekToPreviousMediaItem() }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Sebelumnya", modifier = Modifier.size(32.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable {
                                val mc = controller ?: return@clickable
                                if (mc.isPlaying) mc.pause() else mc.play()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Putar/Jeda",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    IconButton(onClick = { controller?.seekToNextMediaItem() }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Berikutnya", modifier = Modifier.size(32.dp))
                    }
                    IconButton(onClick = {
                        val nextMode = when (repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                        repeatMode = nextMode
                        controller?.repeatMode = nextMode
                    }) {
                        Icon(
                            if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Ulangi",
                            tint = if (repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else Color(0xFF9CA3AF)
                        )
                    }
                }
            }
        }
    }
}

private fun loadDeviceSongs(context: Context): List<Song> {
    val songList = mutableListOf<Song>()
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    }

    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.DURATION
    )
    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
    val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

    context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val title = cursor.getString(titleCol) ?: "Tanpa Judul"
            val artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "Artis tidak diketahui"
            val duration = cursor.getLong(durationCol)
            val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
            songList.add(Song(id, title, artist, duration, uri))
        }
    }
    return songList
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
