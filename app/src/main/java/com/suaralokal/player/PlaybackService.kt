package com.suaralokal.player

import android.media.audiofx.Equalizer
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

object EqualizerController {
    private var equalizer: Equalizer? = null
    var isEnabled: Boolean = false
        private set

    fun attach(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) return
        release()
        runCatching {
            equalizer = Equalizer(0, audioSessionId).apply {
                enabled = isEnabled
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
        runCatching {
            equalizer?.enabled = enabled
        }
    }

    fun getBandCount(): Int = runCatching { equalizer?.numberOfBands?.toInt() ?: 0 }.getOrDefault(0)

    fun getBandLevelRange(): Pair<Short, Short> {
        val range = runCatching { equalizer?.bandLevelRange }.getOrNull()
        return if (range != null && range.size >= 2) {
            Pair(range[0], range[1])
        } else {
            Pair((-1500).toShort(), 1500.toShort())
        }
    }

    fun getCenterFreqHz(band: Short): Int =
        runCatching { (equalizer?.getCenterFreq(band) ?: 0) / 1000 }.getOrDefault(0)

    fun getBandLevel(band: Short): Short =
        runCatching { equalizer?.getBandLevel(band) ?: 0 }.getOrDefault(0)

    fun setBandLevel(band: Short, level: Short) {
        runCatching { equalizer?.setBandLevel(band, level) }
    }

    fun getPresets(): List<String> {
        val count = runCatching { equalizer?.numberOfPresets?.toInt() ?: 0 }.getOrDefault(0)
        return (0 until count).map { idx ->
            runCatching { equalizer?.getPresetName(idx.toShort()) ?: "Preset $idx" }
                .getOrDefault("Preset $idx")
        }
    }

    fun usePreset(index: Short) {
        runCatching { equalizer?.usePreset(index) }
    }

    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
    }
}

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        EqualizerController.attach(player.audioSessionId)
        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        EqualizerController.release()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
