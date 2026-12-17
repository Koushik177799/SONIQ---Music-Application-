package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.data.model.AnimationPerformanceMode
import com.example.data.model.PlayerCustomizationSettings
import com.example.data.model.Track
import com.example.ui.theme.LocalAnimationPerformanceMode
import com.example.ui.theme.SoniqThemeEngine
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.NowPlayingMeta

/**
 * Compact Customizable Mini Player insulated from 200ms progress ticks.
 */
@Composable
fun MiniPlayer(
    nowPlaying: NowPlayingMeta,
    onExpandPlayer: () -> Unit,
    onOpenLyrics: (() -> Unit)? = null,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.neoBrutal.buttonBg,
    playerCustomization: PlayerCustomizationSettings = PlayerCustomizationSettings(),
    animateExpansion: Boolean = true
) {
    val track = nowPlaying.currentTrack
    val neo = MaterialTheme.neoBrutal
    val animMode = LocalAnimationPerformanceMode.current
    val enterAnim = remember(animMode, animateExpansion) {
        if (!animateExpansion) EnterTransition.None
        else when (animMode) {
            AnimationPerformanceMode.FULL -> slideInVertically { it }
            AnimationPerformanceMode.REDUCED,
            AnimationPerformanceMode.MINIMAL -> fadeIn(tween(110))
            AnimationPerformanceMode.DISABLED_NON_ESSENTIAL -> EnterTransition.None
        }
    }
    val exitAnim = remember(animMode, animateExpansion) {
        if (!animateExpansion) ExitTransition.None
        else when (animMode) {
            AnimationPerformanceMode.FULL -> slideOutVertically { it }
            AnimationPerformanceMode.REDUCED,
            AnimationPerformanceMode.MINIMAL -> fadeOut(tween(100))
            AnimationPerformanceMode.DISABLED_NON_ESSENTIAL -> ExitTransition.None
        }
    }

    val artSize = playerCustomization.miniPlayerArtworkSizeDp.coerceIn(32, 54).dp
    val artCorner = (playerCustomization.artworkCornerRadiusDp.coerceIn(0, 24)).dp
    val artShape = remember(artCorner) { RoundedCornerShape(artCorner) }
    val btnColor = remember(playerCustomization.buttonColorHex, neo.buttonBg) {
        SoniqThemeEngine.parseHexColorOrNull(playerCustomization.buttonColorHex) ?: neo.buttonBg
    }
    val onBtnColor = remember(btnColor) { SoniqThemeEngine.accessibleForegroundOn(btnColor) }
    val playBtnCorner = if (playerCustomization.buttonShape.isCircle) 21.dp else playerCustomization.buttonShape.cornerDp.dp

    AnimatedVisibility(
        visible = track != null,
        enter = enterAnim,
        exit = exitAnim,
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
                        .heightIn(min = playerCustomization.miniPlayerHeightDp.coerceIn(50, 80).dp)
                        .testTag("mini_player"),
                    backgroundColor = neo.card,
                    borderColor = neo.border,
                    shadowColor = neo.shadow,
                    cornerRadius = neo.cornerRadius,
                    borderWidth = neo.borderWidth,
                    shadowOffsetX = neo.shadowOffsetX,
                    shadowOffsetY = neo.shadowOffsetY,
                    onClick = onExpandPlayer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(artSize)
                                .clip(artShape)
                                .border(1.6.dp, neo.border, artShape)
                        ) {
                            SoniqArtworkImage(
                                artworkUri = track.coverUrl,
                                contentDescription = "Cover for ${track.title}",
                                modifier = Modifier.size(artSize),
                                shape = artShape,
                                iconSize = 18.dp,
                                targetSizePx = 128
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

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

                        IconButton(
                            onClick = { onToggleFavorite(track) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mini_player_favorite_btn")
                        ) {
                            Icon(
                                imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (track.isFavorite) "Remove from Favourites" else "Add to Favourites",
                                tint = if (track.isFavorite) btnColor else neo.iconPrimary,
                                modifier = Modifier.size((20f * neo.iconSizeScale).dp)
                            )
                        }

                        NeoBrutalCard(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(42.dp)
                                .testTag("mini_player_play_pause_btn"),
                            backgroundColor = btnColor,
                            borderColor = neo.border,
                            shadowColor = neo.shadow,
                            cornerRadius = playBtnCorner,
                            borderWidth = neo.borderWidth,
                            shadowOffsetX = (neo.shadowOffsetX.value * 0.6f).dp,
                            shadowOffsetY = (neo.shadowOffsetY.value * 0.6f).dp,
                            onClick = onTogglePlayPause
                        ) {
                            if (nowPlaying.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(16.dp),
                                    color = onBtnColor,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (nowPlaying.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (nowPlaying.isPlaying) "Pause" else "Play",
                                    tint = onBtnColor,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size((22f * neo.iconSizeScale).dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onNextTrack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mini_player_next_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Next Track",
                                tint = neo.iconPrimary,
                                modifier = Modifier.size((24f * neo.iconSizeScale).dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Backward-compatible overload accepting full PlaybackState.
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
    MiniPlayer(
        nowPlaying = NowPlayingMeta(
            currentTrack = playbackState.currentTrack,
            isPlaying = playbackState.isPlaying,
            isBuffering = playbackState.isBuffering
        ),
        onExpandPlayer = onExpandPlayer,
        onOpenLyrics = onOpenLyrics,
        onTogglePlayPause = onTogglePlayPause,
        onNextTrack = onNextTrack,
        onToggleFavorite = onToggleFavorite,
        modifier = modifier,
        accentColor = accentColor
    )
}
