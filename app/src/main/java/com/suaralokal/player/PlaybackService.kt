package com.suaralokal.player

import android.app.PendingIntent
import android.content.Intent
import android.media.AudioManager
import android.media.audiofx.Equalizer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object EqualizerController {
    // Satu Equalizer per audio session (satu per player), dipasang sekali di awal
    // supaya tidak ada efek audio yang dibuat ulang saat lagu sedang berbunyi.
    private val equalizers = LinkedHashMap<Int, Equalizer>()
    var isEnabled: Boolean = false
        private set

    private val primary: Equalizer? get() = equalizers.values.firstOrNull()

    fun attachToSession(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId <= 0) return
        if (equalizers.containsKey(sessionId)) return
        runCatching {
            val source = primary
            val eq = Equalizer(0, sessionId)
            if (source != null) {
                for (b in 0 until source.numberOfBands) {
                    eq.setBandLevel(b.toShort(), source.getBandLevel(b.toShort()))
                }
            }
            eq.enabled = isEnabled
            equalizers[sessionId] = eq
        }
    }

    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
        equalizers.values.forEach { runCatching { it.enabled = enabled } }
    }

    fun getBandCount(): Int = runCatching { primary?.numberOfBands?.toInt() ?: 0 }.getOrDefault(0)

    fun getBandLevelRange(): Pair<Short, Short> = runCatching {
        val r = primary?.bandLevelRange
        if (r != null && r.size >= 2) Pair(r[0], r[1]) else Pair((-1500).toShort(), 1500.toShort())
    }.getOrDefault(Pair((-1500).toShort(), 1500.toShort()))

    fun getCenterFreqHz(band: Short): Int = runCatching {
        (primary?.getCenterFreq(band) ?: 0) / 1000
    }.getOrDefault(0)

    fun getBandLevel(band: Short): Short = runCatching {
        primary?.getBandLevel(band) ?: 0.toShort()
    }.getOrDefault(0.toShort())

    fun setBandLevel(band: Short, level: Short) {
        equalizers.values.forEach { runCatching { it.setBandLevel(band, level) } }
    }

    fun getPresets(): List<String> = runCatching {
        val eq = primary ?: return@runCatching emptyList<String>()
        (0 until eq.numberOfPresets).map { eq.getPresetName(it.toShort()) }
    }.getOrDefault(emptyList())

    fun usePreset(preset: Short) {
        equalizers.values.forEach { runCatching { it.usePreset(preset) } }
    }

    fun release() {
        equalizers.values.forEach { runCatching { it.release() } }
        equalizers.clear()
    }
}

object CrossfadeConfig {
    @Volatile
    var onChanged: (() -> Unit)? = null

