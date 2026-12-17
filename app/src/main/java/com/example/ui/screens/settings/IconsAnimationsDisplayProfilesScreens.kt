package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AnimationPerformanceMode
import com.example.data.model.AppIconStyleOption
import com.example.data.model.CustomizationProfile
import com.example.data.model.InterfaceScaleMode
import com.example.data.model.NavIconPack
import com.example.data.model.PlayerIconPack
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalFilterChip
import com.example.ui.components.NeoBrutalPillBadge
import com.example.ui.theme.AppTypographyOption
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.SoniqViewModel
import com.example.util.AppIconVariant
import com.example.util.DisplayRefreshRateManager
import com.example.util.SoniqPerformanceMonitor
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Icon & App Personalization Studio:
 * - All 13 real Android Adaptive Launcher Icon designs (wired to real <activity-alias> components)
 * - Home-screen preview before applying, explicit Apply & Restore Original buttons, PackageManager verification
 * - Icon Style, Player Icon Pack, Navigation Icon Pack, Icon Size Scale, App Typography Styles
 */
@Composable
fun IconsPersonalizationScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val neo = MaterialTheme.neoBrutal
    val settings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val initialSnapshot = remember { viewModel.playerSettings.value }
    val iconSwitchResult by viewModel.lastIconSwitchResult.collectAsStateWithLifecycle()
    val iconCust = settings.iconCustomization

    val activeVariant = remember(settings.appIcon) {
        AppIconVariant.fromCustomAppIcon(settings.appIcon)
    }
    var selectedPreviewVariant by remember(activeVariant) { mutableStateOf(activeVariant) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("icons_personalization_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "ic_header") {
            StudioSubScreenHeader(
                title = "APP ICON & PERSONALIZATION",
                subtitle = "${AppIconVariant.entries.size} Adaptive Launcher Icons, Icon Packs & Scaling",
                onBack = onBack,
                backTag = "icons_cust_back_btn",
                onCancel = {
                    viewModel.restoreSettingsSnapshot(initialSnapshot)
                    onBack()
                },
                cancelTag = "icons_cust_cancel_btn"
            )
        }

        // Live Simulated Home-Screen Launcher Preview BEFORE Applying
        item(key = "ic_preview") {
            val scale = iconCust.iconSizeScale.coerceIn(0.85f, 1.3f)
            val isPendingApply = selectedPreviewVariant != activeVariant
            NeoBrutalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("icons_cust_live_preview"),
                cornerRadius = neo.cornerRadius
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Simulated Android Home Screen Tile
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(selectedPreviewVariant.backgroundBrush)
                                    .border(2.dp, neo.border, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = selectedPreviewVariant.title,
                                    tint = selectedPreviewVariant.primaryColor,
                                    modifier = Modifier.size((32f * scale).dp)
                                )
                            }
                            Text(
                                text = "SONIQ",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            NeoBrutalPillBadge(
                                text = if (isPendingApply) "PREVIEWING (TAP APPLY)" else "ACTIVE ON LAUNCHER",
                                backgroundColor = if (isPendingApply) neo.yellow else neo.cyan,
                                textColor = if (isPendingApply) neo.onYellow else neo.onCyan,
                                fontSize = 9,
                                horizontalPadding = 8.dp,
                                verticalPadding = 3.dp
                            )
                            Text(
                                text = selectedPreviewVariant.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                            Text(
                                text = selectedPreviewVariant.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeoBrutalCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("apply_launcher_icon_btn"),
                            backgroundColor = neo.buttonBg,
                            cornerRadius = neo.cornerRadius,
                            shadowOffsetX = 2.dp,
                            shadowOffsetY = 2.dp,
                            onClick = { viewModel.applyAppIcon(selectedPreviewVariant) }
                        ) {
                            Text(
                                text = if (isPendingApply) "APPLY LAUNCHER ICON" else "RE-APPLY ICON",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.onButtonBg,
                                modifier = Modifier.align(Alignment.Center).padding(vertical = 11.dp)
                            )
                        }

                        NeoBrutalCard(
                            modifier = Modifier
                                .testTag("restore_original_icon_btn"),
                            backgroundColor = neo.background,
                            cornerRadius = neo.cornerRadius,
                            shadowOffsetX = 2.dp,
                            shadowOffsetY = 2.dp,
                            onClick = {
                                selectedPreviewVariant = AppIconVariant.ORIGINAL_SONIQ
                                viewModel.applyAppIcon(AppIconVariant.ORIGINAL_SONIQ)
                            }
                        ) {
                            Text(
                                text = "ORIGINAL",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary,
                                modifier = Modifier.align(Alignment.Center).padding(horizontal = 14.dp, vertical = 11.dp)
                            )
                        }
                    }

                    iconSwitchResult?.let { result ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (result.success) neo.yellow.copy(alpha = 0.25f) else neo.buttonBg.copy(alpha = 0.18f))
                                .border(1.2.dp, neo.border, RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("icon_switch_status_banner")
                        ) {
                            Text(
                                text = result.message,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = neo.textPrimary
                            )
                        }
                    }

                    Text(
                        text = "Uses verified Android adaptive <activity-alias> components. Some OEM launchers (Funtouch OS, OriginOS, One UI, Pixel) take 2–10 seconds to refresh home-screen shortcuts.",
                        style = MaterialTheme.typography.labelSmall,
                        color = neo.textSecondary
                    )
                }
            }
        }

        // All 13 Adaptive Launcher Icon Designs
        item(key = "ic_launcher_grid") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "LAUNCHER APP ICONS (${AppIconVariant.entries.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textPrimary
                    )
                    Text(
                        text = "Tap an icon to preview above, then tap APPLY LAUNCHER ICON to switch your home-screen icon.",
                        style = MaterialTheme.typography.bodySmall,
                        color = neo.textSecondary
                    )
                    AppIconVariant.entries.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { variant ->
                                val isActive = activeVariant == variant
                                val isPreviewed = selectedPreviewVariant == variant
                                NeoBrutalCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("launcher_icon_${variant.name.lowercase()}"),
                                    backgroundColor = when {
                                        isActive -> neo.yellow
                                        isPreviewed -> neo.cyan.copy(alpha = 0.25f)
                                        else -> neo.background
                                    },
                                    cornerRadius = neo.cornerRadius,
                                    shadowOffsetX = 2.dp,
                                    shadowOffsetY = 2.dp,
                                    onClick = { selectedPreviewVariant = variant }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(variant.backgroundBrush)
                                                .border(1.5.dp, neo.border, RoundedCornerShape(7.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.MusicNote,
                                                contentDescription = null,
                                                tint = variant.primaryColor,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = variant.title,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (isActive) neo.onYellow else neo.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isActive) {
                                                Text(
                                                    text = "ACTIVE",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                                                    color = neo.onYellow.copy(alpha = 0.85f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Icon Packs, Size Scale & Typography
        item(key = "ic_packs_and_type") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ICON STYLE", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppIconStyleOption.entries.forEach { st ->
                            NeoBrutalFilterChip(
                                label = st.displayName,
                                isSelected = iconCust.iconStyle == st,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updateIconCustomization { it.copy(iconStyle = st) } }
                            )
                        }
                    }

                    Text("PLAYER ICON PACK", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerIconPack.entries.forEach { pack ->
                            NeoBrutalFilterChip(
                                label = pack.displayName,
                                isSelected = iconCust.playerIconPack == pack,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { viewModel.updateIconCustomization { it.copy(playerIconPack = pack) } }
                            )
                        }
                    }

                    Text("NAVIGATION ICON PACK", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NavIconPack.entries.forEach { pack ->
                            NeoBrutalFilterChip(
                                label = pack.displayName,
                                isSelected = settings.navCustomization.iconPack == pack,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updateNavCustomization { it.copy(iconPack = pack) } }
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Icon Size Scaling", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text(String.format(Locale.getDefault(), "%.2fx", iconCust.iconSizeScale), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = iconCust.iconSizeScale,
                        onValueChange = { v -> viewModel.updateIconCustomization { it.copy(iconSizeScale = v) } },
                        valueRange = 0.85f..1.30f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )

                    Text("APP TYPOGRAPHY STYLE", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppTypographyOption.entries.forEach { typo ->
                            NeoBrutalFilterChip(
                                label = typo.displayName,
                                isSelected = settings.typographyOption == typo,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { viewModel.updateTypography(typo) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animation Customization Screen:
 * - 4 Animation Modes (Full, Reduced, Minimal, Disable Non-Essential)
 * - 7 Granular Animation Switches (Smooth Transitions, Album Artwork, Player Transitions, Lyrics, Buttons, Screen Opening, Mini-Player Expansion)
 */
@Composable
fun AnimationsCustomizationScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val neo = MaterialTheme.neoBrutal
    val settings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val initialSnapshot = remember { viewModel.playerSettings.value }
    val g = settings.granularAnimations

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("animations_customization_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "ac_header") {
            StudioSubScreenHeader(
                title = "ANIMATION STUDIO",
                subtitle = "Performance Modes & Granular Motion Controls",
                onBack = onBack,
                backTag = "anim_cust_back_btn",
                onCancel = {
                    viewModel.restoreSettingsSnapshot(initialSnapshot)
                    onBack()
                },
                cancelTag = "anim_cust_cancel_btn"
            )
        }

        item(key = "ac_modes") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ANIMATION PERFORMANCE MODE", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                    AnimationPerformanceMode.entries.forEach { mode ->
                        val isSel = settings.animationPerformanceMode == mode
                        NeoBrutalCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("anim_studio_mode_${mode.name.lowercase()}"),
                            backgroundColor = if (isSel) neo.yellow else neo.background,
                            cornerRadius = neo.cornerRadius,
                            shadowOffsetX = 2.dp,
                            shadowOffsetY = 2.dp,
                            onClick = { viewModel.setAnimationPerformanceMode(mode) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mode.displayName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = if (isSel) neo.onYellow else neo.textPrimary)
                                    Text(mode.subtitle, style = MaterialTheme.typography.labelSmall, color = if (isSel) neo.onYellow.copy(alpha = 0.8f) else neo.textSecondary)
                                }
                                if (isSel) Icon(Icons.Default.Check, contentDescription = "Selected", tint = neo.onYellow)
                            }
                        }
                    }
                }
            }
        }

        item(key = "ac_granular") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GRANULAR ANIMATION SWITCHES", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                    AnimSwitchRow("Smooth UI Transitions", "Tab and card fade/expand transitions", g.smoothTransitions, "anim_sw_transitions") { c ->
                        viewModel.updateGranularAnimations { it.copy(smoothTransitions = c) }
                    }
                    AnimSwitchRow("Album Artwork Animations", "Spinning vinyl and artwork transitions", g.albumArtworkAnimations, "anim_sw_artwork") { c ->
                        viewModel.updateGranularAnimations { it.copy(albumArtworkAnimations = c) }
                    }
                    AnimSwitchRow("Player Transitions", "Full player slide-up and queue sheet motion", g.playerTransitions, "anim_sw_player") { c ->
                        viewModel.updateGranularAnimations { it.copy(playerTransitions = c) }
                    }
                    AnimSwitchRow("Lyrics Animations", "Active lyric zoom, color blend & smooth scroll", g.lyricsAnimations, "anim_sw_lyrics") { c ->
                        viewModel.updateGranularAnimations { it.copy(lyricsAnimations = c) }
                    }
                    AnimSwitchRow("Button Animations", "Tactile button highlight and state transitions", g.buttonAnimations, "anim_sw_buttons") { c ->
                        viewModel.updateGranularAnimations { it.copy(buttonAnimations = c) }
                    }
                    AnimSwitchRow("Screen Opening Animations", "Sub-screen entry transitions", g.screenOpeningAnimations, "anim_sw_screens") { c ->
                        viewModel.updateGranularAnimations { it.copy(screenOpeningAnimations = c) }
                    }
                    AnimSwitchRow("Mini-Player Expansion", "Animated reveal/hide of the bottom mini-player", g.miniPlayerExpansionAnimations, "anim_sw_mini") { c ->
                        viewModel.updateGranularAnimations { it.copy(miniPlayerExpansionAnimations = c) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimSwitchRow(title: String, subtitle: String, checked: Boolean, tag: String, onCheckedChange: (Boolean) -> Unit) {
    val neo = MaterialTheme.neoBrutal
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = neo.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg),
            modifier = Modifier.testTag(tag)
        )
    }
}

