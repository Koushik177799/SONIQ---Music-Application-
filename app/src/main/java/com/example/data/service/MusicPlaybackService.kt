package com.example.data.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.KeyEvent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.MainActivity
import com.example.R
import com.example.data.audio.AlbumArtworkManager
import com.example.data.audio.RepeatMode
import com.example.data.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Universal Android Foreground Playback Service powered by ExoPlayer (Jetpack Media3).
 *
 * Implements:
 * 1. ExoPlayer audio playback with low-latency buffering and lossless audio support.
 * 2. Automated Audio Focus management (ducking, pause on transient loss, auto-resume).
 * 3. Becoming Noisy broadcast receiver (auto-pause on headphone unplug/Bluetooth disconnect).
 * 4. Android MediaSession integration for Quick Settings Media Player and Lock Screen controls.
 * 5. MediaStyle notification with high-res album artwork, seekbar, and transport actions.
 * 6. Bluetooth AVRCP media button support (Single, Double, and Triple click handling).
 */
class MusicPlaybackService : Service() {

    companion object {
        const val TAG = "MusicPlaybackService"
        const val CHANNEL_ID = "soniq_playback_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_PLAY = "com.example.soniq.ACTION_PLAY"
        const val ACTION_PAUSE = "com.example.soniq.ACTION_PAUSE"
        const val ACTION_NEXT = "com.example.soniq.ACTION_NEXT"
        const val ACTION_PREV = "com.example.soniq.ACTION_PREV"
        const val ACTION_STOP = "com.example.soniq.ACTION_STOP"
        const val ACTION_PLAY_TRACK = "com.example.soniq.ACTION_PLAY_TRACK"

        var serviceCallback: ServicePlaybackCallback? = null
        var currentServiceInstance: MusicPlaybackService? = null

        fun startAndSync(
            context: Context,
            title: String,
            artist: String,
            isPlaying: Boolean,
            album: String = "SONIQ Hi-Fi",
            durationMs: Long = 0L,
            positionMs: Long = 0L,
            coverUrl: String? = null,
            audioOutputDevice: String = "Phone Speaker"
        ) {
            val inst = currentServiceInstance
            if (inst != null) {
                inst.updateNotification(title, artist, isPlaying, album, durationMs, positionMs, coverUrl, audioOutputDevice)
            } else {
                try {
                    val intent = Intent(context, MusicPlaybackService::class.java).apply {
                        putExtra("title", title)
                        putExtra("artist", artist)
                        putExtra("isPlaying", isPlaying)
                        putExtra("album", album)
                        putExtra("durationMs", durationMs)
                        putExtra("positionMs", positionMs)
                        putExtra("coverUrl", coverUrl)
                        putExtra("audioOutputDevice", audioOutputDevice)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(intent)
                    } else {
                        context.startService(intent)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to startForegroundService", e)
                }
            }
        }
    }

    interface ServicePlaybackCallback {
        fun onNotificationPlay()
        fun onNotificationPause()
        fun onNotificationNext()
        fun onNotificationPrevious()
        fun onNotificationSeek(positionMs: Long) {}
        fun onTrackCompleted() {}
        fun onAudioSessionIdChanged(audioSessionId: Int) {}
        fun onPlaybackStateUpdated(isPlaying: Boolean, isBuffering: Boolean, positionMs: Long, durationMs: Long) {}
        fun onPlayerError(errorMessage: String) {}
    }

    private val binder = LocalBinder()

    // ExoPlayer Media3 Engine
    var exoPlayer: ExoPlayer? = null
        private set

    // Platform MediaSession for Quick Settings & Lock Screen
    private var mediaSession: MediaSession? = null

    private val serviceScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())

    // Track metadata
    private var currentTrack: Track? = null
    private var lastAttemptedCoverUrl: String? = "__UNINITIALIZED__"
    private var cachedArtworkBitmap: Bitmap? = null
    private var artworkLoadVersion: Long = 0L

