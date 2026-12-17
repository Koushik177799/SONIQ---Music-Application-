package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.VisualizerType
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun VisualizerView(
    amplitudes: List<Float>,
    visualizerType: VisualizerType,
    modifier: Modifier = Modifier,
    height: Dp = 64.dp,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary,
    barSizeDp: Float = 4f,
    sensitivity: Float = 1.0f,
    backgroundAlpha: Float = 0.0f
) {
    val wavePath = remember { Path() }
    val orbGlowPath = remember { Path() }
    val sens = sensitivity.coerceIn(0.4f, 2.0f)
    val baseMod = modifier
        .fillMaxWidth()
        .height(height)
        .let { m ->
            if (backgroundAlpha > 0.01f) {
                m.background(primaryColor.copy(alpha = backgroundAlpha.coerceIn(0f, 0.7f)))
            } else m
        }

    when (visualizerType) {
        VisualizerType.SPECTRUM_BARS -> {
            Canvas(modifier = baseMod) {
                val numBars = amplitudes.size.coerceAtLeast(1)
                val totalWidth = size.width
                val barSpacing = barSizeDp.coerceIn(1.5f, 10f).dp.toPx()
                val barWidth = ((totalWidth - (numBars - 1) * barSpacing) / numBars).coerceAtLeast(2f)

                val gradient = Brush.verticalGradient(
                    colors = listOf(primaryColor, secondaryColor, primaryColor.copy(alpha = 0.3f)),
                    startY = 0f,
                    endY = size.height
                )

                for (i in 0 until numBars) {
                    val amp = (amplitudes.getOrElse(i) { 0.1f } * sens).coerceIn(0.05f, 1.0f)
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

        VisualizerType.RETRO_EQUALIZER -> {
            Canvas(modifier = baseMod) {
                val numCols = amplitudes.size.coerceAtLeast(1)
                val gap = barSizeDp.coerceIn(2f, 8f).dp.toPx()
                val colWidth = ((size.width - (numCols - 1) * gap) / numCols).coerceAtLeast(4f)
                val segCount = 7
                val segGap = 2.dp.toPx()
                val segHeight = ((size.height - (segCount - 1) * segGap) / segCount).coerceAtLeast(2f)

                for (i in 0 until numCols) {
                    val amp = (amplitudes.getOrElse(i) { 0.1f } * sens).coerceIn(0.05f, 1.0f)
                    val litSegments = (amp * segCount).toInt().coerceIn(1, segCount)
                    val left = i * (colWidth + gap)
                    for (s in 0 until litSegments) {
                        val segIdxFromTop = segCount - 1 - s
                        val top = segIdxFromTop * (segHeight + segGap)
                        val blockColor = when {
                            s >= segCount - 2 -> secondaryColor
                            s >= segCount / 2 -> primaryColor.copy(alpha = 0.85f)
                            else -> primaryColor
                        }
                        drawRect(
                            color = blockColor,
                            topLeft = Offset(left, top),
                            size = Size(colWidth, segHeight)
                        )
                    }
                }
            }
        }

        VisualizerType.MINIMAL_VISUALIZER -> {
            Canvas(modifier = baseMod) {
                val numBars = amplitudes.size.coerceAtLeast(1)
                val spacing = (size.width / numBars.toFloat()).coerceAtLeast(3f)
                val strokeW = (barSizeDp * 0.6f).coerceIn(1.5f, 5f).dp.toPx()
                val midY = size.height / 2f

                for (i in 0 until numBars) {
                    val amp = (amplitudes.getOrElse(i) { 0.1f } * sens).coerceIn(0.06f, 1.0f)
                    val halfH = (size.height * 0.44f * amp).coerceAtLeast(2.dp.toPx())
                    val x = i * spacing + spacing / 2f
                    drawLine(
                        color = if (i % 2 == 0) primaryColor else secondaryColor.copy(alpha = 0.85f),
                        start = Offset(x, midY - halfH),
                        end = Offset(x, midY + halfH),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        VisualizerType.NEON_VISUALIZER -> {
            Canvas(modifier = baseMod) {
                val count = amplitudes.size.coerceAtLeast(2)
                val stepX = size.width / (count - 1)
                val midY = size.height / 2f
                wavePath.reset()
                orbGlowPath.reset()

                for (i in 0 until count) {
                    val amp = (amplitudes[i] * sens).coerceIn(0.05f, 1.0f)
                    val x = i * stepX
                    val yTop = midY - amp * midY * 0.85f
                    val yBot = midY + amp * midY * 0.85f
                    if (i == 0) {
                        wavePath.moveTo(x, yTop)
                        orbGlowPath.moveTo(x, yBot)
                    } else {
                        val prevX = (i - 1) * stepX
                        val prevAmp = (amplitudes[i - 1] * sens).coerceIn(0.05f, 1.0f)
                        val prevTop = midY - prevAmp * midY * 0.85f
                        val prevBot = midY + prevAmp * midY * 0.85f
                        val cx = (prevX + x) / 2f
                        wavePath.quadraticTo(cx, prevTop, x, yTop)
                        orbGlowPath.quadraticTo(cx, prevBot, x, yBot)
                    }
                }

                // Soft outer neon halo + bright core
                drawPath(
                    path = wavePath,
                    color = primaryColor.copy(alpha = 0.30f),
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = wavePath,
                    brush = Brush.horizontalGradient(listOf(primaryColor, secondaryColor)),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = orbGlowPath,
                    color = secondaryColor.copy(alpha = 0.25f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = orbGlowPath,
                    brush = Brush.horizontalGradient(listOf(secondaryColor, primaryColor)),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        VisualizerType.SOUND_WAVE -> {
            Canvas(modifier = baseMod) {
                val count = amplitudes.size.coerceAtLeast(2)
                val stepX = size.width / (count - 1)
                val midY = size.height / 2f
                wavePath.reset()

                for (i in 0 until count) {
                    val amp = (amplitudes[i] * sens).coerceIn(0.05f, 1.0f)
                    val x = i * stepX
                    val y = midY + (if (i % 2 == 0) -1 else 1) * (amp * midY * 0.85f)
                    if (i == 0) {
                        wavePath.moveTo(x, y)
                    } else {
                        val prevX = (i - 1) * stepX
                        val prevAmp = (amplitudes[i - 1] * sens).coerceIn(0.05f, 1.0f)
                        val prevY = midY + (if ((i - 1) % 2 == 0) -1 else 1) * (prevAmp * midY * 0.85f)
                        val cx = (prevX + x) / 2f
                        wavePath.quadraticTo(cx, prevY, x, y)
                    }
                }

                drawPath(
                    path = wavePath,
                    brush = Brush.horizontalGradient(listOf(primaryColor, secondaryColor)),
                    style = Stroke(width = barSizeDp.coerceIn(2f, 6f).dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        VisualizerType.CIRCULAR_PULSE -> {
            Canvas(modifier = baseMod) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val avgAmp = (amplitudes.average().toFloat() * sens).coerceIn(0.1f, 1.0f)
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

        VisualizerType.CIRCULAR_WAVEFORM -> {
            Canvas(modifier = baseMod) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseR = min(size.width, size.height) * 0.28f
                val maxExcursion = min(size.width, size.height) * 0.20f
                val count = amplitudes.size.coerceAtLeast(8)
                val angleStep = (2.0 * Math.PI) / count
                val strokeW = barSizeDp.coerceIn(2f, 6f).dp.toPx()

                for (i in 0 until count) {
                    val amp = (amplitudes[i] * sens).coerceIn(0.06f, 1.0f)
                    val angle = i * angleStep - Math.PI / 2.0
                    val cosA = cos(angle).toFloat()
                    val sinA = sin(angle).toFloat()
                    val start = Offset(center.x + cosA * baseR, center.y + sinA * baseR)
                    val endR = baseR + maxExcursion * amp
                    val end = Offset(center.x + cosA * endR, center.y + sinA * endR)
                    drawLine(
                        color = if (i % 2 == 0) primaryColor else secondaryColor,
                        start = start,
                        end = end,
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        VisualizerType.ARTWORK_REACTIVE -> {
            Canvas(modifier = baseMod) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val bassEnergy = (amplitudes.take(4).average().toFloat() * sens).coerceIn(0.1f, 1.0f)
                val midEnergy = (amplitudes.drop(4).take(6).average().toFloat() * sens).coerceIn(0.1f, 1.0f)
                val highEnergy = (amplitudes.takeLast(6).average().toFloat() * sens).coerceIn(0.1f, 1.0f)
                val maxR = min(size.width, size.height) * 0.46f

                drawCircle(
                    color = primaryColor.copy(alpha = 0.18f + bassEnergy * 0.22f),
                    radius = maxR * (0.68f + bassEnergy * 0.32f),
                    center = center
                )
                drawCircle(
                    color = secondaryColor.copy(alpha = 0.55f),
                    radius = maxR * (0.48f + midEnergy * 0.32f),
                    center = center,
                    style = Stroke(width = 3.dp.toPx())
                )
                drawCircle(
                    color = primaryColor,
                    radius = maxR * (0.28f + highEnergy * 0.25f),
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        VisualizerType.GLOWING_ORB -> {
            Canvas(modifier = baseMod) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val avgAmp = (amplitudes.average().toFloat() * sens).coerceIn(0.1f, 1.0f)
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
