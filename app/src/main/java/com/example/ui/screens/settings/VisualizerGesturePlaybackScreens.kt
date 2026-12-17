package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.example.data.model.AdvancedPlaybackSettings
import com.example.data.model.GestureAction
import com.example.data.model.GestureCustomizationSettings
import com.example.data.model.RepeatBehaviour
import com.example.data.model.ShuffleBehaviour
import com.example.data.model.VisualizerCustomizationSettings
import com.example.data.model.VisualizerPosition
import com.example.data.model.VisualizerType
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalFilterChip
import com.example.ui.components.NeoBrutalPillBadge
import com.example.ui.components.VisualizerView
import com.example.ui.theme.SoniqThemeEngine
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.SoniqViewModel
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private val VISUALIZER_QUICK_HEX = listOf(
    "", "#E12626", "#00E5FF", "#1DB954", "#9D4EDD", "#FF8500", "#EC4899", "#FACC15", "#FFFFFF"
)

/**
 * SONIQ Player Visualizer Customization Studio:
 * - Live animated preview driven by real playback amplitudes or synthetic audio frames
 * - 9 visualizer styles (Spectrum, Retro EQ, Minimal, Neon, Sound Wave, Circular Pulse/Wave, Reactive, Glowing Orb)
 * - Position selection (Under Artwork, Artwork Overlay, Full Backdrop, Off)
 * - Primary & Secondary HEX colors, Animation Speed, Bar Size, Sensitivity, Backdrop Alpha
 */
