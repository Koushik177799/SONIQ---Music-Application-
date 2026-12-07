package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.audio.TrackSorter
import com.example.data.model.HomeSortOption
import com.example.data.model.Track
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalFilterChip
import com.example.ui.components.NeoBrutalIconButton
import com.example.ui.components.NeoBrutalPillBadge
import com.example.ui.components.SoniqArtworkImage
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.SoniqViewModel

@Composable
fun SongOrderManagementScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neo = MaterialTheme.neoBrutal
    val persistedTracks by viewModel.customOrderedTracks.collectAsState()
    val settings by viewModel.playerSettings.collectAsState()
    val isCustomSortActive = settings.homeSortOption == HomeSortOption.CUSTOM_ORDER

    var orderedTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var draggingTrackId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var itemHeightPx by remember { mutableIntStateOf(210) }

    LaunchedEffect(persistedTracks, draggingTrackId) {
        if (draggingTrackId == null) {
            orderedTracks = persistedTracks.distinctBy { it.id }
        }
    }

    val listState = rememberLazyListState()

    BackHandler { onBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 18.dp)
            .testTag("song_order_management_screen")
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                NeoBrutalIconButton(
                    onClick = onBack,
                    size = 48.dp,
                    cornerRadius = 5.dp,
                    modifier = Modifier.testTag("song_order_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Settings",
                        tint = neo.iconPrimary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    NeoBrutalPillBadge(
                        text = "SONG ORDER",
                        backgroundColor = neo.yellow,
                        textColor = neo.onYellow,
                        fontSize = 17,
                        cornerRadius = 4.dp,
                        horizontalPadding = 14.dp,
                        verticalPadding = 7.dp
                    )
                }
            }

            NeoBrutalIconButton(
                onClick = { viewModel.restoreOriginalSongOrder() },
                backgroundColor = neo.card,
                size = 48.dp,
                cornerRadius = 5.dp,
                modifier = Modifier.testTag("song_order_restore_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = "Restore Original Order",
                    tint = neo.buttonBg
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Status + Action Card
        NeoBrutalCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 5.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Drag handles or tap Up/Down arrows to set your permanent custom song order (${orderedTracks.size} tracks).",
                    style = MaterialTheme.typography.bodySmall,
                    color = neo.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeoBrutalFilterChip(
                        label = if (isCustomSortActive) "Custom Order Active" else "Use on Home",
                        isSelected = isCustomSortActive,
                        selectedBackgroundColor = neo.buttonBg,
                        selectedTextColor = neo.onButtonBg,
                        onClick = {
                            if (isCustomSortActive) {
                                viewModel.setHomeSortOption(HomeSortOption.RECENTLY_ADDED)
                            } else {
                                viewModel.saveCustomSongOrder(
                                    orderedTracks.map { it.id },
                                    activateCustomSort = true
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("song_order_activate_btn")
                    )
                    NeoBrutalFilterChip(
                        label = "Restore Original",
                        isSelected = false,
                        selectedBackgroundColor = neo.yellow,
                        selectedTextColor = neo.onYellow,
                        onClick = { viewModel.restoreOriginalSongOrder() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("song_order_reset_chip")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (orderedTracks.isEmpty()) {
            NeoBrutalCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 5.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = neo.buttonBg,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No songs in library yet",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textPrimary
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("song_order_list"),
                contentPadding = PaddingValues(bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(orderedTracks, key = { _, track -> track.id }) { index, track ->
                    val isDragging = draggingTrackId == track.id
                    val latestIndex by rememberUpdatedState(index)
                    val latestTracks by rememberUpdatedState(orderedTracks)

                    NeoBrutalCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffsetY else 0f
                                scaleX = if (isDragging) 1.02f else 1f
                                scaleY = if (isDragging) 1.02f else 1f
                            }
                            .onSizeChanged { size ->
                                if (size.height > 0) {
                                    itemHeightPx = (size.height + 24).coerceAtLeast(120)
                                }
                            }
                            .testTag("song_order_item_${track.id}"),
                        backgroundColor = if (isDragging) neo.yellow else neo.card,
                        cornerRadius = 5.dp,
                        shadowOffsetX = 2.5.dp,
                        shadowOffsetY = 3.5.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Drag handle
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .pointerInput(track.id) {
                                        detectDragGestures(
                                            onDragStart = {
                                                draggingTrackId = track.id
                                                dragOffsetY = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffsetY += dragAmount.y
                                                val stepThreshold = (itemHeightPx * 0.65f).coerceAtLeast(60f)
                                                val list = latestTracks
                                                val curIdx = list.indexOfFirst { it.id == track.id }
                                                if (curIdx >= 0) {
                                                    if (dragOffsetY > stepThreshold && curIdx < list.lastIndex) {
                                                        val updatedIds = TrackSorter.moveTrack(
                                                            list.map { it.id },
                                                            curIdx,
                                                            curIdx + 1
                                                        )
                                                        val byId = list.associateBy { it.id }
                                                        orderedTracks = updatedIds.mapNotNull { byId[it] }
                                                        dragOffsetY -= itemHeightPx
                                                    } else if (dragOffsetY < -stepThreshold && curIdx > 0) {
                                                        val updatedIds = TrackSorter.moveTrack(
                                                            list.map { it.id },
                                                            curIdx,
                                                            curIdx - 1
                                                        )
                                                        val byId = list.associateBy { it.id }
                                                        orderedTracks = updatedIds.mapNotNull { byId[it] }
                                                        dragOffsetY += itemHeightPx
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                draggingTrackId = null
                                                dragOffsetY = 0f
                                                viewModel.saveCustomSongOrder(latestTracks.map { it.id })
                                            },
                                            onDragCancel = {
                                                draggingTrackId = null
                                                dragOffsetY = 0f
                                                viewModel.saveCustomSongOrder(latestTracks.map { it.id })
                                            }
                                        )
                                    }
                                    .testTag("song_order_drag_${track.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DragHandle,
                                    contentDescription = "Drag to reorder ${track.title}",
                                    tint = if (isDragging) neo.onYellow else neo.textPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            // Order index badge
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(neo.background)
                                    .border(1.5.dp, neo.border, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = neo.textPrimary
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            SoniqArtworkImage(
                                model = track.coverUrl,
                                contentDescription = track.title,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .size(42.dp)
                                    .border(1.5.dp, neo.border, RoundedCornerShape(4.dp)),
                                iconSize = 18.dp
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isDragging) neo.onYellow else neo.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDragging) neo.onYellow.copy(alpha = 0.8f) else neo.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = {
                                    val idx = latestIndex
                                    if (idx > 0) {
                                        val updatedIds = TrackSorter.moveTrack(
                                            orderedTracks.map { it.id },
                                            idx,
                                            idx - 1
                                        )
                                        val byId = orderedTracks.associateBy { it.id }
                                        orderedTracks = updatedIds.mapNotNull { byId[it] }
                                        viewModel.saveCustomSongOrder(updatedIds)
                                    }
                                },
                                enabled = index > 0,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("song_order_up_${track.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowUpward,
                                    contentDescription = "Move ${track.title} Up",
                                    tint = if (index > 0) neo.textPrimary else neo.textSecondary.copy(alpha = 0.35f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    val idx = latestIndex
                                    if (idx < orderedTracks.lastIndex) {
                                        val updatedIds = TrackSorter.moveTrack(
                                            orderedTracks.map { it.id },
                                            idx,
                                            idx + 1
                                        )
                                        val byId = orderedTracks.associateBy { it.id }
                                        orderedTracks = updatedIds.mapNotNull { byId[it] }
                                        viewModel.saveCustomSongOrder(updatedIds)
                                    }
                                },
                                enabled = index < orderedTracks.lastIndex,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("song_order_down_${track.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDownward,
                                    contentDescription = "Move ${track.title} Down",
                                    tint = if (index < orderedTracks.lastIndex) neo.textPrimary else neo.textSecondary.copy(alpha = 0.35f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
