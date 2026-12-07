package com.notara.player.data

import android.content.Context
import com.notara.player.data.model.AudioEffectsState
import com.notara.player.data.model.EqPreset
import com.notara.player.data.model.ReverbOption
import com.notara.player.ui.NotaraRepeatMode

data class SavedPlaybackState(
    val lastTrackHash: String?,
    val lastPositionMs: Long,
    val shuffleEnabled: Boolean,
    val repeatMode: NotaraRepeatMode
)

object PlaybackPreferences {
    private const val PREFS = "notara_playback_prefs"
    private const val KEY_LAST_TRACK_HASH = "last_track_hash"
    private const val KEY_LAST_POSITION_MS = "last_position_ms"
    private const val KEY_SHUFFLE = "shuffle_enabled"
    private const val KEY_REPEAT = "repeat_mode"
    private const val KEY_MEDIASTORE_VERSION = "mediastore_version"
    private const val KEY_AUTO_LYRICS = "auto_fetch_lyrics"
    private const val KEY_ROMANIZE_LYRICS = "romanize_lyrics"
    private const val KEY_CROSSFADE_SEC = "crossfade_sec"
    private const val KEY_AUTO_RESUME_LONG = "auto_resume_long_audio"
    private const val KEY_PER_TRACK_DSP = "per_track_dsp_enabled"

    // Audio Effects keys
    private const val KEY_VOL = "fx_volume_percent"
    private const val KEY_LIMITER = "fx_limiter"
    private const val KEY_SPEED = "fx_speed"
    private const val KEY_PITCH = "fx_pitch"
    private const val KEY_SKIP_SILENCE = "fx_skip_silence"
    private const val KEY_EQ_ENABLED = "fx_eq_enabled"
    private const val KEY_EQ_PRESET = "fx_eq_preset"
    private const val KEY_EQ_BANDS = "fx_eq_bands"
    private const val KEY_BASS = "fx_bass_boost"
    private const val KEY_REVERB = "fx_reverb"

    fun loadPlaybackState(context: Context): SavedPlaybackState {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val hash = sp.getString(KEY_LAST_TRACK_HASH, null)
        val pos = sp.getLong(KEY_LAST_POSITION_MS, 0L).coerceAtLeast(0L)
        val shuffle = sp.getBoolean(KEY_SHUFFLE, false)
        val repeatRaw = sp.getString(KEY_REPEAT, NotaraRepeatMode.OFF.name)
        val repeat = NotaraRepeatMode.entries.firstOrNull { it.name == repeatRaw } ?: NotaraRepeatMode.OFF
        return SavedPlaybackState(
            lastTrackHash = hash,
            lastPositionMs = pos,
            shuffleEnabled = shuffle,
            repeatMode = repeat
        )
    }

    fun saveLastTrack(context: Context, trackHash: String, positionMs: Long = 0L) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_TRACK_HASH, trackHash)
            .putLong(KEY_LAST_POSITION_MS, positionMs.coerceAtLeast(0L))
            .apply()
    }

    fun saveLastPosition(context: Context, positionMs: Long) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_POSITION_MS, positionMs.coerceAtLeast(0L))
            .apply()
    }

    fun saveShuffle(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SHUFFLE, enabled)
            .apply()
    }

    fun saveRepeatMode(context: Context, mode: NotaraRepeatMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REPEAT, mode.name)
            .apply()
    }

    fun loadMediaStoreVersion(context: Context): String? {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_MEDIASTORE_VERSION, null)
    }

    fun saveMediaStoreVersion(context: Context, version: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MEDIASTORE_VERSION, version)
            .apply()
    }

    fun loadAutoFetchLyrics(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_LYRICS, true)
    }

    fun saveAutoFetchLyrics(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_LYRICS, enabled)
            .apply()
    }

    fun loadRomanizeLyrics(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ROMANIZE_LYRICS, true)
    }

    fun saveRomanizeLyrics(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ROMANIZE_LYRICS, enabled)
            .apply()
    }

    fun loadCrossfadeSec(context: Context): Int {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_CROSSFADE_SEC, 0)
            .coerceIn(0, 10)
    }

    fun saveCrossfadeSec(context: Context, seconds: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_CROSSFADE_SEC, seconds.coerceIn(0, 10))
            .apply()
    }

    fun loadAutoResumeLongAudio(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_RESUME_LONG, true)
    }

    fun saveAutoResumeLongAudio(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_RESUME_LONG, enabled)
            .apply()
    }

    fun loadPerTrackDspEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_PER_TRACK_DSP, true)
    }

    fun savePerTrackDspEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PER_TRACK_DSP, enabled)
            .apply()
    }

    fun loadAudioEffects(context: Context): AudioEffectsState {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val presetRaw = sp.getString(KEY_EQ_PRESET, EqPreset.FLAT.name)
        val preset = EqPreset.entries.firstOrNull { it.name == presetRaw } ?: EqPreset.FLAT
        val bandsRaw = sp.getString(KEY_EQ_BANDS, null)
        val bands = bandsRaw
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull()?.coerceIn(-10, 10) }
            ?.takeIf { it.size == 5 }
            ?: listOf(0, 0, 0, 0, 0)
        val reverbRaw = sp.getString(KEY_REVERB, ReverbOption.NONE.name)
        val reverb = ReverbOption.entries.firstOrNull { it.name == reverbRaw } ?: ReverbOption.NONE

        return AudioEffectsState(
            volumePercent = sp.getInt(KEY_VOL, 100).coerceIn(0, 200),
            limiterEnabled = sp.getBoolean(KEY_LIMITER, true),
            speed = sp.getFloat(KEY_SPEED, 1.0f).coerceIn(0.5f, 2.0f),
            pitch = sp.getFloat(KEY_PITCH, 1.0f).coerceIn(0.5f, 2.0f),
            skipSilence = sp.getBoolean(KEY_SKIP_SILENCE, false),
            eqEnabled = sp.getBoolean(KEY_EQ_ENABLED, false),
            eqPreset = preset,
            eqBandLevelsDb = bands,
            bassBoostStrength = sp.getInt(KEY_BASS, 0).coerceIn(0, 1000),
            reverb = reverb
        )
    }

    fun saveAudioEffects(context: Context, state: AudioEffectsState) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_VOL, state.volumePercent)
            .putBoolean(KEY_LIMITER, state.limiterEnabled)
            .putFloat(KEY_SPEED, state.speed)
            .putFloat(KEY_PITCH, state.pitch)
            .putBoolean(KEY_SKIP_SILENCE, state.skipSilence)
            .putBoolean(KEY_EQ_ENABLED, state.eqEnabled)
            .putString(KEY_EQ_PRESET, state.eqPreset.name)
            .putString(KEY_EQ_BANDS, state.eqBandLevelsDb.joinToString(","))
            .putInt(KEY_BASS, state.bassBoostStrength)
            .putString(KEY_REVERB, state.reverb.name)
            .apply()
    }
}