/**
 * Display & Performance Customization Screen:
 * - Refresh Rate selector (hardware-detected modes only)
 * - Font Scaling, Display Density Scaling, Compact / Standard / Large UI Modes
 * - Reduced Motion & Battery-Friendly Mode + Live Frame/Memory Diagnostics
 */
@Composable
fun DisplayAndPerformanceScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val neo = MaterialTheme.neoBrutal
    val settings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val initialSnapshot = remember { viewModel.playerSettings.value }
    val disp = settings.displayCustomization

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("display_performance_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "dp_header") {
            StudioSubScreenHeader(
                title = "DISPLAY & PERFORMANCE",
                subtitle = "Refresh Rate, Scaling, UI Density & Battery Mode",
                onBack = onBack,
                backTag = "display_perf_back_btn",
                onCancel = {
                    viewModel.restoreSettingsSnapshot(initialSnapshot)
                    onBack()
                },
                cancelTag = "display_perf_cancel_btn"
            )
        }

        // Refresh Rate (isolated leaf so display mode updates never recompose sliders)
        item(key = "dp_refresh") {
            DisplayRefreshRateLeafCard(
                preferredRefreshRate = settings.preferredRefreshRate,
                onSelectRefreshRate = { viewModel.setPreferredRefreshRate(it) }
            )
        }

        // Scaling & Interface Mode
        item(key = "dp_scaling") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("INTERFACE MODE & SCALING", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InterfaceScaleMode.entries.forEach { mode ->
                            NeoBrutalFilterChip(
                                label = mode.displayName,
                                isSelected = disp.interfaceScaleMode == mode,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updateDisplayCustomization { it.copy(interfaceScaleMode = mode) } },
                                modifier = Modifier.testTag("interface_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Font Scale", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text(String.format(Locale.getDefault(), "%.2fx", disp.fontScale), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = disp.fontScale,
                        onValueChange = { v -> viewModel.updateDisplayCustomization { it.copy(fontScale = v) } },
                        valueRange = 0.85f..1.30f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Display Density Scale", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text(String.format(Locale.getDefault(), "%.2fx", disp.densityScale), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = disp.densityScale,
                        onValueChange = { v -> viewModel.updateDisplayCustomization { it.copy(densityScale = v) } },
                        valueRange = 0.85f..1.20f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )

                    AnimSwitchRow("Reduced Motion Mode", "Limits springs and heavy animations across SONIQ", disp.reducedMotion, "disp_reduced_motion_sw") { c ->
                        viewModel.updateDisplayCustomization { it.copy(reducedMotion = c) }
                    }
                    AnimSwitchRow("Battery-Friendly Mode", "Uses minimal animations to lower GPU & power usage", disp.batteryFriendlyMode, "disp_battery_friendly_sw") { c ->
                        viewModel.updateDisplayCustomization { it.copy(batteryFriendlyMode = c) }
                    }
                }
            }
        }

        // Live Runtime Diagnostics (isolated 1Hz leaf so frame telemetry NEVER recomposes parent)
        item(key = "dp_telemetry") {
            DisplayTelemetryLeafCard(onRefresh = { viewModel.refreshPerformanceMetrics() })
        }
    }
}

