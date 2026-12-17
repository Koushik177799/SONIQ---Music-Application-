package com.example.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SongCardStyle
import com.example.data.model.Track
import com.example.ui.theme.fontStudio
import com.example.ui.theme.neoBrutal

private val PlayingOverlayBg = Color(0x80000000)

/**
 * Single @Immutable callback holder allocated ONCE per screen via `remember(viewModel)`
 * so LazyColumn track rows allocate ZERO inline lambdas during 90/120Hz scrolling.
 */
@Immutable
data class TrackRowActions(
    val onPlayTrack: (Track, Int) -> Unit,
    val onToggleFavorite: (Track) -> Unit,
    val onAddToQueue: (Track) -> Unit,
    val onPlayNext: (Track) -> Unit,
    val onAddToPlaylist: (Track) -> Unit,
    val onDownload: (Track) -> Unit = {},
    val onRemoveDownload: (Track) -> Unit = {},
    val onEditArtwork: ((Track) -> Unit)? = null,
    val onMarkAsRingtone: ((Track) -> Unit)? = null,
    val onExcludeFromLibrary: ((Track) -> Unit)? = null,
    val onHideTrack: ((Track) -> Unit)? = null,
    val onBlockArtist: ((String) -> Unit)? = null,
    val onMoveUp: ((Int) -> Unit)? = null,
    val onMoveDown: ((Int) -> Unit)? = null,
    val hideTrackLabel: String = "Hide this song"
)

/**
 * High-performance fast-path TrackItemRow backed by a single @Immutable [TrackRowActions]
 * object, strictly-stable [SoniqTrackThumbnail], and hoisted [LocalFontStudio] styles.
 */
@Composable
fun FastTrackItemRow(
    track: Track,
    index: Int,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    actions: TrackRowActions,
    artworkSizeDp: Int = 46,
    songCardStyle: SongCardStyle = SongCardStyle.NEO_BRUTAL,
    compactMode: Boolean = false,
    cardCornerRadiusDp: Int = -1,
    modifier: Modifier = Modifier
) {
    val onRowClick = remember(track, index, actions) { { actions.onPlayTrack(track, index) } }
    val onFav = remember(track, actions) { { actions.onToggleFavorite(track) } }
    val onQueue = remember(track, actions) { { actions.onAddToQueue(track) } }
    val onNext = remember(track, actions) { { actions.onPlayNext(track) } }
    val onPlaylist = remember(track, actions) { { actions.onAddToPlaylist(track) } }
    val onDl = remember(track, actions) { { actions.onDownload(track) } }
    val onRemDl = remember(track, actions) { { actions.onRemoveDownload(track) } }
    val onUp = remember(index, actions) {
        actions.onMoveUp?.let { fn -> { fn(index) } }
    }
    val onDown = remember(index, actions) {
        actions.onMoveDown?.let { fn -> { fn(index) } }
    }

    TrackItemRow(
        track = track,
        isCurrentTrack = isCurrentTrack,
        isPlaying = isPlaying,
        onClick = onRowClick,
        onToggleFavorite = onFav,
        onAddToQueue = onQueue,
        onPlayNext = onNext,
        onAddToPlaylist = onPlaylist,
        onDownload = onDl,
        onRemoveDownload = onRemDl,
        onHideTrack = actions.onHideTrack,
        onBlockArtist = actions.onBlockArtist,
        onEditArtwork = actions.onEditArtwork,
        onMarkAsRingtone = actions.onMarkAsRingtone,
        onExcludeFromLibrary = actions.onExcludeFromLibrary,
        onMoveUp = onUp,
        onMoveDown = onDown,
        hideTrackLabel = actions.hideTrackLabel,
        artworkSizeDp = artworkSizeDp,
        songCardStyle = songCardStyle,
        compactMode = compactMode,
        cardCornerRadiusDp = cardCornerRadiusDp,
        modifier = modifier
    )
}

