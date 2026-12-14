package com.example.ui.screens.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalIconButton
import com.example.ui.components.NeoBrutalPillBadge
import com.example.ui.components.SoniqArtworkImage
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.SoniqViewModel

@Composable
fun QueueSheet(
    viewModel: SoniqViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val neo = MaterialTheme.neoBrutal
    val queue: List<Track> by viewModel.queue.collectAsStateWithLifecycle()
    val queueIndex by viewModel.queueIndex.collectAsStateWithLifecycle()
    val nowPlaying by viewModel.nowPlayingMeta.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(neo.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("queue_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // Neo-Brutalist Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    NeoBrutalPillBadge(
                        text = "PLAY QUEUE",
                        backgroundColor = neo.yellow,
                        textColor = neo.onYellow,
                        fontSize = 18,
                        cornerRadius = 4.dp,
                        horizontalPadding = 14.dp,
                        verticalPadding = 7.dp
                    )
                    Text(
                        text = "${queue.size} track${if (queue.size == 1) "" else "s"} queued",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = neo.textSecondary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (queue.isNotEmpty()) {
                        NeoBrutalPillBadge(
                            text = "CLEAR",
                            backgroundColor = neo.buttonBg,
                            textColor = neo.onButtonBg,
                            fontSize = 12,
                            cornerRadius = 4.dp,
                            horizontalPadding = 12.dp,
                            verticalPadding = 9.dp,
                            modifier = Modifier.testTag("clear_queue_btn"),
                            onClick = { viewModel.clearQueue() }
                        )
                    }
                    NeoBrutalIconButton(
                        onClick = onClose,
                        backgroundColor = neo.card,
                        size = 48.dp,
                        cornerRadius = 5.dp,
                        modifier = Modifier.testTag("close_queue_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Queue",
                            tint = neo.iconPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (queue.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    NeoBrutalCard(
                        backgroundColor = neo.card,
                        cornerRadius = 5.dp
                    ) {
                        Text(
                            text = "Your playback queue is empty",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = neo.textSecondary,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(
                        items = queue,
                        key = { index, track -> "${index}_${track.id}" },
                        contentType = { _, _ -> "queue_row" }
                    ) { index, track ->
                        val isPlayingThis = index == queueIndex

                        NeoBrutalCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("queue_item_${track.id}"),
                            backgroundColor = if (isPlayingThis) neo.yellow.copy(alpha = 0.25f) else neo.card,
                            borderColor = if (isPlayingThis) neo.buttonBg else neo.border,
                            shadowColor = neo.shadow,
                            cornerRadius = 5.dp,
                            borderWidth = if (isPlayingThis) 2.4.dp else 2.dp,
                            shadowOffsetX = 2.5.dp,
                            shadowOffsetY = 3.5.dp,
                            onClick = { viewModel.playTrackList(queue, index) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .border(1.8.dp, neo.border, RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    SoniqArtworkImage(
                                        artworkUri = track.coverUrl,
                                        contentDescription = track.title,
                                        modifier = Modifier.size(50.dp),
                                        shape = RoundedCornerShape(4.dp),
                                        targetSizePx = 144
                                    )
                                    if (isPlayingThis && nowPlaying.isPlaying) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.45f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.GraphicEq,
                                                contentDescription = "Now Playing",
                                                tint = neo.cyan,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 6.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (isPlayingThis) neo.buttonBg else neo.textPrimary
                                    )
                                    Text(
                                        text = track.artist,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = neo.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = { viewModel.toggleFavorite(track) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("queue_favorite_btn_${track.id}")
                                ) {
                                    Icon(
                                        imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (track.isFavorite) neo.buttonBg else neo.textSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { viewModel.removeFromQueue(index) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Remove from Queue",
                                        tint = neo.textSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
