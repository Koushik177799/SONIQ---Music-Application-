package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.isMaterial3
import com.example.ui.theme.liquidGlass
import kotlin.math.cos
import kotlin.math.sin

/**
 * iOS 26 Liquid Glass Design tokens and utility brushes with full Dark & Light mode support
 */
object LiquidGlassTokens {
    // Colors
    val MidnightBlack = Color(0xFF04060A)
    val DeepMidnight = Color(0xFF070B16)
    val LightPearl = Color(0xFFF1F5F9)
    val GlassTintBlue = Color(0xFF00D2FF)
    val GlassTintPurple = Color(0xFF9D4EDD)
    val GlassTintPink = Color(0xFFFF2A85)
    val SoftWhite = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextTertiary = Color(0xFF64748B)

    // Specific Blur Radius tokens
    val BlurSubtle = 8.dp
    val BlurThin = 16.dp
    val BlurRegular = 24.dp
    val BlurThick = 40.dp
    val BlurUltraThick = 64.dp
    val BlurAmbientBackdrop = 96.dp

    // Specific Translucency tokens
    const val TranslucencyGhost = 0.04f
    const val TranslucencyUltraSubtle = 0.08f
    const val TranslucencySubtle = 0.15f
    const val TranslucencyStandard = 0.24f
    const val TranslucencyElevated = 0.38f
    const val TranslucencyProminent = 0.55f
    const val TranslucencyModal = 0.78f
    const val TranslucencyOpaque = 0.90f

    fun glassBorderBrush(
        topAlpha: Float = 0.50f,
        bottomAlpha: Float = 0.08f,
        isDark: Boolean = true
    ): Brush {
        return if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = topAlpha),
                    Color.White.copy(alpha = topAlpha * 0.4f),
                    Color.White.copy(alpha = bottomAlpha)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.90f),
                    Color(0x33000000),
                    Color(0x15000000)
                )
            )
        }
    }

    fun glassSurfaceBrush(
        primaryAccent: Color = GlassTintBlue,
        opacity: Float = TranslucencyStandard,
        isDark: Boolean = true
    ): Brush {
        return if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = opacity * 0.95f),
                    primaryAccent.copy(alpha = opacity * 0.30f),
                    Color(0xFF0B1024).copy(alpha = (opacity + 0.38f).coerceAtMost(0.88f))
                ),
                start = Offset(0f, 0f),
                end = Offset(400f, 800f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = (opacity + 0.45f).coerceAtMost(0.95f)),
                    Color(0xFFF8FAFC).copy(alpha = 0.85f),
                    primaryAccent.copy(alpha = 0.12f)
                ),
                start = Offset(0f, 0f),
                end = Offset(400f, 800f)
            )
        }
    }
}

/**
 * Animated Ambient Aurora Background with moving Electric Blue, Purple, and Pink orbs
 * shining organically through transparent Liquid Glass surfaces.
 */
@Composable
fun AnimatedLiquidAuroraBackground(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isDark: Boolean = true,
    accentColor: Color = LiquidGlassTokens.GlassTintBlue,
    animationIntensity: Float = 1.0f,
    content: @Composable BoxScope.() -> Unit
) {
    val isM3 = MaterialTheme.isMaterial3
    val colorScheme = MaterialTheme.colorScheme

    if (isM3) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colorScheme.background)
        ) {
            if (enabled) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                colorScheme.primaryContainer.copy(alpha = if (isDark) 0.24f else 0.30f),
                                colorScheme.background,
                                colorScheme.surfaceContainerLow.copy(alpha = 0.55f)
                            )
                        )
                    )
                }
            }
            content()
        }
        return
    }

    val duration = (14000 / animationIntensity.coerceIn(0.4f, 2.0f)).toInt()
    val transition = rememberInfiniteTransition(label = "aurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.2831853f, // 2 * PI
        animationSpec = infiniteRepeatable(
            animation = tween(duration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val baseBgColor = if (isDark) LiquidGlassTokens.MidnightBlack else LiquidGlassTokens.LightPearl

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBgColor)
    ) {
        if (enabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                if (isDark) {
                    // Deep black-midnight gradient base
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color(0xFF020307),
                                Color(0xFF070B18),
                                Color(0xFF04060E)
                            )
                        )
                    )

                    // Top-left moving Electric Blue / Cyan orb
                    val orb1X = w * (0.32f + 0.22f * sin(phase))
                    val orb1Y = h * (0.22f + 0.14f * cos(phase))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.34f),
                                accentColor.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            center = Offset(orb1X, orb1Y),
                            radius = w * 0.88f
                        ),
                        center = Offset(orb1X, orb1Y),
                        radius = w * 0.88f
                    )

                    // Center-right moving Deep Purple orb
                    val orb2X = w * (0.75f - 0.22f * cos(phase * 0.85f))
                    val orb2Y = h * (0.52f + 0.18f * sin(phase * 0.85f))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LiquidGlassTokens.GlassTintPurple.copy(alpha = 0.36f),
                                LiquidGlassTokens.GlassTintPurple.copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(orb2X, orb2Y),
                            radius = w * 0.95f
                        ),
                        center = Offset(orb2X, orb2Y),
                        radius = w * 0.95f
                    )

                    // Bottom subtle Pink/Magenta highlight orb
                    val orb3X = w * (0.42f + 0.28f * cos(phase * 1.15f))
                    val orb3Y = h * (0.82f - 0.14f * sin(phase * 1.15f))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LiquidGlassTokens.GlassTintPink.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(orb3X, orb3Y),
                            radius = w * 0.78f
                        ),
                        center = Offset(orb3X, orb3Y),
                        radius = w * 0.78f
                    )
                } else {
                    // Light mode frosted pearl base
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color(0xFFF8FAFC),
                                Color(0xFFE2E8F0),
                                Color(0xFFCBD5E1)
                            )
                        )
                    )

                    // Soft pastel luminous orbs
                    val orb1X = w * (0.35f + 0.20f * sin(phase))
                    val orb1Y = h * (0.25f + 0.12f * cos(phase))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.20f),
                                accentColor.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = Offset(orb1X, orb1Y),
                            radius = w * 0.80f
                        ),
                        center = Offset(orb1X, orb1Y),
                        radius = w * 0.80f
                    )

                    val orb2X = w * (0.70f - 0.20f * cos(phase * 0.85f))
                    val orb2Y = h * (0.50f + 0.15f * sin(phase * 0.85f))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LiquidGlassTokens.GlassTintPurple.copy(alpha = 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(orb2X, orb2Y),
                            radius = w * 0.85f
                        ),
                        center = Offset(orb2X, orb2Y),
                        radius = w * 0.85f
                    )
                }
            }
        }

        content()
    }
}

