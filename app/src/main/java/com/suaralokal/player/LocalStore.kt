package com.suaralokal.player

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

enum class ThemeMode { DARK, AMOLED, LIGHT }

enum class AccentPreset(val colorHex: Long) {
    MINT(0xFF82D1B2),
    SKY(0xFF7CB8FF),
    CORAL(0xFFFF8F7A),
    AMBER(0xFFF2C166),
    LAVENDER(0xFFB39DFF),
    ROSE(0xFFF48FB1)
}

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: Uri,
    val albumArtUri: Uri?,
    val dateAdded: Long,
    val filePath: String?
)

data class AlbumGroup(
    val name: String,
    val artist: String,
    val artUri: Uri?,
    val songs: List<Song>
)

data class ArtistGroup(
    val name: String,
    val artUri: Uri?,
    val albums: List<AlbumGroup>,
    val songs: List<Song>
)

data class FolderGroup(
    val name: String,
    val path: String,
    val songs: List<Song>
)

data class CustomPlaylist(
    val id: String,
    val name: String,
    val songIds: List<Long>
)

data class MixPlaylist(
    val title: String,
    val subtitle: String,
    val songs: List<Song>
)

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class LastSession(
    val songId: Long,
    val positionMs: Long,
    val queueIds: List<Long>,
    val sourceName: String
)

object LocalStore {
    private const val PREF_NAME = "suaralokal_prefs"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_DYNAMIC_COLOR = "dynamic_color"
    private const val KEY_ACCENT = "accent_preset"
    private const val KEY_FAVORITES = "favorite_ids"
    private const val KEY_RECENT = "recent_ids"
    private const val KEY_PLAY_COUNTS = "play_counts"
    private const val KEY_PLAYLISTS = "playlists_json"
    private const val KEY_CROSSFADE = "crossfade_sec"
    private const val KEY_HIDE_SHORT = "hide_short_audio"
    private const val KEY_LAST_SONG_ID = "last_song_id"
    private const val KEY_LAST_POS_MS = "last_pos_ms"
    private const val KEY_LAST_QUEUE = "last_queue_ids"
    private const val KEY_LAST_SOURCE = "last_source_name"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun getThemeMode(context: Context): ThemeMode = runCatching {
        ThemeMode.valueOf(prefs(context).getString(KEY_THEME, ThemeMode.DARK.name)!!)
    }.getOrDefault(ThemeMode.DARK)

    fun setThemeMode(context: Context, mode: ThemeMode) {
        prefs(context).edit().putString(KEY_THEME, mode.name).apply()
    }

    fun getUseDynamicColor(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DYNAMIC_COLOR, false)

    fun setUseDynamicColor(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
    }

    fun getAccentPreset(context: Context): AccentPreset = runCatching {
        AccentPreset.valueOf(prefs(context).getString(KEY_ACCENT, AccentPreset.MINT.name)!!)
    }.getOrDefault(AccentPreset.MINT)

    fun setAccentPreset(context: Context, preset: AccentPreset) {
        prefs(context).edit().putString(KEY_ACCENT, preset.name).apply()
    }

    fun getCrossfadeSeconds(context: Context): Int =
        prefs(context).getInt(KEY_CROSSFADE, 0).coerceIn(0, 12)

    fun setCrossfadeSeconds(context: Context, seconds: Int) {
        prefs(context).edit().putInt(KEY_CROSSFADE, seconds.coerceIn(0, 12)).apply()
    }

    fun getHideShortAudio(context: Context): Boolean =
        prefs(context).getBoolean(KEY_HIDE_SHORT, true)

    fun setHideShortAudio(context: Context, hide: Boolean) {
        prefs(context).edit().putBoolean(KEY_HIDE_SHORT, hide).apply()
    }

    fun saveLastSession(
        context: Context,
        songId: Long,
        positionMs: Long,
        queueIds: List<Long>,
        sourceName: String
    ) {
        prefs(context).edit()
            .putLong(KEY_LAST_SONG_ID, songId)
            .putLong(KEY_LAST_POS_MS, positionMs.coerceAtLeast(0L))
            .putString(KEY_LAST_QUEUE, queueIds.joinToString(","))
            .putString(KEY_LAST_SOURCE, sourceName)
            .apply()
    }

