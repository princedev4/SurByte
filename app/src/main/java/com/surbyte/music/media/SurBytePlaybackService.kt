package com.surbyte.music.media

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.surbyte.music.MainActivity
import com.surbyte.music.data.PrefsStore
import com.surbyte.music.model.EqPreset
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Single authoritative AndroidX Media3 foreground playback service for SurByte.
 * Handles:
 * - Screen-off playback with WAKE_MODE_NETWORK (CPU/Wi-Fi stay active safely while playing)
 * - Lock-screen media card & ongoing notification with Play/Pause/Next/Previous + artwork
 * - Notification tap-to-reopen directly into SurByte Now Playing
 * - Bluetooth AVRCP, wired headset buttons & car audio steering-wheel commands via MediaSession
 * - Audio focus handling (phone calls / other apps) & headphone unplug (becoming noisy)
 * - Real hardware Android DSP Equalizer / BassBoost / Virtualizer attached to audioSessionId
 */
class SurBytePlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val audioFx = AudioFxController()

    companion object {
        const val EXTRA_OPEN_NOW_PLAYING = "com.surbyte.music.OPEN_NOW_PLAYING"

        @Volatile
        var fxController: AudioFxController? = null

        @Volatile
        var playerRef: ExoPlayer? = null

        @Volatile
        var activeAudioFormatSummary: String = "Auto"

        private val mainHandler = Handler(Looper.getMainLooper())
        private var sleepRunnable: Runnable? = null

        @Volatile
        var sleepEndsAtElapsedMs: Long = 0L

        @Volatile
        var sleepStopAfterTrack: Boolean = false

        fun scheduleSleepTimer(minutes: Int) {
            cancelSleepTimer()
            if (minutes <= 0) return
            val delayMs = minutes * 60_000L
            sleepEndsAtElapsedMs = SystemClock.elapsedRealtime() + delayMs
            sleepStopAfterTrack = false
            val r = Runnable {
                sleepEndsAtElapsedMs = 0L
                sleepRunnable = null
                playerRef?.pause()
            }
            sleepRunnable = r
            mainHandler.postDelayed(r, delayMs)
        }

        fun setStopAfterTrack(enabled: Boolean) {
            cancelSleepTimer()
            sleepStopAfterTrack = enabled
        }

        fun cancelSleepTimer() {
            sleepRunnable?.let { mainHandler.removeCallbacks(it) }
            sleepRunnable = null
            sleepEndsAtElapsedMs = 0L
            sleepStopAfterTrack = false
        }

        fun remainingSleepSeconds(): Int {
            val end = sleepEndsAtElapsedMs
            if (end <= 0L) return 0
            return ((end - SystemClock.elapsedRealtime()) / 1000L).toInt().coerceAtLeast(0)
        }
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
            .setUserAgent("SurByte/2.1 (Android; Media3)")

        // Smooth 15–50s streaming buffer eliminates crackle/underruns during screen-off playback
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 50_000, 2_000, 4_000)
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true) // Auto-pause on headphone/Bluetooth disconnect
            .setWakeMode(C.WAKE_MODE_NETWORK)     // Keep streaming reliably when screen is off
            .build()

        player.volume = 0.94f
        player.pauseAtEndOfMediaItems = false // Gapless queue transitions
        playerRef = player

        val prefs = PrefsStore(this).loadSettings()
        player.skipSilenceEnabled = prefs.skipSilence

        audioFx.attach(player.audioSessionId)
        audioFx.apply(
            eqEnabled = prefs.eqEnabled,
            preset = EqPreset.fromId(prefs.eqPreset),
            bassStrength = prefs.bassBoostStrength,
            virtualizerStrength = prefs.virtualizerStrength,
            reverbPreset = prefs.reverbPreset.toShort(),
        )
        fxController = audioFx

        player.addAnalyticsListener(object : AnalyticsListener {
            override fun onAudioInputFormatChanged(
                eventTime: AnalyticsListener.EventTime,
                format: Format,
                decoderReuseEvaluation: androidx.media3.exoplayer.DecoderReuseEvaluation?,
            ) {
                val codec = format.sampleMimeType?.substringAfter("/")?.uppercase() ?: "AUDIO"
                val sr = if (format.sampleRate > 0) "${format.sampleRate / 1000f}kHz" else ""
                val br = if (format.bitrate > 0) "${format.bitrate / 1000}kbps" else ""
                val ch = if (format.channelCount == 2) "Stereo" else if (format.channelCount == 1) "Mono" else ""
                activeAudioFormatSummary = listOf(codec, br, sr, ch).filter { it.isNotBlank() }.joinToString(" • ")
                    .ifBlank { "Audio Stream" }
            }
        })

        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (sleepStopAfterTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    sleepStopAfterTrack = false
                    player.pause()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && sleepStopAfterTrack) {
                    sleepStopAfterTrack = false
                    player.pause()
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != 0) {
                    audioFx.attach(audioSessionId)
                    val s = PrefsStore(this@SurBytePlaybackService).loadSettings()
                    audioFx.apply(
                        eqEnabled = s.eqEnabled,
                        preset = EqPreset.fromId(s.eqPreset),
                        bassStrength = s.bassBoostStrength,
                        virtualizerStrength = s.virtualizerStrength,
                        reverbPreset = s.reverbPreset.toShort(),
                    )
                }
            }
        })

        // Tapping the lock-screen card or notification reopens SurByte straight to Now Playing
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_NOW_PLAYING, true)
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = mediaSession?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0 || p.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
        // When actively playing, keep the foreground service running so lock-screen & Bluetooth stay alive
    }

    override fun onDestroy() {
        cancelSleepTimer()
        playerRef = null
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
