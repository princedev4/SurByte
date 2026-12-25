package com.surbyte.music.media

import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.surbyte.music.data.PrefsStore
import com.surbyte.music.model.EqPreset
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class SurBytePlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val audioFx = AudioFxController()

    companion object {
        @Volatile
        var fxController: AudioFxController? = null
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        val httpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        val dataSourceFactory = OkHttpDataSource.Factory(httpClient)
            .setUserAgent("SurByte/2.0 (Android; Media3)")

        // Large smooth buffer eliminates stuttering & audio crackle on streaming tracks
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000, // min buffer
                50_000, // max buffer
                2_000,  // playback start buffer
                4_000,  // rebuffer threshold
            )
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        // Pure clean gain with gentle headroom on phone speakers to prevent clipping
        player.volume = 0.94f

        val prefs = PrefsStore(this).loadSettings()
        player.skipSilenceEnabled = prefs.skipSilence

        audioFx.attach(player.audioSessionId)
        audioFx.apply(
            eqEnabled = prefs.eqEnabled,
            preset = EqPreset.fromId(prefs.eqPreset),
            bassStrength = prefs.bassBoostStrength,
            virtualizerStrength = prefs.virtualizerStrength,
        )
        fxController = audioFx

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != 0) {
                    audioFx.attach(audioSessionId)
                    val s = PrefsStore(this@SurBytePlaybackService).loadSettings()
                    audioFx.apply(
                        eqEnabled = s.eqEnabled,
                        preset = EqPreset.fromId(s.eqPreset),
                        bassStrength = s.bassBoostStrength,
                        virtualizerStrength = s.virtualizerStrength,
                    )
                }
            }
        })

        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        fxController = null
        audioFx.release()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
