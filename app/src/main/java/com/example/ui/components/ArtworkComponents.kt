package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Size
import com.example.data.model.Track
import com.example.ui.theme.neoBrutal

/**
 * Zero-recomposition, zero-composable-node Painter used as Coil placeholder/error/fallback.
 * Draws a crisp retro-industrial tile + centered eighth-note icon directly on GPU Canvas
 * so scrolling thumbnails NEVER trigger a Compose state flip when images finish decoding.
 */
@Immutable
private class SoniqFallbackPainter(
    private val bgColor: Color,
    private val iconColor: Color
) : Painter() {
    override val intrinsicSize: ComposeSize = ComposeSize.Unspecified

    override fun DrawScope.onDraw() {
        drawRect(color = bgColor)
        val unit = size.minDimension
        if (unit <= 0f) return
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val stemHeight = unit * 0.34f
        val headRadius = unit * 0.085f
        val strokeW = (unit * 0.06f).coerceIn(2f, 8f)

        val headCenter = Offset(cx - unit * 0.04f, cy + stemHeight * 0.38f)
        val stemX = headCenter.x + headRadius * 0.85f
        val stemTopY = headCenter.y - stemHeight

        drawCircle(color = iconColor, radius = headRadius, center = headCenter)
        drawLine(
            color = iconColor,
            start = Offset(stemX, headCenter.y),
            end = Offset(stemX, stemTopY),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = iconColor,
            start = Offset(stemX, stemTopY),
            end = Offset(stemX + unit * 0.14f, stemTopY + unit * 0.07f),
            strokeWidth = strokeW * 1.25f,
            cap = StrokeCap.Round
        )
    }
}

private val LightFallbackPainter = SoniqFallbackPainter(
    bgColor = Color(0xFFF0F0F4),
    iconColor = Color(0xB8111111)
)

private val DarkFallbackPainter = SoniqFallbackPainter(
    bgColor = Color(0xFF1E1E28),
    iconColor = Color(0xB8F2F2F7)
)

/**
 * High-performance Artwork Composable for SONIQ.
 *
 * - Zero mid-scroll recompositions (uses Coil's native Painter placeholder/error/fallback
 *   instead of mutating `imageLoaded` MutableState on every thumbnail decode).
 * - Explicit pixel target dimensions, RGB_565 decoding, and deterministic cache keys.
 * - Optional single-pass border outline drawn in drawWithContent (avoiding nested Boxes/double clips).
 */
@Composable
fun SoniqArtworkImage(
    model: Any? = null,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    artworkUri: Any? = null,
    shape: Shape = RoundedCornerShape(12.dp),
    iconSize: Dp = 22.dp,
    targetSizePx: Int = 160,
    borderColor: Color = Color.Unspecified,
    borderWidth: Dp = 0.dp,
    clipToShape: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val isDark = MaterialTheme.neoBrutal.isDark
    val fallbackPainter = if (isDark) DarkFallbackPainter else LightFallbackPainter
    val effectiveModel = artworkUri ?: model

    val hasValidModel = when (effectiveModel) {
        null -> false
        is String -> effectiveModel.isNotBlank()
        is Uri -> effectiveModel.toString().isNotBlank()
        else -> true
    }

    val baseModifier = modifier
        .then(if (clipToShape) Modifier.clip(shape) else Modifier)
        .then(
            if (borderColor != Color.Unspecified && borderWidth > 0.dp) {
                Modifier.drawWithCache {
                    val bw = borderWidth.toPx()
                    val half = bw * 0.5f
                    val stroke = Stroke(width = bw)
                    onDrawWithContent {
                        drawContent()
                        drawRect(
                            color = borderColor,
                            topLeft = Offset(half, half),
                            size = ComposeSize((size.width - bw).coerceAtLeast(0f), (size.height - bw).coerceAtLeast(0f)),
                            style = stroke
                        )
                    }
                }
            } else {
                Modifier
            }
        )
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    if (hasValidModel) {
        val context = LocalContext.current
        val safePx = targetSizePx.coerceIn(64, 1024)
        val request = remember(context, effectiveModel, safePx) {
            val keyBase = effectiveModel.toString()
            ImageRequest.Builder(context)
                .data(effectiveModel)
                .size(Size(safePx, safePx))
                .precision(Precision.INEXACT)
                .allowRgb565(true)
                .crossfade(false)
                .memoryCacheKey("${keyBase}_$safePx")
                .diskCacheKey(keyBase)
                .build()
        }

        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            modifier = baseModifier,
            placeholder = fallbackPainter,
            error = fallbackPainter,
            fallback = fallbackPainter,
            contentScale = ContentScale.Crop
        )
    } else {
        Image(
            painter = fallbackPainter,
            contentDescription = contentDescription ?: "SONIQ Audio",
            modifier = baseModifier,
            contentScale = ContentScale.Crop
        )
    }
}

/**
 * Strictly-skippable thumbnail Composable for LazyColumn / LazyVerticalGrid rows.
 * Accepts ONLY immutable/primitive parameters (String, Dp, Color, Int — zero `Any?`) so Compose
 * guarantees 100% skippability during high-velocity 90/120Hz scrolling.
 */
