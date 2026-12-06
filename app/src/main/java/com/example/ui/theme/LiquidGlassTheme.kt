package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.Track
import com.example.data.model.UiInterfaceStyle

/**
 * Specific Blur Radius settings for Apple iOS 26 Liquid Glass
 */
@Immutable
data class LiquidGlassBlur(
    val none: Dp = 0.dp,
    val subtle: Dp = 8.dp,           // Micro badges, active chip halos, small tooltips
    val thin: Dp = 16.dp,            // List item rows, track cards, compact tiles
    val regular: Dp = 24.dp,         // Primary cards, hero sections, mini-player capsule
    val thick: Dp = 40.dp,           // Floating navigation pill, modal dialogs, EQ panel
    val ultraThick: Dp = 64.dp,      // Full player backdrop, sheet surfaces
    val ambientBackdrop: Dp = 96.dp  // Album artwork diffusion & atmospheric light mesh
)

/**
 * Specific Translucency Levels for Apple iOS 26 Liquid Glass
 */
@Immutable
data class LiquidGlassTranslucency(
    val ghost: Float = 0.04f,         // Passive ambient tint
    val ultraSubtle: Float = 0.08f,   // Inactive card backgrounds, soft borders
    val subtle: Float = 0.15f,        // Secondary glass surfaces, row backgrounds
    val standard: Float = 0.24f,      // Primary glass cards, search bar, hero banners
    val elevated: Float = 0.38f,      // Floating cards, active panels, preset cards
    val prominent: Float = 0.55f,     // Selected pills, active tab backgrounds, playback controls
    val modal: Float = 0.78f,         // Full-screen sheets, dialog containers
    val opaqueGlass: Float = 0.90f,   // Heavy frosted surfaces with high text contrast
    val specularRimTop: Float = 0.55f,// Top specular reflection highlight
    val specularRimMid: Float = 0.20f,// Mid-body light falloff
    val specularRimBottom: Float = 0.08f // Soft lower bevel reflection
)

/**
 * Specific Specular & Refraction Highlight Parameters
 */
@Immutable
data class LiquidGlassSpecular(
    val rimWidth: Dp = 1.dp,
    val prominentRimWidth: Dp = 1.5.dp,
    val topGlintOpacity: Float = 0.65f,
    val cornerBevelRadius: Dp = 24.dp,
    val shadowElevation: Dp = 16.dp
)

/**
 * Gradient Backgrounds for Apple iOS 26 Liquid Glass
 */
@Immutable
data class LiquidGlassGradients(
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val backgroundBase: Color,
    val isDark: Boolean = true
) {
    /**
     * Atmospheric multi-layer Aurora Gradient Mesh
     */
    fun auroraMeshBrush(phase: Float = 0f): Brush {
        val mid = if (isDark) Color(0xFF0A0A10) else Color(0xFFF3F4F8)
        val end = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
        return Brush.verticalGradient(
            colors = listOf(
                backgroundBase,
                mid,
                end
            )
        )
    }

    /**
     * Liquid Glass frosted surface brush with diagonal incident light
     */
    fun glassSurfaceBrush(
        opacity: Float = 0.24f,
        customAccent: Color = primaryAccent
    ): Brush {
        val baseStop = if (isDark) {
            Color(0xFF141418).copy(alpha = (opacity + 0.55f).coerceAtMost(0.94f))
        } else {
            Color(0xFFFFFFFF).copy(alpha = (opacity + 0.65f).coerceAtMost(0.96f))
        }
        val highlight = if (isDark) Color.White.copy(alpha = opacity * 0.35f) else Color.White.copy(alpha = 0.95f)
        return Brush.linearGradient(
            colors = listOf(
                highlight,
                customAccent.copy(alpha = opacity * 0.25f),
                baseStop
            ),
            start = Offset(0f, 0f),
            end = Offset(400f, 800f)
        )
    }

    /**
     * Chamfered specular top-down rim border reflection
     */
    fun specularRimBrush(
        topAlpha: Float = 0.55f,
        midAlpha: Float = 0.20f,
        bottomAlpha: Float = 0.08f
    ): Brush {
        val rim = if (isDark) Color.White else Color(0xFF111111)
        return Brush.verticalGradient(
            colors = listOf(
                rim.copy(alpha = topAlpha),
                rim.copy(alpha = midAlpha),
                rim.copy(alpha = bottomAlpha)
            )
        )
    }

    /**
     * Iridescent chromatic aberration edge reflection
     */
    fun iridescentBorderBrush(
        topAlpha: Float = 0.70f,
        accent: Color = primaryAccent
    ): Brush {
        val rim = if (isDark) Color.White else Color(0xFF111111)
        return Brush.linearGradient(
            colors = listOf(
                rim.copy(alpha = topAlpha),
                accent.copy(alpha = topAlpha * 0.6f),
                secondaryAccent.copy(alpha = topAlpha * 0.4f),
                rim.copy(alpha = 0.12f)
            ),
            start = Offset(0f, 0f),
            end = Offset(300f, 300f)
        )
    }

    /**
     * Floating glass pill button brush (active state)
     */
    fun activePillBrush(): Brush {
        return Brush.horizontalGradient(
            colors = listOf(
                primaryAccent.copy(alpha = 0.85f),
                secondaryAccent.copy(alpha = 0.70f)
            )
        )
    }

    /**
     * Inactive glass pill button brush
     */
    fun inactivePillBrush(): Brush {
        return if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF1C1C24),
                    Color(0xFF141418)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFF3F3F7)
                )
            )
        }
    }

    /**
     * Glowing music progress slider active track brush
     */
    fun glowingTrackBrush(): Brush {
        return Brush.horizontalGradient(
            colors = listOf(
                primaryAccent,
                secondaryAccent,
                Color(0xFFFF2A85)
            )
        )
    }

    /**
     * Dynamic gradient derived from album cover and genre mood
     */
    fun albumGradientBrush(track: Track?): Brush {
        val tone = when (track?.genre) {
            "Synthwave" -> Color(0xFF00D2FF)
            "Chillhop / Lo-Fi" -> Color(0xFF9D4EDD)
            "Electronic" -> Color(0xFF00F5A0)
            "Orchestral Ambient" -> Color(0xFFFFB300)
            "Acoustic / Indie" -> Color(0xFFFF2A85)
            "Future Funk" -> Color(0xFFFF007A)
            else -> primaryAccent
        }
        return Brush.radialGradient(
            colors = listOf(
                tone.copy(alpha = 0.45f),
                tone.copy(alpha = 0.15f),
                Color.Transparent
            ),
            radius = 600f
        )
    }
}

