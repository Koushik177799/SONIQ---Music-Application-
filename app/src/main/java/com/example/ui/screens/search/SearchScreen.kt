package com.example.ui.screens.search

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Track
import com.example.data.model.UserOverrideDecision
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.FastTrackItemRow
import com.example.ui.components.ManualArtworkEditorDialog
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalFilterChip
import com.example.ui.components.NeoBrutalIconButton
import com.example.ui.components.NeoBrutalPillBadge
import com.example.ui.components.SoniqTrackThumbnail
import com.example.ui.components.TrackRowActions
import com.example.ui.components.neoBrutalSurface
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.SoniqViewModel

@Composable
fun SearchScreen(
    viewModel: SoniqViewModel,
    modifier: Modifier = Modifier
) {
    val neo = MaterialTheme.neoBrutal
    val keyboard = LocalSoftwareKeyboardController.current

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryIndex by viewModel.searchCategoryIndex.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()

    // Strictly offline local categories — NO Videos tab
    val categories = remember { listOf("All", "Songs", "Albums", "Artists", "Playlists", "Folders", "Lyrics") }

    var editingArtworkTrack by remember { mutableStateOf<Track?>(null) }
    var addToPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    val q = searchQuery.trim()
    val matchingSongs = searchResults.songs
    val matchingAlbums = searchResults.albums
    val matchingArtists = searchResults.artists
    val matchingPlaylists = searchResults.playlists
    val matchingFolders = searchResults.folders
    val hasAnyResults = searchResults.hasAnyResults

    val searchRowActions = remember(viewModel, matchingSongs) {
        TrackRowActions(
            onPlayTrack = { _, idx -> viewModel.playTrackList(matchingSongs, idx) },
            onToggleFavorite = { viewModel.toggleFavorite(it) },
            onAddToQueue = { viewModel.addToQueue(it) },
            onPlayNext = { viewModel.playNext(it) },
            onAddToPlaylist = { addToPlaylistTrack = it },
            onDownload = { viewModel.downloadTrack(it) },
            onRemoveDownload = { viewModel.removeDownload(it.id) },
            onEditArtwork = { editingArtworkTrack = it },
            onMarkAsRingtone = { viewModel.markTrackClassification(it, UserOverrideDecision.MARK_RINGTONE) },
            onExcludeFromLibrary = { viewModel.markTrackClassification(it, UserOverrideDecision.EXCLUDE_MANUAL) }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("search_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ── KOMI Red "SEARCH" Header Badge ─────────────────────────────────────
        item {
            NeoBrutalPillBadge(
                text = "SEARCH",
                backgroundColor = neo.buttonBg,
                textColor = neo.onButtonBg,
                fontSize = 19,
                cornerRadius = 4.dp,
                horizontalPadding = 16.dp,
                verticalPadding = 8.dp,
                modifier = Modifier.testTag("search_title_badge")
            )
        }

        // ── Sharp Rectangular Search Bar + Right Red Search Button ─────────────
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .neoBrutalSurface(
                            backgroundColor = neo.card,
                            borderColor = neo.border,
                            shadowColor = neo.shadow,
                            cornerRadius = 5.dp,
                            borderWidth = 2.dp,
                            shadowOffsetX = 2.5.dp,
                            shadowOffsetY = 3.5.dp
                        )
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search local music, artists, albums, lyrics...",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = neo.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.updateSearchQuery(it) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = neo.textPrimary
                                ),
                                cursorBrush = SolidColor(neo.buttonBg),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("search_input_field")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.updateSearchQuery("") },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear Search",
                                    tint = neo.iconPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                NeoBrutalIconButton(
                    onClick = { keyboard?.hide() },
                    backgroundColor = neo.buttonBg,
                    size = 50.dp,
                    cornerRadius = 5.dp,
                    modifier = Modifier.testTag("search_submit_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = neo.onButtonBg,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // ── Category Filter Chips ──────────────────────────────────────────────
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(categories.size, key = { it }) { index ->
                    val label = categories[index]
                    val isSelected = selectedCategoryIndex == index
                    NeoBrutalFilterChip(
                        label = label,
                        isSelected = isSelected,
                        selectedBackgroundColor = neo.buttonBg,
                        selectedTextColor = neo.onButtonBg,
                        onClick = { viewModel.updateSearchCategory(index) },
                        modifier = Modifier.testTag("search_chip_${label.lowercase()}")
                    )
                }
            }
        }

        // ── Search Content States ──────────────────────────────────────────────
        if (q.isEmpty()) {
            item(key = "search_empty_summary") {
                EmptySearchSummaryCard(viewModel = viewModel)
            }
        } else if (!hasAnyResults) {
            item {
                NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 5.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No matching local audio found",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Try a different song title, artist, album, folder, or lyric keyword.",
                            style = MaterialTheme.typography.bodySmall,
                            color = neo.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // Matching Songs Section
            if (matchingSongs.isNotEmpty()) {
                item {
                    NeoBrutalPillBadge(
                        text = if (selectedCategoryIndex == 6) "Lyrics Matches" else "Songs",
                        backgroundColor = neo.yellow,
                        textColor = neo.onYellow,
                        fontSize = 14,
                        cornerRadius = 4.dp,
                        horizontalPadding = 14.dp,
                        verticalPadding = 7.dp
                    )
                }
                itemsIndexed(
                    items = matchingSongs,
                    key = { _, track -> "song_${track.id}" },
                    contentType = { _, _ -> "track_row" }
                ) { idx, track ->
                    val nowPlaying by viewModel.nowPlayingMeta.collectAsStateWithLifecycle()
                    val isCurrent = nowPlaying.currentTrack?.id == track.id
                    FastTrackItemRow(
                        track = track,
                        index = idx,
                        isCurrentTrack = isCurrent,
                        isPlaying = isCurrent && nowPlaying.isPlaying,
                        actions = searchRowActions
                    )
                }
            }

            // Matching Albums Section
            if (matchingAlbums.isNotEmpty()) {
                item(key = "hdr_albums", contentType = "section_header") {
                    NeoBrutalPillBadge(
                        text = "Albums",
                        backgroundColor = neo.yellow,
                        textColor = neo.onYellow,
                        fontSize = 14,
                        cornerRadius = 4.dp,
                        horizontalPadding = 14.dp,
                        verticalPadding = 7.dp
                    )
                }
                items(
                    items = matchingAlbums,
                    key = { "album_${it.title}_${it.artist}" },
                    contentType = { "album_row" }
                ) { album ->
                    NeoBrutalCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 5.dp,
                        onClick = {
                            val cleanAlbum = album.title.ifBlank { "Local Audio" }
                            val isGeneric = com.example.data.audio.AlbumArtworkManager.isGenericAlbum(cleanAlbum)
                            val tracks = viewModel.allTracks.value.filter { track ->
                                val trackAlbum = track.album.ifBlank { "Local Audio" }
                                if (isGeneric) {
                                    trackAlbum == cleanAlbum
                                } else {
                                    val resolvedArtist = track.albumArtist.ifBlank { track.artist.ifBlank { "Unknown Artist" } }
                                    trackAlbum == cleanAlbum && resolvedArtist.equals(album.artist, ignoreCase = true)
                                }
                            }
                            if (tracks.isNotEmpty()) viewModel.playTrackList(tracks)
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SoniqTrackThumbnail(
                                coverUrl = album.coverUrl,
                                contentDescription = album.title,
                                sizeDp = 50.dp,
                                borderColor = neo.border,
                                borderWidth = 1.8.dp,
                                targetSizePx = 128
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = album.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = neo.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${album.artist} • ${album.trackCount} tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neo.textSecondary,
                                    maxLines = 1
                                )
                            }
                            Icon(Icons.Default.Album, contentDescription = null, tint = neo.buttonBg)
                        }
                    }
                }
            }

            // Matching Artists Section
            if (matchingArtists.isNotEmpty()) {
                item {
                    NeoBrutalPillBadge(
                        text = "Artists",
                        backgroundColor = neo.yellow,
                        textColor = neo.onYellow,
                        fontSize = 14,
                        cornerRadius = 4.dp,
                        horizontalPadding = 14.dp,
                        verticalPadding = 7.dp
                    )
                }
                items(matchingArtists, key = { "artist_${it.name}" }) { artist ->
                    NeoBrutalCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 5.dp,
                        onClick = {
                            val tracks = viewModel.allTracks.value.filter { it.artist == artist.name }
                            if (tracks.isNotEmpty()) viewModel.playTrackList(tracks)
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(neo.cyan)
                                    .border(1.8.dp, neo.border, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = neo.onCyan)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = neo.textPrimary
                                )
                                Text(
                                    text = "${artist.trackCount} songs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neo.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Matching Playlists Section
            if (matchingPlaylists.isNotEmpty()) {
                item {
                    NeoBrutalPillBadge(
                        text = "Playlists",
                        backgroundColor = neo.yellow,
                        textColor = neo.onYellow,
                        fontSize = 14,
                        cornerRadius = 4.dp,
                        horizontalPadding = 14.dp,
                        verticalPadding = 7.dp
                    )
                }
                items(
                    items = matchingPlaylists,
                    key = { "pl_${it.id}" },
                    contentType = { "playlist_row" }
                ) { pl ->
                    val plCount = remember(pl.trackIdsJson) {
                        viewModel.repository.parseTrackIds(pl.trackIdsJson).size
                    }
                    NeoBrutalCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 5.dp,
                        onClick = { viewModel.selectPlaylist(pl) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(neo.yellow)
                                    .border(1.8.dp, neo.border, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = neo.onYellow)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pl.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = neo.textPrimary
                                )
                                Text(
                                    text = "$plCount tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neo.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Matching Folders Section
            if (matchingFolders.isNotEmpty()) {
                item {
                    NeoBrutalPillBadge(
                        text = "Folders",
                        backgroundColor = neo.yellow,
                        textColor = neo.onYellow,
                        fontSize = 14,
                        cornerRadius = 4.dp,
                        horizontalPadding = 14.dp,
                        verticalPadding = 7.dp
                    )
                }
                items(matchingFolders, key = { "folder_${it.path}" }) { folder ->
                    NeoBrutalCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 5.dp,
                        onClick = {
                            val tracks = viewModel.allTracks.value.filter { it.folderPath == folder.path }
                            if (tracks.isNotEmpty()) viewModel.playTrackList(tracks)
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(neo.yellow)
                                    .border(1.8.dp, neo.border, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Folder, contentDescription = null, tint = neo.onYellow)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = neo.textPrimary
                                )
                                Text(
                                    text = "${folder.trackCount} songs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neo.textSecondary
                                )
                            }
                        }
                    }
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
}

@Composable
private fun EmptySearchSummaryCard(viewModel: SoniqViewModel) {
    val neo = MaterialTheme.neoBrutal
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()

    NeoBrutalCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        cornerRadius = 5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(neo.yellow)
                    .border(2.dp, neo.border, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = neo.onYellow,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Search Your Offline Library",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = neo.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Instantly filter ${allTracks.size} songs, ${albums.size} albums, ${artists.size} artists, ${playlists.size} playlists, folders & lyrics.",
                style = MaterialTheme.typography.bodySmall,
                color = neo.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
