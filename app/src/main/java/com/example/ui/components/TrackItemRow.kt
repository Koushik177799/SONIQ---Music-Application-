package com.example.ui.components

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
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Track
import com.example.ui.theme.neoBrutal

private val TrackArtShape = RoundedCornerShape(3.dp)

/**
 * Retro-Pop Neo-Brutalist Song Card matching Reference #1 (Home) & Reference #5 (Search).
 *
 * - Pure white card (#FFFFFF), thick #080808 outline, solid bottom-right offset shadow
 * - Left: 50dp rounded-square album artwork with crisp black border
 * - Center: Bold song title + secondary grey artist
 * - Right: Three-dot overflow menu with Favorite, Queue, Playlist, Artwork Edit, Download & Smart Scanner actions
 */
@Composable
fun TrackItemRow(
    track: Track,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToQueue: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDownload: () -> Unit = {},
    onRemoveDownload: () -> Unit = {},
    onHideTrack: ((Track) -> Unit)? = null,
    onBlockArtist: ((String) -> Unit)? = null,
    onEditArtwork: ((Track) -> Unit)? = null,
    onMarkAsRingtone: ((Track) -> Unit)? = null,
    onExcludeFromLibrary: ((Track) -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    hideTrackLabel: String = "Hide this song",
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    val neo = MaterialTheme.neoBrutal

    val cardBg = if (isCurrentTrack) {
        neo.buttonBg.copy(alpha = 0.14f).let { tint ->
            Color(
                red = tint.red * tint.alpha + neo.card.red * (1f - tint.alpha),
                green = tint.green * tint.alpha + neo.card.green * (1f - tint.alpha),
                blue = tint.blue * tint.alpha + neo.card.blue * (1f - tint.alpha),
                alpha = 1f
            )
        }
    } else neo.card

    NeoBrutalCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("track_row_${track.id}"),
        backgroundColor = cardBg,
        borderColor = neo.border,
        shadowColor = neo.shadow,
        cornerRadius = 5.dp,
        borderWidth = 2.dp,
        shadowOffsetX = 2.5.dp,
        shadowOffsetY = 3.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Crisp Square Album Artwork with black outline
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(TrackArtShape)
                    .border(1.8.dp, neo.border, TrackArtShape),
                contentAlignment = Alignment.Center
            ) {
                SoniqArtworkImage(
                    model = track.coverUrl,
                    contentDescription = "Cover for ${track.title}",
                    modifier = Modifier.size(46.dp),
                    shape = TrackArtShape,
                    iconSize = 20.dp,
                    targetSizePx = 144
                )
                if (isCurrentTrack && isPlaying) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(Color.Black.copy(alpha = 0.50f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "Playing",
                            tint = neo.buttonBg,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Center: Bold Condensed Song Title + Secondary Artist
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isCurrentTrack) neo.buttonBg else neo.textPrimary
                )
                Spacer(modifier = Modifier.height(1.5.dp))
                Text(
                    text = "${track.artist} • ${track.album}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = neo.textSecondary
                )
            }

            // Right: Three-dot Menu Button (48dp touch target)
            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("track_more_btn_${track.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More Options",
                        tint = neo.iconPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (showMenu) {
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(neo.card)
                    ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (track.isFavorite) "Remove from Favourites" else "Add to Favourites",
                                fontWeight = FontWeight.SemiBold,
                                color = neo.textPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = null,
                                tint = neo.pink
                            )
                        },
                        onClick = {
                            onToggleFavorite()
                            showMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Play Next", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = neo.textPrimary) },
                        onClick = {
                            onPlayNext()
                            showMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to Queue", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = neo.textPrimary) },
                        onClick = {
                            onAddToQueue()
                            showMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to Playlist", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, tint = neo.textPrimary) },
                        onClick = {
                            onAddToPlaylist()
                            showMenu = false
                        }
                    )
                    if (onEditArtwork != null) {
                        DropdownMenuItem(
                            text = { Text("Change Album Artwork", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = neo.textPrimary) },
                            onClick = {
                                onEditArtwork(track)
                                showMenu = false
                            }
                        )
                    }
                    if (!track.isDownloaded) {
                        DropdownMenuItem(
                            text = { Text("Save to Downloaded", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.Download, contentDescription = null, tint = neo.textPrimary) },
                            onClick = {
                                onDownload()
                                showMenu = false
                            }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("Remove from Downloaded", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.Download, contentDescription = null, tint = neo.pink) },
                            onClick = {
                                onRemoveDownload()
                                showMenu = false
                            }
                        )
                    }
                    if (onMarkAsRingtone != null) {
                        DropdownMenuItem(
                            text = { Text("Mark as Ringtone", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = neo.textSecondary) },
                            onClick = {
                                onMarkAsRingtone(track)
                                showMenu = false
                            }
                        )
                    }
                    if (onExcludeFromLibrary != null) {
                        DropdownMenuItem(
                            text = { Text("Exclude from Library", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = neo.textSecondary) },
                            onClick = {
                                onExcludeFromLibrary(track)
                                showMenu = false
                            }
                        )
                    }
                    if (onMoveUp != null) {
                        DropdownMenuItem(
                            text = { Text("Move Up", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = neo.textPrimary) },
                            onClick = {
                                onMoveUp()
                                showMenu = false
                            }
                        )
                    }
                    if (onMoveDown != null) {
                        DropdownMenuItem(
                            text = { Text("Move Down", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = neo.textPrimary) },
                            onClick = {
                                onMoveDown()
                                showMenu = false
                            }
                        )
                    }
                    if (onHideTrack != null) {
                        DropdownMenuItem(
                            text = { Text(hideTrackLabel, fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = neo.textSecondary) },
                            onClick = {
                                onHideTrack(track)
                                showMenu = false
                            }
                        )
                    }
                    if (onBlockArtist != null) {
                        DropdownMenuItem(
                            text = { Text("Hide '${track.artist}'", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = neo.textSecondary) },
                            onClick = {
                                onBlockArtist(track.artist)
                                showMenu = false
                            }
                        )
                    }
                    }
                }
            }
        }
    }
}
