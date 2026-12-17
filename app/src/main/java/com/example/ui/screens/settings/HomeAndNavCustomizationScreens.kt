package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.HomeLayoutMode
import com.example.data.model.HomeSectionId
import com.example.data.model.NavAnimationStyle
import com.example.data.model.NavIconPack
import com.example.data.model.NavigationLayoutMode
import com.example.data.model.SongCardStyle
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalFilterChip
import com.example.ui.components.NeoBrutalPillBadge
import com.example.ui.theme.SoniqThemeEngine
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.MainNavDestination
import com.example.ui.viewmodel.SoniqViewModel
import kotlin.math.roundToInt

/**
 * Home Screen Customization Studio:
 * - Live Home Layout Preview (List vs 2/3/4 Grid + Card Style + Artwork Size)
 * - Reorder Home sections (Up/Down buttons for reliable touch & accessibility)
 * - Toggle visibility for Recently Played, Recently Added, Favourites, Albums, Artists, Playlists, Recommended Local, All Songs
 * - Artwork size & Section spacing sliders
 */
@Composable
fun HomeCustomizationScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val neo = MaterialTheme.neoBrutal
    val settings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val initialSnapshot = remember { viewModel.playerSettings.value }
    val home = settings.homeCustomization

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("home_customization_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "hc_header") {
            StudioSubScreenHeader(
                title = "HOME CUSTOMIZATION",
                subtitle = "Layout, Sections, Card Styles & Spacing",
                onBack = onBack,
                backTag = "home_cust_back_btn",
                onCancel = {
                    viewModel.restoreSettingsSnapshot(initialSnapshot)
                    onBack()
                },
                cancelTag = "home_cust_cancel_btn"
            )
        }

        // Live Home Layout Preview
        item(key = "hc_preview") {
            NeoBrutalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_cust_live_preview"),
                backgroundColor = neo.background,
                cornerRadius = neo.cornerRadius
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(home.sectionSpacingDp.coerceIn(4, 14).dp)
                ) {
                    Text(
                        text = "LIVE HOME PREVIEW • ${home.layoutMode.displayName.uppercase()} (${home.songCardStyle.displayName})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textSecondary
                    )
                    if (home.layoutMode == HomeLayoutMode.GRID) {
                        val cols = home.gridColumns.coerceIn(2, 4)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            repeat(cols) { idx ->
                                NeoBrutalCard(
                                    modifier = Modifier.weight(1f),
                                    backgroundColor = neo.card,
                                    cornerRadius = neo.cornerRadius
                                ) {
                                    Column(
                                        modifier = Modifier.padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (idx == 0) neo.yellow else neo.buttonBg.copy(alpha = 0.25f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = neo.iconPrimary, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Track ${idx + 1}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary, maxLines = 1)
                                    }
                                }
                            }
                        }
                    } else {
                        NeoBrutalCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = neo.card,
                            cornerRadius = neo.cornerRadius
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(home.artworkSizeDp.coerceIn(38, 64).dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(neo.yellow)
                                        .border(1.5.dp, neo.border, RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = neo.onYellow)
                                }
                                Column {
                                    Text("Sample Local Track", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                                    Text("Artwork ${home.artworkSizeDp}dp • Gap ${home.sectionSpacingDp}dp", style = MaterialTheme.typography.labelSmall, color = neo.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Layout Mode & Grid Columns
        item(key = "hc_layout") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("HOME LAYOUT", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HomeLayoutMode.entries.forEach { mode ->
                            NeoBrutalFilterChip(
                                label = mode.displayName,
                                isSelected = home.layoutMode == mode,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updateHomeCustomization { it.copy(layoutMode = mode) } },
                                modifier = Modifier.testTag("home_layout_${mode.name.lowercase()}")
                            )
                        }
                    }
                    if (home.layoutMode == HomeLayoutMode.GRID) {
                        Text("Grid Columns", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 3, 4).forEach { cols ->
                                NeoBrutalFilterChip(
                                    label = "$cols Columns",
                                    isSelected = home.gridColumns == cols,
                                    selectedBackgroundColor = neo.yellow,
                                    selectedTextColor = neo.onYellow,
                                    onClick = { viewModel.updateHomeCustomization { it.copy(gridColumns = cols) } },
                                    modifier = Modifier.testTag("home_grid_cols_$cols")
                                )
                            }
                        }
                    }

                    Text("Card Style", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SongCardStyle.entries.forEach { style ->
                            NeoBrutalFilterChip(
                                label = style.displayName,
                                isSelected = home.songCardStyle == style,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updateHomeCustomization { it.copy(songCardStyle = style) } },
                                modifier = Modifier.testTag("home_card_style_${style.name.lowercase()}")
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Artwork Size", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text("${home.artworkSizeDp} dp", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = home.artworkSizeDp.toFloat(),
                        onValueChange = { v -> viewModel.updateHomeCustomization { it.copy(artworkSizeDp = v.roundToInt()) } },
                        valueRange = 38f..68f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Section Spacing", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text("${home.sectionSpacingDp} dp", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = home.sectionSpacingDp.toFloat(),
                        onValueChange = { v -> viewModel.updateHomeCustomization { it.copy(sectionSpacingDp = v.roundToInt()) } },
                        valueRange = 4f..22f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Card Corner Radius", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text(if (home.cardCornerRadiusDp < 0) "Theme Default" else "${home.cardCornerRadiusDp} dp", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = home.cardCornerRadiusDp.toFloat(),
                        onValueChange = { v -> viewModel.updateHomeCustomization { it.copy(cardCornerRadiusDp = v.roundToInt().coerceIn(-1, 24)) } },
                        valueRange = -1f..24f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor),
                        modifier = Modifier.testTag("home_card_corner_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Compact Home Density", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                            Text("Tighter card padding and shelf spacing", style = MaterialTheme.typography.labelSmall, color = neo.textSecondary)
                        }
                        Switch(
                            checked = home.compactMode,
                            onCheckedChange = { checked -> viewModel.updateHomeCustomization { it.copy(compactMode = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg),
                            modifier = Modifier.testTag("home_compact_mode_switch")
                        )
                    }
                }
            }
        }

        // Reorderable (Drag-and-Drop + Up/Down), Custom-Titled & Toggleable Home Sections
        item(key = "hc_sections") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("HOME SECTIONS, ORDER & TITLES", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                    Text(
                        text = "Drag handle or tap arrows to reorder shelves, customize headings, or toggle visibility.",
                        style = MaterialTheme.typography.bodySmall,
                        color = neo.textSecondary
                    )
                    home.sectionOrder.forEachIndexed { idx, section ->
                        val isVisible = home.isSectionVisible(section)
                        val customTitle = home.customSectionTitles[section].orEmpty()
                        var dragAccum by remember(section, home.sectionOrder) { mutableFloatStateOf(0f) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(neo.cornerRadius))
                                .background(neo.background)
                                .border(1.2.dp, neo.border.copy(alpha = 0.6f), RoundedCornerShape(neo.cornerRadius))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .pointerInput(section, home.sectionOrder) {
                                            detectVerticalDragGestures(
                                                onDragStart = { dragAccum = 0f },
                                                onDragEnd = { dragAccum = 0f },
                                                onDragCancel = { dragAccum = 0f },
                                                onVerticalDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragAccum += dragAmount
                                                    val stepThreshold = 72f
                                                    if (dragAccum > stepThreshold && idx < home.sectionOrder.lastIndex) {
                                                        dragAccum = 0f
                                                        viewModel.updateHomeCustomization { cur ->
                                                            val curIdx = cur.sectionOrder.indexOf(section)
                                                            if (curIdx in 0 until cur.sectionOrder.lastIndex) {
                                                                val list = cur.sectionOrder.toMutableList()
                                                                val moved = list.removeAt(curIdx)
                                                                list.add(curIdx + 1, moved)
                                                                cur.copy(sectionOrder = list)
                                                            } else cur
                                                        }
                                                    } else if (dragAccum < -stepThreshold && idx > 0) {
                                                        dragAccum = 0f
                                                        viewModel.updateHomeCustomization { cur ->
                                                            val curIdx = cur.sectionOrder.indexOf(section)
                                                            if (curIdx > 0) {
                                                                val list = cur.sectionOrder.toMutableList()
                                                                val moved = list.removeAt(curIdx)
                                                                list.add(curIdx - 1, moved)
                                                                cur.copy(sectionOrder = list)
                                                            } else cur
                                                        }
                                                    }
                                                }
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.DragHandle, contentDescription = "Drag to reorder ${section.displayName}", tint = neo.textSecondary, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = section.displayName,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = neo.textPrimary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            viewModel.updateHomeCustomization { cur ->
                                                val list = cur.sectionOrder.toMutableList()
                                                val item = list.removeAt(idx)
                                                list.add(idx - 1, item)
                                                cur.copy(sectionOrder = list)
                                            }
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(48.dp).testTag("home_section_up_${section.name.lowercase()}")
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", tint = if (idx > 0) neo.iconPrimary else neo.textSecondary.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < home.sectionOrder.lastIndex) {
                                            viewModel.updateHomeCustomization { cur ->
                                                val list = cur.sectionOrder.toMutableList()
                                                val item = list.removeAt(idx)
                                                list.add(idx + 1, item)
                                                cur.copy(sectionOrder = list)
                                            }
                                        }
                                    },
                                    enabled = idx < home.sectionOrder.lastIndex,
                                    modifier = Modifier.size(48.dp).testTag("home_section_down_${section.name.lowercase()}")
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", tint = if (idx < home.sectionOrder.lastIndex) neo.iconPrimary else neo.textSecondary.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
                                }
                                Switch(
                                    checked = isVisible,
                                    onCheckedChange = { checked ->
                                        viewModel.updateHomeCustomization { it.withSectionVisibility(section, checked) }
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg),
                                    modifier = Modifier.testTag("home_section_toggle_${section.name.lowercase()}")
                                )
                            }
                            if (section != HomeSectionId.ALL_SONGS) {
                                OutlinedTextField(
                                    value = customTitle,
                                    onValueChange = { raw ->
                                        viewModel.updateHomeCustomization { cur ->
                                            val updated = cur.customSectionTitles.toMutableMap()
                                            if (raw.isBlank()) updated.remove(section) else updated[section] = raw.take(26)
                                            cur.copy(customSectionTitles = updated)
                                        }
                                    },
                                    placeholder = { Text("Custom title (default: ${section.displayName})", fontSize = 11.sp) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = neo.textPrimary,
                                        unfocusedTextColor = neo.textPrimary,
                                        focusedBorderColor = neo.border,
                                        unfocusedBorderColor = neo.border.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("home_section_title_input_${section.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Navigation Customization Studio:
 * - Live Navigation Preview
 * - 5 Navigation Layouts (Floating, Docked, Minimal Icons, Top Tab Strip, Side Rail)
 * - 4 Navigation Icon Packs
 * - Reorder tabs, Hide/Show tabs (Settings always protected; hidden tabs stay reachable via Home menu)
 * - Rename tab labels + custom bar/selected/unselected colors
 */
@Composable
fun NavigationCustomizationScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val neo = MaterialTheme.neoBrutal
    val settings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val initialSnapshot = remember { viewModel.playerSettings.value }
    val nav = settings.navCustomization
    val visibleOrder = settings.navTabOrder.filterNot { it in settings.hiddenNavTabs && it != MainNavDestination.SETTINGS.name }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("nav_customization_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "nc_header") {
            StudioSubScreenHeader(
                title = "NAVIGATION STUDIO",
                subtitle = "Layouts, Tab Order, Labels, Icon Packs & Colors",
                onBack = onBack,
                backTag = "nav_cust_back_btn",
                onCancel = {
                    viewModel.restoreSettingsSnapshot(initialSnapshot)
                    onBack()
                },
                cancelTag = "nav_cust_cancel_btn"
            )
        }

        // Live Preview of Nav Bar
        item(key = "nc_preview") {
            val barBg = SoniqThemeEngine.parseHexColorOrNull(nav.navBarBgHex) ?: neo.card
            val selBg = SoniqThemeEngine.parseHexColorOrNull(nav.selectedTabBgHex) ?: neo.selectedTabBg
            val selIcon = SoniqThemeEngine.parseHexColorOrNull(nav.selectedIconColorHex)
                ?: SoniqThemeEngine.accessibleForegroundOn(selBg)
            val unselIcon = SoniqThemeEngine.parseHexColorOrNull(nav.unselectedIconColorHex) ?: neo.textSecondary

            NeoBrutalCard(
                modifier = Modifier.fillMaxWidth().testTag("nav_cust_live_preview"),
                backgroundColor = neo.background,
                cornerRadius = neo.cornerRadius
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "LIVE PREVIEW • ${nav.layoutMode.displayName.uppercase()} • ${nav.iconPack.displayName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(if (nav.layoutMode == NavigationLayoutMode.BOTTOM_FLOATING) 16.dp else 4.dp))
                            .background(barBg)
                            .border(1.5.dp, neo.border, RoundedCornerShape(if (nav.layoutMode == NavigationLayoutMode.BOTTOM_FLOATING) 16.dp else 4.dp))
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        visibleOrder.forEachIndexed { idx, name ->
                            val isSel = idx == 0
                            val icon = when (name) {
                                MainNavDestination.HOME.name -> Icons.Default.Home
                                MainNavDestination.LIBRARY.name -> Icons.Default.LibraryMusic
                                MainNavDestination.SEARCH.name -> Icons.Default.Search
                                else -> Icons.Default.Settings
                            }
                            val label = nav.customLabels[name]?.takeIf { it.isNotBlank() } ?: when (name) {
                                MainNavDestination.HOME.name -> "Home"
                                MainNavDestination.LIBRARY.name -> "Playlists"
                                MainNavDestination.SEARCH.name -> "Search"
                                else -> "Settings"
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isSel) selBg else Color.Transparent)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = if (isSel) selIcon else unselIcon, modifier = Modifier.size(16.dp))
                                if (nav.showLabels && nav.layoutMode != NavigationLayoutMode.BOTTOM_MINIMAL) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                        color = if (isSel) selIcon else unselIcon,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Layout Mode & Icon Pack
        item(key = "nc_layouts") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("NAVIGATION LAYOUT", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NavigationLayoutMode.entries.forEach { mode ->
                            NeoBrutalFilterChip(
                                label = mode.displayName,
                                isSelected = nav.layoutMode == mode,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updateNavCustomization { it.copy(layoutMode = mode) } },
                                modifier = Modifier.testTag("nav_layout_${mode.name.lowercase()}")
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
                                isSelected = nav.iconPack == pack,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { viewModel.updateNavCustomization { it.copy(iconPack = pack) } },
                                modifier = Modifier.testTag("nav_icon_pack_${pack.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Tab Labels", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Switch(
                            checked = nav.showLabels,
                            onCheckedChange = { checked -> viewModel.updateNavCustomization { it.copy(showLabels = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Compact Navigation Mode", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Switch(
                            checked = nav.compactMode,
                            onCheckedChange = { checked -> viewModel.updateNavCustomization { it.copy(compactMode = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg),
                            modifier = Modifier.testTag("nav_compact_switch")
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Navigation Bar Height", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text("${nav.navBarHeightDp} dp", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = nav.navBarHeightDp.toFloat(),
                        onValueChange = { v -> viewModel.updateNavCustomization { it.copy(navBarHeightDp = v.roundToInt().coerceIn(48, 84)) } },
                        valueRange = 48f..84f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor),
                        modifier = Modifier.testTag("nav_height_slider")
                    )

                    Text("TAB SELECTION ANIMATION", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NavAnimationStyle.entries.forEach { anim ->
                            NeoBrutalFilterChip(
                                label = anim.displayName,
                                isSelected = nav.navAnimationStyle == anim,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { viewModel.updateNavCustomization { it.copy(navAnimationStyle = anim) } },
                                modifier = Modifier.testTag("nav_anim_${anim.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Tab Order, Visibility & Custom Labels
        item(key = "nc_tabs") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("TABS, ORDER & LABELS", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                    Text(
                        text = "Settings stays pinned so you can never get locked out. Hidden tabs remain accessible in the Home ⋮ menu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = neo.textSecondary
                    )
                    settings.navTabOrder.forEachIndexed { idx, tabName ->
                        val isSettings = tabName == MainNavDestination.SETTINGS.name
                        val isHidden = tabName in settings.hiddenNavTabs
                        val currentLabel = nav.customLabels[tabName].orEmpty()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(neo.cornerRadius))
                                .background(neo.background)
                                .border(1.2.dp, neo.border.copy(alpha = 0.6f), RoundedCornerShape(neo.cornerRadius))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tabName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = neo.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val updated = settings.navTabOrder.toMutableList()
                                            val moved = updated.removeAt(idx)
                                            updated.add(idx - 1, moved)
                                            viewModel.updateNavTabs(updated, settings.hiddenNavTabs)
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move Tab Up", tint = neo.iconPrimary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < settings.navTabOrder.lastIndex) {
                                            val updated = settings.navTabOrder.toMutableList()
                                            val moved = updated.removeAt(idx)
                                            updated.add(idx + 1, moved)
                                            viewModel.updateNavTabs(updated, settings.hiddenNavTabs)
                                        }
                                    },
                                    enabled = idx < settings.navTabOrder.lastIndex,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move Tab Down", tint = neo.iconPrimary, modifier = Modifier.size(18.dp))
                                }
                                if (!isSettings) {
                                    Switch(
                                        checked = !isHidden,
                                        onCheckedChange = { checked ->
                                            val nextHidden = settings.hiddenNavTabs.toMutableSet()
                                            if (checked) nextHidden.remove(tabName) else nextHidden.add(tabName)
                                            viewModel.updateNavTabs(settings.navTabOrder, nextHidden)
                                        },
                                        colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg),
                                        modifier = Modifier.testTag("nav_tab_toggle_${tabName.lowercase()}")
                                    )
                                } else {
                                    NeoBrutalPillBadge(
                                        text = "PINNED",
                                        backgroundColor = neo.yellow,
                                        textColor = neo.onYellow,
                                        fontSize = 10
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = currentLabel,
                                onValueChange = { newText ->
                                    viewModel.updateNavCustomization { cur ->
                                        val updated = cur.customLabels.toMutableMap()
                                        if (newText.isBlank()) updated.remove(tabName) else updated[tabName] = newText.take(14)
                                        cur.copy(customLabels = updated)
                                    }
                                },
                                placeholder = { Text("Custom label (optional)", fontSize = 12.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = neo.textPrimary,
                                    unfocusedTextColor = neo.textPrimary,
                                    focusedBorderColor = neo.border,
                                    unfocusedBorderColor = neo.border.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("nav_label_input_${tabName.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Custom Nav Colors
        item(key = "nc_colors") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("CUSTOM NAV COLORS", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                        NeoBrutalPillBadge(
                            text = "RESET",
                            backgroundColor = neo.background,
                            textColor = neo.textPrimary,
                            fontSize = 11,
                            onClick = {
                                viewModel.updateNavCustomization {
                                    it.copy(selectedTabBgHex = "", navBarBgHex = "", selectedIconColorHex = "", unselectedIconColorHex = "")
                                }
                            }
                        )
                    }
                    NavColorHexRow("Selected Tab HEX", nav.selectedTabBgHex) { hex ->
                        viewModel.updateNavCustomization { it.copy(selectedTabBgHex = hex) }
                    }
                    NavColorHexRow("Bar Surface HEX", nav.navBarBgHex) { hex ->
                        viewModel.updateNavCustomization { it.copy(navBarBgHex = hex) }
                    }
                    NavColorHexRow("Selected Icon HEX", nav.selectedIconColorHex) { hex ->
                        viewModel.updateNavCustomization { it.copy(selectedIconColorHex = hex) }
                    }
                    NavColorHexRow("Unselected Icon HEX", nav.unselectedIconColorHex) { hex ->
                        viewModel.updateNavCustomization { it.copy(unselectedIconColorHex = hex) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavColorHexRow(label: String, value: String, onValueChange: (String) -> Unit) {
    val neo = MaterialTheme.neoBrutal
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val parsed = SoniqThemeEngine.parseHexColorOrNull(value)
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(parsed ?: neo.card)
                .border(1.5.dp, neo.border, RoundedCornerShape(4.dp))
        )
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(it.uppercase().take(7)) },
            label = { Text(label, fontSize = 11.sp) },
            placeholder = { Text("Theme Default", fontSize = 12.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = neo.textPrimary,
                unfocusedTextColor = neo.textPrimary,
                focusedBorderColor = neo.border,
                unfocusedBorderColor = neo.border.copy(alpha = 0.5f)
            ),
            modifier = Modifier.weight(1f)
        )
    }
}
