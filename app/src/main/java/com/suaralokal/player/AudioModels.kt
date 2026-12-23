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
    data class FolderGroup(val name: String, val path: String, val songs: List<Song>)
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


