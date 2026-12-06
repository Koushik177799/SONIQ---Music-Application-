package com.example.ui.screens.settings

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.audio.DeviceCompatibilityManager
import com.example.data.service.MusicPlaybackService
import com.example.data.model.ArtworkStyle
import com.example.data.model.LyricsAlignment
import com.example.data.model.LyricsFontWeight
import com.example.data.model.LyricsHighlightColor
import com.example.data.model.NavTabId
import com.example.data.model.PlayerLayout
import com.example.data.model.UiInterfaceStyle
import com.example.data.model.UpdateCheckState
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalColorWheelSwatch
import com.example.ui.components.NeoBrutalFilterChip
import com.example.ui.components.NeoBrutalPillBadge
import com.example.ui.theme.AccentColorTheme
import com.example.ui.theme.BackgroundThemeMode
import com.example.ui.theme.SoniqThemeEngine
import com.example.ui.theme.ThemePaletteOption
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.MainNavDestination
import com.example.ui.viewmodel.SoniqSubScreen
import com.example.ui.viewmodel.SoniqViewModel
import com.example.util.AppIconVariant

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SoniqViewModel,
    modifier: Modifier = Modifier
) {
    val neo = MaterialTheme.neoBrutal
    val settings by viewModel.playerSettings.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val duplicateGroups by viewModel.duplicateGroups.collectAsState()
    val excludedFiles by viewModel.excludedAudioFiles.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboardManager = LocalClipboardManager.current
    val mediaDiagnostics by MusicPlaybackService.diagnosticsState.collectAsState()
    var compatRefreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                compatRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val deviceCompatibility = remember(playbackState.audioOutputDevice, compatRefreshTick, mediaDiagnostics.lastUpdatedTimestampMs) {
        DeviceCompatibilityManager.inspectDevice(context)
    }
    var diagnosticsCopied by remember { mutableStateOf(false) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.scanCustomFolder(uri)
        }
    }

    var expandLyricsCard by remember { mutableStateOf(false) }
    var showCustomizeTabsDialog by remember { mutableStateOf(false) }
    var showPaletteEditorDialog by remember { mutableStateOf(false) }
    var showCustomHexDialog by remember { mutableStateOf(false) }
    var customHexInput by remember(settings.customAccentHex) { mutableStateOf(settings.customAccentHex) }
    var showCustomBgDialog by remember { mutableStateOf(false) }
    var customBgInput by remember(settings.customBgHex) { mutableStateOf(settings.customBgHex) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackTextInput by remember { mutableStateOf("") }
    var showReportBugDialog by remember { mutableStateOf(false) }
    var bugTextInput by remember { mutableStateOf("") }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .testTag("settings_screen")
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // ── Top Pink "Settings" Pill Badge matching Reference #6 ───────────────
        NeoBrutalPillBadge(
            text = "Settings",
            backgroundColor = neo.pink,
            textColor = neo.onPink,
            fontSize = 20,
            horizontalPadding = 20.dp,
            verticalPadding = 10.dp,
            modifier = Modifier.testTag("settings_title_badge")
        )

        Spacer(modifier = Modifier.height(18.dp))

        // ── APPEARANCE Section Header ─────────────────────────────────────────
        Text(
            text = "APPEARANCE",
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                fontSize = 13.sp
            ),
            color = neo.sectionHeaderAccent
        )

        Spacer(modifier = Modifier.height(10.dp))

        // ── Quick Light / Dark / AMOLED Mode Switch Card ───────────────────────
        NeoBrutalCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_dark_mode_card"),
            cornerRadius = 20.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (neo.isDark) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = null,
                            tint = neo.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Dark Mode",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                            Text(
                                text = if (neo.isDark) "High-contrast black theme active" else "Clean bright white theme active",
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary
                            )
                        }
                    }
                    Switch(
                        checked = neo.isDark,
                        onCheckedChange = { viewModel.toggleDarkMode(it) },
                        modifier = Modifier.testTag("settings_dark_mode_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = neo.onPink,
                            checkedTrackColor = neo.pink,
                            uncheckedThumbColor = neo.textSecondary,
                            uncheckedTrackColor = neo.background
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeoBrutalFilterChip(
                        label = "Light",
                        isSelected = !neo.isDark,
                        selectedBackgroundColor = neo.yellow,
                        selectedTextColor = neo.onYellow,
                        onClick = { viewModel.updateBackgroundTheme(BackgroundThemeMode.LIGHT) },
                        modifier = Modifier.testTag("appearance_light_chip")
                    )
                    NeoBrutalFilterChip(
                        label = "Dark",
                        isSelected = neo.isDark && settings.bgTheme != BackgroundThemeMode.AMOLED_BLACK,
                        selectedBackgroundColor = neo.pink,
                        selectedTextColor = neo.onPink,
                        onClick = { viewModel.updateBackgroundTheme(BackgroundThemeMode.DARK) },
                        modifier = Modifier.testTag("appearance_dark_chip")
                    )
                    NeoBrutalFilterChip(
                        label = "AMOLED",
                        isSelected = settings.bgTheme == BackgroundThemeMode.AMOLED_BLACK,
                        selectedBackgroundColor = neo.cyan,
                        selectedTextColor = neo.onCyan,
                        onClick = { viewModel.updateBackgroundTheme(BackgroundThemeMode.AMOLED_BLACK) },
                        modifier = Modifier.testTag("appearance_amoled_chip")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ── Theme Palette Card with 7 Color Wheel Swatches (Reference #6) ──────
        NeoBrutalCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = neo.textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Theme Palette",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary
                        )
                        Text(
                            text = "Selected: ${settings.themePalette.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = neo.textSecondary
                        )
                    }
                }

                HorizontalDivider(thickness = 1.5.dp, color = neo.border)

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ThemePaletteOption.entries.forEach { palette ->
                        NeoBrutalColorWheelSwatch(
                            palette = palette,
                            isSelected = settings.themePalette == palette,
                            onClick = { viewModel.updateThemePalette(palette) },
                            size = 46.dp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Tap My Palette to open the editor with a live preview.",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = neo.textPrimary.copy(alpha = 0.8f),
            modifier = Modifier
                .clickable { showPaletteEditorDialog = true }
                .padding(vertical = 4.dp)
                .testTag("my_palette_editor_btn")
        )

        Spacer(modifier = Modifier.height(12.dp))

        // ── Lyrics Card with Pink Indicator Dot (Reference #6) ─────────────────
        NeoBrutalCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_lyrics_card"),
            cornerRadius = 20.dp,
            onClick = { expandLyricsCard = !expandLyricsCard }
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lyrics,
                        contentDescription = null,
                        tint = neo.textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lyrics",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary
                        )
                        Text(
                            text = "Highlight style • ${settings.lyricsSettings.highlightColor.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = neo.textSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(settings.lyricsSettings.highlightColor.colorHex))
                            .border(2.dp, neo.border, CircleShape)
                    )
                }

                AnimatedVisibility(visible = expandLyricsCard) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, bottom = 16.dp)
                    ) {
                        HorizontalDivider(thickness = 1.5.dp, color = neo.border)
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Font Size", fontWeight = FontWeight.Bold, color = neo.textPrimary)
                            Text(
                                "${settings.lyricsSettings.fontSizeSp.toInt()} sp",
                                fontWeight = FontWeight.Bold,
                                color = neo.pink
                            )
                        }
                        Slider(
                            value = settings.lyricsSettings.fontSizeSp,
                            onValueChange = { s -> viewModel.updateLyricsSettings { it.copy(fontSizeSp = s) } },
                            valueRange = 14f..36f,
                            colors = SliderDefaults.colors(
                                thumbColor = neo.pink,
                                activeTrackColor = neo.pink
                            ),
                            modifier = Modifier.testTag("lyrics_fontsize_slider")
                        )

                        Text("Text Alignment", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LyricsAlignment.entries.forEach { align ->
                                val isSel = settings.lyricsSettings.alignment == align
                                NeoBrutalFilterChip(
                                    label = align.displayName,
                                    isSelected = isSel,
                                    selectedBackgroundColor = neo.pink,
                                    selectedTextColor = neo.onPink,
                                    onClick = { viewModel.updateLyricsSettings { it.copy(alignment = align) } }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Font Weight", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LyricsFontWeight.entries.forEach { weight ->
                                val isSel = settings.lyricsSettings.fontWeight == weight
                                NeoBrutalFilterChip(
                                    label = weight.displayName,
                                    isSelected = isSel,
                                    selectedBackgroundColor = neo.yellow,
                                    selectedTextColor = neo.onYellow,
                                    onClick = { viewModel.updateLyricsSettings { it.copy(fontWeight = weight) } }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Highlight Color", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LyricsHighlightColor.entries.forEach { colorMode ->
                                val isSel = settings.lyricsSettings.highlightColor == colorMode
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(colorMode.colorHex))
                                        .border(if (isSel) 3.dp else 1.5.dp, neo.border, CircleShape)
                                        .clickable {
                                            viewModel.updateLyricsSettings { it.copy(highlightColor = colorMode) }
                                        }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        SettingSwitchRow(
                            title = "Word-by-Word Karaoke",
                            subtitle = "Animate individual singing words for timed LRC tracks",
                            checked = settings.lyricsSettings.isWordByWordKaraokeEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.updateLyricsSettings { it.copy(isWordByWordKaraokeEnabled = enabled) }
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ── Navigation Tabs Card + Yellow "CUSTOMIZE TABS" Button (Reference #6)
        NeoBrutalCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                        contentDescription = null,
                        tint = neo.textPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Navigation Tabs",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary
                        )
                        Text(
                            text = "Reorder & hide tabs",
                            style = MaterialTheme.typography.bodySmall,
                            color = neo.textSecondary
                        )
                    }
                }

                HorizontalDivider(thickness = 1.5.dp, color = neo.border)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    NeoBrutalCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customize_tabs_btn"),
                        backgroundColor = neo.yellow,
                        cornerRadius = 14.dp,
                        shadowOffsetX = 2.dp,
                        shadowOffsetY = 3.dp,
                        onClick = { showCustomizeTabsDialog = true }
                    ) {
                        Text(
                            text = "CUSTOMIZE TABS",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = neo.onYellow,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(vertical = 13.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // ── LIBRARY & SMART MUSIC SCANNER ──────────────────────────────────────
        SettingsNeoSectionLabel("LIBRARY & SCANNER")

        NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NeoBrutalCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_smart_scanner_btn"),
                    backgroundColor = neo.yellow.copy(alpha = 0.35f),
                    cornerRadius = 14.dp,
                    shadowOffsetX = 2.dp,
                    shadowOffsetY = 3.dp,
                    onClick = { viewModel.openSubScreen(SoniqSubScreen.SMART_SCANNER_SETTINGS) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Smart Music Scanner",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                            Text(
                                text = if (settings.smartScannerSettings.isSmartScannerEnabled) {
                                    "Active • Min ${settings.smartScannerSettings.minDurationSeconds}s • Exclude tones & duplicates"
                                } else {
                                    "Disabled • Scanning all supported audio files"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Smart Scanner", tint = neo.textPrimary)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeoBrutalCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_duplicate_songs_btn"),
                        cornerRadius = 14.dp,
                        shadowOffsetX = 2.dp,
                        shadowOffsetY = 3.dp,
                        onClick = { viewModel.openSubScreen(SoniqSubScreen.DUPLICATE_SONGS) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Duplicates", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary, fontSize = 14.sp)
                            Text("${duplicateGroups.size} group(s)", style = MaterialTheme.typography.labelSmall, color = neo.pink, fontWeight = FontWeight.Bold)
                        }
                    }

                    NeoBrutalCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_excluded_files_btn"),
                        cornerRadius = 14.dp,
                        shadowOffsetX = 2.dp,
                        shadowOffsetY = 3.dp,
                        onClick = { viewModel.openSubScreen(SoniqSubScreen.EXCLUDED_FILES) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Excluded Files", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary, fontSize = 14.sp)
                            Text("${excludedFiles.size} filtered", style = MaterialTheme.typography.labelSmall, color = neo.textSecondary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                NeoBrutalCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_song_order_btn"),
                    backgroundColor = neo.card,
                    cornerRadius = 14.dp,
                    shadowOffsetX = 2.dp,
                    shadowOffsetY = 3.dp,
                    onClick = { viewModel.openSubScreen(SoniqSubScreen.SONG_ORDER_MANAGEMENT) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Song Order Management",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                            Text(
                                text = "Home sort: ${settings.homeSortOption.displayName} • Drag & drop custom order",
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open Song Order Management",
                            tint = neo.textPrimary
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeoBrutalCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_rescan_btn"),
                        backgroundColor = neo.cyan,
                        cornerRadius = 14.dp,
                        shadowOffsetX = 2.dp,
                        shadowOffsetY = 3.dp,
                        onClick = { viewModel.rescanLocalLibrary() }
                    ) {
                        Text(
                            text = if (isScanning) "Scanning..." else "Rescan Storage",
                            fontWeight = FontWeight.ExtraBold,
                            color = neo.onCyan,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(vertical = 12.dp)
                        )
                    }

                    NeoBrutalCard(
                        modifier = Modifier.weight(1f),
                        backgroundColor = neo.card,
                        cornerRadius = 14.dp,
                        shadowOffsetX = 2.dp,
                        shadowOffsetY = 3.dp,
                        onClick = { folderPickerLauncher.launch(null) }
                    ) {
                        Text(
                            text = "Add Folder",
                            fontWeight = FontWeight.ExtraBold,
                            color = neo.textPrimary,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // ── AUDIO ENGINE & EQUALIZER ───────────────────────────────────────────
        SettingsNeoSectionLabel("AUDIO ENGINE & EQUALIZER")

        NeoBrutalCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            onClick = { viewModel.navigateTo(MainNavDestination.EQUALIZER) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(neo.cyan)
                            .border(1.8.dp, neo.border, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Equalizer, contentDescription = null, tint = neo.onCyan)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Equalizer & Spatial DSP", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary)
                        Text("10-band EQ, Bass Boost, Treble, Preamp", style = MaterialTheme.typography.bodySmall, color = neo.textSecondary)
                    }
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Equalizer", tint = neo.textPrimary)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Crossfade Duration", fontWeight = FontWeight.Bold, color = neo.textPrimary)
                    Text("${settings.crossfadeSeconds}s", fontWeight = FontWeight.ExtraBold, color = neo.pink)
                }
                Slider(
                    value = settings.crossfadeSeconds.toFloat(),
                    onValueChange = { viewModel.setCrossfadeSeconds(it.toInt()) },
                    valueRange = 0f..10f,
                    steps = 9,
                    colors = SliderDefaults.colors(thumbColor = neo.pink, activeTrackColor = neo.pink),
                    modifier = Modifier.testTag("crossfade_slider")
                )

                SettingSwitchRow(
                    title = "Gapless Playback",
                    subtitle = "Eliminate silent gaps between consecutive tracks",
                    checked = settings.isGaplessEnabled,
                    onCheckedChange = { viewModel.setGaplessEnabled(it) }
                )
                SettingSwitchRow(
                    title = "Volume Normalization",
                    subtitle = "Balance loudness across albums and files",
                    checked = settings.isVolumeNormalizationEnabled,
                    onCheckedChange = { viewModel.setVolumeNormalizationEnabled(it) }
                )
                SettingSwitchRow(
                    title = "ReplayGain Analysis",
                    subtitle = "Honor embedded ReplayGain tags during playback",
                    checked = settings.isReplayGainEnabled,
                    onCheckedChange = { viewModel.setReplayGainEnabled(it) }
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // ── PLAYER EXPERIENCE & APP ICONS ──────────────────────────────────────
        SettingsNeoSectionLabel("PLAYER & APP ICONS")

        NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Default Player View", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerLayout.entries.forEach { layout ->
                        NeoBrutalFilterChip(
                            label = layout.displayName,
                            isSelected = settings.playerLayout == layout,
                            selectedBackgroundColor = neo.yellow,
                            selectedTextColor = neo.onYellow,
                            onClick = { viewModel.updatePlayerLayout(layout) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Artwork Frame Style", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ArtworkStyle.entries.forEach { style ->
                        NeoBrutalFilterChip(
                            label = style.displayName,
                            isSelected = settings.artworkStyle == style,
                            selectedBackgroundColor = neo.pink,
                            selectedTextColor = neo.onPink,
                            onClick = { viewModel.updateArtworkStyle(style) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Launcher App Icon", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIconVariant.entries.forEach { variant ->
                        val isSelected = settings.appIcon.name == variant.name
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(84.dp)
                                .clickable { viewModel.applyAppIcon(variant) }
                                .testTag("app_icon_${variant.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(variant.backgroundBrush)
                                    .border(if (isSelected) 3.dp else 1.8.dp, if (isSelected) neo.pink else neo.border, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = variant.primaryColor, modifier = Modifier.size(30.dp))
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = variant.title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    fontSize = 10.sp
                                ),
                                color = if (isSelected) neo.pink else neo.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // ── AUTOMATIC SYSTEM MEDIA & ISLAND INTEGRATION ─────────────────────────
        SettingsNeoSectionLabel("DEVICE MEDIA & ORIGIN ISLAND DIAGNOSTICS")

        NeoBrutalCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("device_compatibility_card"),
            cornerRadius = 20.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Devices,
                            contentDescription = null,
                            tint = neo.pink,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "${deviceCompatibility.profile.manufacturer} ${deviceCompatibility.profile.model}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${deviceCompatibility.profile.osFlavorLabel} • Android ${deviceCompatibility.profile.androidRelease}",
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary
                            )
                        }
                    }
                    NeoBrutalPillBadge(
                        text = deviceCompatibility.profile.integrationType.capsuleFeatureName,
                        backgroundColor = if (deviceCompatibility.profile.isSystemIslandSupported) neo.cyan else neo.yellow,
                        textColor = if (deviceCompatibility.profile.isSystemIslandSupported) neo.onCyan else neo.onYellow,
                        fontSize = 10,
                        horizontalPadding = 10.dp,
                        verticalPadding = 5.dp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(thickness = 1.dp, color = neo.border.copy(alpha = 0.25f))
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = deviceCompatibility.profile.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = neo.textSecondary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(neo.background)
                        .border(1.2.dp, neo.border.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = deviceCompatibility.profile.thirdPartyIslandNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = neo.textPrimary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "LIVE SESSION TELEMETRY",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp),
                    color = neo.pink
                )
                Spacer(modifier = Modifier.height(6.dp))

                DiagnosticStatusLine(
                    label = "Audio Output Route",
                    value = playbackState.audioOutputDevice,
                    isHealthy = true
                )
                DiagnosticStatusLine(
                    label = "Media3 Foreground Service",
                    value = if (mediaDiagnostics.isForegroundServiceActive) "Active (${mediaDiagnostics.lastPlaybackStateLabel})"
                    else if (mediaDiagnostics.isServiceRunning) "Bound (${mediaDiagnostics.lastPlaybackStateLabel})"
                    else "Idle (starts on play)",
                    isHealthy = mediaDiagnostics.isForegroundServiceActive || mediaDiagnostics.isServiceRunning
                )
                DiagnosticStatusLine(
                    label = "Media3 MediaSession & Controls",
                    value = if (mediaDiagnostics.isMediaSessionActive) "Active (${mediaDiagnostics.advertisedCommandsSummary})"
                    else "Initializing on playback",
                    isHealthy = mediaDiagnostics.isMediaSessionActive
                )
                DiagnosticStatusLine(
                    label = "Track Metadata & Artwork",
                    value = if (mediaDiagnostics.isMetadataPublished) {
                        val artTag = when {
                            mediaDiagnostics.hasArtworkData && mediaDiagnostics.hasShareableArtworkUri -> "JPEG Bytes + FileProvider URI"
                            mediaDiagnostics.hasArtworkData -> "JPEG Bytes Attached"
                            mediaDiagnostics.hasShareableArtworkUri -> "FileProvider URI"
                            else -> "No Track Cover"
                        }
                        "Published ($artTag)"
                    } else {
                        "Pending first track"
                    },
                    isHealthy = mediaDiagnostics.isMetadataPublished
                )

                val notifReady = deviceCompatibility.notificationsEnabled &&
                    deviceCompatibility.postNotificationsGranted &&
                    deviceCompatibility.isNotificationChannelEnabled
                DiagnosticStatusLine(
                    label = "Notification & Channel",
                    value = when {
                        !deviceCompatibility.postNotificationsGranted -> "POST_NOTIFICATIONS Denied"
                        !deviceCompatibility.notificationsEnabled -> "App Notifications Disabled"
                        !deviceCompatibility.isNotificationChannelEnabled -> "Playback Channel Muted"
                        else -> "Allowed (${mediaDiagnostics.notificationChannelId})"
                    },
                    isHealthy = notifReady
                )
                DiagnosticStatusLine(
                    label = "Background Battery Policy",
                    value = if (deviceCompatibility.isBatteryUnrestricted) "Unrestricted" else "Restricted (Recommended: Unrestricted)",
                    isHealthy = deviceCompatibility.isBatteryUnrestricted
                )

                if (!mediaDiagnostics.lastDiagnosticError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Last Error: ${mediaDiagnostics.lastDiagnosticError}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = neo.pink
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                deviceCompatibility.profile.setupSteps.forEachIndexed { idx, step ->
                    Text(
                        text = "${idx + 1}. $step",
                        style = MaterialTheme.typography.labelSmall,
                        color = neo.textPrimary.copy(alpha = 0.9f),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { DeviceCompatibilityManager.openSystemMediaNotificationSettings(context) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_os_media_settings_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = neo.yellow,
                            contentColor = neo.onYellow
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Notifications", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Button(
                        onClick = { DeviceCompatibilityManager.openBatteryOptimizationSettings(context) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_battery_settings_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = neo.cyan,
                            contentColor = neo.onCyan
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.BatteryAlert, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Battery", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        val report = DeviceCompatibilityManager.buildDiagnosticReport(deviceCompatibility, mediaDiagnostics)
                        clipboardManager.setText(AnnotatedString(report))
                        diagnosticsCopied = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("copy_diagnostics_report_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = if (diagnosticsCopied) Icons.Default.CheckCircle else Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = if (diagnosticsCopied) neo.cyan else neo.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (diagnosticsCopied) "Diagnostic Report Copied to Clipboard" else "Copy Diagnostic Report",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = neo.textPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // ── UPDATES & DEVELOPER INFORMATION ────────────────────────────────────
        SettingsNeoSectionLabel("UPDATES & DEVELOPER")

        NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SONIQ v2.0", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary)
                        Text("Stable Offline Release", style = MaterialTheme.typography.bodySmall, color = neo.textSecondary)
                    }
                    NeoBrutalPillBadge(
                        text = "Check Updates",
                        backgroundColor = neo.yellow,
                        textColor = neo.onYellow,
                        fontSize = 12,
                        cornerRadius = 10.dp,
                        horizontalPadding = 12.dp,
                        verticalPadding = 8.dp,
                        onClick = { viewModel.checkForUpdates(forceAvailable = false) },
                        modifier = Modifier.testTag("check_updates_btn")
                    )
                }

                when (val state = updateState) {
                    is UpdateCheckState.Checking -> {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = neo.pink, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Checking updates...", style = MaterialTheme.typography.bodySmall, color = neo.textPrimary)
                        }
                    }
                    is UpdateCheckState.Available -> {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("v${state.updateInfo.latestVersion} available", fontWeight = FontWeight.Bold, color = neo.pink)
                        Text(state.updateInfo.releaseNotes, style = MaterialTheme.typography.bodySmall, color = neo.textSecondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.downloadUpdate() },
                            colors = ButtonDefaults.buttonColors(containerColor = neo.cyan, contentColor = neo.onCyan),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download Update", fontWeight = FontWeight.Bold)
                        }
                    }
                    is UpdateCheckState.Downloading -> {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { state.progressPercent / 100f },
                            color = neo.pink,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is UpdateCheckState.ReadyToInstall -> {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.promptInstallUpdate() },
                            colors = ButtonDefaults.buttonColors(containerColor = neo.yellow, contentColor = neo.onYellow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Install Update", fontWeight = FontWeight.Bold)
                        }
                    }
                    is UpdateCheckState.UpToDate -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("You're on the latest version.", style = MaterialTheme.typography.bodySmall, color = neo.textSecondary)
                    }
                    else -> {}
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 1.5.dp, color = neo.border)
                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(neo.pink)
                            .border(2.dp, neo.border, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("K", fontWeight = FontWeight.Black, fontSize = 20.sp, color = neo.onPink)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("SONIQ Music Player", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary)
                        Text("Lead Developer: Koushik", style = MaterialTheme.typography.bodySmall, color = neo.textSecondary)
                        Text("travisbickle1779@gmail.com", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = neo.pink)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeoBrutalFilterChip(
                        label = "Email",
                        isSelected = true,
                        selectedBackgroundColor = neo.pink,
                        selectedTextColor = neo.onPink,
                        onClick = {
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:travisbickle1779@gmail.com?subject=${Uri.encode("SONIQ - Feedback")}")
                            }
                            try { context.startActivity(intent) } catch (_: Exception) {}
                        },
                        modifier = Modifier.weight(1f)
                    )
                    NeoBrutalFilterChip(
                        label = "Feedback",
                        isSelected = false,
                        selectedBackgroundColor = neo.yellow,
                        selectedTextColor = neo.onYellow,
                        onClick = { showFeedbackDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    NeoBrutalFilterChip(
                        label = "Bug",
                        isSelected = false,
                        selectedBackgroundColor = neo.yellow,
                        selectedTextColor = neo.onYellow,
                        onClick = { showReportBugDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPrivacyDialog = true }
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PrivacyTip, contentDescription = null, tint = neo.textSecondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("100% Offline Privacy Guarantee", style = MaterialTheme.typography.bodySmall, color = neo.textPrimary, fontWeight = FontWeight.SemiBold)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = neo.textSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(170.dp))
    }

    // ── Customize Navigation Tabs Dialog ───────────────────────────────────────
    if (showCustomizeTabsDialog) {
        var draftOrder by remember(settings.navTabOrder) {
            mutableStateOf(
                settings.navTabOrder.mapNotNull { runCatching { NavTabId.valueOf(it) }.getOrNull() }
                    .ifEmpty { NavTabId.entries.toList() }
            )
        }
        var draftHidden by remember(settings.hiddenNavTabs) {
            mutableStateOf(settings.hiddenNavTabs.filter { it != NavTabId.SETTINGS.name }.toSet())
        }

        AlertDialog(
            onDismissRequest = { showCustomizeTabsDialog = false },
            containerColor = neo.card,
            titleContentColor = neo.textPrimary,
            textContentColor = neo.textPrimary,
            title = { Text("Customize Navigation Tabs", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Reorder bottom bar tabs or hide optional tabs. Settings stays visible.",
                        style = MaterialTheme.typography.bodySmall,
                        color = neo.textSecondary
                    )
                    draftOrder.forEachIndexed { index, tabId ->
                        val isHidden = tabId.name in draftHidden
                        val canHide = tabId != NavTabId.SETTINGS
                        NeoBrutalCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = if (isHidden) neo.background else neo.card,
                            cornerRadius = 12.dp,
                            shadowOffsetX = 2.dp,
                            shadowOffsetY = 3.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tabId.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isHidden) neo.textSecondary else neo.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val list = draftOrder.toMutableList()
                                            val item = list.removeAt(index)
                                            list.add(index - 1, item)
                                            draftOrder = list
                                        }
                                    },
                                    enabled = index > 0
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", tint = neo.textPrimary)
                                }
                                IconButton(
                                    onClick = {
                                        if (index < draftOrder.lastIndex) {
                                            val list = draftOrder.toMutableList()
                                            val item = list.removeAt(index)
                                            list.add(index + 1, item)
                                            draftOrder = list
                                        }
                                    },
                                    enabled = index < draftOrder.lastIndex
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", tint = neo.textPrimary)
                                }
                                IconButton(
                                    onClick = {
                                        if (canHide) {
                                            draftHidden = if (isHidden) {
                                                draftHidden - tabId.name
                                            } else {
                                                draftHidden + tabId.name
                                            }
                                        }
                                    },
                                    enabled = canHide
                                ) {
                                    Icon(
                                        imageVector = if (isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (isHidden) "Show Tab" else "Hide Tab",
                                        tint = if (!canHide) neo.textSecondary else if (isHidden) neo.textSecondary else neo.pink
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateNavTabs(draftOrder.map { it.name }, draftHidden)
                        showCustomizeTabsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = neo.yellow, contentColor = neo.onYellow)
                ) {
                    Text("Save Tabs", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomizeTabsDialog = false }) {
                    Text("Cancel", color = neo.textSecondary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // ── My Palette & Custom Theme Editor Dialog ────────────────────────────────
    if (showPaletteEditorDialog) {
        AlertDialog(
            onDismissRequest = { showPaletteEditorDialog = false },
            containerColor = neo.card,
            titleContentColor = neo.textPrimary,
            textContentColor = neo.textPrimary,
            title = { Text("My Palette & Theme Editor", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Color Appearance", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeoBrutalFilterChip(
                            label = "Light",
                            isSelected = !settings.isDarkMode,
                            selectedBackgroundColor = neo.yellow,
                            selectedTextColor = neo.onYellow,
                            onClick = { viewModel.toggleDarkMode(false) },
                            modifier = Modifier.testTag("light_mode_btn")
                        )
                        NeoBrutalFilterChip(
                            label = "Dark",
                            isSelected = settings.isDarkMode,
                            selectedBackgroundColor = neo.pink,
                            selectedTextColor = neo.onPink,
                            onClick = { viewModel.toggleDarkMode(true) },
                            modifier = Modifier.testTag("dark_mode_btn")
                        )
                    }

                    Text("Interface Style", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UiInterfaceStyle.entries.forEach { style ->
                            NeoBrutalFilterChip(
                                label = style.displayName,
                                isSelected = settings.uiInterfaceStyle == style,
                                selectedBackgroundColor = neo.cyan,
                                selectedTextColor = neo.onCyan,
                                onClick = { viewModel.updateUiInterfaceStyle(style) },
                                modifier = Modifier.testTag("interface_style_${style.name.lowercase()}")
                            )
                        }
                    }

                    Text("Liquid Accent Colour", fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AccentColorTheme.entries.forEach { accent ->
                            val isSel = settings.accentTheme == accent
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(accent.primary)
                                    .border(if (isSel) 3.dp else 1.5.dp, neo.border, CircleShape)
                                    .clickable {
                                        if (accent == AccentColorTheme.CUSTOM) {
                                            showCustomHexDialog = true
                                        } else {
                                            viewModel.updateAccentTheme(accent)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSel) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = SoniqThemeEngine.accessibleForegroundOn(accent.primary),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text("Background Mode", fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BackgroundThemeMode.entries.forEach { mode ->
                            NeoBrutalFilterChip(
                                label = mode.displayName,
                                isSelected = settings.bgTheme == mode,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = {
                                    if (mode == BackgroundThemeMode.CUSTOM_THEME) {
                                        showCustomBgDialog = true
                                    } else {
                                        viewModel.updateBackgroundTheme(mode)
                                    }
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showPaletteEditorDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = neo.yellow, contentColor = neo.onYellow)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showCustomHexDialog) {
        AlertDialog(
            onDismissRequest = { showCustomHexDialog = false },
            containerColor = neo.card,
            title = { Text("Custom Accent HEX", fontWeight = FontWeight.Bold, color = neo.textPrimary) },
            text = {
                OutlinedTextField(
                    value = customHexInput,
                    onValueChange = { customHexInput = it },
                    label = { Text("Color Code (e.g. #F00078)") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateCustomAccentHex(customHexInput)
                        showCustomHexDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = neo.yellow, contentColor = neo.onYellow)
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomHexDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCustomBgDialog) {
        AlertDialog(
            onDismissRequest = { showCustomBgDialog = false },
            containerColor = neo.card,
            title = { Text("Custom Background HEX", fontWeight = FontWeight.Bold, color = neo.textPrimary) },
            text = {
                OutlinedTextField(
                    value = customBgInput,
                    onValueChange = { customBgInput = it },
                    label = { Text("Background Hex (e.g. #F7F7F7)") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateCustomBgHex(customBgInput)
                        showCustomBgDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = neo.yellow, contentColor = neo.onYellow)
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomBgDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showFeedbackDialog) {
        AlertDialog(
            onDismissRequest = { showFeedbackDialog = false },
            containerColor = neo.card,
            title = { Text("Send Feedback to Koushik", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary) },
            text = {
                OutlinedTextField(
                    value = feedbackTextInput,
                    onValueChange = { feedbackTextInput = it },
                    label = { Text("Your feedback") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:travisbickle1779@gmail.com?subject=${Uri.encode("SONIQ - Feedback")}&body=${Uri.encode(feedbackTextInput)}")
                        }
                        try { context.startActivity(intent) } catch (_: Exception) {}
                        feedbackTextInput = ""
                        showFeedbackDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = neo.yellow, contentColor = neo.onYellow)
                ) { Text("Send") }
            },
            dismissButton = {
                TextButton(onClick = { showFeedbackDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showReportBugDialog) {
        AlertDialog(
            onDismissRequest = { showReportBugDialog = false },
            containerColor = neo.card,
            title = { Text("Report a Bug", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary) },
            text = {
                OutlinedTextField(
                    value = bugTextInput,
                    onValueChange = { bugTextInput = it },
                    label = { Text("Bug description") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:travisbickle1779@gmail.com?subject=${Uri.encode("SONIQ - Bug Report")}&body=${Uri.encode(bugTextInput)}")
                        }
                        try { context.startActivity(intent) } catch (_: Exception) {}
                        bugTextInput = ""
                        showReportBugDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = neo.yellow, contentColor = neo.onYellow)
                ) { Text("Send") }
            },
            dismissButton = {
                TextButton(onClick = { showReportBugDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = neo.card,
            title = { Text("100% Offline Privacy", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary) },
            text = {
                Text(
                    text = "SONIQ operates 100% offline. Your local music files, metadata, artwork, and lyrics never leave your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = neo.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = { showPrivacyDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = neo.yellow, contentColor = neo.onYellow)
                ) { Text("OK") }
            }
        )
    }
}

@Composable
private fun SettingsNeoSectionLabel(text: String) {
    val neo = MaterialTheme.neoBrutal
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            fontSize = 13.sp
        ),
        color = neo.sectionHeaderAccent,
        modifier = Modifier.padding(bottom = 10.dp)
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 14.sp)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = neo.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = neo.onPink,
                checkedTrackColor = neo.pink,
                uncheckedThumbColor = neo.textSecondary,
                uncheckedTrackColor = neo.background
            )
        )
    }
}

@Composable
private fun DiagnosticStatusLine(
    label: String,
    value: String,
    isHealthy: Boolean
) {
    val neo = MaterialTheme.neoBrutal
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(0.48f).padding(end = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isHealthy) neo.cyan else neo.pink)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = neo.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = neo.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.52f)
        )
    }
}

