package com.shadowstudiolabs.valentinecountdown.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager as AndroidAudioManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.ExoPlayer
import com.shadowstudiolabs.valentinecountdown.data.local.AppDataStore
import com.shadowstudiolabs.valentinecountdown.domain.ThemeCatalogue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AudioManager(
    private val context: Context,
    private val appDataStore: AppDataStore,
    private val scope: CoroutineScope
) {

    private var player: ExoPlayer? = null
    private var enabled: Boolean = true
    private var foreground: Boolean = false
    private var started: Boolean = false
    private var released: Boolean = false
    private var noisyReceiverRegistered: Boolean = false
    private var currentThemeId: String = ThemeCatalogue.DEFAULT_THEME

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AndroidAudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                player?.pause()
            }
        }
    }

    init {
        scope.launch {
            appDataStore.settings
                .distinctUntilChanged()
                .collect { settings ->
                    enabled = settings.musicEnabled
                    if (settings.themeId != currentThemeId) {
                        currentThemeId = settings.themeId
                        applyThemeTrack()
                    }
                    updatePlayback()
                }
        }
    }

    fun startSession() {
        released = false
        ensurePlayer()
        updatePlayback()
    }

    fun onForeground() {
        foreground = true
        if (released) released = false
        ensurePlayer()
        registerNoisyReceiver()
        updatePlayback()
    }

    fun onBackground() {
        foreground = false
        updatePlayback()
        unregisterNoisyReceiver()
    }

    fun onHomeActive() {
        started = true
        ensurePlayer()
        updatePlayback()
    }

    fun release() {
        released = true
        started = false
        unregisterNoisyReceiver()
        player?.release()
        player = null
    }

    private fun updatePlayback() {
        scope.launch {
            withContext(Dispatchers.Main) {
                val shouldPlay = enabled && foreground && started && !released
                player?.playWhenReady = shouldPlay
            }
        }
    }

    private fun ensurePlayer(): ExoPlayer? {
        if (released) return null
        player?.let { return it }
        return try {
            val exoPlayer = ExoPlayer.Builder(context).build().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                    true
                )
                setMediaItem(MediaItem.fromUri(trackUri(currentThemeId)))
                repeatMode = Player.REPEAT_MODE_ALL
                volume = VOLUME
                playWhenReady = false
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        Log.e(TAG, "Background music playback error", error)
                    }
                })
                prepare()
            }
            player = exoPlayer
            exoPlayer
        } catch (throwable: Throwable) {
            Log.e(TAG, "Unable to create the music player", throwable)
            null
        }
    }

    private fun applyThemeTrack() {
        val exo = player ?: return
        exo.stop()
        exo.clearMediaItems()
        exo.addMediaItem(MediaItem.fromUri(trackUri(currentThemeId)))
        exo.prepare()
        updatePlayback()
    }

    fun setTheme(themeId: String) {
        currentThemeId = themeId
        applyThemeTrack()
    }

    private fun trackUri(themeId: String): String =
        "android.resource://${context.packageName}/${ThemeCatalogue.musicRes(themeId)}"

    private fun registerNoisyReceiver() {
        if (noisyReceiverRegistered) return
        runCatching {
            ContextCompat.registerReceiver(
                context,
                noisyReceiver,
                IntentFilter(AndroidAudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            noisyReceiverRegistered = true
        }
    }

    private fun unregisterNoisyReceiver() {
        if (!noisyReceiverRegistered) return
        runCatching { context.unregisterReceiver(noisyReceiver) }
        noisyReceiverRegistered = false
    }

    private companion object {
        const val TAG = "ValentineAudio"
        const val VOLUME = 0.55f
    }
}