@Composable
private fun DisplayRefreshRateLeafCard(
    preferredRefreshRate: com.example.data.model.RefreshRateOption,
    onSelectRefreshRate: (com.example.data.model.RefreshRateOption) -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    val displayState by DisplayRefreshRateManager.displayState.collectAsStateWithLifecycle()
    NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("DISPLAY REFRESH RATE", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                NeoBrutalPillBadge(
                    text = "${displayState.activeRefreshRateHz.roundToInt()} Hz ACTIVE",
                    backgroundColor = neo.yellow,
                    textColor = neo.onYellow,
                    fontSize = 11
                )
            }
            Text(
                text = "Showing only hardware-supported modes (max ${displayState.maxSupportedRefreshRateHz.roundToInt()} Hz). Android OS controls final display pacing.",
                style = MaterialTheme.typography.bodySmall,
                color = neo.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                displayState.supportedOptions.forEach { opt ->
                    NeoBrutalFilterChip(
                        label = opt.displayName,
                        isSelected = preferredRefreshRate == opt,
                        selectedBackgroundColor = neo.buttonBg,
                        selectedTextColor = neo.onButtonBg,
                        onClick = { onSelectRefreshRate(opt) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DisplayTelemetryLeafCard(
    onRefresh: () -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    val perfMetrics by SoniqPerformanceMonitor.metrics.collectAsStateWithLifecycle()
    NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("PERFORMANCE TELEMETRY", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                NeoBrutalPillBadge(
                    text = "REFRESH",
                    backgroundColor = neo.background,
                    textColor = neo.textPrimary,
                    fontSize = 11,
                    onClick = onRefresh
                )
            }
            Text(
                text = "Avg Frame: ${String.format(Locale.US, "%.1f", perfMetrics.avgFrameTimeMs)}ms • Jank: ${String.format(Locale.US, "%.1f", perfMetrics.jankPercentage)}% • Heap: ${perfMetrics.usedHeapMb} / ${perfMetrics.maxHeapMb} MB",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = neo.textSecondary
            )
        }
    }
}

/**
 * Customization Profiles Manager:
 * - Save current full customization as named profile
 * - Switch, Rename, Duplicate, Delete profiles
 * - Export Customization JSON (Zero-permission SAF document + Copy to Clipboard)
 * - Import Customization JSON (Zero-permission SAF document + Paste JSON dialog)
 * - Restore Default Appearance
 */
@Composable
fun ProfilesManagerScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val neo = MaterialTheme.neoBrutal
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val settings by viewModel.playerSettings.collectAsStateWithLifecycle()

    var showCreateDialog by remember { mutableStateOf(false) }
    var newProfileName by remember { mutableStateOf("") }
    var renamingProfile by remember { mutableStateOf<CustomizationProfile?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var showPasteImportDialog by remember { mutableStateOf(false) }
    var importJsonDraft by remember { mutableStateOf("") }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = viewModel.exportCurrentCustomizationJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                statusBanner = "Exported customization profile to JSON file."
            }.onFailure {
                statusBanner = "Could not write JSON file: ${it.message}"
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val ok = viewModel.importCustomizationFromJson(raw)
                statusBanner = if (ok) "Imported customization profile successfully." else "Invalid SONIQ profile JSON."
            }.onFailure {
                statusBanner = "Could not read JSON file: ${it.message}"
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("profiles_manager_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "pm_header") {
            StudioSubScreenHeader(
                title = "CUSTOMIZATION PROFILES",
                subtitle = "Save, Switch, Export & Import Complete Setups",
                onBack = onBack,
                backTag = "profiles_back_btn"
            )
        }

        statusBanner?.let { banner ->
            item(key = "pm_banner") {
                NeoBrutalCard(modifier = Modifier.fillMaxWidth(), backgroundColor = neo.yellow, cornerRadius = neo.cornerRadius) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.onYellow,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Quick Actions: Save, Export File, Copy JSON, Import File, Paste JSON, Restore Default
        item(key = "pm_actions") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("PROFILE ACTIONS", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeoBrutalPillBadge(
                            text = "SAVE CURRENT",
                            backgroundColor = neo.buttonBg,
                            textColor = neo.onButtonBg,
                            fontSize = 12,
                            onClick = {
                                newProfileName = "Setup #${settings.savedProfiles.size + 1}"
                                showCreateDialog = true
                            },
                            modifier = Modifier.weight(1f).testTag("profile_save_current_btn")
                        )
                        NeoBrutalPillBadge(
                            text = "RESTORE DEFAULT",
                            backgroundColor = neo.background,
                            textColor = neo.textPrimary,
                            fontSize = 12,
                            onClick = {
                                viewModel.restoreDefaultAppearance()
                                statusBanner = "Restored default SONIQ appearance."
                            },
                            modifier = Modifier.weight(1f).testTag("profile_restore_default_btn")
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeoBrutalCard(
                            modifier = Modifier.weight(1f).testTag("profile_export_file_btn"),
                            backgroundColor = neo.background,
                            cornerRadius = neo.cornerRadius,
                            onClick = { exportFileLauncher.launch("soniq-profile.json") }
                        ) {
                            Row(modifier = Modifier.align(Alignment.Center).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Upload, contentDescription = null, tint = neo.iconPrimary, modifier = Modifier.size(16.dp))
                                Text("EXPORT FILE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                            }
                        }
                        NeoBrutalCard(
                            modifier = Modifier.weight(1f).testTag("profile_copy_json_btn"),
                            backgroundColor = neo.background,
                            cornerRadius = neo.cornerRadius,
                            onClick = {
                                val json = viewModel.exportCurrentCustomizationJson()
                                clipboard.setText(AnnotatedString(json))
                                statusBanner = "Copied customization JSON to clipboard."
                            }
                        ) {
                            Row(modifier = Modifier.align(Alignment.Center).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = neo.iconPrimary, modifier = Modifier.size(16.dp))
                                Text("COPY JSON", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeoBrutalCard(
                            modifier = Modifier.weight(1f).testTag("profile_import_file_btn"),
                            backgroundColor = neo.background,
                            cornerRadius = neo.cornerRadius,
                            onClick = { importFileLauncher.launch(arrayOf("application/json", "text/plain")) }
                        ) {
                            Row(modifier = Modifier.align(Alignment.Center).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Download, contentDescription = null, tint = neo.iconPrimary, modifier = Modifier.size(16.dp))
                                Text("IMPORT FILE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                            }
                        }
                        NeoBrutalCard(
                            modifier = Modifier.weight(1f).testTag("profile_paste_json_btn"),
                            backgroundColor = neo.background,
                            cornerRadius = neo.cornerRadius,
                            onClick = {
                                importJsonDraft = clipboard.getText()?.text.orEmpty()
                                showPasteImportDialog = true
                            }
                        ) {
                            Row(modifier = Modifier.align(Alignment.Center).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = neo.iconPrimary, modifier = Modifier.size(16.dp))
                                Text("PASTE JSON", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Saved Profiles List
        item(key = "pm_list") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "SAVED PROFILES (${settings.savedProfiles.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textPrimary
                    )
                    if (settings.savedProfiles.isEmpty()) {
                        Text(
                            text = "No profiles saved yet. Tap SAVE CURRENT to snapshot your theme, Home layout, Player, Lyrics, Navigation, Icons & Animations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = neo.textSecondary
                        )
                    } else {
                        settings.savedProfiles.forEach { profile ->
                            val isActive = settings.activeProfileId == profile.id
                            NeoBrutalCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("saved_profile_${profile.id}"),
                                backgroundColor = if (isActive) neo.yellow.copy(alpha = 0.25f) else neo.background,
                                cornerRadius = neo.cornerRadius,
                                shadowOffsetX = 2.dp,
                                shadowOffsetY = 2.dp,
                                onClick = {
                                    viewModel.switchCustomizationProfile(profile.id)
                                    statusBanner = "Switched to profile '${profile.name}'."
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = profile.name + if (isActive) " (ACTIVE)" else "",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = neo.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Tap to apply complete setup",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = neo.textSecondary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            renamingProfile = profile
                                            renameDraft = profile.name
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Rename Profile", tint = neo.iconPrimary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.duplicateCustomizationProfile(profile.id) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate Profile", tint = neo.iconPrimary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteCustomizationProfile(profile.id) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Profile", tint = neo.buttonBg, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = neo.card,
            title = { Text("Save Customization Profile", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newProfileName,
                    onValueChange = { newProfileName = it },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.saveCustomizationProfile(newProfileName)
                        statusBanner = "Saved profile '$newProfileName'."
                        showCreateDialog = false
                    },
                    modifier = Modifier.testTag("confirm_save_profile_btn")
                ) {
                    Text("SAVE", fontWeight = FontWeight.ExtraBold, color = neo.buttonBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("CANCEL", color = neo.textSecondary)
                }
            }
        )
    }

    renamingProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingProfile = null },
            containerColor = neo.card,
            title = { Text("Rename Profile", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text("New Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameCustomizationProfile(target.id, renameDraft)
                    renamingProfile = null
                }) {
                    Text("RENAME", fontWeight = FontWeight.ExtraBold, color = neo.buttonBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingProfile = null }) {
                    Text("CANCEL", color = neo.textSecondary)
                }
            }
        )
    }

    if (showPasteImportDialog) {
        AlertDialog(
            onDismissRequest = { showPasteImportDialog = false },
            containerColor = neo.card,
            title = { Text("Import Profile JSON", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary) },
            text = {
                OutlinedTextField(
                    value = importJsonDraft,
                    onValueChange = { importJsonDraft = it },
                    label = { Text("Paste SONIQ Profile JSON") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth().testTag("import_profile_json_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ok = viewModel.importCustomizationFromJson(importJsonDraft)
                        statusBanner = if (ok) "Imported customization JSON." else "Invalid SONIQ JSON payload."
                        showPasteImportDialog = false
                    },
                    modifier = Modifier.testTag("confirm_import_profile_btn")
                ) {
                    Text("IMPORT", fontWeight = FontWeight.ExtraBold, color = neo.buttonBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteImportDialog = false }) {
                    Text("CANCEL", color = neo.textSecondary)
                }
            }
        )
    }
}
