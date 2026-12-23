package com.suaralokal.player

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.nio.charset.Charset
import java.util.Calendar
import kotlin.random.Random

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val dateAdded: Long,
    val uri: Uri,
    val albumArtUri: Uri?,
    val filePath: String?
)

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class CustomPlaylist(
    val id: String,
    val name: String,
    val songIds: List<Long>
)

data class MixPlaylist(
    val id: String,
    val title: String,
    val subtitle: String,
    val songs: List<Song>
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
    val songs: List<Song>,
    val albums: List<AlbumGroup>
)

enum class ThemeMode { DARK, LIGHT, AMOLED }

enum class AccentPreset(val label: String, val colorHex: Long) {
    MINT("Mint", 0xFF82D1B2),
    SKY("Sky", 0xFF7EB6FF),
    LAVENDER("Lavender", 0xFFB49BFF),
    PEACH("Peach", 0xFFF4A688),
    ROSE("Rose", 0xFFF29AB2)
}

object LocalStore {
    private const val PREF_NAME = "suaralokal_prefs"
    private const val KEY_FAVORITES = "favorites"
    private const val KEY_RECENT = "recently_played"
    private const val KEY_PLAY_COUNTS = "play_counts"
    private const val KEY_PLAYLISTS = "custom_playlists"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_USE_DYNAMIC = "use_dynamic_color"
    private const val KEY_ACCENT_PRESET = "accent_preset"
    private const val KEY_CROSSFADE_SEC = "crossfade_sec"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun getThemeMode(context: Context): ThemeMode {
        val raw = prefs(context).getString(KEY_THEME_MODE, ThemeMode.DARK.name)
        return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.DARK.name) }.getOrDefault(ThemeMode.DARK)
    }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        prefs(context).edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun getUseDynamicColor(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_USE_DYNAMIC, false)
    }

    fun setUseDynamicColor(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_USE_DYNAMIC, enabled).apply()
    }

    fun getAccentPreset(context: Context): AccentPreset {
        val raw = prefs(context).getString(KEY_ACCENT_PRESET, AccentPreset.MINT.name)
        return runCatching { AccentPreset.valueOf(raw ?: AccentPreset.MINT.name) }.getOrDefault(AccentPreset.MINT)
    }

    fun setAccentPreset(context: Context, preset: AccentPreset) {
        prefs(context).edit().putString(KEY_ACCENT_PRESET, preset.name).apply()
    }

    fun getCrossfadeSeconds(context: Context): Int {
        return prefs(context).getInt(KEY_CROSSFADE_SEC, 0).coerceIn(0, 12)
    }

    fun setCrossfadeSeconds(context: Context, seconds: Int) {
        prefs(context).edit().putInt(KEY_CROSSFADE_SEC, seconds.coerceIn(0, 12)).apply()
    }

    fun getFavorites(context: Context): Set<Long> {
        return prefs(context).getStringSet(KEY_FAVORITES, emptySet())
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            ?: emptySet()
    }

    fun toggleFavorite(context: Context, songId: Long): Set<Long> {
        val current = getFavorites(context).toMutableSet()
        if (!current.add(songId)) current.remove(songId)
        prefs(context).edit()
            .putStringSet(KEY_FAVORITES, current.map { it.toString() }.toSet())
            .apply()
        return current
    }

    fun getRecentlyPlayed(context: Context): List<Long> {
        val raw = prefs(context).getString(KEY_RECENT, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.toLongOrNull() }
    }

    fun addRecentlyPlayed(context: Context, songId: Long): List<Long> {
        val list = getRecentlyPlayed(context).toMutableList()
        list.remove(songId)
        list.add(0, songId)
        val trimmed = list.take(100)
        prefs(context).edit()
            .putString(KEY_RECENT, trimmed.joinToString(","))
            .apply()
        return trimmed
    }

    fun getPlayCounts(context: Context): Map<Long, Int> {
        val raw = prefs(context).getString(KEY_PLAY_COUNTS, "{}") ?: "{}"
        val obj = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
        val map = mutableMapOf<Long, Int>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val id = k.toLongOrNull() ?: continue
            map[id] = obj.optInt(k, 0)
        }
        return map
    }

    fun incrementPlayCount(context: Context, songId: Long): Map<Long, Int> {
        val current = getPlayCounts(context).toMutableMap()
        current[songId] = (current[songId] ?: 0) + 1
        val obj = JSONObject()
        current.forEach { (id, count) -> obj.put(id.toString(), count) }
        prefs(context).edit().putString(KEY_PLAY_COUNTS, obj.toString()).apply()
        return current
    }

    fun getPlaylists(context: Context): List<CustomPlaylist> {
        val raw = prefs(context).getString(KEY_PLAYLISTS, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        val result = mutableListOf<CustomPlaylist>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val idsArr = obj.optJSONArray("songIds") ?: JSONArray()
            val ids = mutableListOf<Long>()
            for (j in 0 until idsArr.length()) ids.add(idsArr.optLong(j))
            result.add(
                CustomPlaylist(
                    id = obj.optString("id"),
                    name = obj.optString("name"),
                    songIds = ids
                )
            )
        }
        return result
    }

    fun savePlaylists(context: Context, playlists: List<CustomPlaylist>) {
        val arr = JSONArray()
        playlists.forEach { pl ->
            val obj = JSONObject()
            obj.put("id", pl.id)
            obj.put("name", pl.name)
            val idsArr = JSONArray()
            pl.songIds.forEach { idsArr.put(it) }
            obj.put("songIds", idsArr)
            arr.put(obj)
        }
        prefs(context).edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    fun createPlaylist(context: Context, name: String, songIds: List<Long> = emptyList()): List<CustomPlaylist> {
        val current = getPlaylists(context).toMutableList()
        current.add(
            CustomPlaylist(
                id = "${System.currentTimeMillis()}_${Random.nextInt(1000, 9999)}",
                name = name.trim().ifEmpty { "Imported Playlist" },
                songIds = songIds.distinct()
            )
        )
        savePlaylists(context, current)
        return current
    }

    fun addSongToPlaylist(context: Context, playlistId: String, songId: Long): List<CustomPlaylist> {
        val current = getPlaylists(context).map { pl ->
            if (pl.id == playlistId && !pl.songIds.contains(songId)) {
                pl.copy(songIds = pl.songIds + songId)
            } else pl
        }
        savePlaylists(context, current)
        return current
    }

    fun exportPlaylistsToJson(playlists: List<CustomPlaylist>, allSongs: List<Song>): String {
        val root = JSONArray()
        playlists.forEach { pl ->
            val obj = JSONObject()
            obj.put("name", pl.name)
            val tracks = JSONArray()
            pl.songIds.mapNotNull { id -> allSongs.find { it.id == id } }.forEach { song ->
                val t = JSONObject()
                t.put("title", song.title)
                t.put("artist", song.artist)
                t.put("path", song.filePath ?: "")
                tracks.put(t)
            }
            obj.put("tracks", tracks)
            root.put(obj)
        }
        return root.toString(2)
    }

    fun exportPlaylistsToM3u(playlists: List<CustomPlaylist>, allSongs: List<Song>): String {
        val sb = StringBuilder("#EXTM3U\n")
        val target = playlists.firstOrNull()
        val songsToWrite = target?.songIds?.mapNotNull { id -> allSongs.find { it.id == id } } ?: allSongs
        songsToWrite.forEach { s ->
            val sec = (s.durationMs / 1000).coerceAtLeast(-1)
            sb.append("#EXTINF:$sec,${s.artist} -${s.title}\n")
            sb.append("${s.filePath ?: s.title}\n")
        }
        return sb.toString()
    }

    fun importPlaylistsFromText(
        context: Context,
        rawText: String,
        fallbackName: String,
        allSongs: List<Song>
    ): List<CustomPlaylist> {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return getPlaylists(context)

        val current = getPlaylists(context).toMutableList()
        if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            val arr = runCatching {
                if (trimmed.startsWith("[")) JSONArray(trimmed)
                else JSONArray().put(JSONObject(trimmed))
            }.getOrNull() ?: return current

            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name", fallbackName).ifBlank { fallbackName }
                val matchedIds = mutableListOf<Long>()
                val tracks = obj.optJSONArray("tracks") ?: JSONArray()
                for (j in 0 until tracks.length()) {
                    val t = tracks.optJSONObject(j)
                    if (t != null) {
                        val path = t.optString("path", "")
                        val title = t.optString("title", "")
                        val artist = t.optString("artist", "")
                        val found = allSongs.find { s ->
                            (path.isNotBlank() && s.filePath.equals(path, ignoreCase = true)) ||
                                (title.isNotBlank() && s.title.equals(title, ignoreCase = true) &&
                                    (artist.isBlank() || s.artist.equals(artist, ignoreCase = true)))
                        }
                        if (found != null) matchedIds.add(found.id)
                    }
                }
                if (matchedIds.isEmpty()) {
                    val idsArr = obj.optJSONArray("songIds") ?: JSONArray()
                    for (j in 0 until idsArr.length()) {
                        val id = idsArr.optLong(j)
                        if (allSongs.any { it.id == id }) matchedIds.add(id)
                    }
                }
                current.add(
                    CustomPlaylist(
                        id = "${System.currentTimeMillis()}_$i",
                        name = name,
                        songIds = matchedIds.distinct()
                    )
                )
            }
            savePlaylists(context, current)
            return current
        }

        val matchedIds = mutableListOf<Long>()
        trimmed.lines().forEach { line ->
            val l = line.trim()
            if (l.isEmpty() || l.startsWith("#")) return@forEach
            val fileName = File(l).nameWithoutExtension
            val found = allSongs.find { s ->
                (s.filePath != null && s.filePath.equals(l, ignoreCase = true)) ||
                    (s.filePath != null && File(s.filePath).name.equals(File(l).name, ignoreCase = true)) ||
                    s.title.equals(fileName, ignoreCase = true)
            }
            if (found != null) matchedIds.add(found.id)
        }
        current.add(
            CustomPlaylist(
                id = "${System.currentTimeMillis()}_${Random.nextInt(100, 999)}",
                name = fallbackName.ifBlank { "Imported M3U" },
                songIds = matchedIds.distinct()
            )
        )
        savePlaylists(context, current)
        return current
    }
}

