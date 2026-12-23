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

object LocalStore {
    private const val PREF_NAME = "suaralokal_prefs"
    private const val KEY_FAVORITES = "favorites"
    private const val KEY_RECENT = "recently_played"
    private const val KEY_PLAYLISTS = "custom_playlists"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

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
            sb.append("#EXTINF:$sec,${s.artist} - ${s.title}\n")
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

        // Parse M3U / M3U8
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

fun buildTodayMixes(songs: List<Song>): List<MixPlaylist> {
    if (songs.isEmpty()) return emptyList()
    val daySeed = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    val mixes = mutableListOf<MixPlaylist>()

    val dailyPick = songs.shuffled(Random(daySeed)).take(20)
    mixes.add(MixPlaylist("mix_daily", "Daily Mix", "${dailyPick.size} tracks", dailyPick))

    val byArtist = songs.groupBy { it.artist }
        .filterKeys { it != "Unknown Artist" }
        .entries
        .sortedByDescending { it.value.size }

    byArtist.take(3).forEachIndexed { idx, entry ->
        val mixSongs = entry.value.shuffled(Random(daySeed + idx + 1))
        mixes.add(MixPlaylist("mix_artist_$idx", "${entry.key} Mix", "${mixSongs.size} tracks", mixSongs))
    }

    val lateNight = songs.shuffled(Random(daySeed + 99)).take(18)
    mixes.add(MixPlaylist("mix_focus", "Chill & Focus", "${lateNight.size} tracks", lateNight))
    return mixes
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

    // 1. Check sidecar .lrc file first
    val lrcFile = File(audioFile.parent, "${audioFile.nameWithoutExtension}.lrc")
    if (lrcFile.exists() && lrcFile.canRead()) {
        val sidecar = parseLrcText(runCatching { lrcFile.readText() }.getOrDefault(""))
        if (sidecar.isNotEmpty()) return sidecar
    }

    // 2. Fallback: scan embedded ID3v2 USLT lyrics inside the audio file
    val embedded = readEmbeddedId3Lyrics(audioFile)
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

private fun readEmbeddedId3Lyrics(file: File): String {
    if (!file.exists() || !file.canRead()) return ""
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
                    var idx = 4 // skip encoding + 3-byte lang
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
