package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.VisualizerType

@Composable
fun VisualizerView(
    amplitudes: List<Float>,
    visualizerType: VisualizerType,
    modifier: Modifier = Modifier,
    height: Dp = 64.dp,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary
) {
    when (visualizerType) {
        VisualizerType.SPECTRUM_BARS -> {
            Canvas(modifier = modifier.fillMaxWidth().height(height)) {
                val numBars = amplitudes.size.coerceAtLeast(1)
                val totalWidth = size.width
                val barSpacing = 4.dp.toPx()
                val barWidth = ((totalWidth - (numBars - 1) * barSpacing) / numBars).coerceAtLeast(2f)

                val gradient = Brush.verticalGradient(
                    colors = listOf(primaryColor, secondaryColor, primaryColor.copy(alpha = 0.3f)),
                    startY = 0f,
                    endY = size.height
                )

                for (i in 0 until numBars) {
                    val amp = amplitudes.getOrElse(i) { 0.1f }.coerceIn(0.05f, 1.0f)
                    val barHeight = (size.height * amp).coerceAtLeast(4.dp.toPx())
                    val left = i * (barWidth + barSpacing)
                    val top = (size.height - barHeight) / 2f

                    drawRoundRect(
                        brush = gradient,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }
        }

        VisualizerType.SOUND_WAVE -> {
            Canvas(modifier = modifier.fillMaxWidth().height(height)) {
                val count = amplitudes.size.coerceAtLeast(2)
                val stepX = size.width / (count - 1)
                val midY = size.height / 2f
                val path = Path()

                amplitudes.forEachIndexed { i, amp ->
                    val x = i * stepX
                    val y = midY + (if (i % 2 == 0) -1 else 1) * (amp * midY * 0.85f)
                    if (i == 0) {
                        path.moveTo(x, y)
                    } else {
                        val prevX = (i - 1) * stepX
                        val prevY = midY + (if ((i - 1) % 2 == 0) -1 else 1) * (amplitudes[i - 1] * midY * 0.85f)
                        val cx = (prevX + x) / 2f
                        path.quadraticTo(cx, prevY, x, y)
                    }
                }

                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(primaryColor, secondaryColor)),
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }

        VisualizerType.CIRCULAR_PULSE -> {
            Canvas(modifier = modifier.fillMaxWidth().height(height)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val avgAmp = amplitudes.average().toFloat().coerceIn(0.1f, 1.0f)
                val maxRadius = (minOf(size.width, size.height) / 2f) * 0.9f

                for (ring in 1..3) {
                    val radius = maxRadius * (ring / 3f) * (0.6f + avgAmp * 0.4f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(primaryColor.copy(alpha = 0.8f / ring), Color.Transparent),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = secondaryColor.copy(alpha = 0.6f / ring),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        VisualizerType.GLOWING_ORB -> {
            Canvas(modifier = modifier.fillMaxWidth().height(height)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val avgAmp = amplitudes.average().toFloat().coerceIn(0.1f, 1.0f)
                val baseRadius = (minOf(size.width, size.height) / 2.5f) * (0.7f + avgAmp * 0.35f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.9f),
                            secondaryColor.copy(alpha = 0.4f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = baseRadius * 1.5f
                    ),
                    radius = baseRadius * 1.5f,
                    center = center
                )
            }
        }
    }
}
