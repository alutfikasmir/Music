package com.suaralokal.player

import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.Equalizer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object EqualizerController {
    private var equalizer: Equalizer? = null
    private var attachedSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    var isEnabled: Boolean = false
        private set

    fun attachToSession(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId <= 0) return
        if (sessionId == attachedSessionId && equalizer != null) return
        runCatching {
            equalizer?.release()
            equalizer = Equalizer(0, sessionId).apply {
                enabled = isEnabled
            }
            attachedSessionId = sessionId
        }
    }

    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
        runCatching { equalizer?.enabled = enabled }
    }

    fun getBandCount(): Int = runCatching { equalizer?.numberOfBands?.toInt() ?: 0 }.getOrDefault(0)

    fun getBandLevelRange(): Pair<Short, Short> = runCatching {
        val r = equalizer?.bandLevelRange
        if (r != null && r.size >= 2) Pair(r[0], r[1]) else Pair((-1500).toShort(), 1500.toShort())
    }.getOrDefault(Pair((-1500).toShort(), 1500.toShort()))

    fun getCenterFreqHz(band: Short): Int = runCatching {
        (equalizer?.getCenterFreq(band) ?: 0) / 1000
    }.getOrDefault(0)

    fun getBandLevel(band: Short): Short = runCatching {
        equalizer?.getBandLevel(band) ?: 0.toShort()
    }.getOrDefault(0.toShort())

    fun setBandLevel(band: Short, level: Short) {
        runCatching { equalizer?.setBandLevel(band, level) }
    }

    fun getPresets(): List<String> = runCatching {
        val eq = equalizer ?: return@runCatching emptyList()
        (0 until eq.numberOfPresets).map { eq.getPresetName(it.toShort()) }
    }.getOrDefault(emptyList())

    fun usePreset(preset: Short) {
        runCatching { equalizer?.usePreset(preset) }
    }

    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
        attachedSessionId = C.AUDIO_SESSION_ID_UNSET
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
    private var crossfadeStartMs = 0L
    private var crossfadeDurationMs = 0L

    private fun buildCleanPlayer(handleAudioFocus: Boolean): ExoPlayer {
        return ExoPlayer.Builder(this)
            .setAudioAttributes(musicAudioAttributes, handleAudioFocus)
            .setHandleAudioBecomingNoisy(handleAudioFocus)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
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
                if (isCrossfading) cancelCrossfade()
                if (activePlayer.volume != 1f) activePlayer.volume = 1f
                stopCrossfadeLoop()
            }
        }
    }

    private val sessionListener = object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            EqualizerController.attachToSession(audioSessionId)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                startCrossfadeLoop()
            } else {
                if (isCrossfading && activePlayer.playbackState != Player.STATE_ENDED) {
                    cancelCrossfade()
                }
                if (!isCrossfading) {
                    stopCrossfadeLoop()
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (!isCrossfading) {
                activePlayer.volume = 1f
            }
        }
    }

    private val crossfadeRunnable = object : Runnable {
        override fun run() {
            val sec = CrossfadeConfig.seconds
            if (sec <= 0) {
                if (isCrossfading) cancelCrossfade()
                if (activePlayer.volume != 1f) activePlayer.volume = 1f
                stopCrossfadeLoop()
                return
            }

            if (isCrossfading) {
                // Jika lagu lama sudah habis lebih dulu, langsung swap ke lagu baru
                if (!activePlayer.isPlaying && activePlayer.playbackState == Player.STATE_ENDED) {
                    finishCrossfadeSwap()
                    if (activePlayer.isPlaying) {
                        handler.postDelayed(this, 150)
                    } else {
                        stopCrossfadeLoop()
                    }
                    return
                }
                if (!activePlayer.isPlaying) {
                    cancelCrossfade()
                    stopCrossfadeLoop()
                    return
                }

                // Tunggu sampai standbyPlayer benar-benar siap & berbunyi agar tidak ada sendakan volume
                if (!isFadeClockStarted) {
                    if (standbyPlayer.playbackState == Player.STATE_READY && standbyPlayer.isPlaying) {
                        isFadeClockStarted = true
                        crossfadeStartMs = SystemClock.elapsedRealtime()
                    } else {
                        activePlayer.volume = 1f
                        standbyPlayer.volume = 0f
                        handler.postDelayed(this, 16)
                        return
                    }
                }

                val elapsed = SystemClock.elapsedRealtime() - crossfadeStartMs
                val t = (elapsed.toFloat() / crossfadeDurationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                // Kurva equal-power (sin/cos) agar loudness tetap rata di titik tengah crossfade
                val angle = t * (PI / 2.0)
                activePlayer.volume = cos(angle).toFloat().coerceIn(0f, 1f)
                standbyPlayer.volume = sin(angle).toFloat().coerceIn(0f, 1f)

                if (t >= 1f) {
                    finishCrossfadeSwap()
                    handler.postDelayed(this, 150)
                    return
                }
                handler.postDelayed(this, 16)
                return
            }

            if (!activePlayer.isPlaying) {
                stopCrossfadeLoop()
                return
            }

            val dur = activePlayer.duration
            val pos = activePlayer.currentPosition
            val hasNext = activePlayer.hasNextMediaItem()
            val validDuration = dur != C.TIME_UNSET && dur > 2000L

            if (hasNext && validDuration && activePlayer.repeatMode != Player.REPEAT_MODE_ONE) {
                val fadeMs = (sec * 1000L).coerceAtMost(dur / 2L)
                if (fadeMs > 300L && pos >= (dur - fadeMs)) {
                    startCrossfade(fadeMs)
                    handler.postDelayed(this, 16)
                    return
                }
            }
            handler.postDelayed(this, 150)
        }
    }

    private fun startCrossfade(fadeMs: Long) {
        val nextIndex = activePlayer.nextMediaItemIndex
        val totalItems = activePlayer.mediaItemCount
        if (nextIndex == C.INDEX_UNSET || totalItems == 0) return

        val allItems = MutableList(totalItems) { i -> activePlayer.getMediaItemAt(i) }
        val nextQueue = if (activePlayer.repeatMode == Player.REPEAT_MODE_ALL) {
            allItems
        } else {
            allItems.subList(nextIndex, totalItems)
        }
        val startIndex = if (activePlayer.repeatMode == Player.REPEAT_MODE_ALL) nextIndex else 0
        if (nextQueue.isEmpty()) return

        isCrossfading = true
        isFadeClockStarted = false
        crossfadeStartMs = 0L
        crossfadeDurationMs = fadeMs

        standbyPlayer.stop()
        standbyPlayer.clearMediaItems()
        standbyPlayer.setMediaItems(nextQueue, startIndex, 0L)
        standbyPlayer.repeatMode = activePlayer.repeatMode
        standbyPlayer.shuffleModeEnabled = activePlayer.shuffleModeEnabled
        standbyPlayer.playbackParameters = activePlayer.playbackParameters
        standbyPlayer.volume = 0f
        standbyPlayer.prepare()
        standbyPlayer.play()
    }

    private fun finishCrossfadeSwap() {
        isCrossfading = false
        isFadeClockStarted = false
        val oldActive = activePlayer
        val newActive = standbyPlayer

        oldActive.removeListener(sessionListener)
        // Pastikan volume lagu lama 0 sebelum dilepas agar tidak ada pop/sendakan
        oldActive.volume = 0f

        // 1. Transfer audio focus & pasang player baru ke MediaSession LEBIH DULU
        // supaya MediaSessionService tidak pernah memancarkan STATE_IDLE / queue kosong ke XOS 16
        oldActive.setAudioAttributes(musicAudioAttributes, false)
        newActive.setAudioAttributes(musicAudioAttributes, true)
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
        oldActive.volume = 1f

        // 3. Sinkronkan equalizer ke sesi audio player baru
        EqualizerController.attachToSession(newActive.audioSessionId)
    }

    private fun cancelCrossfade() {
        isCrossfading = false
        isFadeClockStarted = false
        standbyPlayer.stop()
        standbyPlayer.clearMediaItems()
        standbyPlayer.volume = 1f
        activePlayer.volume = 1f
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
        EqualizerController.attachToSession(activePlayer.audioSessionId)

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
