package com.suaralokal.player

import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.Equalizer
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

object EqualizerController {
    private var equalizer: Equalizer? = null
    var isEnabled: Boolean = false
        private set

    fun attachToSession(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId <= 0) return
        runCatching {
            equalizer?.release()
            equalizer = Equalizer(0, sessionId).apply {
                enabled = isEnabled
            }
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
    }
}

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()

        // Audio asli tanpa kompresi / limiter / normalisasi tambahan
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        EqualizerController.attachToSession(player.audioSessionId)
        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                EqualizerController.attachToSession(audioSessionId)
            }
        })

        val sessionIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        EqualizerController.release()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
