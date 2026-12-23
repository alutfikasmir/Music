package com.suaralokal.player

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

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
        if (!current.add(songId)) {
            current.remove(songId)
        }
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
        val trimmed = list.take(50)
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
            for (j in 0 until idsArr.length()) {
                ids.add(idsArr.optLong(j))
            }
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

    fun createPlaylist(context: Context, name: String): List<CustomPlaylist> {
        val current = getPlaylists(context).toMutableList()
        current.add(
            CustomPlaylist(
                id = System.currentTimeMillis().toString(),
                name = name.trim(),
                songIds = emptyList()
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

fun loadLrcLyrics(audioPath: String?): List<LyricLine> {
    if (audioPath.isNullOrBlank()) return emptyList()
    val audioFile = File(audioPath)
    val lrcFile = File(audioFile.parent, "${audioFile.nameWithoutExtension}.lrc")
    if (!lrcFile.exists() || !lrcFile.canRead()) return emptyList()

    val regex = Regex("""\[(\d{2}):(\d{2})(?:\.(\d{2,3}))?](.*)""")
    val lines = mutableListOf<LyricLine>()

    runCatching {
        lrcFile.readLines().forEach { line ->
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
    }
    return lines.sortedBy { it.timeMs }
}

fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
