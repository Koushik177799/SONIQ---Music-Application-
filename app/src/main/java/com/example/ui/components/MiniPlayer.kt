package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.audio.PlaybackState
import com.example.data.model.Track
import com.example.ui.theme.neoBrutal

/**
 * Floating Neo-Brutalist Mini Player matching References #4, #5, #6:
 * - White card (#FFFFFF), thick #080808 border, crisp offset black shadow
 * - Left: 46dp rounded-square artwork with black border
 * - Center: Bold song title + grey artist
 * - Right: Cyan (#00DDE5) rounded-square Play/Pause button + Next icon (▸|)
 */
@Composable
fun MiniPlayer(
    playbackState: PlaybackState,
    onExpandPlayer: () -> Unit,
    onOpenLyrics: (() -> Unit)? = null,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.neoBrutal.cyan
) {
    val track = playbackState.currentTrack
    val neo = MaterialTheme.neoBrutal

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
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                NeoBrutalCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mini_player"),
                    backgroundColor = neo.card,
                    borderColor = neo.border,
                    shadowColor = neo.shadow,
                    cornerRadius = 18.dp,
                    borderWidth = 2.2.dp,
                    shadowOffsetX = 3.dp,
                    shadowOffsetY = 4.dp,
                    onClick = onExpandPlayer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: 46dp rounded-square artwork with crisp border
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.8.dp, neo.border, RoundedCornerShape(10.dp))
                        ) {
                            SoniqArtworkImage(
                                artworkUri = track.coverUrl,
                                contentDescription = "Cover for ${track.title}",
                                modifier = Modifier.size(46.dp),
                                shape = RoundedCornerShape(10.dp),
                                iconSize = 20.dp
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Center: Bold Song Title & Artist
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = neo.textPrimary
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = neo.textSecondary
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Right: Cyan Rounded-Square Play/Pause Button
                        NeoBrutalCard(
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mini_player_play_pause_btn"),
                            backgroundColor = neo.cyan,
                            borderColor = neo.border,
                            shadowColor = neo.shadow,
                            cornerRadius = 12.dp,
                            borderWidth = 2.dp,
                            shadowOffsetX = 2.dp,
                            shadowOffsetY = 3.dp,
                            onClick = onTogglePlayPause
                        ) {
                            if (playbackState.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(18.dp),
                                    color = neo.onCyan,
                                    strokeWidth = 2.2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                    tint = neo.onCyan,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(24.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        // Next Track Button (48dp touch target)
                        IconButton(
                            onClick = onNextTrack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mini_player_next_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Next Track",
                                tint = neo.textPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
