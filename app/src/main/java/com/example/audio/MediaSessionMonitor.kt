package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ConnectedMusicState(
    val isListenerGranted: Boolean = false,
    val hasActiveSession: Boolean = false,
    val isSystemMusicActive: Boolean = false,
    val sourcePackageLabel: String = "",
    val trackTitle: String = "",
    val artist: String = "",
    val album: String = "",
    val albumArt: Bitmap? = null,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L
)

class MediaSessionMonitor(private val context: Context) {

    private val _musicState = MutableStateFlow(ConnectedMusicState())
    val musicState: StateFlow<ConnectedMusicState> = _musicState.asStateFlow()

    private val mediaSessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val listenerComponent =
        ComponentName(context, MarginaliaMediaListenerService::class.java)

    private var activeController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            refreshActiveSession()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            refreshActiveSession()
        }

        override fun onSessionDestroyed() {
            refreshActiveSession()
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener {
        refreshActiveSession()
    }

    init {
        activeInstance = this
    }

    fun startObserving() {
        refreshActiveSession()
        if (isNotificationAccessGranted()) {
            runCatching {
                mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
                mediaSessionManager?.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent)
            }
        }
    }

    fun stopObserving() {
        runCatching {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
            activeController?.unregisterCallback(controllerCallback)
        }
    }

    fun isNotificationAccessGranted(): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        return enabled.contains(listenerComponent.flattenToString()) ||
            enabled.contains(context.packageName)
    }

    fun openNotificationAccessSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun refreshActiveSession() {
        val granted = isNotificationAccessGranted()
        val systemMusicActive = audioManager?.isMusicActive == true

        if (!granted) {
            _musicState.value = ConnectedMusicState(
                isListenerGranted = false,
                hasActiveSession = false,
                isSystemMusicActive = systemMusicActive
            )
            return
        }

        val controllers = runCatching {
            mediaSessionManager?.getActiveSessions(listenerComponent)
        }.getOrNull().orEmpty()

        val chosen = controllers.firstOrNull { controller ->
            controller.packageName != context.packageName &&
                controller.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull { it.packageName != context.packageName }

        if (activeController?.sessionToken != chosen?.sessionToken) {
            runCatching { activeController?.unregisterCallback(controllerCallback) }
            activeController = chosen
            runCatching { chosen?.registerCallback(controllerCallback) }
        }

        if (chosen == null) {
            _musicState.value = ConnectedMusicState(
                isListenerGranted = true,
                hasActiveSession = false,
                isSystemMusicActive = systemMusicActive
            )
            return
        }

        val meta = chosen.metadata
        val playback = chosen.playbackState
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val appLabel = runCatching {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(chosen.packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        }.getOrDefault(chosen.packageName)

        _musicState.value = ConnectedMusicState(
            isListenerGranted = true,
            hasActiveSession = true,
            isSystemMusicActive = systemMusicActive,
            sourcePackageLabel = appLabel,
            trackTitle = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?: "Unknown Track",
            artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: "",
            album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: "",
            albumArt = art,
            isPlaying = playback?.state == PlaybackState.STATE_PLAYING,
            durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            positionMs = playback?.position ?: 0L
        )
    }

    fun togglePlayPause() {
        val controller = activeController ?: return
        val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        if (isPlaying) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    fun skipNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    fun seekTo(positionMs: Long) {
        val controller = activeController ?: return
        val duration = controller.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val clamped = if (duration > 0L) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
        controller.transportControls.seekTo(clamped)
        _musicState.value = _musicState.value.copy(positionMs = clamped)
    }

    companion object {
        @Volatile
        private var activeInstance: MediaSessionMonitor? = null

        fun notifyListenerStateChanged() {
            activeInstance?.refreshActiveSession()
        }
    }
}
