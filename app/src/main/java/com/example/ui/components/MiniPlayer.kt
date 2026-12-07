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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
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
 * Compact Apple-Music-proportioned Retro-Industrial Mini Player:
 * - Warm cream/card surface, crisp black outline, offset black shadow, minimal 5dp corners
 * - Left: 40dp crisp square artwork
 * - Center: Bold condensed song title + artist
 * - Right: Like icon toggle + Bold Red square Play/Pause button + Next button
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
    accentColor: Color = MaterialTheme.neoBrutal.buttonBg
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
                    .padding(horizontal = 12.dp, vertical = 3.dp)
            ) {
                NeoBrutalCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mini_player"),
                    backgroundColor = neo.card,
                    borderColor = neo.border,
                    shadowColor = neo.shadow,
                    cornerRadius = 5.dp,
                    borderWidth = 2.dp,
                    shadowOffsetX = 2.5.dp,
                    shadowOffsetY = 3.5.dp,
                    onClick = onExpandPlayer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Compact 40dp crisp square artwork
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .border(1.8.dp, neo.border, RoundedCornerShape(3.dp))
                        ) {
                            SoniqArtworkImage(
                                artworkUri = track.coverUrl,
                                contentDescription = "Cover for ${track.title}",
                                modifier = Modifier.size(40.dp),
                                shape = RoundedCornerShape(3.dp),
                                iconSize = 18.dp
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Center: Bold Song Title & Artist
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = neo.textPrimary
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = neo.textSecondary
                            )
                        }

                        // Favorite / Like Toggle (48dp touch target)
                        IconButton(
                            onClick = { onToggleFavorite(track) },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("mini_player_favorite_btn")
                        ) {
                            Icon(
                                imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (track.isFavorite) "Remove from Favourites" else "Add to Favourites",
                                tint = if (track.isFavorite) neo.buttonBg else neo.iconPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Right: Bold Red Rectangular Play/Pause Button
                        NeoBrutalCard(
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("mini_player_play_pause_btn"),
                            backgroundColor = neo.buttonBg,
                            borderColor = neo.border,
                            shadowColor = neo.shadow,
                            cornerRadius = 4.dp,
                            borderWidth = 2.dp,
                            shadowOffsetX = 1.5.dp,
                            shadowOffsetY = 2.dp,
                            onClick = onTogglePlayPause
                        ) {
                            if (playbackState.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(16.dp),
                                    color = neo.onButtonBg,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                    tint = neo.onButtonBg,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(22.dp)
                                )
                            }
                        }

                        // Next Track Button
                        IconButton(
                            onClick = onNextTrack,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("mini_player_next_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Next Track",
                                tint = neo.iconPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
