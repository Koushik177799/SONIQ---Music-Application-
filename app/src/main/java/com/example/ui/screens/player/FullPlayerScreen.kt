package com.example.ui.screens.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.audio.RepeatMode
import com.example.data.model.ArtworkStyle
import com.example.data.model.Track
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SoniqArtworkImage
import com.example.ui.components.SyncedLyricsView
import com.example.ui.components.VisualizerView
import com.example.ui.theme.isMaterial3
import com.example.ui.viewmodel.SoniqViewModel
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Full-screen music player layout with an Apple Music-inspired Liquid Glass aesthetic,
 * integrating responsive playback controls, a luminous frosted glass seek bar,
 * and a dynamic blur background effect that adapts to the current album artwork.
 */
@Composable
fun FullPlayerScreen(
    viewModel: SoniqViewModel,
    onClose: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playbackState by viewModel.playbackState.collectAsState()
    val currentTrack: Track = playbackState.currentTrack ?: return
    val lyrics by viewModel.parsedLyrics.collectAsState()
    val settings by viewModel.playerSettings.collectAsState()

    val initialMode by viewModel.initialPlayerViewMode.collectAsState()
    // 0 = Artwork (Classic), 1 = Fullscreen Lyrics, 2 = Acoustic Visualizer
    var selectedViewMode by remember(initialMode) { mutableIntStateOf(initialMode) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekProgress by remember { mutableFloatStateOf(0f) }
    var volumeLevel by remember { mutableFloatStateOf(playbackState.volume) }
    var showAudioInfoDialog by remember { mutableStateOf(false) }

    // Vinyl spinning animation for VINYL artwork style
    val infiniteTransition = rememberInfiniteTransition(label = "vinyl")
    val vinylRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4500, easing = LinearEasing),
            repeatMode = AnimRepeatMode.Restart
        ),
        label = "rotation"
    )

    // Dynamic ambient pulse when music is actively playing
    val ambientPulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = AnimRepeatMode.Reverse
        ),
        label = "ambientPulse"
    )

    // Ambient floating glow phase
    val glowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.2831853f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = AnimRepeatMode.Restart
        ),
        label = "glowPhase"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val colorScheme = MaterialTheme.colorScheme
    val isM3 = MaterialTheme.isMaterial3

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isM3) colorScheme.background else Color(0xFF03050B))
            .testTag("full_player_screen")
    ) {
        if (isM3) {
            // Material 3 Expressive Tonal Backdrop
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colorScheme.primaryContainer.copy(alpha = 0.42f),
                                colorScheme.background,
                                colorScheme.surfaceContainerLow
                            )
                        )
                    )
            )
        } else {
            // ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            // 1. iOS 26 DYNAMIC BLUR BACKGROUND (ADAPTS TO CURRENT ALBUM ARTWORK)
            // ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            Crossfade(
                targetState = currentTrack.coverUrl,
                animationSpec = tween(700),
                label = "coverCrossfade"
            ) { coverUrl ->
                Box(modifier = Modifier.fillMaxSize()) {
                    // Scaled blurred cover image
                    AsyncImage(
                        model = coverUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(if (playbackState.isPlaying) ambientPulse * 1.18f else 1.18f)
                            .blur(radius = 85.dp),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            // Ambient Floating Aurora Orbs (Tied to theme accent & cover palette)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height

                // Orb 1: Upper-left primary accent glow
                val orb1X = width * 0.30f + cos(glowPhase) * 60f
                val orb1Y = height * 0.25f + sin(glowPhase) * 50f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.40f),
                            primaryColor.copy(alpha = 0.15f),
                            Color.Transparent
                        ),
                        center = Offset(orb1X, orb1Y),
                        radius = width * 0.70f
                    )
                )

                // Orb 2: Lower-right complementary purple/pink glow
                val orb2X = width * 0.70f + sin(glowPhase * 0.8f) * 60f
                val orb2Y = height * 0.70f + cos(glowPhase * 0.8f) * 60f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF9D4EDD).copy(alpha = 0.32f),
                            Color(0xFFFF2A85).copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(orb2X, orb2Y),
                        radius = width * 0.65f
                    )
                )
            }

            // Frosted Glass Scrim & Specular Light Sheen Overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x99030611),
                                Color(0xBB040716),
                                Color(0xEA02040B)
                            )
                        )
                    )
            )
        }

        // ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
        // 2. MAIN PLAYER CONTENT (RESPONSIVE BOX WITH CONSTRAINTS)
        // ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val availableHeight = maxHeight
            val availableWidth = maxWidth
            val isCompactScreen = availableHeight < 680.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = if (isCompactScreen) 4.dp else 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // ── Top Header Navigation Bar ───────────────────────────────
                FullPlayerHeader(
                    albumTitle = currentTrack.album,
                    isPlaying = playbackState.isPlaying,
                    isSleepTimerActive = playbackState.sleepTimerRemainingSeconds > 0,
                    sleepTimerRemainingSeconds = playbackState.sleepTimerRemainingSeconds,
                    isSleepTimerEndOfTrack = playbackState.isSleepTimerEndOfTrack,
                    onClose = onClose,
                    onOpenEqualizer = onOpenEqualizer,
                    onOpenSleepTimer = { viewModel.openSleepTimerSheet() },
                    onShowAudioInfo = { showAudioInfoDialog = true }
                )

                // ── Center Stage: Artwork / Lyrics / Visualizer ─────────────
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = if (isCompactScreen) 4.dp else 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (selectedViewMode) {
                        0 -> {
                            // Layout A: Classic Player with Adaptive Glass Artwork
                            val maxArtSize = min(availableWidth.value * 0.82f, (availableHeight.value * 0.40f)).dp
                            val artSize = maxArtSize.coerceIn(180.dp, 300.dp)

                            GlassArtworkContainer(
                                currentTrack = currentTrack,
                                artworkStyle = settings.artworkStyle,
                                isPlaying = playbackState.isPlaying,
                                vinylRotation = vinylRotation,
                                targetSize = artSize,
                                onClick = {
                                    // Smoothly toggle to synchronized lyrics on art click
                                    selectedViewMode = 1
                                }
                            )
                        }

                        1 -> {
                            // Layout B: Apple Music-Inspired Full-Screen Synchronized Lyrics
                            val songOffset = viewModel.getLyricsOffset(currentTrack.id)
                            SyncedLyricsView(
                                lyrics = lyrics,
                                currentPositionMs = playbackState.currentPositionMs,
                                onSeekToTimestamp = { viewModel.seekTo(it) },
                                modifier = Modifier.fillMaxSize(),
                                trackTitle = currentTrack.title,
                                trackArtist = currentTrack.artist,
                                trackId = currentTrack.id,
                                currentOffsetMs = songOffset,
                                onSaveOffset = { newOffset ->
                                    viewModel.setLyricsOffset(currentTrack.id, newOffset)
                                },
                                lyricsSettings = settings.lyricsSettings,
                                onUpdateLyricsSettings = { transform ->
                                    viewModel.updateLyricsSettings(transform)
                                }
                            )
                        }

                        2 -> {
                            // Layout C: Acoustic Visualizer
                            VisualizerView(
                                amplitudes = playbackState.visualizerAmplitudes,
                                visualizerType = settings.visualizerType,
                                modifier = Modifier.fillMaxSize(),
                                primaryColor = primaryColor
                            )
                        }
                    }
                }

                // ── Bottom Section: Info + Seek Bar + Controls + Volume + Dock
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Track Title, Artist, Hi-Res Badge & Favorite Button
                    TrackMetadataRow(
                        currentTrack = currentTrack,
                        onToggleFavorite = { viewModel.toggleFavorite(currentTrack) },
                        onShowAudioInfo = { showAudioInfoDialog = true }
                    )

                    Spacer(modifier = Modifier.height(if (isCompactScreen) 6.dp else 12.dp))

                    // Luminous Glass Seek Bar & Timestamps
                    val currentPos = if (isSeeking) {
                        (seekProgress * playbackState.durationMs).toLong()
                    } else {
                        playbackState.currentPositionMs
                    }
                    val sliderValue = if (playbackState.durationMs > 0) {
                        if (isSeeking) seekProgress else (playbackState.currentPositionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    GlassSeekBar(
                        value = sliderValue,
                        currentPosMs = currentPos,
                        totalDurationMs = playbackState.durationMs,
                        isSeeking = isSeeking,
                        onSeekingChange = { seeking, progress ->
                            isSeeking = seeking
                            seekProgress = progress
                        },
                        onSeekFinished = {
                            val targetMs = (seekProgress * playbackState.durationMs).toLong()
                            viewModel.seekTo(targetMs)
                            isSeeking = false
                        }
                    )

                    Spacer(modifier = Modifier.height(if (isCompactScreen) 6.dp else 14.dp))

                    // Liquid Glass Primary Playback Controls
                    GlassPlaybackControls(
                        isPlaying = playbackState.isPlaying,
                        isBuffering = playbackState.isBuffering,
                        isShuffle = playbackState.isShuffle,
                        repeatMode = playbackState.repeatMode,
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onNext = { viewModel.playNextTrack() },
                        onPrevious = { viewModel.playPreviousTrack() },
                        onToggleShuffle = { viewModel.toggleShuffle() },
                        onCycleRepeat = { viewModel.cycleRepeatMode() }
                    )

                    Spacer(modifier = Modifier.height(if (isCompactScreen) 6.dp else 12.dp))

                    // Glass Volume Slider Capsule
                    GlassVolumeBar(
                        volume = volumeLevel,
                        onVolumeChange = {
                            volumeLevel = it
                            viewModel.audioEngine.setMasterVolume(it)
                        }
                    )

                    Spacer(modifier = Modifier.height(if (isCompactScreen) 8.dp else 12.dp))

                    // Liquid Glass Bottom Navigation Dock (Classic / Lyrics / Visualizer / Queue)
                    GlassViewModeDock(
                        selectedMode = selectedViewMode,
                        onSelectMode = { selectedViewMode = it },
                        onOpenQueue = onOpenQueue
                    )
                }
            }
        }
    }

    // ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
    // 3. AUDIO STREAM SPECIFICATION DIALOG
    // ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
    if (showAudioInfoDialog) {
        AudioSpecificationDialog(
            currentTrack = currentTrack,
            playbackState = playbackState,
            lyricsOffset = settings.songLyricsOffsets[currentTrack.id] ?: 0L,
            eqBandsName = settings.eqBandsMode.displayName,
            onDismiss = { showAudioInfoDialog = false }
        )
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// SUB-COMPONENTS: HEADER BAR
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

@Composable
private fun FullPlayerHeader(
    albumTitle: String,
    isPlaying: Boolean,
    isSleepTimerActive: Boolean,
    sleepTimerRemainingSeconds: Int,
    isSleepTimerEndOfTrack: Boolean,
    onClose: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onShowAudioInfo: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val colorScheme = MaterialTheme.colorScheme
    val isM3 = MaterialTheme.isMaterial3
    val onHeaderColor = if (isM3) colorScheme.onSurface else Color.White

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Minimize Button
        LiquidGlassCard(
            shape = if (isM3) RoundedCornerShape(14.dp) else CircleShape,
            opacity = 0.22f,
            elevation = 8.dp,
            modifier = Modifier
                .size(44.dp)
                .testTag("full_player_minimize_btn"),
            onClick = onClose
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Minimize Player",
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(28.dp),
                tint = onHeaderColor
            )
        }

        // Center Album Title & Audio Stream Pill
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onShowAudioInfo
                )
                .padding(horizontal = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) primaryColor else colorScheme.onSurfaceVariant)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "PLAYING FROM ALBUM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = primaryColor
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Audio Info",
                    tint = primaryColor.copy(alpha = 0.8f),
                    modifier = Modifier.size(11.dp)
                )
            }
            Text(
                text = albumTitle.ifBlank { "Local Audio Track" },
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                ),
                color = onHeaderColor.copy(alpha = 0.95f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Top Right Actions: Equalizer + Sleep Timer
        Row(verticalAlignment = Alignment.CenterVertically) {
            LiquidGlassCard(
                shape = if (isM3) RoundedCornerShape(14.dp) else CircleShape,
                opacity = 0.22f,
                elevation = 8.dp,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("full_player_eq_btn"),
                onClick = onOpenEqualizer
            ) {
                Icon(
                    imageVector = Icons.Default.Equalizer,
                    contentDescription = "Equalizer",
                    tint = primaryColor,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (isSleepTimerActive) {
                LiquidGlassCard(
                    shape = if (isM3) RoundedCornerShape(14.dp) else RoundedCornerShape(22.dp),
                    opacity = 0.38f,
                    accentTint = primaryColor,
                    elevation = 10.dp,
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("active_sleep_timer_btn"),
                    onClick = onOpenSleepTimer
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bedtime,
                            contentDescription = "Sleep Timer Active",
                            tint = if (isM3) colorScheme.onPrimaryContainer else primaryColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        val remainingMin = (sleepTimerRemainingSeconds + 59) / 60
                        Text(
                            text = if (isSleepTimerEndOfTrack) "Track" else "${remainingMin}m",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (isM3) colorScheme.onPrimaryContainer else primaryColor
                            )
                        )
                    }
                }
            } else {
                LiquidGlassCard(
                    shape = if (isM3) RoundedCornerShape(14.dp) else CircleShape,
                    opacity = 0.22f,
                    elevation = 8.dp,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("sleep_timer_btn"),
                    onClick = onOpenSleepTimer
                ) {
                    Icon(
                        imageVector = Icons.Default.Bedtime,
                        contentDescription = "Sleep Timer",
                        tint = onHeaderColor,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(20.dp)
                    )
                }
            }
        }
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// SUB-COMPONENTS: GLASS ARTWORK CONTAINER
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

@Composable
private fun GlassArtworkContainer(
    currentTrack: Track,
    artworkStyle: ArtworkStyle,
    isPlaying: Boolean,
    vinylRotation: Float,
    targetSize: Dp,
    onClick: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .size(targetSize)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        when (artworkStyle) {
            ArtworkStyle.VINYL -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .shadow(28.dp, CircleShape, spotColor = primaryColor.copy(alpha = 0.45f))
                        .clip(CircleShape)
                        .background(Color(0xFF0D0E14))
                        .border(
                            width = 1.5.dp,
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f))
                            ),
                            shape = CircleShape
                        )
                        .rotate(if (isPlaying) vinylRotation else 0f),
                    contentAlignment = Alignment.Center
                ) {
                    // Concentric vinyl groove rings
                    Box(modifier = Modifier.size(targetSize * 0.85f).border(1.dp, Color(0xFF232635), CircleShape))
                    Box(modifier = Modifier.size(targetSize * 0.68f).border(1.dp, Color(0xFF232635), CircleShape))
                    Box(modifier = Modifier.size(targetSize * 0.50f).border(1.dp, Color(0xFF232635), CircleShape))

                    // Center album art sticker
                    SoniqArtworkImage(
                        artworkUri = currentTrack.coverUrl,
                        contentDescription = "Cover for ${currentTrack.title}",
                        modifier = Modifier
                            .size(targetSize * 0.40f)
                            .clip(CircleShape)
                    )
                    // Spindle hole
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                    )
                }
            }

            ArtworkStyle.CIRCLE -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .shadow(32.dp, CircleShape, spotColor = primaryColor.copy(alpha = 0.55f))
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.15f))
                            ),
                            shape = CircleShape
                        )
                ) {
                    SoniqArtworkImage(
                        artworkUri = currentTrack.coverUrl,
                        contentDescription = currentTrack.title,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            ArtworkStyle.ROUNDED -> {
                val shape = RoundedCornerShape(32.dp)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .shadow(32.dp, shape, spotColor = primaryColor.copy(alpha = 0.50f))
                        .clip(shape)
                        .border(
                            width = 1.8.dp,
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.60f), Color.White.copy(alpha = 0.15f))
                            ),
                            shape = shape
                        )
                ) {
                    SoniqArtworkImage(
                        artworkUri = currentTrack.coverUrl,
                        contentDescription = currentTrack.title,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            ArtworkStyle.FLOATING_GLASS -> {
                val shape = RoundedCornerShape(34.dp)
                LiquidGlassCard(
                    shape = shape,
                    opacity = 0.30f,
                    elevation = 32.dp,
                    accentTint = primaryColor,
                    borderWidth = 1.8.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    SoniqArtworkImage(
                        artworkUri = currentTrack.coverUrl,
                        contentDescription = currentTrack.title,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(shape)
                    )
                }
            }
        }
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// SUB-COMPONENTS: TRACK METADATA ROW
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

@Composable
private fun TrackMetadataRow(
    currentTrack: Track,
    onToggleFavorite: () -> Unit,
    onShowAudioInfo: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val colorScheme = MaterialTheme.colorScheme
    val isM3 = MaterialTheme.isMaterial3

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = currentTrack.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    letterSpacing = (-0.3).sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isM3) colorScheme.onSurface else Color.White
            )

            Spacer(modifier = Modifier.height(3.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = currentTrack.artist,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = if (isM3) colorScheme.onSurfaceVariant else Color(0xFFCBD5E1),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Spacer(modifier = Modifier.width(8.dp))

                // High-Res Audio Badge Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isM3) colorScheme.secondaryContainer else Color.White.copy(alpha = 0.12f))
                        .then(
                            if (!isM3) {
                                Modifier.border(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(
                                        listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.08f))
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                )
                            } else Modifier
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onShowAudioInfo
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = currentTrack.qualityBadge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (isM3) colorScheme.onSecondaryContainer else primaryColor
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Favorite Heart Button
        LiquidGlassCard(
            shape = if (isM3) RoundedCornerShape(16.dp) else CircleShape,
            opacity = if (currentTrack.isFavorite) 0.38f else 0.20f,
            accentTint = if (currentTrack.isFavorite) primaryColor else null,
            elevation = 10.dp,
            modifier = Modifier
                .size(46.dp)
                .testTag("full_player_fav_btn"),
            onClick = onToggleFavorite
        ) {
            Icon(
                imageVector = if (currentTrack.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (currentTrack.isFavorite) "Remove Favorite" else "Add Favorite",
                tint = if (currentTrack.isFavorite) {
                    if (isM3) colorScheme.onPrimaryContainer else primaryColor
                } else {
                    if (isM3) colorScheme.onSurfaceVariant else Color.White
                },
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(23.dp)
            )
        }
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// SUB-COMPONENTS: GLASS SEEK BAR & TIMESTAMPS
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

@Composable
private fun GlassSeekBar(
    value: Float,
    currentPosMs: Long,
    totalDurationMs: Long,
    isSeeking: Boolean,
    onSeekingChange: (Boolean, Float) -> Unit,
    onSeekFinished: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val colorScheme = MaterialTheme.colorScheme
    val isM3 = MaterialTheme.isMaterial3

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterStart
        ) {
            // Subtle glow under active track progress in iOS 26 mode
            if (!isM3 && value > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(value)
                        .height(8.dp)
                        .padding(horizontal = 6.dp)
                        .blur(8.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    primaryColor,
                                    Color(0xFF9D4EDD),
                                    Color(0xFFFF2A85)
                                )
                            )
                        )
                )
            }

            Slider(
                value = value,
                onValueChange = { onSeekingChange(true, it) },
                onValueChangeFinished = onSeekFinished,
                colors = SliderDefaults.colors(
                    thumbColor = if (isM3) colorScheme.primary else Color.White,
                    activeTrackColor = primaryColor,
                    inactiveTrackColor = if (isM3) colorScheme.surfaceVariant else Color.White.copy(alpha = 0.16f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("full_player_seek_slider")
            )
        }

        // Elapsed and Remaining Timestamps
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val curMin = (currentPosMs / 1000) / 60
            val curSec = (currentPosMs / 1000) % 60
            val remainingMs = (totalDurationMs - currentPosMs).coerceAtLeast(0L)
            val remMin = (remainingMs / 1000) / 60
            val remSec = (remainingMs / 1000) % 60
            val timeColor = if (isM3) colorScheme.onSurfaceVariant else Color(0xFF94A3B8)

            Text(
                text = String.format(Locale.getDefault(), "%d:%02d", curMin, curSec),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = timeColor
            )

            Text(
                text = String.format(Locale.getDefault(), "-%d:%02d", remMin, remSec),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = timeColor
            )
        }
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// SUB-COMPONENTS: PLAYBACK CONTROLS (M3 EXPRESSIVE + iOS 26 GLASS)
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

@Composable
private fun GlassPlaybackControls(
    isPlaying: Boolean,
    isBuffering: Boolean,
    isShuffle: Boolean,
    repeatMode: RepeatMode,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val colorScheme = MaterialTheme.colorScheme
    val isM3 = MaterialTheme.isMaterial3

    val secondaryShape = if (isM3) RoundedCornerShape(18.dp) else CircleShape
    val smallShape = if (isM3) RoundedCornerShape(14.dp) else CircleShape

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Shuffle Button
        LiquidGlassCard(
            shape = smallShape,
            opacity = if (isShuffle) 0.45f else 0.18f,
            accentTint = if (isShuffle) primaryColor else null,
            elevation = 8.dp,
            modifier = Modifier
                .size(46.dp)
                .testTag("full_player_shuffle_btn"),
            onClick = onToggleShuffle
        ) {
            Icon(
                imageVector = Icons.Default.Shuffle,
                contentDescription = "Shuffle",
                tint = if (isShuffle) {
                    if (isM3) colorScheme.onPrimaryContainer else primaryColor
                } else {
                    if (isM3) colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.85f)
                },
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(22.dp)
            )
        }

        // Previous Track Button
        LiquidGlassCard(
            shape = secondaryShape,
            opacity = 0.22f,
            elevation = 12.dp,
            modifier = Modifier
                .size(56.dp)
                .testTag("full_player_prev_btn"),
            onClick = onPrevious
        ) {
            Icon(
                imageVector = Icons.Default.SkipPrevious,
                contentDescription = "Previous Track",
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(32.dp),
                tint = if (isM3) colorScheme.onSurface else Color.White
            )
        }

        // Central Play / Pause Hero Button
        // M3 Expressive: Morphs from Circle (paused) to Squircle (playing)
        // iOS 26: Luminous Liquid Glass Specular Orb
        val playButtonScale by animateFloatAsState(
            targetValue = if (isPlaying) 1.0f else 0.96f,
            animationSpec = spring(),
            label = "playScale"
        )
        val m3CornerRadius by animateDpAsState(
            targetValue = if (isPlaying) 22.dp else 37.dp,
            animationSpec = spring(),
            label = "m3PlayMorph"
        )
        val playShape = if (isM3) RoundedCornerShape(m3CornerRadius) else CircleShape

        Box(
            modifier = Modifier
                .size(74.dp)
                .scale(playButtonScale)
                .then(
                    if (isM3) {
                        Modifier
                            .clip(playShape)
                            .background(colorScheme.primary)
                    } else {
                        Modifier
                            .shadow(
                                elevation = 24.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(alpha = 0.6f),
                                spotColor = primaryColor.copy(alpha = 0.70f)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        primaryColor,
                                        Color(0xFF8B5CF6)
                                    )
                                )
                            )
                            .border(
                                width = 2.dp,
                                brush = Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.85f),
                                        Color.White.copy(alpha = 0.25f)
                                    )
                                ),
                                shape = CircleShape
                            )
                    }
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = if (isM3) colorScheme.onPrimary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.35f)),
                    onClick = onTogglePlayPause
                )
                .testTag("full_player_play_pause_btn"),
            contentAlignment = Alignment.Center
        ) {
            val playIconTint = if (isM3) colorScheme.onPrimary else Color.White
            if (isBuffering) {
                CircularProgressIndicator(
                    color = playIconTint,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(32.dp)
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = playIconTint,
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        // Next Track Button
        LiquidGlassCard(
            shape = secondaryShape,
            opacity = 0.22f,
            elevation = 12.dp,
            modifier = Modifier
                .size(56.dp)
                .testTag("full_player_next_btn"),
            onClick = onNext
        ) {
            Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = "Next Track",
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(32.dp),
                tint = if (isM3) colorScheme.onSurface else Color.White
            )
        }

        // Repeat Mode Button
        LiquidGlassCard(
            shape = smallShape,
            opacity = if (repeatMode != RepeatMode.OFF) 0.45f else 0.18f,
            accentTint = if (repeatMode != RepeatMode.OFF) primaryColor else null,
            elevation = 8.dp,
            modifier = Modifier
                .size(46.dp)
                .testTag("full_player_repeat_btn"),
            onClick = onCycleRepeat
        ) {
            val (icon, tint) = when (repeatMode) {
                RepeatMode.OFF -> Pair(
                    Icons.Default.Repeat,
                    if (isM3) colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.85f)
                )
                RepeatMode.ALL -> Pair(
                    Icons.Default.Repeat,
                    if (isM3) colorScheme.onPrimaryContainer else primaryColor
                )
                RepeatMode.ONE -> Pair(
                    Icons.Default.RepeatOne,
                    if (isM3) colorScheme.onPrimaryContainer else primaryColor
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = "Repeat",
                tint = tint,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(22.dp)
            )
        }
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// SUB-COMPONENTS: VOLUME BAR
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

@Composable
private fun GlassVolumeBar(
    volume: Float,
    onVolumeChange: (Float) -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val colorScheme = MaterialTheme.colorScheme
    val isM3 = MaterialTheme.isMaterial3
    val volIconColor = if (isM3) colorScheme.onSurfaceVariant else Color(0xFF94A3B8)

    LiquidGlassCard(
        shape = if (isM3) RoundedCornerShape(16.dp) else CircleShape,
        opacity = 0.20f,
        elevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeDown,
                contentDescription = "Volume Down",
                tint = volIconColor,
                modifier = Modifier
                    .size(17.dp)
                    .clickable { onVolumeChange((volume - 0.1f).coerceIn(0f, 1f)) }
            )

            Spacer(modifier = Modifier.width(8.dp))

            Slider(
                value = volume,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = if (isM3) colorScheme.primary else Color.White,
                    activeTrackColor = primaryColor,
                    inactiveTrackColor = if (isM3) colorScheme.surfaceVariant else Color.White.copy(alpha = 0.16f)
                ),
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = "Volume Up",
                tint = volIconColor,
                modifier = Modifier
                    .size(17.dp)
                    .clickable { onVolumeChange((volume + 0.1f).coerceIn(0f, 1f)) }
            )
        }
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// SUB-COMPONENTS: BOTTOM VIEW MODE DOCK
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

@Composable
private fun GlassViewModeDock(
    selectedMode: Int,
    onSelectMode: (Int) -> Unit,
    onOpenQueue: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val colorScheme = MaterialTheme.colorScheme
    val isM3 = MaterialTheme.isMaterial3

    LiquidGlassCard(
        shape = if (isM3) RoundedCornerShape(18.dp) else RoundedCornerShape(26.dp),
        opacity = 0.24f,
        elevation = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mode 0: Classic Artwork
            DockItem(
                label = "Classic",
                icon = Icons.Default.MusicNote,
                isSelected = selectedMode == 0,
                accentColor = primaryColor,
                onClick = { onSelectMode(0) },
                modifier = Modifier.weight(1f)
            )

            // Mode 1: Synchronized Lyrics
            DockItem(
                label = "Lyrics",
                icon = Icons.Default.Lyrics,
                isSelected = selectedMode == 1,
                accentColor = primaryColor,
                onClick = { onSelectMode(1) },
                modifier = Modifier.weight(1f)
            )

            // Mode 2: Acoustic Visualizer
            DockItem(
                label = "Visualizer",
                icon = Icons.Default.GraphicEq,
                isSelected = selectedMode == 2,
                accentColor = primaryColor,
                onClick = { onSelectMode(2) },
                modifier = Modifier.weight(1f)
            )

            // Queue Sheet Opener
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(if (isM3) RoundedCornerShape(12.dp) else CircleShape)
                    .background(if (isM3) colorScheme.secondaryContainer else Color.White.copy(alpha = 0.10f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(),
                        onClick = onOpenQueue
                    )
                    .testTag("full_player_queue_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = "Open Queue",
                    tint = if (isM3) colorScheme.onSecondaryContainer else Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun DockItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isM3 = MaterialTheme.isMaterial3
    val colorScheme = MaterialTheme.colorScheme
    val bgAlpha by animateFloatAsState(
        targetValue = if (isSelected) 0.35f else 0.0f,
        animationSpec = spring(),
        label = "dockItemBg"
    )
    val itemShape = if (isM3) RoundedCornerShape(12.dp) else RoundedCornerShape(18.dp)
    val contentTint = if (isM3) {
        if (isSelected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant
    } else {
        if (isSelected) Color.White else Color(0xFF94A3B8)
    }

    Box(
        modifier = modifier
            .height(36.dp)
            .padding(horizontal = 3.dp)
            .clip(itemShape)
            .background(
                if (isSelected) {
                    if (isM3) colorScheme.secondaryContainer else accentColor.copy(alpha = bgAlpha)
                } else Color.Transparent
            )
            .then(
                if (!isM3 && isSelected) {
                    Modifier.border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.1f))
                        ),
                        shape = itemShape
                    )
                } else Modifier
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentTint,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp,
                    color = contentTint
                )
            )
        }
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// SUB-COMPONENTS: AUDIO SPECIFICATION DIALOG
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

@Composable
private fun AudioSpecificationDialog(
    currentTrack: Track,
    playbackState: com.example.data.audio.PlaybackState,
    lyricsOffset: Long,
    eqBandsName: String,
    onDismiss: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Audio Stream Architecture",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Technical stream specs and real-time DSP audio pipeline state for '${currentTrack.title}'.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8)
                )

                Spacer(modifier = Modifier.height(14.dp))

                AudioSpecRow("Audio Format", "${playbackState.audioTelemetry.format} (${currentTrack.qualityBadge})")
                AudioSpecRow("Bitrate", "${playbackState.audioTelemetry.bitrateKbps} kbps")
                AudioSpecRow("Sample Rate", "${playbackState.audioTelemetry.sampleRateHz} Hz")
                AudioSpecRow("Bit Depth", "${playbackState.audioTelemetry.bitDepth}-bit Lossless")
                AudioSpecRow("Audio Channels", playbackState.audioTelemetry.channels)
                AudioSpecRow("Quality Tier", currentTrack.qualityBadge)
                AudioSpecRow("Output Device", playbackState.audioOutputDevice)
                AudioSpecRow(
                    "Virtual Surround",
                    if (playbackState.isVirtualSurroundEnabled) "Active (${playbackState.virtualizerStrength}/1000)" else "Bypassed"
                )
                AudioSpecRow(
                    "Preamp Hardware Gain",
                    String.format(Locale.getDefault(), "%.1f dB", playbackState.preampGainDb)
                )
                AudioSpecRow("Treble DSP Boost", "${playbackState.trebleBoostStrength} / 1000")
                AudioSpecRow("Bass DSP Boost", "${playbackState.bassBoostStrength} / 1000")
                AudioSpecRow(
                    "Equalizer Status",
                    if (playbackState.isEqEnabled) "${playbackState.activePresetName} ($eqBandsName)" else "Bypassed"
                )
                AudioSpecRow("Lyrics Offset", "${if (lyricsOffset > 0) "+" else ""}${lyricsOffset}ms")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = primaryColor, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = Color(0xFF0F172A),
        textContentColor = Color.White,
        titleContentColor = Color.White
    )
}

@Composable
private fun AudioSpecRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF94A3B8)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
    }
}
