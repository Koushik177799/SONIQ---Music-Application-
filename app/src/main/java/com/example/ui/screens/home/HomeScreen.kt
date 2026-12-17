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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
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
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HomeSortOption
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
import com.example.ui.theme.fontStudio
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

private const val CATEGORY_RECENT = "__RECENT__"
private const val CATEGORY_FAVOURITES = "__FAVOURITES__"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: SoniqViewModel,
    modifier: Modifier = Modifier
) {
    val neo = MaterialTheme.neoBrutal
    val sortedHomeTracks by viewModel.sortedHomeTracks.collectAsStateWithLifecycle()
    val filteredTracks by viewModel.filteredHomeTracks.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.homeSelectedCategory.collectAsStateWithLifecycle()
    val playerSettings by viewModel.playerSettings.collectAsStateWithLifecycle()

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

    val trackRowActions = remember(viewModel, filteredTracks) {
        TrackRowActions(
            onPlayTrack = { _, idx -> viewModel.playTrackList(filteredTracks, idx) },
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

    val homeCust = playerSettings.homeCustomization
    val sectionSpacing = if (homeCust.compactMode) {
        (homeCust.sectionSpacingDp - 3).coerceIn(4, 20).dp
    } else {
        homeCust.sectionSpacingDp.coerceIn(4, 24).dp
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("home_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(sectionSpacing)
    ) {
        // ── KOMI Retro-Industrial Top Header Strip ─────────────────────────────
        item(key = "home_header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeoBrutalPillBadge(
                        text = "SONIQ",
                        backgroundColor = neo.buttonBg,
                        textColor = neo.onButtonBg,
                        fontSize = 19,
                        cornerRadius = 4.dp,
                        horizontalPadding = 14.dp,
                        verticalPadding = 7.dp,
                        modifier = Modifier.testTag("home_title_badge")
                    )
                    NeoBrutalPillBadge(
                        text = "${sortedHomeTracks.size} TRACKS",
                        backgroundColor = neo.yellow,
                        textColor = neo.onYellow,
                        fontSize = 11,
                        cornerRadius = 4.dp,
                        horizontalPadding = 10.dp,
                        verticalPadding = 6.dp
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Quick Bidirectional Asc/Desc Toggle
                    NeoBrutalIconButton(
                        onClick = { viewModel.toggleHomeSortDirection() },
                        backgroundColor = neo.card,
                        size = 48.dp,
                        cornerRadius = 5.dp,
                        modifier = Modifier.testTag("home_sort_direction_btn")
                    ) {
                        Icon(
                            imageVector = if (playerSettings.homeSortAscending) {
                                Icons.Default.ArrowUpward
                            } else {
                                Icons.Default.ArrowDownward
                            },
                            contentDescription = if (playerSettings.homeSortAscending) "Ascending Order" else "Descending Order",
                            tint = neo.iconPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // Sort Mode Picker Button
                    NeoBrutalIconButton(
                        onClick = { showSortDialog = true },
                        backgroundColor = neo.card,
                        size = 48.dp,
                        cornerRadius = 5.dp,
                        modifier = Modifier.testTag("home_sort_pill_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sort Mode",
                            tint = neo.iconPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // ⋮ Utility Menu
                    Box {
                        NeoBrutalIconButton(
                            onClick = { showOverflowMenu = true },
                            backgroundColor = neo.card,
                            size = 48.dp,
                            cornerRadius = 5.dp,
                            modifier = Modifier.testTag("home_more_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Library & Player Options",
                                tint = neo.iconPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (showOverflowMenu) {
                            val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                                modifier = Modifier.background(neo.card)
                            ) {
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text("Sort", fontWeight = FontWeight.Bold, color = neo.textPrimary)
                                        Text(
                                            "${playerSettings.homeSortOption.displayName} (${if (playerSettings.homeSortAscending) "Asc" else "Desc"})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = neo.buttonBg,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, tint = neo.buttonBg) },
                                onClick = {
                                    showOverflowMenu = false
                                    showSortDialog = true
                                },
                                modifier = Modifier.testTag("home_menu_sort_btn")
                            )
                            DropdownMenuItem(
                                text = { Text("Customize Home Layout", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null, tint = neo.buttonBg) },
                                onClick = {
                                    showOverflowMenu = false
                                    viewModel.openSubScreen(SoniqSubScreen.HOME_CUSTOMIZATION)
                                }
                            )
                            if ("SEARCH" in playerSettings.hiddenNavTabs) {
                                DropdownMenuItem(
                                    text = { Text("Open Search", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                                    leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null, tint = neo.iconPrimary) },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.navigateTo(MainNavDestination.SEARCH)
                                    }
                                )
                            }
                            if ("PLAYLISTS" in playerSettings.hiddenNavTabs) {
                                DropdownMenuItem(
                                    text = { Text("Open Playlists & Library", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                                    leadingIcon = { Icon(Icons.Default.MusicNote, contentDescription = null, tint = neo.iconPrimary) },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.navigateTo(MainNavDestination.LIBRARY)
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Shuffle All (${sortedHomeTracks.size})", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.Shuffle, contentDescription = null, tint = neo.buttonBg) },
                                onClick = {
                                    if (sortedHomeTracks.isNotEmpty()) {
                                        viewModel.playTrackList(sortedHomeTracks.shuffled())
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
                                leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, tint = neo.iconPrimary) },
                                onClick = {
                                    viewModel.rescanLocalLibrary()
                                    showOverflowMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Add Music Folder", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null, tint = neo.iconPrimary) },
                                onClick = {
                                    folderPickerLauncher.launch(null)
                                    showOverflowMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Equalizer & Audio DSP", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.Equalizer, contentDescription = null, tint = neo.iconPrimary) },
                                onClick = {
                                    viewModel.navigateTo(MainNavDestination.EQUALIZER)
                                    showOverflowMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Smart Music Scanner", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null, tint = neo.iconPrimary) },
                                onClick = {
                                    viewModel.openSubScreen(SoniqSubScreen.SMART_SCANNER_SETTINGS)
                                    showOverflowMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Duplicate Songs", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, tint = neo.iconPrimary) },
                                onClick = {
                                    viewModel.openSubScreen(SoniqSubScreen.DUPLICATE_SONGS)
                                    showOverflowMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Settings", fontWeight = FontWeight.SemiBold, color = neo.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null, tint = neo.iconPrimary) },
                                onClick = {
                                    viewModel.navigateTo(MainNavDestination.SETTINGS)
                                    showOverflowMenu = false
                                }
                            )
                            }
                        }
                    }
                }
            }
        }

        // ── Quick Library Filter Strip: Recent, Favourites + Moods ─────────────
        item(key = "home_filter_chips", contentType = "filter_row") {
            HomeFilterChipsRow(
                viewModel = viewModel,
                selectedCategory = selectedCategory,
                onSelectCategory = { viewModel.selectHomeCategory(it) }
            )
        }

        // ── Customizable Home Sections in User-Defined Order ───────────────────
        val orderedVisibleShelves = homeCust.sectionOrder.filter {
            it != com.example.data.model.HomeSectionId.ALL_SONGS && homeCust.isSectionVisible(it)
        }
        orderedVisibleShelves.forEach { section ->
            item(key = "home_section_${section.name}", contentType = "home_shelf") {
                HomeCustomSectionShelf(
                    section = section,
                    viewModel = viewModel,
                    sortedTracks = sortedHomeTracks,
                    homeCust = homeCust
                )
            }
        }

        // ── Active Sort Indicator Strip ────────────────────────────────────────
        if (homeCust.showAllSongs || selectedCategory != null) {
        item(key = "home_sort_strip", contentType = "section_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (selectedCategory) {
                        CATEGORY_RECENT -> "RECENTLY PLAYED (${filteredTracks.size})"
                        CATEGORY_FAVOURITES -> "FAVOURITE TRACKS (${filteredTracks.size})"
                        null -> "ALL MUSIC (${filteredTracks.size})"
                        else -> "${selectedCategory!!.uppercase()} (${filteredTracks.size})"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp
                    ),
                    color = neo.sectionHeaderAccent
                )
                Text(
                    text = "${playerSettings.homeSortOption.displayName} • ${if (playerSettings.homeSortAscending) "ASC" else "DESC"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = neo.textSecondary
                )
            }
        }

        // ── Song Feed / Empty States ───────────────────────────────────────────
        if (sortedHomeTracks.isEmpty()) {
            item {
                NeoBrutalCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    cornerRadius = neo.cornerRadius
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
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
                            text = "NO LOCAL MUSIC FOUND",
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
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NeoBrutalPillBadge(
                                text = "SCAN DEVICE",
                                backgroundColor = neo.buttonBg,
                                textColor = neo.onButtonBg,
                                fontSize = 13,
                                cornerRadius = 4.dp,
                                horizontalPadding = 16.dp,
                                verticalPadding = 10.dp,
                                onClick = { viewModel.rescanLocalLibrary() },
                                modifier = Modifier.testTag("home_scan_device_btn")
                            )
                            NeoBrutalPillBadge(
                                text = "ADD FOLDER",
                                backgroundColor = neo.yellow,
                                textColor = neo.onYellow,
                                fontSize = 13,
                                cornerRadius = 4.dp,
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
                    cornerRadius = neo.cornerRadius
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val catLabel = when (selectedCategory) {
                            CATEGORY_RECENT -> "Recently Played"
                            CATEGORY_FAVOURITES -> "Favourites"
                            else -> selectedCategory ?: "selected"
                        }
                        Text(
                            text = "No '$catLabel' tracks yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap below to show all ${sortedHomeTracks.size} local tracks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = neo.textSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        NeoBrutalPillBadge(
                            text = "SHOW ALL SONGS",
                            backgroundColor = neo.buttonBg,
                            textColor = neo.onButtonBg,
                            fontSize = 13,
                            cornerRadius = 4.dp,
                            onClick = { viewModel.selectHomeCategory(null) }
                        )
                    }
                }
            }
        } else if (homeCust.layoutMode == com.example.data.model.HomeLayoutMode.GRID) {
            val cols = homeCust.gridColumns.coerceIn(2, 4)
            val rowCount = (filteredTracks.size + cols - 1) / cols
            items(
                count = rowCount,
                key = { rowIdx -> "grid_row_${rowIdx}_${filteredTracks[rowIdx * cols].id}" },
                contentType = { "track_grid_row" }
            ) { rowIdx ->
                val start = rowIdx * cols
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (colIdx in 0 until cols) {
                        val flatIdx = start + colIdx
                        if (flatIdx < filteredTracks.size) {
                            val track = filteredTracks[flatIdx]
                            HomeGridTrackCard(
                                track = track,
                                cols = cols,
                                viewModel = viewModel,
                                compactMode = homeCust.compactMode,
                                cardCornerRadiusDp = homeCust.cardCornerRadiusDp,
                                onClick = { viewModel.playTrackList(filteredTracks, flatIdx) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            itemsIndexed(
                items = filteredTracks,
                key = { _, track -> track.id },
                contentType = { _, _ -> "track_row" }
            ) { idx, track ->
                HomeTrackRowSlot(
                    track = track,
                    index = idx,
                    viewModel = viewModel,
                    actions = trackRowActions,
                    artworkSizeDp = homeCust.artworkSizeDp,
                    songCardStyle = homeCust.songCardStyle,
                    compactMode = homeCust.compactMode,
                    cardCornerRadiusDp = homeCust.cardCornerRadiusDp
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

    if (showSortDialog) {
        AlertDialog(
            onDismissRequest = { showSortDialog = false },
            containerColor = neo.card,
            shape = RoundedCornerShape(6.dp),
            titleContentColor = neo.textPrimary,
            textContentColor = neo.textPrimary,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SORT SONGS",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    NeoBrutalPillBadge(
                        text = if (playerSettings.homeSortAscending) "ASC ↑" else "DESC ↓",
                        backgroundColor = neo.buttonBg,
                        textColor = neo.onButtonBg,
                        fontSize = 11,
                        cornerRadius = 4.dp,
                        onClick = { viewModel.toggleHomeSortDirection() },
                        modifier = Modifier.testTag("sort_direction_toggle_btn")
                    )
                }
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
                            cornerRadius = 5.dp,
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
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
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
                                        modifier = Modifier.size(18.dp)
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
                        backgroundColor = neo.buttonBg,
                        cornerRadius = 5.dp,
                        shadowOffsetX = 2.dp,
                        shadowOffsetY = 3.dp,
                        onClick = {
                            showSortDialog = false
                            viewModel.openSubScreen(SoniqSubScreen.SONG_ORDER_MANAGEMENT)
                        }
                    ) {
                        Text(
                            text = "MANAGE CUSTOM ORDER",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.onButtonBg,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSortDialog = false }) {
                    Text("CLOSE", fontWeight = FontWeight.Bold, color = neo.textPrimary)
                }
            }
        )
    }
}

/**
 * Isolates per-row active-track observation so play/pause or track changes never recompose
 * HomeScreen's outer LazyColumn or unrelated rows.
 */
@Composable
private fun HomeTrackRowSlot(
    track: Track,
    index: Int,
    viewModel: SoniqViewModel,
    actions: TrackRowActions,
    artworkSizeDp: Int,
    songCardStyle: com.example.data.model.SongCardStyle,
    compactMode: Boolean,
    cardCornerRadiusDp: Int
) {
    val nowPlaying by viewModel.nowPlayingMeta.collectAsStateWithLifecycle()
    val isCurrent = nowPlaying.currentTrack?.id == track.id
    FastTrackItemRow(
        track = track,
        index = index,
        isCurrentTrack = isCurrent,
        isPlaying = isCurrent && nowPlaying.isPlaying,
        actions = actions,
        artworkSizeDp = artworkSizeDp,
        songCardStyle = songCardStyle,
        compactMode = compactMode,
        cardCornerRadiusDp = cardCornerRadiusDp
    )
}

@Composable
private fun HomeGridTrackCard(
    track: Track,
    cols: Int,
    viewModel: SoniqViewModel,
    compactMode: Boolean,
    cardCornerRadiusDp: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neo = MaterialTheme.neoBrutal
    val fonts = MaterialTheme.fontStudio
    val nowPlaying by viewModel.nowPlayingMeta.collectAsStateWithLifecycle()
    val isCurrent = nowPlaying.currentTrack?.id == track.id
    val resolvedCorner = if (cardCornerRadiusDp >= 0) cardCornerRadiusDp.coerceIn(0, 24).dp else neo.cornerRadius
    val baseArtSize = if (cols >= 3) 82 else 108
    val artDp = (if (compactMode) baseArtSize - 10 else baseArtSize).dp

    NeoBrutalCard(
        modifier = modifier.testTag("track_row_${track.id}"),
        backgroundColor = if (isCurrent) neo.yellow.copy(alpha = 0.25f) else neo.card,
        cornerRadius = resolvedCorner,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(if (compactMode) 6.dp else 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SoniqTrackThumbnail(
                coverUrl = track.coverUrl,
                contentDescription = track.title,
                sizeDp = artDp,
                borderColor = neo.border,
                borderWidth = 1.4.dp,
                targetSizePx = 192
            )
            Spacer(modifier = Modifier.height(if (compactMode) 4.dp else 6.dp))
            Text(
                text = track.title,
                style = fonts.trackTitleStyle,
                color = if (isCurrent) neo.buttonBg else neo.textPrimary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = fonts.trackSubtitleStyle,
                color = neo.textSecondary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Isolates recent/favorites count collection so updating listening history never recomposes
 * HomeScreen's main LazyColumn song feed.
 */
@Composable
private fun HomeFilterChipsRow(
    viewModel: SoniqViewModel,
    selectedCategory: String?,
    onSelectCategory: (String?) -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    val recentlyPlayedTracks by viewModel.recentlyPlayedTracks.collectAsStateWithLifecycle()
    val favoriteTracks by viewModel.favoriteTracks.collectAsStateWithLifecycle()

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        item(key = "chip_all") {
            NeoBrutalFilterChip(
                label = "All",
                isSelected = selectedCategory == null,
                selectedBackgroundColor = neo.buttonBg,
                selectedTextColor = neo.onButtonBg,
                onClick = { onSelectCategory(null) },
                modifier = Modifier.testTag("home_chip_all")
            )
        }
        item(key = "chip_recent") {
            NeoBrutalFilterChip(
                label = "Recent (${recentlyPlayedTracks.size})",
                isSelected = selectedCategory == CATEGORY_RECENT,
                selectedBackgroundColor = neo.yellow,
                selectedTextColor = neo.onYellow,
                onClick = {
                    onSelectCategory(if (selectedCategory == CATEGORY_RECENT) null else CATEGORY_RECENT)
                },
                modifier = Modifier.testTag("home_chip_recent")
            )
        }
        item(key = "chip_favs") {
            NeoBrutalFilterChip(
                label = "Favourites (${favoriteTracks.size})",
                isSelected = selectedCategory == CATEGORY_FAVOURITES,
                selectedBackgroundColor = neo.buttonBg,
                selectedTextColor = neo.onButtonBg,
                onClick = {
                    onSelectCategory(if (selectedCategory == CATEGORY_FAVOURITES) null else CATEGORY_FAVOURITES)
                },
                modifier = Modifier.testTag("home_chip_favorites")
            )
        }
        items(DEFAULT_HOME_CATEGORIES, key = { it.label }) { cat ->
            val isSelected = selectedCategory == cat.label
            NeoBrutalFilterChip(
                label = cat.label,
                isSelected = isSelected,
                selectedBackgroundColor = neo.yellow,
                selectedTextColor = neo.onYellow,
                onClick = {
                    onSelectCategory(if (isSelected) null else cat.label)
                },
                modifier = Modifier.testTag("home_chip_${cat.label.lowercase().replace(" ", "_")}")
            )
        }
    }
}

/**
 * Renders a customizable Home shelf (Recently Played, Recently Added, Favourites,
 * Albums, Artists, Playlists, or Recommended Local Songs) with isolated StateFlow reads
 * so updating one shelf never recomposes the main song list.
 */
@Composable
private fun HomeCustomSectionShelf(
    section: com.example.data.model.HomeSectionId,
    viewModel: SoniqViewModel,
    sortedTracks: List<Track>,
    homeCust: com.example.data.model.HomeCustomizationSettings
) {
    val neo = MaterialTheme.neoBrutal
    val recentlyPlayed by viewModel.recentlyPlayedTracks.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val sectionCorner = if (homeCust.cardCornerRadiusDp >= 0) homeCust.cardCornerRadiusDp.coerceIn(0, 24).dp else neo.cornerRadius

    when (section) {
        com.example.data.model.HomeSectionId.RECENTLY_PLAYED -> {
            if (recentlyPlayed.isEmpty()) return
            HomeTrackShelfRow(
                title = homeCust.getSectionTitle(section).uppercase(),
                tracks = recentlyPlayed.take(10),
                testTag = "home_shelf_recently_played",
                cornerRadius = sectionCorner,
                compactMode = homeCust.compactMode,
                onPlay = { idx -> viewModel.playTrackList(recentlyPlayed, idx) }
            )
        }

        com.example.data.model.HomeSectionId.RECENTLY_ADDED -> {
            val recentAdded = remember(sortedTracks) {
                sortedTracks.sortedByDescending { it.dateAdded }.take(10)
            }
            if (recentAdded.isEmpty()) return
            HomeTrackShelfRow(
                title = homeCust.getSectionTitle(section).uppercase(),
                tracks = recentAdded,
                testTag = "home_shelf_recently_added",
                cornerRadius = sectionCorner,
                compactMode = homeCust.compactMode,
                onPlay = { idx -> viewModel.playTrackList(recentAdded, idx) }
            )
        }

        com.example.data.model.HomeSectionId.FAVOURITE_SONGS -> {
            if (favorites.isEmpty()) return
            HomeTrackShelfRow(
                title = homeCust.getSectionTitle(section).uppercase(),
                tracks = favorites.take(10),
                testTag = "home_shelf_favourites",
                cornerRadius = sectionCorner,
                compactMode = homeCust.compactMode,
                onPlay = { idx -> viewModel.playTrackList(favorites, idx) }
            )
        }

        com.example.data.model.HomeSectionId.RECOMMENDED_LOCAL -> {
            val recommended = remember(sortedTracks, recentlyPlayed) {
                val recentIds = recentlyPlayed.take(5).map { it.id }.toSet()
                val base = sortedTracks.filterNot { it.id in recentIds }
                (if (base.isNotEmpty()) base else sortedTracks).take(10)
            }
            if (recommended.isEmpty()) return
            HomeTrackShelfRow(
                title = homeCust.getSectionTitle(section).uppercase(),
                tracks = recommended,
                testTag = "home_shelf_recommended",
                cornerRadius = sectionCorner,
                compactMode = homeCust.compactMode,
                onPlay = { idx -> viewModel.playTrackList(recommended, idx) }
            )
        }

        com.example.data.model.HomeSectionId.ALBUMS -> {
            val albums = remember(sortedTracks) {
                sortedTracks.groupBy { it.album.ifBlank { "Local Singles" } }
                    .entries
                    .take(10)
                    .map { (album, list) ->
                        val cover = list.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl ?: list.first().coverUrl
                        Triple(album, cover, list)
                    }
            }
            if (albums.isEmpty()) return
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_shelf_albums"),
                verticalArrangement = Arrangement.spacedBy(if (homeCust.compactMode) 6.dp else 8.dp)
            ) {
                Text(
                    text = "${homeCust.getSectionTitle(section).uppercase()} (${albums.size})",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp
                    ),
                    color = neo.sectionHeaderAccent
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(albums, key = { it.first }) { (albumName, cover, albumTracks) ->
                        NeoBrutalCard(
                            modifier = Modifier.width(if (homeCust.compactMode) 114.dp else 126.dp),
                            backgroundColor = neo.card,
                            cornerRadius = sectionCorner,
                            onClick = { viewModel.playTrackList(albumTracks, 0) }
                        ) {
                            Column(modifier = Modifier.padding(if (homeCust.compactMode) 6.dp else 8.dp)) {
                                com.example.ui.components.SoniqArtworkImage(
                                    model = cover,
                                    contentDescription = albumName,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (homeCust.compactMode) 82.dp else 92.dp),
                                    shape = RoundedCornerShape(4.dp),
                                    targetSizePx = 192,
                                    borderColor = neo.border,
                                    borderWidth = 1.4.dp,
                                    clipToShape = false
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = albumName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = neo.textPrimary,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${albumTracks.size} tracks",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = neo.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        com.example.data.model.HomeSectionId.ARTISTS -> {
            val artists = remember(sortedTracks) {
                sortedTracks.groupBy { it.artist.ifBlank { "Unknown Artist" } }
                    .entries
                    .take(10)
                    .map { (artist, list) -> Pair(artist, list) }
            }
            if (artists.isEmpty()) return
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_shelf_artists"),
                verticalArrangement = Arrangement.spacedBy(if (homeCust.compactMode) 6.dp else 8.dp)
            ) {
                Text(
                    text = "${homeCust.getSectionTitle(section).uppercase()} (${artists.size})",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp
                    ),
                    color = neo.sectionHeaderAccent
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(artists, key = { it.first }) { (artistName, artistTracks) ->
                        NeoBrutalCard(
                            backgroundColor = neo.card,
                            cornerRadius = sectionCorner,
                            onClick = { viewModel.playTrackList(artistTracks, 0) }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = if (homeCust.compactMode) 7.dp else 9.dp)) {
                                Text(
                                    text = artistName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = neo.textPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${artistTracks.size} songs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = neo.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        com.example.data.model.HomeSectionId.PLAYLISTS -> {
            if (playlists.isEmpty()) return
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_shelf_playlists"),
                verticalArrangement = Arrangement.spacedBy(if (homeCust.compactMode) 6.dp else 8.dp)
            ) {
                Text(
                    text = "${homeCust.getSectionTitle(section).uppercase()} (${playlists.size})",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp
                    ),
                    color = neo.sectionHeaderAccent
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(playlists, key = { it.id }) { pl ->
                        NeoBrutalCard(
                            backgroundColor = neo.card,
                            cornerRadius = sectionCorner,
                            onClick = { viewModel.selectPlaylist(pl) }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = if (homeCust.compactMode) 7.dp else 9.dp)) {
                                Text(
                                    text = pl.name,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = neo.textPrimary,
                                    maxLines = 1
                                )
                                val plCount = remember(pl.trackIdsJson) {
                                    runCatching { org.json.JSONArray(pl.trackIdsJson).length() }.getOrDefault(0)
                                }
                                Text(
                                    text = "$plCount songs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = neo.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        com.example.data.model.HomeSectionId.ALL_SONGS -> Unit
    }
}

@Composable
private fun HomeTrackShelfRow(
    title: String,
    tracks: List<Track>,
    testTag: String,
    cornerRadius: androidx.compose.ui.unit.Dp,
    compactMode: Boolean,
    onPlay: (Int) -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(if (compactMode) 6.dp else 8.dp)
    ) {
        Text(
            text = "$title (${tracks.size})",
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.9.sp
            ),
            color = neo.sectionHeaderAccent
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(tracks, key = { idx, t -> "${testTag}_${idx}_${t.id}" }) { idx, track ->
                NeoBrutalCard(
                    modifier = Modifier.width(if (compactMode) 114.dp else 126.dp),
                    backgroundColor = neo.card,
                    cornerRadius = cornerRadius,
                    onClick = { onPlay(idx) }
                ) {
                    Column(modifier = Modifier.padding(if (compactMode) 6.dp else 8.dp)) {
                        com.example.ui.components.SoniqArtworkImage(
                            model = track.coverUrl,
                            contentDescription = track.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (compactMode) 82.dp else 92.dp),
                            shape = RoundedCornerShape(4.dp),
                            targetSizePx = 192,
                            borderColor = neo.border,
                            borderWidth = 1.4.dp,
                            clipToShape = false
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.labelSmall,
                            color = neo.textSecondary,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

