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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ArtworkStyle
import com.example.data.model.FullPlayerLayoutStyle
import com.example.data.model.LyricsAlignment
import com.example.data.model.LyricsAnimationStyle
import com.example.data.model.LyricsBackgroundStyle
import com.example.data.model.LyricsFontFamily
import com.example.data.model.LyricsFontWeight
import com.example.data.model.LyricsHighlightColor
import com.example.data.model.PlaybackControlArrangement
import com.example.data.model.PlayerBackgroundStyle
import com.example.data.model.PlayerButtonShape
import com.example.data.model.PlayerControlPosition
import com.example.data.model.ProgressBarStyle
import com.example.data.model.SoniqFontFamily
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalFilterChip
import com.example.ui.components.NeoBrutalPillBadge
import com.example.ui.components.NeoBrutalSeekBar
import com.example.ui.theme.SoniqThemeEngine
import com.example.ui.theme.neoBrutal
import com.example.ui.theme.resolveLyricsFontFamily
import com.example.ui.theme.resolveSoniqFontFamily
import com.example.ui.viewmodel.SoniqViewModel
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Music Player Customization Studio:
 * - Live interactive Now Playing & Mini-Player Preview
 * - 6 Full Player Layouts, Artwork Style / Size / Corner Radius
 * - 4 Background Styles, 4 Button Shapes + Custom Button Color
 * - 4 Progress Bar Styles, 3 Playback Control Arrangements
 * - Title & Artist Typography Sizes, Mini-Player Height & Artwork Size, Animations toggle
 */
