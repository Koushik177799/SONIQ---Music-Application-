package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.FontCategory
import com.example.data.model.FontRoleTarget
import com.example.data.model.FontStudioSettings
import com.example.data.model.FontWeightPreset
import com.example.data.model.SoniqFontFamily
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalFilterChip
import com.example.ui.components.NeoBrutalIconButton
import com.example.ui.components.NeoBrutalPillBadge
import com.example.ui.theme.fontStudio
import com.example.ui.theme.neoBrutal
import com.example.ui.theme.resolveFontWeightPreset
import com.example.ui.theme.resolveSoniqFontFamily
import com.example.ui.viewmodel.SoniqViewModel
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Dedicated offline Font Studio supporting all 22 bundled SONIQ font families,
 * per-role typography overrides (App-Wide, Headings, Song Titles, Artist Names,
 * Player, Lyrics, Navigation), Font Weight, Font Size Scale, Letter Spacing,
 * and an instant live preview card.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FontStudioScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val neo = MaterialTheme.neoBrutal
    val resolvedFonts = MaterialTheme.fontStudio
    val settings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val initialSnapshot = remember { viewModel.playerSettings.value }
    val studio = settings.fontStudioSettings

    var selectedRole by remember { mutableStateOf(FontRoleTarget.APP_WIDE) }
    var selectedCategory by remember { mutableStateOf<FontCategory?>(null) } // null = All

    val currentRoleFont = remember(studio, selectedRole) {
        studio.getFontForRole(selectedRole)
    }

    val filteredFonts = remember(selectedCategory) {
        if (selectedCategory == null) {
            SoniqFontFamily.entries
        } else {
            SoniqFontFamily.entries.filter { it.category == selectedCategory }
        }
    }

    fun applyFontForSelectedRole(font: SoniqFontFamily) {
        viewModel.updateFontStudioSettings { current ->
            current.withFontForRole(selectedRole, font)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("font_studio_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── Header ───────────────────────────────────────────────────────────
        item(key = "font_studio_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeoBrutalIconButton(
                        onClick = onBack,
                        size = 48.dp,
                        cornerRadius = neo.cornerRadius,
                        modifier = Modifier.testTag("font_studio_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = neo.iconPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    NeoBrutalPillBadge(
                        text = "FONT STUDIO • ${SoniqFontFamily.entries.size}",
                        backgroundColor = neo.buttonBg,
                        textColor = neo.onButtonBg,
                        fontSize = 15,
                        cornerRadius = neo.cornerRadius,
                        horizontalPadding = 14.dp,
                        verticalPadding = 8.dp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeoBrutalPillBadge(
                        text = "CANCEL",
                        backgroundColor = neo.card,
                        textColor = neo.textPrimary,
                        fontSize = 11,
                        cornerRadius = neo.cornerRadius,
                        horizontalPadding = 10.dp,
                        verticalPadding = 8.dp,
                        onClick = {
                            viewModel.restoreSettingsSnapshot(initialSnapshot)
                            onBack()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("font_studio_cancel_btn")
                    )
                    NeoBrutalIconButton(
                        onClick = { viewModel.resetFontStudio() },
                        backgroundColor = neo.yellow,
                        size = 48.dp,
                        cornerRadius = neo.cornerRadius,
                        modifier = Modifier.testTag("font_studio_reset_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "Reset Fonts",
                            tint = neo.onYellow,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // ── Live Typography Preview Card ─────────────────────────────────────
        item(key = "font_studio_live_preview") {
            NeoBrutalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("font_studio_live_preview_card"),
                cornerRadius = neo.cornerRadius
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.TextFields,
                                contentDescription = null,
                                tint = neo.sectionHeaderAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "LIVE TYPOGRAPHY PREVIEW",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = neo.sectionHeaderAccent
                            )
                        }
                        NeoBrutalPillBadge(
                            text = if (studio.useCustomStudioFonts) "CUSTOM ACTIVE" else "THEME DEFAULT",
                            backgroundColor = if (studio.useCustomStudioFonts) neo.cyan else neo.yellow,
                            textColor = if (studio.useCustomStudioFonts) neo.onCyan else neo.onYellow,
                            fontSize = 10,
                            horizontalPadding = 8.dp,
                            verticalPadding = 3.dp
                        )
                    }

                    // Heading sample
                    Text(
                        text = "SONIQ STUDIO COLLECTION",
                        style = MaterialTheme.typography.titleLarge,
                        color = neo.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Song Title & Artist sample
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(neo.background)
                            .border(1.5.dp, neo.border, RoundedCornerShape(4.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Midnight Resonance (24-Bit FLAC)",
                                style = resolvedFonts.trackTitleStyle.copy(
                                    fontStyle = if (studio.italicEnabled) FontStyle.Italic else FontStyle.Normal,
                                    lineHeight = (18f * studio.lineHeightMultiplier).sp
                                ),
                                color = neo.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Aether & The Analog Ensemble • 04:28",
                                style = resolvedFonts.trackSubtitleStyle.copy(
                                    fontStyle = if (studio.italicEnabled) FontStyle.Italic else FontStyle.Normal
                                ),
                                color = neo.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Player & Lyrics sample
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(neo.yellow.copy(alpha = 0.22f))
                                .border(1.2.dp, neo.border, RoundedCornerShape(4.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "LYRICS",
                                style = resolvedFonts.navLabelStyle.copy(fontSize = 9.sp),
                                color = neo.textSecondary
                            )
                            Text(
                                text = "\"Turn the dial up to clarity...\"",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = resolvedFonts.lyricsFamily,
                                    fontWeight = resolveFontWeightPreset(studio.fontWeight),
                                    fontSize = (13f * studio.fontSizeScale).sp
                                ),
                                color = neo.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(neo.cyan.copy(alpha = 0.18f))
                                .border(1.2.dp, neo.border, RoundedCornerShape(4.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "PLAYER & NAV",
                                style = resolvedFonts.navLabelStyle.copy(fontSize = 9.sp),
                                color = neo.textSecondary
                            )
                            Text(
                                text = "HOME • PLAYLISTS • SEARCH",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = resolvedFonts.playerFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = (12f * studio.fontSizeScale).sp
                                ),
                                color = neo.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // ── Role Selector (App-Wide / Headings / Song Titles / Artist / Player / Lyrics / Nav) ──
        item(key = "font_role_selector") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TARGET TEXT ROLE",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.sectionHeaderAccent
                        )
                        Text(
                            text = "Editing: ${selectedRole.displayName}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = neo.textSecondary
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FontRoleTarget.entries.forEach { role ->
                            NeoBrutalFilterChip(
                                label = role.displayName,
                                isSelected = selectedRole == role,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { selectedRole = role },
                                modifier = Modifier.testTag("font_role_${role.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Current: ${currentRoleFont.displayName}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = neo.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedRole != FontRoleTarget.APP_WIDE && currentRoleFont != studio.appWideFont) {
                            NeoBrutalPillBadge(
                                text = "MATCH APP-WIDE",
                                backgroundColor = neo.background,
                                textColor = neo.textPrimary,
                                fontSize = 10,
                                horizontalPadding = 8.dp,
                                verticalPadding = 5.dp,
                                onClick = {
                                    viewModel.updateFontStudioSettings { current ->
                                        current.withFontForRole(selectedRole, current.appWideFont)
                                    }
                                },
                                modifier = Modifier.testTag("font_role_inherit_btn")
                            )
                        }
                        NeoBrutalPillBadge(
                            text = "APPLY TO ALL",
                            backgroundColor = neo.yellow,
                            textColor = neo.onYellow,
                            fontSize = 10,
                            horizontalPadding = 8.dp,
                            verticalPadding = 5.dp,
                            onClick = {
                                viewModel.applyFontToAllRoles(currentRoleFont)
                            },
                            modifier = Modifier.testTag("font_apply_all_btn")
                        )
                    }
                }
            }
        }

        // ── Weight, Font Size Scale & Letter Spacing Controls ────────────────
        item(key = "font_tuning_controls") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "WEIGHT, SCALE & SPACING",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.sectionHeaderAccent
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FontWeightPreset.entries.forEach { preset ->
                            NeoBrutalFilterChip(
                                label = preset.displayName,
                                isSelected = studio.fontWeight == preset,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = {
                                    viewModel.updateFontStudioSettings {
                                        it.copy(useCustomStudioFonts = true, fontWeight = preset)
                                    }
                                },
                                modifier = Modifier.testTag("font_weight_${preset.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = neo.border.copy(alpha = 0.4f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Font Size Scale", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 13.sp)
                        Text("${(studio.fontSizeScale * 100f).roundToInt()}%", fontWeight = FontWeight.ExtraBold, color = neo.buttonBg, fontSize = 13.sp)
                    }
                    Slider(
                        value = studio.fontSizeScale,
                        onValueChange = { scale ->
                            viewModel.updateFontStudioSettings {
                                it.copy(useCustomStudioFonts = true, fontSizeScale = scale)
                            }
                        },
                        valueRange = 0.85f..1.30f,
                        colors = SliderDefaults.colors(thumbColor = neo.buttonBg, activeTrackColor = neo.buttonBg),
                        modifier = Modifier.testTag("font_size_scale_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Letter Spacing", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 13.sp)
                        Text(
                            text = String.format(Locale.US, "%+.2f sp", studio.letterSpacingSp),
                            fontWeight = FontWeight.ExtraBold,
                            color = neo.buttonBg,
                            fontSize = 13.sp
                        )
                    }
                    Slider(
                        value = studio.letterSpacingSp,
                        onValueChange = { sp ->
                            viewModel.updateFontStudioSettings {
                                it.copy(useCustomStudioFonts = true, letterSpacingSp = sp)
                            }
                        },
                        valueRange = -0.5f..2.5f,
                        colors = SliderDefaults.colors(thumbColor = neo.cyan, activeTrackColor = neo.cyan),
                        modifier = Modifier.testTag("font_letter_spacing_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Line Height Multiplier", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 13.sp)
                        Text(
                            text = String.format(Locale.US, "%.2fx", studio.lineHeightMultiplier),
                            fontWeight = FontWeight.ExtraBold,
                            color = neo.buttonBg,
                            fontSize = 13.sp
                        )
                    }
                    Slider(
                        value = studio.lineHeightMultiplier,
                        onValueChange = { mult ->
                            viewModel.updateFontStudioSettings {
                                it.copy(useCustomStudioFonts = true, lineHeightMultiplier = mult)
                            }
                        },
                        valueRange = 1.0f..1.8f,
                        colors = SliderDefaults.colors(thumbColor = neo.buttonBg, activeTrackColor = neo.buttonBg),
                        modifier = Modifier.testTag("font_line_height_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Italic Styling", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 13.sp)
                        Switch(
                            checked = studio.italicEnabled,
                            onCheckedChange = { italic ->
                                viewModel.updateFontStudioSettings {
                                    it.copy(useCustomStudioFonts = true, italicEnabled = italic)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg),
                            modifier = Modifier.testTag("font_italic_switch")
                        )
                    }
                }
            }
        }

        // ── Category Filter Chips ────────────────────────────────────────────
        item(key = "font_category_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeoBrutalFilterChip(
                    label = "All (${SoniqFontFamily.entries.size})",
                    isSelected = selectedCategory == null,
                    selectedBackgroundColor = neo.buttonBg,
                    selectedTextColor = neo.onButtonBg,
                    onClick = { selectedCategory = null },
                    modifier = Modifier.testTag("font_category_all")
                )
                FontCategory.entries.forEach { cat ->
                    val count = remember(cat) { SoniqFontFamily.entries.count { it.category == cat } }
                    NeoBrutalFilterChip(
                        label = "${cat.displayName} ($count)",
                        isSelected = selectedCategory == cat,
                        selectedBackgroundColor = neo.yellow,
                        selectedTextColor = neo.onYellow,
                        onClick = { selectedCategory = cat },
                        modifier = Modifier.testTag("font_category_${cat.name.lowercase()}")
                    )
                }
            }
        }

        // ── Bundled Offline Font Library Cards ───────────────────────────────
        items(
            items = filteredFonts,
            key = { it.name },
            contentType = { "font_family_card" }
        ) { fontOption ->
            val isSelected = currentRoleFont == fontOption
            val previewFamily = remember(fontOption) { resolveSoniqFontFamily(fontOption) }
            val previewWeight = remember(studio.fontWeight) { resolveFontWeightPreset(studio.fontWeight) }

            NeoBrutalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("font_card_${fontOption.name.lowercase()}"),
                backgroundColor = if (isSelected) neo.yellow.copy(alpha = 0.30f) else neo.card,
                cornerRadius = neo.cornerRadius,
                onClick = { applyFontForSelectedRole(fontOption) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = fontOption.displayName,
                                fontFamily = previewFamily,
                                fontWeight = previewWeight,
                                fontSize = 17.sp,
                                color = neo.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(neo.background)
                                    .border(1.dp, neo.border, RoundedCornerShape(3.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = fontOption.category.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = neo.textSecondary
                                )
                            }
                        }
                        Text(
                            text = fontOption.previewLine,
                            fontFamily = previewFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = neo.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(neo.buttonBg)
                                .border(1.5.dp, neo.border, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected Font",
                                tint = neo.onButtonBg,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(4.dp))
                                .background(neo.background)
                                .border(1.2.dp, neo.border, RoundedCornerShape(4.dp))
                                .clickable { viewModel.applyFontToAllRoles(fontOption) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "ALL",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                color = neo.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
