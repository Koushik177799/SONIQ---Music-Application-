package com.example.data.audio

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.data.model.AudioTelemetry
import com.example.data.model.Track
import com.example.data.service.MusicPlaybackService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

enum class RepeatMode {
    OFF, ALL, ONE
}

@Immutable
data class PlaybackState(
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isShuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val stereoBalance: Float = 0f, // -1.0 to 1.0
    val volume: Float = 1.0f,
    val preampGainDb: Float = 0f, // -6dB to +6dB
    val bassBoostStrength: Int = 300, // 0 to 1000
    val trebleBoostStrength: Int = 200, // 0 to 1000
    val virtualizerStrength: Int = 250, // 0 to 1000
    val isVirtualSurroundEnabled: Boolean = true,
    val isEqEnabled: Boolean = true,
    val eqBandGains: List<Float> = List(10) { 0f }, // dB gains -12f to +12f
    val activePresetName: String = "Flat",
    val sleepTimerRemainingSeconds: Int = 0,
    val isSleepTimerEndOfTrack: Boolean = false,
    val visualizerAmplitudes: List<Float> = List(16) { 0.1f },
    val audioOutputDevice: String = "Phone Speaker",
    val audioTelemetry: AudioTelemetry = AudioTelemetry(),
    val lyricsOffsetMs: Long = 0L,
    val errorMessage: String? = null
)

/**
 * Modern Audio Engine backed by ExoPlayer (Jetpack Media3) within the Foreground Service.
 *
 * Coordinates playback state, 10-band hardware equalizer, bass boost, spatializer/virtualizer,
 * real-time telemetry, visualizer synthesis, and sleep timer.
 */
class AudioEngine(private val context: Context) {

    companion object {
        private const val TAG = "AudioEngine"
    }

    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private var playbackService: MusicPlaybackService? = null
    private var isServiceBound = false
    private var pendingTrackRequest: Pair<Track, Long>? = null

    // Audio Effects (attached to ExoPlayer's audioSessionId)
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var currentAudioSessionId: Int = 0

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _visualizerAmplitudes = MutableStateFlow(List(16) { 0.1f })
    val visualizerAmplitudes: StateFlow<List<Float>> = _visualizerAmplitudes.asStateFlow()

    // Event-driven wakeup trigger so progress tracking burns 0 CPU when paused or idle
    private val progressWakeup = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    @Volatile
    var visualizerComputeTicks: Long = 0L
        private set

    private var positionUpdateJob: Job? = null
    private var visualizerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var fadeVolumeJob: Job? = null
    private var fadeMultiplier: Float = 1.0f

    var onTrackCompleted: (() -> Unit)? = null
    var onSleepTimerExpired: (() -> Unit)? = null
    var onHeadphoneConnected: ((isBluetooth: Boolean) -> Unit)? = null
    var onHeadphoneDisconnected: ((isBluetooth: Boolean) -> Unit)? = null

