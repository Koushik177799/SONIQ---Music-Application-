package com.example.ui.screens.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.data.model.HomeSortOption
import com.example.data.model.Track
import com.example.data.model.UserOverrideDecision
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.ManualArtworkEditorDialog
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalFilterChip
import com.example.ui.components.NeoBrutalPillBadge
import com.example.ui.components.TrackItemRow
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.MainNavDestination
import com.example.ui.viewmodel.SoniqSubScreen
import com.example.ui.viewmodel.SoniqViewModel

private data class HomeMoodCategory(
    val label: String,
    val keywords: List<String>
)

private val DEFAULT_HOME_CATEGORIES = listOf(
    HomeMoodCategory("Romance", listOf("romance", "love", "romantic", "ballad", "r&b", "soul")),
    HomeMoodCategory("Relax", listOf("relax", "chill", "acoustic", "ambient", "lofi", "lo-fi", "calm", "jazz")),
    HomeMoodCategory("Feel good", listOf("feel good", "pop", "happy", "funk", "disco", "indie", "upbeat")),
    HomeMoodCategory("Party", listOf("party", "dance", "edm", "hip hop", "hip-hop", "rap", "club", "electronic")),
    HomeMoodCategory("Rock", listOf("rock", "metal", "alternative", "punk", "grunge", "guitar"))
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: SoniqViewModel,
    modifier: Modifier = Modifier
) {
    val neo = MaterialTheme.neoBrutal
    val allTracks by viewModel.allTracks.collectAsState()
    val sortedHomeTracks by viewModel.sortedHomeTracks.collectAsState()
    val playerSettings by viewModel.playerSettings.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()

    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var editingArtworkTrack by remember { mutableStateOf<Track?>(null) }
    var addToPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.scanCustomFolder(uri)
        }
    }

    val filteredTracks = remember(sortedHomeTracks, selectedCategory) {
        val cat = selectedCategory ?: return@remember sortedHomeTracks
        val keywords = DEFAULT_HOME_CATEGORIES.find { it.label == cat }?.keywords
            ?: listOf(cat.lowercase())
        sortedHomeTracks.filter { track ->
            val searchable = "${track.genre} ${track.title} ${track.album} ${track.artist}".lowercase()
            keywords.any { kw -> searchable.contains(kw) }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("home_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── Top Yellow "Home" Pill Title ───────────────────────────────────────
        item {
            NeoBrutalPillBadge(
                text = "Home",
                backgroundColor = neo.yellow,
                textColor = neo.onYellow,
                fontSize = 20,
                horizontalPadding = 20.dp,
                verticalPadding = 10.dp,
                modifier = Modifier.testTag("home_title_badge")
            )
        }

        // ── Row 1 Mood Chips: Romance, Relax, Feel good, Party ─────────────────
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(DEFAULT_HOME_CATEGORIES.take(4), key = { it.label }) { cat ->
                    val isSelected = selectedCategory == cat.label
                    NeoBrutalFilterChip(
                        label = cat.label,
                        isSelected = isSelected,
                        selectedBackgroundColor = neo.yellow,
                        selectedTextColor = neo.onYellow,
                        onClick = {
                            selectedCategory = if (isSelected) null else cat.label
                        },
                        modifier = Modifier.testTag("home_chip_${cat.label.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        // ── Row 2 Chip ("Rock" + any local genres) + Right ⋮ Utility Menu ──────
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val rockCat = DEFAULT_HOME_CATEGORIES[4]
                    val isRockSelected = selectedCategory == rockCat.label
                    NeoBrutalFilterChip(
                        label = rockCat.label,
                        isSelected = isRockSelected,
                        selectedBackgroundColor = neo.yellow,
                        selectedTextColor = neo.onYellow,
                        onClick = {
                            selectedCategory = if (isRockSelected) null else rockCat.label
                        },
                        modifier = Modifier.testTag("home_chip_rock")
                    )

                    if (selectedCategory != null) {
                        NeoBrutalFilterChip(
                            label = "All (${allTracks.size})",
                            isSelected = false,
                            selectedBackgroundColor = neo.pink,
                            selectedTextColor = neo.onPink,
                            onClick = { selectedCategory = null },
                            modifier = Modifier.testTag("home_chip_all")
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_more_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Library & Player Options",
                            tint = neo.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                        modifier = Modifier.background(neo.card)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text("Sort", fontWeight = FontWeight.SemiBold, color = neo.textPrimary)
                                    Text(
                                        playerSettings.homeSortOption.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = neo.pink,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, tint = neo.pink) },
                            onClick = {
                                showOverflowMenu = false
                                showSortDialog = true
                            },
                            modifier = Modifier.testTag("home_menu_sort_btn")
                        )
                        DropdownMenuItem(
                            text = { Text("Shuffle All (${allTracks.size})", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.Shuffle, contentDescription = null, tint = neo.pink) },
                            onClick = {
                                if (allTracks.isNotEmpty()) {
                                    viewModel.playTrackList(allTracks.shuffled())
                                }
                                showOverflowMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (isScanning) "Scanning Storage..." else "Rescan Device Music",
                                    fontWeight = FontWeight.SemiBold,
                                    color = neo.textPrimary
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, tint = neo.textPrimary) },
                            onClick = {
                                viewModel.rescanLocalLibrary()
                                showOverflowMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add Music Folder", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null, tint = neo.textPrimary) },
                            onClick = {
                                folderPickerLauncher.launch(null)
                                showOverflowMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Equalizer & Audio DSP", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.Equalizer, contentDescription = null, tint = neo.textPrimary) },
                            onClick = {
                                viewModel.navigateTo(MainNavDestination.EQUALIZER)
                                showOverflowMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Smart Music Scanner", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null, tint = neo.textPrimary) },
                            onClick = {
                                viewModel.openSubScreen(SoniqSubScreen.SMART_SCANNER_SETTINGS)
                                showOverflowMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate Songs", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, tint = neo.textPrimary) },
                            onClick = {
                                viewModel.openSubScreen(SoniqSubScreen.DUPLICATE_SONGS)
                                showOverflowMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Settings", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null, tint = neo.textPrimary) },
                            onClick = {
                                viewModel.navigateTo(MainNavDestination.SETTINGS)
                                showOverflowMenu = false
                            }
                        )
                    }
                }
            }
        }

        // ── Song Feed / Empty States ───────────────────────────────────────────
        if (allTracks.isEmpty()) {
            item {
                NeoBrutalCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    cornerRadius = 20.dp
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
                            tint = neo.pink,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Local Music Found Yet",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "SONIQ plays offline music stored on your device (MP3, FLAC, WAV, AAC, M4A, OGG). Scan storage or pick your music folder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = neo.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            NeoBrutalPillBadge(
                                text = "Scan Device",
                                backgroundColor = neo.yellow,
                                textColor = neo.onYellow,
                                fontSize = 14,
                                horizontalPadding = 16.dp,
                                verticalPadding = 10.dp,
                                onClick = { viewModel.rescanLocalLibrary() },
                                modifier = Modifier.testTag("home_scan_device_btn")
                            )
                            NeoBrutalPillBadge(
                                text = "Add Folder",
                                backgroundColor = neo.cyan,
                                textColor = neo.onCyan,
                                fontSize = 14,
                                horizontalPadding = 16.dp,
                                verticalPadding = 10.dp,
                                onClick = { folderPickerLauncher.launch(null) },
                                modifier = Modifier.testTag("home_add_folder_btn")
                            )
                        }
                    }
                }
            }
        } else if (filteredTracks.isEmpty()) {
            item {
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No '$selectedCategory' tracks in your library",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap below to show all ${allTracks.size} local tracks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = neo.textSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        NeoBrutalPillBadge(
                            text = "Show All Songs",
                            backgroundColor = neo.yellow,
                            textColor = neo.onYellow,
                            fontSize = 14,
                            onClick = { selectedCategory = null }
                        )
                    }
                }
            }
        } else {
            items(filteredTracks, key = { it.id }) { track ->
                val isCurrent = playbackState.currentTrack?.id == track.id
                TrackItemRow(
                    track = track,
                    isCurrentTrack = isCurrent,
                    isPlaying = isCurrent && playbackState.isPlaying,
                    onClick = {
                        val idx = filteredTracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                        viewModel.playTrackList(filteredTracks, idx)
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

    if (showSortDialog) {
        AlertDialog(
            onDismissRequest = { showSortDialog = false },
            containerColor = neo.card,
            titleContentColor = neo.textPrimary,
            textContentColor = neo.textPrimary,
            title = {
                Text(
                    text = "Sort Songs",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeSortOption.entries.forEach { option ->
                        val isSelected = playerSettings.homeSortOption == option
                        NeoBrutalCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sort_option_${option.name.lowercase()}"),
                            backgroundColor = if (isSelected) neo.yellow else neo.background,
                            cornerRadius = 12.dp,
                            shadowOffsetX = 2.dp,
                            shadowOffsetY = 3.dp,
                            onClick = {
                                viewModel.setHomeSortOption(option)
                                showSortDialog = false
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option.displayName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                    ),
                                    color = if (isSelected) neo.onYellow else neo.textPrimary
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "${option.displayName} selected",
                                        tint = neo.onYellow,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    NeoBrutalCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sort_manage_custom_order_btn"),
                        backgroundColor = neo.cyan,
                        cornerRadius = 12.dp,
                        shadowOffsetX = 2.dp,
                        shadowOffsetY = 3.dp,
                        onClick = {
                            showSortDialog = false
                            viewModel.openSubScreen(SoniqSubScreen.SONG_ORDER_MANAGEMENT)
                        }
                    ) {
                        Text(
                            text = "Manage Custom Order",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.onCyan,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSortDialog = false }) {
                    Text("Close", fontWeight = FontWeight.Bold, color = neo.textPrimary)
                }
            }
        )
    }
}
