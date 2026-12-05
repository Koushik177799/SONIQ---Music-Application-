package com.example.data.audio

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.example.data.model.AudioTelemetry
import com.example.data.model.Track
import com.example.data.service.MusicPlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val audioOutputDevice: String = "Hi-Fi Studio DAC (24-bit / 96kHz)",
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

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var playbackService: MusicPlaybackService? = null
    private var isServiceBound = false

    // Audio Effects (attached to ExoPlayer's audioSessionId)
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var currentAudioSessionId: Int = 0

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private var positionUpdateJob: Job? = null
    private var visualizerJob: Job? = null
    private var sleepTimerJob: Job? = null

    var onTrackCompleted: (() -> Unit)? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service is MusicPlaybackService.LocalBinder) {
                playbackService = service.getService()
                isServiceBound = true
                Log.d(TAG, "Connected to MusicPlaybackService with ExoPlayer")

                // Check for existing audio session ID
                val sessionId = playbackService?.getAudioSessionId() ?: 0
                if (sessionId > 0 && sessionId != currentAudioSessionId) {
                    initAudioEffects(sessionId)
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            playbackService = null
            isServiceBound = false
            Log.d(TAG, "Disconnected from MusicPlaybackService")
        }
    }

    init {
        bindPlaybackService()
        startVisualizerLoop()
        startProgressTracker()
    }

    private fun bindPlaybackService() {
        try {
            val intent = Intent(context, MusicPlaybackService::class.java)
            context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        } catch (e: Exception) {
            Log.e(TAG, "Error binding to MusicPlaybackService: ${e.message}")
        }
    }

    private fun getService(): MusicPlaybackService? {
        return playbackService ?: MusicPlaybackService.currentServiceInstance
    }

    /**
     * Plays a track using ExoPlayer inside the foreground service.
     */
    fun playTrack(track: Track, startPositionMs: Long = 0L) {
        scope.launch {
            try {
                val telemetry = AudioTelemetry(
                    sampleRateHz = if (track.sampleRateHz > 0) track.sampleRateHz else 48000,
                    bitDepth = if (track.bitDepth > 0) track.bitDepth else 24,
                    format = track.fileFormat.ifBlank { "FLAC" },
                    bitrateKbps = if (track.bitrateKbps > 0) track.bitrateKbps else 920,
                    channels = "Stereo (2.0)"
                )

                _playbackState.value = _playbackState.value.copy(
                    currentTrack = track,
                    isBuffering = true,
                    currentPositionMs = startPositionMs,
                    durationMs = track.durationMs,
                    audioTelemetry = telemetry,
                    errorMessage = null
                )

                // Ensure service is launched and running as a Foreground Service
                MusicPlaybackService.startAndSync(
                    context = context,
                    title = track.title,
                    artist = track.artist,
                    isPlaying = true,
                    album = track.album,
                    durationMs = track.durationMs,
                    positionMs = startPositionMs,
                    coverUrl = track.coverUrl,
                    audioOutputDevice = _playbackState.value.audioOutputDevice
                )

                // Dispatch track to ExoPlayer
                val service = getService()
                if (service != null) {
                    service.playTrack(track, startPositionMs)
                    val sessionId = service.getAudioSessionId()
                    if (sessionId > 0 && sessionId != currentAudioSessionId) {
                        initAudioEffects(sessionId)
                    }
                    applyVolumeAndBalance()
                } else {
                    // Small fallback wait if service is binding
                    delay(200L)
                    getService()?.let { s ->
                        s.playTrack(track, startPositionMs)
                        val sessionId = s.getAudioSessionId()
                        if (sessionId > 0 && sessionId != currentAudioSessionId) {
                            initAudioEffects(sessionId)
                        }
                        applyVolumeAndBalance()
                    }
                }

                _playbackState.value = _playbackState.value.copy(
                    isPlaying = true,
                    isBuffering = false
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error playing track via ExoPlayer", e)
                _playbackState.value = _playbackState.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = e.message ?: "Unable to play track with ExoPlayer"
                )
            }
        }
    }

    fun togglePlayPause() {
        val service = getService()
        if (service != null) {
            val wasPlaying = service.isPlaying()
            service.togglePlayPause()
            _playbackState.value = _playbackState.value.copy(isPlaying = !wasPlaying)
        } else {
            val cur = _playbackState.value.isPlaying
            _playbackState.value = _playbackState.value.copy(isPlaying = !cur)
        }
    }

    fun pause() {
        getService()?.pause()
        _playbackState.value = _playbackState.value.copy(isPlaying = false)
    }

    fun resume() {
        getService()?.resume()
        _playbackState.value = _playbackState.value.copy(isPlaying = true)
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _playbackState.value.durationMs)
        getService()?.seekTo(clamped)
        _playbackState.value = _playbackState.value.copy(currentPositionMs = clamped)
    }

    fun updateCurrentTrackCover(coverUrl: String) {
        val cur = _playbackState.value.currentTrack ?: return
        _playbackState.value = _playbackState.value.copy(currentTrack = cur.copy(coverUrl = coverUrl))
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
            try {
                equalizer?.let { eq ->
                    if (bandIndex < eq.numberOfBands) {
                        val range = eq.bandLevelRange
                        val minLevel = range[0].toInt()
                        val maxLevel = range[1].toInt()
                        val targetMb = (currentGains[bandIndex] * 100).toInt()
                        val clampedMb = targetMb.coerceIn(minLevel, maxLevel).toShort()
                        eq.setBandLevel(bandIndex.toShort(), clampedMb)
                    }
                }
            } catch (ignored: Exception) {}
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
        try {
            equalizer?.let { eq ->
                val numBands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                for (i in 0 until min(numBands, gains.size)) {
                    val targetMb = (gains[i] * 100).toInt()
                    val clampedMb = targetMb.coerceIn(minLevel, maxLevel).toShort()
                    eq.setBandLevel(i.toShort(), clampedMb)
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
        val balance = _playbackState.value.stereoBalance
        val masterVol = _playbackState.value.volume
        val preampFactor = (10.0.pow(_playbackState.value.preampGainDb / 20.0)).toFloat()
        val calculatedVol = (masterVol * preampFactor).coerceIn(0f, 1f)
        service.setVolume(calculatedVol)
    }

    fun setLyricsOffsetMs(offsetMs: Long) {
        _playbackState.value = _playbackState.value.copy(lyricsOffsetMs = offsetMs)
    }

    // =========================================================================
    // SLEEP TIMER & FADE OUT
    // =========================================================================

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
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

                // Smoothly fade out in the last 15 seconds
                if (totalSeconds in 1..15) {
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
            }
        }
    }

    fun startSleepTimerEndOfTrack() {
        sleepTimerJob?.cancel()
        _playbackState.value = _playbackState.value.copy(
            isSleepTimerEndOfTrack = true,
            sleepTimerRemainingSeconds = 0
        )
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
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
                val service = getService()
                if (service != null) {
                    val isPlaying = service.isPlaying()
                    val pos = service.getCurrentPosition()
                    val dur = service.getDuration().coerceAtLeast(1L)
                    val isBuffering = service.isBuffering()

                    _playbackState.value = _playbackState.value.copy(
                        currentPositionMs = pos,
                        durationMs = dur,
                        isPlaying = isPlaying,
                        isBuffering = isBuffering
                    )

                    // Check for audio session ID updates
                    val sessionId = service.getAudioSessionId()
                    if (sessionId > 0 && sessionId != currentAudioSessionId) {
                        initAudioEffects(sessionId)
                    }
                }
                delay(200L)
            }
        }
    }

    private fun startVisualizerLoop() {
        visualizerJob?.cancel()
        visualizerJob = scope.launch {
            var step = 0.0
            while (isActive) {
                val isPlaying = _playbackState.value.isPlaying
                val bass = _playbackState.value.bassBoostStrength / 1000f
                val eqGains = _playbackState.value.eqBandGains

                val amplitudes = List(16) { index ->
                    if (!isPlaying) {
                        0.05f
                    } else {
                        val baseFreq = (index + 1) * 0.4
                        val eqFactor = if (index < eqGains.size) (eqGains[index] + 12f) / 24f else 0.5f
                        val wave1 = (sin(step * baseFreq + index * 0.5) + 1.0) / 2.0
                        val wave2 = (cos(step * 1.5 - index * 0.3) + 1.0) / 2.0
                        val bassBoostEffect = if (index < 4) bass * 0.35f else 0f
                        val raw = (wave1 * 0.6 + wave2 * 0.4) * (0.4f + eqFactor * 0.6f) + bassBoostEffect
                        max(0.08f, min(1.0f, raw.toFloat()))
                    }
                }
                _playbackState.value = _playbackState.value.copy(visualizerAmplitudes = amplitudes)
                step += 0.2
                delay(60L) // ~16 FPS visualizer animation
            }
        }
    }

    fun release() {
        positionUpdateJob?.cancel()
        visualizerJob?.cancel()
        sleepTimerJob?.cancel()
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
