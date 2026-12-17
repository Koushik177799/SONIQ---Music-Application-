package com.example.data.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.MediaStyleNotificationHelper
import com.example.MainActivity
import com.example.R
import com.example.data.audio.AlbumArtworkManager
import com.example.data.audio.DeviceCompatibilityManager
import com.example.data.audio.MediaSessionDiagnostics
import com.example.data.audio.RepeatMode
import com.example.data.model.Track
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Official Jetpack Media3 MediaSessionService for SONIQ.
 *
 * Implements:
 * 1. ExoPlayer Media3 playback with Audio Focus and Becoming-Noisy headphone safety.
 * 2. Official androidx.media3.session.MediaSession exported for Android SystemUI,
 *    Lock Screen, Quick Settings Media Player, Bluetooth AVRCP, and compatible OEM Islands
 *    (Vivo / iQOO Origin Island, Samsung Now Bar, HyperOS, ColorOS/OxygenOS Live Alerts).
 * 3. ForwardingPlayer bridging system Next/Previous/Play/Pause/Seek directly to SONIQ's queue & player.
 * 4. Cross-process artwork delivery via inline JPEG artworkData + FileProvider content:// URIs
 *    and custom SoniqBitmapLoader.
 * 5. Detailed diagnostic telemetry under log tag SONIQ_MEDIA_DIAG.
 */
@OptIn(UnstableApi::class)
class MusicPlaybackService : MediaSessionService() {

