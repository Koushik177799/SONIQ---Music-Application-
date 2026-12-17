package com.example.ui.screens.equalizer

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomEqualizerPreset
import com.example.data.model.EqualizerBandsMode
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalIconButton
import com.example.ui.components.VisualizerView
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.MainNavDestination
import com.example.ui.viewmodel.SoniqViewModel
import java.util.Locale

@Composable
fun EqualizerScreen(
    viewModel: SoniqViewModel,
    modifier: Modifier = Modifier
) {
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val visualizerAmplitudes by viewModel.visualizerAmplitudes.collectAsStateWithLifecycle()
    val customPresets by viewModel.customPresets.collectAsStateWithLifecycle()
    val playerSettings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val clipboardManager = LocalClipboardManager.current

    // Active band mode (5, 10, 20 bands)
    val bandMode = playerSettings.eqBandsMode

    val (frequencyLabels, bandGains) = remember(bandMode, playbackState.eqBandGains) {
        when (bandMode) {
            EqualizerBandsMode.BANDS_5 -> {
                val labels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
                val gains = listOf(
                    playbackState.eqBandGains.getOrElse(0) { 0f },
                    playbackState.eqBandGains.getOrElse(2) { 0f },
                    playbackState.eqBandGains.getOrElse(4) { 0f },
                    playbackState.eqBandGains.getOrElse(7) { 0f },
                    playbackState.eqBandGains.getOrElse(9) { 0f }
                )
                Pair(labels, gains)
            }
            EqualizerBandsMode.BANDS_10 -> {
                val labels = listOf("31Hz", "62Hz", "125Hz", "250Hz", "500Hz", "1kHz", "2kHz", "4kHz", "8kHz", "16kHz")
                Pair(labels, playbackState.eqBandGains)
            }
            EqualizerBandsMode.BANDS_20 -> {
                val labels = listOf(
                    "20Hz", "31Hz", "50Hz", "80Hz", "125Hz", "200Hz", "315Hz", "500Hz", "800Hz", "1.2k",
                    "2k", "3.1k", "5k", "6.3k", "8k", "10k", "12.5k", "16k", "18k", "20k"
                )
                // Interpolate 10 bands into 20 bands
                val gains = List(20) { i ->
                    val origIndex = (i / 2).coerceIn(0, playbackState.eqBandGains.size - 1)
                    playbackState.eqBandGains.getOrElse(origIndex) { 0f }
                }
                Pair(labels, gains)
            }
        }
    }

    val bandColorPalette = listOf(
        Color(0xFFFF2A85), Color(0xFFFF007A), Color(0xFFFF5500), Color(0xFFFF7700),
        Color(0xFFFFB300), Color(0xFFFFE600), Color(0xFF00F5A0), Color(0xFF00D2FF),
        Color(0xFF0070F3), Color(0xFF7928CA), Color(0xFF9D4EDD), Color(0xFFB5179E)
    )

    // Dialogs
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    var renamePresetTarget by remember { mutableStateOf<CustomEqualizerPreset?>(null) }
    var renamePresetInput by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonInput by remember { mutableStateOf("") }
    var importMessage by remember { mutableStateOf<String?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportedJsonText by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()

    BackHandler {
        viewModel.navigateTo(MainNavDestination.HOME)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .verticalScroll(scrollState)
            .testTag("equalizer_screen")
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Title & Master EQ Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NeoBrutalIconButton(
                    onClick = { viewModel.navigateTo(MainNavDestination.HOME) },
                    size = 48.dp,
                    cornerRadius = 5.dp,
                    modifier = Modifier.testTag("eq_back_btn")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.neoBrutal.iconPrimary
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "ACOUSTIC EQUALIZER",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    val hwAudio = remember { viewModel.getAudioHardwareCapabilities() }
                    Text(
                        text = "Studio DSP • ${hwAudio.activeOutputDevices.firstOrNull() ?: "Built-in Audio"} (${hwAudio.supportedFormats.take(3).joinToString(", ")})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.neoBrutal.buttonBg
                    )
                }
            }

            Switch(
                checked = playbackState.isEqEnabled,
                onCheckedChange = { viewModel.setEqEnabled(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.neoBrutal.onButtonBg,
                    checkedTrackColor = MaterialTheme.neoBrutal.buttonBg,
                    uncheckedThumbColor = Color.Gray,
                    uncheckedTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                ),
                modifier = Modifier.testTag("eq_master_switch")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Real-Time Animated Visualizer Card
        LiquidGlassCard(
            shape = RoundedCornerShape(5.dp),
            opacity = 0.28f,
            accentTint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "FREQUENCY RESPONSE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = "Real-time FFT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(85.dp)
                ) {
                    VisualizerView(
                        amplitudes = visualizerAmplitudes,
                        visualizerType = playerSettings.visualizerType,
                        modifier = Modifier.fillMaxSize(),
                        primaryColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Band Count Mode Tabs: 5 Bands | 10 Bands | 20 Bands
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EqualizerBandsMode.values().forEach { mode ->
                val isSelected = bandMode == mode
                val neo = MaterialTheme.neoBrutal
                NeoBrutalCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    backgroundColor = if (isSelected) neo.buttonBg else neo.card,
                    cornerRadius = 4.dp,
                    shadowOffsetX = 2.dp,
                    shadowOffsetY = 3.dp,
                    onClick = { viewModel.setEqBandsMode(mode) }
                ) {
                    Text(
                        text = mode.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        ),
                        color = if (isSelected) neo.onButtonBg else neo.textPrimary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Frequency Sliders Panel
        LiquidGlassCard(
            shape = RoundedCornerShape(5.dp),
            opacity = 0.25f,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${bandMode.displayName} Graphic Equalizer",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Reset flat button
                    TextButton(
                        onClick = {
                            val neutralPreset = customPresets.firstOrNull {
                                it.name.equals("Flat", ignoreCase = true) || it.name.equals("Normal", ignoreCase = true)
                            }
                            if (neutralPreset != null) {
                                viewModel.applyPreset(neutralPreset)
                            } else {
                                repeat(10) { idx -> viewModel.setEqBandGain(idx, 0f) }
                            }
                        }
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Flat", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable horizontal sliders row for bands
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    frequencyLabels.forEachIndexed { index, label ->
                        val gain = bandGains.getOrElse(index) { 0f }
                        val bandColor = bandColorPalette[index % bandColorPalette.size]

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(46.dp)
                        ) {
                            Text(
                                text = String.format(Locale.getDefault(), "%+.1fdB", gain),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (gain != 0f) bandColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                    .border(1.dp, MaterialTheme.neoBrutal.border, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                // Linear vertical indicator track
                                val normalized = ((gain + 12f) / 24f).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((140 * normalized).dp)
                                        .align(Alignment.BottomCenter)
                                        .background(bandColor.copy(alpha = 0.35f))
                                )

                                // Vertical Slider
                                Slider(
                                    value = gain,
                                    onValueChange = { newGain ->
                                        when (bandMode) {
                                            EqualizerBandsMode.BANDS_5 -> {
                                                 val mapIdx = when (index) {
                                                     0 -> 0; 1 -> 2; 2 -> 4; 3 -> 7; else -> 9
                                                 }
                                                 viewModel.setEqBandGain(mapIdx, newGain)
                                            }
                                            EqualizerBandsMode.BANDS_10 -> {
                                                viewModel.setEqBandGain(index, newGain)
                                            }
                                            EqualizerBandsMode.BANDS_20 -> {
                                                val mapIdx = (index / 2).coerceIn(0, 9)
                                                viewModel.setEqBandGain(mapIdx, newGain)
                                            }
                                        }
                                    },
                                    valueRange = -12f..12f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = bandColor,
                                        activeTrackColor = bandColor,
                                        inactiveTrackColor = Color.Transparent
                                    ),
                                    modifier = Modifier
                                        .size(130.dp, 36.dp)
                                        .rotate(-90f)
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // ━━━━━━━━━━━━━━━━━━━━━━━━
        // Parametric Acoustic Controls: Preamp, Treble, Bass, Balance
        // ━━━━━━━━━━━━━━━━━━━━━━━━
        LiquidGlassCard(
            shape = RoundedCornerShape(5.dp),
            opacity = 0.25f,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Parametric Hardware Controls",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Preamp Adjustment (-6.0 dB to +6.0 dB)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Preamp Hardware Gain", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(String.format(Locale.getDefault(), "%+.1f dB", playerSettings.preampGainDb), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = playerSettings.preampGainDb,
                    onValueChange = { viewModel.setPreampGain(it) },
                    valueRange = -6.0f..6.0f,
                    colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
                )

                val neo = MaterialTheme.neoBrutal
                // Treble Boost (0 to 1000)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Treble Clarity", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "${playerSettings.trebleBoostStrength / 10}%",
                        fontWeight = FontWeight.Bold,
                        color = if (neo.isDark) neo.cyan else Color(0xFF007A82)
                    )
                }
                Slider(
                    value = playerSettings.trebleBoostStrength.toFloat(),
                    onValueChange = { viewModel.setTrebleBoost(it.toInt()) },
                    valueRange = 0f..1000f,
                    colors = SliderDefaults.colors(thumbColor = neo.cyan, activeTrackColor = neo.cyan)
                )

                // Bass Boost (0 to 1000)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Bass Boost", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("${playbackState.bassBoostStrength / 10}%", fontWeight = FontWeight.Bold, color = neo.pink)
                }
                Slider(
                    value = playbackState.bassBoostStrength.toFloat(),
                    onValueChange = { viewModel.setBassBoost(it.toInt()) },
                    valueRange = 0f..1000f,
                    colors = SliderDefaults.colors(thumbColor = neo.pink, activeTrackColor = neo.pink)
                )

                // Stereo Balance (-1.0 to +1.0)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Stereo Balance", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    val bal = playerSettings.stereoBalance
                    val label = when {
                        bal < -0.05f -> "Left ${(-bal * 100).toInt()}%"
                        bal > 0.05f -> "Right ${(bal * 100).toInt()}%"
                        else -> "Center"
                    }
                    Text(
                        label,
                        fontWeight = FontWeight.Bold,
                        color = if (neo.isDark) Color(0xFF00F5A0) else Color(0xFF047857)
                    )
                }
                Slider(
                    value = playerSettings.stereoBalance,
                    onValueChange = { viewModel.setStereoBalance(it) },
                    valueRange = -1.0f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFF00B87C), activeTrackColor = Color(0xFF00B87C))
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // ━━━━━━━━━━━━━━━━━━━━━━━━
        // Virtual Surround & Audio Telemetry Section
        // ━━━━━━━━━━━━━━━━━━━━━━━━
        LiquidGlassCard(
            shape = RoundedCornerShape(5.dp),
            opacity = 0.28f,
            accentTint = Color(0xFF9D4EDD),
            modifier = Modifier.fillMaxWidth().testTag("virtual_surround_card")
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SurroundSound, contentDescription = null, tint = Color(0xFF9D4EDD), modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Virtual Surround Sound",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = playbackState.isVirtualSurroundEnabled,
                        onCheckedChange = { viewModel.setVirtualSurround(it, playbackState.virtualizerStrength) },
                        colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = Color(0xFF9D4EDD))
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Acoustic spatial expansion rendering wider channel separation and binaural immersion.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Surround Dimension Strength", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("${playbackState.virtualizerStrength} / 1000", fontWeight = FontWeight.Bold, color = Color(0xFF9D4EDD))
                }
                Slider(
                    value = playbackState.virtualizerStrength.toFloat(),
                    onValueChange = { viewModel.setVirtualSurround(playbackState.isVirtualSurroundEnabled, it.toInt()) },
                    valueRange = 0f..1000f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFF9D4EDD), activeTrackColor = Color(0xFF9D4EDD))
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Real-time Audio Telemetry Panel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        .border(1.2.dp, MaterialTheme.neoBrutal.border.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                        .padding(12.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Real-Time Audio Telemetry", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Format: ${playbackState.audioTelemetry.format}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Bitrate: ${playbackState.audioTelemetry.bitrateKbps} kbps", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Sample Rate: ${playbackState.audioTelemetry.sampleRateHz} Hz", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Bit Depth: ${playbackState.audioTelemetry.bitDepth}-bit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // ━━━━━━━━━━━━━━━━━━━━━━━━
        // Presets & Profile Management (Save, Rename, Delete, Import/Export)
        // ━━━━━━━━━━━━━━━━━━━━━━━━
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DSP ACOUSTIC PRESETS",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            Row {
                IconButton(onClick = { showImportDialog = true }) {
                    Icon(Icons.Default.FileUpload, contentDescription = "Import EQ", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(18.dp))
                }

                IconButton(onClick = {
                    exportedJsonText = viewModel.exportPresetsJson()
                    showExportDialog = true
                }) {
                    Icon(Icons.Default.FileDownload, contentDescription = "Export EQ", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(18.dp))
                }

                IconButton(onClick = { showSaveDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Preset", tint = MaterialTheme.neoBrutal.buttonBg, modifier = Modifier.size(20.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            customPresets.forEach { preset ->
                val isSelected = playbackState.activePresetName.equals(preset.name, ignoreCase = true)
                LiquidGlassCard(
                    shape = RoundedCornerShape(5.dp),
                    opacity = if (isSelected) 0.38f else 0.16f,
                    accentTint = if (isSelected) MaterialTheme.neoBrutal.buttonBg else null,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { viewModel.applyPreset(preset) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Column {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (!preset.isBuiltIn) "Custom Profile" else "Studio Factory Tuning",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Rename & Delete for custom presets
                        if (!preset.isBuiltIn) {
                            Row {
                                IconButton(
                                    onClick = {
                                        renamePresetTarget = preset
                                        renamePresetInput = preset.name
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Rename", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { viewModel.deleteCustomPreset(preset.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFFF5252), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(110.dp))
    }

    // Save Preset Dialog
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom EQ Profile", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = presetNameInput.trim()
                        if (name.isNotEmpty()) {
                            viewModel.saveCurrentPreset(name)
                            presetNameInput = ""
                        }
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Save", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    // Rename Preset Dialog
    renamePresetTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renamePresetTarget = null },
            title = { Text("Rename Preset", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renamePresetInput,
                    onValueChange = { renamePresetInput = it },
                    label = { Text("New Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = renamePresetInput.trim()
                        if (clean.isNotEmpty()) {
                            viewModel.renameCustomPreset(target.id, clean)
                        }
                        renamePresetTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Update", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamePresetTarget = null }) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    // Import EQ Dialog
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Equalizer Profiles", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Paste JSON preset string to import custom acoustic tunings:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = importJsonInput,
                        onValueChange = { importJsonInput = it },
                        label = { Text("JSON Data") },
                        minLines = 4,
                        maxLines = 6,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    importMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(msg, color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val success = viewModel.importPresetsJson(importJsonInput.trim())
                        if (success) {
                            showImportDialog = false
                            importJsonInput = ""
                            importMessage = null
                        } else {
                            importMessage = "Invalid JSON schema. Check format."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Import", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    // Export EQ Dialog
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Exported Equalizer Profiles", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("JSON representation of your saved presets:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = exportedJsonText,
                        onValueChange = {},
                        readOnly = true,
                        minLines = 4,
                        maxLines = 6,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(exportedJsonText))
                        showExportDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy JSON", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Done", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}
