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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Track
import com.example.ui.theme.isMaterial3
import com.example.ui.theme.liquidGlass
import java.util.Locale

/**
 * Standardized, globally unified Song Card component for SONIQ.
 *
 * Guarantees 100% consistent sizing across all lists (All Songs, Favorites,
 * Downloaded, Playlists, Search, and Explore feeds):
 * - Fixed compact height: 66.dp
 * - Strict horizontal layout: [Artwork (48dp)] [Song Info (weight 1f)] [Duration] [Favorite] [More Options]
 * - Truncated single-line title and artist (prevents multiline height expansion)
 * - Vertically centered alignment for all internal elements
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
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }

    val theme = MaterialTheme.liquidGlass
    val isDark = theme.isDark
    val isM3 = MaterialTheme.isMaterial3
    val colorScheme = MaterialTheme.colorScheme

    val bgBrush = if (isCurrentTrack) {
        Brush.horizontalGradient(
            listOf(
                colorScheme.primary.copy(alpha = if (isDark) 0.35f else 0.22f),
                Color(0xFF9D4EDD).copy(alpha = if (isDark) 0.22f else 0.15f),
                if (isDark) Color(0xFF070B18).copy(alpha = 0.85f) else Color(0xFFF1F5F9).copy(alpha = 0.90f)
            )
        )
    } else {
        if (isDark) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.14f),
                    Color(0xFF090E1F).copy(alpha = 0.70f),
                    Color(0xFF04060E).copy(alpha = 0.85f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color(0xFFF8FAFC).copy(alpha = 0.88f),
                    Color(0xFFE2E8F0).copy(alpha = 0.85f)
                )
            )
        }
    }

    val borderBrush = if (isCurrentTrack) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.65f),
                colorScheme.primary.copy(alpha = 0.35f)
            )
        )
    } else {
        LiquidGlassTokens.glassBorderBrush(topAlpha = 0.38f, bottomAlpha = 0.06f, isDark = isDark)
    }

    val cardShape = if (isM3) RoundedCornerShape(14.dp) else RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .then(
                if (isM3) {
                    Modifier
                        .clip(cardShape)
                        .background(
                            if (isCurrentTrack) colorScheme.secondaryContainer
                            else colorScheme.surfaceContainerLow
                        )
                        .border(
                            width = 1.dp,
                            color = if (isCurrentTrack) colorScheme.primary.copy(alpha = 0.45f)
                            else colorScheme.outlineVariant.copy(alpha = 0.45f),
                            shape = cardShape
                        )
                } else {
                    Modifier
                        .shadow(
                            elevation = if (isCurrentTrack) 8.dp else 2.dp,
                            shape = cardShape,
                            spotColor = if (isCurrentTrack) colorScheme.primary.copy(alpha = 0.35f) else Color.Transparent
                        )
                        .clip(cardShape)
                        .background(bgBrush)
                        .border(1.dp, borderBrush, cardShape)
                }
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp)
            .testTag("track_row_${track.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Album Artwork (Extreme Left, Fixed 48x48, Vertically Centered)
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            SoniqArtworkImage(
                model = track.coverUrl,
                contentDescription = "Cover for ${track.title}",
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(0.8.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                iconSize = 22.dp
            )
            if (isCurrentTrack && isPlaying) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Playing",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // 2. Song Information (Center, Weight 1f, Fixed 2-Line Layout with Ellipsis)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 6.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isCurrentTrack) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 14.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isCurrentTrack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (track.qualityBadge.isNotBlank()) {
                    Spacer(modifier = Modifier.width(5.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            .padding(horizontal = 4.dp, vertical = 0.5.dp)
                    ) {
                        Text(
                            text = track.qualityBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            ),
                            maxLines = 1
                        )
                    }
                }

                if (track.isDownloaded) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Downloaded",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        // 3. Right-Side Elements: [Duration] [Favourite] [More Options]
        val minutes = (track.durationMs / 1000) / 60
        val seconds = (track.durationMs / 1000) % 60
        Text(
            text = String.format(Locale.getDefault(), "%d:%02d", minutes, seconds),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End
            ),
            maxLines = 1,
            modifier = Modifier.widthIn(min = 34.dp)
        )

        Spacer(modifier = Modifier.width(4.dp))

        // 4. Favourite Heart Icon
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (track.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }

        // 5. Three-Dot Overflow Menu
        Box {
            IconButton(
                onClick = { showMenu = true },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More Options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                if (onEditArtwork != null) {
                    DropdownMenuItem(
                        text = { Text("Change Album Artwork") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = {
                            onEditArtwork(track)
                            showMenu = false
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Play Next") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null) },
                    onClick = {
                        onPlayNext()
                        showMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to Queue") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null) },
                    onClick = {
                        onAddToQueue()
                        showMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to Playlist") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null) },
                    onClick = {
                        onAddToPlaylist()
                        showMenu = false
                    }
                )
                if (!track.isDownloaded) {
                    DropdownMenuItem(
                        text = { Text("Download for Offline") },
                        leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                        onClick = {
                            onDownload()
                            showMenu = false
                        }
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text("Delete Download") },
                        leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                        onClick = {
                            onRemoveDownload()
                            showMenu = false
                        }
                    )
                }
                if (onHideTrack != null) {
                    DropdownMenuItem(
                        text = { Text("Hide this song") },
                        leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null) },
                        onClick = {
                            onHideTrack(track)
                            showMenu = false
                        }
                    )
                }
                if (onBlockArtist != null) {
                    DropdownMenuItem(
                        text = { Text("Never recommend '${track.artist}'") },
                        leadingIcon = { Icon(Icons.Default.Block, contentDescription = null) },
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