/**
 * Single daily-rotated Today's Mix with up to 50 genuinely random songs,
 * spread across different artists first (round-robin shuffled).
 */
fun buildTodayMix(songs: List<Song>): MixPlaylist? {
    if (songs.isEmpty()) return null
    val cal = Calendar.getInstance()
    val seed = cal.get(Calendar.YEAR) * 1000L + cal.get(Calendar.DAY_OF_YEAR).toLong()
    val rng = Random(seed)

    val artistBuckets = songs
        .groupBy { it.artist.trim().lowercase() }
        .values
        .map { it.shuffled(rng).toMutableList() }
        .shuffled(rng)
        .toMutableList()

    val selected = mutableListOf<Song>()
    val target = minOf(50, songs.size)
    while (selected.size < target && artistBuckets.isNotEmpty()) {
        val iter = artistBuckets.iterator()
        while (iter.hasNext() && selected.size < target) {
            val bucket = iter.next()
            if (bucket.isNotEmpty()) {
                selected.add(bucket.removeAt(0))
            }
            if (bucket.isEmpty()) iter.remove()
        }
    }

    val finalOrder = selected.shuffled(Random(seed + 31L))
    return MixPlaylist(
        id = "today_mix_$seed",
        title = "Today's Mix",
        subtitle = "${finalOrder.size} random songs • updates daily",
        songs = finalOrder
    )
}

