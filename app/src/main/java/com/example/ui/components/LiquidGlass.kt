package com.example.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.neoBrutal

/**
 * Legacy token holder kept compatible while pointing to the Neo-Brutalist Retro-Pop palette.
 */
object LiquidGlassTokens {
    val MidnightBlack = Color(0xFF101018)
    val DeepMidnight = Color(0xFF1A1A26)
    val LightPearl = Color(0xFFF7F7F7)
    val GlassTintBlue = Color(0xFF00DDE5)
    val GlassTintPurple = Color(0xFFF00078)
    val GlassTintPink = Color(0xFFF00078)
    val SoftWhite = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF777777)
    val TextTertiary = Color(0xFF9E9E9E)

    val BlurSubtle = 8.dp
    val BlurThin = 16.dp
    val BlurRegular = 24.dp
    val BlurThick = 40.dp
    val BlurUltraThick = 64.dp
    val BlurAmbientBackdrop = 96.dp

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
        val c = if (isDark) Color(0xFFF2F2F7) else Color(0xFF080808)
        return Brush.verticalGradient(colors = listOf(c, c))
    }

    fun glassSurfaceBrush(
        primaryAccent: Color = GlassTintBlue,
        opacity: Float = TranslucencyStandard,
        isDark: Boolean = true
    ): Brush {
        val c = if (isDark) Color(0xFF1B1B24) else Color(0xFFFFFFFF)
        return Brush.verticalGradient(colors = listOf(c, c))
    }
}

/**
 * Clean Neo-Brutalist Retro-Pop Canvas Backdrop (#F7F7F7 default or user dark/palette surface).
 */
@Composable
fun AnimatedLiquidAuroraBackground(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isDark: Boolean = false,
    accentColor: Color = LiquidGlassTokens.GlassTintPink,
    animationIntensity: Float = 1.0f,
    content: @Composable BoxScope.() -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(neo.background)
    ) {
        content()
    }
}

/**
 * Unified Neo-Brutalist Card Container (backwards-compatible with LiquidGlassCard callers
 * in Equalizer, Smart Scanner, Duplicates, and Excluded Files screens).
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(5.dp),
    opacity: Float? = null,
    accentTint: Color? = null,
    borderWidth: Dp = 2.dp,
    elevation: Dp = 4.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    val effectiveCardBg = remember(accentTint, neo.card) {
        if (accentTint != null) {
            val a = 0.14f
            Color(
                red = accentTint.red * a + neo.card.red * (1f - a),
                green = accentTint.green * a + neo.card.green * (1f - a),
                blue = accentTint.blue * a + neo.card.blue * (1f - a),
                alpha = 1f
            )
        } else {
            neo.card
        }
    }

    val effectiveBorder = if (borderWidth < 1.5.dp) 2.dp else borderWidth
    val clickModifier = if (onClick != null) {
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
                backgroundColor = effectiveCardBg,
                borderColor = neo.border,
                shadowColor = neo.shadow,
                cornerRadius = 5.dp,
                borderWidth = effectiveBorder,
                shadowOffsetX = 2.5.dp,
                shadowOffsetY = 3.5.dp
            )
            .then(clickModifier),
        content = {
            CompositionLocalProvider(LocalContentColor provides neo.textPrimary) {
                content()
            }
        }
    )
}

/**
 * Retro-Industrial Rectangular Button (backwards-compatible with LiquidGlassPill callers).
 */
@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(4.dp),
    isSelected: Boolean = false,
    accentTint: Color? = null,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val neo = MaterialTheme.neoBrutal
    val interactionSource = remember { MutableInteractionSource() }
    val bg = if (isSelected) (accentTint ?: neo.buttonBg) else neo.card
    val fg = remember(isSelected, bg, neo.textPrimary) {
        if (isSelected) com.example.ui.theme.SoniqThemeEngine.accessibleForegroundOn(bg) else neo.textPrimary
    }

    Box(
        modifier = modifier
            .neoBrutalSurface(
                backgroundColor = bg,
                borderColor = neo.border,
                shadowColor = neo.shadow,
                cornerRadius = 4.dp,
                borderWidth = 2.dp,
                shadowOffsetX = 2.dp,
                shadowOffsetY = 3.dp
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = {
            CompositionLocalProvider(LocalContentColor provides fg) {
                content()
            }
        }
    )
}
