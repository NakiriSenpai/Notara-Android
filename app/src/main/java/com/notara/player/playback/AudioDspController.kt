package com.notara.player.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.notara.player.data.model.AudioEffectsState
import com.notara.player.data.model.ReverbOption

/**
 * Low-latency Audio DSP Controller:
 * - Lazy-initializes Android AudioEffect instances ONLY when actually enabled, keeping Android's
 *   fast direct audio path active by default (0ms pause/resume audio cutoff!).
 * - Diffs every parameter against lastAppliedState so Play/Pause never flushes ExoPlayer's
 *   SonicAudioProcessor or sends redundant AudioFlinger IPC calls.
 */
class AudioDspController {

    private var boundSessionId: Int = 0
    private var lastAppliedState: AudioEffectsState? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var presetReverb: PresetReverb? = null

    fun needsApply(sessionId: Int, state: AudioEffectsState): Boolean {
        if (lastAppliedState != state) return true
        if (sessionId > 0 && sessionId != boundSessionId && hasAnyNativeEffectEnabled(state)) return true
        return false
    }

    private fun hasAnyNativeEffectEnabled(state: AudioEffectsState): Boolean {
        return state.volumePercent > 100 ||
            state.eqEnabled ||
            state.bassBoostStrength > 0 ||
            state.reverb != ReverbOption.NONE
    }

    @OptIn(UnstableApi::class)
    fun apply(player: ExoPlayer, state: AudioEffectsState, force: Boolean = false) {
        val prev = lastAppliedState
        val sessionId = player.audioSessionId
        val sessionChanged = sessionId > 0 && sessionId != boundSessionId

        if (!force && prev == state && !sessionChanged) {
            return
        }

        // 1. Speed & Pitch — HANYA set saat benar-benar berubah (cegah flush SonicAudioProcessor saat Play/Pause!)
        val targetSpeed = state.speed.coerceIn(0.5f, 2.0f)
        val targetPitch = state.pitch.coerceIn(0.5f, 2.0f)
        if (force || prev == null || prev.speed != targetSpeed || prev.pitch != targetPitch) {
            val curParams = player.playbackParameters
            if (curParams.speed != targetSpeed || curParams.pitch != targetPitch) {
                player.playbackParameters = PlaybackParameters(targetSpeed, targetPitch)
            }
        }

        // 2. Skip Silence — HANYA set saat berubah (cegah pipeline reset!)
        if (force || prev == null || prev.skipSilence != state.skipSilence) {
            if (player.skipSilenceEnabled != state.skipSilence) {
                player.skipSilenceEnabled = state.skipSilence
            }
        }

        // 3. Volume dasar (0..100%)
        val clampedVol = state.volumePercent.coerceIn(0, 200)
        if (force || prev == null || prev.volumePercent != clampedVol) {
            player.volume = if (clampedVol <= 100) clampedVol / 100f else 1.0f
        }

        if (sessionId <= 0) {
            lastAppliedState = state
            return
        }

        if (sessionChanged) {
            releaseEffects()
            boundSessionId = sessionId
        }

        // 4. Volume Boost 101..200% via LoudnessEnhancer (lazy init hanya saat > 100%)
        val needBoost = clampedVol > 100
        if (force || sessionChanged || prev == null || prev.volumePercent != clampedVol) {
            runCatching {
                if (needBoost) {
                    val enhancer = loudnessEnhancer ?: LoudnessEnhancer(sessionId).also { loudnessEnhancer = it }
                    val gainMb = (clampedVol - 100) * 10
                    enhancer.setTargetGain(gainMb)
                    if (!enhancer.enabled) enhancer.enabled = true
                } else {
                    loudnessEnhancer?.let {
                        it.setTargetGain(0)
                        if (it.enabled) it.enabled = false
                    }
                }
            }
        }

        // 5. DynamicsProcessing Limiter (API 28+, lazy init hanya saat boost > 100% + limiter aktif)
        val needLimiter = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && state.limiterEnabled && needBoost
        if (force || sessionChanged || prev == null || prev.limiterEnabled != state.limiterEnabled || prev.volumePercent != clampedVol) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    if (needLimiter) {
                        val dp = dynamicsProcessing ?: createLimiter(sessionId)?.also { dynamicsProcessing = it }
                        if (dp != null && !dp.enabled) dp.enabled = true
                    } else {
                        dynamicsProcessing?.let { if (it.enabled) it.enabled = false }
                    }
                }
            }
        }

        // 6. Equalizer 5-band (lazy init hanya saat EQ diaktifkan)
        if (force || sessionChanged || prev == null || prev.eqEnabled != state.eqEnabled || prev.eqBandLevelsDb != state.eqBandLevelsDb) {
            runCatching {
                if (state.eqEnabled) {
                    val eq = equalizer ?: Equalizer(0, sessionId).also { equalizer = it }
                    val numBands = eq.numberOfBands.toInt()
                    val minMb = eq.bandLevelRange[0].toInt()
                    val maxMb = eq.bandLevelRange[1].toInt()
                    for (i in 0 until minOf(numBands, state.eqBandLevelsDb.size)) {
                        val targetMb = (state.eqBandLevelsDb[i] * 100).coerceIn(minMb, maxMb)
                        eq.setBandLevel(i.toShort(), targetMb.toShort())
                    }
                    if (!eq.enabled) eq.enabled = true
                } else {
                    equalizer?.let { if (it.enabled) it.enabled = false }
                }
            }
        }

        // 7. Bass Boost (lazy init hanya saat strength > 0)
        val targetBass = state.bassBoostStrength.coerceIn(0, 1000)
        if (force || sessionChanged || prev == null || prev.bassBoostStrength != targetBass) {
            runCatching {
                if (targetBass > 0) {
                    val bb = bassBoost ?: BassBoost(0, sessionId).also { bassBoost = it }
                    bb.setStrength(targetBass.toShort())
                    if (!bb.enabled) bb.enabled = true
                } else {
                    bassBoost?.let {
                        it.setStrength(0)
                        if (it.enabled) it.enabled = false
                    }
                }
            }
        }

        // 8. Preset Reverb (lazy init hanya saat != NONE)
        if (force || sessionChanged || prev == null || prev.reverb != state.reverb) {
            runCatching {
                if (state.reverb != ReverbOption.NONE) {
                    val rev = presetReverb ?: PresetReverb(0, sessionId).also { presetReverb = it }
                    rev.preset = state.reverb.presetValue
                    if (!rev.enabled) rev.enabled = true
                } else {
                    presetReverb?.let { if (it.enabled) it.enabled = false }
                }
            }
        }

        lastAppliedState = state
    }

    private fun createLimiter(sessionId: Int): DynamicsProcessing? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return runCatching {
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,
                false, 0,
                false, 0,
                false, 0,
                true
            ).build()
            DynamicsProcessing(0, sessionId, config).apply {
                val limiter = DynamicsProcessing.Limiter(
                    true,
                    true,
                    0,
                    1.0f,
                    60.0f,
                    10.0f,
                    -1.0f,
                    0.0f
                )
                setLimiterAllChannelsTo(limiter)
                enabled = false
            }
        }.getOrNull()
    }

    fun releaseEffects() {
        runCatching { loudnessEnhancer?.release() }
        runCatching { dynamicsProcessing?.release() }
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { presetReverb?.release() }
        loudnessEnhancer = null
        dynamicsProcessing = null
        equalizer = null
        bassBoost = null
        presetReverb = null
        boundSessionId = 0
        lastAppliedState = null
    }
}
