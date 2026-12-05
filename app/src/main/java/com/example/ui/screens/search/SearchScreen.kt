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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.ui.components.ManualArtworkEditorDialog
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalFilterChip
import com.example.ui.components.NeoBrutalIconButton
import com.example.ui.components.NeoBrutalPillBadge
import com.example.ui.components.SoniqArtworkImage
import com.example.ui.components.TrackItemRow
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

    val searchQuery by viewModel.searchQuery.collectAsState()
    val allTracks by viewModel.allTracks.collectAsState()
    val albums by viewModel.albums.collectAsState()
    val artists by viewModel.artists.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()

    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    // Strictly offline local categories — NO Videos tab
    val categories = listOf("All", "Songs", "Albums", "Artists", "Playlists", "Folders", "Lyrics")

    var editingArtworkTrack by remember { mutableStateOf<Track?>(null) }
    var addToPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    val q = searchQuery.trim().lowercase()

    val matchingSongs = remember(q, selectedCategoryIndex, allTracks) {
        if (q.isEmpty()) emptyList()
        else when (selectedCategoryIndex) {
            0 -> allTracks.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q) ||
                    it.lyrics.lowercase().contains(q)
            }
            1 -> allTracks.filter { it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) }
            6 -> allTracks.filter { it.lyrics.lowercase().contains(q) }
            else -> emptyList()
        }
    }

    val matchingAlbums = remember(q, selectedCategoryIndex, albums) {
        if (q.isEmpty() || (selectedCategoryIndex != 0 && selectedCategoryIndex != 2)) emptyList()
        else albums.filter { it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) }
    }

    val matchingArtists = remember(q, selectedCategoryIndex, artists) {
        if (q.isEmpty() || (selectedCategoryIndex != 0 && selectedCategoryIndex != 3)) emptyList()
        else artists.filter { it.name.lowercase().contains(q) }
    }

    val matchingPlaylists = remember(q, selectedCategoryIndex, playlists) {
        if (q.isEmpty() || (selectedCategoryIndex != 0 && selectedCategoryIndex != 4)) emptyList()
        else playlists.filter { it.name.lowercase().contains(q) || it.description.lowercase().contains(q) }
    }

    val matchingFolders = remember(q, selectedCategoryIndex, folders) {
        if (q.isEmpty() || (selectedCategoryIndex != 0 && selectedCategoryIndex != 5)) emptyList()
        else folders.filter { it.name.lowercase().contains(q) || it.path.lowercase().contains(q) }
    }

    val hasAnyResults = matchingSongs.isNotEmpty() ||
        matchingAlbums.isNotEmpty() ||
        matchingArtists.isNotEmpty() ||
        matchingPlaylists.isNotEmpty() ||
        matchingFolders.isNotEmpty()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("search_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── Yellow "Search" Pill Badge matching Reference #5 ───────────────────
        item {
            NeoBrutalPillBadge(
                text = "Search",
                backgroundColor = neo.yellow,
                textColor = neo.onYellow,
                fontSize = 20,
                horizontalPadding = 20.dp,
                verticalPadding = 10.dp,
                modifier = Modifier.testTag("search_title_badge")
            )
        }

        // ── Search Bar + Right Yellow Search Square Button (Reference #5) ──────
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .neoBrutalSurface(
                            backgroundColor = neo.card,
                            borderColor = neo.border,
                            shadowColor = neo.shadow,
                            cornerRadius = 16.dp,
                            borderWidth = 2.dp,
                            shadowOffsetX = 3.dp,
                            shadowOffsetY = 4.dp
                        )
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search local music...",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = neo.textSecondary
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
                                cursorBrush = SolidColor(neo.pink),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("search_input_field")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.updateSearchQuery("") },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear Search",
                                    tint = neo.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                NeoBrutalIconButton(
                    onClick = { keyboard?.hide() },
                    backgroundColor = neo.yellow,
                    size = 52.dp,
                    cornerRadius = 16.dp,
                    modifier = Modifier.testTag("search_submit_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = neo.onYellow,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // ── Category Filter Chips (All in Pink, others White) ──────────────────
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(categories.size) { index ->
                    val label = categories[index]
                    val isSelected = selectedCategoryIndex == index
                    NeoBrutalFilterChip(
                        label = label,
                        isSelected = isSelected,
                        selectedBackgroundColor = neo.pink,
                        selectedTextColor = neo.onPink,
                        onClick = { selectedCategoryIndex = index },
                        modifier = Modifier.testTag("search_chip_${label.lowercase()}")
                    )
                }
            }
        }

        // ── Search Content States ──────────────────────────────────────────────
        if (q.isEmpty()) {
            item {
                NeoBrutalCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    cornerRadius = 20.dp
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
        } else if (!hasAnyResults) {
            item {
                NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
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
                        fontSize = 15,
                        cornerRadius = 12.dp,
                        horizontalPadding = 16.dp,
                        verticalPadding = 8.dp
                    )
                }
                items(matchingSongs, key = { "song_${it.id}" }) { track ->
                    val isCurrent = playbackState.currentTrack?.id == track.id
                    TrackItemRow(
                        track = track,
                        isCurrentTrack = isCurrent,
                        isPlaying = isCurrent && playbackState.isPlaying,
                        onClick = {
                            val idx = matchingSongs.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                            viewModel.playTrackList(matchingSongs, idx)
                        },
                        onToggleFavorite = { viewModel.toggleFavorite(track) },
                        onAddToQueue = { viewModel.addToQueue(track) },
                        onPlayNext = { viewModel.playNext(track) },
                        onAddToPlaylist = { addToPlaylistTrack = track },
                        onDownload = { viewModel.downloadTrack(track) },
                        onRemoveDownload = { viewModel.removeDownload(track.id) },
                        onEditArtwork = { editingArtworkTrack = it },
                        onMarkAsRingtone = {
                            viewModel.markTrackClassification(it, UserOverrideDecision.MARK_RINGTONE)
                        },
                        onExcludeFromLibrary = {
                            viewModel.markTrackClassification(it, UserOverrideDecision.EXCLUDE_MANUAL)
                        }
                    )
                }
            }

            // Matching Albums Section
            if (matchingAlbums.isNotEmpty()) {
                item {
                    NeoBrutalPillBadge(
                        text = "Albums",
                        backgroundColor = neo.yellow,
                        textColor = neo.onYellow,
                        fontSize = 15,
                        cornerRadius = 12.dp,
                        horizontalPadding = 16.dp,
                        verticalPadding = 8.dp
                    )
                }
                items(matchingAlbums, key = { "album_${it.title}_${it.artist}" }) { album ->
                    NeoBrutalCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        onClick = {
                            val tracks = allTracks.filter { it.album == album.title }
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
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.8.dp, neo.border, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                SoniqArtworkImage(
                                    model = album.coverUrl,
                                    contentDescription = album.title,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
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
                            Icon(Icons.Default.Album, contentDescription = null, tint = neo.pink)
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
                        fontSize = 15,
                        cornerRadius = 12.dp,
                        horizontalPadding = 16.dp,
                        verticalPadding = 8.dp
                    )
                }
                items(matchingArtists, key = { "artist_${it.name}" }) { artist ->
                    NeoBrutalCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        onClick = {
                            val tracks = allTracks.filter { it.artist == artist.name }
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
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(neo.cyan)
                                    .border(1.8.dp, neo.border, RoundedCornerShape(12.dp)),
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
                        fontSize = 15,
                        cornerRadius = 12.dp,
                        horizontalPadding = 16.dp,
                        verticalPadding = 8.dp
                    )
                }
                items(matchingPlaylists, key = { "pl_${it.id}" }) { pl ->
                    NeoBrutalCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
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
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(neo.yellow)
                                    .border(1.8.dp, neo.border, RoundedCornerShape(12.dp)),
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
                                    text = "${viewModel.repository.parseTrackIds(pl.trackIdsJson).size} tracks",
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
                        fontSize = 15,
                        cornerRadius = 12.dp,
                        horizontalPadding = 16.dp,
                        verticalPadding = 8.dp
                    )
                }
                items(matchingFolders, key = { "folder_${it.path}" }) { folder ->
                    NeoBrutalCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        onClick = {
                            val tracks = allTracks.filter { it.folderPath == folder.path }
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
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(neo.yellow)
                                    .border(1.8.dp, neo.border, RoundedCornerShape(12.dp)),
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