fun buildAlbumGroups(songs: List<Song>): List<AlbumGroup> {
    return songs.groupBy { it.album }
        .entries
        .map { (albumName, albumSongs) ->
            AlbumGroup(
                name = albumName,
                artist = albumSongs.firstOrNull()?.artist ?: "Unknown Artist",
                artUri = albumSongs.firstOrNull { it.albumArtUri != null }?.albumArtUri,
                songs = albumSongs
            )
        }
        .sortedBy { it.name.lowercase() }
}

fun buildArtistGroups(songs: List<Song>): List<ArtistGroup> {
    return songs.groupBy { it.artist }
        .entries
        .map { (artistName, artistSongs) ->
            val albums = artistSongs.groupBy { it.album }.entries.map { (alb, albSongs) ->
                AlbumGroup(
                    name = alb,
                    artist = artistName,
                    artUri = albSongs.firstOrNull { it.albumArtUri != null }?.albumArtUri,
                    songs = albSongs
                )
            }.sortedBy { it.name.lowercase() }
            ArtistGroup(
                name = artistName,
                artUri = artistSongs.firstOrNull { it.albumArtUri != null }?.albumArtUri,
                songs = artistSongs,
                albums = albums
            )
        }
        .sortedBy { it.name.lowercase() }
}

fun loadDeviceSongs(context: Context): List<Song> {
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
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.ALBUM_ID,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.DATE_ADDED,
        MediaStore.Audio.Media.DATA
    )
    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
    val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"
    val artBaseUri = Uri.parse("content://media/external/audio/albumart")

    context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
        val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val title = cursor.getString(titleCol) ?: "Unknown Title"
            val artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "Unknown Artist"
            val album = cursor.getString(albumCol)?.takeIf { it != "<unknown>" } ?: "Unknown Album"
            val albumId = cursor.getLong(albumIdCol)
            val duration = cursor.getLong(durationCol)
            val dateAdded = cursor.getLong(dateAddedCol)
            val path = if (dataCol >= 0) cursor.getString(dataCol) else null
            val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
            val artUri = if (albumId > 0) ContentUris.withAppendedId(artBaseUri, albumId) else null

            songList.add(
                Song(
                    id = id,
                    title = title,
                    artist = artist,
                    album = album,
                    durationMs = duration,
                    dateAdded = dateAdded,
                    uri = uri,
                    albumArtUri = artUri,
                    filePath = path
                )
            )
        }
    }
    return songList
}