/**
 * Complete Apple iOS 26 Liquid Glass Theme container
 */
@Immutable
data class LiquidGlassTheme(
    val blur: LiquidGlassBlur = LiquidGlassBlur(),
    val translucency: LiquidGlassTranslucency = LiquidGlassTranslucency(),
    val specular: LiquidGlassSpecular = LiquidGlassSpecular(),
    val gradients: LiquidGlassGradients,
    val accent: AccentColorTheme = AccentColorTheme.ELECTRIC_BLUE,
    val backgroundMode: BackgroundThemeMode = BackgroundThemeMode.AMOLED_BLACK,
    val isDark: Boolean = true,
    val userTransparencyLevel: Float = 0.25f,
    val userBlurRadius: Dp = 24.dp,
    val uiInterfaceStyle: UiInterfaceStyle = UiInterfaceStyle.IOS_26
)

val LocalLiquidGlassTheme = staticCompositionLocalOf<LiquidGlassTheme> {
    val accent = AccentColorTheme.ELECTRIC_BLUE
    LiquidGlassTheme(
        gradients = LiquidGlassGradients(
            primaryAccent = accent.primary,
            secondaryAccent = accent.secondary,
            backgroundBase = AmoledBackground
        )
    )
}

/**
 * Convenient MaterialTheme extensions for accessing Liquid Glass design tokens
 */
val MaterialTheme.liquidGlass: LiquidGlassTheme
    @Composable
    get() = LocalLiquidGlassTheme.current

val MaterialTheme.liquidGradients: LiquidGlassGradients
    @Composable
    get() = LocalLiquidGlassTheme.current.gradients

val MaterialTheme.liquidBlur: LiquidGlassBlur
    @Composable
    get() = LocalLiquidGlassTheme.current.blur

val MaterialTheme.liquidTranslucency: LiquidGlassTranslucency
    @Composable
    get() = LocalLiquidGlassTheme.current.translucency

val MaterialTheme.uiInterfaceStyle: UiInterfaceStyle
    @Composable
    get() = LocalLiquidGlassTheme.current.uiInterfaceStyle

val MaterialTheme.isMaterial3: Boolean
    @Composable
    get() = LocalLiquidGlassTheme.current.uiInterfaceStyle == UiInterfaceStyle.MATERIAL_3

val MaterialTheme.isIos26: Boolean
    @Composable
    get() = LocalLiquidGlassTheme.current.uiInterfaceStyle == UiInterfaceStyle.IOS_26