@Composable
fun SoniqTrackThumbnail(
    coverUrl: String,
    contentDescription: String,
    sizeDp: Dp,
    borderColor: Color,
    borderWidth: Dp,
    targetSizePx: Int = 128,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.neoBrutal.isDark
    val fallbackPainter = if (isDark) DarkFallbackPainter else LightFallbackPainter

    val framedModifier = modifier
        .size(sizeDp)
        .then(
            if (borderColor != Color.Unspecified && borderWidth > 0.dp) {
                Modifier.drawWithCache {
                    val bw = borderWidth.toPx()
                    val half = bw * 0.5f
                    val stroke = Stroke(width = bw)
                    onDrawWithContent {
                        drawContent()
                        drawRect(
                            color = borderColor,
                            topLeft = Offset(half, half),
                            size = ComposeSize((size.width - bw).coerceAtLeast(0f), (size.height - bw).coerceAtLeast(0f)),
                            style = stroke
                        )
                    }
                }
            } else {
                Modifier
            }
        )

    if (coverUrl.isNotBlank()) {
        val context = LocalContext.current
        val safePx = targetSizePx.coerceIn(64, 512)
        val request = remember(context, coverUrl, safePx) {
            ImageRequest.Builder(context)
                .data(coverUrl)
                .size(Size(safePx, safePx))
                .precision(Precision.INEXACT)
                .allowRgb565(true)
                .crossfade(false)
                .memoryCacheKey("${coverUrl}_$safePx")
                .diskCacheKey(coverUrl)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            modifier = framedModifier,
            placeholder = fallbackPainter,
            error = fallbackPainter,
            fallback = fallbackPainter,
            contentScale = ContentScale.Crop
        )
    } else {
        Image(
            painter = fallbackPainter,
            contentDescription = contentDescription,
            modifier = framedModifier,
            contentScale = ContentScale.Crop
        )
    }
}

/**
 * Lightweight default SONIQ placeholder with crisp theme-adaptive music glyph.
 */
@Composable
fun SoniqArtworkPlaceholder(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    iconSize: Dp = 22.dp,
    isDark: Boolean = false,
    primaryColor: Color = MaterialTheme.colorScheme.primary
) {
    val bgColor = if (isDark) Color(0xFF1E1E28) else Color(0xFFF0F0F4)
    val accent = if (isDark) Color(0xFFF2F2F7) else Color(0xFF111111)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.MusicNote,
            contentDescription = "SONIQ Audio",
            tint = accent.copy(alpha = 0.72f),
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Manual Album Artwork Editor Dialog.
 *
 * Allows users to import images from Android Photo Picker and apply to:
 * - This song only
 * - Entire album
 * - Remove custom artwork
 */
@Composable
fun ManualArtworkEditorDialog(
    track: Track,
    onDismiss: () -> Unit,
    onApplyToTrack: (Uri) -> Unit = {},
    onApplyToAlbum: (Uri) -> Unit = {},
    onRemoveArtwork: () -> Unit = {},
    onSaveTrackArtwork: ((Uri) -> Unit)? = null,
    onSaveAlbumArtwork: ((Uri) -> Unit)? = null,
    onResetArtwork: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val effectiveApplyToTrack: (Uri) -> Unit = onSaveTrackArtwork ?: onApplyToTrack
    val effectiveApplyToAlbum: (Uri) -> Unit = onSaveAlbumArtwork ?: onApplyToAlbum
    val effectiveRemoveArtwork: () -> Unit = onResetArtwork ?: onRemoveArtwork

    val isGenericAlbum = remember(track.album) {
        com.example.data.audio.AlbumArtworkManager.isGenericAlbum(track.album)
    }

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var applyScope by remember(isGenericAlbum) {
        mutableStateOf(if (isGenericAlbum) ArtworkScope.TRACK else ArtworkScope.ALBUM)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            validationError = null
            selectedImageUri = uri
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Album Artwork Editor",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Artwork Preview
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    SoniqArtworkImage(
                        model = selectedImageUri ?: track.coverUrl,
                        contentDescription = "Artwork Preview",
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(16.dp),
                        iconSize = 44.dp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = "Album: ${track.album}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Gallery Picker Button
                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedImageUri == null) "Select New Artwork from Gallery" else "Choose Different Image",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                if (selectedImageUri != null) {
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Apply selected artwork to:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { applyScope = ArtworkScope.TRACK },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = if (applyScope == ArtworkScope.TRACK) {
                                ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                )
                            } else ButtonDefaults.outlinedButtonColors()
                        ) {
                            Text("Song Only", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                if (!isGenericAlbum) {
                                    applyScope = ArtworkScope.ALBUM
                                }
                            },
                            enabled = !isGenericAlbum,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = if (applyScope == ArtworkScope.ALBUM && !isGenericAlbum) {
                                ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                )
                            } else ButtonDefaults.outlinedButtonColors()
                        ) {
                            Text("Entire Album", fontSize = 12.sp)
                        }
                    }

                    if (isGenericAlbum) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Generic album tag detected — applying to this song only.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!validationError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Remove Custom Artwork Option
                TextButton(
                    onClick = {
                        effectiveRemoveArtwork()
                        onDismiss()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Reset to Default / Embedded Artwork",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            if (selectedImageUri != null) {
                Button(
                    onClick = {
                        val uri = selectedImageUri ?: return@Button
                        val readable = com.example.data.audio.AlbumArtworkManager.isArtworkUriAccessible(
                            uri.toString(),
                            context
                        )
                        if (!readable) {
                            validationError = "Unable to read the selected image. Please pick a valid image."
                            return@Button
                        }
                        if (applyScope == ArtworkScope.ALBUM && !isGenericAlbum) {
                            effectiveApplyToAlbum(uri)
                        } else {
                            effectiveApplyToTrack(uri)
                        }
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        titleContentColor = MaterialTheme.colorScheme.onSurface
    )
}

enum class ArtworkScope {
    TRACK, ALBUM
}