fun loadLyricsForSong(audioPath: String?): List<LyricLine> {
    if (audioPath.isNullOrBlank()) return emptyList()
    val audioFile = File(audioPath)
    if (!audioFile.exists() || !audioFile.canRead()) return emptyList()

    val lrcFile = File(audioFile.parent, "${audioFile.nameWithoutExtension}.lrc")
    if (lrcFile.exists() && lrcFile.canRead()) {
        val sidecar = parseLrcText(runCatching { lrcFile.readText() }.getOrDefault(""))
        if (sidecar.isNotEmpty()) return sidecar
    }

    val ext = audioFile.extension.lowercase()
    val embedded = when (ext) {
        "m4a", "mp4", "aac", "alac" -> readEmbeddedMp4Lyrics(audioFile)
        "flac" -> readEmbeddedFlacLyrics(audioFile)
        "mp3" -> readEmbeddedId3Lyrics(audioFile)
        else -> {
            readEmbeddedMp4Lyrics(audioFile)
                .ifBlank { readEmbeddedId3Lyrics(audioFile) }
                .ifBlank { readEmbeddedFlacLyrics(audioFile) }
        }
    }

    if (embedded.isNotBlank()) {
        val parsed = parseLrcText(embedded)
        if (parsed.isNotEmpty()) return parsed
        return embedded.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapIndexed { idx, line -> LyricLine(timeMs = idx * -1L, text = line) }
    }
    return emptyList()
}