    fun getLastSession(context: Context): LastSession? {
        val p = prefs(context)
        val songId = p.getLong(KEY_LAST_SONG_ID, -1L)
        if (songId <= 0L) return null
        val pos = p.getLong(KEY_LAST_POS_MS, 0L).coerceAtLeast(0L)
        val qRaw = p.getString(KEY_LAST_QUEUE, "").orEmpty()
        val queueIds = if (qRaw.isBlank()) listOf(songId) else qRaw.split(",").mapNotNull { it.toLongOrNull() }
        val source = p.getString(KEY_LAST_SOURCE, "Library").orEmpty().ifBlank { "Library" }
        return LastSession(songId, pos, queueIds, source)
    }

    fun getFavorites(context: Context): Set<Long> {
        val raw = prefs(context).getStringSet(KEY_FAVORITES, emptySet()).orEmpty()
        return raw.mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun toggleFavorite(context: Context, songId: Long): Set<Long> {
        val current = getFavorites(context).toMutableSet()
        if (!current.add(songId)) current.remove(songId)
        prefs(context).edit().putStringSet(KEY_FAVORITES, current.map { it.toString() }.toSet()).apply()
        return current
    }

    fun getRecentlyPlayed(context: Context): List<Long> {
        val raw = prefs(context).getString(KEY_RECENT, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.toLongOrNull() }
    }

    fun addRecentlyPlayed(context: Context, songId: Long): List<Long> {
        val updated = listOf(songId) + getRecentlyPlayed(context).filterNot { it == songId }
        val trimmed = updated.take(100)
        prefs(context).edit().putString(KEY_RECENT, trimmed.joinToString(",")).apply()
        return trimmed
    }

    fun getPlayCounts(context: Context): Map<Long, Int> {
        val raw = prefs(context).getString(KEY_PLAY_COUNTS, "{}").orEmpty()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { key ->
                    key.toLongOrNull()?.let { id -> put(id, obj.optInt(key, 0)) }
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun incrementPlayCount(context: Context, songId: Long): Map<Long, Int> {
        val updated = getPlayCounts(context).toMutableMap()
        updated[songId] = (updated[songId] ?: 0) + 1
        val obj = JSONObject()
        updated.forEach { (id, count) -> obj.put(id.toString(), count) }
        prefs(context).edit().putString(KEY_PLAY_COUNTS, obj.toString()).apply()
        return updated
    }

    fun getPlaylists(context: Context): List<CustomPlaylist> {
        val raw = prefs(context).getString(KEY_PLAYLISTS, "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val idsArr = obj.optJSONArray("songIds") ?: JSONArray()
                val ids = (0 until idsArr.length()).map { j -> idsArr.getLong(j) }
                CustomPlaylist(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    songIds = ids
                )
            }
        }.getOrDefault(emptyList())
    }

    fun savePlaylists(context: Context, playlists: List<CustomPlaylist>) {
        val arr = JSONArray()
        playlists.forEach { pl ->
            val obj = JSONObject()
            obj.put("id", pl.id)
            obj.put("name", pl.name)
            obj.put("songIds", JSONArray(pl.songIds))
            arr.put(obj)
        }
        prefs(context).edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    fun createPlaylist(
        context: Context,
        name: String,
        initialSongIds: List<Long> = emptyList()
    ): List<CustomPlaylist> {
        val pl = CustomPlaylist(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "New Playlist" },
            songIds = initialSongIds.distinct()
        )
        val updated = getPlaylists(context) + pl
        savePlaylists(context, updated)
        return updated
    }

    fun addSongToPlaylist(context: Context, playlistId: String, songId: Long): List<CustomPlaylist> {
        return addSongsToPlaylist(context, playlistId, listOf(songId))
    }

    fun addSongsToPlaylist(
        context: Context,
        playlistId: String,
        songIds: Collection<Long>
    ): List<CustomPlaylist> {
        val updated = getPlaylists(context).map { pl ->
            if (pl.id == playlistId) {
                pl.copy(songIds = (pl.songIds + songIds).distinct())
            } else pl
        }
        savePlaylists(context, updated)
        return updated
    }

    fun removeSongFromPlaylist(
        context: Context,
        playlistId: String,
        songId: Long
    ): List<CustomPlaylist> {
        val updated = getPlaylists(context).map { pl ->
            if (pl.id == playlistId) {
                pl.copy(songIds = pl.songIds.filterNot { it == songId })
            } else pl
        }
        savePlaylists(context, updated)
        return updated
    }

    fun reorderPlaylistSongs(
        context: Context,
        playlistId: String,
        newSongIds: List<Long>
    ): List<CustomPlaylist> {
        val updated = getPlaylists(context).map { pl ->
            if (pl.id == playlistId) pl.copy(songIds = newSongIds.distinct()) else pl
        }
        savePlaylists(context, updated)
        return updated
    }

    fun exportPlaylistsToJson(playlists: List<CustomPlaylist>, allSongs: List<Song>): String {
        val songMap = allSongs.associateBy { it.id }
        val root = JSONArray()
        playlists.forEach { pl ->
            val obj = JSONObject()
            obj.put("name", pl.name)
            val tracks = JSONArray()
            pl.songIds.mapNotNull { songMap[it] }.forEach { s ->
                tracks.put(JSONObject().apply {
                    put("id", s.id)
                    put("title", s.title)
                    put("artist", s.artist)
                    put("album", s.album)
                    put("path", s.filePath ?: "")
                })
            }
            obj.put("tracks", tracks)
            root.put(obj)
        }
        return root.toString(2)
    }

    fun exportPlaylistsToM3u(playlists: List<CustomPlaylist>, allSongs: List<Song>): String {
        val songMap = allSongs.associateBy { it.id }
        val sb = StringBuilder("#EXTM3U\n")
        playlists.forEach { pl ->
            sb.append("#PLAYLIST:").append(pl.name).append('\n')
            pl.songIds.mapNotNull { songMap[it] }.forEach { s ->
                val sec = s.durationMs / 1000L
                sb.append("#EXTINF:").append(sec).append(',')
                    .append(s.artist).append(" - ").append(s.title).append('\n')
                sb.append(s.filePath ?: s.uri.toString()).append('\n')
            }
        }
        return sb.toString()
    }

    fun importPlaylistsFromText(
        context: Context,
        text: String,
        fallbackName: String,
        allSongs: List<Song>
    ): List<CustomPlaylist> {
        val byPath = allSongs.filter { it.filePath != null }.associateBy { it.filePath!! }
        val byTitle = allSongs.associateBy { it.title.lowercase() }
        val trimmed = text.trim()
        val current = getPlaylists(context).toMutableList()

        if (trimmed.startsWith("[")) {
            runCatching {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val name = obj.optString("name", fallbackName)
                    val tracks = obj.optJSONArray("tracks") ?: JSONArray()
                    val matched = mutableListOf<Long>()
                    for (j in 0 until tracks.length()) {
                        val t = tracks.getJSONObject(j)
                        val path = t.optString("path", "")
                        val title = t.optString("title", "").lowercase()
                        val song = byPath[path] ?: byTitle[title]
                        if (song != null) matched.add(song.id)
                    }
                    if (matched.isNotEmpty()) {
                        current.add(CustomPlaylist(UUID.randomUUID().toString(), name, matched.distinct()))
                    }
                }
            }
        } else {
            val matched = mutableListOf<Long>()
            trimmed.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .forEach { line ->
                    val fileName = File(line).nameWithoutExtension.lowercase()
                    val song = byPath[line] ?: byTitle[fileName]
                    if (song != null) matched.add(song.id)
                }
            if (matched.isNotEmpty()) {
                current.add(CustomPlaylist(UUID.randomUUID().toString(), fallbackName, matched.distinct()))
            }
        }

        savePlaylists(context, current)
        return current
    }
}

fun loadDeviceSongs(context: Context, minDurationMs: Long = 0L): List<Song> {
    val result = mutableListOf<Song>()
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.ALBUM_ID,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.DATE_ADDED,
        MediaStore.Audio.Media.DATA
    )
    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
    val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