/**
 * Retro-Pop Neo-Brutalist Song Card.
 *
 * Performance-hardened:
 * - Uses strictly-stable [SoniqTrackThumbnail] (zero `Any?` parameter).
 * - Uses hoisted [MaterialTheme.fontStudio] TextStyles (zero per-row TextStyle.copy allocations).
 * - Single-pass NeoBrutalCard canvas draw, lazy DropdownMenu composition only when tapped.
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
    artworkSizeDp: Int = 46,
    songCardStyle: SongCardStyle = SongCardStyle.NEO_BRUTAL,
    compactMode: Boolean = false,
    cardCornerRadiusDp: Int = -1,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    val neo = MaterialTheme.neoBrutal
    val fonts = MaterialTheme.fontStudio

    val cardBg = if (isCurrentTrack) {
        val a = 0.14f
        Color(
            red = neo.buttonBg.red * a + neo.card.red * (1f - a),
            green = neo.buttonBg.green * a + neo.card.green * (1f - a),
            blue = neo.buttonBg.blue * a + neo.card.blue * (1f - a),
            alpha = 1f
        )
    } else {
        neo.card
    }
    val subtitle = remember(track.artist, track.album) { "${track.artist} • ${track.album}" }

    val baseArtSize = if (compactMode) (artworkSizeDp - 4).coerceAtLeast(34) else artworkSizeDp
    val effectiveArtSize = baseArtSize.coerceIn(34, 72).dp
    val cardCorner = if (cardCornerRadiusDp >= 0) {
        cardCornerRadiusDp.coerceIn(0, 24).dp
    } else {
        when (songCardStyle) {
            SongCardStyle.NEO_BRUTAL -> neo.cornerRadius
            SongCardStyle.COMPACT_MINIMAL -> 4.dp
            SongCardStyle.ELEVATED_ROUNDED -> 14.dp
            SongCardStyle.OUTLINED_FLAT -> 8.dp
        }
    }
    val cardBorderW = when (songCardStyle) {
        SongCardStyle.COMPACT_MINIMAL -> 1.dp
        SongCardStyle.OUTLINED_FLAT -> 1.5.dp
        else -> neo.borderWidth
    }
    val cardShadowX = when (songCardStyle) {
        SongCardStyle.NEO_BRUTAL -> neo.shadowOffsetX
        SongCardStyle.ELEVATED_ROUNDED -> 1.5.dp
        else -> 0.dp
    }
    val cardShadowY = when (songCardStyle) {
        SongCardStyle.NEO_BRUTAL -> neo.shadowOffsetY
        SongCardStyle.ELEVATED_ROUNDED -> 2.dp
        else -> 0.dp
    }
    val rowVerticalPad = when {
        compactMode -> 4.dp
        songCardStyle == SongCardStyle.COMPACT_MINIMAL -> 5.dp
        else -> 8.dp
    }

    NeoBrutalCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("track_row_${track.id}"),
        backgroundColor = cardBg,
        borderColor = neo.border,
        shadowColor = neo.shadow,
        cornerRadius = cardCorner,
        borderWidth = cardBorderW,
        shadowOffsetX = cardShadowX,
        shadowOffsetY = cardShadowY,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = rowVerticalPad),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Strictly-skippable Square Album Artwork
            Box(
                modifier = Modifier.size(effectiveArtSize),
                contentAlignment = Alignment.Center
            ) {
                SoniqTrackThumbnail(
                    coverUrl = track.coverUrl,
                    contentDescription = "Cover for ${track.title}",
                    sizeDp = effectiveArtSize,
                    borderColor = neo.border,
                    borderWidth = 1.6.dp,
                    targetSizePx = 128
                )
                if (isCurrentTrack && isPlaying) {
                    Box(
                        modifier = Modifier
                            .size(effectiveArtSize)
                            .background(PlayingOverlayBg),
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

            // Center: Hoisted Font-Studio Song Title + Artist
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = track.title,
                    style = fonts.trackTitleStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isCurrentTrack) neo.buttonBg else neo.textPrimary
                )
                Spacer(modifier = Modifier.height(1.5.dp))
                Text(
                    text = subtitle,
                    style = fonts.trackSubtitleStyle,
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