private fun parseLrcText(raw: String): List<LyricLine> {
    if (raw.isBlank()) return emptyList()
    val regex = Regex("""\[(\d{2}):(\d{2})(?:\.(\d{2,3}))?](.*)""")
    val lines = mutableListOf<LyricLine>()
    raw.lines().forEach { line ->
        val match = regex.find(line) ?: return@forEach
        val min = match.groupValues[1].toLongOrNull() ?: 0L
        val sec = match.groupValues[2].toLongOrNull() ?: 0L
        val fracStr = match.groupValues[3]
        val ms = when (fracStr.length) {
            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
            3 -> fracStr.toLongOrNull() ?: 0L
            else -> 0L
        }
        val text = match.groupValues[4].trim()
        if (text.isNotEmpty()) {
            lines.add(LyricLine(timeMs = (min * 60 + sec) * 1000 + ms, text = text))
        }
    }
    return lines.sortedBy { it.timeMs }
}

private fun readEmbeddedMp4Lyrics(file: File): String {
    return runCatching {
        RandomAccessFile(file, "r").use { raf ->
            val len = raf.length()
            val moov = findMp4Box(raf, 0L, len) { it == "moov" } ?: return ""
            val udta = findMp4Box(raf, moov.dataStart, moov.end) { it == "udta" } ?: return ""
            val meta = findMp4Box(raf, udta.dataStart, udta.end) { it == "meta" } ?: return ""
            val ilst = findMp4Box(raf, meta.dataStart + 4L, meta.end) { it == "ilst" } ?: return ""
            val lyr = findMp4Box(raf, ilst.dataStart, ilst.end) { type ->
                type.length == 4 && (type[0].code and 0xFF) == 0xA9 && type.substring(1) == "lyr"
            } ?: return ""
            val dataBox = findMp4Box(raf, lyr.dataStart, lyr.end) { it == "data" } ?: return ""
            val textStart = dataBox.dataStart + 8L
            if (textStart >= dataBox.end) return ""
            val textLen = (dataBox.end - textStart).coerceAtMost(512 * 1024L).toInt()
            val bytes = ByteArray(textLen)
            raf.seek(textStart)
            raf.readFully(bytes)
            String(bytes, Charsets.UTF_8).trim('\u0000', ' ')
        }
    }.getOrDefault("")
}

private data class Mp4Box(val dataStart: Long, val end: Long)

private fun findMp4Box(raf: RandomAccessFile, start: Long, end: Long, match: (String) -> Boolean): Mp4Box? {
    var pos = start
    val header = ByteArray(8)
    while (pos + 8L <= end) {
        raf.seek(pos)
        raf.readFully(header)
        var size = ((header[0].toLong() and 0xFF) shl 24) or
            ((header[1].toLong() and 0xFF) shl 16) or
            ((header[2].toLong() and 0xFF) shl 8) or
            (header[3].toLong() and 0xFF)
        val type = String(header, 4, 4, Charsets.ISO_8859_1)
        var headerSize = 8L
        if (size == 1L) {
            if (pos + 16L > end) break
            val ext = ByteArray(8)
            raf.readFully(ext)
            size = 0L
            for (b in ext) size = (size shl 8) or (b.toLong() and 0xFF)
            headerSize = 16L
        } else if (size == 0L) {
            size = end - pos
        }
        if (size < headerSize || pos + size > end) break
        if (match(type)) return Mp4Box(pos + headerSize, pos + size)
        pos += size
    }
    return null
}