    companion object {
        const val TAG = "MusicPlaybackService"
        const val DIAG_TAG = DeviceCompatibilityManager.DIAG_TAG
        const val CHANNEL_ID = "soniq_playback_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_LOCAL_BIND = "com.example.soniq.ACTION_LOCAL_BIND"
        const val ACTION_PLAY = "com.example.soniq.ACTION_PLAY"
        const val ACTION_PAUSE = "com.example.soniq.ACTION_PAUSE"
        const val ACTION_NEXT = "com.example.soniq.ACTION_NEXT"
        const val ACTION_PREV = "com.example.soniq.ACTION_PREV"
        const val ACTION_STOP = "com.example.soniq.ACTION_STOP"
        const val ACTION_PLAY_TRACK = "com.example.soniq.ACTION_PLAY_TRACK"

        var serviceCallback: ServicePlaybackCallback? = null
        var currentServiceInstance: MusicPlaybackService? = null

        @Volatile
        var publishBluetoothMetadata: Boolean = true

        @Volatile
        var sleepTimerEndOfTrack: Boolean = false

        private val _diagnosticsState = MutableStateFlow(MediaSessionDiagnostics())
        val diagnosticsState: StateFlow<MediaSessionDiagnostics> = _diagnosticsState.asStateFlow()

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
                    Log.i(DIAG_TAG, "Starting MediaSessionService foreground for track='$title'")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(intent)
                    } else {
                        context.startService(intent)
                    }
                } catch (e: Exception) {
                    Log.e(DIAG_TAG, "Failed to startForegroundService: ${e.message}", e)
                    _diagnosticsState.value = _diagnosticsState.value.copy(
                        lastDiagnosticError = "Foreground service start failed: ${e.message}",
                        lastUpdatedTimestampMs = System.currentTimeMillis()
                    )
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

    var exoPlayer: ExoPlayer? = null
        private set

    private var mediaSession: MediaSession? = null
    private var sessionPlayer: SoniqSessionPlayer? = null

    private val serviceScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())

    private var currentTrack: Track? = null
    private var lastLoadedArtworkTrackKey: String? = null
    private var cachedArtworkBytes: ByteArray? = null
    private var cachedShareableArtworkUri: Uri? = null
    private var artworkLoadVersion: Long = 0L
    private var lastAudioOutputDevice: String = "Phone Speaker"

    private var fallbackQueue: List<Track> = emptyList()
    private var fallbackShuffle: Boolean = false
    private var fallbackRepeatMode: RepeatMode = RepeatMode.ALL

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                Log.i(DIAG_TAG, "Becoming Noisy broadcast received - pausing playback safely")
                pause()
                serviceCallback?.onNotificationPause()
            }
        }
    }

    inner class LocalBinder : Binder() {
        fun getService(): MusicPlaybackService = this@MusicPlaybackService
    }

    override fun onBind(intent: Intent?): IBinder? {
        if (intent?.action == ACTION_LOCAL_BIND) {
            return binder
        }
        Log.i(DIAG_TAG, "External controller binding to MediaSessionService: action=${intent?.action}")
        return super.onBind(intent)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        Log.i(DIAG_TAG, "onGetSession called by package=${controllerInfo.packageName} uid=${controllerInfo.uid} trusted=${controllerInfo.isTrusted}")
        return mediaSession
    }

    override fun onCreate() {
        super.onCreate()
        currentServiceInstance = this

        val compat = DeviceCompatibilityManager.inspectDevice(this)
        Log.i(
            DIAG_TAG,
            "Service onCreate: device=${compat.profile.manufacturer} ${compat.profile.model}, " +
                "os=${compat.profile.osFlavorLabel}, sdk=${compat.profile.sdkInt}, " +
                "notifEnabled=${compat.notificationsEnabled}, postPerm=${compat.postNotificationsGranted}, " +
                "channelEnabled=${compat.isNotificationChannelEnabled}, batteryUnrestricted=${compat.isBatteryUnrestricted}"
        )

        createNotificationChannel()
        initExoPlayer()
        setupMedia3SessionAndNotificationProvider()
        registerNoisyReceiver()

        updateDiagnostics(
            isServiceRunning = true,
            lastPlaybackStateLabel = "READY"
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.soniq_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Media playback controls for lock screen, Quick Settings, and system Island"
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
            Log.i(DIAG_TAG, "NotificationChannel ensured: id=$CHANNEL_ID importance=${channel.importance}")
        }
    }

    private fun initExoPlayer() {
        try {
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(C.USAGE_MEDIA)
                .build()

            exoPlayer = ExoPlayer.Builder(this)
                .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
                .setHandleAudioBecomingNoisy(true)
                .setSeekBackIncrementMs(10_000L)
                .setSeekForwardIncrementMs(10_000L)
                .build()
                .apply {
                    addListener(object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            val isBuffering = playbackState == Player.STATE_BUFFERING
                            val isPlayingNow = isPlaying
                            val pos = currentPosition.coerceAtLeast(0L)
                            val dur = duration.coerceAtLeast(currentTrack?.durationMs ?: 0L).coerceAtLeast(0L)

                            serviceCallback?.onPlaybackStateUpdated(isPlayingNow, isBuffering, pos, dur)

                            val stateName = when (playbackState) {
                                Player.STATE_IDLE -> "IDLE"
                                Player.STATE_BUFFERING -> "BUFFERING"
                                Player.STATE_READY -> if (isPlayingNow) "PLAYING" else "PAUSED"
                                Player.STATE_ENDED -> "ENDED"
                                else -> "UNKNOWN"
                            }
                            updateDiagnostics(lastPlaybackStateLabel = stateName)

                            if (playbackState == Player.STATE_ENDED) {
                                Log.i(DIAG_TAG, "Track reached STATE_ENDED (repeatMode=$repeatMode sleepEndOfTrack=$sleepTimerEndOfTrack)")
                                if (sleepTimerEndOfTrack) {
                                    sleepTimerEndOfTrack = false
                                    pause()
                                    serviceCallback?.onTrackCompleted()
                                } else if (repeatMode == Player.REPEAT_MODE_ONE) {
                                    seekTo(0L)
                                    play()
                                } else {
                                    val cb = serviceCallback
                                    if (cb != null) {
                                        cb.onTrackCompleted()
                                    } else {
                                        advanceFallbackQueue(forward = true, isAutoAdvance = true)
                                    }
                                }
                            } else if (playbackState == Player.STATE_READY) {
                                requestMedia3NotificationSync(startForegroundRequired = isPlayingNow || playWhenReady)
                            }
                        }

                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            val pos = currentPosition.coerceAtLeast(0L)
                            val dur = duration.coerceAtLeast(currentTrack?.durationMs ?: 0L).coerceAtLeast(0L)
                            serviceCallback?.onPlaybackStateUpdated(isPlaying, false, pos, dur)
                            updateDiagnostics(
                                lastPlaybackStateLabel = if (isPlaying) "PLAYING" else "PAUSED"
                            )
                            requestMedia3NotificationSync(startForegroundRequired = isPlaying)
                        }

                        override fun onAudioSessionIdChanged(audioSessionId: Int) {
                            if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                                serviceCallback?.onAudioSessionIdChanged(audioSessionId)
                            }
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            val msg = error.message ?: "Playback error (${error.errorCodeName})"
                            Log.e(DIAG_TAG, "ExoPlayer error: ${error.errorCodeName} - $msg", error)
                            updateDiagnostics(
                                lastPlaybackStateLabel = "ERROR",
                                lastDiagnosticError = msg
                            )
                            serviceCallback?.onPlayerError(msg)
                        }
                    })
                }

            exoPlayer?.audioSessionId?.let { sessionId ->
                if (sessionId != C.AUDIO_SESSION_ID_UNSET) {
                    serviceCallback?.onAudioSessionIdChanged(sessionId)
                }
            }
        } catch (e: Exception) {
            Log.e(DIAG_TAG, "Failed to initialize ExoPlayer: ${e.message}", e)
            updateDiagnostics(lastDiagnosticError = "ExoPlayer init error: ${e.message}")
        }
    }

    private fun setupMedia3SessionAndNotificationProvider() {
        val basePlayer = exoPlayer ?: return
        try {
            val wrappedPlayer = SoniqSessionPlayer(basePlayer)
            sessionPlayer = wrappedPlayer

            val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
                .setChannelId(CHANNEL_ID)
                .setChannelName(R.string.soniq_notification_channel_name)
                .setNotificationId(NOTIFICATION_ID)
                .build()
                .apply {
                    setSmallIcon(R.drawable.soniq_logo)
                }
            setMediaNotificationProvider(notificationProvider)

            val openAppIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPendingIntent = PendingIntent.getActivity(
                this,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val session = MediaSession.Builder(this, wrappedPlayer)
                .setId("soniq_media3_session")
                .setSessionActivity(openPendingIntent)
                .setBitmapLoader(SoniqBitmapLoader(applicationContext, serviceScope))
                .setCallback(object : MediaSession.Callback {
                    override fun onConnect(
                        session: MediaSession,
                        controller: MediaSession.ControllerInfo
                    ): MediaSession.ConnectionResult {
                        Log.i(DIAG_TAG, "MediaSession.onConnect from=${controller.packageName} mediaNotifCtrl=${session.isMediaNotificationController(controller)}")
                        val availableCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
                            .add(Player.COMMAND_SEEK_TO_NEXT)
                            .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                            .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                            .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                            .add(Player.COMMAND_PLAY_PAUSE)
                            .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                            .add(Player.COMMAND_STOP)
                            .build()
                        return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                            .setAvailablePlayerCommands(availableCommands)
                            .build()
                    }

                    override fun onMediaButtonEvent(
                        session: MediaSession,
                        controllerInfo: MediaSession.ControllerInfo,
                        intent: Intent
                    ): Boolean {
                        val keyEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                        }
                        if (keyEvent != null && keyEvent.action == KeyEvent.ACTION_DOWN) {
                            when (keyEvent.keyCode) {
                                KeyEvent.KEYCODE_MEDIA_PLAY -> {
                                    resume()
                                    serviceCallback?.onNotificationPlay()
                                    return true
                                }
                                KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                                    pause()
                                    serviceCallback?.onNotificationPause()
                                    return true
                                }
                                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> {
                                    val currentlyPlaying = exoPlayer?.let { it.isPlaying || it.playWhenReady } == true
                                    togglePlayPause()
                                    if (currentlyPlaying) {
                                        serviceCallback?.onNotificationPause()
                                    } else {
                                        serviceCallback?.onNotificationPlay()
                                    }
                                    return true
                                }
                                KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                                    triggerNextAction()
                                    return true
                                }
                                KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_MEDIA_REWIND -> {
                                    triggerPreviousAction()
                                    return true
                                }
                            }
                        }
                        return super.onMediaButtonEvent(session, controllerInfo, intent)
                    }
                })
                .build()

            mediaSession = session
            addSession(session)

            Log.i(DIAG_TAG, "Media3 MediaSession created & registered successfully (token ready)")
            updateDiagnostics(
                isMediaSessionActive = true,
                advertisedCommandsSummary = "Play, Pause, Next, Previous, Seek, Stop"
            )
        } catch (e: Exception) {
            Log.e(DIAG_TAG, "Error configuring Media3 MediaSession: ${e.message}", e)
            updateDiagnostics(
                isMediaSessionActive = false,
                lastDiagnosticError = "MediaSession setup error: ${e.message}"
            )
        }
    }

    private fun registerNoisyReceiver() {
        try {
            val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            registerReceiver(noisyReceiver, filter)
        } catch (e: Exception) {
            Log.w(DIAG_TAG, "Could not register noisy receiver: ${e.message}")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Ensure foreground promotion happens promptly when launched via startForegroundService
        ensureFallbackForegroundIfNeeded()

        when (intent?.action) {
            ACTION_PLAY -> {
                resume()
                serviceCallback?.onNotificationPlay()
            }
            ACTION_PAUSE -> {
                pause()
                serviceCallback?.onNotificationPause()
            }
            ACTION_NEXT -> triggerNextAction()
            ACTION_PREV -> triggerPreviousAction()
            ACTION_STOP -> {
                pause()
                serviceCallback?.onNotificationPause()
                stopForeground(STOP_FOREGROUND_REMOVE)
                updateDiagnostics(isForegroundServiceActive = false, isMediaNotificationPosted = false)
            }
            null -> {
                val title = intent?.getStringExtra("title")
                val artist = intent?.getStringExtra("artist")
                val isPlayingExtra = intent?.getBooleanExtra("isPlaying", false) ?: false
                val album = intent?.getStringExtra("album") ?: "SONIQ Hi-Fi"
                val durationMs = intent?.getLongExtra("durationMs", 0L) ?: 0L
                val positionMs = intent?.getLongExtra("positionMs", 0L) ?: 0L
                val coverUrl = intent?.getStringExtra("coverUrl")
                val device = intent?.getStringExtra("audioOutputDevice") ?: "Phone Speaker"
                if (!title.isNullOrBlank()) {
                    updateNotification(title, artist ?: "Offline Artist", isPlayingExtra, album, durationMs, positionMs, coverUrl, device)
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun ensureFallbackForegroundIfNeeded() {
        val session = mediaSession
        if (currentTrack != null && (exoPlayer?.mediaItemCount ?: 0) > 0 && session != null) {
            requestMedia3NotificationSync(startForegroundRequired = true)
            return
        }
        try {
            val openAppIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPendingIntent = PendingIntent.getActivity(
                this,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val builder = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.soniq_logo)
                .setContentTitle(currentTrack?.title ?: "SONIQ Music Player")
                .setContentText(currentTrack?.artist ?: "Preparing audio session...")
                .setContentIntent(openPendingIntent)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)

            if (session != null) {
                builder.setStyle(MediaStyleNotificationHelper.MediaStyle(session))
            }

            val notification = builder.build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            updateDiagnostics(isForegroundServiceActive = true, isMediaNotificationPosted = true)
        } catch (e: Exception) {
            Log.e(DIAG_TAG, "Fallback foreground promotion failed: ${e.message}", e)
            updateDiagnostics(lastDiagnosticError = "Foreground error: ${e.message}")
        }
    }

    // =========================================================================
    // EXOPLAYER PLAYBACK CONTROLS & METADATA PUBLICATION
    // =========================================================================

    fun playTrack(track: Track, startPositionMs: Long = 0L) {
        val player = exoPlayer ?: return
        currentTrack = track

        try {
            val rawLocal = track.localFilePath
            val audioUri = when {
                !rawLocal.isNullOrBlank() &&
                    (rawLocal.startsWith("content://") || rawLocal.startsWith("file://") || rawLocal.startsWith("http")) ->
                    Uri.parse(rawLocal)
                !rawLocal.isNullOrBlank() ->
                    Uri.fromFile(File(rawLocal))
                track.audioUrl.startsWith("content://") ||
                    track.audioUrl.startsWith("file://") ||
                    track.audioUrl.startsWith("http") -> Uri.parse(track.audioUrl)
                else -> Uri.fromFile(File(track.audioUrl))
            }

            val trackKey = "${track.id}|${track.coverUrl}"
            // Never perform synchronous File.exists() disk I/O on Main Thread; reuse cached URI
            // when same track or let loadAndAttachArtworkAsync resolve it on Dispatchers.IO.
            val shareableArtworkUri = if (lastLoadedArtworkTrackKey == trackKey) cachedShareableArtworkUri else null
            val cachedBytes = if (lastLoadedArtworkTrackKey == trackKey) cachedArtworkBytes else null

            val metadata = buildMedia3Metadata(
                track = track,
                shareableArtworkUri = shareableArtworkUri,
                artworkBytes = cachedBytes
            )

            val mediaItem = MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(audioUri)
                .setMediaMetadata(metadata)
                .build()

            player.setMediaItem(mediaItem)
            if (startPositionMs > 0L) {
                player.seekTo(startPositionMs)
            }
            player.prepare()
            player.playWhenReady = true
            player.play()

            Log.i(
                DIAG_TAG,
                "Published Media3 track='${track.title}' artist='${track.artist}' album='${track.album}' " +
                    "durMs=${track.durationMs} artworkUri=$shareableArtworkUri cachedBytes=${cachedBytes?.size ?: 0}"
            )
            updateDiagnostics(
                isForegroundServiceActive = true,
                isMediaSessionActive = mediaSession != null,
                isMetadataPublished = true,
                hasArtworkData = cachedBytes != null,
                hasShareableArtworkUri = shareableArtworkUri != null,
                isMediaNotificationPosted = true,
                lastTrackSummary = "${track.title} — ${track.artist}",
                lastPlaybackStateLabel = "PLAYING",
                lastDiagnosticError = null
            )

            requestMedia3NotificationSync(startForegroundRequired = true)

            if (track.coverUrl.isNotBlank() && lastLoadedArtworkTrackKey != trackKey) {
                loadAndAttachArtworkAsync(track, audioUri, trackKey)
            } else if (track.coverUrl.isBlank()) {
                lastLoadedArtworkTrackKey = trackKey
                cachedArtworkBytes = null
                cachedShareableArtworkUri = null
            }
        } catch (e: Exception) {
            Log.e(DIAG_TAG, "Error playing track via ExoPlayer: ${e.message}", e)
            updateDiagnostics(lastDiagnosticError = "Playback failure: ${e.message}")
            serviceCallback?.onPlayerError("Cannot load track: ${e.message}")
        }
    }

    private fun loadAndAttachArtworkAsync(track: Track, audioUri: Uri, trackKey: String) {
        val version = ++artworkLoadVersion
        serviceScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val bmp = AlbumArtworkManager.loadArtworkBitmap(this@MusicPlaybackService, track.coverUrl, targetSize = 512)
                val bytes = bmp?.let { bitmap ->
                    val out = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                    bitmap.recycle()
                    out.toByteArray()
                }
                val shareableUri = resolveShareableArtworkUri(track.coverUrl)
                bytes to shareableUri
            }
            if (version != artworkLoadVersion) return@launch
            val player = exoPlayer ?: return@launch
            val activeTrack = currentTrack ?: return@launch
            if (activeTrack.id != track.id) return@launch

            cachedArtworkBytes = loaded.first
            cachedShareableArtworkUri = loaded.second
            lastLoadedArtworkTrackKey = trackKey

            if (loaded.first != null || loaded.second != null) {
                try {
                    val updatedMetadata = buildMedia3Metadata(
                        track = activeTrack,
                        shareableArtworkUri = loaded.second,
                        artworkBytes = loaded.first
                    )
                    if (player.mediaItemCount > 0) {
                        val existingItem = player.getMediaItemAt(0)
                        val updatedItem = existingItem.buildUpon()
                            .setUri(audioUri)
                            .setMediaMetadata(updatedMetadata)
                            .build()
                        player.replaceMediaItem(0, updatedItem)
                    }
                    Log.i(
                        DIAG_TAG,
                        "Attached Media3 artwork to session: bytes=${loaded.first?.size ?: 0} uri=${loaded.second}"
                    )
                    updateDiagnostics(
                        hasArtworkData = loaded.first != null,
                        hasShareableArtworkUri = loaded.second != null
                    )
                    requestMedia3NotificationSync(startForegroundRequired = player.isPlaying || player.playWhenReady)
                } catch (e: Exception) {
                    Log.w(DIAG_TAG, "Failed attaching async artwork to MediaItem: ${e.message}")
                }
            } else {
                Log.w(DIAG_TAG, "Artwork bitmap could not be decoded for coverUrl='${track.coverUrl}'")
            }
        }
    }

    private fun buildMedia3Metadata(
        track: Track,
        shareableArtworkUri: Uri?,
        artworkBytes: ByteArray?
    ): MediaMetadata {
        val exposeMeta = publishBluetoothMetadata
        return MediaMetadata.Builder()
            .setTitle(if (exposeMeta) track.title else "SONIQ Hi-Fi Playback")
            .setDisplayTitle(if (exposeMeta) track.title else "SONIQ Hi-Fi Playback")
            .setArtist(if (exposeMeta) track.artist else "Private Session")
            .setAlbumTitle(if (exposeMeta) track.album else "SONIQ")
            .setAlbumArtist(if (exposeMeta) track.albumArtist.ifBlank { track.artist } else "SONIQ")
            .apply {
                if (track.durationMs > 0L) {
                    setDurationMs(track.durationMs)
                }
                if (exposeMeta && shareableArtworkUri != null) {
                    setArtworkUri(shareableArtworkUri)
                }
                if (exposeMeta && artworkBytes != null && artworkBytes.isNotEmpty()) {
                    setArtworkData(artworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                }
            }
            .build()
    }

    private fun resolveShareableArtworkUri(coverUrl: String?): Uri? {
        if (coverUrl.isNullOrBlank()) return null
        return try {
            val parsed = Uri.parse(coverUrl)
            when (parsed.scheme) {
                "content" -> parsed
                "file", null -> {
                    val filePath = if (parsed.scheme == "file") parsed.path else coverUrl
                    val file = filePath?.let { File(it) } ?: return null
                    if (!file.exists() || !file.isFile || file.length() <= 0L) return null
                    try {
                        FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
                    } catch (_: Exception) {
                        Uri.fromFile(file)
                    }
                }
                else -> parsed
            }
        } catch (_: Exception) {
            null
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
        updateDiagnostics(lastPlaybackStateLabel = "PAUSED")
        requestMedia3NotificationSync(startForegroundRequired = false)
    }

    fun resume() {
        val player = exoPlayer ?: return
        if (player.mediaItemCount == 0 && currentTrack != null) {
            playTrack(currentTrack!!, getCurrentPosition())
            return
        }
        player.playWhenReady = true
        player.play()
        updateDiagnostics(
            isForegroundServiceActive = true,
            isMediaNotificationPosted = true,
            lastPlaybackStateLabel = "PLAYING"
        )
        requestMedia3NotificationSync(startForegroundRequired = true)
    }

    fun seekTo(positionMs: Long) {
        exoPlayer?.let { player ->
            val maxDur = maxOf(getDuration(), currentTrack?.durationMs ?: 0L, 1L)
            val safePos = positionMs.coerceIn(0L, maxDur)
            player.seekTo(safePos)
            requestMedia3NotificationSync(startForegroundRequired = player.isPlaying || player.playWhenReady)
        }
    }

    fun setRepeatMode(mode: RepeatMode) {
        exoPlayer?.repeatMode = when (mode) {
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
            RepeatMode.OFF, RepeatMode.ALL -> Player.REPEAT_MODE_OFF
        }
    }

    fun setShuffle(isShuffle: Boolean) {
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

    fun getActiveTrack(): Track? = currentTrack

    fun updateQueueSnapshot(tracks: List<Track>, isShuffle: Boolean, repeatMode: RepeatMode) {
        fallbackQueue = tracks
        fallbackShuffle = isShuffle
        fallbackRepeatMode = repeatMode
    }

    private fun triggerNextAction() {
        val cb = serviceCallback
        if (cb != null) {
            cb.onNotificationNext()
        } else {
            advanceFallbackQueue(forward = true, isAutoAdvance = false)
        }
    }

    private fun triggerPreviousAction() {
        val cb = serviceCallback
        if (cb != null) {
            cb.onNotificationPrevious()
        } else {
            advanceFallbackQueue(forward = false, isAutoAdvance = false)
        }
    }

    private fun advanceFallbackQueue(forward: Boolean, isAutoAdvance: Boolean) {
        if (fallbackQueue.isEmpty()) return
        val cur = currentTrack
        val currentIdx = fallbackQueue.indexOfFirst { it.id == cur?.id }.takeIf { it >= 0 } ?: 0
        if (!forward && getCurrentPosition() > 3000L) {
            seekTo(0L)
            return
        }
        val nextIdx = if (fallbackShuffle && fallbackQueue.size > 1) {
            val candidates = fallbackQueue.indices.filter { it != currentIdx }
            candidates.random()
        } else if (forward) {
            if (currentIdx < fallbackQueue.lastIndex) {
                currentIdx + 1
            } else if (fallbackRepeatMode == RepeatMode.ALL || !isAutoAdvance) {
                0
            } else {
                pause()
                return
            }
        } else {
            if (currentIdx > 0) currentIdx - 1 else fallbackQueue.lastIndex
        }
        fallbackQueue.getOrNull(nextIdx)?.let { nextTrack ->
            Log.i(DIAG_TAG, "Background fallback queue advancing to '${nextTrack.title}' (forward=$forward)")
            playTrack(nextTrack, 0L)
        }
    }

    /**
     * Kept compatible with AudioEngine / SoniqViewModel callers (e.g. cover update or audio output route change).
     */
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
        lastAudioOutputDevice = audioOutputDevice
        val activeTrack = currentTrack
        if (activeTrack != null) {
            val normalizedCover = coverUrl ?: ""
            if (normalizedCover != activeTrack.coverUrl) {
                val updatedTrack = activeTrack.copy(coverUrl = normalizedCover)
                currentTrack = updatedTrack
                lastLoadedArtworkTrackKey = null
                cachedArtworkBytes = null
                cachedShareableArtworkUri = null
                val audioUri = runCatching {
                    if (!updatedTrack.localFilePath.isNullOrBlank()) Uri.fromFile(File(updatedTrack.localFilePath))
                    else Uri.parse(updatedTrack.audioUrl)
                }.getOrNull()
                if (normalizedCover.isNotBlank() && audioUri != null) {
                    loadAndAttachArtworkAsync(updatedTrack, audioUri, "${updatedTrack.id}|$normalizedCover")
                } else {
                    val player = exoPlayer
                    if (player != null && player.mediaItemCount > 0) {
                        val existing = player.getMediaItemAt(0)
                        val refreshedMeta = buildMedia3Metadata(updatedTrack, null, null)
                        player.replaceMediaItem(0, existing.buildUpon().setMediaMetadata(refreshedMeta).build())
                    }
                }
            }
        }
        requestMedia3NotificationSync(startForegroundRequired = isPlaying)
    }

    private fun requestMedia3NotificationSync(startForegroundRequired: Boolean) {
        val session = mediaSession ?: return
        try {
            onUpdateNotification(session, startForegroundRequired)
            updateDiagnostics(
                isForegroundServiceActive = startForegroundRequired || _diagnosticsState.value.isForegroundServiceActive,
                isMediaSessionActive = true,
                isMediaNotificationPosted = true
            )
        } catch (e: Exception) {
            Log.e(DIAG_TAG, "MediaSessionService.onUpdateNotification failed: ${e.message}", e)
            updateDiagnostics(lastDiagnosticError = "Notification update failed: ${e.message}")
        }
    }

    private fun updateDiagnostics(
        isServiceRunning: Boolean = _diagnosticsState.value.isServiceRunning,
        isForegroundServiceActive: Boolean = _diagnosticsState.value.isForegroundServiceActive,
        isMediaSessionActive: Boolean = _diagnosticsState.value.isMediaSessionActive,
        isMetadataPublished: Boolean = _diagnosticsState.value.isMetadataPublished,
        hasArtworkData: Boolean = _diagnosticsState.value.hasArtworkData,
        hasShareableArtworkUri: Boolean = _diagnosticsState.value.hasShareableArtworkUri,
        isMediaNotificationPosted: Boolean = _diagnosticsState.value.isMediaNotificationPosted,
        advertisedCommandsSummary: String = _diagnosticsState.value.advertisedCommandsSummary,
        lastTrackSummary: String = _diagnosticsState.value.lastTrackSummary,
        lastPlaybackStateLabel: String = _diagnosticsState.value.lastPlaybackStateLabel,
        lastDiagnosticError: String? = _diagnosticsState.value.lastDiagnosticError
    ) {
        _diagnosticsState.value = MediaSessionDiagnostics(
            isServiceRunning = isServiceRunning,
            isForegroundServiceActive = isForegroundServiceActive,
            isMediaSessionActive = isMediaSessionActive,
            mediaSessionType = "Media3 MediaSessionService",
            isMetadataPublished = isMetadataPublished,
            hasArtworkData = hasArtworkData,
            hasShareableArtworkUri = hasShareableArtworkUri,
            isMediaNotificationPosted = isMediaNotificationPosted,
            notificationChannelId = CHANNEL_ID,
            advertisedCommandsSummary = advertisedCommandsSummary,
            lastTrackSummary = lastTrackSummary,
            lastPlaybackStateLabel = lastPlaybackStateLabel,
            lastDiagnosticError = lastDiagnosticError,
            lastUpdatedTimestampMs = System.currentTimeMillis()
        )
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = exoPlayer
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0 || player.playbackState == Player.STATE_ENDED) {
            Log.i(DIAG_TAG, "onTaskRemoved with inactive playback - stopping service cleanly")
            stopSelf()
        } else {
            Log.i(DIAG_TAG, "onTaskRemoved while actively playing - preserving background playback & MediaSession")
        }
    }

    override fun onDestroy() {
        Log.i(DIAG_TAG, "MusicPlaybackService onDestroy")
        currentServiceInstance = null
        updateDiagnostics(
            isServiceRunning = false,
            isForegroundServiceActive = false,
            isMediaSessionActive = false,
            isMediaNotificationPosted = false,
            lastPlaybackStateLabel = "STOPPED"
        )
        serviceScope.cancel()
        try {
            unregisterReceiver(noisyReceiver)
        } catch (_: Exception) {}
        mediaSession?.run {
            release()
        }
        mediaSession = null
        sessionPlayer = null
        exoPlayer?.release()
        exoPlayer = null
        cachedArtworkBytes = null
        cachedShareableArtworkUri = null
        super.onDestroy()
    }

    /**
     * Bridges Media3 MediaSession system actions (Play/Pause/Next/Previous/Seek/Stop)
     * directly to SONIQ's queue callbacks and ExoPlayer instance so buttons in SystemUI,
     * Lock Screen, Quick Settings, Bluetooth, and Origin Island are always enabled & responsive.
     */
    private inner class SoniqSessionPlayer(delegate: ExoPlayer) : ForwardingPlayer(delegate) {

        override fun getAvailableCommands(): Player.Commands {
            return super.getAvailableCommands().buildUpon()
                .add(Player.COMMAND_SEEK_TO_NEXT)
                .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                .add(Player.COMMAND_PLAY_PAUSE)
                .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                .add(Player.COMMAND_STOP)
                .build()
        }

        override fun isCommandAvailable(command: Int): Boolean {
            return when (command) {
                Player.COMMAND_SEEK_TO_NEXT,
                Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_PREVIOUS,
                Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                Player.COMMAND_PLAY_PAUSE,
                Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
                Player.COMMAND_STOP -> true
                else -> super.isCommandAvailable(command)
            }
        }

        override fun hasNextMediaItem(): Boolean = currentTrack != null || super.hasNextMediaItem()

        override fun hasPreviousMediaItem(): Boolean = currentTrack != null || super.hasPreviousMediaItem()

        override fun play() {
            Log.i(DIAG_TAG, "MediaSession command -> play()")
            resume()
            serviceCallback?.onNotificationPlay()
        }

        override fun pause() {
            Log.i(DIAG_TAG, "MediaSession command -> pause()")
            this@MusicPlaybackService.pause()
            serviceCallback?.onNotificationPause()
        }

        override fun setPlayWhenReady(playWhenReady: Boolean) {
            if (playWhenReady) {
                play()
            } else {
                pause()
            }
        }

        override fun seekToNext() {
            Log.i(DIAG_TAG, "MediaSession command -> seekToNext()")
            triggerNextAction()
        }

        override fun seekToNextMediaItem() {
            Log.i(DIAG_TAG, "MediaSession command -> seekToNextMediaItem()")
            triggerNextAction()
        }

        override fun seekToPrevious() {
            Log.i(DIAG_TAG, "MediaSession command -> seekToPrevious()")
            triggerPreviousAction()
        }

        override fun seekToPreviousMediaItem() {
            Log.i(DIAG_TAG, "MediaSession command -> seekToPreviousMediaItem()")
            triggerPreviousAction()
        }

        override fun seekTo(positionMs: Long) {
            Log.i(DIAG_TAG, "MediaSession command -> seekTo($positionMs)")
            this@MusicPlaybackService.seekTo(positionMs)
            serviceCallback?.onNotificationSeek(positionMs)
        }

        override fun stop() {
            Log.i(DIAG_TAG, "MediaSession command -> stop()")
            this@MusicPlaybackService.pause()
            serviceCallback?.onNotificationPause()
        }
    }

    /**
     * Thread-safe Media3 BitmapLoader reusing the service's supervised scope and applicationContext
     * (preventing Service leaks and unmanaged CoroutineScope allocations) with 512px downsampling.
     */
    private class SoniqBitmapLoader(
        private val appContext: Context,
        private val scope: CoroutineScope
    ) : BitmapLoader {
        override fun supportsMimeType(mimeType: String): Boolean {
            return mimeType.startsWith("image/", ignoreCase = true)
        }

        override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
            val future = SettableFuture.create<Bitmap>()
            scope.launch(Dispatchers.IO) {
                try {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
                    var inSample = 1
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    while (maxDim / inSample > 512) {
                        inSample *= 2
                    }
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = inSample
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    val bmp = BitmapFactory.decodeByteArray(data, 0, data.size, opts)
                    if (bmp != null) {
                        future.set(bmp)
                    } else {
                        future.setException(IllegalArgumentException("Failed to decode artwork bytes"))
                    }
                } catch (t: Throwable) {
                    future.setException(t)
                }
            }
            return future
        }

        override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
            val future = SettableFuture.create<Bitmap>()
            scope.launch(Dispatchers.IO) {
                try {
                    val bmp = AlbumArtworkManager.loadArtworkBitmap(appContext, uri.toString(), targetSize = 512)
                    if (bmp != null) {
                        future.set(bmp)
                    } else {
                        future.setException(IllegalStateException("Artwork unavailable for uri=$uri"))
                    }
                } catch (t: Throwable) {
                    future.setException(t)
                }
            }
            return future
        }
    }
}