    private fun wakeProgressTracker() {
        progressWakeup.tryEmit(Unit)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service is MusicPlaybackService.LocalBinder) {
                val boundService = service.getService()
                playbackService = boundService
                isServiceBound = true
                Log.d(TAG, "Connected to MusicPlaybackService with ExoPlayer")

                pendingTrackRequest?.let { (track, startPos) ->
                    pendingTrackRequest = null
                    boundService.playTrack(track, startPos)
                    applyVolumeAndBalance()
                } ?: run {
                    if (_playbackState.value.currentTrack == null) {
                        boundService.getActiveTrack()?.let { activeTrack ->
                            val dur = boundService.getDuration().takeIf { it > 0L } ?: activeTrack.durationMs
                            val pos = boundService.getCurrentPosition().coerceAtLeast(0L)
                            _playbackState.value = _playbackState.value.copy(
                                currentTrack = activeTrack,
                                isPlaying = boundService.isPlaying() || boundService.isPlayWhenReady(),
                                isBuffering = boundService.isBuffering(),
                                currentPositionMs = if (dur > 0L) pos.coerceIn(0L, dur) else pos,
                                durationMs = dur,
                                audioTelemetry = AudioTelemetry(
                                    sampleRateHz = if (activeTrack.sampleRateHz > 0) activeTrack.sampleRateHz else 48000,
                                    bitDepth = if (activeTrack.bitDepth > 0) activeTrack.bitDepth else 24,
                                    format = activeTrack.fileFormat.ifBlank { "FLAC" },
                                    bitrateKbps = if (activeTrack.bitrateKbps > 0) activeTrack.bitrateKbps else 920,
                                    channels = "Stereo (2.0)"
                                )
                            )
                        }
                    }
                }

                // Sync initial repeat/shuffle mode with service
                val st = _playbackState.value
                boundService.setRepeatMode(st.repeatMode)
                boundService.setShuffle(st.isShuffle)

                // Check for existing audio session ID
                val sessionId = boundService.getAudioSessionId()
                if (sessionId > 0 && sessionId != currentAudioSessionId) {
                    initAudioEffects(sessionId)
                }
                wakeProgressTracker()
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            playbackService = null
            isServiceBound = false
            Log.d(TAG, "Disconnected from MusicPlaybackService")
        }
    }

    private val audioManager by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshAudioOutputDevice()
            val devices = addedDevices ?: return
            val hasBt = devices.any {
                it.isSink && (it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
            }
            val hasWiredOrHeadphones = devices.any {
                it.isSink && (it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET)
            }
            if (hasBt || hasWiredOrHeadphones) {
                onHeadphoneConnected?.invoke(hasBt)
            }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshAudioOutputDevice()
            val devices = removedDevices ?: return
            val hasBt = devices.any {
                it.isSink && (it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
            }
            val hasAnyHeadphone = hasBt || devices.any {
                it.isSink && (it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET)
            }
            if (hasAnyHeadphone) {
                onHeadphoneDisconnected?.invoke(hasBt)
            }
        }
    }

    init {
        refreshAudioOutputDevice()
        try {
            audioManager?.registerAudioDeviceCallback(audioDeviceCallback, Handler(Looper.getMainLooper()))
        } catch (_: Exception) {}
        bindPlaybackService()
        startVisualizerLoop()
        startProgressTracker()
    }

    fun refreshAudioOutputDevice() {
        val detected = DeviceCompatibilityManager.detectActiveAudioOutputLabel(context)
        if (_playbackState.value.audioOutputDevice != detected) {
            _playbackState.value = _playbackState.value.copy(audioOutputDevice = detected)
            val current = _playbackState.value.currentTrack
            if (current != null) {
                getService()?.updateNotification(
                    title = current.title,
                    artist = current.artist,
                    isPlaying = _playbackState.value.isPlaying,
                    album = current.album,
                    durationMs = _playbackState.value.durationMs,
                    positionMs = _playbackState.value.currentPositionMs,
                    coverUrl = current.coverUrl,
                    audioOutputDevice = detected
                )
            }
        }
    }

    private fun bindPlaybackService() {
        try {
            val intent = Intent(context, MusicPlaybackService::class.java).apply {
                action = MusicPlaybackService.ACTION_LOCAL_BIND
            }
            context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        } catch (e: Exception) {
            Log.e(TAG, "Error binding to MusicPlaybackService: ${e.message}")
        }
    }

    private fun getService(): MusicPlaybackService? {
        return playbackService ?: MusicPlaybackService.currentServiceInstance
    }

    /**
     * Applies saved DSP settings on app launch before playback begins.
     */
    fun applyInitialDspSettings(
        bassStrength: Int,
        trebleStrength: Int,
        virtualizerStrength: Int,
        stereoBalance: Float,
        preampGainDb: Float,
        isEqEnabled: Boolean = true,
        eqBandGains: List<Float> = List(10) { 0f },
        activePresetName: String = "Flat",
        isVirtualSurroundEnabled: Boolean = true
    ) {
        val normalizedGains = if (eqBandGains.size == 10) {
            eqBandGains.map { it.coerceIn(-12f, 12f) }
        } else List(10) { 0f }
        _playbackState.value = _playbackState.value.copy(
            bassBoostStrength = bassStrength.coerceIn(0, 1000),
            trebleBoostStrength = trebleStrength.coerceIn(0, 1000),
            virtualizerStrength = virtualizerStrength.coerceIn(0, 1000),
            stereoBalance = stereoBalance.coerceIn(-1f, 1f),
            preampGainDb = preampGainDb.coerceIn(-6f, 6f),
            isEqEnabled = isEqEnabled,
            eqBandGains = normalizedGains,
            activePresetName = activePresetName.ifBlank { "Flat" },
            isVirtualSurroundEnabled = isVirtualSurroundEnabled
        )
        try {
            equalizer?.enabled = isEqEnabled
            applyEqGains(normalizedGains)
            virtualizer?.enabled = isVirtualSurroundEnabled
            if (isVirtualSurroundEnabled) {
                virtualizer?.setStrength(virtualizerStrength.coerceIn(0, 1000).toShort())
            }
        } catch (_: Exception) {}
        applyVolumeAndBalance()
    }

    /**
     * Restores last played track & timestamp in a paused state on startup so users can
     * immediately resume where they left off without sudden unwanted audio playback.
     */
    fun restorePausedTrackPosition(track: Track, positionMs: Long) {
        if (_playbackState.value.currentTrack != null) return
        val dur = track.durationMs.coerceAtLeast(1L)
        val safePos = positionMs.coerceIn(0L, dur)
        _playbackState.value = _playbackState.value.copy(
            currentTrack = track,
            isPlaying = false,
            isBuffering = false,
            currentPositionMs = safePos,
            durationMs = dur,
            audioTelemetry = AudioTelemetry(
                sampleRateHz = if (track.sampleRateHz > 0) track.sampleRateHz else 48000,
                bitDepth = if (track.bitDepth > 0) track.bitDepth else 24,
                format = track.fileFormat.ifBlank { "FLAC" },
                bitrateKbps = if (track.bitrateKbps > 0) track.bitrateKbps else 920,
                channels = "Stereo (2.0)"
            )
        )
    }

    /**
     * Plays a track using ExoPlayer inside the foreground service with optional fade-in.
     */
    fun playTrack(track: Track, startPositionMs: Long = 0L, fadeInMs: Int = 0) {
        scope.launch {
            try {
                fadeVolumeJob?.cancel()
                fadeMultiplier = if (fadeInMs > 50) 0.08f else 1.0f

                val telemetry = AudioTelemetry(
                    sampleRateHz = if (track.sampleRateHz > 0) track.sampleRateHz else 48000,
                    bitDepth = if (track.bitDepth > 0) track.bitDepth else 24,
                    format = track.fileFormat.ifBlank { "FLAC" },
                    bitrateKbps = if (track.bitrateKbps > 0) track.bitrateKbps else 920,
                    channels = "Stereo (2.0)"
                )

                val initialDur = track.durationMs.coerceAtLeast(1L)
                _playbackState.value = _playbackState.value.copy(
                    currentTrack = track,
                    isPlaying = true,
                    isBuffering = true,
                    currentPositionMs = startPositionMs.coerceIn(0L, initialDur),
                    durationMs = initialDur,
                    audioTelemetry = telemetry,
                    errorMessage = null
                )
                wakeProgressTracker()

                // Ensure service is launched and running as a Foreground Service
                MusicPlaybackService.startAndSync(
                    context = context,
                    title = track.title,
                    artist = track.artist,
                    isPlaying = true,
                    album = track.album,
                    durationMs = initialDur,
                    positionMs = startPositionMs,
                    coverUrl = track.coverUrl,
                    audioOutputDevice = _playbackState.value.audioOutputDevice
                )

                // Dispatch track to ExoPlayer
                val immediateService = getService()
                if (immediateService != null) {
                    pendingTrackRequest = null
                    immediateService.playTrack(track, startPositionMs)
                    val sessionId = immediateService.getAudioSessionId()
                    if (sessionId > 0 && sessionId != currentAudioSessionId) {
                        initAudioEffects(sessionId)
                    }
                    applyVolumeAndBalance()
                    if (fadeInMs > 50) {
                        startVolumeFade(from = 0.08f, to = 1.0f, durationMs = fadeInMs)
                    }
                    if (_playbackState.value.currentTrack?.id == track.id) {
                        _playbackState.value = _playbackState.value.copy(
                            isPlaying = true,
                            isBuffering = immediateService.isBuffering()
                        )
                    }
                } else {
                    // Hold pending request until service binds; also retry briefly
                    pendingTrackRequest = track to startPositionMs
                    bindPlaybackService()
                    repeat(15) {
                        delay(100L)
                        val bound = getService()
                        if (bound != null) {
                            if (pendingTrackRequest?.first?.id == track.id) {
                                pendingTrackRequest = null
                                bound.playTrack(track, startPositionMs)
                                val sessionId = bound.getAudioSessionId()
                                if (sessionId > 0 && sessionId != currentAudioSessionId) {
                                    initAudioEffects(sessionId)
                                }
                                applyVolumeAndBalance()
                                if (fadeInMs > 50) {
                                    startVolumeFade(from = 0.08f, to = 1.0f, durationMs = fadeInMs)
                                }
                            }
                            return@launch
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error playing track via ExoPlayer", e)
                fadeMultiplier = 1.0f
                _playbackState.value = _playbackState.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = e.message ?: "Unable to play track with ExoPlayer"
                )
            }
        }
    }

    private fun startVolumeFade(
        from: Float,
        to: Float,
        durationMs: Int,
        onFinished: (() -> Unit)? = null
    ) {
        fadeVolumeJob?.cancel()
        val safeDur = durationMs.coerceIn(50, 5000)
        fadeVolumeJob = scope.launch {
            val steps = (safeDur / 40).coerceIn(4, 50)
            val stepDelay = (safeDur / steps).toLong().coerceAtLeast(16L)
            for (i in 1..steps) {
                val frac = i.toFloat() / steps.toFloat()
                fadeMultiplier = from + (to - from) * frac
                applyVolumeAndBalance()
                delay(stepDelay)
            }
            fadeMultiplier = to
            applyVolumeAndBalance()
            onFinished?.invoke()
        }
    }

    fun togglePlayPause(fadeInMs: Int = 0, fadeOutMs: Int = 0) {
        val service = getService()
        if (service != null) {
            val active = service.isPlaying() || service.isPlayWhenReady() || _playbackState.value.isPlaying
            if (active) {
                pause(fadeOutMs)
            } else {
                val track = _playbackState.value.currentTrack
                if (service.getActiveTrack() == null && track != null) {
                    playTrack(track, _playbackState.value.currentPositionMs, fadeInMs)
                } else {
                    resume(fadeInMs)
                }
            }
        } else {
            val cur = _playbackState.value.isPlaying
            val track = _playbackState.value.currentTrack
            if (!cur && track != null) {
                playTrack(track, _playbackState.value.currentPositionMs, fadeInMs)
            } else {
                _playbackState.value = _playbackState.value.copy(isPlaying = !cur)
                wakeProgressTracker()
            }
        }
    }

    fun pause(fadeOutMs: Int = 0) {
        fadeVolumeJob?.cancel()
        if (fadeOutMs > 50 && _playbackState.value.isPlaying && getService() != null) {
            _playbackState.value = _playbackState.value.copy(isPlaying = false, isBuffering = false)
            startVolumeFade(from = fadeMultiplier, to = 0.02f, durationMs = fadeOutMs) {
                getService()?.pause()
                fadeMultiplier = 1.0f
                applyVolumeAndBalance()
            }
        } else {
            getService()?.pause()
            fadeMultiplier = 1.0f
            applyVolumeAndBalance()
            _playbackState.value = _playbackState.value.copy(isPlaying = false, isBuffering = false)
        }
    }

    fun resume(fadeInMs: Int = 0) {
        fadeVolumeJob?.cancel()
        val service = getService()
        val track = _playbackState.value.currentTrack
        if (service != null && service.getActiveTrack() == null && track != null) {
            playTrack(track, _playbackState.value.currentPositionMs, fadeInMs)
            return
        }
        if (service != null) {
            if (fadeInMs > 50) {
                fadeMultiplier = 0.08f
                applyVolumeAndBalance()
            } else {
                fadeMultiplier = 1.0f
                applyVolumeAndBalance()
            }
            service.resume()
            _playbackState.value = _playbackState.value.copy(
                isPlaying = true,
                isBuffering = service.isBuffering()
            )
            if (fadeInMs > 50) {
                startVolumeFade(from = 0.08f, to = 1.0f, durationMs = fadeInMs)
            }
        } else if (track != null) {
            playTrack(track, _playbackState.value.currentPositionMs, fadeInMs)
        } else {
            _playbackState.value = _playbackState.value.copy(isPlaying = true)
        }
        wakeProgressTracker()
    }

    fun syncPlayingStateFromService(isPlaying: Boolean) {
        if (_playbackState.value.isPlaying != isPlaying) {
            _playbackState.value = _playbackState.value.copy(
                isPlaying = isPlaying,
                isBuffering = if (!isPlaying) false else _playbackState.value.isBuffering
            )
            if (isPlaying) wakeProgressTracker()
        }
    }

    fun onServicePlaybackStateUpdated(
        isPlaying: Boolean,
        isBuffering: Boolean,
        positionMs: Long,
        durationMs: Long
    ) {
        val cur = _playbackState.value
        val service = getService()
        val safeDur = when {
            durationMs > 0L -> durationMs
            cur.durationMs > 0L -> cur.durationMs
            else -> cur.currentTrack?.durationMs ?: 0L
        }.coerceAtLeast(0L)
        val effectivePlaying = isPlaying || (isBuffering && (service?.isPlayWhenReady() == true))
        val safePos = if (safeDur > 0L) positionMs.coerceIn(0L, safeDur) else positionMs.coerceAtLeast(0L)
        _playbackState.value = cur.copy(
            isPlaying = effectivePlaying,
            isBuffering = isBuffering,
            currentPositionMs = safePos,
            durationMs = safeDur
        )
        if (effectivePlaying || isBuffering) wakeProgressTracker()
    }

    fun setPlaybackError(message: String) {
        _playbackState.value = _playbackState.value.copy(
            isPlaying = false,
            isBuffering = false,
            errorMessage = message
        )
    }

    fun seekTo(positionMs: Long) {
        val cur = _playbackState.value
        val service = getService()
        val maxDur = maxOf(
            cur.durationMs,
            cur.currentTrack?.durationMs ?: 0L,
            service?.getDuration() ?: 0L,
            1L
        )
        val clamped = positionMs.coerceIn(0L, maxDur)
        service?.seekTo(clamped)
        _playbackState.value = cur.copy(
            currentPositionMs = clamped,
            durationMs = maxDur
        )
        wakeProgressTracker()
    }

    fun updateCurrentTrackCover(coverUrl: String) {
        val cur = _playbackState.value.currentTrack ?: return
        val updatedTrack = cur.copy(coverUrl = coverUrl)
        _playbackState.value = _playbackState.value.copy(currentTrack = updatedTrack)
        getService()?.updateNotification(
            title = updatedTrack.title,
            artist = updatedTrack.artist,
            isPlaying = _playbackState.value.isPlaying,
            album = updatedTrack.album,
            durationMs = _playbackState.value.durationMs,
            positionMs = _playbackState.value.currentPositionMs,
            coverUrl = coverUrl,
            audioOutputDevice = _playbackState.value.audioOutputDevice
        )
    }

    fun updateCurrentTrackFavorite(isFavorite: Boolean) {
        val cur = _playbackState.value.currentTrack ?: return
        _playbackState.value = _playbackState.value.copy(currentTrack = cur.copy(isFavorite = isFavorite))
    }

    fun updateCurrentTrack(track: Track) {
        val cur = _playbackState.value.currentTrack ?: return
        if (cur.id == track.id) {
            _playbackState.value = _playbackState.value.copy(currentTrack = track)
        }
    }

    fun toggleShuffle() {
        val newShuffle = !_playbackState.value.isShuffle
        _playbackState.value = _playbackState.value.copy(isShuffle = newShuffle)
        getService()?.setShuffle(newShuffle)
    }

    fun cycleRepeatMode() {
        val nextMode = when (_playbackState.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _playbackState.value = _playbackState.value.copy(repeatMode = nextMode)
        getService()?.setRepeatMode(nextMode)
    }

    fun syncQueueSnapshot(tracks: List<Track>) {
        val state = _playbackState.value
        getService()?.updateQueueSnapshot(tracks, state.isShuffle, state.repeatMode)
    }

    // =========================================================================
    // AUDIO EFFECTS (EXOPLAYER AUDIO SESSION ATTACHMENT)
    // =========================================================================

    private fun initAudioEffects(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        currentAudioSessionId = audioSessionId

        try {
            equalizer?.release()
            bassBoost?.release()
            virtualizer?.release()

            equalizer = Equalizer(0, audioSessionId).apply {
                enabled = _playbackState.value.isEqEnabled
            }
            bassBoost = BassBoost(0, audioSessionId).apply {
                enabled = true
                setStrength(_playbackState.value.bassBoostStrength.toShort())
            }
            virtualizer = Virtualizer(0, audioSessionId).apply {
                enabled = _playbackState.value.isVirtualSurroundEnabled
                setStrength(_playbackState.value.virtualizerStrength.toShort())
            }

            applyEqGains(_playbackState.value.eqBandGains)
            Log.d(TAG, "Audio effects successfully attached to ExoPlayer session $audioSessionId")
        } catch (e: Exception) {
            Log.w(TAG, "Audio effects init error: ${e.message}")
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        _playbackState.value = _playbackState.value.copy(isEqEnabled = enabled)
        try {
            equalizer?.enabled = enabled
        } catch (ignored: Exception) {}
    }

    fun setBandGain(bandIndex: Int, gainDb: Float) {
        val currentGains = _playbackState.value.eqBandGains.toMutableList()
        if (bandIndex in currentGains.indices) {
            currentGains[bandIndex] = gainDb.coerceIn(-12f, 12f)
            _playbackState.value = _playbackState.value.copy(
                eqBandGains = currentGains,
                activePresetName = "Custom"
            )
            applyEqGains(currentGains)
        }
    }

    fun applyPreset(presetName: String, bandGains: List<Float>, bass: Int = 300, virt: Int = 250) {
        _playbackState.value = _playbackState.value.copy(
            activePresetName = presetName,
            eqBandGains = bandGains,
            bassBoostStrength = bass,
            virtualizerStrength = virt
        )
        applyEqGains(bandGains)
        setBassBoost(bass)
        setVirtualSurround(_playbackState.value.isVirtualSurroundEnabled, virt)
    }

    private fun applyEqGains(gains: List<Float>) {
        if (gains.isEmpty()) return
        try {
            equalizer?.let { eq ->
                val numBands = eq.numberOfBands.toInt().coerceAtLeast(1)
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                val totalUi = gains.size
                for (hwBand in 0 until numBands) {
                    val mappedGains = gains.indices
                        .filter { idx -> ((idx * numBands) / totalUi).coerceIn(0, numBands - 1) == hwBand }
                        .map { gains[it] }
                    val avgDb = if (mappedGains.isNotEmpty()) {
                        mappedGains.average().toFloat()
                    } else {
                        val fallbackIdx = ((hwBand * totalUi) / numBands).coerceIn(0, totalUi - 1)
                        gains[fallbackIdx]
                    }
                    val targetMb = (avgDb * 100f).toInt()
                    val clampedMb = targetMb.coerceIn(minLevel, maxLevel).toShort()
                    eq.setBandLevel(hwBand.toShort(), clampedMb)
                }
            }
        } catch (ignored: Exception) {}
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _playbackState.value = _playbackState.value.copy(bassBoostStrength = clamped)
        try {
            bassBoost?.setStrength(clamped.toShort())
        } catch (ignored: Exception) {}
    }

    fun setTrebleBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _playbackState.value = _playbackState.value.copy(trebleBoostStrength = clamped)
        try {
            equalizer?.let { eq ->
                val topBand = (eq.numberOfBands - 1).toShort()
                val gain = ((clamped / 1000f) * 8f * 100).toInt().toShort()
                eq.setBandLevel(topBand, gain)
            }
        } catch (ignored: Exception) {}
    }

    fun setVirtualSurround(enabled: Boolean, strength: Int = 250) {
        val clamped = strength.coerceIn(0, 1000)
        _playbackState.value = _playbackState.value.copy(
            isVirtualSurroundEnabled = enabled,
            virtualizerStrength = clamped
        )
        try {
            virtualizer?.enabled = enabled
            if (enabled) {
                virtualizer?.setStrength(clamped.toShort())
            }
        } catch (ignored: Exception) {}
    }

    fun setStereoBalance(balance: Float) {
        _playbackState.value = _playbackState.value.copy(stereoBalance = balance.coerceIn(-1.0f, 1.0f))
        applyVolumeAndBalance()
    }

    fun setPreampGain(gainDb: Float) {
        _playbackState.value = _playbackState.value.copy(preampGainDb = gainDb.coerceIn(-6.0f, 6.0f))
        applyVolumeAndBalance()
    }

    fun setMasterVolume(vol: Float) {
        _playbackState.value = _playbackState.value.copy(volume = vol.coerceIn(0.0f, 1.0f))
        applyVolumeAndBalance()
    }

    private fun applyVolumeAndBalance() {
        val service = getService() ?: return
        val masterVol = _playbackState.value.volume
        val preampFactor = (10.0.pow(_playbackState.value.preampGainDb / 20.0)).toFloat()
        val calculatedVol = (masterVol * preampFactor * fadeMultiplier).coerceIn(0f, 1f)
        service.setVolume(calculatedVol)
    }

    fun setLyricsOffsetMs(offsetMs: Long) {
        _playbackState.value = _playbackState.value.copy(lyricsOffsetMs = offsetMs)
    }

    // =========================================================================
    // SLEEP TIMER & FADE OUT
    // =========================================================================

    fun startSleepTimer(minutes: Int, fadeOutEnabled: Boolean = true) {
        sleepTimerJob?.cancel()
        MusicPlaybackService.sleepTimerEndOfTrack = false
        if (minutes <= 0) {
            cancelSleepTimer()
            return
        }

        var totalSeconds = minutes * 60
        _playbackState.value = _playbackState.value.copy(
            sleepTimerRemainingSeconds = totalSeconds,
            isSleepTimerEndOfTrack = false
        )

        sleepTimerJob = scope.launch {
            while (totalSeconds > 0 && isActive) {
                delay(1000L)
                totalSeconds--
                _playbackState.value = _playbackState.value.copy(sleepTimerRemainingSeconds = totalSeconds)

                // Smoothly fade out in the last 15 seconds if enabled
                if (fadeOutEnabled && totalSeconds in 1..15) {
                    val fadeVol = totalSeconds / 15f
                    setMasterVolume(fadeVol)
                }
            }
            if (totalSeconds <= 0) {
                pause()
                setMasterVolume(1.0f)
                _playbackState.value = _playbackState.value.copy(
                    sleepTimerRemainingSeconds = 0,
                    isSleepTimerEndOfTrack = false
                )
                onSleepTimerExpired?.invoke()
            }
        }
    }

    fun startSleepTimerEndOfTrack() {
        sleepTimerJob?.cancel()
        MusicPlaybackService.sleepTimerEndOfTrack = true
        _playbackState.value = _playbackState.value.copy(
            isSleepTimerEndOfTrack = true,
            sleepTimerRemainingSeconds = 0
        )
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        MusicPlaybackService.sleepTimerEndOfTrack = false
        setMasterVolume(1.0f)
        _playbackState.value = _playbackState.value.copy(
            sleepTimerRemainingSeconds = 0,
            isSleepTimerEndOfTrack = false
        )
    }

    // =========================================================================
    // PROGRESS TRACKING & VISUALIZER
    // =========================================================================

    private fun startProgressTracker() {
        positionUpdateJob?.cancel()
        positionUpdateJob = scope.launch {
            while (isActive) {
                var shouldContinuePolling = false
                try {
                    val service = getService()
                    if (service != null) {
                        pendingTrackRequest?.let { (track, startPos) ->
                            pendingTrackRequest = null
                            service.playTrack(track, startPos)
                            applyVolumeAndBalance()
                        }

                        val cur = _playbackState.value
                        val isPlaying = service.isPlaying()
                        val isBuffering = service.isBuffering()
                        val effectivePlaying = isPlaying || (isBuffering && service.isPlayWhenReady())
                        val dur = service.getDuration().takeIf { it > 0L }
                            ?: cur.durationMs.takeIf { it > 0L }
                            ?: (cur.currentTrack?.durationMs ?: 0L)
                        val rawPos = service.getCurrentPosition().coerceAtLeast(0L)
                        val pos = if (dur > 0L) rawPos.coerceIn(0L, dur) else rawPos

                        if (pos != cur.currentPositionMs ||
                            dur != cur.durationMs ||
                            effectivePlaying != cur.isPlaying ||
                            isBuffering != cur.isBuffering
                        ) {
                            _playbackState.value = cur.copy(
                                currentPositionMs = pos,
                                durationMs = dur,
                                isPlaying = effectivePlaying,
                                isBuffering = isBuffering
                            )
                        }

                        val sessionId = service.getAudioSessionId()
                        if (sessionId > 0 && sessionId != currentAudioSessionId) {
                            initAudioEffects(sessionId)
                        }

                        shouldContinuePolling = effectivePlaying || isBuffering || pendingTrackRequest != null
                    } else {
                        shouldContinuePolling = pendingTrackRequest != null
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Progress tracker poll error: ${e.message}")
                }

                if (shouldContinuePolling) {
                    delay(250L)
                } else {
                    // Park completely when paused or idle (0% CPU, 0 Main-thread wakeups)
                    progressWakeup.first()
                }
            }
        }
    }

    /**
     * Runs strictly off the Main Thread (Dispatchers.Default) and parks completely
     * whenever NO UI composable is observing [visualizerAmplitudes] or playback is paused.
     * Eliminates 16.6 Hz main-thread allocations while scrolling lists.
     */
    private fun startVisualizerLoop() {
        visualizerJob?.cancel()
        visualizerJob = scope.launch(Dispatchers.Default) {
            var step = 0.0
            val idleAmplitudes = List(16) { 0.05f }
            while (isActive) {
                try {
                    // Suspend with 0 CPU & 0 allocations whenever no visualizer UI is visible
                    if (_visualizerAmplitudes.subscriptionCount.value == 0) {
                        _visualizerAmplitudes.subscriptionCount.first { it > 0 }
                    }

                    val state = _playbackState.value
                    if (!state.isPlaying) {
                        if (_visualizerAmplitudes.value != idleAmplitudes) {
                            _visualizerAmplitudes.value = idleAmplitudes
                        }
                        // Suspend until playback actually starts again
                        _playbackState.first { it.isPlaying }
                        continue
                    }

                    val bass = state.bassBoostStrength / 1000f
                    val eqGains = state.eqBandGains
                    val amplitudes = List(16) { index ->
                        val baseFreq = (index + 1) * 0.4
                        val eqFactor = if (index < eqGains.size) (eqGains[index] + 12f) / 24f else 0.5f
                        val wave1 = (sin(step * baseFreq + index * 0.5) + 1.0) / 2.0
                        val wave2 = (cos(step * 1.5 - index * 0.3) + 1.0) / 2.0
                        val bassBoostEffect = if (index < 4) bass * 0.35f else 0f
                        val raw = (wave1 * 0.6 + wave2 * 0.4) * (0.4f + eqFactor * 0.6f) + bassBoostEffect
                        max(0.08f, min(1.0f, raw.toFloat()))
                    }
                    visualizerComputeTicks++
                    _visualizerAmplitudes.value = amplitudes
                    step += 0.2
                    delay(66L)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Visualizer loop error: ${e.message}")
                    delay(200L)
                }
            }
        }
    }

    fun release() {
        positionUpdateJob?.cancel()
        visualizerJob?.cancel()
        sleepTimerJob?.cancel()
        fadeVolumeJob?.cancel()
        try {
            audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback)
        } catch (_: Exception) {}
        if (isServiceBound) {
            try {
                context.unbindService(serviceConnection)
            } catch (_: Exception) {}
            isServiceBound = false
        }
        try {
            equalizer?.release()
            bassBoost?.release()
            virtualizer?.release()
        } catch (ignored: Exception) {}
    }
}
