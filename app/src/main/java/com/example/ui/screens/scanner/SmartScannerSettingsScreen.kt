package com.example.ui.screens.scanner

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DurationPreset
import com.example.data.model.ScanReport
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NeoBrutalIconButton
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.MainNavDestination
import com.example.ui.viewmodel.SoniqSubScreen
import com.example.ui.viewmodel.SoniqViewModel

@Composable
fun SmartScannerSettingsScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val settings by viewModel.playerSettings.collectAsState()
    val scanner = settings.smartScannerSettings
    val scanProgress by viewModel.scanProgress.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val latestReport by viewModel.latestScanReport.collectAsState()
    val excludedFiles by viewModel.excludedAudioFiles.collectAsState()
    val duplicateGroups by viewModel.duplicateGroups.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val statusMessage by viewModel.scannerStatusMessage.collectAsState()

    var showCustomDurationDialog by remember { mutableStateOf(false) }
    var customMinSecInput by remember(scanner.minDurationSeconds) {
        mutableStateOf(scanner.minDurationSeconds.toString())
    }

    var showCustomMaxDurationDialog by remember { mutableStateOf(false) }
    var customMaxMinInput by remember(scanner.maxDurationSeconds) {
        mutableStateOf((scanner.maxDurationSeconds / 60).takeIf { it > 0 }?.toString() ?: "")
    }

    var showExcludeFolderPickerDialog by remember { mutableStateOf(false) }
    var manualExcludePathInput by remember { mutableStateOf("") }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.scanCustomFolder(uri)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .testTag("smart_scanner_settings_screen")
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                NeoBrutalIconButton(
                    onClick = onBack,
                    size = 48.dp,
                    cornerRadius = 5.dp,
                    modifier = Modifier.testTag("smart_scanner_back_btn")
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
                        text = "Smart Music Scanner",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Filter non-music tones & detect duplicates",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = { viewModel.rescanDeviceStorage() },
                enabled = !isScanning,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(5.dp),
                modifier = Modifier.testTag("smart_scanner_scan_now_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isScanning) "Scanning" else "Scan", fontWeight = FontWeight.Bold)
            }
        }

        statusMessage?.let { msg ->
            Spacer(modifier = Modifier.height(10.dp))
            LiquidGlassCard(shape = RoundedCornerShape(5.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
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

        // Live Scan Progress Card
        AnimatedVisibility(visible = scanProgress.isScanning || isScanning) {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                LiquidGlassCard(shape = RoundedCornerShape(5.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = scanProgress.phase,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (scanProgress.totalCount > 0) {
                                Text(
                                    text = "${scanProgress.processedCount} / ${scanProgress.totalCount}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (scanProgress.totalCount > 0) {
                            LinearProgressIndicator(
                                progress = {
                                    (scanProgress.processedCount.toFloat() / scanProgress.totalCount.toFloat())
                                        .coerceIn(0f, 1f)
                                },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (scanProgress.currentFileName.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = scanProgress.currentFileName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 1. SCAN REPORT SUMMARY CARD
        ScannerReportCard(
            report = latestReport,
            excludedCount = excludedFiles.size,
            duplicateGroupCount = duplicateGroups.size,
            onScanAgain = { viewModel.rescanDeviceStorage() },
            onViewMusic = { viewModel.navigateTo(MainNavDestination.LIBRARY) },
            onViewExcluded = { viewModel.openSubScreen(SoniqSubScreen.EXCLUDED_FILES) },
            onViewDuplicates = { viewModel.openSubScreen(SoniqSubScreen.DUPLICATE_SONGS) }
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 2. AUTOMATIC AUDIO FILTERING RULES
        ScannerSectionTitle(title = "Audio Classification Rules", icon = Icons.Default.AutoAwesome)
        LiquidGlassCard(shape = RoundedCornerShape(5.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                ScannerSwitchRow(
                    title = "Enable Smart Music Scanner",
                    subtitle = "Automatically classify & exclude non-music system audio",
                    checked = scanner.isSmartScannerEnabled,
                    testTag = "switch_smart_scanner_enabled",
                    onCheckedChange = { enabled ->
                        viewModel.updateSmartScannerSettings { it.copy(isSmartScannerEnabled = enabled) }
                    }
                )
                ScannerSwitchRow(
                    title = "Scan Music Only",
                    subtitle = "Prioritize genuine music tracks using MediaStore & folder signals",
                    checked = scanner.scanMusicOnly,
                    enabled = scanner.isSmartScannerEnabled,
                    testTag = "switch_scan_music_only",
                    onCheckedChange = { enabled ->
                        viewModel.updateSmartScannerSettings { it.copy(scanMusicOnly = enabled) }
                    }
                )
                ScannerSwitchRow(
                    title = "Exclude Ringtones",
                    subtitle = "Skip phone ringtones & /Ringtones directories",
                    checked = scanner.excludeRingtones,
                    enabled = scanner.isSmartScannerEnabled,
                    testTag = "switch_exclude_ringtones",
                    onCheckedChange = { enabled ->
                        viewModel.updateSmartScannerSettings { it.copy(excludeRingtones = enabled) }
                    }
                )
                ScannerSwitchRow(
                    title = "Exclude Notification Sounds",
                    subtitle = "Skip message tones & /Notifications alerts",
                    checked = scanner.excludeNotifications,
                    enabled = scanner.isSmartScannerEnabled,
                    testTag = "switch_exclude_notifications",
                    onCheckedChange = { enabled ->
                        viewModel.updateSmartScannerSettings { it.copy(excludeNotifications = enabled) }
                    }
                )
                ScannerSwitchRow(
                    title = "Exclude Alarm Sounds",
                    subtitle = "Skip alarm chimes & /Alarms directories",
                    checked = scanner.excludeAlarms,
                    enabled = scanner.isSmartScannerEnabled,
                    testTag = "switch_exclude_alarms",
                    onCheckedChange = { enabled ->
                        viewModel.updateSmartScannerSettings { it.copy(excludeAlarms = enabled) }
                    }
                )
                ScannerSwitchRow(
                    title = "Exclude System Sounds",
                    subtitle = "Skip UI sound effects, camera shutter & boot audio",
                    checked = scanner.excludeSystemSounds,
                    enabled = scanner.isSmartScannerEnabled,
                    testTag = "switch_exclude_system_sounds",
                    onCheckedChange = { enabled ->
                        viewModel.updateSmartScannerSettings { it.copy(excludeSystemSounds = enabled) }
                    }
                )
                ScannerSwitchRow(
                    title = "Exclude Voice Recordings",
                    subtitle = "Skip voice memos, call recordings & WhatsApp voice notes",
                    checked = scanner.excludeVoiceRecordings,
                    enabled = scanner.isSmartScannerEnabled,
                    testTag = "switch_exclude_voice_recordings",
                    onCheckedChange = { enabled ->
                        viewModel.updateSmartScannerSettings { it.copy(excludeVoiceRecordings = enabled) }
                    }
                )
                ScannerSwitchRow(
                    title = "Exclude Audiobooks",
                    subtitle = "Skip spoken audiobooks from music queue",
                    checked = scanner.excludeAudiobooks,
                    enabled = scanner.isSmartScannerEnabled,
                    testTag = "switch_exclude_audiobooks",
                    onCheckedChange = { enabled ->
                        viewModel.updateSmartScannerSettings { it.copy(excludeAudiobooks = enabled) }
                    }
                )
                ScannerSwitchRow(
                    title = "Exclude Podcasts (Optional)",
                    subtitle = "Hide podcast episodes stored in Podcasts/ folders",
                    checked = scanner.excludePodcasts,
                    enabled = scanner.isSmartScannerEnabled,
                    testTag = "switch_exclude_podcasts",
                    onCheckedChange = { enabled ->
                        viewModel.updateSmartScannerSettings { it.copy(excludePodcasts = enabled) }
                    }
                )
                ScannerSwitchRow(
                    title = "Exclude Short Audio Clips",
                    subtitle = "Skip clips strictly shorter than minimum duration threshold",
                    checked = scanner.excludeShortClips,
                    enabled = scanner.isSmartScannerEnabled,
                    testTag = "switch_exclude_short_clips",
                    onCheckedChange = { enabled ->
                        viewModel.updateSmartScannerSettings { it.copy(excludeShortClips = enabled) }
                    }
                )
                ScannerSwitchRow(
                    title = "Exclude Duplicate Songs",
                    subtitle = "Keep only the highest-quality copy active in Library (still visible in Duplicates)",
                    checked = scanner.excludeDuplicates,
                    enabled = scanner.isSmartScannerEnabled,
                    testTag = "switch_exclude_duplicates",
                    onCheckedChange = { enabled ->
                        viewModel.updateSmartScannerSettings { it.copy(excludeDuplicates = enabled) }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 3. DURATION FILTERS (DEFAULT 20 SECONDS)
        ScannerSectionTitle(title = "Duration Thresholds", icon = Icons.Default.Timer)
        LiquidGlassCard(shape = RoundedCornerShape(5.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Minimum Song Duration",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Audio shorter than ${scanner.minDurationSeconds}s is excluded (${scanner.minDurationSeconds}s songs are kept)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${scanner.minDurationSeconds}s",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DurationPreset.entries.forEach { preset ->
                        val isSelected = if (preset == DurationPreset.CUSTOM) {
                            DurationPreset.entries.none { it.seconds == scanner.minDurationSeconds }
                        } else {
                            scanner.minDurationSeconds == preset.seconds
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (preset == DurationPreset.CUSTOM) {
                                    showCustomDurationDialog = true
                                } else {
                                    viewModel.updateSmartScannerSettings {
                                        it.copy(minDurationSeconds = preset.seconds)
                                    }
                                }
                            },
                            label = { Text(preset.label) },
                            modifier = Modifier.testTag("min_duration_chip_${preset.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Slider(
                    value = scanner.minDurationSeconds.toFloat().coerceIn(5f, 180f),
                    onValueChange = { value ->
                        viewModel.updateSmartScannerSettings(triggerRescan = false) {
                            it.copy(minDurationSeconds = value.toInt())
                        }
                    },
                    onValueChangeFinished = {
                        viewModel.rescanDeviceStorage()
                    },
                    valueRange = 5f..180f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("min_duration_slider")
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Maximum Song Duration",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (scanner.maxDurationSeconds <= 0) "No upper duration limit"
                            else "Tracks longer than ${scanner.maxDurationSeconds / 60}m excluded",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (scanner.maxDurationSeconds <= 0) "Unlimited" else "${scanner.maxDurationSeconds / 60}m",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                val maxPresets = listOf(0 to "Unlimited", 600 to "10 min", 900 to "15 min", 1800 to "30 min", 3600 to "60 min")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    maxPresets.forEach { (sec, label) ->
                        FilterChip(
                            selected = scanner.maxDurationSeconds == sec,
                            onClick = {
                                viewModel.updateSmartScannerSettings { it.copy(maxDurationSeconds = sec) }
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                    FilterChip(
                        selected = maxPresets.none { it.first == scanner.maxDurationSeconds },
                        onClick = { showCustomMaxDurationDialog = true },
                        label = { Text("Custom") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 4. FOLDER INCLUSION & EXCLUSION MANAGEMENT
        ScannerSectionTitle(title = "Music Folder Rules", icon = Icons.Default.FolderOpen)
        LiquidGlassCard(shape = RoundedCornerShape(5.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Select Music Folders (SAF)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Add custom folders to scan directly alongside device storage",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { folderPickerLauncher.launch(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("scanner_add_music_folder_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }

                if (scanner.includedFolderPaths.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    scanner.includedFolderPaths.forEach { folderUri ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = Uri.decode(folderUri).substringAfterLast(':').ifBlank { folderUri },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.rescanFolder(folderUri) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Rescan folder", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { viewModel.removeIncludedFolder(folderUri) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove folder", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Exclude Specific Folders",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Block folders from ever appearing in SONIQ Music Library",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showExcludeFolderPickerDialog = true },
                        modifier = Modifier.testTag("scanner_add_excluded_folder_btn")
                    ) {
                        Icon(Icons.Default.FolderOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Exclude")
                    }
                }

                if (scanner.excludedFolderPaths.isEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No custom excluded folders added yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Spacer(modifier = Modifier.height(10.dp))
                    scanner.excludedFolderPaths.forEach { path ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFEF4444).copy(alpha = 0.10f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Block,
                                contentDescription = null,
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = path,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.removeExcludedFolder(path) }) {
                                Text("Restore", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(140.dp))
    }

    // Custom Min Duration Dialog
    if (showCustomDurationDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDurationDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Custom Minimum Duration (Seconds)", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = customMinSecInput,
                    onValueChange = { customMinSecInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Minimum seconds (e.g. 20)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_min_duration_input")
                )
            },
            confirmButton = {
                Button(onClick = {
                    val secs = customMinSecInput.toIntOrNull()?.coerceIn(0, 600) ?: 20
                    viewModel.updateSmartScannerSettings { it.copy(minDurationSeconds = secs) }
                    showCustomDurationDialog = false
                }) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDurationDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Custom Max Duration Dialog
    if (showCustomMaxDurationDialog) {
        AlertDialog(
            onDismissRequest = { showCustomMaxDurationDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Custom Maximum Duration (Minutes)", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = customMaxMinInput,
                    onValueChange = { customMaxMinInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Max minutes (0 = Unlimited)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val mins = customMaxMinInput.toIntOrNull()?.coerceIn(0, 300) ?: 0
                    viewModel.updateSmartScannerSettings { it.copy(maxDurationSeconds = mins * 60) }
                    showCustomMaxDurationDialog = false
                }) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomMaxDurationDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Exclude Folder Picker Dialog
    if (showExcludeFolderPickerDialog) {
        AlertDialog(
            onDismissRequest = { showExcludeFolderPickerDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Exclude Folder", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = manualExcludePathInput,
                        onValueChange = { manualExcludePathInput = it },
                        label = { Text("Folder name or path (e.g. /storage/emulated/0/WhatsApp)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (folders.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Or pick a detected library folder:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        folders.forEach { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        viewModel.addExcludedFolder(folder.path)
                                        showExcludeFolderPickerDialog = false
                                    }
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(
                                        folder.path,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    "${folder.trackCount} songs",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (manualExcludePathInput.isNotBlank()) {
                        viewModel.addExcludedFolder(manualExcludePathInput)
                        manualExcludePathInput = ""
                    }
                    showExcludeFolderPickerDialog = false
                }) {
                    Text("Exclude")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExcludeFolderPickerDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ScannerReportCard(
    report: ScanReport?,
    excludedCount: Int,
    duplicateGroupCount: Int,
    onScanAgain: () -> Unit,
    onViewMusic: () -> Unit,
    onViewExcluded: () -> Unit,
    onViewDuplicates: () -> Unit
) {
    LiquidGlassCard(shape = RoundedCornerShape(5.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Scan Report",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (report != null && report.scanDurationMs > 0) {
                    Text(
                        text = "${report.scanDurationMs} ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val totalScanned = report?.totalFilesScanned ?: 0
            val musicFound = report?.genuineMusicFound ?: 0

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReportStatTile(
                    label = "Files Scanned",
                    value = "$totalScanned",
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                ReportStatTile(
                    label = "Music Found",
                    value = "$musicFound",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                ReportStatTile(
                    label = "Duplicates",
                    value = "${report?.duplicatesDetected ?: duplicateGroupCount}",
                    accent = Color(0xFFF59E0B),
                    modifier = Modifier.weight(1f)
                )
            }

            if (report != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ReportLine("Ringtones Excluded", report.ringtonesExcluded)
                    ReportLine("Notifications Excluded", report.notificationsExcluded)
                    ReportLine("Alarms Excluded", report.alarmsExcluded)
                    ReportLine("System Sounds Excluded", report.systemSoundsExcluded)
                    ReportLine("Voice Recordings Excluded", report.voiceRecordingsExcluded)
                    ReportLine("Short Clips Excluded", report.shortClipsExcluded)
                    ReportLine("Excluded Folders", report.folderExcluded)
                    ReportLine("Unsupported Files", report.unsupportedFiles)
                    ReportLine("Missing Metadata", report.missingMetadataFiles)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onScanAgain,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f).testTag("report_scan_again_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scan Again", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onViewMusic,
                    modifier = Modifier.weight(1f).testTag("report_view_music_btn")
                ) {
                    Icon(Icons.Default.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View Music", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onViewExcluded,
                    modifier = Modifier.weight(1f).testTag("report_view_excluded_btn")
                ) {
                    Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Excluded ($excludedCount)", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onViewDuplicates,
                    modifier = Modifier.weight(1f).testTag("report_view_duplicates_btn")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Duplicates ($duplicateGroupCount)", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ReportStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ReportLine(label: String, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = "$count",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = if (count > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ScannerSectionTitle(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun ScannerSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}