@Composable
fun VisualizerStudioScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val neo = MaterialTheme.neoBrutal
    val settings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val realAmplitudes by viewModel.visualizerAmplitudes.collectAsStateWithLifecycle()
    val initialSnapshot = remember { viewModel.playerSettings.value }
    val viz = settings.visualizerCustomization

    var primaryHexInput by remember(viz.primaryColorHex) { mutableStateOf(viz.primaryColorHex) }
    var secondaryHexInput by remember(viz.secondaryColorHex) { mutableStateOf(viz.secondaryColorHex) }

    var previewPhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(viz.animationSpeed, viz.enabled, playbackState.isPlaying) {
        if (!playbackState.isPlaying && viz.enabled && viz.position != VisualizerPosition.HIDDEN) {
            while (true) {
                val stepMs = (60f / viz.animationSpeed.coerceIn(0.5f, 2.0f)).toLong().coerceIn(24L, 120L)
                delay(stepMs)
                previewPhase += 0.24f * viz.animationSpeed
            }
        }
    }

    val previewAmplitudes = remember(playbackState.isPlaying, realAmplitudes, previewPhase) {
        if (playbackState.isPlaying) {
            realAmplitudes
        } else {
            List(16) { idx ->
                (0.28f + 0.56f * ((sin((previewPhase + idx * 0.55f).toDouble()).toFloat() + 1f) * 0.5f))
                    .coerceIn(0.08f, 1.0f)
            }
        }
    }

    val primaryResolved = SoniqThemeEngine.parseHexColorOrNull(viz.primaryColorHex) ?: neo.buttonBg
    val secondaryResolved = SoniqThemeEngine.parseHexColorOrNull(viz.secondaryColorHex) ?: neo.cyan

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("visualizer_studio_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "vs_header") {
            StudioSubScreenHeader(
                title = "VISUALIZER STUDIO",
                subtitle = "${VisualizerType.entries.size} Engines, Live Speed, Sensitivity & Placement",
                onBack = onBack,
                backTag = "visualizer_studio_back_btn",
                onCancel = {
                    viewModel.restoreSettingsSnapshot(initialSnapshot)
                    onBack()
                },
                cancelTag = "visualizer_studio_cancel_btn"
            )
        }

        item(key = "vs_preview") {
            NeoBrutalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visualizer_studio_live_preview"),
                backgroundColor = neo.card,
                cornerRadius = neo.cornerRadius
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LIVE VISUALIZER PREVIEW",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textSecondary
                            )
                            Text(
                                text = "${settings.visualizerType.displayName} • ${viz.position.displayName}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        NeoBrutalPillBadge(
                            text = "RESET",
                            backgroundColor = neo.background,
                            textColor = neo.textPrimary,
                            fontSize = 10,
                            cornerRadius = neo.cornerRadius,
                            onClick = {
                                viewModel.updateVisualizerType(VisualizerType.SPECTRUM_BARS)
                                viewModel.updateVisualizerCustomization { VisualizerCustomizationSettings() }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("visualizer_studio_reset_btn")
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(neo.cornerRadius))
                            .background(neo.background)
                            .border(neo.borderWidth, neo.border, RoundedCornerShape(neo.cornerRadius))
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (viz.enabled && viz.position != VisualizerPosition.HIDDEN) {
                            VisualizerView(
                                amplitudes = previewAmplitudes,
                                visualizerType = settings.visualizerType,
                                height = 84.dp,
                                primaryColor = primaryResolved,
                                secondaryColor = secondaryResolved,
                                barSizeDp = viz.barSizeDp,
                                sensitivity = viz.sensitivity,
                                backgroundAlpha = viz.backgroundAlpha
                            )
                        } else {
                            Text(
                                text = "Visualizer disabled or set to Off",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = neo.textSecondary
                            )
                        }
                    }
                }
            }
        }

        item(key = "vs_toggle_style") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioSwitchRow(
                        title = "Enable Player Visualizer",
                        subtitle = "Render audio-reactive motion inside Full Player",
                        checked = viz.enabled,
                        testTag = "visualizer_enabled_switch",
                        onCheckedChange = { enabled ->
                            viewModel.updateVisualizerCustomization { it.copy(enabled = enabled) }
                        }
                    )

                    Text(
                        text = "VISUALIZER STYLE (${VisualizerType.entries.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VisualizerType.entries.forEach { type ->
                            NeoBrutalFilterChip(
                                label = type.displayName,
                                isSelected = settings.visualizerType == type,
                                selectedBackgroundColor = neo.yellow,
                                selectedTextColor = neo.onYellow,
                                onClick = { viewModel.updateVisualizerType(type) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("visualizer_type_${type.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "PLAYER PLACEMENT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VisualizerPosition.entries.forEach { pos ->
                            NeoBrutalFilterChip(
                                label = pos.displayName,
                                isSelected = viz.position == pos,
                                selectedBackgroundColor = neo.cyan,
                                selectedTextColor = neo.onCyan,
                                onClick = {
                                    viewModel.updateVisualizerCustomization {
                                        it.copy(
                                            position = pos,
                                            enabled = pos != VisualizerPosition.HIDDEN
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("visualizer_pos_${pos.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        item(key = "vs_colors") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "VISUALIZER COLORS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = primaryHexInput,
                            onValueChange = { raw ->
                                primaryHexInput = raw.take(9)
                                val trimmed = raw.trim()
                                if (trimmed.isEmpty() || SoniqThemeEngine.parseHexColorOrNull(trimmed) != null) {
                                    viewModel.updateVisualizerCustomization { it.copy(primaryColorHex = trimmed) }
                                }
                            },
                            label = { Text("Primary HEX") },
                            placeholder = { Text("Theme Default") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = neo.buttonBg,
                                unfocusedBorderColor = neo.border,
                                focusedTextColor = neo.textPrimary,
                                unfocusedTextColor = neo.textPrimary
                            ),
                            modifier = Modifier.weight(1f).testTag("visualizer_primary_hex_input")
                        )
                        OutlinedTextField(
                            value = secondaryHexInput,
                            onValueChange = { raw ->
                                secondaryHexInput = raw.take(9)
                                val trimmed = raw.trim()
                                if (trimmed.isEmpty() || SoniqThemeEngine.parseHexColorOrNull(trimmed) != null) {
                                    viewModel.updateVisualizerCustomization { it.copy(secondaryColorHex = trimmed) }
                                }
                            },
                            label = { Text("Secondary HEX") },
                            placeholder = { Text("Theme Accent") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = neo.buttonBg,
                                unfocusedBorderColor = neo.border,
                                focusedTextColor = neo.textPrimary,
                                unfocusedTextColor = neo.textPrimary
                            ),
                            modifier = Modifier.weight(1f).testTag("visualizer_secondary_hex_input")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VISUALIZER_QUICK_HEX.forEachIndexed { idx, hex ->
                            val swatchColor = if (hex.isEmpty()) neo.buttonBg else (SoniqThemeEngine.parseHexColorOrNull(hex) ?: neo.buttonBg)
                            val selected = viz.primaryColorHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (selected) 3.dp else 1.5.dp,
                                        color = if (selected) neo.yellow else neo.border,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        primaryHexInput = hex
                                        viewModel.updateVisualizerCustomization { it.copy(primaryColorHex = hex) }
                                    }
                                    .testTag("visualizer_swatch_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (hex.isEmpty()) {
                                    Text(
                                        text = "A",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "vs_tuning") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "MOTION & SENSITIVITY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textSecondary
                    )

                    StudioSliderRow(
                        label = "Animation Speed",
                        valueText = String.format("%.2fx", viz.animationSpeed),
                        value = viz.animationSpeed,
                        valueRange = 0.5f..2.0f,
                        testTag = "visualizer_speed_slider",
                        onValueChange = { speed ->
                            viewModel.updateVisualizerCustomization { it.copy(animationSpeed = speed) }
                        }
                    )

                    StudioSliderRow(
                        label = "Bar / Stroke Size",
                        valueText = String.format("%.1fdp", viz.barSizeDp),
                        value = viz.barSizeDp,
                        valueRange = 2f..10f,
                        testTag = "visualizer_barsize_slider",
                        onValueChange = { barSize ->
                            viewModel.updateVisualizerCustomization { it.copy(barSizeDp = barSize) }
                        }
                    )

                    StudioSliderRow(
                        label = "Audio Sensitivity",
                        valueText = String.format("%.2fx", viz.sensitivity),
                        value = viz.sensitivity,
                        valueRange = 0.4f..2.0f,
                        testTag = "visualizer_sensitivity_slider",
                        onValueChange = { sens ->
                            viewModel.updateVisualizerCustomization { it.copy(sensitivity = sens) }
                        }
                    )

                    StudioSliderRow(
                        label = "Backdrop Tint Alpha",
                        valueText = "${(viz.backgroundAlpha * 100f).roundToInt()}%",
                        value = viz.backgroundAlpha,
                        valueRange = 0f..0.6f,
                        testTag = "visualizer_alpha_slider",
                        onValueChange = { alpha ->
                            viewModel.updateVisualizerCustomization { it.copy(backgroundAlpha = alpha) }
                        }
                    )
                }
            }
        }
    }
}

/**
 * SONIQ Player Gesture Customization Studio:
 * - Master gesture switch + Live Interactive Gesture Test Pad
 * - Customizable actions for Swipe Left, Swipe Right, Double-Tap Artwork, Long-Press Artwork, Swipe Down, Swipe Up
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GestureStudioScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val neo = MaterialTheme.neoBrutal
    val settings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val initialSnapshot = remember { viewModel.playerSettings.value }
    val gest = settings.gestureCustomization

    var lastTriggeredPreview by remember { mutableStateOf("Tap, long-press, or swipe inside this pad to test") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("gesture_studio_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "gs_header") {
            StudioSubScreenHeader(
                title = "GESTURE STUDIO",
                subtitle = "Full Player Artwork & Swipe Bindings",
                onBack = onBack,
                backTag = "gesture_studio_back_btn",
                onCancel = {
                    viewModel.restoreSettingsSnapshot(initialSnapshot)
                    onBack()
                },
                cancelTag = "gesture_studio_cancel_btn"
            )
        }

        item(key = "gs_preview") {
            NeoBrutalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gesture_studio_live_preview"),
                backgroundColor = neo.card,
                cornerRadius = neo.cornerRadius
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "INTERACTIVE GESTURE SANDBOX",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textSecondary
                            )
                            Text(
                                text = if (gest.gesturesEnabled) "Gestures Active on Full Player" else "Gestures Disabled",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                        }
                        NeoBrutalPillBadge(
                            text = "RESET",
                            backgroundColor = neo.background,
                            textColor = neo.textPrimary,
                            fontSize = 10,
                            cornerRadius = neo.cornerRadius,
                            onClick = {
                                viewModel.updateGestureCustomization { GestureCustomizationSettings() }
                                lastTriggeredPreview = "Reset to SONIQ default bindings"
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("gesture_studio_reset_btn")
                        )
                    }

                    var dragAccumX by remember { mutableFloatStateOf(0f) }
                    var dragAccumY by remember { mutableFloatStateOf(0f) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(neo.cornerRadius))
                            .background(neo.background)
                            .border(neo.borderWidth, neo.border, RoundedCornerShape(neo.cornerRadius))
                            .combinedClickable(
                                onClick = {
                                    lastTriggeredPreview = "Single-tap reserves system player actions"
                                },
                                onDoubleClick = {
                                    lastTriggeredPreview = if (gest.gesturesEnabled) {
                                        "Double-Tap -> ${gest.doubleTapArtworkAction.displayName}"
                                    } else "Gestures disabled"
                                },
                                onLongClick = {
                                    lastTriggeredPreview = if (gest.gesturesEnabled) {
                                        "Long-Press -> ${gest.longPressArtworkAction.displayName}"
                                    } else "Gestures disabled"
                                }
                            )
                            .pointerInput(gest) {
                                detectDragGestures(
                                    onDragStart = {
                                        dragAccumX = 0f
                                        dragAccumY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragAccumX += dragAmount.x
                                        dragAccumY += dragAmount.y
                                    },
                                    onDragEnd = {
                                        if (!gest.gesturesEnabled) {
                                            lastTriggeredPreview = "Gestures disabled"
                                        } else if (abs(dragAccumX) >= abs(dragAccumY) && abs(dragAccumX) > 48f) {
                                            lastTriggeredPreview = if (dragAccumX < 0f) {
                                                "Swipe Left -> ${gest.swipeLeftAction.displayName}"
                                            } else {
                                                "Swipe Right -> ${gest.swipeRightAction.displayName}"
                                            }
                                        } else if (abs(dragAccumY) > 48f) {
                                            lastTriggeredPreview = if (dragAccumY < 0f) {
                                                "Swipe Up -> ${gest.swipeUpAction.displayName}"
                                            } else {
                                                "Swipe Down -> ${gest.swipeDownAction.displayName}"
                                            }
                                        }
                                    }
                                )
                            }
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lastTriggeredPreview,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = neo.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    StudioSwitchRow(
                        title = "Enable Player Gestures",
                        subtitle = "Allow swipe, double-tap & long-press on Full Player artwork",
                        checked = gest.gesturesEnabled,
                        testTag = "gestures_enabled_switch",
                        onCheckedChange = { enabled ->
                            viewModel.updateGestureCustomization { it.copy(gesturesEnabled = enabled) }
                        }
                    )
                }
            }
        }

        item(key = "gs_bindings") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GestureBindingRow(
                        title = "Swipe Left on Artwork",
                        selected = gest.swipeLeftAction,
                        tagPrefix = "gesture_swipe_left",
                        accent = neo.yellow,
                        onAccent = neo.onYellow,
                        onSelect = { action ->
                            viewModel.updateGestureCustomization { it.copy(swipeLeftAction = action) }
                        }
                    )
                    GestureBindingRow(
                        title = "Swipe Right on Artwork",
                        selected = gest.swipeRightAction,
                        tagPrefix = "gesture_swipe_right",
                        accent = neo.cyan,
                        onAccent = neo.onCyan,
                        onSelect = { action ->
                            viewModel.updateGestureCustomization { it.copy(swipeRightAction = action) }
                        }
                    )
                    GestureBindingRow(
                        title = "Double-Tap Artwork",
                        selected = gest.doubleTapArtworkAction,
                        tagPrefix = "gesture_double_tap",
                        accent = neo.yellow,
                        onAccent = neo.onYellow,
                        onSelect = { action ->
                            viewModel.updateGestureCustomization { it.copy(doubleTapArtworkAction = action) }
                        }
                    )
                    GestureBindingRow(
                        title = "Long-Press Artwork",
                        selected = gest.longPressArtworkAction,
                        tagPrefix = "gesture_long_press",
                        accent = neo.cyan,
                        onAccent = neo.onCyan,
                        onSelect = { action ->
                            viewModel.updateGestureCustomization { it.copy(longPressArtworkAction = action) }
                        }
                    )
                    GestureBindingRow(
                        title = "Swipe Down on Player",
                        selected = gest.swipeDownAction,
                        tagPrefix = "gesture_swipe_down",
                        accent = neo.yellow,
                        onAccent = neo.onYellow,
                        onSelect = { action ->
                            viewModel.updateGestureCustomization { it.copy(swipeDownAction = action) }
                        }
                    )
                    GestureBindingRow(
                        title = "Swipe Up on Player",
                        selected = gest.swipeUpAction,
                        tagPrefix = "gesture_swipe_up",
                        accent = neo.cyan,
                        onAccent = neo.onCyan,
                        onSelect = { action ->
                            viewModel.updateGestureCustomization { it.copy(swipeUpAction = action) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun GestureBindingRow(
    title: String,
    selected: GestureAction,
    tagPrefix: String,
    accent: Color,
    onAccent: Color,
    onSelect: (GestureAction) -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = neo.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = selected.displayName,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = neo.buttonBg
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GestureAction.entries.forEach { action ->
                NeoBrutalFilterChip(
                    label = action.displayName,
                    isSelected = selected == action,
                    selectedBackgroundColor = accent,
                    selectedTextColor = onAccent,
                    onClick = { onSelect(action) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${tagPrefix}_${action.name.lowercase()}")
                )
            }
        }
    }
}

/**
 * SONIQ Advanced Playback Customization Studio:
 * - Fade-in & Fade-out envelope (0–5000 ms), Crossfade duration (0–10 s)
 * - Gapless playback, ReplayGain, Volume Normalization, Resume Last Playback Position
 * - Headphones auto-play / pause-on-disconnect + Bluetooth auto-play / AVRCP track metadata
 * - Shuffle Behaviour & Repeat Behaviour presets
 * - Default Sleep Timer minutes + Fade-Out option + instant Start Timer button
 */
@Composable
fun AdvancedPlaybackStudioScreen(
    viewModel: SoniqViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val neo = MaterialTheme.neoBrutal
    val settings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val initialSnapshot = remember { viewModel.playerSettings.value }
    val adv = settings.advancedPlayback

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("playback_studio_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "aps_header") {
            StudioSubScreenHeader(
                title = "PLAYBACK STUDIO",
                subtitle = "Fades, Crossfade, Devices, Shuffle & Timer",
                onBack = onBack,
                backTag = "playback_studio_back_btn",
                onCancel = {
                    viewModel.restoreSettingsSnapshot(initialSnapshot)
                    onBack()
                },
                cancelTag = "playback_studio_cancel_btn"
            )
        }

        item(key = "aps_summary") {
            NeoBrutalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("playback_studio_live_preview"),
                backgroundColor = neo.card,
                cornerRadius = neo.cornerRadius
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ACTIVE AUDIO PIPELINE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textSecondary
                            )
                            Text(
                                text = "Fade ${adv.fadeInMs}ms / ${adv.fadeOutMs}ms • Crossfade ${settings.crossfadeSeconds}s",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = neo.textPrimary
                            )
                        }
                        NeoBrutalPillBadge(
                            text = "RESET",
                            backgroundColor = neo.background,
                            textColor = neo.textPrimary,
                            fontSize = 10,
                            cornerRadius = neo.cornerRadius,
                            onClick = {
                                viewModel.setCrossfadeSeconds(0)
                                viewModel.setGaplessEnabled(true)
                                viewModel.setVolumeNormalizationEnabled(true)
                                viewModel.setReplayGainEnabled(true)
                                viewModel.updateAdvancedPlayback { AdvancedPlaybackSettings() }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("playback_studio_reset_btn")
                        )
                    }
                    Text(
                        text = "${adv.shuffleBehaviour.displayName} • ${adv.repeatBehaviour.displayName} • Sleep ${adv.sleepTimerDefaultMinutes}m",
                        style = MaterialTheme.typography.bodySmall,
                        color = neo.textSecondary
                    )
                }
            }
        }

        item(key = "aps_fades_audio") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "TRANSITIONS & LOUDNESS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textSecondary
                    )

                    StudioSliderRow(
                        label = "Fade-In Duration",
                        valueText = "${adv.fadeInMs} ms",
                        value = adv.fadeInMs.toFloat(),
                        valueRange = 0f..5000f,
                        testTag = "playback_fade_in_slider",
                        onValueChange = { raw ->
                            val snapped = ((raw / 50f).roundToInt() * 50).coerceIn(0, 5000)
                            viewModel.updateAdvancedPlayback { it.copy(fadeInMs = snapped) }
                        }
                    )

                    StudioSliderRow(
                        label = "Fade-Out Duration",
                        valueText = "${adv.fadeOutMs} ms",
                        value = adv.fadeOutMs.toFloat(),
                        valueRange = 0f..5000f,
                        testTag = "playback_fade_out_slider",
                        onValueChange = { raw ->
                            val snapped = ((raw / 50f).roundToInt() * 50).coerceIn(0, 5000)
                            viewModel.updateAdvancedPlayback { it.copy(fadeOutMs = snapped) }
                        }
                    )

                    StudioSliderRow(
                        label = "Crossfade Overlap",
                        valueText = "${settings.crossfadeSeconds}s",
                        value = settings.crossfadeSeconds.toFloat(),
                        valueRange = 0f..10f,
                        steps = 9,
                        testTag = "playback_crossfade_slider",
                        onValueChange = { viewModel.setCrossfadeSeconds(it.roundToInt()) }
                    )

                    StudioSwitchRow(
                        title = "Gapless Playback",
                        subtitle = "Eliminate silence between seamless album tracks",
                        checked = settings.isGaplessEnabled,
                        testTag = "playback_gapless_sw",
                        onCheckedChange = { viewModel.setGaplessEnabled(it) }
                    )
                    StudioSwitchRow(
                        title = "ReplayGain Tagging",
                        subtitle = "Honor embedded ReplayGain loudness tags",
                        checked = settings.isReplayGainEnabled,
                        testTag = "playback_replaygain_sw",
                        onCheckedChange = { viewModel.setReplayGainEnabled(it) }
                    )
                    StudioSwitchRow(
                        title = "Volume Normalization",
                        subtitle = "Balance perceived loudness across your library",
                        checked = settings.isVolumeNormalizationEnabled,
                        testTag = "playback_volnorm_sw",
                        onCheckedChange = { viewModel.setVolumeNormalizationEnabled(it) }
                    )
                    StudioSwitchRow(
                        title = "Resume Last Playback Position",
                        subtitle = "Restore exact track and timestamp when reopening SONIQ",
                        checked = adv.resumePlaybackPosition,
                        testTag = "playback_resume_pos_sw",
                        onCheckedChange = { checked ->
                            viewModel.updateAdvancedPlayback { it.copy(resumePlaybackPosition = checked) }
                        }
                    )
                }
            }
        }

        item(key = "aps_devices") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "HEADPHONES & BLUETOOTH",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textSecondary
                    )
                    StudioSwitchRow(
                        title = "Auto-Play on Headphones Connect",
                        subtitle = "Resume playback automatically when wired or USB-C audio connects",
                        checked = adv.autoPlayOnHeadphones,
                        testTag = "playback_hp_autoplay_sw",
                        onCheckedChange = { checked ->
                            viewModel.updateAdvancedPlayback { it.copy(autoPlayOnHeadphones = checked) }
                        }
                    )
                    StudioSwitchRow(
                        title = "Pause on Headphones Disconnect",
                        subtitle = "Immediately pause playback when headphones unplug",
                        checked = adv.pauseOnHeadphonesDisconnect,
                        testTag = "playback_hp_pause_sw",
                        onCheckedChange = { checked ->
                            viewModel.updateAdvancedPlayback { it.copy(pauseOnHeadphonesDisconnect = checked) }
                        }
                    )
                    StudioSwitchRow(
                        title = "Auto-Play on Bluetooth Connect",
                        subtitle = "Start playing when speakers or earbuds pair over Bluetooth",
                        checked = adv.bluetoothAutoPlay,
                        testTag = "playback_bt_autoplay_sw",
                        onCheckedChange = { checked ->
                            viewModel.updateAdvancedPlayback { it.copy(bluetoothAutoPlay = checked) }
                        }
                    )
                    StudioSwitchRow(
                        title = "Send Metadata to Bluetooth Devices",
                        subtitle = "Publish track title, artist & album to car decks and earbuds",
                        checked = adv.bluetoothShowTrackMeta,
                        testTag = "playback_bt_meta_sw",
                        onCheckedChange = { checked ->
                            viewModel.updateAdvancedPlayback { it.copy(bluetoothShowTrackMeta = checked) }
                        }
                    )
                }
            }
        }

        item(key = "aps_shuffle_repeat") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "SHUFFLE BEHAVIOUR",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textSecondary
                    )
                    ShuffleBehaviour.entries.forEach { behaviour ->
                        val selected = adv.shuffleBehaviour == behaviour
                        NeoBrutalCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shuffle_behaviour_${behaviour.name.lowercase()}"),
                            backgroundColor = if (selected) neo.yellow else neo.background,
                            cornerRadius = neo.cornerRadius,
                            onClick = {
                                viewModel.updateAdvancedPlayback { it.copy(shuffleBehaviour = behaviour) }
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = behaviour.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (selected) neo.onYellow else neo.textPrimary
                                )
                                Text(
                                    text = behaviour.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) neo.onYellow.copy(alpha = 0.85f) else neo.textSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "REPEAT BEHAVIOUR",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textSecondary
                    )
                    RepeatBehaviour.entries.forEach { behaviour ->
                        val selected = adv.repeatBehaviour == behaviour
                        NeoBrutalCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("repeat_behaviour_${behaviour.name.lowercase()}"),
                            backgroundColor = if (selected) neo.cyan else neo.background,
                            cornerRadius = neo.cornerRadius,
                            onClick = {
                                viewModel.updateAdvancedPlayback { it.copy(repeatBehaviour = behaviour) }
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = behaviour.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (selected) neo.onCyan else neo.textPrimary
                                )
                                Text(
                                    text = behaviour.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) neo.onCyan.copy(alpha = 0.85f) else neo.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "aps_sleep_timer") {
            NeoBrutalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = neo.cornerRadius) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "SLEEP TIMER DEFAULTS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textSecondary
                    )
                    StudioSliderRow(
                        label = "Default Sleep Duration",
                        valueText = "${adv.sleepTimerDefaultMinutes} min",
                        value = adv.sleepTimerDefaultMinutes.toFloat(),
                        valueRange = 5f..90f,
                        steps = 16,
                        testTag = "sleep_timer_default_slider",
                        onValueChange = { raw ->
                            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(5, 90)
                            viewModel.updateAdvancedPlayback { it.copy(sleepTimerDefaultMinutes = snapped) }
                        }
                    )
                    StudioSwitchRow(
                        title = "Fade Out Audio on Sleep End",
                        subtitle = "Smoothly lower playback volume before stopping",
                        checked = adv.sleepTimerFadeOut,
                        testTag = "sleep_timer_fadeout_sw",
                        onCheckedChange = { checked ->
                            viewModel.updateAdvancedPlayback { it.copy(sleepTimerFadeOut = checked) }
                        }
                    )
                    Button(
                        onClick = { viewModel.startDefaultSleepTimer() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = neo.buttonBg,
                            contentColor = neo.onButtonBg
                        ),
                        shape = RoundedCornerShape(neo.cornerRadius),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("start_default_sleep_timer_btn")
                    ) {
                        Text(
                            text = if (settings.isSleepTimerActive) {
                                "SLEEP TIMER ACTIVE (${settings.sleepTimerRemainingMinutes}M LEFT)"
                            } else {
                                "START ${adv.sleepTimerDefaultMinutes}M SLEEP TIMER"
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = neo.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = neo.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = neo.onButtonBg,
                checkedTrackColor = neo.buttonBg,
                uncheckedTrackColor = neo.background
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    testTag: String,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = neo.textPrimary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = neo.buttonBg
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(thumbColor = neo.buttonBg, activeTrackColor = neo.buttonBg),
            modifier = Modifier.testTag(testTag)
        )
    }
}
