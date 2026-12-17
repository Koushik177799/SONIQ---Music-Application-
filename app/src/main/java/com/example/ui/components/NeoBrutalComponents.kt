package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.ui.theme.ThemePaletteOption
import com.example.ui.theme.neoBrutal

/**
 * Single-pass GPU-cached Neo-Brutalist surface: draws solid offset shadow, solid card fill,
 * and crisp outline in ONE drawWithCache pass with ZERO GPU stencil/clip layers and ZERO
 * per-frame RoundedCornerShape / Path allocations.
 */
fun Modifier.neoBrutalSurface(
    backgroundColor: Color,
    borderColor: Color,
    shadowColor: Color,
    cornerRadius: Dp = 5.dp,
    borderWidth: Dp = 2.dp,
    shadowOffsetX: Dp = 2.5.dp,
    shadowOffsetY: Dp = 3.5.dp
): Modifier = this.drawWithCache {
    val ox = shadowOffsetX.toPx()
    val oy = shadowOffsetY.toPx()
    val cr = cornerRadius.toPx()
    val bw = borderWidth.toPx()
    val halfBw = bw * 0.5f
    val corner = CornerRadius(cr, cr)
    val shadowTopLeft = Offset(ox, oy)
    val borderTopLeft = Offset(halfBw, halfBw)
    val borderSize = Size(
        width = (size.width - bw).coerceAtLeast(0f),
        height = (size.height - bw).coerceAtLeast(0f)
    )
    val borderCorner = CornerRadius((cr - halfBw).coerceAtLeast(0f), (cr - halfBw).coerceAtLeast(0f))
    val borderStroke = Stroke(width = bw)

    onDrawBehind {
        if (ox != 0f || oy != 0f) {
            drawRoundRect(
                color = shadowColor,
                topLeft = shadowTopLeft,
                size = size,
                cornerRadius = corner
            )
        }
        drawRoundRect(
            color = backgroundColor,
            size = size,
            cornerRadius = corner
        )
        if (bw > 0f) {
            drawRoundRect(
                color = borderColor,
                topLeft = borderTopLeft,
                size = borderSize,
                cornerRadius = borderCorner,
                style = borderStroke
            )
        }
    }
}

@Composable
fun NeoBrutalCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.neoBrutal.card,
    borderColor: Color = MaterialTheme.neoBrutal.border,
    shadowColor: Color = MaterialTheme.neoBrutal.shadow,
    cornerRadius: Dp = MaterialTheme.neoBrutal.cornerRadius,
    borderWidth: Dp = MaterialTheme.neoBrutal.borderWidth,
    shadowOffsetX: Dp = MaterialTheme.neoBrutal.shadowOffsetX,
    shadowOffsetY: Dp = MaterialTheme.neoBrutal.shadowOffsetY,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val clickableModifier = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .neoBrutalSurface(
                backgroundColor = backgroundColor,
                borderColor = borderColor,
                shadowColor = shadowColor,
                cornerRadius = cornerRadius,
                borderWidth = borderWidth,
                shadowOffsetX = shadowOffsetX,
                shadowOffsetY = shadowOffsetY
            )
            .then(clickableModifier),
        content = content
    )
}

/**
 * Top Screen Pill Title Badge (e.g. Yellow "Home", Pink "Playlists", Yellow "Search", Pink "Settings")
 * or Section Badge (e.g. Yellow "2 PLAYLISTS", Yellow "Songs").
 */
@Composable
fun NeoBrutalPillBadge(
    text: String,
    backgroundColor: Color,
    textColor: Color = MaterialTheme.neoBrutal.textPrimary,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 4.dp,
    fontSize: Int = 16,
    horizontalPadding: Dp = 14.dp,
    verticalPadding: Dp = 7.dp,
    onClick: (() -> Unit)? = null
) {
    val neo = MaterialTheme.neoBrutal
    NeoBrutalCard(
        modifier = modifier,
        backgroundColor = backgroundColor,
        borderColor = neo.border,
        shadowColor = neo.shadow,
        cornerRadius = cornerRadius,
        borderWidth = 2.dp,
        shadowOffsetX = 2.5.dp,
        shadowOffsetY = 3.5.dp,
        onClick = onClick
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize.sp,
                letterSpacing = 0.6.sp
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding)
        )
    }
}

/**
 * Crisp rectangular Retro-Industrial Icon Button.
 */
@Composable
fun NeoBrutalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.neoBrutal.card,
    iconTint: Color = MaterialTheme.neoBrutal.iconPrimary,
    size: Dp = 48.dp,
    cornerRadius: Dp = 4.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    NeoBrutalCard(
        modifier = modifier.size(size),
        backgroundColor = backgroundColor,
        borderColor = neo.border,
        shadowColor = neo.shadow,
        cornerRadius = cornerRadius,
        borderWidth = 2.dp,
        shadowOffsetX = 2.5.dp,
        shadowOffsetY = 3.dp,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier.align(Alignment.Center),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * Retro-Industrial Category / Filter Tag.
 */
@Composable
fun NeoBrutalFilterChip(
    label: String,
    isSelected: Boolean,
    selectedBackgroundColor: Color,
    selectedTextColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neo = MaterialTheme.neoBrutal
    NeoBrutalCard(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(38.dp),
        backgroundColor = if (isSelected) selectedBackgroundColor else neo.card,
        borderColor = neo.border,
        shadowColor = neo.shadow,
        cornerRadius = 4.dp,
        borderWidth = 2.dp,
        shadowOffsetX = 2.dp,
        shadowOffsetY = 3.dp,
        onClick = onClick
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.5.sp,
                letterSpacing = 0.5.sp
            ),
            color = if (isSelected) selectedTextColor else neo.textPrimary,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 12.dp)
        )
    }
}

