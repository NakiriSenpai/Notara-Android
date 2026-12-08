package com.notara.player.playback

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.notara.player.data.model.AudioEffectsState
import com.notara.player.widget.NotaraWidgetProvider

class NotaraPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private val dspController = AudioDspController()

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                30_000, // minBufferMs: jaga buffer hangat untuk file audio durasi panjang
                120_000, // maxBufferMs
                500, // bufferForPlaybackMs: resume play hampir instan
                1_000 // bufferForPlaybackAfterRebufferMs
            )
            .build()

        val hasWakeLockPerm = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.WAKE_LOCK
        ) == PackageManager.PERMISSION_GRANTED

        val playerBuilder = ExoPlayer.Builder(this)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
        if (hasWakeLockPerm) {
            playerBuilder.setWakeMode(C.WAKE_MODE_LOCAL)
        }
        val player = playerBuilder.build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
        }

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                dspController.apply(player, currentEffectsState, force = true)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                // HANYA apply DSP jika sesi atau pengaturan benar-benar berubah (cegah suara kepotong saat Play/Pause!)
                if (isPlaying && dspController.needsApply(player.audioSessionId, currentEffectsState)) {
                    dspController.apply(player, currentEffectsState)
                }
                mainHandler.post { syncWidget(player) }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                mainHandler.post { syncWidget(player) }
            }
        })

        exoPlayer = player
        mediaSession = MediaSession.Builder(this, player).build()
        activeInstance = this
        dspController.apply(player, currentEffectsState)
    }

    private fun syncWidget(player: ExoPlayer) {
        val meta = player.currentMediaItem?.mediaMetadata
        val title = meta?.title?.toString()?.takeIf { it.isNotBlank() } ?: "Notara"
        val artist = meta?.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Notara Local Audio"
        NotaraWidgetProvider.updateAllWidgets(this, title, artist, player.isPlaying)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        activeInstance = null
        dspController.releaseEffects()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        exoPlayer = null
        super.onDestroy()
    }

    private fun applyEffectsInternal(state: AudioEffectsState) {
        val player = exoPlayer ?: return
        dspController.apply(player, state)
    }

    companion object {
        @Volatile private var activeInstance: NotaraPlaybackService? = null
        @Volatile private var currentEffectsState: AudioEffectsState = AudioEffectsState()
        private val mainHandler = Handler(Looper.getMainLooper())

        fun updateAudioEffects(state: AudioEffectsState) {
            currentEffectsState = state
            mainHandler.post { activeInstance?.applyEffectsInternal(state) }
        }

        fun handleWidgetPlayPause() {
            mainHandler.post {
                val p = activeInstance?.exoPlayer ?: return@post
                if (p.isPlaying) p.pause() else p.play()
            }
        }

        fun handleWidgetNext() {
            mainHandler.post {
                val p = activeInstance?.exoPlayer ?: return@post
                val c = p.mediaItemCount
                if (c > 0) {
                    p.seekTo((p.currentMediaItemIndex + 1) % c, 0L)
                    p.play()
                }
            }
        }

        fun handleWidgetPrev() {
            mainHandler.post {
                val p = activeInstance?.exoPlayer ?: return@post
                val c = p.mediaItemCount
                if (c > 0) {
                    if (p.currentPosition > 3000L) p.seekTo(0L)
                    else p.seekTo(if (p.currentMediaItemIndex <= 0) c - 1 else p.currentMediaItemIndex - 1, 0L)
                    p.play()
                }
            }
        }
    }
}