/**
 * Reusable Liquid Glass Container with realistic light refraction and specular top highlight
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    opacity: Float? = null,
    accentTint: Color? = null,
    borderWidth: Dp = 1.dp,
    elevation: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val theme = MaterialTheme.liquidGlass
    val isDark = theme.isDark
    val isM3 = MaterialTheme.isMaterial3
    val colorScheme = MaterialTheme.colorScheme
    val effectiveOpacity = opacity ?: theme.userTransparencyLevel
    val effectiveAccent = accentTint ?: colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }

    if (isM3) {
        val m3Container = if (accentTint != null) {
            colorScheme.primaryContainer
        } else {
            colorScheme.surfaceContainerHigh
        }
        val m3Content = if (accentTint != null) {
            colorScheme.onPrimaryContainer
        } else {
            colorScheme.onSurface
        }
        Box(
            modifier = modifier
                .clip(shape)
                .background(m3Container)
                .border(
                    width = 1.dp,
                    color = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.70f),
                    shape = shape
                )
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = colorScheme.primary.copy(alpha = 0.22f)),
                            onClick = onClick
                        )
                    } else Modifier
                ),
            content = {
                CompositionLocalProvider(LocalContentColor provides m3Content) {
                    content()
                }
            }
        )
        return
    }

    val ambientShadow = if (isDark) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.08f)
    val spotShadow = if (isDark) effectiveAccent.copy(alpha = 0.28f) else effectiveAccent.copy(alpha = 0.15f)

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = ambientShadow,
                spotColor = spotShadow
            )
            .clip(shape)
            .background(
                brush = LiquidGlassTokens.glassSurfaceBrush(
                    primaryAccent = effectiveAccent,
                    opacity = effectiveOpacity,
                    isDark = isDark
                )
            )
            .border(
                width = borderWidth,
                brush = LiquidGlassTokens.glassBorderBrush(
                    topAlpha = (theme.translucency.specularRimTop + 0.08f).coerceAtMost(0.75f),
                    bottomAlpha = theme.translucency.specularRimBottom,
                    isDark = isDark
                ),
                shape = shape
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = if (isDark) Color.White.copy(alpha = 0.3f) else Color.Black.copy(alpha = 0.15f)),
                        onClick = onClick
                    )
                } else Modifier
            ),
        content = {
            CompositionLocalProvider(
                LocalContentColor provides (if (isDark) Color(0xFFFFFFFF) else Color(0xFF000000))
            ) {
                content()
            }
        }
    )
}

/**
 * Translucent Floating Liquid Glass Pill or Button
 */
@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    isSelected: Boolean = false,
    accentTint: Color? = null,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val theme = MaterialTheme.liquidGlass
    val isDark = theme.isDark
    val isM3 = MaterialTheme.isMaterial3
    val colorScheme = MaterialTheme.colorScheme
    val effectiveAccent = accentTint ?: colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }

    if (isM3) {
        val container = if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh
        val borderColor = if (isSelected) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outlineVariant
        Box(
            modifier = modifier
                .clip(shape)
                .background(container)
                .border(1.dp, borderColor, shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = colorScheme.primary.copy(alpha = 0.2f)),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center,
            content = {
                CompositionLocalProvider(
                    LocalContentColor provides (if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface)
                ) {
                    content()
                }
            }
        )
        return
    }

    val bgBrush = if (isSelected) {
        Brush.linearGradient(
            listOf(
                effectiveAccent.copy(alpha = 0.85f),
                LiquidGlassTokens.GlassTintPurple.copy(alpha = 0.70f)
            )
        )
    } else {
        if (isDark) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.22f),
                    Color(0xFF0F1528).copy(alpha = 0.65f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.85f),
                    Color(0xFFE2E8F0).copy(alpha = 0.70f)
                )
            )
        }
    }

    val borderBrush = if (isSelected) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.85f),
                effectiveAccent.copy(alpha = 0.40f)
            )
        )
    } else {
        LiquidGlassTokens.glassBorderBrush(0.38f, 0.08f, isDark = isDark)
    }

    val spotColor = if (isSelected) {
        effectiveAccent.copy(alpha = 0.65f)
    } else Color.Transparent

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isSelected) 14.dp else 6.dp,
                shape = shape,
                spotColor = spotColor
            )
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = if (isDark) Color.White.copy(alpha = 0.3f) else Color.Black.copy(alpha = 0.15f)),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}
