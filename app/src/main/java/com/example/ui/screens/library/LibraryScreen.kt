package com.example.ui.screens.library

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.model.BitrateFilterTier
import com.example.data.model.LocalAlbum
import com.example.data.model.LocalArtist
import com.example.data.model.LocalFolder
import com.example.data.model.LocalGenre
import com.example.data.model.Playlist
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
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.NowPlayingMeta
import com.example.ui.viewmodel.SoniqSubScreen
import com.example.ui.viewmodel.SoniqViewModel

enum class SortOption(val displayName: String) {
    TITLE("Title (A-Z)"),
    ARTIST("Artist (A-Z)"),
    DURATION("Duration"),
    DATE_ADDED("Recently Added")
}

private enum class LibraryBrowseSection(val label: String) {
    PLAYLISTS("Playlists"),
    ALL_SONGS("All Songs"),
    RECENTLY_PLAYED("Recent"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
    GENRES("Genres"),
    FAVOURITES("Favourites"),
    DOWNLOADED("Downloaded")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    viewModel: SoniqViewModel,
    modifier: Modifier = Modifier
) {
    val neo = MaterialTheme.neoBrutal
    val nowPlaying by viewModel.nowPlayingMeta.collectAsStateWithLifecycle()

    var activeSection by remember { mutableStateOf(LibraryBrowseSection.PLAYLISTS) }
    var drilledAlbum by remember { mutableStateOf<LocalAlbum?>(null) }
    var drilledArtist by remember { mutableStateOf<LocalArtist?>(null) }
    var drilledFolder by remember { mutableStateOf<LocalFolder?>(null) }

    var showQualityFilterBar by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf(SortOption.TITLE) }
    var sortAscending by remember { mutableStateOf(true) }
    var showSortMenu by remember { mutableStateOf(false) }

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var playlistTitleInput by remember { mutableStateOf("") }
    var playlistDescInput by remember { mutableStateOf("") }
    var editingArtworkTrack by remember { mutableStateOf<Track?>(null) }
    var addToPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    val hasDrillDown = drilledAlbum != null || drilledArtist != null || drilledFolder != null
    BackHandler(enabled = hasDrillDown || activeSection != LibraryBrowseSection.PLAYLISTS) {
        when {
            drilledAlbum != null -> drilledAlbum = null
            drilledArtist != null -> drilledArtist = null
            drilledFolder != null -> drilledFolder = null
            else -> activeSection = LibraryBrowseSection.PLAYLISTS
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.scanCustomFolder(uri)
        }
    }

