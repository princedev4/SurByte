package com.surbyte.music.media

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import com.surbyte.music.model.EqPreset

/**
 * REAL Android hardware DSP Audio Effects controller attached directly to
 * ExoPlayer's audioSessionId.
 *
 * Notice: When EQ is disabled / Flat and BassBoost/Virtualizer are 0, effects
 * are cleanly bypassed so audio stays 100% pure and distortion-free!
 */
class AudioFxController {
    private var sessionId: Int = 0
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var reverb: PresetReverb? = null

    fun attach(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == sessionId) return
        release()
        sessionId = audioSessionId
        runCatching { equalizer = Equalizer(0, audioSessionId).apply { enabled = false } }
        runCatching { bassBoost = BassBoost(0, audioSessionId).apply { enabled = false } }
        runCatching {
            @Suppress("DEPRECATION")
            virtualizer = Virtualizer(0, audioSessionId).apply { enabled = false }
        }
        runCatching { reverb = PresetReverb(0, audioSessionId).apply { enabled = false } }
    }

    fun apply(
        eqEnabled: Boolean,
        preset: EqPreset,
        bassStrength: Int,
        virtualizerStrength: Int,
        reverbPreset: Short = PresetReverb.PRESET_NONE,
    ) {
        val eq = equalizer
        if (eq != null) {
            runCatching {
                val shouldEnable = eqEnabled && preset != EqPreset.FLAT
                eq.enabled = shouldEnable
                if (shouldEnable) {
                    val bands = eq.numberOfBands.toInt()
                    val minMb = eq.bandLevelRange[0].toInt()
                    val maxMb = eq.bandLevelRange[1].toInt()
                    for (b in 0 until bands) {
                        val srcIdx = ((b.toFloat() / maxOf(1, bands - 1)) * (preset.bandsMb.size - 1)).toInt()
                        val target = preset.bandsMb[srcIdx].coerceIn(minMb, maxMb).toShort()
                        eq.setBandLevel(b.toShort(), target)
                    }
                }
            }
        }

        val bb = bassBoost
        if (bb != null) {
            runCatching {
                val clamped = bassStrength.coerceIn(0, 1000)
                bb.enabled = clamped > 0
                if (clamped > 0 && bb.strengthSupported) {
                    bb.setStrength(clamped.toShort())
                }
            }
        }

        val virt = virtualizer
        if (virt != null) {
            runCatching {
                val clamped = virtualizerStrength.coerceIn(0, 1000)
                virt.enabled = clamped > 0
                if (clamped > 0 && virt.strengthSupported) {
                    virt.setStrength(clamped.toShort())
                }
            }
        }

        val rev = reverb
        if (rev != null) {
            runCatching {
                rev.enabled = reverbPreset != PresetReverb.PRESET_NONE
                if (reverbPreset != PresetReverb.PRESET_NONE) {
                    rev.preset = reverbPreset
                }
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { reverb?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        reverb = null
        sessionId = 0
    }
}