    @Volatile
    var seconds: Int = 0
        set(value) {
            field = value
            onChanged?.invoke()
        }
}

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val NOTIFICATION_CHANNEL_ID = "suaralokal_playback_channel"
        private const val PRELOAD_MS = 5000L   // lagu berikutnya disiapkan sekian ms sebelum fade
        private const val END_MARGIN_MS = 250L // fade selesai sedikit sebelum lagu lama habis
        private const val MIN_FADE_MS = 500L
    }

    private var mediaSession: MediaSession? = null
    private lateinit var activePlayer: ExoPlayer
    private lateinit var standbyPlayer: ExoPlayer

    private val musicAudioAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
    }

    private val handler = Handler(Looper.getMainLooper())
    private var isCrossfading = false
    private var isFadeClockStarted = false
    private var isCrossfadeLoopRunning = false
    private var preparedIndex = C.INDEX_UNSET
    private var fadeStartPosMs = 0L
    private var fadeEndPosMs = 0L

    private fun buildCleanPlayer(handleAudioFocus: Boolean): ExoPlayer {
        return ExoPlayer.Builder(this)
            .setAudioAttributes(musicAudioAttributes, handleAudioFocus)
            .setHandleAudioBecomingNoisy(handleAudioFocus)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
            .also { player ->
                // ID sesi tetap, agar equalizer bisa dipasang sebelum player berbunyi
                val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
                val sessionId = audioManager.generateAudioSessionId()
                if (sessionId > 0) {
                    player.audioSessionId = sessionId
                    EqualizerController.attachToSession(sessionId)
                }
            }
    }

    private fun startCrossfadeLoop() {
        if (isCrossfadeLoopRunning) return
        if (CrossfadeConfig.seconds <= 0) return
        if (!activePlayer.isPlaying && !isCrossfading) return
        isCrossfadeLoopRunning = true
        handler.post(crossfadeRunnable)
    }

    private fun stopCrossfadeLoop() {
        isCrossfadeLoopRunning = false
        handler.removeCallbacks(crossfadeRunnable)
    }

    private fun syncCrossfadeLoop() {
        handler.post {
            if (!::activePlayer.isInitialized) return@post
            if (CrossfadeConfig.seconds > 0 && (activePlayer.isPlaying || isCrossfading)) {
                startCrossfadeLoop()
            } else {
                cancelCrossfade()
                stopCrossfadeLoop()
            }
        }
    }

    private val sessionListener = object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            EqualizerController.attachToSession(audioSessionId)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (activePlayer.isPlaying) {
                startCrossfadeLoop()
            } else if (!isCrossfading) {
                stopCrossfadeLoop()
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (playWhenReady || !isCrossfading) return
            if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
                // Lagu lama sudah habis: lanjutkan dengan player baru
                finishCrossfadeSwap()
            } else {
                cancelCrossfade()
            }
        }

        // Seek / next / prev / ubah antrean membatalkan fade dan lagu yang sudah disiapkan
        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            if (reason == Player.DISCONTINUITY_REASON_SEEK) cancelCrossfade()
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) cancelCrossfade()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            cancelCrossfade()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            cancelCrossfade()
        }
    }

    private val crossfadeRunnable = object : Runnable {
        override fun run() {
            val sec = CrossfadeConfig.seconds
            if (sec <= 0) {
                cancelCrossfade()
                stopCrossfadeLoop()
                return
            }

            if (isCrossfading) {
                updateCrossfade()
                if (isCrossfadeLoopRunning) handler.postDelayed(this, 16)
                return
            }

            if (!activePlayer.isPlaying) {
                stopCrossfadeLoop()
                return
            }

            var nextDelay = 150L
            val dur = activePlayer.duration
            val nextIndex = activePlayer.nextMediaItemIndex

            if (nextIndex != C.INDEX_UNSET && dur != C.TIME_UNSET && dur > 2000L &&
                activePlayer.repeatMode != Player.REPEAT_MODE_ONE
            ) {
                val fadeMs = (sec * 1000L).coerceAtMost(dur / 2L)
                val remaining = dur - activePlayer.currentPosition

                if (remaining <= fadeMs + END_MARGIN_MS + PRELOAD_MS && preparedIndex != nextIndex) {
                    prepareStandby(nextIndex)
                }
                if (remaining <= fadeMs + END_MARGIN_MS &&
                    remaining > END_MARGIN_MS + MIN_FADE_MS &&
                    preparedIndex == nextIndex &&
                    standbyPlayer.playbackState == Player.STATE_READY
                ) {
                    startCrossfade()
                    nextDelay = 16L
                }
            }
            handler.postDelayed(this, nextDelay)
        }
    }

    // Siapkan lagu berikutnya lebih awal (diam, belum diputar) supaya mulai tanpa jeda
    private fun prepareStandby(nextIndex: Int) {
        // Antrean disalin utuh agar tombol Prev dan indeks antrean di UI tetap cocok
        val items = List(activePlayer.mediaItemCount) { activePlayer.getMediaItemAt(it) }

        standbyPlayer.stop()
        standbyPlayer.playWhenReady = false
        standbyPlayer.volume = 0f
        standbyPlayer.setMediaItems(items, nextIndex, 0L)
        standbyPlayer.repeatMode = activePlayer.repeatMode
        standbyPlayer.shuffleModeEnabled = activePlayer.shuffleModeEnabled
        standbyPlayer.playbackParameters = activePlayer.playbackParameters
        standbyPlayer.prepare()
        preparedIndex = nextIndex
    }

    private fun startCrossfade() {
        isCrossfading = true
        isFadeClockStarted = false
        // Cegah player lama lompat sendiri ke lagu berikutnya (penyebab suara dobel)
        activePlayer.pauseAtEndOfMediaItems = true
        standbyPlayer.play()
    }

    private fun updateCrossfade() {
        if (!activePlayer.isPlaying) {
            // Buffering sesaat cukup ditunggu; pause / kehilangan audio focus membatalkan fade
            if (!activePlayer.playWhenReady ||
                activePlayer.playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE
            ) {
                cancelCrossfade()
                stopCrossfadeLoop()
            }
            return
        }

        val pos = activePlayer.currentPosition
        if (!isFadeClockStarted) {
            // Fade baru dihitung setelah lagu baru benar-benar berbunyi
            if (!standbyPlayer.isPlaying || standbyPlayer.currentPosition <= 0L) return
            isFadeClockStarted = true
            fadeStartPosMs = pos
            fadeEndPosMs = (activePlayer.duration - END_MARGIN_MS).coerceAtLeast(pos + 1L)
        }

        // Progres mengikuti posisi audio lagu lama, bukan jam sistem
        val t = ((pos - fadeStartPosMs).toFloat() / (fadeEndPosMs - fadeStartPosMs)).coerceIn(0f, 1f)
        // Kurva equal-power agar loudness tetap rata di tengah crossfade
        val angle = t * (PI / 2.0)
        activePlayer.volume = cos(angle).toFloat().coerceIn(0f, 1f)
        standbyPlayer.volume = sin(angle).toFloat().coerceIn(0f, 1f)

        if (t >= 1f) finishCrossfadeSwap()
    }

    private fun finishCrossfadeSwap() {
        isCrossfading = false
        isFadeClockStarted = false
        preparedIndex = C.INDEX_UNSET
        val oldActive = activePlayer
        val newActive = standbyPlayer

        oldActive.removeListener(sessionListener)
        oldActive.volume = 0f

        // 1. Pindahkan audio focus & penanganan headset dicabut ke player baru
        oldActive.setAudioAttributes(musicAudioAttributes, false)
        oldActive.setHandleAudioBecomingNoisy(false)
        newActive.setAudioAttributes(musicAudioAttributes, true)
        newActive.setHandleAudioBecomingNoisy(true)
        newActive.volume = 1f
        newActive.addListener(sessionListener)

        activePlayer = newActive
        standbyPlayer = oldActive
        mediaSession?.let { session ->
            session.player = activePlayer
            // Paksa XOS 16 menimpa notifikasi pada NOTIFICATION_ID yang sama
            onUpdateNotification(session, true)
        }

        // 2. Baru hentikan & bersihkan player lama setelah sesi benar-benar pindah
        oldActive.stop()
        oldActive.clearMediaItems()
        oldActive.pauseAtEndOfMediaItems = false
        oldActive.volume = 1f

        startCrossfadeLoop()
    }

    private fun cancelCrossfade() {
        if (!isCrossfading && preparedIndex == C.INDEX_UNSET) return
        isCrossfading = false
        isFadeClockStarted = false
        preparedIndex = C.INDEX_UNSET
        activePlayer.pauseAtEndOfMediaItems = false
        activePlayer.volume = 1f
        standbyPlayer.stop()
        standbyPlayer.clearMediaItems()
    }

    override fun onCreate() {
        super.onCreate()
        CrossfadeConfig.seconds = LocalStore.getCrossfadeSeconds(this)

        // Kunci satu Notification ID tetap agar XOS 16 selalu menimpa kartu media yang sama
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setNotificationId(NOTIFICATION_ID)
                .setChannelId(NOTIFICATION_CHANNEL_ID)
                .build()
        )

        activePlayer = buildCleanPlayer(handleAudioFocus = true)
        standbyPlayer = buildCleanPlayer(handleAudioFocus = false)

        activePlayer.addListener(sessionListener)

        val sessionIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, activePlayer)
            .setSessionActivity(sessionIntent)
            .build()

        CrossfadeConfig.onChanged = { syncCrossfadeLoop() }
        syncCrossfadeLoop()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        CrossfadeConfig.onChanged = null
        stopCrossfadeLoop()
        handler.removeCallbacksAndMessages(null)
        activePlayer.removeListener(sessionListener)
        standbyPlayer.removeListener(sessionListener)
        EqualizerController.release()
        mediaSession?.run {
            release()
            mediaSession = null
        }
        activePlayer.release()
        standbyPlayer.release()
        super.onDestroy()
    }
}