    val headerLabel = when {
        drilledAlbum != null -> drilledAlbum?.title ?: "Album"
        drilledArtist != null -> drilledArtist?.name ?: "Artist"
        drilledFolder != null -> drilledFolder?.name ?: "Folder"
        else -> activeSection.label
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("library_screen")
    ) {
        // ── Compact KOMI Retro-Industrial Top Bar ─────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activeSection == LibraryBrowseSection.PLAYLISTS && !hasDrillDown) {
                NeoBrutalPillBadge(
                    text = "PLAYLISTS",
                    backgroundColor = neo.buttonBg,
                    textColor = neo.onButtonBg,
                    fontSize = 18,
                    cornerRadius = 4.dp,
                    horizontalPadding = 16.dp,
                    verticalPadding = 8.dp,
                    modifier = Modifier.testTag("library_title_badge")
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    NeoBrutalIconButton(
                        onClick = {
                            when {
                                drilledAlbum != null -> drilledAlbum = null
                                drilledArtist != null -> drilledArtist = null
                                drilledFolder != null -> drilledFolder = null
                                else -> activeSection = LibraryBrowseSection.PLAYLISTS
                            }
                        },
                        size = 44.dp,
                        cornerRadius = 5.dp,
                        modifier = Modifier.testTag("library_back_playlists_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = neo.iconPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    NeoBrutalPillBadge(
                        text = headerLabel.uppercase(),
                        backgroundColor = if (activeSection == LibraryBrowseSection.DOWNLOADED) neo.cyan else neo.yellow,
                        textColor = if (activeSection == LibraryBrowseSection.DOWNLOADED) neo.onCyan else neo.onYellow,
                        fontSize = 15,
                        cornerRadius = 4.dp,
                        horizontalPadding = 14.dp,
                        verticalPadding = 8.dp
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activeSection == LibraryBrowseSection.ALL_SONGS) {
                    NeoBrutalIconButton(
                        onClick = { sortAscending = !sortAscending },
                        backgroundColor = neo.card,
                        size = 48.dp,
                        cornerRadius = 5.dp,
                        modifier = Modifier.testTag("library_sort_direction_btn")
                    ) {
                        Icon(
                            imageVector = if (sortAscending) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                            contentDescription = if (sortAscending) "Ascending Order" else "Descending Order",
                            tint = neo.iconPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box {
                        NeoBrutalIconButton(
                            onClick = { showSortMenu = true },
                            backgroundColor = neo.card,
                            size = 48.dp,
                            cornerRadius = 5.dp,
                            modifier = Modifier.testTag("sort_menu_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sort,
                                contentDescription = "Sort Songs",
                                tint = neo.iconPrimary
                            )
                        }
                        if (showSortMenu) {
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                modifier = Modifier.background(neo.card)
                            ) {
                                SortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.displayName, fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                                        onClick = {
                                            sortOption = option
                                            sortAscending = when (option) {
                                                SortOption.DURATION, SortOption.DATE_ADDED -> false
                                                else -> true
                                            }
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Yellow '+' Create Playlist Button
                NeoBrutalIconButton(
                    onClick = { showCreatePlaylistDialog = true },
                    backgroundColor = neo.yellow,
                    size = 48.dp,
                    cornerRadius = 5.dp,
                    modifier = Modifier.testTag("create_playlist_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Create Playlist",
                        tint = neo.onYellow,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Cyan Download / Offline Tracks Button
                NeoBrutalIconButton(
                    onClick = {
                        drilledAlbum = null
                        drilledArtist = null
                        drilledFolder = null
                        activeSection = if (activeSection == LibraryBrowseSection.DOWNLOADED) {
                            LibraryBrowseSection.ALL_SONGS
                        } else {
                            LibraryBrowseSection.DOWNLOADED
                        }
                    },
                    backgroundColor = neo.cyan,
                    size = 48.dp,
                    cornerRadius = 5.dp,
                    modifier = Modifier.testTag("library_downloads_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Downloaded Music",
                        tint = neo.onCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // ── Main Content (each branch subscribes ONLY to the flows it displays) ──
        when {
            drilledAlbum != null -> {
                val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
                val album = drilledAlbum!!
                val albumTracks = remember(allTracks, album.title) {
                    allTracks.filter { it.album == album.title }
                }
                DrillDownTrackList(
                    title = album.title,
                    subtitle = "${album.artist} • ${albumTracks.size} tracks",
                    coverUrl = album.coverUrl,
                    tracks = albumTracks,
                    viewModel = viewModel,
                    nowPlaying = nowPlaying,
                    onEditArtwork = { editingArtworkTrack = it },
                    onAddToPlaylist = { addToPlaylistTrack = it }
                )
            }

            drilledArtist != null -> {
                val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
                val artist = drilledArtist!!
                val artistTracks = remember(allTracks, artist.name) {
                    allTracks.filter { it.artist == artist.name }
                }
                DrillDownTrackList(
                    title = artist.name,
                    subtitle = "${artistTracks.size} songs",
                    coverUrl = artist.coverUrl,
                    tracks = artistTracks,
                    viewModel = viewModel,
                    nowPlaying = nowPlaying,
                    onEditArtwork = { editingArtworkTrack = it },
                    onAddToPlaylist = { addToPlaylistTrack = it }
                )
            }

            drilledFolder != null -> {
                val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
                val folder = drilledFolder!!
                val folderTracks = remember(allTracks, folder.path) {
                    allTracks.filter { it.folderPath == folder.path }
                }
                DrillDownTrackList(
                    title = folder.name,
                    subtitle = "${folderTracks.size} songs • ${folder.path}",
                    coverUrl = folderTracks.firstOrNull()?.coverUrl ?: "",
                    tracks = folderTracks,
                    viewModel = viewModel,
                    nowPlaying = nowPlaying,
                    onEditArtwork = { editingArtworkTrack = it },
                    onAddToPlaylist = { addToPlaylistTrack = it }
                )
            }

            activeSection == LibraryBrowseSection.PLAYLISTS -> {
                val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
                val latestScanReport by viewModel.latestScanReport.collectAsStateWithLifecycle()
                val excludedFiles by viewModel.excludedAudioFiles.collectAsStateWithLifecycle()
                val favorites by viewModel.favoriteTracks.collectAsStateWithLifecycle()
                val recentlyPlayedTracks by viewModel.recentlyPlayedTracks.collectAsStateWithLifecycle()
                val downloadedTracks by viewModel.downloadedTracks.collectAsStateWithLifecycle()
                val albums by viewModel.albums.collectAsStateWithLifecycle()
                val artists by viewModel.artists.collectAsStateWithLifecycle()
                val folders by viewModel.folders.collectAsStateWithLifecycle()
                val genres by viewModel.genres.collectAsStateWithLifecycle()
                val playlists by viewModel.playlists.collectAsStateWithLifecycle()
                val duplicatesBadgeCount = latestScanReport?.duplicatesDetected ?: 0
                val userPlaylists = remember(playlists) { playlists.filter { !it.isSmart } }
                val displayPlaylists = remember(playlists, userPlaylists) {
                    if (userPlaylists.isNotEmpty()) userPlaylists else playlists
                }
                val downloadedCount = downloadedTracks.size
                val totalPlaylistCount = displayPlaylists.size + 1

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 180.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        NeoBrutalPillBadge(
                            text = "$totalPlaylistCount PLAYLISTS",
                            backgroundColor = neo.yellow,
                            textColor = neo.onYellow,
                            fontSize = 12,
                            cornerRadius = 4.dp,
                            horizontalPadding = 12.dp,
                            verticalPadding = 6.dp
                        )
                    }

                    item {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            NeoBrutalCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp),
                                cornerRadius = 5.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 10.dp, top = 24.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val trackCoverById = remember(allTracks) {
                                        allTracks.associate { it.id to it.coverUrl }
                                    }
                                    displayPlaylists.forEach { playlist ->
                                        val (trackCount, firstCover) = remember(playlist.id, playlist.coverUrl, playlist.trackIdsJson, trackCoverById) {
                                            val ids = viewModel.repository.parseTrackIds(playlist.trackIdsJson)
                                            val cover = playlist.coverUrl.ifBlank {
                                                ids.firstOrNull()?.let { trackCoverById[it] } ?: ""
                                            }
                                            ids.size to cover
                                        }
                                        NeoBrutalPlaylistRow(
                                            title = playlist.name,
                                            subtitle = "$trackCount tracks",
                                            coverUrl = firstCover,
                                            useYellowIconBox = firstCover.isBlank(),
                                            onClick = { viewModel.selectPlaylist(playlist) },
                                            modifier = Modifier.testTag("playlist_card_${playlist.id}")
                                        )
                                    }

                                    NeoBrutalPlaylistRow(
                                        title = "Downloaded",
                                        subtitle = "$downloadedCount tracks",
                                        coverUrl = "",
                                        useYellowIconBox = true,
                                        onClick = { activeSection = LibraryBrowseSection.DOWNLOADED },
                                        modifier = Modifier.testTag("playlist_card_downloaded")
                                    )
                                }
                            }

                            NeoBrutalPillBadge(
                                text = "$totalPlaylistCount PLAYLISTS",
                                backgroundColor = neo.yellow,
                                textColor = neo.onYellow,
                                fontSize = 11,
                                cornerRadius = 4.dp,
                                horizontalPadding = 10.dp,
                                verticalPadding = 4.dp,
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .offset(y = (-2).dp)
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "LIBRARY & TOOLS",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            ),
                            color = neo.sectionHeaderAccent,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NeoBrutalFilterChip(
                                label = "All Songs (${allTracks.size})",
                                isSelected = false,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { activeSection = LibraryBrowseSection.ALL_SONGS },
                                modifier = Modifier.testTag("library_tab_0")
                            )
                            NeoBrutalFilterChip(
                                label = "Recent (${recentlyPlayedTracks.size})",
                                isSelected = false,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { activeSection = LibraryBrowseSection.RECENTLY_PLAYED },
                                modifier = Modifier.testTag("library_tab_recent")
                            )
                            NeoBrutalFilterChip(
                                label = "Albums (${albums.size})",
                                isSelected = false,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { activeSection = LibraryBrowseSection.ALBUMS },
                                modifier = Modifier.testTag("library_tab_1")
                            )
                            NeoBrutalFilterChip(
                                label = "Artists (${artists.size})",
                                isSelected = false,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { activeSection = LibraryBrowseSection.ARTISTS },
                                modifier = Modifier.testTag("library_tab_2")
                            )
                            NeoBrutalFilterChip(
                                label = "Folders (${folders.size})",
                                isSelected = false,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { activeSection = LibraryBrowseSection.FOLDERS },
                                modifier = Modifier.testTag("library_tab_3")
                            )
                            NeoBrutalFilterChip(
                                label = "Genres (${genres.size})",
                                isSelected = false,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { activeSection = LibraryBrowseSection.GENRES },
                                modifier = Modifier.testTag("library_tab_4")
                            )
                            NeoBrutalFilterChip(
                                label = "Favourites (${favorites.size})",
                                isSelected = false,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { activeSection = LibraryBrowseSection.FAVOURITES },
                                modifier = Modifier.testTag("library_tab_7")
                            )
                            NeoBrutalFilterChip(
                                label = "Smart Scanner",
                                isSelected = false,
                                selectedBackgroundColor = neo.cyan,
                                selectedTextColor = neo.onCyan,
                                onClick = { viewModel.openSubScreen(SoniqSubScreen.SMART_SCANNER_SETTINGS) },
                                modifier = Modifier.testTag("library_smart_scanner_btn")
                            )
                            NeoBrutalFilterChip(
                                label = "Duplicates ($duplicatesBadgeCount)",
                                isSelected = false,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { viewModel.openSubScreen(SoniqSubScreen.DUPLICATE_SONGS) },
                                modifier = Modifier.testTag("library_duplicates_btn")
                            )
                            NeoBrutalFilterChip(
                                label = "Excluded (${excludedFiles.size})",
                                isSelected = false,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { viewModel.openSubScreen(SoniqSubScreen.EXCLUDED_FILES) },
                                modifier = Modifier.testTag("library_excluded_btn")
                            )
                            NeoBrutalFilterChip(
                                label = "Add Folder",
                                isSelected = false,
                                selectedBackgroundColor = neo.cyan,
                                selectedTextColor = neo.onCyan,
                                onClick = { folderPickerLauncher.launch(null) },
                                modifier = Modifier.testTag("library_add_folder_btn")
                            )
                            NeoBrutalFilterChip(
                                label = "Rescan",
                                isSelected = false,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.rescanLocalLibrary() },
                                modifier = Modifier.testTag("library_rescan_btn")
                            )
                        }
                    }
                }
            }

            activeSection == LibraryBrowseSection.ALL_SONGS -> {
                val filteredAllTracks by viewModel.filteredAllTracks.collectAsStateWithLifecycle()
                val qualityFilter by viewModel.libraryQualityFilter.collectAsStateWithLifecycle()
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeoBrutalFilterChip(
                            label = if (qualityFilter.isActive) "Filtered (${filteredAllTracks.size})" else "Quality Filter",
                            isSelected = showQualityFilterBar || qualityFilter.isActive,
                            selectedBackgroundColor = neo.buttonBg,
                            selectedTextColor = neo.onButtonBg,
                            onClick = { showQualityFilterBar = !showQualityFilterBar },
                            modifier = Modifier.testTag("library_quality_filter_btn")
                        )
                        NeoBrutalFilterChip(
                            label = "Shuffle All",
                            isSelected = false,
                            selectedBackgroundColor = neo.yellow,
                            selectedTextColor = neo.onYellow,
                            onClick = {
                                if (filteredAllTracks.isNotEmpty()) {
                                    viewModel.playTrackList(filteredAllTracks.shuffled())
                                }
                            }
                        )
                    }

                    AnimatedVisibility(visible = showQualityFilterBar) {
                        NeoBrutalCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            cornerRadius = 5.dp
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Format & Quality Filters",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = neo.textPrimary
                                    )
                                    if (qualityFilter.isActive) {
                                        TextButton(onClick = { viewModel.resetLibraryQualityFilter() }) {
                                            Text("Clear", color = neo.buttonBg, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("MP3", "FLAC", "WAV", "AAC", "M4A", "OGG", "OPUS").forEach { fmt ->
                                        val isSelected = fmt in qualityFilter.selectedFormats
                                        NeoBrutalFilterChip(
                                            label = fmt,
                                            isSelected = isSelected,
                                            selectedBackgroundColor = neo.yellow,
                                            selectedTextColor = neo.onYellow,
                                            onClick = {
                                                viewModel.updateLibraryQualityFilter { current ->
                                                    val next = current.selectedFormats.toMutableSet()
                                                    if (!next.add(fmt)) next.remove(fmt)
                                                    current.copy(selectedFormats = next)
                                                }
                                            }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NeoBrutalFilterChip(
                                        label = "Lossless",
                                        isSelected = qualityFilter.losslessOnly,
                                        selectedBackgroundColor = neo.cyan,
                                        selectedTextColor = neo.onCyan,
                                        onClick = { viewModel.updateLibraryQualityFilter { it.copy(losslessOnly = !it.losslessOnly) } }
                                    )
                                    NeoBrutalFilterChip(
                                        label = "Hi-Res",
                                        isSelected = qualityFilter.hiResOnly,
                                        selectedBackgroundColor = neo.cyan,
                                        selectedTextColor = neo.onCyan,
                                        onClick = { viewModel.updateLibraryQualityFilter { it.copy(hiResOnly = !it.hiResOnly) } }
                                    )
                                    NeoBrutalFilterChip(
                                        label = "256k+",
                                        isSelected = qualityFilter.bitrateTier == BitrateFilterTier.HIGH_256_PLUS,
                                        selectedBackgroundColor = neo.yellow,
                                        selectedTextColor = neo.onYellow,
                                        onClick = {
                                            viewModel.updateLibraryQualityFilter {
                                                it.copy(
                                                    bitrateTier = if (it.bitrateTier == BitrateFilterTier.HIGH_256_PLUS) {
                                                        BitrateFilterTier.ALL
                                                    } else BitrateFilterTier.HIGH_256_PLUS
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    val sortedTracks = remember(filteredAllTracks, sortOption, sortAscending) {
                        val base = when (sortOption) {
                            SortOption.TITLE -> filteredAllTracks.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
                            SortOption.ARTIST -> filteredAllTracks.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist })
                            SortOption.DURATION -> filteredAllTracks.sortedBy { it.durationMs }
                            SortOption.DATE_ADDED -> filteredAllTracks.sortedBy { it.dateAdded }
                        }
                        if (sortAscending) base else base.reversed()
                    }
                    TrackListTab(
                        tracks = sortedTracks,
                        viewModel = viewModel,
                        nowPlaying = nowPlaying,
                        onEditArtwork = { editingArtworkTrack = it },
                        onAddToPlaylist = { addToPlaylistTrack = it }
                    )
                }
            }

            activeSection == LibraryBrowseSection.RECENTLY_PLAYED -> {
                val recentlyPlayedTracks by viewModel.recentlyPlayedTracks.collectAsStateWithLifecycle()
                TrackListTab(
                    tracks = recentlyPlayedTracks,
                    viewModel = viewModel,
                    nowPlaying = nowPlaying,
                    onEditArtwork = { editingArtworkTrack = it },
                    onAddToPlaylist = { addToPlaylistTrack = it }
                )
            }
            activeSection == LibraryBrowseSection.ALBUMS -> {
                val albums by viewModel.albums.collectAsStateWithLifecycle()
                AlbumsGridTab(
                    albums = albums,
                    onSelectAlbum = { drilledAlbum = it }
                )
            }
            activeSection == LibraryBrowseSection.ARTISTS -> {
                val artists by viewModel.artists.collectAsStateWithLifecycle()
                ArtistsGridTab(
                    artists = artists,
                    onSelectArtist = { drilledArtist = it }
                )
            }
            activeSection == LibraryBrowseSection.FOLDERS -> {
                val folders by viewModel.folders.collectAsStateWithLifecycle()
                FoldersListTab(
                    folders = folders,
                    viewModel = viewModel,
                    onSelectFolder = { drilledFolder = it }
                )
            }
            activeSection == LibraryBrowseSection.GENRES -> {
                val genres by viewModel.genres.collectAsStateWithLifecycle()
                val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
                GenresListTab(genres = genres, allTracks = allTracks, viewModel = viewModel)
            }
            activeSection == LibraryBrowseSection.FAVOURITES -> {
                val favorites by viewModel.favoriteTracks.collectAsStateWithLifecycle()
                TrackListTab(
                    tracks = favorites,
                    viewModel = viewModel,
                    nowPlaying = nowPlaying,
                    onEditArtwork = { editingArtworkTrack = it },
                    onAddToPlaylist = { addToPlaylistTrack = it }
                )
            }
            activeSection == LibraryBrowseSection.DOWNLOADED -> {
                val downloadedTracks by viewModel.downloadedTracks.collectAsStateWithLifecycle()
                TrackListTab(
                    tracks = downloadedTracks,
                    viewModel = viewModel,
                    nowPlaying = nowPlaying,
                    onEditArtwork = { editingArtworkTrack = it },
                    onAddToPlaylist = { addToPlaylistTrack = it }
                )
            }
        }
    }

    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = neo.card,
            titleContentColor = neo.textPrimary,
            textContentColor = neo.textPrimary,
            title = {
                Text(
                    text = "Create Playlist",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = playlistTitleInput,
                        onValueChange = { playlistTitleInput = it },
                        label = { Text("Playlist Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = neo.textPrimary,
                            unfocusedTextColor = neo.textPrimary,
                            focusedBorderColor = neo.border,
                            unfocusedBorderColor = neo.border
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("playlist_name_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = playlistDescInput,
                        onValueChange = { playlistDescInput = it },
                        label = { Text("Description (Optional)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = neo.textPrimary,
                            unfocusedTextColor = neo.textPrimary,
                            focusedBorderColor = neo.border,
                            unfocusedBorderColor = neo.border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (playlistTitleInput.isNotBlank()) {
                            viewModel.createPlaylist(playlistTitleInput, playlistDescInput)
                            playlistTitleInput = ""
                            playlistDescInput = ""
                            showCreatePlaylistDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = neo.yellow, contentColor = neo.onYellow)
                ) {
                    Text("Create", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("Cancel", color = neo.textSecondary, fontWeight = FontWeight.Bold)
                }
            }
        )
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
private fun DrillDownTrackList(
    title: String,
    subtitle: String,
    coverUrl: String,
    tracks: List<Track>,
    viewModel: SoniqViewModel,
    nowPlaying: NowPlayingMeta,
    onEditArtwork: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("library_drilldown_list")
    ) {
        item {
            NeoBrutalCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 5.dp
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .border(2.dp, neo.border, RoundedCornerShape(4.dp))
                        ) {
                            SoniqArtworkImage(
                                model = coverUrl,
                                contentDescription = title,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeoBrutalCard(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("drilldown_play_all_btn"),
                            backgroundColor = neo.buttonBg,
                            cornerRadius = 4.dp,
                            shadowOffsetX = 2.dp,
                            shadowOffsetY = 3.dp,
                            onClick = { if (tracks.isNotEmpty()) viewModel.playTrackList(tracks, 0) }
                        ) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = neo.onButtonBg, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PLAY ALL", fontWeight = FontWeight.ExtraBold, color = neo.onButtonBg, fontSize = 13.sp)
                            }
                        }

                        NeoBrutalCard(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("drilldown_shuffle_btn"),
                            backgroundColor = neo.yellow,
                            cornerRadius = 4.dp,
                            shadowOffsetX = 2.dp,
                            shadowOffsetY = 3.dp,
                            onClick = { if (tracks.isNotEmpty()) viewModel.playTrackList(tracks.shuffled(), 0) }
                        ) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Shuffle, contentDescription = null, tint = neo.onYellow, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("SHUFFLE", fontWeight = FontWeight.ExtraBold, color = neo.onYellow, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        if (tracks.isEmpty()) {
            item {
                NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 5.dp) {
                    Text(
                        text = "No tracks found here",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = neo.textSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            itemsIndexed(
                items = tracks,
                key = { _, t -> t.id },
                contentType = { _, _ -> "track_row" }
            ) { idx, track ->
                val isCurrent = nowPlaying.currentTrack?.id == track.id
                TrackItemRow(
                    track = track,
                    isCurrentTrack = isCurrent,
                    isPlaying = isCurrent && nowPlaying.isPlaying,
                    onClick = { viewModel.playTrackList(tracks, idx) },
                    onToggleFavorite = { viewModel.toggleFavorite(track) },
                    onAddToQueue = { viewModel.addToQueue(track) },
                    onPlayNext = { viewModel.playNext(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onDownload = { viewModel.downloadTrack(track) },
                    onRemoveDownload = { viewModel.removeDownload(track.id) },
                    onEditArtwork = onEditArtwork,
                    onMarkAsRingtone = {
                        viewModel.markTrackClassification(it, UserOverrideDecision.MARK_RINGTONE)
                    },
                    onExcludeFromLibrary = {
                        viewModel.markTrackClassification(it, UserOverrideDecision.EXCLUDE_MANUAL)
                    }
                )
            }
        }
    }
}

@Composable
private fun NeoBrutalPlaylistRow(
    title: String,
    subtitle: String,
    coverUrl: String,
    useYellowIconBox: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neo = MaterialTheme.neoBrutal
    NeoBrutalCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 5.dp,
        shadowOffsetX = 2.5.dp,
        shadowOffsetY = 3.5.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (useYellowIconBox || coverUrl.isBlank()) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(neo.yellow)
                        .border(2.dp, neo.border, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                        contentDescription = null,
                        tint = neo.onYellow,
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .border(2.dp, neo.border, RoundedCornerShape(4.dp))
                ) {
                    SoniqArtworkImage(
                        model = coverUrl,
                        contentDescription = title,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    ),
                    color = neo.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = neo.textSecondary
                )
            }
        }
    }
}

@Composable
private fun TrackListTab(
    tracks: List<Track>,
    viewModel: SoniqViewModel,
    nowPlaying: NowPlayingMeta,
    onEditArtwork: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit
) {
    if (tracks.isEmpty()) {
        EmptyTabPrompt("No tracks in this view")
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 180.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(
                items = tracks,
                key = { _, t -> t.id },
                contentType = { _, _ -> "track_row" }
            ) { idx, track ->
                val isCurrent = nowPlaying.currentTrack?.id == track.id
                TrackItemRow(
                    track = track,
                    isCurrentTrack = isCurrent,
                    isPlaying = isCurrent && nowPlaying.isPlaying,
                    onClick = { viewModel.playTrackList(tracks, idx) },
                    onToggleFavorite = { viewModel.toggleFavorite(track) },
                    onAddToQueue = { viewModel.addToQueue(track) },
                    onPlayNext = { viewModel.playNext(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onDownload = { viewModel.downloadTrack(track) },
                    onRemoveDownload = { viewModel.removeDownload(track.id) },
                    onEditArtwork = onEditArtwork,
                    onMarkAsRingtone = {
                        viewModel.markTrackClassification(it, UserOverrideDecision.MARK_RINGTONE)
                    },
                    onExcludeFromLibrary = {
                        viewModel.markTrackClassification(it, UserOverrideDecision.EXCLUDE_MANUAL)
                    }
                )
            }
        }
    }
}

@Composable
private fun AlbumsGridTab(
    albums: List<LocalAlbum>,
    onSelectAlbum: (LocalAlbum) -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    if (albums.isEmpty()) {
        EmptyTabPrompt("No albums found in device library")
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 180.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = albums,
                key = { "${it.title}_${it.artist}" },
                contentType = { "album_card" }
            ) { album ->
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth().testTag("album_card_${album.title}"),
                    cornerRadius = 5.dp,
                    onClick = { onSelectAlbum(album) }
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .border(1.8.dp, neo.border, RoundedCornerShape(4.dp))
                        ) {
                            SoniqArtworkImage(
                                model = album.coverUrl,
                                contentDescription = album.title,
                                shape = RoundedCornerShape(4.dp),
                                targetSizePx = 320,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = album.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${album.artist} • ${album.trackCount} songs",
                            style = MaterialTheme.typography.labelSmall,
                            color = neo.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistsGridTab(
    artists: List<LocalArtist>,
    onSelectArtist: (LocalArtist) -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    if (artists.isEmpty()) {
        EmptyTabPrompt("No artists found in device library")
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 180.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = artists,
                key = { it.name },
                contentType = { "artist_card" }
            ) { artist ->
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth().testTag("artist_card_${artist.name}"),
                    cornerRadius = 5.dp,
                    onClick = { onSelectArtist(artist) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(neo.yellow)
                                .border(2.dp, neo.border, RoundedCornerShape(5.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (artist.coverUrl.isNotBlank()) {
                                SoniqArtworkImage(
                                    model = artist.coverUrl,
                                    contentDescription = artist.name,
                                    shape = RoundedCornerShape(5.dp),
                                    targetSizePx = 200,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = artist.name.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                    color = neo.onYellow
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = artist.name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${artist.trackCount} songs",
                            style = MaterialTheme.typography.labelSmall,
                            color = neo.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FoldersListTab(
    folders: List<LocalFolder>,
    viewModel: SoniqViewModel,
    onSelectFolder: (LocalFolder) -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    if (folders.isEmpty()) {
        EmptyTabPrompt("No local audio folders found")
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 180.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(folders, key = { it.path }) { folder ->
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 5.dp,
                    onClick = { onSelectFolder(folder) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(neo.yellow)
                                .border(1.8.dp, neo.border, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                tint = neo.onYellow,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${folder.trackCount} songs • ${folder.path}",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = neo.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { viewModel.rescanFolder(folder.path) }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Rescan folder", tint = neo.buttonBg)
                        }
                        IconButton(onClick = { viewModel.addExcludedFolder(folder.path) }) {
                            Icon(Icons.Default.FolderOff, contentDescription = "Exclude folder", tint = neo.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GenresListTab(
    genres: List<LocalGenre>,
    allTracks: List<Track>,
    viewModel: SoniqViewModel
) {
    val neo = MaterialTheme.neoBrutal
    if (genres.isEmpty()) {
        EmptyTabPrompt("No genres found")
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 180.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(genres, key = { it.name }) { genre ->
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 5.dp,
                    onClick = {
                        val genreTracks = allTracks.filter { it.genre == genre.name }
                        if (genreTracks.isNotEmpty()) {
                            viewModel.playTrackList(genreTracks)
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = genre.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary
                        )
                        NeoBrutalPillBadge(
                            text = "${genre.trackCount} songs",
                            backgroundColor = neo.yellow,
                            textColor = neo.onYellow,
                            fontSize = 12,
                            cornerRadius = 4.dp,
                            horizontalPadding = 10.dp,
                            verticalPadding = 4.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTabPrompt(message: String) {
    val neo = MaterialTheme.neoBrutal
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 5.dp) {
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
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = neo.textPrimary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
