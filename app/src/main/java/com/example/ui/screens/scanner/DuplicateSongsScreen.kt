package com.example.ui.screens.scanner

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DuplicateGroup
import com.example.data.model.Track
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NeoBrutalIconButton
import com.example.ui.components.SoniqArtworkImage
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.SoniqViewModel
import java.util.Locale

@Composable
fun DuplicateSongsScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val duplicateGroups by viewModel.duplicateGroups.collectAsState()
    val pendingDeleteRequest by viewModel.pendingSystemDeleteRequest.collectAsState()
    val statusMessage by viewModel.scannerStatusMessage.collectAsState()

    val selectedTrackIds = remember { mutableStateMapOf<String, Boolean>() }
    var trackPendingDeleteConfirmation by remember { mutableStateOf<Track?>(null) }
    var tracksPendingBatchDeleteConfirmation by remember { mutableStateOf<List<Track>>(emptyList()) }
    val selectedTracks = remember(duplicateGroups, selectedTrackIds.toMap()) {
        duplicateGroups.flatMap { it.tracks }
            .filter { selectedTrackIds[it.id] == true }
            .distinctBy { it.id }
    }

    val systemDeleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onSystemDeleteResult(result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(pendingDeleteRequest) {
        val pending = pendingDeleteRequest ?: return@LaunchedEffect
        systemDeleteLauncher.launch(IntentSenderRequest.Builder(pending.first).build())
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("duplicate_songs_screen")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                NeoBrutalIconButton(
                    onClick = onBack,
                    size = 48.dp,
                    cornerRadius = 5.dp,
                    modifier = Modifier.testTag("duplicates_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.neoBrutal.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Duplicate Songs",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    val extraCopies = duplicateGroups.sumOf { (it.tracks.size - 1).coerceAtLeast(0) }
                    Text(
                        text = "${duplicateGroups.size} group(s) • $extraCopies redundant file(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            IconButton(
                onClick = { viewModel.rescanDeviceStorage() },
                modifier = Modifier.testTag("duplicates_rescan_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Rescan",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        statusMessage?.let { msg ->
            LiquidGlassCard(
                shape = RoundedCornerShape(5.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { viewModel.clearScannerStatusMessage() }) {
                        Text("OK", fontSize = 12.sp)
                    }
                }
            }
        }

        if (selectedTracks.isNotEmpty()) {
            LiquidGlassCard(
                shape = RoundedCornerShape(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .testTag("duplicates_batch_action_bar")
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedTracks.size} selected",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(onClick = { selectedTrackIds.clear() }) {
                            Text("Clear", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.removeDuplicatesFromLibrary(selectedTracks)
                                selectedTrackIds.clear()
                            },
                            modifier = Modifier.weight(1f).testTag("batch_remove_duplicates_btn")
                        ) {
                            Text("Remove Selected", fontSize = 11.5.sp, maxLines = 1)
                        }
                        Button(
                            onClick = { tracksPendingBatchDeleteConfirmation = selectedTracks },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            modifier = Modifier.weight(1f).testTag("batch_delete_duplicates_btn")
                        ) {
                            Text("Delete Files", fontSize = 11.5.sp, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (duplicateGroups.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "No Duplicate Songs Detected",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "SONIQ checked file hashes, audio fingerprints, cross-format copies, and metadata.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.rescanDeviceStorage() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan Library Now")
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(duplicateGroups, key = { it.groupId }) { group ->
                    DuplicateGroupCard(
                        group = group,
                        selectedMap = selectedTrackIds,
                        onKeepHighestQuality = { viewModel.keepHighestQualityForGroup(group) },
                        onIgnoreMatch = { viewModel.ignoreDuplicateGroup(group) },
                        onKeepThisVersion = { track -> viewModel.keepDuplicateVersion(group, track) },
                        onMergeMetadata = { track -> viewModel.mergeDuplicateMetadata(group, track) },
                        onRemoveFromLibrary = { track ->
                            selectedTrackIds.remove(track.id)
                            viewModel.removeDuplicateFromLibrary(track)
                        },
                        onRequestDeleteFile = { track -> trackPendingDeleteConfirmation = track },
                        onPlayTrack = { track -> viewModel.playSingleTrack(track) }
                    )
                }
            }
        }
    }

    // Explicit User Confirmation Dialog before physical file deletion
    trackPendingDeleteConfirmation?.let { track ->
        AlertDialog(
            onDismissRequest = { trackPendingDeleteConfirmation = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Delete Audio File?", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "Permanently delete '${track.title}' (${track.fileFormat}, ${formatSizeMb(track.fileSizeBytes)}) from your device storage?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = track.localFilePath ?: track.audioUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.requestDeleteAudioFile(track)
                        trackPendingDeleteConfirmation = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    modifier = Modifier.testTag("confirm_delete_duplicate_file_btn")
                ) {
                    Text("Delete File", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { trackPendingDeleteConfirmation = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (tracksPendingBatchDeleteConfirmation.isNotEmpty()) {
        val batchTracks = tracksPendingBatchDeleteConfirmation
        AlertDialog(
            onDismissRequest = { tracksPendingBatchDeleteConfirmation = emptyList() },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Delete ${batchTracks.size} Audio Files?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Permanently delete ${batchTracks.size} selected audio file(s) from your device storage?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.requestDeleteAudioFiles(batchTracks)
                        batchTracks.forEach { selectedTrackIds.remove(it.id) }
                        tracksPendingBatchDeleteConfirmation = emptyList()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    modifier = Modifier.testTag("confirm_batch_delete_duplicates_btn")
                ) {
                    Text("Delete All", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { tracksPendingBatchDeleteConfirmation = emptyList() }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DuplicateGroupCard(
    group: DuplicateGroup,
    selectedMap: MutableMap<String, Boolean>,
    onKeepHighestQuality: () -> Unit,
    onIgnoreMatch: () -> Unit,
    onKeepThisVersion: (Track) -> Unit,
    onMergeMetadata: (Track) -> Unit,
    onRemoveFromLibrary: (Track) -> Unit,
    onRequestDeleteFile: (Track) -> Unit,
    onPlayTrack: (Track) -> Unit
) {
    LiquidGlassCard(shape = RoundedCornerShape(5.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Group Header & Confidence
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = group.matchType.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${group.confidencePercent}% Match",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = group.matchDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Group Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onKeepHighestQuality,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f).testTag("keep_highest_${group.groupId}")
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Keep Best Quality", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onIgnoreMatch,
                    modifier = Modifier.testTag("ignore_match_${group.groupId}")
                ) {
                    Text("Ignore Match", fontSize = 11.5.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Track Comparison List
            group.tracks.forEach { track ->
                val isRecommended = track.id == group.recommendedTrackId
                val isChecked = selectedMap[track.id] ?: false

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            if (isRecommended) Color(0xFF10B981).copy(alpha = 0.10f)
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                        )
                        .border(
                            width = if (isRecommended) 1.5.dp else 1.dp,
                            color = if (isRecommended) Color(0xFF10B981).copy(alpha = 0.6f)
                            else MaterialTheme.neoBrutal.border.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(5.dp)
                        )
                        .padding(12.dp)
                ) {
                    if (isRecommended) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF10B981))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "RECOMMENDED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = group.recommendationReasons.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (MaterialTheme.neoBrutal.isDark) Color(0xFF34D399) else Color(0xFF047857),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked -> selectedMap[track.id] = checked }
                        )
                        SoniqArtworkImage(
                            model = track.coverUrl,
                            contentDescription = track.title,
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(4.dp)),
                            shape = RoundedCornerShape(4.dp),
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${track.artist} • ${track.album}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = { onPlayTrack(track) }) {
                            Text("Play", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Audio specs & path
                    val mins = (track.durationMs / 1000L) / 60L
                    val secs = (track.durationMs / 1000L) % 60L
                    val durText = String.format(Locale.getDefault(), "%d:%02d", mins, secs)
                    val srText = "${track.sampleRateHz / 1000}kHz"
                    Text(
                        text = "${track.fileFormat} • ${track.bitrateKbps} kbps • $srText/${track.bitDepth}bit • $durText • ${formatSizeMb(track.fileSizeBytes)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = track.localFilePath ?: track.folderPath.ifBlank { track.audioUrl },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Individual Actions: Keep This Version / Merge / Remove from Library / Delete File
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onKeepThisVersion(track) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Keep Only", fontSize = 11.sp, maxLines = 1)
                        }
                        IconButton(
                            onClick = { onMergeMetadata(track) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MergeType,
                                contentDescription = "Merge metadata into this track",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { onRemoveFromLibrary(track) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VisibilityOff,
                                contentDescription = "Remove from library only",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { onRequestDeleteFile(track) },
                            modifier = Modifier.size(48.dp).testTag("delete_dup_${track.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete file from storage",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatSizeMb(bytes: Long): String {
    if (bytes <= 0L) return "Unknown size"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.getDefault(), "%.1f MB", mb)
    else "${bytes / 1024} KB"
}