/**
 * Multi-slice circular color wheel swatch matching Reference #6 Settings Screen.
 */
@Composable
fun NeoBrutalColorWheelSwatch(
    palette: ThemePaletteOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp
) {
    val neo = MaterialTheme.neoBrutal
    val slices = palette.wheelColors.ifEmpty { listOf(palette.pink, palette.yellow, palette.cyan) }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("theme_swatch_${palette.id}"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokeW = if (isSelected) 3.dp.toPx() else 2.dp.toPx()
            val inset = strokeW / 2f
            val diameter = this.size.minDimension - strokeW
            val sweep = 360f / slices.size.toFloat()

            slices.forEachIndexed { idx, color ->
                drawArc(
                    color = color,
                    startAngle = -90f + idx * sweep,
                    sweepAngle = sweep + 0.8f,
                    useCenter = true,
                    topLeft = Offset(inset, inset),
                    size = Size(diameter, diameter)
                )
            }

            drawCircle(
                color = if (isSelected) neo.border else neo.border.copy(alpha = 0.85f),
                radius = diameter / 2f,
                style = Stroke(width = strokeW)
            )
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(neo.card)
                    .border(1.5.dp, neo.border, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "${palette.displayName} selected",
                    tint = neo.textPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Custom Neo-Brutalist Seek Bar matching Reference #2:
 * - Thick dark slate pill track (#4A4656)
 * - Bright pink (#F00078) active left fill
 * - Tall vertical rounded pink cursor bar thumb overlapping track
 * - Small pink dot near right end
 */
@Composable
fun NeoBrutalSeekBar(
    progress: Float,
    onSeekingChange: (Boolean, Float) -> Unit,
    onSeekFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    progressBarStyle: com.example.data.model.ProgressBarStyle = com.example.data.model.ProgressBarStyle.NEO_BRUTAL_BLOCK,
    activeColorOverride: Color? = null
) {
    val neo = MaterialTheme.neoBrutal
    val activeFill = activeColorOverride ?: neo.progressBarColor
    var widthPx by remember { mutableFloatStateOf(1f) }
    var dragProgress by remember { mutableFloatStateOf(progress) }
    var isDragging by remember { mutableStateOf(false) }

    val latestProgress by rememberUpdatedState(progress)
    val latestOnSeekingChange by rememberUpdatedState(onSeekingChange)
    val latestOnSeekFinished by rememberUpdatedState(onSeekFinished)

    val displayProgress = (if (isDragging) dragProgress else progress).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    var latestP = (down.position.x / widthPx).coerceIn(0f, 1f)
                    isDragging = true
                    dragProgress = latestP
                    latestOnSeekingChange(true, latestP)

                    var completedNormally = false
                    try {
                        completedNormally = drag(down.id) { change ->
                            change.consume()
                            latestP = (change.position.x / widthPx).coerceIn(0f, 1f)
                            dragProgress = latestP
                            latestOnSeekingChange(true, latestP)
                        }
                    } finally {
                        isDragging = false
                        if (completedNormally) {
                            latestOnSeekFinished(latestP)
                        } else {
                            latestOnSeekingChange(false, latestProgress)
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
            val w = size.width
            val h = size.height
            val centerY = h / 2f

            when (progressBarStyle) {
                com.example.data.model.ProgressBarStyle.SLIM_PILL -> {
                    val trackH = 5.dp.toPx()
                    val top = centerY - trackH / 2f
                    val cr = CornerRadius(trackH / 2f, trackH / 2f)
                    drawRoundRect(color = neo.seekTrack, topLeft = Offset(0f, top), size = Size(w, trackH), cornerRadius = cr)
                    val activeW = (displayProgress * w).coerceIn(0f, w)
                    if (activeW > 0.5f) {
                        drawRoundRect(color = activeFill, topLeft = Offset(0f, top), size = Size(activeW, trackH), cornerRadius = cr)
                    }
                    drawCircle(color = activeFill, radius = 7.dp.toPx(), center = Offset(activeW.coerceIn(7.dp.toPx(), (w - 7.dp.toPx()).coerceAtLeast(7.dp.toPx())), centerY))
                }
                com.example.data.model.ProgressBarStyle.WAVEFORM_BARS -> {
                    val barCount = 36
                    val slotW = w / barCount
                    val barW = (slotW * 0.56f).coerceAtLeast(2.dp.toPx())
                    val activeIdx = (displayProgress * barCount).toInt()
                    for (i in 0 until barCount) {
                        val pattern = 0.28f + 0.65f * kotlin.math.abs(kotlin.math.sin(i * 0.72 + 0.4)).toFloat()
                        val barH = (h * 0.85f * pattern).coerceAtLeast(5.dp.toPx())
                        val bx = i * slotW + (slotW - barW) / 2f
                        val by = centerY - barH / 2f
                        drawRoundRect(
                            color = if (i <= activeIdx) activeFill else neo.seekTrack,
                            topLeft = Offset(bx, by),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }
                com.example.data.model.ProgressBarStyle.ROUNDED_CAPSULE -> {
                    val trackH = 14.dp.toPx()
                    val top = centerY - trackH / 2f
                    val cr = CornerRadius(trackH / 2f, trackH / 2f)
                    drawRoundRect(color = neo.seekTrack, topLeft = Offset(0f, top), size = Size(w, trackH), cornerRadius = cr)
                    val activeW = (displayProgress * w).coerceIn(0f, w)
                    if (activeW > 1f) {
                        drawRoundRect(color = activeFill, topLeft = Offset(0f, top), size = Size(activeW, trackH), cornerRadius = cr)
                    }
                    drawRoundRect(color = neo.border, topLeft = Offset(0f, top), size = Size(w, trackH), cornerRadius = cr, style = Stroke(width = 1.4.dp.toPx()))
                }
                com.example.data.model.ProgressBarStyle.NEO_BRUTAL_BLOCK -> {
                    val trackHeight = 10.dp.toPx()
                    val trackTop = centerY - trackHeight / 2f
                    val corner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    val thumbWidth = 9.dp.toPx()
                    val thumbHeight = 24.dp.toPx()
                    val thumbX = (displayProgress * (w - thumbWidth)).coerceIn(0f, (w - thumbWidth).coerceAtLeast(0f))

                    drawRoundRect(color = neo.seekTrack, topLeft = Offset(0f, trackTop), size = Size(w, trackHeight), cornerRadius = corner)
                    val activeW = thumbX.coerceAtLeast(0f)
                    if (activeW > 1f) {
                        drawRoundRect(color = activeFill, topLeft = Offset(0f, trackTop), size = Size(activeW, trackHeight), cornerRadius = corner)
                    }
                    drawRoundRect(color = neo.border, topLeft = Offset(0f, trackTop), size = Size(w, trackHeight), cornerRadius = corner, style = Stroke(width = 1.6.dp.toPx()))
                    val thumbTop = centerY - thumbHeight / 2f
                    drawRoundRect(color = activeFill, topLeft = Offset(thumbX, thumbTop), size = Size(thumbWidth, thumbHeight), cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()))
                    drawRoundRect(color = neo.border, topLeft = Offset(thumbX, thumbTop), size = Size(thumbWidth, thumbHeight), cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()), style = Stroke(width = 1.8.dp.toPx()))
                }
            }
        }
    }
}

/**
 * Reusable Playlist Picker Dialog so "Add to Playlist" works everywhere across SONIQ.
 */
@Composable
fun AddToPlaylistDialog(
    track: Track,
    playlists: List<Playlist>,
    onAddTrack: (playlistId: String) -> Unit,
    onCreateAndAdd: (name: String) -> Unit,
    onDismiss: () -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    var newPlaylistName by remember { mutableStateOf("") }
    val userPlaylists = remember(playlists) { playlists.filter { !it.isSmart } }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = neo.card,
        titleContentColor = neo.textPrimary,
        textContentColor = neo.textPrimary,
        title = {
            Column {
                Text(
                    text = "Add to Playlist",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = "${track.title} • ${track.artist}",
                    style = MaterialTheme.typography.bodySmall,
                    color = neo.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (userPlaylists.isEmpty()) {
                    Text(
                        text = "No custom playlists yet. Create one below:",
                        style = MaterialTheme.typography.bodySmall,
                        color = neo.textSecondary
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(userPlaylists, key = { it.id }) { pl ->
                            NeoBrutalCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 4.dp,
                                shadowOffsetX = 2.dp,
                                shadowOffsetY = 3.dp,
                                onClick = {
                                    onAddTrack(pl.id)
                                    onDismiss()
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(neo.yellow)
                                            .border(1.5.dp, neo.border, RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlaylistPlay,
                                            contentDescription = null,
                                            tint = neo.onYellow,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = pl.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = neo.textPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add",
                                        tint = neo.pink
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        placeholder = { Text("New playlist name", fontSize = 13.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = neo.border,
                            unfocusedBorderColor = neo.border,
                            focusedTextColor = neo.textPrimary,
                            unfocusedTextColor = neo.textPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    NeoBrutalIconButton(
                        onClick = {
                            val trimmed = newPlaylistName.trim()
                            if (trimmed.isNotEmpty()) {
                                onCreateAndAdd(trimmed)
                                onDismiss()
                            }
                        },
                        backgroundColor = neo.yellow,
                        size = 48.dp
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Create playlist",
                            tint = neo.onYellow
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold, color = neo.textPrimary)
            }
        }
    )
}