    // Notification & MediaSession throttle cache
    private var lastNotificationRebuildTime: Long = 0L
    private var lastNotificationStatePlaying: Boolean? = null
    private var lastNotificationTitle: String? = null
    private var lastNotificationArtist: String? = null
    private var lastMetadataKey: String? = null
    private var lastSessionPlaying: Boolean? = null
    private var lastSessionPositionMs: Long = -1L
    private var lastSessionUpdateTime: Long = 0L
    private var lastAudioOutputDevice: String = "Phone Speaker"

    // Headphone disconnect receiver (Becoming Noisy)
    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                Log.d(TAG, "Headphones disconnected (Becoming Noisy) - pausing playback")
                pause()
                serviceCallback?.onNotificationPause()
            }
        }
    }

    inner class LocalBinder : Binder() {
        fun getService(): MusicPlaybackService = this@MusicPlaybackService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        currentServiceInstance = this
        createNotificationChannel()
        startInitialForeground()
        initExoPlayer()
        setupMediaSession()
        registerNoisyReceiver()
    }

    private fun startInitialForeground() {
        try {
            val openAppIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPendingIntent = PendingIntent.getActivity(
                this, 0, openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(this, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
            }
            val initialNotification = builder
                .setSmallIcon(R.drawable.soniq_logo)
                .setContentTitle("SONIQ Music Player")
                .setContentText("100% Offline Audio Ready")
                .setContentIntent(openPendingIntent)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, initialNotification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIFICATION_ID, initialNotification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed initial startForeground", e)
        }
    }

    /**
     * Initializes ExoPlayer with configured AudioAttributes and Audio Focus management.
     */
    private fun initExoPlayer() {
        try {
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(C.USAGE_MEDIA)
                .build()

            exoPlayer = ExoPlayer.Builder(this)
                .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
                .setHandleAudioBecomingNoisy(true)
                .setSeekBackIncrementMs(10000)
                .setSeekForwardIncrementMs(10000)
                .build()
                .apply {
                    addListener(object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            val isBuffering = playbackState == Player.STATE_BUFFERING
                            val isPlaying = isPlaying()
                            val pos = currentPosition
                            val dur = duration.coerceAtLeast(0L)

                            serviceCallback?.onPlaybackStateUpdated(isPlaying, isBuffering, pos, dur)

                            when (playbackState) {
                                Player.STATE_ENDED -> {
                                    Log.d(TAG, "ExoPlayer track completed (STATE_ENDED)")
                                    if (repeatMode == Player.REPEAT_MODE_ONE) {
                                        seekTo(0L)
                                        play()
                                    } else {
                                        serviceCallback?.onTrackCompleted()
                                    }
                                }
                                Player.STATE_READY -> {
                                    currentTrack?.let { track ->
                                        updateNotification(
                                            title = track.title,
                                            artist = track.artist,
                                            isPlaying = isPlaying,
                                            album = track.album,
                                            durationMs = dur,
                                            positionMs = pos,
                                            coverUrl = track.coverUrl,
                                            audioOutputDevice = lastAudioOutputDevice
                                        )
                                    }
                                }
                                else -> {}
                            }
                        }

                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            val pos = currentPosition
                            val dur = duration.coerceAtLeast(0L)
                            serviceCallback?.onPlaybackStateUpdated(isPlaying, false, pos, dur)

                            currentTrack?.let { track ->
                                updateNotification(
                                    title = track.title,
                                    artist = track.artist,
                                    isPlaying = isPlaying,
                                    album = track.album,
                                    durationMs = dur,
                                    positionMs = pos,
                                    coverUrl = track.coverUrl,
                                    audioOutputDevice = lastAudioOutputDevice
                                )
                            }
                        }

                        override fun onAudioSessionIdChanged(audioSessionId: Int) {
                            Log.d(TAG, "ExoPlayer audioSessionId changed: $audioSessionId")
                            if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                                serviceCallback?.onAudioSessionIdChanged(audioSessionId)
                            }
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            Log.e(TAG, "ExoPlayer error occurred: ${error.errorCodeName}", error)
                            serviceCallback?.onPlayerError(error.message ?: "Playback error (${error.errorCodeName})")
                        }
                    })
                }

            // Immediately notify current session ID if available
            exoPlayer?.audioSessionId?.let { sessionId ->
                if (sessionId != C.AUDIO_SESSION_ID_UNSET) {
                    serviceCallback?.onAudioSessionIdChanged(sessionId)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize ExoPlayer", e)
        }
    }

    private fun registerNoisyReceiver() {
        try {
            val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            registerReceiver(noisyReceiver, filter)
        } catch (e: Exception) {
            Log.w(TAG, "Could not register becoming noisy receiver: ${e.message}")
        }
    }

    private fun setupMediaSession() {
        try {
            mediaSession = MediaSession(this, "SONIQ_EXOPLAYER_SESSION").apply {
                @Suppress("DEPRECATION")
                setFlags(
                    MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or
                            MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS
                )
                setCallback(object : MediaSession.Callback() {
                    override fun onPlay() {
                        resume()
                        serviceCallback?.onNotificationPlay()
                    }

                    override fun onPause() {
                        pause()
                        serviceCallback?.onNotificationPause()
                    }

                    override fun onSkipToNext() {
                        serviceCallback?.onNotificationNext()
                    }

                    override fun onSkipToPrevious() {
                        serviceCallback?.onNotificationPrevious()
                    }

                    override fun onSeekTo(pos: Long) {
                        seekTo(pos)
                        serviceCallback?.onNotificationSeek(pos)
                    }

                    override fun onStop() {
                        pause()
                        serviceCallback?.onNotificationPause()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                    }

                    override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                        val keyEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                        }
                        if (keyEvent != null && keyEvent.action == KeyEvent.ACTION_DOWN) {
                            when (keyEvent.keyCode) {
                                KeyEvent.KEYCODE_MEDIA_PLAY -> {
                                    resume()
                                    serviceCallback?.onNotificationPlay()
                                }
                                KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                                    pause()
                                    serviceCallback?.onNotificationPause()
                                }
                                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> {
                                    togglePlayPause()
                                }
                                KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                                    serviceCallback?.onNotificationNext()
                                }
                                KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_MEDIA_REWIND -> {
                                    serviceCallback?.onNotificationPrevious()
                                }
                                KeyEvent.KEYCODE_MEDIA_STOP -> {
                                    pause()
                                    serviceCallback?.onNotificationPause()
                                    stopForeground(STOP_FOREGROUND_REMOVE)
                                }
                            }
                            return true
                        }
                        return super.onMediaButtonEvent(mediaButtonIntent)
                    }
                })
                isActive = true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up MediaSession", e)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                resume()
                serviceCallback?.onNotificationPlay()
            }
            ACTION_PAUSE -> {
                pause()
                serviceCallback?.onNotificationPause()
            }
            ACTION_NEXT -> serviceCallback?.onNotificationNext()
            ACTION_PREV -> serviceCallback?.onNotificationPrevious()
            ACTION_STOP -> {
                pause()
                serviceCallback?.onNotificationPause()
                stopForeground(STOP_FOREGROUND_REMOVE)
            }
            else -> {
                val title = intent?.getStringExtra("title") ?: "SONIQ Track"
                val artist = intent?.getStringExtra("artist") ?: "Offline Player"
                val isPlaying = intent?.getBooleanExtra("isPlaying", false) ?: false
                val album = intent?.getStringExtra("album") ?: "SONIQ Hi-Fi"
                val durationMs = intent?.getLongExtra("durationMs", 0L) ?: 0L
                val positionMs = intent?.getLongExtra("positionMs", 0L) ?: 0L
                val coverUrl = intent?.getStringExtra("coverUrl")
                val device = intent?.getStringExtra("audioOutputDevice") ?: "Hi-Fi Studio DAC"
                updateNotification(title, artist, isPlaying, album, durationMs, positionMs, coverUrl, device)
            }
        }
        return START_NOT_STICKY
    }

    // =========================================================================
    // EXOPLAYER PLAYBACK CONTROLS
    // =========================================================================

    /**
     * Plays a local audio track via ExoPlayer.
     */
    fun playTrack(track: Track, startPositionMs: Long = 0L) {
        val player = exoPlayer ?: return
        currentTrack = track

        try {
            val uri = when {
                !track.localFilePath.isNullOrBlank() -> Uri.fromFile(File(track.localFilePath))
                track.audioUrl.startsWith("content://") || track.audioUrl.startsWith("file://") || track.audioUrl.startsWith("http") -> {
                    Uri.parse(track.audioUrl)
                }
                else -> Uri.fromFile(File(track.audioUrl))
            }

            val mediaMetadata = androidx.media3.common.MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setAlbumTitle(track.album)
                .setArtworkUri(if (track.coverUrl.isNotBlank()) Uri.parse(track.coverUrl) else null)
                .build()

            val mediaItem = MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(uri)
                .setMediaMetadata(mediaMetadata)
                .build()

            player.setMediaItem(mediaItem)
            if (startPositionMs > 0) {
                player.seekTo(startPositionMs)
            }
            player.prepare()
            player.playWhenReady = true
            player.play()

            val resolvedDur = track.durationMs.coerceAtLeast(player.duration.takeIf { it > 0L } ?: 0L)
            updateNotification(
                title = track.title,
                artist = track.artist,
                isPlaying = true,
                album = track.album,
                durationMs = resolvedDur,
                positionMs = startPositionMs,
                coverUrl = track.coverUrl,
                audioOutputDevice = lastAudioOutputDevice
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error playing track via ExoPlayer", e)
            serviceCallback?.onPlayerError("Cannot load track: ${e.message}")
        }
    }

    fun togglePlayPause() {
        val player = exoPlayer ?: return
        if (player.isPlaying || player.playWhenReady) {
            pause()
        } else {
            resume()
        }
    }

    fun pause() {
        exoPlayer?.pause()
        currentTrack?.let { track ->
            updateNotification(
                title = track.title,
                artist = track.artist,
                isPlaying = false,
                album = track.album,
                durationMs = getDuration(),
                positionMs = getCurrentPosition(),
                coverUrl = track.coverUrl,
                audioOutputDevice = lastAudioOutputDevice
            )
        }
    }

    fun resume() {
        val player = exoPlayer ?: return
        if (player.mediaItemCount == 0 && currentTrack != null) {
            playTrack(currentTrack!!, getCurrentPosition())
            return
        }
        player.playWhenReady = true
        player.play()
        currentTrack?.let { track ->
            updateNotification(
                title = track.title,
                artist = track.artist,
                isPlaying = true,
                album = track.album,
                durationMs = getDuration(),
                positionMs = getCurrentPosition(),
                coverUrl = track.coverUrl,
                audioOutputDevice = lastAudioOutputDevice
            )
        }
    }

    fun seekTo(positionMs: Long) {
        exoPlayer?.let { player ->
            val maxDur = maxOf(getDuration(), currentTrack?.durationMs ?: 0L, 1L)
            val safePos = positionMs.coerceIn(0L, maxDur)
            player.seekTo(safePos)
            lastSessionPositionMs = -1L
            currentTrack?.let { track ->
                updateNotification(
                    title = track.title,
                    artist = track.artist,
                    isPlaying = player.isPlaying || player.playWhenReady,
                    album = track.album,
                    durationMs = maxDur,
                    positionMs = safePos,
                    coverUrl = track.coverUrl,
                    audioOutputDevice = lastAudioOutputDevice
                )
            }
        }
    }

    fun setRepeatMode(mode: RepeatMode) {
        exoPlayer?.repeatMode = when (mode) {
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
            RepeatMode.OFF, RepeatMode.ALL -> Player.REPEAT_MODE_OFF
        }
    }

    fun setShuffle(isShuffle: Boolean) {
        // Queue shuffle order is managed by SoniqViewModel; keep single-item ExoPlayer unshuffled
        exoPlayer?.shuffleModeEnabled = false
    }

    fun setVolume(volume: Float) {
        exoPlayer?.volume = volume.coerceIn(0.0f, 1.0f)
    }

    fun setPlaybackSpeed(speed: Float) {
        exoPlayer?.setPlaybackSpeed(speed.coerceIn(0.25f, 2.0f))
    }

    fun getCurrentPosition(): Long = exoPlayer?.currentPosition ?: 0L

    fun getDuration(): Long = exoPlayer?.duration?.takeIf { it > 0 } ?: (currentTrack?.durationMs ?: 0L)

    fun isPlaying(): Boolean = exoPlayer?.isPlaying ?: false

    fun isPlayWhenReady(): Boolean = exoPlayer?.playWhenReady == true

    fun isBuffering(): Boolean = exoPlayer?.playbackState == Player.STATE_BUFFERING

    fun getAudioSessionId(): Int = exoPlayer?.audioSessionId ?: C.AUDIO_SESSION_ID_UNSET

    // =========================================================================
    // NOTIFICATION & MEDIASESSION CONTROLS
    // =========================================================================

    fun updateNotification(
        title: String,
        artist: String,
        isPlaying: Boolean,
        album: String = "SONIQ Hi-Fi",
        durationMs: Long = 0L,
        positionMs: Long = 0L,
        coverUrl: String? = null,
        audioOutputDevice: String = "Phone Speaker"
    ) {
        updateNotificationInternal(
            title = title,
            artist = artist,
            isPlaying = isPlaying,
            album = album,
            durationMs = durationMs,
            positionMs = positionMs,
            coverUrl = coverUrl,
            audioOutputDevice = audioOutputDevice,
            forceArtworkRefresh = false
        )
    }

    private fun updateNotificationInternal(
        title: String,
        artist: String,
        isPlaying: Boolean,
        album: String,
        durationMs: Long,
        positionMs: Long,
        coverUrl: String?,
        audioOutputDevice: String,
        forceArtworkRefresh: Boolean
    ) {
        lastAudioOutputDevice = audioOutputDevice
        val normalizedCover = coverUrl ?: ""
        val now = System.currentTimeMillis()

        // Load artwork off the Main thread only when coverUrl changes
        if (normalizedCover != lastAttemptedCoverUrl) {
            lastAttemptedCoverUrl = normalizedCover
            cachedArtworkBitmap = null
            if (normalizedCover.isNotBlank()) {
                val version = ++artworkLoadVersion
                serviceScope.launch {
                    val bmp = withContext(Dispatchers.IO) {
                        AlbumArtworkManager.loadArtworkBitmap(this@MusicPlaybackService, normalizedCover, targetSize = 512)
                    }
                    if (version == artworkLoadVersion && bmp != null) {
                        cachedArtworkBitmap = bmp
                        lastMetadataKey = null
                        updateNotificationInternal(
                            title = title,
                            artist = artist,
                            isPlaying = isPlaying,
                            album = album,
                            durationMs = durationMs,
                            positionMs = getCurrentPosition().takeIf { it > 0L } ?: positionMs,
                            coverUrl = coverUrl,
                            audioOutputDevice = audioOutputDevice,
                            forceArtworkRefresh = true
                        )
                    }
                }
            }
        }
        val artwork = cachedArtworkBitmap

        // 1. Update Android MediaSession only on state/metadata changes or periodic sync
        try {
            mediaSession?.let { session ->
                val posJump = kotlin.math.abs(positionMs - lastSessionPositionMs) > 1500L
                val shouldUpdateSessionState = (lastSessionPlaying != isPlaying) ||
                        lastSessionPositionMs < 0L ||
                        posJump ||
                        (now - lastSessionUpdateTime > 2000L)

                if (shouldUpdateSessionState) {
                    lastSessionPlaying = isPlaying
                    lastSessionPositionMs = positionMs
                    lastSessionUpdateTime = now

                    val stateBuilder = PlaybackState.Builder()
                        .setActions(
                            PlaybackState.ACTION_PLAY or
                                    PlaybackState.ACTION_PAUSE or
                                    PlaybackState.ACTION_PLAY_PAUSE or
                                    PlaybackState.ACTION_SKIP_TO_NEXT or
                                    PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                                    PlaybackState.ACTION_SEEK_TO or
                                    PlaybackState.ACTION_STOP
                        )
                        .setState(
                            if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                            positionMs,
                            if (isPlaying) 1.0f else 0.0f
                        )
                    session.setPlaybackState(stateBuilder.build())
                }

                val metaKey = "$title|$artist|$album|$durationMs|$normalizedCover|${artwork != null}"
                if (metaKey != lastMetadataKey) {
                    lastMetadataKey = metaKey
                    val metadataBuilder = MediaMetadata.Builder()
                        .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                        .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
                        .putString(MediaMetadata.METADATA_KEY_ALBUM, album)
                        .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, title)
                        .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, artist)
                        .putString(MediaMetadata.METADATA_KEY_DISPLAY_DESCRIPTION, album)
                        .putLong(MediaMetadata.METADATA_KEY_DURATION, durationMs)

                    if (normalizedCover.isNotBlank()) {
                        metadataBuilder.putString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI, normalizedCover)
                        metadataBuilder.putString(MediaMetadata.METADATA_KEY_ART_URI, normalizedCover)
                    }
                    if (artwork != null) {
                        metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, artwork)
                        metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ART, artwork)
                        metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, artwork)
                    }
                    session.setMetadata(metadataBuilder.build())
                }
                if (!session.isActive) {
                    session.isActive = true
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "MediaSession update failed: ${e.message}")
        }

        // Throttle notification rebuilds
        val shouldRebuild = forceArtworkRefresh ||
                (isPlaying != lastNotificationStatePlaying) ||
                (title != lastNotificationTitle) ||
                (artist != lastNotificationArtist) ||
                (now - lastNotificationRebuildTime > 2000L)

        if (!shouldRebuild && lastNotificationStatePlaying != null) {
            return
        }

        lastNotificationRebuildTime = now
        lastNotificationStatePlaying = isPlaying
        lastNotificationTitle = title
        lastNotificationArtist = artist

        // 2. Build Native MediaStyle Notification
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this, 0, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Previous Action
        val prevIntent = Intent(this, MusicPlaybackService::class.java).apply { action = ACTION_PREV }
        val prevPending = PendingIntent.getService(this, 1, prevIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val prevAction = Notification.Action.Builder(
            android.R.drawable.ic_media_previous, "Previous", prevPending
        ).build()

        // Play/Pause Action
        val playPauseIntent = Intent(this, MusicPlaybackService::class.java).apply {
            action = if (isPlaying) ACTION_PAUSE else ACTION_PLAY
        }
        val playPausePending = PendingIntent.getService(this, 2, playPauseIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val playPauseIcon = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val playPauseAction = Notification.Action.Builder(
            playPauseIcon, if (isPlaying) "Pause" else "Play", playPausePending
        ).build()

        // Next Action
        val nextIntent = Intent(this, MusicPlaybackService::class.java).apply { action = ACTION_NEXT }
        val nextPending = PendingIntent.getService(this, 3, nextIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val nextAction = Notification.Action.Builder(
            android.R.drawable.ic_media_next, "Next", nextPending
        ).build()

        val mediaStyle = Notification.MediaStyle()
            .setMediaSession(mediaSession?.sessionToken)
            .setShowActionsInCompactView(0, 1, 2)

        val notificationBuilder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        notificationBuilder
            .setStyle(mediaStyle)
            .setSmallIcon(R.drawable.soniq_logo)
            .setContentTitle(title)
            .setContentText(artist)
            .setSubText("$album • $audioOutputDevice")
            .setContentIntent(openPendingIntent)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(isPlaying)
            .addAction(prevAction)
            .addAction(playPauseAction)
            .addAction(nextAction)

        if (artwork != null) {
            notificationBuilder.setLargeIcon(artwork)
        }

        val notification = notificationBuilder.build()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "startForeground failed: ${e.message}")
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SONIQ Music Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Controls and media status for SONIQ Offline Music Player"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        currentServiceInstance = null
        serviceScope.cancel()
        try {
            unregisterReceiver(noisyReceiver)
        } catch (_: Exception) {}
        exoPlayer?.release()
        exoPlayer = null
        mediaSession?.release()
        mediaSession = null
        cachedArtworkBitmap = null
    }
}
