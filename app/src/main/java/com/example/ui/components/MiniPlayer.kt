package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.audio.PlaybackState
import com.example.data.model.Track
import com.example.ui.theme.isMaterial3
import com.example.ui.theme.liquidGlass

@Composable
fun MiniPlayer(
    playbackState: PlaybackState,
    onExpandPlayer: () -> Unit,
    onOpenLyrics: (() -> Unit)? = null,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val track = playbackState.currentTrack
    val isDark = MaterialTheme.liquidGlass.isDark
    val isM3 = MaterialTheme.isMaterial3
    val colorScheme = MaterialTheme.colorScheme

    val textPrimary = if (isM3) colorScheme.onSurface else if (isDark) Color(0xFFFFFFFF) else Color(0xFF000000)
    val textSecondary = if (isM3) colorScheme.onSurfaceVariant else if (isDark) Color(0xFFBDBDBD) else Color(0xFF666666)

    val cardShape = if (isM3) RoundedCornerShape(16.dp) else RoundedCornerShape(22.dp)
    val horizontalMargin = if (isM3) 12.dp else 14.dp

    val cardBg = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.20f),
                Color(0xFF14192E).copy(alpha = 0.90f),
                Color(0xFF070A14).copy(alpha = 0.96f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.96f),
                Color(0xFFF1F5F9).copy(alpha = 0.95f),
                Color(0xFFE2E8F0).copy(alpha = 0.96f)
            )
        )
    }

    AnimatedVisibility(
        visible = track != null,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
        modifier = modifier
    ) {
        if (track != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalMargin, vertical = if (isM3) 6.dp else 4.dp)
                    .height(64.dp)
                    .then(
                        if (isM3) {
                            Modifier
                                .clip(cardShape)
                                .background(colorScheme.surfaceContainerHigh)
                                .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.65f), cardShape)
                        } else {
                            Modifier
                                .shadow(
                                    elevation = 18.dp,
                                    shape = cardShape,
                                    spotColor = accentColor.copy(alpha = 0.28f),
                                    ambientColor = if (isDark) Color.Black.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.14f)
                                )
                                .clip(cardShape)
                                .background(brush = cardBg)
                                .border(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            if (isDark) Color.White.copy(alpha = 0.60f) else Color.White,
                                            if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
                                        )
                                    ),
                                    shape = cardShape
                                )
                        }
                    )
                    .clickable { onExpandPlayer() }
                    .testTag("mini_player")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: 44x44dp album art with rounded corners
                        val artShape = if (isM3) RoundedCornerShape(10.dp) else RoundedCornerShape(12.dp)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(artShape)
                                .border(0.6.dp, textPrimary.copy(alpha = 0.18f), artShape)
                        ) {
                            SoniqArtworkImage(
                                artworkUri = track.coverUrl,
                                contentDescription = "Cover for ${track.title}",
                                modifier = Modifier.size(44.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Centre: Song title & artist
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = textPrimary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.5.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = textSecondary
                                )

                                if (playbackState.sleepTimerRemainingSeconds > 0) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Bedtime,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(9.dp)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        val rem = (playbackState.sleepTimerRemainingSeconds + 59) / 60
                                        Text(
                                            text = if (playbackState.isSleepTimerEndOfTrack) "Track" else "${rem}m",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor
                                        )
                                    }
                                }
                            }
                        }

                        // Right: Compact Favorite, Play/Pause, and Next buttons
                        IconButton(
                            onClick = { onToggleFavorite(track) },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("mini_player_favorite_btn")
                        ) {
                            Icon(
                                imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (track.isFavorite) "Remove from Favourites" else "Add to Favourites",
                                tint = if (track.isFavorite) colorScheme.primary else textSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        if (isM3) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colorScheme.primaryContainer)
                                    .clickable { onTogglePlayPause() }
                                    .testTag("mini_player_play_pause_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (playbackState.isBuffering) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = colorScheme.onPrimaryContainer,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                        tint = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else {
                            IconButton(
                                onClick = { onTogglePlayPause() },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("mini_player_play_pause_btn")
                            ) {
                                if (playbackState.isBuffering) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = textPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                        tint = textPrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onNextTrack,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("mini_player_next_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Next Track",
                                tint = textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Progress bar
                    val progress = if (playbackState.durationMs > 0) {
                        (playbackState.currentPositionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isM3) 3.dp else 2.dp),
                        color = colorScheme.primary,
                        trackColor = if (isM3) colorScheme.surfaceVariant else Color.White.copy(alpha = 0.08f)
                    )
                }
            }
        }
    }
}
