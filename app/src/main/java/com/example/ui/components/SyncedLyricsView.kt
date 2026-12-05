package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LyricsAlignment
import com.example.data.model.LyricsCustomizationSettings
import com.example.data.model.LyricsFontWeight
import com.example.data.model.LyricsHighlightColor
import com.example.data.model.LyricsLine
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncedLyricsView(
    lyrics: List<LyricsLine>,
    currentPositionMs: Long,
    onSeekToTimestamp: (Long) -> Unit,
    modifier: Modifier = Modifier,
    trackTitle: String = "",
    trackArtist: String = "",
    trackId: String = "",
    currentOffsetMs: Long = 0L,
    onSaveOffset: ((Long) -> Unit)? = null,
    lyricsSettings: LyricsCustomizationSettings = LyricsCustomizationSettings(),
    onUpdateLyricsSettings: (((LyricsCustomizationSettings) -> LyricsCustomizationSettings) -> Unit)? = null
) {
    val clipboardManager = LocalClipboardManager.current
    var isCopied by remember { mutableStateOf(false) }

    // Dialog & Sheet States
    var showOffsetSheet by remember { mutableStateOf(false) }
    var showFontSheet by remember { mutableStateOf(false) }
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    // Local adjustable offset for real-time preview
    var localOffsetMs by remember(currentOffsetMs) { mutableLongStateOf(currentOffsetMs) }

    // Effective position taking real-time offset into account
    val effectivePositionMs = (currentPositionMs + localOffsetMs).coerceAtLeast(0L)

    if (lyrics.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                    modifier = Modifier.size(52.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Instrumental or lyrics unavailable",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Enjoy the ultra-pure studio acoustic stream",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8)
                )
            }
        }
        return
    }

    // Determine current active lyric line index with offset
    val activeIndex = lyrics.indexOfLast { it.timestampMs <= effectivePositionMs }.coerceAtLeast(0)
    val listState = rememberLazyListState()

    // Smooth auto-scroll keeping current lyric centered
    LaunchedEffect(activeIndex) {
        if (activeIndex in lyrics.indices) {
            val targetScroll = (activeIndex - 2).coerceAtLeast(0)
            listState.animateScrollToItem(targetScroll)
        }
    }

    // Map font weights
    val composeFontWeight = when (lyricsSettings.fontWeight) {
        LyricsFontWeight.EXTRA_LIGHT -> FontWeight.ExtraLight
        LyricsFontWeight.LIGHT -> FontWeight.Light
        LyricsFontWeight.NORMAL -> FontWeight.Normal
        LyricsFontWeight.MEDIUM -> FontWeight.Medium
        LyricsFontWeight.SEMI_BOLD -> FontWeight.SemiBold
        LyricsFontWeight.BOLD -> FontWeight.Bold
        LyricsFontWeight.EXTRA_BOLD -> FontWeight.ExtraBold
    }

    val composeTextAlign = when (lyricsSettings.alignment) {
        LyricsAlignment.LEFT -> TextAlign.Start
        LyricsAlignment.CENTER -> TextAlign.Center
        LyricsAlignment.RIGHT -> TextAlign.End
    }

    val highlightColor = Color(lyricsSettings.highlightColor.colorHex)

    // Filtered lyrics for search
    val filteredIndices = remember(searchQuery, lyrics) {
        if (searchQuery.isBlank()) emptySet<Int>()
        else lyrics.mapIndexedNotNull { index, line ->
            if (line.text.contains(searchQuery, ignoreCase = true) ||
                (line.translation?.contains(searchQuery, ignoreCase = true) == true)
            ) index else null
        }.toSet()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("synced_lyrics_view")
    ) {
        // Top Glass Status & Quick Controls Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Live Status Indicator & Offset Badge
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(highlightColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "APPLE MUSIC LYRICS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp,
                        color = highlightColor
                    )
                )

                if (localOffsetMs != 0L) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(highlightColor.copy(alpha = 0.2f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "${if (localOffsetMs > 0) "+" else ""}${localOffsetMs}ms",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = highlightColor
                            )
                        )
                    }
                }
            }

            // Quick Tool Action Icons
            Row(verticalAlignment = Alignment.CenterVertically) {
                // In-Lyrics Search Toggle
                IconButton(
                    onClick = { isSearchActive = !isSearchActive },
                    modifier = Modifier.size(34.dp).testTag("lyrics_search_btn")
                ) {
                    Icon(
                        imageVector = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = "Search Lyrics",
                        tint = if (isSearchActive) highlightColor else Color(0xFFCBD5E1),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Translation Toggle
                IconButton(
                    onClick = {
                        onUpdateLyricsSettings?.invoke { it.copy(showTranslation = !it.showTranslation) }
                    },
                    modifier = Modifier.size(34.dp).testTag("lyrics_translate_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = "Translate Lyrics",
                        tint = if (lyricsSettings.showTranslation) highlightColor else Color(0xFFCBD5E1),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Dedicated Offset Adjuster
                IconButton(
                    onClick = { showOffsetSheet = true },
                    modifier = Modifier.size(34.dp).testTag("lyrics_offset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Adjust Lyrics Sync Offset",
                        tint = if (localOffsetMs != 0L) highlightColor else Color(0xFFCBD5E1),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Font Customization Sheet
                IconButton(
                    onClick = { showFontSheet = true },
                    modifier = Modifier.size(34.dp).testTag("lyrics_font_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Customize Lyrics Typography",
                        tint = Color(0xFFCBD5E1),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Copy Full Lyrics
                IconButton(
                    onClick = {
                        val fullLyricsText = lyrics.joinToString("\n") { it.text }
                        clipboardManager.setText(AnnotatedString(fullLyricsText))
                        isCopied = true
                    },
                    modifier = Modifier.size(34.dp).testTag("lyrics_copy_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Lyrics",
                        tint = if (isCopied) highlightColor else Color(0xFFCBD5E1),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Search Bar (if activated)
        AnimatedVisibility(visible = isSearchActive) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Find line or lyric in song...", fontSize = 12.sp, color = Color(0xFF94A3B8)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = highlightColor,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        cursorColor = highlightColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                )
            }
        }

        // Lyrics List
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("synced_lyrics_list")
        ) {
            itemsIndexed(lyrics) { index, line ->
                val isActive = index == activeIndex
                val isPast = index < activeIndex
                val isMatchingSearch = searchQuery.isNotBlank() && index in filteredIndices

                val scale by animateFloatAsState(
                    targetValue = if (isActive) 1.04f else 1.0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "lyric_scale"
                )

                // Current Singing Lyrics:
                // - Bright glowing blue highlight
                // - Subtle blue light effect around current lyrics
                // - Inactive lyrics: blue-tinted, unfocused text with subtle blur and reduced opacity
                // - Upcoming lyrics: white or light grey
                val textColor by animateColorAsState(
                    targetValue = when {
                        isActive -> highlightColor
                        isPast -> Color(0xFF64748B).copy(alpha = 0.35f) // Blue-tinted inactive with reduced opacity
                        else -> Color(0xFFE2E8F0).copy(alpha = 0.70f) // Upcoming light grey
                    },
                    label = "lyric_color"
                )

                val formattedTime = remember(line.timestampMs) {
                    val sec = (line.timestampMs / 1000) % 60
                    val min = (line.timestampMs / 1000) / 60
                    String.format(Locale.getDefault(), "%d:%02d", min, sec)
                }

                // Inactive lines get subtle blur
                val blurDp = if (!isActive && isPast) lyricsSettings.inactiveBlurDp.dp else 0.dp

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = (lyricsSettings.lineSpacingFactor * 3.5f).dp)
                        .scale(scale)
                        .clip(RoundedCornerShape(18.dp))
                        .then(
                            if (isActive) {
                                Modifier
                                    .shadow(
                                        elevation = (16 * lyricsSettings.glowIntensity).dp,
                                        shape = RoundedCornerShape(18.dp),
                                        spotColor = highlightColor.copy(alpha = 0.55f * lyricsSettings.glowIntensity),
                                        ambientColor = highlightColor.copy(alpha = 0.25f)
                                    )
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                highlightColor.copy(alpha = 0.22f * lyricsSettings.glowIntensity),
                                                Color(0xFF0F172A).copy(alpha = 0.75f)
                                            )
                                        )
                                    )
                                    .border(
                                        1.2.dp,
                                        Brush.horizontalGradient(
                                            listOf(
                                                highlightColor.copy(alpha = 0.85f),
                                                Color.White.copy(alpha = 0.35f)
                                            )
                                        ),
                                        RoundedCornerShape(18.dp)
                                    )
                            } else if (isMatchingSearch) {
                                Modifier
                                    .background(Color(0xFFF59E0B).copy(alpha = 0.20f), RoundedCornerShape(18.dp))
                                    .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                            } else {
                                Modifier
                            }
                        )
                        .clickable(
                            indication = ripple(color = highlightColor.copy(alpha = 0.3f)),
                            interactionSource = remember { MutableInteractionSource() },
                            onClick = { onSeekToTimestamp(line.timestampMs) }
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = "Currently Singing",
                                    tint = highlightColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }

                            // Karaoke-style word-by-word or full line display
                            val words = line.words
                            if (isActive && lyricsSettings.isWordByWordKaraokeEnabled && !words.isNullOrEmpty()) {
                                // Real-time karaoke word rendering
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = when (lyricsSettings.alignment) {
                                        LyricsAlignment.LEFT -> Arrangement.Start
                                        LyricsAlignment.CENTER -> Arrangement.Center
                                        LyricsAlignment.RIGHT -> Arrangement.End
                                    }
                                ) {
                                    words.forEach { word ->
                                        val wordStart = line.timestampMs + word.startOffsetMs
                                        val wordEnd = wordStart + word.durationMs
                                        val isWordActive = effectivePositionMs in wordStart..wordEnd
                                        val isWordPast = effectivePositionMs > wordEnd
                                        val wordColor = when {
                                            isWordActive -> Color.White
                                            isWordPast -> highlightColor
                                            else -> highlightColor.copy(alpha = 0.50f)
                                        }

                                        Text(
                                            text = "${word.word} ",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = lyricsSettings.fontSizeSp.sp,
                                                fontWeight = composeFontWeight,
                                                letterSpacing = lyricsSettings.letterSpacingSp.sp,
                                                lineHeight = (lyricsSettings.fontSizeSp * 1.35f).sp
                                            ),
                                            color = wordColor
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = line.text,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = if (isActive) (lyricsSettings.fontSizeSp * 1.05f).sp else (lyricsSettings.fontSizeSp * 0.88f).sp,
                                        fontWeight = if (isActive) FontWeight.ExtraBold else composeFontWeight,
                                        letterSpacing = lyricsSettings.letterSpacingSp.sp,
                                        lineHeight = if (isActive) (lyricsSettings.fontSizeSp * 1.38f).sp else (lyricsSettings.fontSizeSp * 1.25f).sp
                                    ),
                                    color = textColor,
                                    textAlign = composeTextAlign,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isActive) highlightColor else Color(0xFF64748B).copy(alpha = 0.5f)
                            )
                        }

                        // Translated Lyrics Line (if enabled & available)
                        if (lyricsSettings.showTranslation && !line.translation.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = line.translation,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = (lyricsSettings.fontSizeSp * 0.65f).sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = (lyricsSettings.fontSizeSp * 0.95f).sp
                                ),
                                color = if (isActive) Color(0xFF94A3B8) else Color(0xFF64748B).copy(alpha = 0.5f),
                                textAlign = composeTextAlign,
                                modifier = Modifier.fillMaxWidth().padding(start = if (isActive) 26.dp else 0.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // ━━━━━━━━━━━━━━━━━━━━━━━━
    // Dedicated Lyrics Offset Bottom Sheet
    // ━━━━━━━━━━━━━━━━━━━━━━━━
    if (showOffsetSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOffsetSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .testTag("lyrics_offset_sheet")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Lyrics Sync Offset",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Calibrate lyric timing for '$trackTitle'",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Reset button
                    TextButton(
                        onClick = {
                            localOffsetMs = 0L
                            onSaveOffset?.invoke(0L)
                        }
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = highlightColor, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset", color = highlightColor, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Big Real-Time Offset Display
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                        .border(1.dp, highlightColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${if (localOffsetMs > 0) "+" else ""}${localOffsetMs} ms",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 34.sp
                            ),
                            color = highlightColor
                        )
                        Text(
                            text = if (localOffsetMs < 0) "Lyrics show earlier" else if (localOffsetMs > 0) "Lyrics show later" else "Default studio timing",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Fine Adjustment Slider (-5000ms to +5000ms)
                Text(
                    text = "Fine Tuning",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = localOffsetMs.toFloat(),
                    onValueChange = {
                        localOffsetMs = it.toLong()
                    },
                    onValueChangeFinished = {
                        onSaveOffset?.invoke(localOffsetMs)
                    },
                    valueRange = -5000f..5000f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = highlightColor,
                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("lyrics_offset_slider")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Offset Stepper Buttons:
                // -5000, -3000, -1000, -500, 0, +500, +1000, +3000, +5000
                Text(
                    text = "Quick Presets",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                val quickOffsets = listOf(-5000L, -3000L, -1000L, -500L, 0L, 500L, 1000L, 3000L, 5000L)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickOffsets.forEach { ms ->
                        val isSelected = localOffsetMs == ms
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) highlightColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                                .border(
                                    0.8.dp,
                                    if (isSelected) highlightColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    localOffsetMs = ms
                                    onSaveOffset?.invoke(ms)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (ms > 0) "+${ms}ms" else "${ms}ms",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        onSaveOffset?.invoke(localOffsetMs)
                        showOffsetSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = highlightColor),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Apply & Save Offset", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // ━━━━━━━━━━━━━━━━━━━━━━━━
    // Lyrics Font & Styling Customization Sheet
    // ━━━━━━━━━━━━━━━━━━━━━━━━
    if (showFontSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFontSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("lyrics_font_sheet")
            ) {
                Text(
                    text = "Lyrics Typography & Polish",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Personalize weights, alignment, glow and blur",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Live Preview Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .shadow(12.dp, RoundedCornerShape(18.dp), spotColor = highlightColor.copy(alpha = 0.5f))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    highlightColor.copy(alpha = 0.25f * lyricsSettings.glowIntensity),
                                    MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        )
                        .border(1.dp, highlightColor, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Live Singing Lyrics Preview",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = lyricsSettings.fontSizeSp.sp,
                                fontWeight = composeFontWeight,
                                letterSpacing = lyricsSettings.letterSpacingSp.sp
                            ),
                            color = highlightColor,
                            textAlign = composeTextAlign
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Past unfocused lyric with blur effect",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = (lyricsSettings.fontSizeSp * 0.75f).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.blur(lyricsSettings.inactiveBlurDp.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Font Weight Selector
                Text("Font Weight", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LyricsFontWeight.values().forEach { weight ->
                        val isSelected = lyricsSettings.fontWeight == weight
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onUpdateLyricsSettings?.invoke { it.copy(fontWeight = weight) }
                            },
                            label = { Text(weight.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = highlightColor,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                labelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Highlight Color Palette
                Text("Highlight Accent Color", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LyricsHighlightColor.values().forEach { colorOption ->
                        val isSelected = lyricsSettings.highlightColor == colorOption
                        val optColor = Color(colorOption.colorHex)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(optColor)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable {
                                    onUpdateLyricsSettings?.invoke { it.copy(highlightColor = colorOption) }
                                }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Font Size Slider (18 to 34 sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Font Size", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                    Text("${lyricsSettings.fontSizeSp.toInt()} sp", color = highlightColor, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = lyricsSettings.fontSizeSp,
                    onValueChange = { size ->
                        onUpdateLyricsSettings?.invoke { it.copy(fontSizeSp = size) }
                    },
                    valueRange = 16f..34f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = highlightColor,
                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                    )
                )

                // Active Glow Intensity (0 to 1.0f)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Active Lyric Glow Intensity", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                    Text("${(lyricsSettings.glowIntensity * 100).toInt()}%", color = highlightColor, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = lyricsSettings.glowIntensity,
                    onValueChange = { glow ->
                        onUpdateLyricsSettings?.invoke { it.copy(glowIntensity = glow) }
                    },
                    valueRange = 0.1f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = highlightColor,
                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                    )
                )

                // Inactive Blur Intensity (0 to 4.0 dp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Inactive Lyric Blur", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                    Text(String.format(Locale.getDefault(), "%.1f dp", lyricsSettings.inactiveBlurDp), color = highlightColor, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = lyricsSettings.inactiveBlurDp,
                    onValueChange = { blurVal ->
                        onUpdateLyricsSettings?.invoke { it.copy(inactiveBlurDp = blurVal) }
                    },
                    valueRange = 0f..4.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = highlightColor,
                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                    )
                )

                // Lyrics Alignment
                Text("Text Alignment", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(
                        Triple(LyricsAlignment.LEFT, Icons.Default.FormatAlignLeft, "Left"),
                        Triple(LyricsAlignment.CENTER, Icons.Default.FormatAlignCenter, "Center"),
                        Triple(LyricsAlignment.RIGHT, Icons.Default.FormatAlignRight, "Right")
                    ).forEach { (align, icon, label) ->
                        val isSelected = lyricsSettings.alignment == align
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) highlightColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                                .clickable {
                                    onUpdateLyricsSettings?.invoke { it.copy(alignment = align) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(icon, contentDescription = null, tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(label, color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Word-by-Word Karaoke Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Word-by-Word Karaoke", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                        Text("Progressive highlight of individual singing words", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = lyricsSettings.isWordByWordKaraokeEnabled,
                        onCheckedChange = { checked ->
                            onUpdateLyricsSettings?.invoke { it.copy(isWordByWordKaraokeEnabled = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = highlightColor,
                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            uncheckedTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