@Composable
fun PlayerCustomizationScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val neo = MaterialTheme.neoBrutal
    val settings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val initialSnapshot = remember { viewModel.playerSettings.value }
    val player = settings.playerCustomization
    val primaryBtnColor = SoniqThemeEngine.parseHexColorOrNull(player.buttonColorHex) ?: neo.buttonBg
    val primaryBtnContent = SoniqThemeEngine.accessibleForegroundOn(primaryBtnColor)
    val btnCorner = when (player.buttonShape) {
        PlayerButtonShape.RECTANGULAR -> 4.dp
        PlayerButtonShape.ROUNDED_SQUARE -> 12.dp
        PlayerButtonShape.PILL -> 20.dp
        PlayerButtonShape.CIRCLE -> 999.dp
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("player_customization_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "pc_header") {
            StudioSubScreenHeader(
                title = "PLAYER STUDIO",
                subtitle = "10 Layouts, Artwork, Seek Bar, Controls & Info",
                onBack = onBack,
                backTag = "player_cust_back_btn",
                onCancel = {
                    viewModel.restoreSettingsSnapshot(initialSnapshot)
                    onBack()
                },
                cancelTag = "player_cust_cancel_btn"
            )
        }

        // Live Full Player Preview
        item(key = "pc_preview") {
            val previewBg = when (player.backgroundStyle) {
                PlayerBackgroundStyle.SOLID_THEME -> Modifier.background(neo.background)
                PlayerBackgroundStyle.ARTWORK_GRADIENT -> Modifier.background(
                    Brush.verticalGradient(listOf(primaryBtnColor.copy(alpha = 0.25f), neo.background))
                )
                PlayerBackgroundStyle.AMBIENT_GLOW -> Modifier.background(
                    Brush.verticalGradient(listOf(neo.yellow.copy(alpha = 0.22f), neo.background))
                )
                PlayerBackgroundStyle.AMOLED_PURE -> Modifier.background(Color.Black)
            }
            NeoBrutalCard(
                modifier = Modifier.fillMaxWidth().testTag("player_cust_live_preview"),
                backgroundColor = Color.Transparent,
                cornerRadius = neo.cornerRadius
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(previewBg)
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "LIVE PLAYER PREVIEW • ${player.layoutStyle.displayName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textSecondary
                    )
                    Box(
                        modifier = Modifier
                            .size((72f * player.artworkSizeFraction.coerceIn(0.6f, 0.9f) + 24f).dp)
                            .clip(RoundedCornerShape(player.artworkCornerRadiusDp.coerceIn(0, 32).dp))
                            .background(neo.yellow)
                            .border(2.dp, neo.border, RoundedCornerShape(player.artworkCornerRadiusDp.coerceIn(0, 32).dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = neo.onYellow, modifier = Modifier.size(34.dp))
                    }
                    Text(
                        text = "Golden Hour (24-bit FLAC)",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (player.titleBold) FontWeight.Black else FontWeight.SemiBold,
                            fontSize = player.titleFontSizeSp.coerceIn(14f, 24f).sp
                        ),
                        color = if (player.backgroundStyle == PlayerBackgroundStyle.AMOLED_PURE) Color.White else neo.textPrimary
                    )
                    Text(
                        text = "SONIQ Studio Reference",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = player.artistFontSizeSp.coerceIn(11f, 18f).sp),
                        color = neo.textSecondary
                    )
                    NeoBrutalSeekBar(
                        progress = 0.58f,
                        onSeekingChange = { _, _ -> },
                        onSeekFinished = {},
                        progressBarStyle = player.progressBarStyle,
                        activeColorOverride = neo.progressBarColor
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(btnCorner.coerceAtMost(19.dp)))
                                .background(neo.card)
                                .border(1.5.dp, neo.border, RoundedCornerShape(btnCorner.coerceAtMost(19.dp))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = null, tint = neo.iconPrimary, modifier = Modifier.size(20.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(btnCorner.coerceAtMost(24.dp)))
                                .background(primaryBtnColor)
                                .border(2.dp, neo.border, RoundedCornerShape(btnCorner.coerceAtMost(24.dp))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = primaryBtnContent, modifier = Modifier.size(26.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(btnCorner.coerceAtMost(19.dp)))
                                .background(neo.card)
                                .border(1.5.dp, neo.border, RoundedCornerShape(btnCorner.coerceAtMost(19.dp))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = null, tint = neo.iconPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // Layout, Background, Artwork Style
        item(key = "pc_layouts") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("PLAYER LAYOUT STYLE", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FullPlayerLayoutStyle.entries.forEach { layout ->
                            NeoBrutalFilterChip(
                                label = layout.displayName,
                                isSelected = player.layoutStyle == layout,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updatePlayerCustomization { it.copy(layoutStyle = layout) } },
                                modifier = Modifier.testTag("player_layout_${layout.name.lowercase()}")
                            )
                        }
                    }

                    Text("PLAYER BACKGROUND STYLE", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerBackgroundStyle.entries.forEach { bg ->
                            NeoBrutalFilterChip(
                                label = bg.displayName,
                                isSelected = player.backgroundStyle == bg,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { viewModel.updatePlayerCustomization { it.copy(backgroundStyle = bg) } },
                                modifier = Modifier.testTag("player_bg_${bg.name.lowercase()}")
                            )
                        }
                    }

                    Text("ALBUM ARTWORK FRAME", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArtworkStyle.entries.forEach { artStyle ->
                            NeoBrutalFilterChip(
                                label = artStyle.displayName,
                                isSelected = settings.artworkStyle == artStyle,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updateArtworkStyle(artStyle) }
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Artwork Size", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text("${(player.artworkSizeFraction * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = player.artworkSizeFraction,
                        onValueChange = { v -> viewModel.updatePlayerCustomization { it.copy(artworkSizeFraction = v) } },
                        valueRange = 0.55f..0.90f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Artwork Corner Radius", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text("${player.artworkCornerRadiusDp} dp", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = player.artworkCornerRadiusDp.toFloat(),
                        onValueChange = { v -> viewModel.updatePlayerCustomization { it.copy(artworkCornerRadiusDp = v.roundToInt()) } },
                        valueRange = 0f..32f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )
                }
            }
        }

        // Progress Bar, Button Shape, Control Arrangement, Typography & Mini-Player
        item(key = "pc_controls") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("PROGRESS BAR STYLE", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProgressBarStyle.entries.forEach { style ->
                            NeoBrutalFilterChip(
                                label = style.displayName,
                                isSelected = player.progressBarStyle == style,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updatePlayerCustomization { it.copy(progressBarStyle = style) } },
                                modifier = Modifier.testTag("progress_bar_style_${style.name.lowercase()}")
                            )
                        }
                    }

                    Text("BUTTON SHAPE", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerButtonShape.entries.forEach { shape ->
                            NeoBrutalFilterChip(
                                label = shape.displayName,
                                isSelected = player.buttonShape == shape,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { viewModel.updatePlayerCustomization { it.copy(buttonShape = shape) } },
                                modifier = Modifier.testTag("player_btn_shape_${shape.name.lowercase()}")
                            )
                        }
                    }

                    Text("PLAYBACK CONTROL ARRANGEMENT", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlaybackControlArrangement.entries.forEach { arr ->
                            NeoBrutalFilterChip(
                                label = arr.displayName,
                                isSelected = player.controlArrangement == arr,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updatePlayerCustomization { it.copy(controlArrangement = arr) } },
                                modifier = Modifier.testTag("player_arrangement_${arr.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = player.buttonColorHex,
                        onValueChange = { hex -> viewModel.updatePlayerCustomization { it.copy(buttonColorHex = hex.uppercase().take(7)) } },
                        label = { Text("Custom Play Button Color (#RRGGBB)", fontSize = 11.sp) },
                        placeholder = { Text("Theme Default", fontSize = 12.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = neo.textPrimary,
                            unfocusedTextColor = neo.textPrimary,
                            focusedBorderColor = neo.border,
                            unfocusedBorderColor = neo.border.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Title Font Size", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text("${player.titleFontSizeSp.roundToInt()} sp", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = player.titleFontSizeSp,
                        onValueChange = { v -> viewModel.updatePlayerCustomization { it.copy(titleFontSizeSp = v.roundToInt().toFloat()) } },
                        valueRange = 14f..26f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Artist Font Size", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text("${player.artistFontSizeSp.roundToInt()} sp", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = player.artistFontSizeSp,
                        onValueChange = { v -> viewModel.updatePlayerCustomization { it.copy(artistFontSizeSp = v.roundToInt().toFloat()) } },
                        valueRange = 11f..20f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Mini-Player Height", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text("${player.miniPlayerHeightDp} dp", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = player.miniPlayerHeightDp.toFloat(),
                        onValueChange = { v -> viewModel.updatePlayerCustomization { it.copy(miniPlayerHeightDp = v.roundToInt()) } },
                        valueRange = 54f..80f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Mini-Player Artwork Size", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text("${player.miniPlayerArtworkSizeDp} dp", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = player.miniPlayerArtworkSizeDp.toFloat(),
                        onValueChange = { v -> viewModel.updatePlayerCustomization { it.copy(miniPlayerArtworkSizeDp = v.roundToInt()) } },
                        valueRange = 36f..56f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Bold Song Title Typography", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Switch(
                            checked = player.titleBold,
                            onCheckedChange = { checked -> viewModel.updatePlayerCustomization { it.copy(titleBold = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Player Artwork & Vinyl Motion", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Switch(
                            checked = player.playerAnimationsEnabled,
                            onCheckedChange = { checked -> viewModel.updatePlayerCustomization { it.copy(playerAnimationsEnabled = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg)
                        )
                    }

                    Text("CONTROL POSITION", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerControlPosition.entries.forEach { pos ->
                            NeoBrutalFilterChip(
                                label = pos.displayName,
                                isSelected = player.controlPosition == pos,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { viewModel.updatePlayerCustomization { it.copy(controlPosition = pos) } },
                                modifier = Modifier.testTag("player_ctrl_pos_${pos.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Album Name", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Switch(
                            checked = player.showAlbumInfo,
                            onCheckedChange = { checked -> viewModel.updatePlayerCustomization { it.copy(showAlbumInfo = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg),
                            modifier = Modifier.testTag("player_show_album_sw")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Quality Badge", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Switch(
                            checked = player.showQualityBadge,
                            onCheckedChange = { checked -> viewModel.updatePlayerCustomization { it.copy(showQualityBadge = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg),
                            modifier = Modifier.testTag("player_show_quality_sw")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Center Track Title & Artist", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Switch(
                            checked = player.centerTrackInfo,
                            onCheckedChange = { checked -> viewModel.updatePlayerCustomization { it.copy(centerTrackInfo = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg),
                            modifier = Modifier.testTag("player_center_info_sw")
                        )
                    }
                }
            }
        }
    }
}

/**
 * Lyrics Customization Studio:
 * - Real-Time Live Lyrics Preview
 * - 7 Font Families (incl. bundled Playfair Display, Plus Jakarta Sans, Oswald, Space Grotesk, Space Mono)
 * - Font Size, All Font Weights, Active & Unfocused Colors (Presets + HEX)
 * - Glow Toggle & Intensity, Alignment, Line Spacing, Background Style, Animation Style
 * - Auto-Scrolling, Default Lyrics Offset, Full-Screen Lyrics Mode, Auto-Display & Word-by-Word Karaoke
 */
@Composable
fun LyricsCustomizationScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val neo = MaterialTheme.neoBrutal
    val settings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val initialSnapshot = remember { viewModel.playerSettings.value }
    val lyrics = settings.lyricsSettings

    val activeColor = SoniqThemeEngine.parseHexColorOrNull(lyrics.customActiveColorHex)
        ?: when (lyrics.highlightColor) {
            LyricsHighlightColor.HOT_PINK -> neo.pink
            LyricsHighlightColor.VOX_YELLOW -> neo.yellow
            else -> Color(lyrics.highlightColor.colorHex)
        }
    val unfocusedColor = SoniqThemeEngine.parseHexColorOrNull(lyrics.customUnfocusedColorHex)
        ?: if (lyrics.backgroundStyle == LyricsBackgroundStyle.DARK_CINEMA || neo.isDark) Color(0xFF88B4E3) else Color(0xFF345E8C)
    val fontFam = lyrics.studioFontOverride?.let { resolveSoniqFontFamily(it) }
        ?: resolveLyricsFontFamily(lyrics.fontFamily)
    val textAlign = when (lyrics.alignment) {
        LyricsAlignment.LEFT -> TextAlign.Start
        LyricsAlignment.CENTER -> TextAlign.Center
        LyricsAlignment.RIGHT -> TextAlign.End
    }
    val fontWeight = when (lyrics.fontWeight) {
        LyricsFontWeight.EXTRA_LIGHT -> FontWeight.ExtraLight
        LyricsFontWeight.LIGHT -> FontWeight.Light
        LyricsFontWeight.NORMAL -> FontWeight.Normal
        LyricsFontWeight.MEDIUM -> FontWeight.Medium
        LyricsFontWeight.SEMI_BOLD -> FontWeight.SemiBold
        LyricsFontWeight.BOLD -> FontWeight.Bold
        LyricsFontWeight.EXTRA_BOLD -> FontWeight.ExtraBold
    }
    val glowShadow = if (lyrics.currentLyricGlowEnabled && lyrics.glowIntensity > 0f) {
        Shadow(
            color = activeColor.copy(alpha = 0.65f),
            offset = Offset(0f, 0f),
            blurRadius = 10f + lyrics.glowIntensity * 16f
        )
    } else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("lyrics_customization_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "lc_header") {
            StudioSubScreenHeader(
                title = "LYRICS STUDIO",
                subtitle = "24 Fonts, Colors, Glow, Spacing, Sync & Scroll Speed",
                onBack = onBack,
                backTag = "lyrics_cust_back_btn",
                onCancel = {
                    viewModel.restoreSettingsSnapshot(initialSnapshot)
                    onBack()
                },
                cancelTag = "lyrics_cust_cancel_btn"
            )
        }

        // Live Lyrics Preview
        item(key = "lc_preview") {
            val bgMod = when (lyrics.backgroundStyle) {
                LyricsBackgroundStyle.THEME_SOLID -> Modifier.background(neo.background)
                LyricsBackgroundStyle.SOFT_TINT -> Modifier.background(
                    Brush.verticalGradient(listOf(activeColor.copy(alpha = 0.18f), neo.background))
                )
                LyricsBackgroundStyle.DARK_CINEMA -> Modifier.background(Color.Black)
                LyricsBackgroundStyle.GLASS_CARD -> Modifier.background(neo.card)
            }
            NeoBrutalCard(
                modifier = Modifier.fillMaxWidth().testTag("lyrics_cust_live_preview"),
                backgroundColor = Color.Transparent,
                cornerRadius = neo.cornerRadius
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(bgMod)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy((lyrics.lineSpacingFactor * 6f).dp)
                ) {
                    Text(
                        text = "LIVE LYRICS PREVIEW",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textSecondary
                    )
                    Text(
                        text = "Drifting through neon waves tonight",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = fontFam,
                            fontSize = (lyrics.fontSizeSp * 0.85f).sp,
                            fontWeight = fontWeight
                        ),
                        color = unfocusedColor.copy(alpha = 0.7f),
                        textAlign = textAlign,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Every beat crystal clear in SONIQ",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = fontFam,
                            fontSize = lyrics.fontSizeSp.sp,
                            fontWeight = FontWeight.ExtraBold,
                            shadow = glowShadow
                        ),
                        color = activeColor,
                        textAlign = textAlign,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Feel the rhythm carry you away",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = fontFam,
                            fontSize = (lyrics.fontSizeSp * 0.85f).sp,
                            fontWeight = fontWeight
                        ),
                        color = unfocusedColor,
                        textAlign = textAlign,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Font Family, Weight, Size, Spacing, Alignment
        item(key = "lc_typography") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("FONT FAMILY", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LyricsFontFamily.entries.forEach { family ->
                            NeoBrutalFilterChip(
                                label = family.displayName,
                                isSelected = lyrics.studioFontOverride == null && lyrics.fontFamily == family,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updateLyricsSettings { it.copy(fontFamily = family, studioFontOverride = null) } },
                                modifier = Modifier.testTag("lyrics_font_family_${family.name.lowercase()}")
                            )
                        }
                    }

                    Text("EXTENDED STUDIO FONT OVERRIDE (${SoniqFontFamily.entries.size} FONTS)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeoBrutalFilterChip(
                            label = "Classic Mode",
                            isSelected = lyrics.studioFontOverride == null,
                            selectedBackgroundColor = neo.yellow,
                            selectedTextColor = neo.onYellow,
                            onClick = { viewModel.updateLyricsSettings { it.copy(studioFontOverride = null) } },
                            modifier = Modifier.testTag("lyrics_studio_font_classic")
                        )
                        SoniqFontFamily.entries.forEach { sFont ->
                            NeoBrutalFilterChip(
                                label = sFont.displayName,
                                isSelected = lyrics.studioFontOverride == sFont,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updateLyricsSettings { it.copy(studioFontOverride = sFont) } },
                                modifier = Modifier.testTag("lyrics_studio_font_${sFont.name.lowercase()}")
                            )
                        }
                    }

                    Text("FONT WEIGHT", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LyricsFontWeight.entries.forEach { w ->
                            NeoBrutalFilterChip(
                                label = w.displayName,
                                isSelected = lyrics.fontWeight == w,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { viewModel.updateLyricsSettings { it.copy(fontWeight = w) } },
                                modifier = Modifier.testTag("lyrics_weight_${w.name.lowercase()}")
                            )
                        }
                    }

                    Text("ALIGNMENT", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LyricsAlignment.entries.forEach { align ->
                            NeoBrutalFilterChip(
                                label = align.displayName,
                                isSelected = lyrics.alignment == align,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updateLyricsSettings { it.copy(alignment = align) } },
                                modifier = Modifier.testTag("lyrics_align_${align.name.lowercase()}")
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Font Size", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text("${lyrics.fontSizeSp.roundToInt()} sp", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = lyrics.fontSizeSp,
                        onValueChange = { v -> viewModel.updateLyricsSettings { it.copy(fontSizeSp = v) } },
                        valueRange = 16f..36f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Line Spacing", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text(String.format(Locale.getDefault(), "%.2fx", lyrics.lineSpacingFactor), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = lyrics.lineSpacingFactor,
                        onValueChange = { v -> viewModel.updateLyricsSettings { it.copy(lineSpacingFactor = v) } },
                        valueRange = 1.0f..2.2f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )
                }
            }
        }

        // Colors, Glow, Background, Animation, Auto-Scroll, Offset, Full-Screen
        item(key = "lc_colors_and_motion") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("COLORS & GLOW", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LyricsHighlightColor.entries.forEach { opt ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(opt.colorHex))
                                    .border(
                                        width = if (lyrics.highlightColor == opt && lyrics.customActiveColorHex.isBlank()) 3.dp else 1.5.dp,
                                        color = neo.border,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .clickable {
                                        viewModel.updateLyricsSettings {
                                            it.copy(highlightColor = opt, customActiveColorHex = "")
                                        }
                                    }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = lyrics.customActiveColorHex,
                        onValueChange = { hex -> viewModel.updateLyricsSettings { it.copy(customActiveColorHex = hex.uppercase().take(7)) } },
                        label = { Text("Custom Active Lyric HEX (#RRGGBB)", fontSize = 11.sp) },
                        placeholder = { Text("Preset Default", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = lyrics.customUnfocusedColorHex,
                        onValueChange = { hex -> viewModel.updateLyricsSettings { it.copy(customUnfocusedColorHex = hex.uppercase().take(7)) } },
                        label = { Text("Custom Unfocused Lyric HEX (#RRGGBB)", fontSize = 11.sp) },
                        placeholder = { Text("Theme Muted Blue", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Current Lyric Highlight Glow", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Switch(
                            checked = lyrics.currentLyricGlowEnabled,
                            onCheckedChange = { checked -> viewModel.updateLyricsSettings { it.copy(currentLyricGlowEnabled = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg),
                            modifier = Modifier.testTag("lyrics_glow_switch")
                        )
                    }
                    if (lyrics.currentLyricGlowEnabled) {
                        Slider(
                            value = lyrics.glowIntensity,
                            onValueChange = { v -> viewModel.updateLyricsSettings { it.copy(glowIntensity = v) } },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                        )
                    }

                    Text("LYRICS BACKGROUND STYLE", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LyricsBackgroundStyle.entries.forEach { bg ->
                            NeoBrutalFilterChip(
                                label = bg.displayName,
                                isSelected = lyrics.backgroundStyle == bg,
                                selectedBackgroundColor = neo.buttonBg,
                                selectedTextColor = neo.onButtonBg,
                                onClick = { viewModel.updateLyricsSettings { it.copy(backgroundStyle = bg) } },
                                modifier = Modifier.testTag("lyrics_bg_${bg.name.lowercase()}")
                            )
                        }
                    }

                    Text("LYRICS ANIMATION STYLE", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LyricsAnimationStyle.entries.forEach { anim ->
                            NeoBrutalFilterChip(
                                label = anim.displayName,
                                isSelected = lyrics.animationStyle == anim,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { viewModel.updateLyricsSettings { it.copy(animationStyle = anim) } },
                                modifier = Modifier.testTag("lyrics_anim_${anim.name.lowercase()}")
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Default Sync Offset", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text("${if (lyrics.defaultOffsetMs > 0) "+" else ""}${lyrics.defaultOffsetMs} ms", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = lyrics.defaultOffsetMs.toFloat(),
                        onValueChange = { v -> viewModel.updateLyricsSettings { it.copy(defaultOffsetMs = (v / 100f).roundToInt() * 100L) } },
                        valueRange = -3000f..3000f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-Scroll Active Lyrics", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Switch(
                            checked = lyrics.autoScrollEnabled,
                            onCheckedChange = { checked -> viewModel.updateLyricsSettings { it.copy(autoScrollEnabled = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg),
                            modifier = Modifier.testTag("lyrics_autoscroll_switch")
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Auto-Scroll Speed", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Text(String.format(Locale.getDefault(), "%.2fx", lyrics.autoScrollSpeed), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = neo.buttonBg)
                    }
                    Slider(
                        value = lyrics.autoScrollSpeed,
                        onValueChange = { v -> viewModel.updateLyricsSettings { it.copy(autoScrollSpeed = v) } },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = neo.sliderColor, activeTrackColor = neo.sliderColor),
                        modifier = Modifier.testTag("lyrics_scroll_speed_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Full-Screen Distraction-Free Lyrics", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Switch(
                            checked = lyrics.fullScreenMode,
                            onCheckedChange = { checked -> viewModel.updateLyricsSettings { it.copy(fullScreenMode = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg),
                            modifier = Modifier.testTag("lyrics_fullscreen_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-Display Lyrics When Playing", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Switch(
                            checked = lyrics.autoDisplayLyrics,
                            onCheckedChange = { checked -> viewModel.updateLyricsSettings { it.copy(autoDisplayLyrics = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Word-by-Word Karaoke Highlight", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = neo.textPrimary)
                        Switch(
                            checked = lyrics.isWordByWordKaraokeEnabled,
                            onCheckedChange = { checked -> viewModel.updateLyricsSettings { it.copy(isWordByWordKaraokeEnabled = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = neo.onButtonBg, checkedTrackColor = neo.buttonBg)
                        )
                    }
                }
            }
        }
    }
}
