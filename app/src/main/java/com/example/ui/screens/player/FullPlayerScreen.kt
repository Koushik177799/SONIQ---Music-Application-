package com.example.ui.screens.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.audio.PlaybackState
import com.example.data.audio.RepeatMode
import com.example.data.model.AnimationPerformanceMode
import com.example.data.model.ArtworkStyle
import com.example.data.model.Track
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.ManualArtworkEditorDialog
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalIconButton
import com.example.ui.components.NeoBrutalPillBadge
import com.example.ui.components.NeoBrutalSeekBar
import com.example.ui.components.SoniqArtworkImage
import com.example.ui.components.SyncedLyricsView
import com.example.ui.components.VisualizerView
import com.example.ui.components.neoBrutalSurface
import com.example.ui.theme.LocalAnimationPerformanceMode
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.SoniqViewModel
import java.util.Locale
import kotlin.math.min

/**
 * Full-Screen Now Playing & Dedicated Full-Screen Lyrics matching Reference #2 & #3.
 */
@Composable
fun FullPlayerScreen(
    viewModel: SoniqViewModel,
    onClose: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neo = MaterialTheme.neoBrutal
    val animMode = LocalAnimationPerformanceMode.current
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val currentTrack: Track = playbackState.currentTrack ?: return
    val lyrics by viewModel.parsedLyrics.collectAsStateWithLifecycle()
    val settings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val visualizerAmplitudes by viewModel.visualizerAmplitudes.collectAsStateWithLifecycle()

    val initialMode by viewModel.initialPlayerViewMode.collectAsStateWithLifecycle()
    // 0 = Classic Player, 1 = Lyrics Screen, 2 = Acoustic Visualizer
    var selectedViewMode by remember(initialMode) { mutableIntStateOf(initialMode) }
    var autoHandledTrackId by remember { mutableStateOf<String?>(null) }

    var isSeeking by remember { mutableStateOf(false) }
    var seekProgress by remember { mutableFloatStateOf(0f) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showAudioInfoDialog by remember { mutableStateOf(false) }
    var showArtworkEditor by remember { mutableStateOf(false) }
    var showAddToPlaylist by remember { mutableStateOf(false) }

    LaunchedEffect(currentTrack.id) {
        isSeeking = false
        if (settings.lyricsSettings.autoDisplayLyrics) {
            autoHandledTrackId = null
            selectedViewMode = if (lyrics.isNotEmpty()) 1 else 0
        }
    }

    LaunchedEffect(currentTrack.id, lyrics.isNotEmpty(), settings.lyricsSettings.autoDisplayLyrics) {
        if (settings.lyricsSettings.autoDisplayLyrics && lyrics.isNotEmpty() && autoHandledTrackId != currentTrack.id) {
            selectedViewMode = 1
            autoHandledTrackId = currentTrack.id
        }
    }

    BackHandler(enabled = selectedViewMode != 0) {
        selectedViewMode = 0
    }

    // Only spin vinyl animation when vinyl style is active, playing, AND full animations are enabled
    val shouldSpinVinyl = settings.artworkStyle == ArtworkStyle.VINYL &&
        playbackState.isPlaying &&
        animMode == AnimationPerformanceMode.FULL &&
        selectedViewMode == 0
    val vinylRotation = if (shouldSpinVinyl) {
        val infiniteTransition = rememberInfiniteTransition(label = "vinyl_spin")
        val angle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(4500, easing = LinearEasing),
                repeatMode = AnimRepeatMode.Restart
            ),
            label = "vinyl"
        )
        angle
    } else 0f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(neo.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("full_player_screen")
    ) {
        when (selectedViewMode) {
            1 -> {
                // ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                // LYRICS SCREEN (Matching Reference #3)
                // ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeoBrutalIconButton(
                            onClick = { selectedViewMode = 0 },
                            cornerRadius = 5.dp,
                            modifier = Modifier.testTag("lyrics_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Back to Player",
                                tint = neo.iconPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "LYRICS",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp
                                ),
                                color = neo.textPrimary
                            )
                            Text(
                                text = "${currentTrack.title} • ${currentTrack.artist}",
                                style = MaterialTheme.typography.labelSmall,
                                color = neo.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        NeoBrutalIconButton(
                            onClick = { showOverflowMenu = true },
                            cornerRadius = 5.dp,
                            modifier = Modifier.testTag("lyrics_menu_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Player Options",
                                tint = neo.iconPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    val songOffset = viewModel.getLyricsOffset(currentTrack.id)
                    SyncedLyricsView(
                        lyrics = lyrics,
                        currentPositionMs = playbackState.currentPositionMs,
                        onSeekToTimestamp = { viewModel.seekTo(it) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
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
                        },
                        onImportLyrics = { text ->
                            viewModel.importManualLyrics(currentTrack.id, text)
                        },
                        showToolbar = true
                    )
                }
            }

            2 -> {
                // ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                // ACOUSTIC VISUALIZER MODE
                // ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeoBrutalIconButton(
                            onClick = { selectedViewMode = 0 },
                            cornerRadius = 5.dp,
                            modifier = Modifier.testTag("visualizer_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Back to Player",
                                tint = neo.iconPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        NeoBrutalPillBadge(
                            text = "ACOUSTIC VISUALIZER",
                            backgroundColor = neo.yellow,
                            textColor = neo.onYellow,
                            fontSize = 14,
                            cornerRadius = 4.dp
                        )

                        NeoBrutalIconButton(
                            onClick = onOpenEqualizer,
                            cornerRadius = 5.dp,
                            modifier = Modifier.testTag("visualizer_eq_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Equalizer,
                                contentDescription = "Equalizer",
                                tint = neo.iconPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    NeoBrutalCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        cornerRadius = 5.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            VisualizerView(
                                amplitudes = visualizerAmplitudes,
                                visualizerType = settings.visualizerType,
                                modifier = Modifier.fillMaxSize(),
                                primaryColor = neo.pink,
                                secondaryColor = neo.cyan
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = currentTrack.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentTrack.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = neo.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        NeoBrutalPlaybackControls(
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
                    }
                }
            }

            else -> {
                // ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                // CLASSIC FULL PLAYER (KOMI STORE Retro-Industrial Layout)
                // ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val availH = maxHeight
                    val availW = maxWidth
                    val isCompact = availH < 670.dp
                    val artSize = min(availW.value * 0.68f, availH.value * 0.30f)
                        .dp
                        .coerceIn(140.dp, 275.dp)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = availH)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = if (isCompact) 8.dp else 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top Row: Collapse (v) + Audio Stream Badge + Sleep Timer + Overflow Menu (⋮)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NeoBrutalIconButton(
                                onClick = onClose,
                                cornerRadius = 5.dp,
                                modifier = Modifier.testTag("full_player_minimize_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Minimize Player",
                                    tint = neo.iconPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            if (playbackState.sleepTimerRemainingSeconds > 0 || playbackState.isSleepTimerEndOfTrack) {
                                val remMin = (playbackState.sleepTimerRemainingSeconds + 59) / 60
                                NeoBrutalPillBadge(
                                    text = if (playbackState.isSleepTimerEndOfTrack) "END OF TRACK" else "SLEEP ${remMin}M",
                                    backgroundColor = neo.yellow,
                                    textColor = neo.onYellow,
                                    fontSize = 11,
                                    cornerRadius = 4.dp,
                                    horizontalPadding = 10.dp,
                                    verticalPadding = 6.dp,
                                    onClick = { viewModel.openSleepTimerSheet() },
                                    modifier = Modifier.testTag("active_sleep_timer_btn")
                                )
                            } else if (currentTrack.qualityBadge.isNotBlank()) {
                                NeoBrutalPillBadge(
                                    text = currentTrack.qualityBadge.uppercase(),
                                    backgroundColor = neo.card,
                                    textColor = neo.textPrimary,
                                    fontSize = 11,
                                    cornerRadius = 4.dp,
                                    horizontalPadding = 10.dp,
                                    verticalPadding = 5.dp
                                )
                            }

                            NeoBrutalIconButton(
                                onClick = { showOverflowMenu = true },
                                cornerRadius = 5.dp,
                                modifier = Modifier.testTag("full_player_more_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Player Menu",
                                    tint = neo.iconPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Crisp Rectangular / Selected Album Artwork with Thick Ink Border & Offset Shadow
                        NeoBrutalArtworkBox(
                            currentTrack = currentTrack,
                            artworkStyle = settings.artworkStyle,
                            isPlaying = playbackState.isPlaying,
                            vinylRotation = vinylRotation,
                            size = artSize,
                            onClick = { selectedViewMode = 1 }
                        )

                        // Title Badge + Artist + Album Name Subtitle
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            NeoBrutalPillBadge(
                                text = currentTrack.title,
                                backgroundColor = neo.yellow,
                                textColor = neo.onYellow,
                                fontSize = if (isCompact) 16 else 18,
                                cornerRadius = 4.dp,
                                horizontalPadding = 18.dp,
                                verticalPadding = 8.dp,
                                modifier = Modifier.testTag("full_player_title_pill")
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = currentTrack.artist,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                ),
                                color = neo.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Album: ${currentTrack.album.ifBlank { "Local Track" }}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp
                                ),
                                color = neo.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .testTag("full_player_album_name")
                            )
                        }

                        // SeekBar + Timestamps
                        val totalDurationMs = playbackState.durationMs.takeIf { it > 0L }
                            ?: currentTrack.durationMs.coerceAtLeast(1L)
                        val currentPos = if (isSeeking) {
                            (seekProgress * totalDurationMs).toLong()
                        } else {
                            playbackState.currentPositionMs.coerceIn(0L, totalDurationMs)
                        }
                        val sliderValue = if (isSeeking) {
                            seekProgress
                        } else {
                            (currentPos.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            NeoBrutalSeekBar(
                                progress = sliderValue,
                                onSeekingChange = { seeking, p ->
                                    isSeeking = seeking
                                    seekProgress = p
                                },
                                onSeekFinished = { p ->
                                    val targetMs = (p * totalDurationMs).toLong()
                                    viewModel.seekTo(targetMs)
                                    isSeeking = false
                                },
                                modifier = Modifier.testTag("full_player_seek_slider")
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatDuration(currentPos),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    ),
                                    color = neo.textSecondary
                                )
                                Text(
                                    text = formatDuration(totalDurationMs),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    ),
                                    color = neo.textSecondary
                                )
                            }
                        }

                        // 5-Button Playback Row (Shuffle, Prev, Bold Red Play/Pause, Next, Repeat)
                        NeoBrutalPlaybackControls(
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

                        // Visible Quick-Action Strip: Like, Queue, Equalizer, Sleep Timer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NeoBrutalCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("full_player_like_btn"),
                                backgroundColor = if (currentTrack.isFavorite) neo.buttonBg else neo.card,
                                cornerRadius = 4.dp,
                                shadowOffsetX = 2.dp,
                                shadowOffsetY = 2.5.dp,
                                onClick = { viewModel.toggleFavorite(currentTrack) }
                            ) {
                                Row(
                                    modifier = Modifier.align(Alignment.Center),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (currentTrack.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = if (currentTrack.isFavorite) "Unlike Song" else "Like Song",
                                        tint = if (currentTrack.isFavorite) neo.onButtonBg else neo.iconPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (currentTrack.isFavorite) "LIKED" else "LIKE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (currentTrack.isFavorite) neo.onButtonBg else neo.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }

                            NeoBrutalCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("full_player_queue_btn"),
                                backgroundColor = neo.card,
                                cornerRadius = 4.dp,
                                shadowOffsetX = 2.dp,
                                shadowOffsetY = 2.5.dp,
                                onClick = onOpenQueue
                            ) {
                                Row(
                                    modifier = Modifier.align(Alignment.Center),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                        contentDescription = "Playing Queue",
                                        tint = neo.iconPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "QUEUE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = neo.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }

                            NeoBrutalCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("full_player_eq_btn"),
                                backgroundColor = neo.card,
                                cornerRadius = 4.dp,
                                shadowOffsetX = 2.dp,
                                shadowOffsetY = 2.5.dp,
                                onClick = onOpenEqualizer
                            ) {
                                Row(
                                    modifier = Modifier.align(Alignment.Center),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Equalizer,
                                        contentDescription = "Equalizer",
                                        tint = neo.iconPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "EQ",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = neo.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }

                            NeoBrutalCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("full_player_sleep_btn"),
                                backgroundColor = if (playbackState.sleepTimerRemainingSeconds > 0 || playbackState.isSleepTimerEndOfTrack) neo.yellow else neo.card,
                                cornerRadius = 4.dp,
                                shadowOffsetX = 2.dp,
                                shadowOffsetY = 2.5.dp,
                                onClick = { viewModel.openSleepTimerSheet() }
                            ) {
                                Row(
                                    modifier = Modifier.align(Alignment.Center),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bedtime,
                                        contentDescription = "Sleep Timer",
                                        tint = neo.iconPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "TIMER",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = neo.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Compact Bottom Primary Row: "Play Local Mix" + Prominent "Lyrics" Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NeoBrutalCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("full_player_local_mix_btn"),
                                backgroundColor = neo.card,
                                cornerRadius = 4.dp,
                                onClick = { viewModel.playLocalMixFromTrack(currentTrack) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                                        contentDescription = null,
                                        tint = neo.iconPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "LOCAL MIX",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp
                                        ),
                                        color = neo.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }

                            NeoBrutalCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("full_player_lyrics_btn"),
                                backgroundColor = neo.buttonBg,
                                cornerRadius = 4.dp,
                                onClick = { selectedViewMode = 1 }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lyrics,
                                        contentDescription = null,
                                        tint = neo.onButtonBg,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "LYRICS",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp
                                        ),
                                        color = neo.onButtonBg,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top-right DropdownMenu shared across Player & Lyrics views
        if (showOverflowMenu) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 60.dp, end = 22.dp)
            ) {
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false },
                    modifier = Modifier.background(neo.card)
                ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            if (currentTrack.isFavorite) "Remove from Favourites" else "Add to Favourites",
                            fontWeight = FontWeight.SemiBold,
                            color = neo.textPrimary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (currentTrack.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = neo.pink
                        )
                    },
                    onClick = {
                        viewModel.toggleFavorite(currentTrack)
                        showOverflowMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to Playlist", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, tint = neo.textPrimary) },
                    onClick = {
                        showOverflowMenu = false
                        showAddToPlaylist = true
                    }
                )
                DropdownMenuItem(
                    text = { Text("Playing Queue", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = neo.textPrimary) },
                    onClick = {
                        showOverflowMenu = false
                        onOpenQueue()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Equalizer & Audio DSP", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                    leadingIcon = { Icon(Icons.Default.Equalizer, contentDescription = null, tint = neo.textPrimary) },
                    onClick = {
                        showOverflowMenu = false
                        onOpenEqualizer()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Sleep Timer", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                    leadingIcon = { Icon(Icons.Default.Bedtime, contentDescription = null, tint = neo.textPrimary) },
                    onClick = {
                        showOverflowMenu = false
                        viewModel.openSleepTimerSheet()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            if (selectedViewMode == 2) "Classic View" else "Acoustic Visualizer",
                            fontWeight = FontWeight.SemiBold,
                            color = neo.textPrimary
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.GraphicEq, contentDescription = null, tint = neo.textPrimary) },
                    onClick = {
                        selectedViewMode = if (selectedViewMode == 2) 0 else 2
                        showOverflowMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Edit Album Artwork", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = neo.textPrimary) },
                    onClick = {
                        showOverflowMenu = false
                        showArtworkEditor = true
                    }
                )
                DropdownMenuItem(
                    text = { Text("Audio Stream Info", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                    leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = neo.textPrimary) },
                    onClick = {
                        showOverflowMenu = false
                        showAudioInfoDialog = true
                    }
                )
                }
            }
        }
    }

    if (showAddToPlaylist) {
        AddToPlaylistDialog(
            track = currentTrack,
            playlists = playlists,
            onAddTrack = { playlistId -> viewModel.addTrackToPlaylist(playlistId, currentTrack.id) },
            onCreateAndAdd = { name -> viewModel.createPlaylistAndAddTrack(name, currentTrack.id) },
            onDismiss = { showAddToPlaylist = false }
        )
    }

    if (showArtworkEditor) {
        ManualArtworkEditorDialog(
            track = currentTrack,
            onDismiss = { showArtworkEditor = false },
            onSaveTrackArtwork = { uri ->
                viewModel.updateTrackArtwork(currentTrack.id, uri)
                showArtworkEditor = false
            },
            onSaveAlbumArtwork = { uri ->
                viewModel.updateAlbumArtwork(currentTrack.album, currentTrack.artist, uri)
                showArtworkEditor = false
            },
            onResetArtwork = {
                viewModel.removeCustomArtwork(currentTrack.id, currentTrack.album, currentTrack.artist)
                showArtworkEditor = false
            }
        )
    }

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

@Composable
private fun NeoBrutalArtworkBox(
    currentTrack: Track,
    artworkStyle: ArtworkStyle,
    isPlaying: Boolean,
    vinylRotation: Float,
    size: Dp,
    onClick: () -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    when (artworkStyle) {
        ArtworkStyle.VINYL -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(Color(0xFF14141C))
                    .border(2.5.dp, neo.border, CircleShape)
                    .rotate(if (isPlaying) vinylRotation else 0f)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(size * 0.84f).border(1.dp, Color(0xFF2D2D3A), CircleShape))
                Box(modifier = Modifier.size(size * 0.66f).border(1.dp, Color(0xFF2D2D3A), CircleShape))
                SoniqArtworkImage(
                    model = currentTrack.coverUrl,
                    contentDescription = currentTrack.title,
                    shape = CircleShape,
                    targetSizePx = 512,
                    modifier = Modifier
                        .size(size * 0.48f)
                        .border(2.dp, neo.border, CircleShape),
                    iconSize = 36.dp
                )
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(neo.background)
                        .border(2.dp, neo.border, CircleShape)
                )
            }
        }

        ArtworkStyle.CIRCLE -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .border(2.5.dp, neo.border, CircleShape)
                    .clickable(onClick = onClick)
            ) {
                SoniqArtworkImage(
                    model = currentTrack.coverUrl,
                    contentDescription = currentTrack.title,
                    shape = CircleShape,
                    targetSizePx = 720,
                    modifier = Modifier.fillMaxSize(),
                    iconSize = 54.dp
                )
            }
        }

        ArtworkStyle.ROUNDED, ArtworkStyle.FLOATING_GLASS -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .neoBrutalSurface(
                        backgroundColor = neo.card,
                        borderColor = neo.border,
                        shadowColor = neo.shadow,
                        cornerRadius = 5.dp,
                        borderWidth = 2.5.dp,
                        shadowOffsetX = 4.dp,
                        shadowOffsetY = 5.dp
                    )
                    .clickable(onClick = onClick)
            ) {
                SoniqArtworkImage(
                    model = currentTrack.coverUrl,
                    contentDescription = currentTrack.title,
                    shape = RoundedCornerShape(5.dp),
                    targetSizePx = 720,
                    modifier = Modifier.fillMaxSize(),
                    iconSize = 58.dp
                )
            }
        }
    }
}

