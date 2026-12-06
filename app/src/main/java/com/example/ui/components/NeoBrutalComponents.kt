package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
 * Draws crisp solid offset Neo-Brutalist shadow + solid surface + crisp black outline.
 */
fun Modifier.neoBrutalSurface(
    backgroundColor: Color,
    borderColor: Color,
    shadowColor: Color,
    cornerRadius: Dp = 18.dp,
    borderWidth: Dp = 2.dp,
    shadowOffsetX: Dp = 3.dp,
    shadowOffsetY: Dp = 4.dp
): Modifier = this
    .drawBehind {
        val ox = shadowOffsetX.toPx()
        val oy = shadowOffsetY.toPx()
        val cr = cornerRadius.toPx()
        drawRoundRect(
            color = shadowColor,
            topLeft = Offset(ox, oy),
            size = size,
            cornerRadius = CornerRadius(cr, cr)
        )
    }
    .clip(RoundedCornerShape(cornerRadius))
    .background(backgroundColor)
    .border(borderWidth, borderColor, RoundedCornerShape(cornerRadius))

@Composable
fun NeoBrutalCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.neoBrutal.card,
    borderColor: Color = MaterialTheme.neoBrutal.border,
    shadowColor: Color = MaterialTheme.neoBrutal.shadow,
    cornerRadius: Dp = 18.dp,
    borderWidth: Dp = 2.dp,
    shadowOffsetX: Dp = 3.dp,
    shadowOffsetY: Dp = 4.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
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
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = borderColor.copy(alpha = 0.14f)),
                        onClick = onClick
                    )
                } else Modifier
            ),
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
    cornerRadius: Dp = 14.dp,
    fontSize: Int = 18,
    horizontalPadding: Dp = 18.dp,
    verticalPadding: Dp = 10.dp,
    onClick: (() -> Unit)? = null
) {
    val neo = MaterialTheme.neoBrutal
    NeoBrutalCard(
        modifier = modifier,
        backgroundColor = backgroundColor,
        borderColor = neo.border,
        shadowColor = neo.shadow,
        cornerRadius = cornerRadius,
        borderWidth = 2.2.dp,
        shadowOffsetX = 3.dp,
        shadowOffsetY = 4.dp,
        onClick = onClick
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize.sp,
                letterSpacing = (-0.2).sp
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
 * Rounded-square Neo-Brutalist Icon Button (e.g. < back, v collapse, + add, download, search, ⋮ menu).
 */
@Composable
fun NeoBrutalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.neoBrutal.card,
    iconTint: Color = MaterialTheme.neoBrutal.textPrimary,
    size: Dp = 48.dp,
    cornerRadius: Dp = 14.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    NeoBrutalCard(
        modifier = modifier.size(size),
        backgroundColor = backgroundColor,
        borderColor = neo.border,
        shadowColor = neo.shadow,
        cornerRadius = cornerRadius,
        borderWidth = 2.2.dp,
        shadowOffsetX = 3.dp,
        shadowOffsetY = 3.5.dp,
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
 * Neo-Brutalist Category / Filter Chip (Home moods & Search filters).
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
        modifier = modifier.height(42.dp),
        backgroundColor = if (isSelected) selectedBackgroundColor else neo.card,
        borderColor = neo.border,
        shadowColor = neo.shadow,
        cornerRadius = 12.dp,
        borderWidth = 2.dp,
        shadowOffsetX = 2.5.dp,
        shadowOffsetY = 3.5.dp,
        onClick = onClick
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            ),
            color = if (isSelected) selectedTextColor else neo.textPrimary,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 16.dp)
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
    modifier: Modifier = Modifier
) {
    val neo = MaterialTheme.neoBrutal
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
                .height(38.dp)
        ) {
            val w = size.width
            val h = size.height
            val centerY = h / 2f
            val trackHeight = 14.dp.toPx()
            val trackTop = centerY - trackHeight / 2f
            val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

            val thumbWidth = 6.dp.toPx()
            val thumbHeight = 32.dp.toPx()
            val thumbX = (displayProgress * (w - thumbWidth)).coerceIn(0f, (w - thumbWidth).coerceAtLeast(0f))

            // Active pink left segment
            val activeEnd = (thumbX - 4.dp.toPx()).coerceAtLeast(0f)
            if (activeEnd > 2f) {
                drawRoundRect(
                    color = neo.pink,
                    topLeft = Offset(0f, trackTop),
                    size = Size(activeEnd, trackHeight),
                    cornerRadius = corner
                )
            }

            // Inactive dark slate right segment
            val inactiveStart = (thumbX + thumbWidth + 4.dp.toPx()).coerceAtMost(w)
            val inactiveWidth = (w - inactiveStart).coerceAtLeast(0f)
            if (inactiveWidth > 2f) {
                drawRoundRect(
                    color = neo.seekTrack,
                    topLeft = Offset(inactiveStart, trackTop),
                    size = Size(inactiveWidth, trackHeight),
                    cornerRadius = corner
                )
                // Small pink dot near right cap
                if (inactiveWidth > 18.dp.toPx()) {
                    drawCircle(
                        color = neo.pink,
                        radius = 2.2.dp.toPx(),
                        center = Offset(w - 9.dp.toPx(), centerY)
                    )
                }
            }

            // Tall vertical pink cursor thumb
            drawRoundRect(
                color = neo.pink,
                topLeft = Offset(thumbX, centerY - thumbHeight / 2f),
                size = Size(thumbWidth, thumbHeight),
                cornerRadius = CornerRadius(thumbWidth / 2f, thumbWidth / 2f)
            )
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
                                cornerRadius = 12.dp,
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
