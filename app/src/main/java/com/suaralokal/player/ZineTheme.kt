package com.suaralokal.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil.compose.AsyncImage

private fun formatZineTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "$min:${sec.toString().padStart(2, '0')}"
}

// Tombol Zine bersudut tegas dengan bayangan outline solid
@Composable
private fun ZineButton(
    width: Dp,
    height: Dp,
    onClick: () -> Unit,
    fill: Color = Color.Transparent,
    borderColor: Color = Color(0xFF111111),
    borderWidth: Dp = 2.dp,
    hasShadow: Boolean = true,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width, height)
            .bounceClick(onClick),
        contentAlignment = Alignment.Center
    ) {
        if (hasShadow) {
            Box(
                Modifier
                    .size(width, height)
                    .offset(x = 2.dp, y = 2.dp)
                    .background(Color(0xFF111111), RoundedCornerShape(4.dp))
            )
        }
        Box(
            Modifier
                .size(width, height)
                .background(fill, RoundedCornerShape(4.dp))
                .border(borderWidth, borderColor, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun ZineTickSeekbar(progress: Float, onDrag: (Float) -> Unit, onDone: () -> Unit) {
    val drag by rememberUpdatedState(onDrag)
    val done by rememberUpdatedState(onDone)
    val pastColor = Color(0xFF9E2A2B) // Crimson ink
    val futureColor = Color(0xFF111111)
    val headColor = Color(0xFF111111)

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .pointerInput(Unit) {
                detectTapGestures {
                    drag((it.x / size.width).coerceIn(0f, 1f))
                    done()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = { done() },
                    onDragCancel = { done() }
                ) { change, _ ->
                    change.consume()
                    drag((change.position.x / size.width).coerceIn(0f, 1f))
                }
            }
    ) {
        val count = (this.size.width / 4.dp.toPx()).toInt().coerceAtLeast(10)
        val gap = this.size.width / (count - 1)
        val activeX = progress.coerceIn(0f, 1f) * this.size.width
        val centerY = this.size.height / 2f

        repeat(count) { i ->
            val x = i * gap
            val isMajor = i % 5 == 0
            val halfH = when {
                isMajor -> 10.dp.toPx()
                else -> 5.dp.toPx()
            }
            val color = if (x <= activeX) pastColor else futureColor
            val stroke = if (x <= activeX) 2.dp.toPx() else 1.dp.toPx()
            drawLine(color, Offset(x, centerY - halfH), Offset(x, centerY + halfH), stroke)
        }

        // Playhead rectangular tebal (Zine style)
        drawRect(
            color = headColor,
            topLeft = Offset(activeX - 3.dp.toPx(), centerY - 14.dp.toPx()),
            size = Size(6.dp.toPx(), 28.dp.toPx())
        )
    }
}

@Composable
fun ZineNowPlaying(
    song: Song, sourceName: String, lyrics: List<LyricLine>, isPlaying: Boolean, isFavorite: Boolean,
    isShuffle: Boolean, repeatMode: Int, positionMs: Long, durationMs: Long, synced: Boolean, activeLyricIndex: Int,
    showLyricsState: MutableState<Boolean>, showUpNextState: MutableState<Boolean>,
    npDragYState: MutableState<Float>, isNpDraggingState: MutableState<Boolean>,
    onDismiss: () -> Unit, onSeek: (Long) -> Unit, onPlayPause: () -> Unit, onPrev: () -> Unit, onNext: () -> Unit,
    onToggleFavorite: () -> Unit, onToggleShuffle: () -> Unit, onToggleRepeat: () -> Unit,
    onOpenMoreSheet: () -> Unit, onArtistClick: () -> Unit
) {
    var showLyrics by showLyricsState
    var showUpNext by showUpNextState
    var npDragY by npDragYState
    var isNpDragging by isNpDraggingState
    var seek by remember(song.id) { mutableStateOf<Float?>(null) }
    val progress = seek ?: if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val shownMs = seek?.let { (it * durationMs).toLong() } ?: positionMs
    val tnum = LocalTextStyle.current.copy(
        fontFamily = FontFamily.Monospace,
        fontFeatureSettings = "tnum"
    )
    val format = song.filePath?.substringAfterLast('.', "")?.uppercase()?.takeIf { it.length in 1..4 } ?: "AUDIO"

    val paperBg = Color(0xFFF6F4EE)
    val inkBlack = Color(0xFF111111)
    val crimsonAccent = Color(0xFF9E2A2B)

    // Efek photocopy grayscale kontras tinggi untuk album art
    val highContrastMatrix = remember {
        ColorMatrix().apply {
            setToSaturation(0f) // Grayscale
            val contrast = 1.6f
            val translate = -0.1f * 255f
            set(0, 0, contrast)
            set(1, 1, contrast)
            set(2, 2, contrast)
            set(0, 4, translate)
            set(1, 4, translate)
            set(2, 4, translate)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(paperBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { isNpDragging = true },
                    onDragEnd = { isNpDragging = false; if (npDragY > 56.dp.toPx()) onDismiss() else npDragY = 0f },
                    onDragCancel = { isNpDragging = false; npDragY = 0f },
                    onVerticalDrag = { _, d -> npDragY = (npDragY + d).coerceAtLeast(0f) }
                )
            }
    ) {
        // 1. Top bar
        Box(Modifier.fillMaxWidth().height(48.dp)) {
            Box(Modifier.align(Alignment.CenterStart)) {
                ZineButton(38.dp, 38.dp, onDismiss, hasShadow = false) {
                    ChevronDownIcon(inkBlack, 20.dp)
                }
            }
            Text(
                sourceName,
                color = inkBlack,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 92.dp)
            )
            Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ZineButton(38.dp, 38.dp, { showUpNext = true }, hasShadow = false) {
                    QueueMinimalIcon(inkBlack, 20.dp)
                }
                ZineButton(38.dp, 38.dp, onOpenMoreSheet, hasShadow = false) {
                    MoreDotsIcon(inkBlack, 20.dp)
                }
            }
        }

        // 2. Header lagu (Persis proporsi screenshot)
        Row(
            Modifier.fillMaxWidth().padding(top = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(100.dp)
                    .background(paperBg)
                    .border(2.dp, inkBlack, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                DiscIcon(inkBlack, 28.dp)
                song.albumArtUri?.let {
                    AsyncImage(
                        model = rememberArtworkRequest(it, targetSize = 100.dp),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorFilter.colorMatrix(highContrastMatrix),
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(2.dp))
                    )
                }
            }
            Column(Modifier.weight(1f).padding(start = 18.dp)) {
                Text(
                    song.title,
                    color = inkBlack,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    song.artist,
                    color = inkBlack.copy(alpha = 0.7f),
                    fontSize = 15.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp).noRippleClickable(onArtistClick)
                )
            }
        }

        // 3. Area kosong tengah (persis referensi)
        Box(Modifier.weight(1f).fillMaxWidth())

        // 4. Readout waktu besar rata tengah
        HorizontalDivider(thickness = 2.dp, color = inkBlack)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                formatZineTime(shownMs),
                color = inkBlack,
                fontSize = 46.sp,
                fontWeight = FontWeight.Black,
                style = tnum
            )
            Text(
                " / ",
                color = inkBlack,
                fontSize = 38.sp,
                fontWeight = FontWeight.Normal,
                style = tnum
            )
            Text(
                formatZineTime(durationMs),
                color = inkBlack,
                fontSize = 46.sp,
                fontWeight = FontWeight.Black,
                style = tnum
            )
        }
        HorizontalDivider(thickness = 2.dp, color = inkBlack)

        // 5. Seekbar
        Spacer(Modifier.height(18.dp))
        ZineTickSeekbar(progress, { seek = it }) {
            seek?.let { onSeek((it * durationMs).toLong()) }
            seek = null
        }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatZineTime(shownMs), color = inkBlack, fontSize = 12.sp, style = tnum)
            Text(formatZineTime(durationMs), color = inkBlack, fontSize = 12.sp, style = tnum)
        }

        // 6. Kontrol utama (Tombol-tombol presisi sesuai screenshot)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 32.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZineButton(
                width = 72.dp,
                height = 44.dp,
                onClick = onToggleShuffle,
                fill = if (isShuffle) crimsonAccent.copy(alpha = 0.15f) else Color.Transparent
            ) {
                ShuffleIcon(if (isShuffle) crimsonAccent else inkBlack, 20.dp)
            }

            ZineButton(width = 54.dp, height = 54.dp, onClick = onPrev) {
                PrevFillIcon(inkBlack, 24.dp)
            }

            ZineButton(
                width = 78.dp,
                height = 78.dp,
                onClick = onPlayPause,
                fill = crimsonAccent
            ) {
                if (isPlaying) PauseFillIcon(paperBg, 30.dp) else PlayFillIcon(paperBg, 30.dp)
            }

            ZineButton(width = 54.dp, height = 54.dp, onClick = onNext) {
                NextFillIcon(inkBlack, 24.dp)
            }

            ZineButton(
                width = 54.dp,
                height = 44.dp,
                onClick = onToggleRepeat,
                fill = if (repeatMode != Player.REPEAT_MODE_OFF) crimsonAccent.copy(alpha = 0.15f) else Color.Transparent
            ) {
                RepeatIcon(if (repeatMode != Player.REPEAT_MODE_OFF) crimsonAccent else inkBlack, 22.dp, repeatMode == Player.REPEAT_MODE_ONE)
            }
        }

        // 7. Status bar bawah (Kotak outline horizontal)
        Row(
            Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZineButton(width = 66.dp, height = 36.dp, onClick = onToggleFavorite, fill = Color.Transparent) {
                HeartOutlineIcon(if (isFavorite) crimsonAccent else inkBlack, isFavorite, 18.dp)
            }

            Box(
                Modifier
                    .width(58.dp)
                    .height(36.dp)
                    .background(Color.Transparent, RoundedCornerShape(4.dp))
                    .border(2.dp, inkBlack, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    format,
                    color = inkBlack,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            ZineButton(width = 66.dp, height = 36.dp, onClick = { showLyrics = !showLyrics }) {
                LyricsMinimalIcon(inkBlack, 18.dp)
            }
        }
    }
}
