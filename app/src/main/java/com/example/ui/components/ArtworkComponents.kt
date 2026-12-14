package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Size
import com.example.data.model.Track
import com.example.ui.theme.liquidGlass

/**
 * High-performance Artwork Composable for SONIQ.
 *
 * Uses downsampled AsyncImage (no SubcomposeAsyncImage overhead inside LazyColumn)
 * with explicit pixel target dimensions, RGB_565 decoding, and deterministic cache keys.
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
    onClick: (() -> Unit)? = null
) {
    val theme = MaterialTheme.liquidGlass
    val isDark = theme.isDark
    val primaryColor = MaterialTheme.colorScheme.primary
    val effectiveModel = artworkUri ?: model

    val hasValidModel = when (effectiveModel) {
        null -> false
        is String -> effectiveModel.isNotBlank()
        is Uri -> effectiveModel.toString().isNotBlank()
        else -> true
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (hasValidModel) {
            val context = LocalContext.current
            var imageLoaded by remember(effectiveModel) { mutableStateOf(false) }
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

            if (!imageLoaded) {
                SoniqArtworkPlaceholder(
                    shape = shape,
                    iconSize = iconSize,
                    isDark = isDark,
                    primaryColor = primaryColor
                )
            }

            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onSuccess = { imageLoaded = true },
                onError = { imageLoaded = false }
            )
        } else {
            SoniqArtworkPlaceholder(
                shape = shape,
                iconSize = iconSize,
                isDark = isDark,
                primaryColor = primaryColor
            )
        }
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
    val effectiveApplyToTrack: (Uri) -> Unit = onSaveTrackArtwork ?: onApplyToTrack
    val effectiveApplyToAlbum: (Uri) -> Unit = onSaveAlbumArtwork ?: onApplyToAlbum
    val effectiveRemoveArtwork: () -> Unit = onResetArtwork ?: onRemoveArtwork

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var applyScope by remember { mutableStateOf<ArtworkScope>(ArtworkScope.ALBUM) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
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
                            onClick = { applyScope = ArtworkScope.ALBUM },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = if (applyScope == ArtworkScope.ALBUM) {
                                ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                )
                            } else ButtonDefaults.outlinedButtonColors()
                        ) {
                            Text("Entire Album", fontSize = 12.sp)
                        }
                    }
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
                        if (applyScope == ArtworkScope.ALBUM) {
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
