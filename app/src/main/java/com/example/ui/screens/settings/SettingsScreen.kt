package com.example.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AnimationPerformanceMode
import com.example.data.model.ArtworkStyle
import com.example.data.model.LyricsAlignment
import com.example.data.model.LyricsFontWeight
import com.example.data.model.LyricsHighlightColor
import com.example.data.model.NavTabId
import com.example.data.model.PlayerLayout
import com.example.data.model.RefreshRateOption
import com.example.data.model.UiInterfaceStyle
import com.example.data.model.UpdateCheckState
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalColorWheelSwatch
import com.example.ui.components.NeoBrutalFilterChip
import com.example.ui.components.NeoBrutalPillBadge
import com.example.ui.theme.AccentColorTheme
import com.example.ui.theme.AppTypographyOption
import com.example.ui.theme.BackgroundThemeMode
import com.example.ui.theme.LocalAnimationPerformanceMode
import com.example.ui.theme.SoniqThemeEngine
import com.example.ui.theme.ThemePaletteOption
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.MainNavDestination
import com.example.ui.viewmodel.SoniqSubScreen
import com.example.ui.viewmodel.SoniqViewModel
import com.example.util.AppIconVariant
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SoniqViewModel,
    modifier: Modifier = Modifier
) {
    val neo = MaterialTheme.neoBrutal
    val animMode = LocalAnimationPerformanceMode.current
    val settings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val latestScanReport by viewModel.latestScanReport.collectAsStateWithLifecycle()
    val excludedFiles by viewModel.excludedAudioFiles.collectAsStateWithLifecycle()
    val context = LocalContext.current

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
    var showCustomButtonDialog by remember { mutableStateOf(false) }
    var customButtonInput by remember(settings.customButtonHex) { mutableStateOf(settings.customButtonHex) }
    var showCustomIconDialog by remember { mutableStateOf(false) }
    var customIconInput by remember(settings.customIconHex) { mutableStateOf(settings.customIconHex) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackTextInput by remember { mutableStateOf("") }
    var showReportBugDialog by remember { mutableStateOf(false) }
    var bugTextInput by remember { mutableStateOf("") }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val duplicatesCount = latestScanReport?.duplicatesDetected ?: 0

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "settings_header_and_mode", contentType = "appearance_header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                // ── Top KOMI Red "SETTINGS" Header Badge ─────────────────────────────
                NeoBrutalPillBadge(
                    text = "SETTINGS",
                    backgroundColor = neo.buttonBg,
                    textColor = neo.onButtonBg,
                    fontSize = 19,
                    cornerRadius = 4.dp,
                    horizontalPadding = 16.dp,
                    verticalPadding = 8.dp,
                    modifier = Modifier.testTag("settings_title_badge")
                )

                Spacer(modifier = Modifier.height(10.dp))

        // ── 1. APPEARANCE Section Header ───────────────────────────────────────
        Text(
            text = "1. APPEARANCE",
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                fontSize = 13.sp
            ),
            color = neo.sectionHeaderAccent
        )

        Spacer(modifier = Modifier.height(10.dp))

        // ── Quick Light / Dark / AMOLED / Auto Mode Switch Card ──────────────────
        NeoBrutalCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_dark_mode_card"),
            cornerRadius = 5.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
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
                            tint = neo.iconPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Theme & Mode",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                            Text(
                                text = when (settings.bgTheme) {
                                    BackgroundThemeMode.SYSTEM_AUTO -> if (neo.isDark) "Auto System (Dark active)" else "Auto System (Cream active)"
                                    BackgroundThemeMode.AMOLED_BLACK -> "True AMOLED #000000 active"
                                    else -> if (neo.isDark) "High-contrast dark theme active" else "Warm cream KOMI theme active"
                                },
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
                            checkedThumbColor = neo.onButtonBg,
                            checkedTrackColor = neo.buttonBg,
                            uncheckedThumbColor = neo.textSecondary,
                            uncheckedTrackColor = neo.background
                        )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NeoBrutalFilterChip(
                        label = "Light",
                        isSelected = settings.bgTheme == BackgroundThemeMode.LIGHT || (!neo.isDark && settings.bgTheme != BackgroundThemeMode.SYSTEM_AUTO),
                        selectedBackgroundColor = neo.yellow,
                        selectedTextColor = neo.onYellow,
                        onClick = { viewModel.updateBackgroundTheme(BackgroundThemeMode.LIGHT) },
                        modifier = Modifier.testTag("appearance_light_chip")
                    )
                    NeoBrutalFilterChip(
                        label = "Dark",
                        isSelected = settings.bgTheme == BackgroundThemeMode.DARK,
                        selectedBackgroundColor = neo.buttonBg,
                        selectedTextColor = neo.onButtonBg,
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
                    NeoBrutalFilterChip(
                        label = "Auto",
                        isSelected = settings.bgTheme == BackgroundThemeMode.SYSTEM_AUTO,
                        selectedBackgroundColor = neo.buttonBg,
                        selectedTextColor = neo.onButtonBg,
                        onClick = { viewModel.updateBackgroundTheme(BackgroundThemeMode.SYSTEM_AUTO) },
                        modifier = Modifier.testTag("appearance_system_chip")
                    )
                }
            }
        }
            }
        }

        item(key = "settings_theme_palette", contentType = "palette_card") {
            // ── Theme Palette, Typography & Color Customization Card ───────────────
            NeoBrutalCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 5.dp
            ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = neo.iconPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Theme Palette & Style",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary
                        )
                        Text(
                            text = "Palette: ${settings.themePalette.displayName} • Font: ${settings.typographyOption.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = neo.textSecondary
                        )
                    }
                }

                HorizontalDivider(thickness = 1.5.dp, color = neo.border)

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThemePaletteOption.entries.forEach { palette ->
                        NeoBrutalColorWheelSwatch(
                            palette = palette,
                            isSelected = settings.themePalette == palette,
                            onClick = { viewModel.updateThemePalette(palette) },
                            size = 48.dp
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = neo.border.copy(alpha = 0.25f))

                // Typography Selector
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text(
                        text = "TYPOGRAPHY STYLE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.sectionHeaderAccent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppTypographyOption.entries.forEach { option ->
                            NeoBrutalFilterChip(
                                label = option.displayName,
                                isSelected = settings.typographyOption == option,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { viewModel.updateTypography(option) },
                                modifier = Modifier.testTag("typography_option_${option.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "BUTTON & ICON COLORS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.sectionHeaderAccent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeoBrutalFilterChip(
                            label = "Button Hex",
                            isSelected = settings.customButtonHex.isNotBlank(),
                            selectedBackgroundColor = neo.buttonBg,
                            selectedTextColor = neo.onButtonBg,
                            onClick = { showCustomButtonDialog = true },
                            modifier = Modifier.weight(1f).testTag("custom_button_color_btn")
                        )
                        NeoBrutalFilterChip(
                            label = "Icon Hex",
                            isSelected = settings.customIconHex.isNotBlank(),
                            selectedBackgroundColor = neo.cyan,
                            selectedTextColor = neo.onCyan,
                            onClick = { showCustomIconDialog = true },
                            modifier = Modifier.weight(1f).testTag("custom_icon_color_btn")
                        )
                        NeoBrutalFilterChip(
                            label = "Editor",
                            isSelected = false,
                            selectedBackgroundColor = neo.yellow,
                            selectedTextColor = neo.onYellow,
                            onClick = { showPaletteEditorDialog = true },
                            modifier = Modifier.weight(1f).testTag("my_palette_editor_btn")
                        )
                    }
                }
            }
        }
        }

        item(key = "settings_live_preview", contentType = "preview_card") {
            // ── Live Theme Preview Card ───────────────────────────────────────────
            NeoBrutalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_live_theme_preview"),
                backgroundColor = neo.background,
                cornerRadius = 5.dp
            ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "LIVE THEME PREVIEW",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    ),
                    color = neo.sectionHeaderAccent
                )
                Spacer(modifier = Modifier.height(8.dp))
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = neo.card,
                    cornerRadius = 4.dp,
                    shadowOffsetX = 2.dp,
                    shadowOffsetY = 3.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(neo.yellow)
                                    .border(1.8.dp, neo.border, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = neo.iconPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "SONIQ AUDIO SPEC",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = neo.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${settings.themePalette.displayName} • ${settings.typographyOption.displayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = neo.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        NeoBrutalCard(
                            modifier = Modifier.height(36.dp),
                            backgroundColor = neo.buttonBg,
                            cornerRadius = 4.dp,
                            shadowOffsetX = 2.dp,
                            shadowOffsetY = 2.dp,
                            onClick = { showPaletteEditorDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp).align(Alignment.Center),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = neo.onButtonBg, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PLAY", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = neo.onButtonBg)
                            }
                        }
                    }
                }
            }
        }
        }

        item(key = "settings_lyrics", contentType = "lyrics_card") {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                SettingsNeoSectionLabel("5. LYRICS")
            // ── Lyrics Card with Indicator Swatch & Auto-Display Lyrics Toggle ───────
            NeoBrutalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_lyrics_card"),
                cornerRadius = 5.dp,
                onClick = { expandLyricsCard = !expandLyricsCard }
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lyrics,
                            contentDescription = null,
                            tint = neo.iconPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lyrics",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                            Text(
                                text = "Highlight • ${settings.lyricsSettings.highlightColor.displayName}${if (settings.lyricsSettings.autoDisplayLyrics) " • Auto-show verified" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(settings.lyricsSettings.highlightColor.colorHex))
                                .border(2.dp, neo.border, RoundedCornerShape(4.dp))
                        )
                    }

                    AnimatedVisibility(
                        visible = expandLyricsCard,
                        enter = if (animMode == AnimationPerformanceMode.DISABLED_NON_ESSENTIAL) EnterTransition.None else fadeIn() + expandVertically(),
                        exit = if (animMode == AnimationPerformanceMode.DISABLED_NON_ESSENTIAL) ExitTransition.None else fadeOut() + shrinkVertically()
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                    ) {
                        HorizontalDivider(thickness = 1.5.dp, color = neo.border)
                        Spacer(modifier = Modifier.height(10.dp))

                        SettingSwitchRow(
                            title = "Auto-Display Verified Lyrics",
                            subtitle = "Automatically open Lyrics when a song has embedded or LRC lyrics",
                            checked = settings.lyricsSettings.autoDisplayLyrics,
                            onCheckedChange = { enabled ->
                                viewModel.updateLyricsSettings { it.copy(autoDisplayLyrics = enabled) }
                            },
                            switchModifier = Modifier.testTag("lyrics_auto_display_switch")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Font Size", fontWeight = FontWeight.Bold, color = neo.textPrimary)
                            Text(
                                "${settings.lyricsSettings.fontSizeSp.toInt()} sp",
                                fontWeight = FontWeight.Bold,
                                color = neo.buttonBg
                            )
                        }
                        Slider(
                            value = settings.lyricsSettings.fontSizeSp,
                            onValueChange = { s -> viewModel.updateLyricsSettings { it.copy(fontSizeSp = s) } },
                            valueRange = 14f..36f,
                            colors = SliderDefaults.colors(
                                thumbColor = neo.buttonBg,
                                activeTrackColor = neo.buttonBg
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
                                    selectedBackgroundColor = neo.buttonBg,
                                    selectedTextColor = neo.onButtonBg,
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
                                val isSel = settings.lyricsSettings.highlightColor == colorMode && settings.lyricsSettings.customActiveColorHex.isBlank()
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(colorMode.colorHex))
                                        .border(if (isSel) 3.dp else 1.5.dp, neo.border, RoundedCornerShape(4.dp))
                                        .clickable {
                                            viewModel.updateLyricsSettings {
                                                it.copy(highlightColor = colorMode, customActiveColorHex = "")
                                            }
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
            Spacer(modifier = Modifier.height(8.dp))
            NeoBrutalCard(
                modifier = Modifier.fillMaxWidth().testTag("settings_open_lyrics_studio_btn"),
                backgroundColor = neo.card,
                cornerRadius = neo.cornerRadius,
                onClick = { viewModel.openSubScreen(SoniqSubScreen.LYRICS_CUSTOMIZATION) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("OPEN FULL LYRICS STUDIO (FONTS, GLOW & MOTION)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary, modifier = Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Lyrics Studio", tint = neo.iconPrimary)
                }
            }
            }
        }

        // ── 2. THEME STUDIO & 3. HOME SCREEN & 4. MUSIC PLAYER STUDIO ENTRY HUB ──
        item(key = "settings_customization_studios_hub", contentType = "studio_hub") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SettingsNeoSectionLabel("2. THEME & FONT STUDIOS")
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_theme_studio_btn"),
                    backgroundColor = neo.yellow.copy(alpha = 0.30f),
                    cornerRadius = neo.cornerRadius,
                    onClick = { viewModel.openSubScreen(SoniqSubScreen.THEME_STUDIO) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Theme Studio (35 Themes & 14-Color Editor)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                            Text(
                                text = "Active: ${settings.appThemePreset.displayName} • Categories, HEX/RGB picker, Day/Night schedule",
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Theme Studio", tint = neo.iconPrimary)
                    }
                }

                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_font_studio_btn"),
                    backgroundColor = neo.cyan.copy(alpha = 0.22f),
                    cornerRadius = neo.cornerRadius,
                    onClick = { viewModel.openSubScreen(SoniqSubScreen.FONT_STUDIO) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Font Studio (24 Offline Fonts & Per-Role Type)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                            Text(
                                text = "Active: ${settings.fontStudioSettings.appWideFont.displayName} • Weight, scale, spacing & per-section fonts",
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Font Studio", tint = neo.iconPrimary)
                    }
                }

                SettingsNeoSectionLabel("3. HOME SCREEN")
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_home_cust_btn"),
                    cornerRadius = neo.cornerRadius,
                    onClick = { viewModel.openSubScreen(SoniqSubScreen.HOME_CUSTOMIZATION) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Home Screen Layout & Sections",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                            Text(
                                text = "${settings.homeCustomization.layoutMode.displayName} • ${settings.homeCustomization.songCardStyle.displayName} • Reorder & toggle shelves",
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Home Customization", tint = neo.iconPrimary)
                    }
                }

                SettingsNeoSectionLabel("4. MUSIC PLAYER")
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_player_cust_btn"),
                    cornerRadius = neo.cornerRadius,
                    onClick = { viewModel.openSubScreen(SoniqSubScreen.PLAYER_CUSTOMIZATION) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Music Player & Mini-Player Studio",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                            Text(
                                text = "${settings.playerCustomization.layoutStyle.displayName} • ${settings.playerCustomization.progressBarStyle.displayName} • Controls & backgrounds",
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Player Customization", tint = neo.iconPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_visualizer_studio_btn"),
                    backgroundColor = neo.cyan.copy(alpha = 0.16f),
                    cornerRadius = neo.cornerRadius,
                    onClick = { viewModel.openSubScreen(SoniqSubScreen.VISUALIZER_STUDIO) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Player Visualizer Studio (9 Engines)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                            Text(
                                text = "${settings.visualizerType.displayName} • ${settings.visualizerCustomization.position.displayName} • Colors, speed & sensitivity",
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Visualizer Studio", tint = neo.iconPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_gesture_studio_btn"),
                    backgroundColor = neo.yellow.copy(alpha = 0.20f),
                    cornerRadius = neo.cornerRadius,
                    onClick = { viewModel.openSubScreen(SoniqSubScreen.GESTURE_STUDIO) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Player Gesture Studio",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                            Text(
                                text = if (settings.gestureCustomization.gesturesEnabled) {
                                    "Swipe, double-tap & long-press artwork bindings"
                                } else "Player artwork gestures currently disabled",
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Gesture Studio", tint = neo.iconPrimary)
                    }
                }
            }
        }

        // ── 9. DISPLAY → REFRESH RATE & SCALING (Isolated from root Settings recompositions) ──
        item(key = "settings_display_refresh_rate", contentType = "display_refresh_rate") {
            SettingsRefreshRateHost(
                viewModel = viewModel,
                preferredRefreshRate = settings.preferredRefreshRate,
                interfaceScaleName = settings.displayCustomization.interfaceScaleMode.displayName
            )
        }

        // ── 8. ANIMATIONS & 10. PERFORMANCE → REAL-TIME FRAME MONITOR (Isolated 1Hz leaf) ──
        item(key = "settings_performance_animations", contentType = "performance_card") {
            SettingsPerformanceAndAnimationsHost(
                viewModel = viewModel,
                animationPerformanceMode = settings.animationPerformanceMode
            )
        }

        item(key = "settings_nav_tabs", contentType = "nav_tabs_card") {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                SettingsNeoSectionLabel("6. NAVIGATION")
            // ── Navigation Tabs Card + Yellow "CUSTOMIZE TABS" Button ───────────────
            NeoBrutalCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 5.dp
            ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                        contentDescription = null,
                        tint = neo.iconPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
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
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    NeoBrutalCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customize_tabs_btn"),
                        backgroundColor = neo.yellow,
                        cornerRadius = 4.dp,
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
                                .padding(vertical = 12.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                ) {
                    NeoBrutalCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_nav_studio_btn"),
                        backgroundColor = neo.background,
                        cornerRadius = neo.cornerRadius,
                        onClick = { viewModel.openSubScreen(SoniqSubScreen.NAV_CUSTOMIZATION) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "NAVIGATION STUDIO (${settings.navCustomization.layoutMode.displayName.uppercase()} • LABELS & COLORS)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Navigation Studio", tint = neo.iconPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
            }
        }

        item(key = "settings_library_scanner", contentType = "library_scanner_card") {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                // ── 12. MUSIC LIBRARY & SMART MUSIC SCANNER ────────────────────────────
                SettingsNeoSectionLabel("12. MUSIC LIBRARY")

                NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 5.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NeoBrutalCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_smart_scanner_btn"),
                    backgroundColor = neo.yellow.copy(alpha = 0.35f),
                    cornerRadius = 4.dp,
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
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Smart Scanner", tint = neo.iconPrimary)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeoBrutalCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_duplicate_songs_btn"),
                        cornerRadius = 4.dp,
                        shadowOffsetX = 2.dp,
                        shadowOffsetY = 3.dp,
                        onClick = { viewModel.openSubScreen(SoniqSubScreen.DUPLICATE_SONGS) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Duplicates", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary, fontSize = 14.sp)
                            Text("$duplicatesCount detected", style = MaterialTheme.typography.labelSmall, color = neo.buttonBg, fontWeight = FontWeight.Bold)
                        }
                    }

                    NeoBrutalCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_excluded_files_btn"),
                        cornerRadius = 4.dp,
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
                    cornerRadius = 4.dp,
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
                            tint = neo.iconPrimary
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeoBrutalCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_rescan_btn"),
                        backgroundColor = neo.buttonBg,
                        cornerRadius = 4.dp,
                        shadowOffsetX = 2.dp,
                        shadowOffsetY = 3.dp,
                        onClick = { viewModel.rescanLocalLibrary() }
                    ) {
                        Text(
                            text = if (isScanning) "SCANNING..." else "RESCAN STORAGE",
                            fontWeight = FontWeight.ExtraBold,
                            color = neo.onButtonBg,
                            fontSize = 12.5.sp,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(vertical = 12.dp)
                        )
                    }

                    NeoBrutalCard(
                        modifier = Modifier.weight(1f),
                        backgroundColor = neo.card,
                        cornerRadius = 4.dp,
                        shadowOffsetX = 2.dp,
                        shadowOffsetY = 3.dp,
                        onClick = { folderPickerLauncher.launch(null) }
                    ) {
                        Text(
                            text = "ADD FOLDER",
                            fontWeight = FontWeight.ExtraBold,
                            color = neo.textPrimary,
                            fontSize = 12.5.sp,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            }
        }
            }
        }

        item(key = "settings_audio_eq", contentType = "audio_eq_card") {
            val hwAudio = remember { viewModel.getAudioHardwareCapabilities() }
            Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                // ── 11. AUDIO & 13. PLAYBACK ───────────────────────────────────────────
                SettingsNeoSectionLabel("11. AUDIO")

                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 5.dp,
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
                            .clip(RoundedCornerShape(4.dp))
                            .background(neo.cyan)
                            .border(1.8.dp, neo.border, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Equalizer, contentDescription = null, tint = neo.onCyan)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Equalizer & Studio DSP", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary)
                        Text("5/10/20-band EQ, Bass Boost, Treble, Balance & Preamp", style = MaterialTheme.typography.bodySmall, color = neo.textSecondary)
                    }
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Equalizer", tint = neo.iconPrimary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Honest Hardware Audio Output & Supported Formats Card
        NeoBrutalCard(
            modifier = Modifier.fillMaxWidth().testTag("settings_audio_hardware_card"),
            cornerRadius = neo.cornerRadius
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "AUDIO OUTPUT & SUPPORTED FORMATS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = neo.sectionHeaderAccent
                )
                Text(
                    text = "Active Outputs: ${hwAudio.activeOutputDevices.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = neo.textPrimary
                )
                Text(
                    text = "Native Formats: ${hwAudio.supportedFormats.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = neo.textSecondary
                )
                Text(
                    text = if (hwAudio.maxSupportedSampleRateHz > 48000) {
                        "Hardware Output Rate: Up to ${hwAudio.maxSupportedSampleRateHz / 1000} kHz PCM / FLAC supported"
                    } else {
                        "Hardware Output Rate: Standard ${hwAudio.maxSupportedSampleRateHz / 1000} kHz PCM output"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = neo.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        SettingsNeoSectionLabel("13. PLAYBACK")

        NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 5.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Crossfade Duration", fontWeight = FontWeight.Bold, color = neo.textPrimary)
                    Text("${settings.crossfadeSeconds}s", fontWeight = FontWeight.ExtraBold, color = neo.buttonBg)
                }
                Slider(
                    value = settings.crossfadeSeconds.toFloat(),
                    onValueChange = { viewModel.setCrossfadeSeconds(it.toInt()) },
                    valueRange = 0f..10f,
                    steps = 9,
                    colors = SliderDefaults.colors(thumbColor = neo.buttonBg, activeTrackColor = neo.buttonBg),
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

                Spacer(modifier = Modifier.height(10.dp))
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_playback_studio_btn"),
                    backgroundColor = neo.yellow.copy(alpha = 0.22f),
                    cornerRadius = neo.cornerRadius,
                    onClick = { viewModel.openSubScreen(SoniqSubScreen.PLAYBACK_STUDIO) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Advanced Playback Studio",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                            Text(
                                text = "Fade ${settings.advancedPlayback.fadeInMs}ms/${settings.advancedPlayback.fadeOutMs}ms • Headphones, Bluetooth, Shuffle & Sleep defaults",
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Advanced Playback Studio", tint = neo.iconPrimary)
                    }
                }
            }
        }
            }
        }

        item(key = "settings_player_icons", contentType = "player_icons_card") {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                // ── 7. ICONS & PLAYER QUICK CONTROLS ───────────────────────────────────
                SettingsNeoSectionLabel("7. ICONS")

                NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 5.dp) {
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
                            selectedBackgroundColor = neo.buttonBg,
                            selectedTextColor = neo.onButtonBg,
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
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(variant.backgroundBrush)
                                    .border(if (isSelected) 3.dp else 1.8.dp, if (isSelected) neo.buttonBg else neo.border, RoundedCornerShape(5.dp)),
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
                                color = if (isSelected) neo.buttonBg else neo.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_icons_studio_btn"),
                    backgroundColor = neo.background,
                    cornerRadius = neo.cornerRadius,
                    onClick = { viewModel.openSubScreen(SoniqSubScreen.ICONS_PERSONALIZATION) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "OPEN ICONS & PERSONALIZATION STUDIO (PACKS & SCALING)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Icons Studio", tint = neo.iconPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
            }
        }

        // ── 14. NOTIFICATIONS & 15. STORAGE / PROFILES ────────────────────────
        item(key = "settings_notifications_storage", contentType = "notif_storage_card") {
            val totalTracks by viewModel.sortedHomeTracks.collectAsStateWithLifecycle()
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SettingsNeoSectionLabel("14. NOTIFICATIONS")
                NeoBrutalCard(modifier = Modifier.fillMaxWidth().testTag("settings_notifications_card"), cornerRadius = neo.cornerRadius) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        SettingSwitchRow(
                            title = "Playback Media Notifications",
                            subtitle = "Show persistent media controls while playing audio",
                            checked = settings.showPlaybackNotifications,
                            onCheckedChange = { c ->
                                viewModel.updateNotificationSettings(c, settings.showLockScreenControls, settings.showNotificationArtwork)
                            },
                            switchModifier = Modifier.testTag("notif_playback_switch")
                        )
                        SettingSwitchRow(
                            title = "Lock-Screen Controls",
                            subtitle = "Expose play/pause and skip controls on lock screen",
                            checked = settings.showLockScreenControls,
                            onCheckedChange = { c ->
                                viewModel.updateNotificationSettings(settings.showPlaybackNotifications, c, settings.showNotificationArtwork)
                            },
                            switchModifier = Modifier.testTag("notif_lockscreen_switch")
                        )
                        SettingSwitchRow(
                            title = "Album Artwork in Notification",
                            subtitle = "Display high-resolution cover art inside the media shade",
                            checked = settings.showNotificationArtwork,
                            onCheckedChange = { c ->
                                viewModel.updateNotificationSettings(settings.showPlaybackNotifications, settings.showLockScreenControls, c)
                            },
                            switchModifier = Modifier.testTag("notif_artwork_switch")
                        )
                    }
                }

                SettingsNeoSectionLabel("15. STORAGE & CUSTOMIZATION PROFILES")
                NeoBrutalCard(modifier = Modifier.fillMaxWidth().testTag("settings_storage_profiles_card"), cornerRadius = neo.cornerRadius) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Indexed Local Songs: ${totalTracks.size} • Saved Custom Themes: ${settings.savedCustomThemes.size} • Profiles: ${settings.savedProfiles.size}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = neo.textPrimary
                        )
                        NeoBrutalCard(
                            modifier = Modifier.fillMaxWidth().testTag("settings_open_profiles_btn"),
                            backgroundColor = neo.yellow.copy(alpha = 0.35f),
                            cornerRadius = neo.cornerRadius,
                            onClick = { viewModel.openSubScreen(SoniqSubScreen.PROFILES_MANAGER) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Customization Profiles (Export / Import JSON)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                                    Text("Save, switch, duplicate, backup or restore your full setup", style = MaterialTheme.typography.bodySmall, color = neo.textSecondary)
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Profiles Manager", tint = neo.iconPrimary)
                            }
                        }
                    }
                }
            }
        }

        item(key = "settings_updates_developer", contentType = "updates_dev_card") {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                // ── 16. DEVELOPER INFORMATION & 17. ABOUT SONIQ ────────────────────────
                SettingsNeoSectionLabel("16. DEVELOPER INFORMATION & 17. ABOUT SONIQ")

                NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 5.dp) {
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
                        cornerRadius = 4.dp,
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
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = neo.buttonBg, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Checking updates...", style = MaterialTheme.typography.bodySmall, color = neo.textPrimary)
                        }
                    }
                    is UpdateCheckState.Available -> {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("v${state.updateInfo.latestVersion} available", fontWeight = FontWeight.Bold, color = neo.buttonBg)
                        Text(state.updateInfo.releaseNotes, style = MaterialTheme.typography.bodySmall, color = neo.textSecondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.downloadUpdate() },
                            colors = ButtonDefaults.buttonColors(containerColor = neo.cyan, contentColor = neo.onCyan),
                            shape = RoundedCornerShape(4.dp),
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
                            color = neo.buttonBg,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is UpdateCheckState.ReadyToInstall -> {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.promptInstallUpdate() },
                            colors = ButtonDefaults.buttonColors(containerColor = neo.yellow, contentColor = neo.onYellow),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Install Update", fontWeight = FontWeight.Bold)
                        }
                    }
                    is UpdateCheckState.UpToDate -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("You're on the latest offline build.", style = MaterialTheme.typography.bodySmall, color = neo.textSecondary)
                    }
                    is UpdateCheckState.Error -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(state.message, style = MaterialTheme.typography.bodySmall, color = neo.buttonBg)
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
                            .clip(RoundedCornerShape(5.dp))
                            .background(neo.buttonBg)
                            .border(2.dp, neo.border, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("K", fontWeight = FontWeight.Black, fontSize = 20.sp, color = neo.onButtonBg)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("SONIQ Music Player", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary)
                        Text("Lead Developer: Koushik", style = MaterialTheme.typography.bodySmall, color = neo.textSecondary)
                        Text("travisbickle1779@gmail.com", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = neo.buttonBg)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeoBrutalFilterChip(
                        label = "Email",
                        isSelected = true,
                        selectedBackgroundColor = neo.buttonBg,
                        selectedTextColor = neo.onButtonBg,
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
            }
        }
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
                            cornerRadius = 4.dp,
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
                                        tint = if (!canHide) neo.textSecondary else if (isHidden) neo.textSecondary else neo.buttonBg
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
                    colors = ButtonDefaults.buttonColors(containerColor = neo.buttonBg, contentColor = neo.onButtonBg)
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
                            isSelected = !neo.isDark,
                            selectedBackgroundColor = neo.yellow,
                            selectedTextColor = neo.onYellow,
                            onClick = { viewModel.toggleDarkMode(false) },
                            modifier = Modifier.testTag("light_mode_btn")
                        )
                        NeoBrutalFilterChip(
                            label = "Dark",
                            isSelected = neo.isDark,
                            selectedBackgroundColor = neo.buttonBg,
                            selectedTextColor = neo.onButtonBg,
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

                    Text("Accent Colour", fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AccentColorTheme.entries.forEach { accent ->
                            val isSel = settings.accentTheme == accent
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(accent.primary)
                                    .border(if (isSel) 3.dp else 1.5.dp, neo.border, RoundedCornerShape(4.dp))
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

                    Text("Button Color Presets", fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("#E12626", "#F00078", "#2B6E7D", "#E8B529", "#111111", "").forEach { hex ->
                            val isSel = settings.customButtonHex.equals(hex, ignoreCase = true)
                            NeoBrutalFilterChip(
                                label = if (hex.isBlank()) "Default" else hex,
                                isSelected = isSel,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updateCustomButtonHex(hex) }
                            )
                        }
                    }

                    Text("Icon Color Presets", fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("", "#111111", "#E12626", "#2B6E7D", "#F5EFE2").forEach { hex ->
                            val isSel = settings.customIconHex.equals(hex, ignoreCase = true)
                            NeoBrutalFilterChip(
                                label = if (hex.isBlank()) "Auto Ink" else hex,
                                isSelected = isSel,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { viewModel.updateCustomIconHex(hex) }
                            )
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
                    colors = ButtonDefaults.buttonColors(containerColor = neo.buttonBg, contentColor = neo.onButtonBg)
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
                    label = { Text("Color Code (e.g. #E12626)") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateCustomAccentHex(customHexInput)
                        showCustomHexDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = neo.buttonBg, contentColor = neo.onButtonBg)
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
                    label = { Text("Background Hex (e.g. #F5EFE2)") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateCustomBgHex(customBgInput)
                        showCustomBgDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = neo.buttonBg, contentColor = neo.onButtonBg)
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomBgDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCustomButtonDialog) {
        AlertDialog(
            onDismissRequest = { showCustomButtonDialog = false },
            containerColor = neo.card,
            title = { Text("Custom Button HEX", fontWeight = FontWeight.Bold, color = neo.textPrimary) },
            text = {
                OutlinedTextField(
                    value = customButtonInput,
                    onValueChange = { customButtonInput = it },
                    label = { Text("Button Hex (blank for theme default)") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateCustomButtonHex(customButtonInput)
                        showCustomButtonDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = neo.buttonBg, contentColor = neo.onButtonBg)
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomButtonDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCustomIconDialog) {
        AlertDialog(
            onDismissRequest = { showCustomIconDialog = false },
            containerColor = neo.card,
            title = { Text("Custom Icon HEX", fontWeight = FontWeight.Bold, color = neo.textPrimary) },
            text = {
                OutlinedTextField(
                    value = customIconInput,
                    onValueChange = { customIconInput = it },
                    label = { Text("Icon Hex (blank for auto ink)") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateCustomIconHex(customIconInput)
                        showCustomIconDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = neo.buttonBg, contentColor = neo.onButtonBg)
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomIconDialog = false }) { Text("Cancel") }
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
                    colors = ButtonDefaults.buttonColors(containerColor = neo.buttonBg, contentColor = neo.onButtonBg)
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
                    colors = ButtonDefaults.buttonColors(containerColor = neo.buttonBg, contentColor = neo.onButtonBg)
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
                    colors = ButtonDefaults.buttonColors(containerColor = neo.buttonBg, contentColor = neo.onButtonBg)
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
    onCheckedChange: (Boolean) -> Unit,
    switchModifier: Modifier = Modifier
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
            modifier = switchModifier,
            colors = SwitchDefaults.colors(
                checkedThumbColor = neo.onButtonBg,
                checkedTrackColor = neo.buttonBg,
                uncheckedThumbColor = neo.textSecondary,
                uncheckedTrackColor = neo.background
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsRefreshRateHost(
    viewModel: SoniqViewModel,
    preferredRefreshRate: RefreshRateOption,
    interfaceScaleName: String
) {
    val neo = MaterialTheme.neoBrutal
    val displayState by viewModel.displayRefreshRateState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .testTag("settings_display_section")
    ) {
        SettingsNeoSectionLabel("9. DISPLAY")

        NeoBrutalCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_refresh_rate_card"),
            cornerRadius = 5.dp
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
                            imageVector = Icons.Default.DisplaySettings,
                            contentDescription = null,
                            tint = neo.iconPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Refresh Rate",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                            Text(
                                text = "Max detected: ${displayState.maxSupportedRefreshRateHz.roundToInt()} Hz • Selected: ${preferredRefreshRate.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary
                            )
                        }
                    }

                    NeoBrutalPillBadge(
                        text = "${displayState.activeRefreshRateHz.roundToInt()} Hz LIVE",
                        backgroundColor = neo.cyan,
                        textColor = neo.onCyan,
                        fontSize = 11,
                        cornerRadius = 4.dp,
                        horizontalPadding = 8.dp,
                        verticalPadding = 5.dp,
                        modifier = Modifier.testTag("refresh_rate_active_badge")
                    )
                }

                if (displayState.isBatterySaverActive) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(neo.yellow.copy(alpha = 0.25f))
                            .border(1.5.dp, neo.border, RoundedCornerShape(4.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.BatterySaver,
                            contentDescription = null,
                            tint = neo.iconPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Battery Saver is active — Android may cap the display at 60 Hz.",
                            style = MaterialTheme.typography.labelSmall,
                            color = neo.textPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    displayState.supportedOptions.forEach { option ->
                        val isSelected = preferredRefreshRate == option
                        NeoBrutalFilterChip(
                            label = if (option == RefreshRateOption.AUTO) "Auto (System Default)" else option.shortLabel,
                            isSelected = isSelected,
                            selectedBackgroundColor = if (option == RefreshRateOption.AUTO) neo.yellow else neo.buttonBg,
                            selectedTextColor = if (option == RefreshRateOption.AUTO) neo.onYellow else neo.onButtonBg,
                            onClick = { viewModel.setPreferredRefreshRate(option) },
                            modifier = Modifier.testTag("refresh_rate_option_${option.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Requests your preferred frame rate using Android Display APIs. Final refresh rate is governed by display hardware, Android OS, OEM policies, and Battery Saver.",
                    style = MaterialTheme.typography.labelSmall,
                    color = neo.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_display_studio_btn"),
                    backgroundColor = neo.background,
                    cornerRadius = neo.cornerRadius,
                    onClick = { viewModel.openSubScreen(SoniqSubScreen.DISPLAY_PERFORMANCE) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FONT SCALE, DENSITY & UI MODE (${interfaceScaleName.uppercase()})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Display Studio", tint = neo.iconPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsPerformanceAndAnimationsHost(
    viewModel: SoniqViewModel,
    animationPerformanceMode: AnimationPerformanceMode
) {
    val neo = MaterialTheme.neoBrutal
    val perfMetrics by viewModel.performanceMetrics.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshPerformanceMetrics()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .testTag("settings_performance_section")
    ) {
        SettingsNeoSectionLabel("8. ANIMATIONS & 10. PERFORMANCE")

        NeoBrutalCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_animation_mode_card"),
            cornerRadius = 5.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = neo.iconPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Animations",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary
                        )
                        Text(
                            text = animationPerformanceMode.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = neo.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimationPerformanceMode.entries.forEach { mode ->
                        val isSel = animationPerformanceMode == mode
                        NeoBrutalFilterChip(
                            label = mode.displayName,
                            isSelected = isSel,
                            selectedBackgroundColor = neo.buttonBg,
                            selectedTextColor = neo.onButtonBg,
                            onClick = { viewModel.setAnimationPerformanceMode(mode) },
                            modifier = Modifier.testTag("anim_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 1.5.dp, color = neo.border)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LIVE FRAME & MEMORY MONITOR",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = neo.sectionHeaderAccent
                    )
                    NeoBrutalCard(
                        modifier = Modifier.testTag("perf_refresh_btn"),
                        backgroundColor = neo.yellow,
                        cornerRadius = 4.dp,
                        shadowOffsetX = 1.5.dp,
                        shadowOffsetY = 2.dp,
                        onClick = { viewModel.refreshPerformanceMetrics() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh Metrics",
                                tint = neo.onYellow,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "REFRESH",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.onYellow
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_perf_monitor_card"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PerfStatTile(
                        label = "FRAME AVG / P95",
                        value = if (perfMetrics.totalFramesMeasured > 0) {
                            String.format(Locale.US, "%.1f / %.1f ms", perfMetrics.avgFrameTimeMs, perfMetrics.p95FrameTimeMs)
                        } else {
                            "Budget ${String.format(Locale.US, "%.1f", perfMetrics.frameBudgetMs)}ms"
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PerfStatTile(
                        label = "JANK",
                        value = String.format(Locale.US, "%.1f%% (%d)", perfMetrics.jankPercentage, perfMetrics.jankyFramesCount),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PerfStatTile(
                        label = "HEAP MEMORY",
                        value = "${perfMetrics.usedHeapMb} / ${perfMetrics.maxHeapMb} MB",
                        modifier = Modifier.weight(1f)
                    )
                    PerfStatTile(
                        label = "DB QUERY AVG",
                        value = if (perfMetrics.dbQueriesMeasured > 0) {
                            String.format(Locale.US, "%.2f ms (%d)", perfMetrics.avgDbQueryMs, perfMetrics.dbQueriesMeasured)
                        } else {
                            "Indexed Ready"
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_anim_studio_btn"),
                    backgroundColor = neo.background,
                    cornerRadius = neo.cornerRadius,
                    onClick = { viewModel.openSubScreen(SoniqSubScreen.ANIMATIONS_CUSTOMIZATION) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GRANULAR ANIMATION SWITCHES (7 MOTION CONTROLS)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Animation Studio", tint = neo.iconPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PerfStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val neo = MaterialTheme.neoBrutal
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(neo.background)
            .border(1.5.dp, neo.border, RoundedCornerShape(4.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 9.5.sp,
                letterSpacing = 0.5.sp
            ),
            color = neo.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
            color = neo.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}