@Composable
private fun NeoBrutalPlaybackControls(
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
    val neo = MaterialTheme.neoBrutal

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Shuffle
        NeoBrutalIconButton(
            onClick = onToggleShuffle,
            backgroundColor = if (isShuffle) neo.yellow else neo.card,
            size = 48.dp,
            cornerRadius = 5.dp,
            modifier = Modifier.testTag("full_player_shuffle_btn")
        ) {
            Icon(
                imageVector = Icons.Default.Shuffle,
                contentDescription = "Shuffle",
                tint = if (isShuffle) neo.onYellow else neo.iconPrimary,
                modifier = Modifier.size(22.dp)
            )
        }

        // Previous
        NeoBrutalIconButton(
            onClick = onPrevious,
            backgroundColor = neo.card,
            size = 54.dp,
            cornerRadius = 5.dp,
            modifier = Modifier.testTag("full_player_prev_btn")
        ) {
            Icon(
                imageVector = Icons.Default.SkipPrevious,
                contentDescription = "Previous Track",
                tint = neo.iconPrimary,
                modifier = Modifier.size(28.dp)
            )
        }

        // Large Bold Red Play/Pause (KOMI primary CTA)
        NeoBrutalIconButton(
            onClick = onTogglePlayPause,
            backgroundColor = neo.buttonBg,
            size = 70.dp,
            cornerRadius = 5.dp,
            modifier = Modifier.testTag("full_player_play_pause_btn")
        ) {
            if (isBuffering) {
                CircularProgressIndicator(
                    color = neo.onButtonBg,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(28.dp)
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = neo.onButtonBg,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        // Next
        NeoBrutalIconButton(
            onClick = onNext,
            backgroundColor = neo.card,
            size = 54.dp,
            cornerRadius = 5.dp,
            modifier = Modifier.testTag("full_player_next_btn")
        ) {
            Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = "Next Track",
                tint = neo.iconPrimary,
                modifier = Modifier.size(28.dp)
            )
        }

        // Repeat
        NeoBrutalIconButton(
            onClick = onCycleRepeat,
            backgroundColor = if (repeatMode != RepeatMode.OFF) neo.yellow else neo.card,
            size = 48.dp,
            cornerRadius = 5.dp,
            modifier = Modifier.testTag("full_player_repeat_btn")
        ) {
            Icon(
                imageVector = if (repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                contentDescription = "Repeat Mode",
                tint = if (repeatMode != RepeatMode.OFF) neo.onYellow else neo.iconPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun AudioSpecificationDialog(
    currentTrack: Track,
    playbackState: PlaybackState,
    lyricsOffset: Long,
    eqBandsName: String,
    onDismiss: () -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = neo.card,
        textContentColor = neo.textPrimary,
        titleContentColor = neo.textPrimary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = neo.pink,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Audio Stream Architecture",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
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
                    color = neo.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                AudioSpecRow("Audio Format", "${playbackState.audioTelemetry.format} (${currentTrack.qualityBadge})")
                AudioSpecRow("Bitrate", "${playbackState.audioTelemetry.bitrateKbps} kbps")
                AudioSpecRow("Sample Rate", "${playbackState.audioTelemetry.sampleRateHz} Hz")
                AudioSpecRow("Bit Depth", "${playbackState.audioTelemetry.bitDepth}-bit")
                AudioSpecRow("Audio Channels", playbackState.audioTelemetry.channels)
                AudioSpecRow("Output Device", playbackState.audioOutputDevice)
                AudioSpecRow(
                    "Virtual Surround",
                    if (playbackState.isVirtualSurroundEnabled) "Active (${playbackState.virtualizerStrength}/1000)" else "Bypassed"
                )
                AudioSpecRow(
                    "Preamp Gain",
                    String.format(Locale.getDefault(), "%.1f dB", playbackState.preampGainDb)
                )
                AudioSpecRow("Bass / Treble Boost", "${playbackState.bassBoostStrength} / ${playbackState.trebleBoostStrength}")
                AudioSpecRow(
                    "Equalizer",
                    if (playbackState.isEqEnabled) "${playbackState.activePresetName} ($eqBandsName)" else "Bypassed"
                )
                AudioSpecRow("Lyrics Offset", "${if (lyricsOffset > 0) "+" else ""}${lyricsOffset}ms")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = neo.pink, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun AudioSpecRow(label: String, value: String) {
    val neo = MaterialTheme.neoBrutal
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = neo.textSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = neo.textPrimary
        )
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.getDefault(), "%d:%02d", min, sec)
}