    context.contentResolver.query(
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
        projection,
        selection,
        null,
        sortOrder
    )?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
        val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
        val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

        val artBase = Uri.parse("content://media/external/audio/albumart")
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val duration = cursor.getLong(durCol)
            if (duration <= 0L || (minDurationMs > 0L && duration < minDurationMs)) continue
            val albumId = cursor.getLong(albumIdCol)
            result.add(
                Song(
                    id = id,
                    title = cursor.getString(titleCol).orEmpty().ifBlank { "Unknown" },
                    artist = cursor.getString(artistCol).orEmpty().ifBlank { "Unknown artist" },
                    album = cursor.getString(albumCol).orEmpty().ifBlank { "Unknown album" },
                    durationMs = duration,
                    uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
                    albumArtUri = if (albumId > 0) ContentUris.withAppendedId(artBase, albumId) else null,
                    dateAdded = cursor.getLong(dateCol),
                    filePath = if (dataCol >= 0) cursor.getString(dataCol) else null
                )
            )
        }
    }
    return result
}

fun buildAlbumGroups(songs: List<Song>): List<AlbumGroup> =
    songs.groupBy { it.album to it.artist }
        .map { (key, list) ->
            AlbumGroup(
                name = key.first,
                artist = key.second,
                artUri = list.firstOrNull { it.albumArtUri != null }?.albumArtUri,
                songs = list
            )
        }
        .sortedBy { it.name.lowercase() }