private fun readEmbeddedFlacLyrics(file: File): String {
    return runCatching {
        RandomAccessFile(file, "r").use { raf ->
            if (raf.length() < 8) return ""
            val magic = ByteArray(4)
            raf.readFully(magic)
            if (String(magic, Charsets.ISO_8859_1) != "fLaC") return ""
            var isLast = false
            while (!isLast && raf.filePointer + 4 <= raf.length()) {
                val b0 = raf.read()
                if (b0 == -1) break
                isLast = (b0 and 0x80) != 0
                val blockType = b0 and 0x7F
                val len = ((raf.read() and 0xFF) shl 16) or ((raf.read() and 0xFF) shl 8) or (raf.read() and 0xFF)
                val nextPos = raf.filePointer + len
                if (blockType == 4 && len > 8 && len < 2 * 1024 * 1024) {
                    val data = ByteArray(len)
                    raf.readFully(data)
                    var idx = 0
                    fun readLE32(): Int {
                        if (idx + 4 > data.size) return 0
                        val v = (data[idx].toInt() and 0xFF) or
                            ((data[idx + 1].toInt() and 0xFF) shl 8) or
                            ((data[idx + 2].toInt() and 0xFF) shl 16) or
                            ((data[idx + 3].toInt() and 0xFF) shl 24)
                        idx += 4
                        return v
                    }
                    val vendorLen = readLE32()
                    idx += vendorLen
                    val count = readLE32()
                    for (i in 0 until count) {
                        val cLen = readLE32()
                        if (cLen < 0 || idx + cLen > data.size) break
                        val comment = String(data, idx, cLen, Charsets.UTF_8)
                        idx += cLen
                        if (comment.startsWith("LYRICS=", ignoreCase = true) ||
                            comment.startsWith("UNSYNCEDLYRICS=", ignoreCase = true)
                        ) {
                            return comment.substringAfter("=").trim()
                        }
                    }
                    break
                }
                raf.seek(nextPos)
            }
            ""
        }
    }.getOrDefault("")
}

private fun readEmbeddedId3Lyrics(file: File): String {
    return runCatching {
        RandomAccessFile(file, "r").use { raf ->
            if (raf.length() < 10) return ""
            val header = ByteArray(10)
            raf.readFully(header)
            if (header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) {
                return ""
            }
            val major = header[3].toInt() and 0xFF
            val tagSize = ((header[6].toInt() and 0x7F) shl 21) or
                ((header[7].toInt() and 0x7F) shl 14) or
                ((header[8].toInt() and 0x7F) shl 7) or
                (header[9].toInt() and 0x7F)
            val safeSize = tagSize.coerceAtMost(2 * 1024 * 1024)
            var offset = 10L
            val end = (10L + safeSize).coerceAtMost(raf.length())

            while (offset + 10 < end) {
                raf.seek(offset)
                val fh = ByteArray(10)
                raf.readFully(fh)
                val frameId = String(fh, 0, 4, Charsets.ISO_8859_1)
                if (frameId.all { it == '\u0000' }) break

                val frameSize = if (major == 4) {
                    ((fh[4].toInt() and 0x7F) shl 21) or
                        ((fh[5].toInt() and 0x7F) shl 14) or
                        ((fh[6].toInt() and 0x7F) shl 7) or
                        (fh[7].toInt() and 0x7F)
                } else {
                    ((fh[4].toInt() and 0xFF) shl 24) or
                        ((fh[5].toInt() and 0xFF) shl 16) or
                        ((fh[6].toInt() and 0xFF) shl 8) or
                        (fh[7].toInt() and 0xFF)
                }
                if (frameSize <= 0 || offset + 10 + frameSize > end) break

                if (frameId == "USLT") {
                    val data = ByteArray(frameSize)
                    raf.readFully(data)
                    if (data.size <= 4) return ""
                    val enc = data[0].toInt() and 0xFF
                    val charset: Charset = when (enc) {
                        1, 2 -> Charsets.UTF_16
                        3 -> Charsets.UTF_8
                        else -> Charsets.ISO_8859_1
                    }
                    var idx = 4
                    if (enc == 1 || enc == 2) {
                        while (idx + 1 < data.size && !(data[idx] == 0.toByte() && data[idx + 1] == 0.toByte())) idx += 2
                        idx += 2
                    } else {
                        while (idx < data.size && data[idx] != 0.toByte()) idx++
                        idx += 1
                    }
                    if (idx < data.size) {
                        return String(data, idx, data.size - idx, charset).trim('\u0000', ' ')
                    }
                }
                offset += 10 + frameSize
            }
            ""
        }
    }.getOrDefault("")
}

fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "Unknown"
    val mb = bytes / (1024.0 * 1024.0)
    return "%.2f MB".format(mb)
}
