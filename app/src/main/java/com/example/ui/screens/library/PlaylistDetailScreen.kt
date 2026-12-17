package com.example.ui.screens.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.FastTrackItemRow
import com.example.ui.components.ManualArtworkEditorDialog
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalIconButton
import com.example.ui.components.NeoBrutalPillBadge
import com.example.ui.components.SoniqArtworkImage
import com.example.ui.components.SoniqTrackThumbnail
import com.example.ui.components.TrackRowActions
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.SoniqViewModel

@Composable
fun PlaylistDetailScreen(
    playlist: Playlist,
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val neo = MaterialTheme.neoBrutal
    val allPlaylists by viewModel.playlists.collectAsStateWithLifecycle()
    val livePlaylist = remember(allPlaylists, playlist) {
        allPlaylists.firstOrNull { it.id == playlist.id } ?: playlist
    }
    val trackById by viewModel.trackByIdMap.collectAsStateWithLifecycle()
    val playlistTracks: List<Track> = remember(trackById, livePlaylist.trackIdsJson) {
        val trackIds = viewModel.repository.parseTrackIds(livePlaylist.trackIdsJson)
        if (trackIds.isEmpty() || trackById.isEmpty()) emptyList()
        else trackIds.mapNotNull { trackById[it] }
    }

    var showExportDialog by remember { mutableStateOf(false) }
    var exportJsonContent by remember { mutableStateOf("") }
    var exportCopied by remember { mutableStateOf(false) }
    var editingArtworkTrack by remember { mutableStateOf<Track?>(null) }
    var addToPlaylistTrack by remember { mutableStateOf<Track?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renamePlaylistInput by remember { mutableStateOf(livePlaylist.name) }
    var showAddSongsDialog by remember { mutableStateOf(false) }
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 18.dp)
            .testTag("playlist_detail_screen")
    ) {
        // Top Neo-Brutalist Navigation & Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeoBrutalIconButton(
                onClick = onBack,
                modifier = Modifier.testTag("playlist_detail_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = neo.textPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!livePlaylist.isSmart) {
                    NeoBrutalIconButton(
                        onClick = {
                            renamePlaylistInput = livePlaylist.name
                            showRenameDialog = true
                        },
                        backgroundColor = neo.yellow,
                        size = 48.dp,
                        modifier = Modifier.testTag("rename_playlist_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Rename Playlist",
                            tint = neo.onYellow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                NeoBrutalIconButton(
                    onClick = {
                        exportJsonContent = viewModel.exportPlaylistJson(livePlaylist)
                        exportCopied = false
                        showExportDialog = true
                    },
                    backgroundColor = neo.card,
                    size = 48.dp,
                    modifier = Modifier.testTag("export_playlist_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Export JSON",
                        tint = neo.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (!livePlaylist.isSmart) {
                    NeoBrutalIconButton(
                        onClick = {
                            viewModel.deletePlaylist(livePlaylist.id)
                            onBack()
                        },
                        backgroundColor = neo.pink,
                        size = 48.dp,
                        modifier = Modifier.testTag("delete_playlist_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Playlist",
                            tint = neo.onPink,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Playlist Header Card
        NeoBrutalCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 5.dp
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val cover = livePlaylist.coverUrl.ifBlank {
                    playlistTracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl ?: ""
                }
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .border(2.dp, neo.border, RoundedCornerShape(4.dp))
                ) {
                    SoniqArtworkImage(
                        model = cover,
                        contentDescription = livePlaylist.name,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxSize(),
                        iconSize = 34.dp
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = livePlaylist.name,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp
                        ),
                        color = neo.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = livePlaylist.description.ifBlank { "Offline SONIQ Playlist" },
                        style = MaterialTheme.typography.bodySmall,
                        color = neo.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    NeoBrutalPillBadge(
                        text = "${playlistTracks.size} TRACKS",
                        backgroundColor = neo.yellow,
                        textColor = neo.onYellow,
                        fontSize = 11,
                        cornerRadius = 4.dp,
                        horizontalPadding = 10.dp,
                        verticalPadding = 4.dp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Play, Shuffle & Add Songs Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeoBrutalCard(
                modifier = Modifier
                    .weight(1f)
                    .testTag("playlist_play_all_btn"),
                backgroundColor = neo.buttonBg,
                cornerRadius = 5.dp,
                onClick = {
                    if (playlistTracks.isNotEmpty()) {
                        viewModel.playTrackList(playlistTracks, 0)
                    }
                }
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = neo.onButtonBg, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PLAY", fontWeight = FontWeight.ExtraBold, color = neo.onButtonBg, fontSize = 14.sp)
                }
            }

            NeoBrutalCard(
                modifier = Modifier
                    .weight(1f)
                    .testTag("playlist_shuffle_btn"),
                backgroundColor = neo.yellow,
                cornerRadius = 5.dp,
                onClick = {
                    if (playlistTracks.isNotEmpty()) {
                        if (!viewModel.playbackState.value.isShuffle) viewModel.toggleShuffle()
                        val randomIndex = playlistTracks.indices.random()
                        viewModel.playTrackList(playlistTracks, randomIndex)
                    }
                }
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Shuffle, contentDescription = null, tint = neo.onYellow, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("SHUFFLE", fontWeight = FontWeight.ExtraBold, color = neo.onYellow, fontSize = 14.sp)
                }
            }

            if (!livePlaylist.isSmart) {
                NeoBrutalCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("playlist_add_songs_btn"),
                    backgroundColor = neo.card,
                    cornerRadius = 5.dp,
                    onClick = { showAddSongsDialog = true }
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = neo.iconPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ADD", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary, fontSize = 14.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (playlistTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 5.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No songs in this playlist yet",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap Add above or use any track's ⋮ menu to add songs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = neo.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            val playlistRowActions = remember(viewModel, livePlaylist.id, livePlaylist.isSmart, playlistTracks) {
                TrackRowActions(
                    onPlayTrack = { _, idx -> viewModel.playTrackList(playlistTracks, idx) },
                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                    onAddToQueue = { viewModel.addToQueue(it) },
                    onPlayNext = { viewModel.playNextInQueue(it) },
                    onAddToPlaylist = { addToPlaylistTrack = it },
                    onDownload = { viewModel.downloadTrack(it) },
                    onRemoveDownload = { viewModel.removeDownload(it.id) },
                    onEditArtwork = { editingArtworkTrack = it },
                    onMoveUp = if (!livePlaylist.isSmart) {
                        { idx -> if (idx > 0) viewModel.reorderPlaylistTracks(livePlaylist.id, idx, idx - 1) }
                    } else null,
                    onMoveDown = if (!livePlaylist.isSmart) {
                        { idx -> if (idx < playlistTracks.lastIndex) viewModel.reorderPlaylistTracks(livePlaylist.id, idx, idx + 1) }
                    } else null,
                    onHideTrack = if (!livePlaylist.isSmart) {
                        { t -> viewModel.removeTrackFromPlaylist(livePlaylist.id, t.id) }
                    } else null,
                    hideTrackLabel = "Remove from Playlist"
                )
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 170.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(
                    items = playlistTracks,
                    key = { index, t -> "${t.id}_$index" },
                    contentType = { _, _ -> "track_row" }
                ) { index, track ->
                    val nowPlaying by viewModel.nowPlayingMeta.collectAsStateWithLifecycle()
                    val isCurrent = nowPlaying.currentTrack?.id == track.id
                    FastTrackItemRow(
                        track = track,
                        index = index,
                        isCurrentTrack = isCurrent,
                        isPlaying = isCurrent && nowPlaying.isPlaying,
                        actions = playlistRowActions
                    )
                }
            }
        }
    }

    addToPlaylistTrack?.let { track ->
        val playlists by viewModel.playlists.collectAsStateWithLifecycle()
        AddToPlaylistDialog(
            track = track,
            playlists = playlists,
            onAddTrack = { playlistId -> viewModel.addTrackToPlaylist(playlistId, track.id) },
            onCreateAndAdd = { name -> viewModel.createPlaylistAndAddTrack(name, track.id) },
            onDismiss = { addToPlaylistTrack = null }
        )
    }

    editingArtworkTrack?.let { track ->
        ManualArtworkEditorDialog(
            track = track,
            onDismiss = { editingArtworkTrack = null },
            onSaveTrackArtwork = { uri ->
                viewModel.updateTrackArtwork(track.id, uri)
                editingArtworkTrack = null
            },
            onSaveAlbumArtwork = { uri ->
                viewModel.updateAlbumArtwork(track.album, track.artist, uri)
                editingArtworkTrack = null
            },
            onResetArtwork = {
                viewModel.removeCustomArtwork(track.id, track.album, track.artist)
                editingArtworkTrack = null
            }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = neo.card,
            titleContentColor = neo.textPrimary,
            textContentColor = neo.textPrimary,
            title = { Text("Exported Playlist JSON", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column {
                    Text(
                        text = "Copy and backup this offline playlist JSON:",
                        style = MaterialTheme.typography.bodySmall,
                        color = neo.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 80.dp, max = 200.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(neo.background)
                            .border(1.5.dp, neo.border, RoundedCornerShape(4.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        SelectionContainer {
                            Text(
                                text = exportJsonContent,
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textPrimary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(exportJsonContent))
                        exportCopied = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = neo.yellow, contentColor = neo.onYellow),
                    modifier = Modifier.testTag("copy_export_json_btn")
                ) {
                    Text(if (exportCopied) "Copied!" else "Copy JSON", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Done", color = neo.textPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = neo.card,
            titleContentColor = neo.textPrimary,
            textContentColor = neo.textPrimary,
            title = { Text("Rename Playlist", fontWeight = FontWeight.ExtraBold) },
            text = {
                OutlinedTextField(
                    value = renamePlaylistInput,
                    onValueChange = { renamePlaylistInput = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = neo.textPrimary,
                        unfocusedTextColor = neo.textPrimary,
                        focusedBorderColor = neo.border,
                        unfocusedBorderColor = neo.border
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = renamePlaylistInput.trim()
                        if (trimmed.isNotEmpty()) {
                            viewModel.renamePlaylist(livePlaylist.id, trimmed)
                        }
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = neo.yellow, contentColor = neo.onYellow)
                ) {
                    Text("Update", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = neo.textSecondary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showAddSongsDialog) {
        val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
        val nonPlaylistTracks = remember(allTracks, playlistTracks) {
            val existingIds = playlistTracks.map { it.id }.toSet()
            allTracks.filter { it.id !in existingIds }
        }

        AlertDialog(
            onDismissRequest = { showAddSongsDialog = false },
            containerColor = neo.card,
            titleContentColor = neo.textPrimary,
            textContentColor = neo.textPrimary,
            title = { Text("Add Songs to Playlist", fontWeight = FontWeight.ExtraBold) },
            text = {
                if (nonPlaylistTracks.isEmpty()) {
                    Text(
                        "All local tracks are already in this playlist.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = neo.textSecondary
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .height(300.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = nonPlaylistTracks,
                            key = { _, t -> t.id },
                            contentType = { _, _ -> "add_song_row" }
                        ) { _, track ->
                            NeoBrutalCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 12.dp,
                                shadowOffsetX = 2.dp,
                                shadowOffsetY = 3.dp,
                                onClick = { viewModel.addTrackToPlaylist(livePlaylist.id, track.id) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SoniqTrackThumbnail(
                                        coverUrl = track.coverUrl,
                                        contentDescription = track.title,
                                        sizeDp = 40.dp,
                                        borderColor = neo.border,
                                        borderWidth = 1.5.dp,
                                        targetSizePx = 112
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = neo.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = neo.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add",
                                        tint = neo.pink,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAddSongsDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = neo.yellow, contentColor = neo.onYellow)
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