fun buildArtistGroups(songs: List<Song>): List<ArtistGroup> =
    songs.groupBy { it.artist }
        .map { (artistName, list) ->
            val albums = list.groupBy { it.album }.map { (albName, albSongs) ->
                AlbumGroup(
                    name = albName,
                    artist = artistName,
                    artUri = albSongs.firstOrNull { it.albumArtUri != null }?.albumArtUri,
                    songs = albSongs
                )
            }
            ArtistGroup(
                name = artistName,
                artUri = list.firstOrNull { it.albumArtUri != null }?.albumArtUri,
                albums = albums,
                songs = list
            )
        }
        .sortedBy { it.name.lowercase() }

fun buildFolderGroups(songs: List<Song>): List<FolderGroup> =
    songs.groupBy { song ->
        song.filePath?.let { File(it).parent } ?: "Internal"
    }.map { (path, list) ->
        FolderGroup(
            name = File(path).name.ifBlank { path },
            path = path,
            songs = list.sortedBy { it.title.lowercase() }
        )
    }.sortedBy { it.name.lowercase() }

fun buildTodayMix(songs: List<Song>): MixPlaylist? {
    if (songs.size < 3) return null
    val picked = songs.shuffled().take(25)
    return MixPlaylist(
        title = "Today's Mix",
        subtitle = "${picked.size} tracks picked for you",
        songs = picked
    )
}

fun loadLyricsForSong(filePath: String?): List<LyricLine> {
    if (filePath.isNullOrBlank()) return emptyList()
    val lrcFile = File(filePath.substringBeforeLast('.') + ".lrc")
    if (!lrcFile.exists() || !lrcFile.canRead()) return emptyList()

    val timeRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")
    val lines = mutableListOf<LyricLine>()

    runCatching {
        lrcFile.readLines().forEach { raw ->
            val matches = timeRegex.findAll(raw).toList()
            val text = raw.replace(timeRegex, "").trim()
            if (text.isEmpty()) return@forEach
            if (matches.isEmpty()) {
                lines.add(LyricLine(0L, text))
            } else {
                matches.forEach { m ->
                    val min = m.groupValues[1].toLongOrNull() ?: 0L
                    val sec = m.groupValues[2].toLongOrNull() ?: 0L
                    val fracRaw = m.groupValues.getOrNull(3).orEmpty()
                    val ms = when (fracRaw.length) {
                        1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                        2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                        3 -> fracRaw.toLongOrNull() ?: 0L
                        else -> 0L
                    }
                    lines.add(LyricLine((min * 60_000L) + (sec * 1_000L) + ms, text))
                }
            }
        }
    }
    return lines.sortedBy { it.timeMs }
}

fun formatTime(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val mins = TimeUnit.MILLISECONDS.toMinutes(safe)
    val secs = TimeUnit.MILLISECONDS.toSeconds(safe) % 60
    return String.format("%d:%02d", mins, secs)
}

fun formatFileSize(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format("%.2f MB", mb) else String.format("%d KB", bytes / 1024L)
}
