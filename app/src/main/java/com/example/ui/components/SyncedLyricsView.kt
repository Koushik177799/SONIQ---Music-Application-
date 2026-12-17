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
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignRight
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnimationPerformanceMode
import com.example.data.model.LyricsAlignment
import com.example.data.model.LyricsAnimationStyle
import com.example.data.model.LyricsBackgroundStyle
import com.example.data.model.LyricsCustomizationSettings
import com.example.data.model.LyricsFontWeight
import com.example.data.model.LyricsHighlightColor
import com.example.data.model.LyricsLine
import com.example.ui.theme.LocalAnimationPerformanceMode
import com.example.ui.theme.SoniqThemeEngine
import com.example.ui.theme.neoBrutal
import com.example.ui.theme.resolveLyricsFontFamily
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
    onUpdateLyricsSettings: (((LyricsCustomizationSettings) -> LyricsCustomizationSettings) -> Unit)? = null,
    onImportLyrics: ((String) -> Unit)? = null,
    showToolbar: Boolean = true,
    animateLyrics: Boolean = true
) {
    val neo = MaterialTheme.neoBrutal
    val animMode = LocalAnimationPerformanceMode.current
    val clipboardManager = LocalClipboardManager.current
    var isCopied by remember { mutableStateOf(false) }

    var showOffsetSheet by remember { mutableStateOf(false) }
    var showFontSheet by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var manualLyricsDraft by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val resolvedInitialOffset = if (currentOffsetMs != 0L) currentOffsetMs else lyricsSettings.defaultOffsetMs
    var localOffsetMs by remember(resolvedInitialOffset) { mutableLongStateOf(resolvedInitialOffset) }
    val effectivePositionMs = (currentPositionMs + localOffsetMs).coerceAtLeast(0L)

    // Active highlight color: custom HEX overrides preset when set
    val highlightColor = remember(
        lyricsSettings.customActiveColorHex,
        lyricsSettings.highlightColor,
        neo.pink,
        neo.yellow
    ) {
        SoniqThemeEngine.parseHexColorOrNull(lyricsSettings.customActiveColorHex)
            ?: when (lyricsSettings.highlightColor) {
                LyricsHighlightColor.HOT_PINK -> neo.pink
                LyricsHighlightColor.VOX_YELLOW -> neo.yellow
                else -> Color(lyricsSettings.highlightColor.colorHex)
            }
    }

    val lyricsFontFamily = remember(lyricsSettings.fontFamily, lyricsSettings.studioFontOverride) {
        lyricsSettings.studioFontOverride?.let { com.example.ui.theme.resolveSoniqFontFamily(it) }
            ?: resolveLyricsFontFamily(lyricsSettings.fontFamily)
    }

    val lyricsContainerModifier = when (lyricsSettings.backgroundStyle) {
        LyricsBackgroundStyle.THEME_SOLID -> Modifier.background(Color.Transparent)
        LyricsBackgroundStyle.SOFT_TINT -> Modifier.background(
            Brush.verticalGradient(
                listOf(highlightColor.copy(alpha = 0.14f), neo.background)
            )
        )
        LyricsBackgroundStyle.DARK_CINEMA -> Modifier.background(Color.Black)
        LyricsBackgroundStyle.GLASS_CARD -> Modifier.background(neo.card)
    }

    if (lyrics.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .then(lyricsContainerModifier)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            NeoBrutalCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 5.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(neo.yellow)
                            .border(2.dp, neo.border, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = neo.onYellow,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "No Embedded Lyrics Found",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = neo.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "This local audio track has no embedded or .lrc lyrics yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = neo.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    if (onImportLyrics != null) {
                        Spacer(modifier = Modifier.height(16.dp))
                        NeoBrutalPillBadge(
                            text = "PASTE / ADD LYRICS",
                            backgroundColor = neo.buttonBg,
                            textColor = neo.onButtonBg,
                            fontSize = 13,
                            cornerRadius = 4.dp,
                            onClick = { showImportDialog = true },
                            modifier = Modifier.testTag("lyrics_import_btn")
                        )
                    }
                }
            }
        }

        if (showImportDialog && onImportLyrics != null) {
            ManualLyricsImportDialog(
                trackTitle = trackTitle,
                draft = manualLyricsDraft,
                onDraftChange = { manualLyricsDraft = it },
                onSave = {
                    if (manualLyricsDraft.isNotBlank()) {
                        onImportLyrics(manualLyricsDraft)
                        manualLyricsDraft = ""
                        showImportDialog = false
                    }
                },
                onDismiss = { showImportDialog = false }
            )
        }
        return
    }

    val activeIndex = lyrics.indexOfLast { it.timestampMs <= effectivePositionMs }.coerceAtLeast(0)
    val listState = rememberLazyListState()

    LaunchedEffect(
        activeIndex,
        animMode,
        lyricsSettings.autoScrollEnabled,
        lyricsSettings.autoScrollSpeed,
        animateLyrics
    ) {
        if (lyricsSettings.autoScrollEnabled && activeIndex in lyrics.indices) {
            val targetScroll = (activeIndex - 3).coerceAtLeast(0)
            if (!animateLyrics ||
                animMode == AnimationPerformanceMode.DISABLED_NON_ESSENTIAL ||
                animMode == AnimationPerformanceMode.MINIMAL ||
                lyricsSettings.animationStyle == LyricsAnimationStyle.INSTANT
            ) {
                listState.scrollToItem(targetScroll)
            } else {
                val speed = lyricsSettings.autoScrollSpeed.coerceIn(0.5f, 2.0f)
                if (speed >= 1.75f) {
                    listState.scrollToItem(targetScroll)
                } else {
                    if (speed < 0.85f) {
                        kotlinx.coroutines.delay(((1.0f - speed) * 180L).toLong().coerceAtLeast(0L))
                    }
                    listState.animateScrollToItem(targetScroll)
                }
            }
        }
    }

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

    val filteredIndices = remember(searchQuery, lyrics) {
        if (searchQuery.isBlank()) emptySet<Int>()
        else lyrics.mapIndexedNotNull { index, line ->
            if (line.text.contains(searchQuery, ignoreCase = true) ||
                (line.translation?.contains(searchQuery, ignoreCase = true) == true)
            ) index else null
        }.toSet()
    }

    val effectiveShowToolbar = showToolbar && !lyricsSettings.fullScreenMode

    Column(
        modifier = modifier
            .fillMaxSize()
            .then(lyricsContainerModifier)
            .testTag("synced_lyrics_view")
    ) {
        if (effectiveShowToolbar) {
            // Compact Neo-Brutalist Tools Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (localOffsetMs != 0L) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(neo.yellow)
                                .border(1.5.dp, neo.border, RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${if (localOffsetMs > 0) "+" else ""}${localOffsetMs}ms",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = neo.onYellow
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { isSearchActive = !isSearchActive },
                        modifier = Modifier.size(48.dp).testTag("lyrics_search_btn")
                    ) {
                        Icon(
                            imageVector = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Search Lyrics",
                            tint = if (isSearchActive) highlightColor else neo.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            onUpdateLyricsSettings?.invoke { it.copy(showTranslation = !it.showTranslation) }
                        },
                        modifier = Modifier.size(48.dp).testTag("lyrics_translate_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = "Toggle Translation",
                            tint = if (lyricsSettings.showTranslation) highlightColor else neo.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = { showOffsetSheet = true },
                        modifier = Modifier.size(48.dp).testTag("lyrics_offset_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Adjust Lyrics Sync Offset",
                            tint = if (localOffsetMs != 0L) highlightColor else neo.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = { showFontSheet = true },
                        modifier = Modifier.size(48.dp).testTag("lyrics_font_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Customize Lyrics Typography",
                            tint = neo.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (onImportLyrics != null) {
                        IconButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier.size(48.dp).testTag("lyrics_edit_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = "Edit or Import Lyrics",
                                tint = neo.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val fullLyricsText = lyrics.joinToString("\n") { it.text }
                            clipboardManager.setText(AnnotatedString(fullLyricsText))
                            isCopied = true
                        },
                        modifier = Modifier.size(48.dp).testTag("lyrics_copy_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy Lyrics",
                            tint = if (isCopied) highlightColor else neo.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = isSearchActive) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search lyric line...", fontSize = 13.sp, color = neo.textSecondary) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = neo.textPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(5.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = neo.textPrimary,
                        unfocusedTextColor = neo.textPrimary,
                        focusedContainerColor = neo.card,
                        unfocusedContainerColor = neo.card,
                        focusedBorderColor = neo.border,
                        unfocusedBorderColor = neo.border,
                        cursorColor = highlightColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Scrollable Lyrics List: Apple Music smooth zoom/glow on active line + custom/muted unfocused lyrics
        val customUnfocused = remember(lyricsSettings.customUnfocusedColorHex) {
            SoniqThemeEngine.parseHexColorOrNull(lyricsSettings.customUnfocusedColorHex)
        }
        val mutedBluePast = customUnfocused?.copy(alpha = 0.65f)
            ?: if (lyricsSettings.backgroundStyle == LyricsBackgroundStyle.DARK_CINEMA || neo.isDark) Color(0xFF6B94BF) else Color(0xFF456D96)
        val mutedBlueUpcoming = customUnfocused
            ?: if (lyricsSettings.backgroundStyle == LyricsBackgroundStyle.DARK_CINEMA || neo.isDark) Color(0xFF88B4E3) else Color(0xFF345E8C)

        val allowLyricsAnim = animateLyrics && animMode == AnimationPerformanceMode.FULL &&
            lyricsSettings.animationStyle != LyricsAnimationStyle.INSTANT

        val activeGlowShadow = if (lyricsSettings.currentLyricGlowEnabled && lyricsSettings.glowIntensity > 0f) {
            Shadow(
                color = highlightColor.copy(alpha = (0.35f + lyricsSettings.glowIntensity * 0.45f).coerceIn(0f, 0.9f)),
                offset = Offset(0f, 0f),
                blurRadius = (8f + lyricsSettings.glowIntensity * 18f)
            )
        } else null

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("synced_lyrics_list")
        ) {
            itemsIndexed(
                items = lyrics,
                key = { index, line -> "${trackId}_${index}_${line.timestampMs}" },
                contentType = { _, _ -> "lyric_line" }
            ) { index, line ->
                val isActive = index == activeIndex
                val isPast = index < activeIndex
                val isMatchingSearch = searchQuery.isNotBlank() && index in filteredIndices

                val targetColor = when {
                    isActive -> highlightColor
                    isPast -> mutedBluePast
                    else -> mutedBlueUpcoming
                }

                val targetScale = when {
                    !isActive -> 1.0f
                    lyricsSettings.animationStyle == LyricsAnimationStyle.SCALE_POP -> 1.08f
                    lyricsSettings.animationStyle == LyricsAnimationStyle.SMOOTH_SPRING -> 1.05f
                    lyricsSettings.animationStyle == LyricsAnimationStyle.FADE_ONLY -> 1.02f
                    else -> 1.0f
                }

                val scale = if (allowLyricsAnim) {
                    val animScale by animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "lyric_scale"
                    )
                    animScale
                } else {
                    if (isActive && animMode == AnimationPerformanceMode.REDUCED) 1.04f else 1.0f
                }

                val textColor = if (allowLyricsAnim) {
                    val animColor by animateColorAsState(
                        targetValue = targetColor,
                        label = "lyric_color"
                    )
                    animColor
                } else {
                    targetColor
                }

                val blurDp = if (allowLyricsAnim && !isActive && isPast && lyricsSettings.inactiveBlurDp > 0f) {
                    lyricsSettings.inactiveBlurDp.dp
                } else 0.dp

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = (lyricsSettings.lineSpacingFactor * 5.5f).dp)
                        .scale(scale)
                        .clip(RoundedCornerShape(5.dp))
                        .then(
                            if (isMatchingSearch) {
                                Modifier
                                    .background(neo.yellow.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                                    .border(1.5.dp, neo.border, RoundedCornerShape(5.dp))
                            } else Modifier
                        )
                        .clickable(
                            indication = ripple(color = highlightColor.copy(alpha = 0.25f)),
                            interactionSource = remember { MutableInteractionSource() },
                            onClick = { onSeekToTimestamp(line.timestampMs) }
                        )
                        .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = when (lyricsSettings.alignment) {
                        LyricsAlignment.LEFT -> Alignment.Start
                        LyricsAlignment.CENTER -> Alignment.CenterHorizontally
                        LyricsAlignment.RIGHT -> Alignment.End
                    }
                ) {
                    val words = line.words
                    if (isActive && lyricsSettings.isWordByWordKaraokeEnabled && !words.isNullOrEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                    isWordActive || isWordPast -> highlightColor
                                    else -> mutedBlueUpcoming.copy(alpha = 0.65f)
                                }
                                Text(
                                    text = "${word.word} ",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = lyricsFontFamily,
                                        fontSize = (lyricsSettings.fontSizeSp * 1.06f).sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = lyricsSettings.letterSpacingSp.sp,
                                        lineHeight = (lyricsSettings.fontSizeSp * 1.32f).sp,
                                        shadow = if (isWordActive) activeGlowShadow else null
                                    ),
                                    color = wordColor
                                )
                            }
                        }
                    } else {
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = lyricsFontFamily,
                                fontSize = if (isActive) (lyricsSettings.fontSizeSp * 1.10f).sp else (lyricsSettings.fontSizeSp * 0.84f).sp,
                                fontWeight = if (isActive) FontWeight.ExtraBold else composeFontWeight,
                                letterSpacing = lyricsSettings.letterSpacingSp.sp,
                                lineHeight = if (isActive) (lyricsSettings.fontSizeSp * 1.34f).sp else (lyricsSettings.fontSizeSp * 1.2f).sp,
                                shadow = if (isActive) activeGlowShadow else null
                            ),
                            color = textColor,
                            textAlign = composeTextAlign,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (lyricsSettings.showTranslation && !line.translation.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = line.translation,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = lyricsFontFamily,
                                fontSize = (lyricsSettings.fontSizeSp * 0.65f).sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = (lyricsSettings.fontSizeSp * 0.92f).sp
                            ),
                            color = mutedBluePast,
                            textAlign = composeTextAlign,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    // Dedicated Lyrics Offset Bottom Sheet
    if (showOffsetSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOffsetSheet = false },
            containerColor = neo.card,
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lyrics Sync Offset",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = neo.textPrimary
                        )
                        Text(
                            text = "Calibrate lyric timing for '$trackTitle'",
                            style = MaterialTheme.typography.bodySmall,
                            color = neo.textSecondary
                        )
                    }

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

                Spacer(modifier = Modifier.height(14.dp))

                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = neo.yellow.copy(alpha = 0.25f),
                    cornerRadius = 5.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${if (localOffsetMs > 0) "+" else ""}${localOffsetMs} ms",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 32.sp
                            ),
                            color = highlightColor
                        )
                        Text(
                            text = if (localOffsetMs < 0) "Lyrics show earlier" else if (localOffsetMs > 0) "Lyrics show later" else "Default timing",
                            style = MaterialTheme.typography.bodySmall,
                            color = neo.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Fine Tuning",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = neo.textSecondary
                )
                Slider(
                    value = localOffsetMs.toFloat(),
                    onValueChange = { localOffsetMs = it.toLong() },
                    onValueChangeFinished = { onSaveOffset?.invoke(localOffsetMs) },
                    valueRange = -5000f..5000f,
                    colors = SliderDefaults.colors(
                        thumbColor = highlightColor,
                        activeTrackColor = highlightColor,
                        inactiveTrackColor = neo.border.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("lyrics_offset_slider")
                )

                Spacer(modifier = Modifier.height(10.dp))

                val quickOffsets = listOf(-5000L, -3000L, -1000L, -500L, 0L, 500L, 1000L, 3000L, 5000L)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickOffsets.forEach { ms ->
                        val isSelected = localOffsetMs == ms
                        NeoBrutalFilterChip(
                            label = if (ms > 0) "+${ms}ms" else "${ms}ms",
                            isSelected = isSelected,
                            selectedBackgroundColor = highlightColor,
                            selectedTextColor = neo.onPink,
                            onClick = {
                                localOffsetMs = ms
                                onSaveOffset?.invoke(ms)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                NeoBrutalPillBadge(
                    text = "APPLY & SAVE OFFSET",
                    backgroundColor = neo.buttonBg,
                    textColor = neo.onButtonBg,
                    fontSize = 14,
                    cornerRadius = 4.dp,
                    onClick = {
                        onSaveOffset?.invoke(localOffsetMs)
                        showOffsetSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    // Lyrics Font & Styling Customization Sheet
    if (showFontSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFontSheet = false },
            containerColor = neo.card,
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
                    text = "Lyrics Typography",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = neo.textPrimary
                )
                Text(
                    text = "Personalize weights, alignment, highlight color and size",
                    style = MaterialTheme.typography.bodySmall,
                    color = neo.textSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = neo.background,
                    cornerRadius = 5.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Never a frown with golden brown",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = lyricsSettings.fontSizeSp.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = lyricsSettings.letterSpacingSp.sp
                            ),
                            color = highlightColor,
                            textAlign = composeTextAlign
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Through the ages she's heading west",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = (lyricsSettings.fontSizeSp * 0.78f).sp,
                                fontWeight = composeFontWeight
                            ),
                            color = if (neo.isDark) Color(0xFF88B4E3) else Color(0xFF345E8C),
                            modifier = if (lyricsSettings.inactiveBlurDp > 0f && animMode == AnimationPerformanceMode.FULL) {
                                Modifier.blur(lyricsSettings.inactiveBlurDp.dp)
                            } else {
                                Modifier
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text("Font Weight", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LyricsFontWeight.values().forEach { weight ->
                        val isSelected = lyricsSettings.fontWeight == weight
                        FilterChip(
                            selected = isSelected,
                            onClick = { onUpdateLyricsSettings?.invoke { it.copy(fontWeight = weight) } },
                            label = { Text(weight.displayName, fontWeight = FontWeight.Bold) },
                            shape = RoundedCornerShape(4.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = highlightColor,
                                selectedLabelColor = Color.White,
                                containerColor = neo.background,
                                labelColor = neo.textPrimary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text("Highlight Accent Color", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LyricsHighlightColor.values().forEach { colorOption ->
                        val isSelected = lyricsSettings.highlightColor == colorOption && lyricsSettings.customActiveColorHex.isBlank()
                        val optColor = Color(colorOption.colorHex)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(optColor)
                                .border(
                                    width = if (isSelected) 3.dp else 1.5.dp,
                                    color = neo.border,
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .clickable {
                                    onUpdateLyricsSettings?.invoke {
                                        it.copy(highlightColor = colorOption, customActiveColorHex = "")
                                    }
                                }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Font Size", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 13.sp)
                    Text("${lyricsSettings.fontSizeSp.toInt()} sp", color = highlightColor, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = lyricsSettings.fontSizeSp,
                    onValueChange = { size -> onUpdateLyricsSettings?.invoke { it.copy(fontSizeSp = size) } },
                    valueRange = 16f..34f,
                    colors = SliderDefaults.colors(
                        thumbColor = highlightColor,
                        activeTrackColor = highlightColor,
                        inactiveTrackColor = neo.border.copy(alpha = 0.2f)
                    )
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Inactive Lyric Blur", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 13.sp)
                    Text(String.format(Locale.getDefault(), "%.1f dp", lyricsSettings.inactiveBlurDp), color = highlightColor, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = lyricsSettings.inactiveBlurDp,
                    onValueChange = { blurVal -> onUpdateLyricsSettings?.invoke { it.copy(inactiveBlurDp = blurVal) } },
                    valueRange = 0f..4.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = highlightColor,
                        activeTrackColor = highlightColor,
                        inactiveTrackColor = neo.border.copy(alpha = 0.2f)
                    )
                )

                Text("Text Alignment", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 13.sp)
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
                        NeoBrutalCard(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            backgroundColor = if (isSelected) highlightColor else neo.background,
                            cornerRadius = 4.dp,
                            shadowOffsetX = 2.dp,
                            shadowOffsetY = 3.dp,
                            onClick = { onUpdateLyricsSettings?.invoke { it.copy(alignment = align) } }
                        ) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = label,
                                    tint = if (isSelected) Color.White else neo.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    label,
                                    color = if (isSelected) Color.White else neo.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Word-by-Word Karaoke", fontWeight = FontWeight.Bold, color = neo.textPrimary, fontSize = 13.sp)
                        Text("Highlight individual singing words when timed LRC tags exist", fontSize = 11.sp, color = neo.textSecondary)
                    }
                    Switch(
                        checked = lyricsSettings.isWordByWordKaraokeEnabled,
                        onCheckedChange = { checked ->
                            onUpdateLyricsSettings?.invoke { it.copy(isWordByWordKaraokeEnabled = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = highlightColor,
                            uncheckedThumbColor = neo.textSecondary,
                            uncheckedTrackColor = neo.background
                        )
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showImportDialog && onImportLyrics != null) {
        ManualLyricsImportDialog(
            trackTitle = trackTitle,
            draft = manualLyricsDraft,
            onDraftChange = { manualLyricsDraft = it },
            onSave = {
                if (manualLyricsDraft.isNotBlank()) {
                    onImportLyrics(manualLyricsDraft)
                    manualLyricsDraft = ""
                    showImportDialog = false
                }
            },
            onDismiss = { showImportDialog = false }
        )
    }
}

@Composable
private fun ManualLyricsImportDialog(
    trackTitle: String,
    draft: String,
    onDraftChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = neo.card,
        titleContentColor = neo.textPrimary,
        textContentColor = neo.textPrimary,
        title = {
            Text(
                text = "Import Lyrics for $trackTitle",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
        },
        text = {
            Column {
                Text(
                    text = "Paste synced .lrc tags (e.g. [00:14.20] Line) or plain lyrics text.",
                    style = MaterialTheme.typography.bodySmall,
                    color = neo.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    placeholder = { Text("[00:12.00] First line...") },
                    minLines = 5,
                    maxLines = 8,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = neo.textPrimary,
                        unfocusedTextColor = neo.textPrimary,
                        focusedBorderColor = neo.border,
                        unfocusedBorderColor = neo.border
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                colors = ButtonDefaults.buttonColors(containerColor = neo.yellow, contentColor = neo.onYellow)
            ) {
                Text("Save Lyrics", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = neo.textSecondary, fontWeight = FontWeight.Bold)
            }
        }
    )
}
