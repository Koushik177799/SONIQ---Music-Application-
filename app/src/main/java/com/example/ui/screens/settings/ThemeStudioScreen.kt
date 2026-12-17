package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppThemePreset
import com.example.data.model.CURATED_STUDIO_PALETTES
import com.example.data.model.CustomThemeStudioData
import com.example.data.model.ThemeCategory
import com.example.data.model.ThemeColorSlot
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalFilterChip
import com.example.ui.components.NeoBrutalIconButton
import com.example.ui.components.NeoBrutalPillBadge
import com.example.ui.theme.SoniqThemeEngine
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.SoniqViewModel
import kotlin.math.roundToInt

/**
 * SONIQ Theme Studio:
 * - Live interactive preview of the active theme (cards, buttons, progress bar, tabs, icons)
 * - 15 curated full App Themes (Liquid Glass, Apple Music, Spotify, AMOLED Black, Material You, etc.)
 * - 13-slot Custom Theme Color Editor with HEX input, RGB sliders, and Curated Palettes
 * - Corner radius, border thickness, and shadow offset controls
 * - Save, Rename, Duplicate, Delete custom themes + Reset to default
 */
@Composable
fun ThemeStudioScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val neo = MaterialTheme.neoBrutal
    val settings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val initialSnapshot = remember { viewModel.playerSettings.value }
    val studio = settings.activeCustomTheme

    var selectedCategory by remember { mutableStateOf<ThemeCategory?>(null) } // null = All
    var selectedSlot by remember { mutableStateOf(ThemeColorSlot.PRIMARY) }
    val currentHex = studio.getSlotHex(selectedSlot)
    var hexInput by remember(selectedSlot, currentHex) { mutableStateOf(currentHex) }

    val visiblePresets = remember(selectedCategory) {
        if (selectedCategory == null) AppThemePreset.entries
        else AppThemePreset.entries.filter { it.category == selectedCategory }
    }

    var showSaveDialog by remember { mutableStateOf(false) }
    var saveNameDraft by remember { mutableStateOf("") }
    var renamingTheme by remember { mutableStateOf<CustomThemeStudioData?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    val parsedColor = SoniqThemeEngine.parseHexColorOrNull(currentHex) ?: neo.buttonBg
    val redVal = (parsedColor.red * 255f).roundToInt().coerceIn(0, 255)
    val greenVal = (parsedColor.green * 255f).roundToInt().coerceIn(0, 255)
    val blueVal = (parsedColor.blue * 255f).roundToInt().coerceIn(0, 255)

    fun applySlotHex(newHex: String) {
        viewModel.updateActiveCustomTheme { it.withSlotHex(selectedSlot, newHex) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("theme_studio_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item(key = "ts_header") {
            StudioSubScreenHeader(
                title = "THEME STUDIO",
                subtitle = "${AppThemePreset.entries.size} App Themes & ${ThemeColorSlot.entries.size}-Color Live Customizer",
                onBack = onBack,
                backTag = "theme_studio_back_btn",
                onCancel = {
                    viewModel.restoreSettingsSnapshot(initialSnapshot)
                    onBack()
                },
                cancelTag = "theme_studio_cancel_btn"
            )
        }

        // Live Interactive Theme Preview
        item(key = "ts_live_preview") {
            NeoBrutalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_studio_live_preview"),
                backgroundColor = neo.background,
                cornerRadius = neo.cornerRadius
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "LIVE THEME PREVIEW",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textSecondary
                            )
                            Text(
                                text = if (settings.appThemePreset == AppThemePreset.CUSTOM_THEME) {
                                    "Custom: ${studio.name}"
                                } else {
                                    settings.appThemePreset.displayName
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = neo.textPrimary
                            )
                        }
                        NeoBrutalPillBadge(
                            text = "RESET",
                            backgroundColor = neo.card,
                            textColor = neo.textPrimary,
                            fontSize = 11,
                            cornerRadius = neo.cornerRadius,
                            onClick = { viewModel.resetThemeToDefault() },
                            modifier = Modifier.testTag("theme_studio_reset_btn")
                        )
                    }

                    // Mini Card + Play CTA + Progress Bar + Tab Bar preview
                    NeoBrutalCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = neo.card,
                        cornerRadius = neo.cornerRadius
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(neo.cornerRadius))
                                    .background(neo.yellow)
                                    .border(neo.borderWidth.coerceAtLeast(1.dp), neo.border, RoundedCornerShape(neo.cornerRadius)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = neo.iconPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Midnight Echoes (FLAC)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = neo.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Live color, border & shadow preview",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = neo.textSecondary,
                                    maxLines = 1
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(neo.cornerRadius))
                                    .background(neo.buttonBg)
                                    .border(neo.borderWidth.coerceAtLeast(1.dp), neo.border, RoundedCornerShape(neo.cornerRadius)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = neo.onButtonBg,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Progress & Slider preview bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(neo.card)
                            .border(1.dp, neo.border, RoundedCornerShape(4.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.64f)
                                .height(10.dp)
                                .background(neo.progressBarColor)
                        )
                    }

                    // Selected Tab & Navigation Bar preview strip
                    val previewNavBg = if (neo.navBarBg != Color.Unspecified) neo.navBarBg else neo.card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(neo.cornerRadius))
                            .background(previewNavBg)
                            .border(1.2.dp, neo.border, RoundedCornerShape(neo.cornerRadius))
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(neo.cornerRadius))
                                .background(neo.selectedTabBg)
                                .border(1.5.dp, neo.border, RoundedCornerShape(neo.cornerRadius))
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "HOME",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = neo.onSelectedTabBg
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(neo.cornerRadius))
                                .background(neo.card)
                                .border(1.dp, neo.border.copy(alpha = 0.4f), RoundedCornerShape(neo.cornerRadius))
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "PLAYLISTS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = neo.textSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(neo.cornerRadius))
                                .background(neo.card)
                                .border(1.dp, neo.border.copy(alpha = 0.4f), RoundedCornerShape(neo.cornerRadius))
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "SEARCH",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = neo.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Section 1: 25 Full App Themes Gallery with Category Filters
        item(key = "ts_presets") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "APP THEMES (${AppThemePreset.entries.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textPrimary
                    )
                    Text(
                        text = "Each theme transforms backgrounds, cards, nav bar, borders, shadows, progress bars, tabs & accents.",
                        style = MaterialTheme.typography.bodySmall,
                        color = neo.textSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeoBrutalFilterChip(
                            label = "All (${AppThemePreset.entries.size})",
                            isSelected = selectedCategory == null,
                            selectedBackgroundColor = neo.buttonBg,
                            selectedTextColor = neo.onButtonBg,
                            onClick = { selectedCategory = null },
                            modifier = Modifier.testTag("theme_cat_all")
                        )
                        ThemeCategory.entries.forEach { cat ->
                            val count = remember(cat) { AppThemePreset.entries.count { it.category == cat } }
                            NeoBrutalFilterChip(
                                label = "${cat.displayName} ($count)",
                                isSelected = selectedCategory == cat,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { selectedCategory = cat },
                                modifier = Modifier.testTag("theme_cat_${cat.name.lowercase()}")
                            )
                        }
                    }
                    visiblePresets.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { preset ->
                                val isSelected = settings.appThemePreset == preset
                                val previewSwatch = SoniqThemeEngine.parseHexColorOrNull(preset.primaryHex) ?: neo.buttonBg
                                val previewBg = SoniqThemeEngine.parseHexColorOrNull(preset.backgroundHex) ?: neo.background
                                NeoBrutalCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("app_theme_preset_${preset.name.lowercase()}"),
                                    backgroundColor = if (isSelected) neo.yellow else neo.background,
                                    cornerRadius = neo.cornerRadius,
                                    shadowOffsetX = 2.dp,
                                    shadowOffsetY = 2.dp,
                                    onClick = { viewModel.selectAppThemePreset(preset) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(previewBg)
                                                .border(1.5.dp, neo.border, RoundedCornerShape(4.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(previewSwatch)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = preset.displayName,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (isSelected) neo.onYellow else neo.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = preset.tagline,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = if (isSelected) neo.onYellow.copy(alpha = 0.8f) else neo.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = neo.onYellow,
                                                modifier = Modifier.size(16.dp)
                                            )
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

        // Section 2: 13-Color Slot Customizer (HEX + RGB + Preset Palettes)
        item(key = "ts_color_slots") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${ThemeColorSlot.entries.size}-COLOR CUSTOM EDITOR",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary
                        )
                        NeoBrutalPillBadge(
                            text = "SAVE THEME",
                            backgroundColor = neo.buttonBg,
                            textColor = neo.onButtonBg,
                            fontSize = 11,
                            cornerRadius = neo.cornerRadius,
                            onClick = {
                                saveNameDraft = studio.name.ifBlank { "My Custom Theme" }
                                showSaveDialog = true
                            },
                            modifier = Modifier.testTag("theme_studio_save_btn")
                        )
                    }

                    // Horizontal selector for all 13 color slots
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeColorSlot.entries.forEach { slot ->
                            val slotColor = SoniqThemeEngine.parseHexColorOrNull(studio.getSlotHex(slot)) ?: neo.buttonBg
                            val isSelected = selectedSlot == slot
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(neo.cornerRadius))
                                    .background(if (isSelected) neo.yellow else neo.background)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.2.dp,
                                        color = neo.border,
                                        shape = RoundedCornerShape(neo.cornerRadius)
                                    )
                                    .clickable { selectedSlot = slot }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("theme_slot_${slot.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(slotColor)
                                        .border(1.dp, neo.border, CircleShape)
                                )
                                Text(
                                    text = slot.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isSelected) neo.onYellow else neo.textPrimary
                                )
                            }
                        }
                    }

                    // Active Slot HEX Input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(neo.cornerRadius))
                                .background(parsedColor)
                                .border(2.dp, neo.border, RoundedCornerShape(neo.cornerRadius))
                        )
                        OutlinedTextField(
                            value = hexInput,
                            onValueChange = { raw ->
                                val cleaned = raw.uppercase().take(7)
                                hexInput = cleaned
                                if (SoniqThemeEngine.parseHexColorOrNull(cleaned) != null) {
                                    applySlotHex(cleaned)
                                }
                            },
                            label = { Text("${selectedSlot.label} HEX (#RRGGBB)", fontSize = 11.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = neo.textPrimary,
                                unfocusedTextColor = neo.textPrimary,
                                focusedBorderColor = neo.border,
                                unfocusedBorderColor = neo.border.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_studio_hex_input")
                        )
                    }

                    // RGB Sliders
                    RgbChannelSlider(
                        label = "R",
                        value = redVal,
                        trackColor = Color(0xFFE53935),
                        testTag = "theme_studio_rgb_r"
                    ) { newR ->
                        val hex = String.format("#%02X%02X%02X", newR, greenVal, blueVal)
                        hexInput = hex
                        applySlotHex(hex)
                    }
                    RgbChannelSlider(
                        label = "G",
                        value = greenVal,
                        trackColor = Color(0xFF2E7D32),
                        testTag = "theme_studio_rgb_g"
                    ) { newG ->
                        val hex = String.format("#%02X%02X%02X", redVal, newG, blueVal)
                        hexInput = hex
                        applySlotHex(hex)
                    }
                    RgbChannelSlider(
                        label = "B",
                        value = blueVal,
                        trackColor = Color(0xFF1565C0),
                        testTag = "theme_studio_rgb_b"
                    ) { newB ->
                        val hex = String.format("#%02X%02X%02X", redVal, greenVal, newB)
                        hexInput = hex
                        applySlotHex(hex)
                    }

                    // Quick Color Swatches for active slot
                    val quickHexes = listOf(
                        "#D93829", "#FF2D55", "#1DB954", "#00E5FF", "#7C4DFF",
                        "#F5C542", "#FF6E40", "#0A84FF", "#F4EFE6", "#FFFFFF",
                        "#121318", "#000000"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickHexes.forEach { swatchHex ->
                            val swColor = SoniqThemeEngine.parseHexColorOrNull(swatchHex) ?: Color.Red
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(swColor)
                                    .border(
                                        width = if (currentHex.equals(swatchHex, ignoreCase = true)) 3.dp else 1.5.dp,
                                        color = neo.border,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .clickable {
                                        hexInput = swatchHex
                                        applySlotHex(swatchHex)
                                    }
                            )
                        }
                    }

                    // Corner Radius, Border & Shadow tuning
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Corner Radius", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text("${studio.cornerRadiusDp.roundToInt()} dp", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = studio.cornerRadiusDp,
                        onValueChange = { v -> viewModel.updateActiveCustomTheme { it.copy(cornerRadiusDp = v.roundToInt().toFloat()) } },
                        valueRange = 0f..24f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Border Thickness", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text(String.format("%.1f dp", studio.borderWidthDp), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = studio.borderWidthDp,
                        onValueChange = { v -> viewModel.updateActiveCustomTheme { it.copy(borderWidthDp = v) } },
                        valueRange = 0f..3.5f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Offset Shadow Depth", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text("${studio.shadowOffsetDp.roundToInt()} dp", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = studio.shadowOffsetDp,
                        onValueChange = { v -> viewModel.updateActiveCustomTheme { it.copy(shadowOffsetDp = v.roundToInt().toFloat()) } },
                        valueRange = 0f..6f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )
                }
            }
        }

        // Section 3: Curated Preset Color Palettes
        item(key = "ts_palettes") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CURATED COLOR PALETTES",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CURATED_STUDIO_PALETTES.forEach { pal ->
                            NeoBrutalFilterChip(
                                label = pal.name,
                                isSelected = studio.name == pal.name && settings.appThemePreset == AppThemePreset.CUSTOM_THEME,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = {
                                    viewModel.updateActiveCustomTheme { pal.studioData.copy(id = it.id) }
                                },
                                modifier = Modifier.testTag("studio_palette_${pal.name.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }
            }
        }

        // Section 4: Saved Custom Themes (Apply, Rename, Duplicate, Delete)
        item(key = "ts_saved_themes") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SAVED CUSTOM THEMES (${settings.savedCustomThemes.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary
                        )
                        NeoBrutalIconButton(
                            onClick = {
                                saveNameDraft = "Custom #${settings.savedCustomThemes.size + 1}"
                                showSaveDialog = true
                            },
                            backgroundColor = neo.buttonBg,
                            size = 48.dp,
                            modifier = Modifier.testTag("theme_studio_add_saved_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Save Current Theme", tint = neo.onButtonBg)
                        }
                    }

                    if (settings.savedCustomThemes.isEmpty()) {
                        Text(
                            text = "No custom themes saved yet. Customize colors above and tap SAVE THEME.",
                            style = MaterialTheme.typography.bodySmall,
                            color = neo.textSecondary
                        )
                    } else {
                        settings.savedCustomThemes.forEach { saved ->
                            val isActive = settings.appThemePreset == AppThemePreset.CUSTOM_THEME && studio.id == saved.id
                            NeoBrutalCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("saved_theme_${saved.id}"),
                                backgroundColor = if (isActive) neo.yellow.copy(alpha = 0.25f) else neo.background,
                                cornerRadius = neo.cornerRadius,
                                shadowOffsetX = 2.dp,
                                shadowOffsetY = 2.dp,
                                onClick = { viewModel.applySavedCustomTheme(saved.id) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(SoniqThemeEngine.parseHexColorOrNull(saved.backgroundHex) ?: neo.background)
                                            .border(1.5.dp, neo.border, RoundedCornerShape(4.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(SoniqThemeEngine.parseHexColorOrNull(saved.primaryHex) ?: neo.buttonBg)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = saved.name,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = neo.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${saved.primaryHex} • ${saved.backgroundHex}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = neo.textSecondary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            renamingTheme = saved
                                            renameDraft = saved.name
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Rename Theme", tint = neo.iconPrimary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.duplicateSavedCustomTheme(saved.id) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate Theme", tint = neo.iconPrimary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteSavedCustomTheme(saved.id) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Theme", tint = neo.buttonBg, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 5: Automatic Theme Scheduling (Day / Night)
        item(key = "ts_schedule") {
            val sched = settings.themeSchedule
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AUTOMATIC THEME SCHEDULE",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                            Text(
                                text = "Switch automatically between Day and Night themes by time of day",
                                style = MaterialTheme.typography.bodySmall,
                                color = neo.textSecondary
                            )
                        }
                        Switch(
                            checked = sched.enabled,
                            onCheckedChange = { enabled ->
                                viewModel.updateThemeSchedule { it.copy(enabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg),
                            modifier = Modifier.testTag("theme_schedule_switch")
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Daytime Start Hour", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text(String.format("%02d:00", sched.dayStartHour), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = sched.dayStartHour.toFloat(),
                        onValueChange = { v -> viewModel.updateThemeSchedule { it.copy(dayStartHour = v.roundToInt().coerceIn(5, 11)) } },
                        valueRange = 5f..11f,
                        steps = 5,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor),
                        modifier = Modifier.testTag("theme_schedule_day_hour_slider")
                    )

                    Text("Daytime Theme: ${sched.dayPreset.displayName}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemePreset.entries.filter { !it.isDark }.forEach { preset ->
                            NeoBrutalFilterChip(
                                label = preset.displayName,
                                isSelected = sched.dayPreset == preset,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { viewModel.updateThemeSchedule { it.copy(dayPreset = preset) } }
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Nighttime Start Hour", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text(String.format("%02d:00", sched.nightStartHour), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = sched.nightStartHour.toFloat(),
                        onValueChange = { v -> viewModel.updateThemeSchedule { it.copy(nightStartHour = v.roundToInt().coerceIn(16, 23)) } },
                        valueRange = 16f..23f,
                        steps = 6,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor),
                        modifier = Modifier.testTag("theme_schedule_night_hour_slider")
                    )

                    Text("Nighttime Theme: ${sched.nightPreset.displayName}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemePreset.entries.filter { it.isDark }.forEach { preset ->
                            NeoBrutalFilterChip(
                                label = preset.displayName,
                                isSelected = sched.nightPreset == preset,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updateThemeSchedule { it.copy(nightPreset = preset) } }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = neo.card,
            title = { Text("Save Custom Theme", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary) },
            text = {
                OutlinedTextField(
                    value = saveNameDraft,
                    onValueChange = { saveNameDraft = it },
                    label = { Text("Theme Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("save_theme_name_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.saveCustomTheme(saveNameDraft)
                        showSaveDialog = false
                    },
                    modifier = Modifier.testTag("confirm_save_theme_btn")
                ) {
                    Text("SAVE", fontWeight = FontWeight.ExtraBold, color = neo.buttonBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("CANCEL", color = neo.textSecondary)
                }
            }
        )
    }

    renamingTheme?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingTheme = null },
            containerColor = neo.card,
            title = { Text("Rename Custom Theme", fontWeight = FontWeight.ExtraBold, color = neo.textPrimary) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text("New Theme Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameSavedCustomTheme(target.id, renameDraft)
                    renamingTheme = null
                }) {
                    Text("RENAME", fontWeight = FontWeight.ExtraBold, color = neo.buttonBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingTheme = null }) {
                    Text("CANCEL", color = neo.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun RgbChannelSlider(
    label: String,
    value: Int,
    trackColor: Color,
    testTag: String,
    onValueChange: (Int) -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "$label $value",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = neo.textPrimary,
            modifier = Modifier.width(46.dp)
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = trackColor,
                activeTrackColor = trackColor,
                inactiveTrackColor = neo.border.copy(alpha = 0.2f)
            ),
            modifier = Modifier.weight(1f).testTag(testTag)
        )
    }
}

@Composable
internal fun StudioSubScreenHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    backTag: String,
    onCancel: (() -> Unit)? = null,
    cancelTag: String = "studio_cancel_btn",
    trailingAction: (@Composable () -> Unit)? = null
) {
    val neo = MaterialTheme.neoBrutal
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NeoBrutalIconButton(
            onClick = onBack,
            size = 48.dp,
            cornerRadius = neo.cornerRadius,
            modifier = Modifier.testTag(backTag)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = neo.iconPrimary
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                color = neo.textPrimary,
                maxLines = 1,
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
        if (onCancel != null) {
            NeoBrutalPillBadge(
                text = "CANCEL",
                backgroundColor = neo.card,
                textColor = neo.textPrimary,
                fontSize = 11,
                cornerRadius = neo.cornerRadius,
                horizontalPadding = 10.dp,
                verticalPadding = 8.dp,
                onClick = onCancel,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(cancelTag)
            )
        }
        trailingAction?.invoke()
    }
}
