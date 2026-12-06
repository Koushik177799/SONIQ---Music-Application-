package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.data.model.UiInterfaceStyle
import kotlin.math.max
import kotlin.math.min

data class CustomThemeConfig(
    val uiInterfaceStyle: UiInterfaceStyle = UiInterfaceStyle.IOS_26,
    val themePalette: ThemePaletteOption = ThemePaletteOption.CLASSIC_80S_VOX,
    val accent: AccentColorTheme = AccentColorTheme.PINK,
    val backgroundMode: BackgroundThemeMode = BackgroundThemeMode.LIGHT,
    val customAccentHex: String = "#F00078",
    val customBgHex: String = "#F7F7F7",
    val glassTransparency: Float = 0.25f,
    val blurIntensity: Float = 24f
)

@Immutable
data class NeoBrutalColors(
    val background: Color = NeoBrutalBg,
    val card: Color = NeoBrutalCard,
    val textPrimary: Color = NeoBrutalTextPrimary,
    val textSecondary: Color = NeoBrutalTextSecondary,
    val border: Color = NeoBrutalBorder,
    val shadow: Color = NeoBrutalBorder,
    val pink: Color = NeoBrutalPink,
    val yellow: Color = NeoBrutalYellow,
    val cyan: Color = NeoBrutalCyan,
    val seekTrack: Color = NeoBrutalSeekTrack,
    val sectionHeaderAccent: Color = Color(0xFF9C7B00),
    val onPink: Color = Color.White,
    val onYellow: Color = Color(0xFF111111),
    val onCyan: Color = Color(0xFF111111),
    val isDark: Boolean = false
)

val LocalThemeConfig = staticCompositionLocalOf { CustomThemeConfig() }
val LocalNeoBrutalColors = staticCompositionLocalOf { NeoBrutalColors() }

val MaterialTheme.neoBrutal: NeoBrutalColors
    @Composable
    get() = LocalNeoBrutalColors.current

/**
 * Pure JVM-testable theme resolution engine guaranteeing accessible Light & Dark mode
 * color inversion without ever inverting album artwork or visualizers.
 */
object SoniqThemeEngine {

    fun resolveNeoBrutalColors(themeConfig: CustomThemeConfig): NeoBrutalColors {
        val palette = themeConfig.themePalette
        val isDark = when (themeConfig.backgroundMode) {
            BackgroundThemeMode.AMOLED_BLACK,
            BackgroundThemeMode.DARK,
            BackgroundThemeMode.MIDNIGHT_BLUE,
            BackgroundThemeMode.PURPLE -> true
            BackgroundThemeMode.LIGHT,
            BackgroundThemeMode.PURE_WHITE -> false
            BackgroundThemeMode.CUSTOM_THEME -> {
                val parsed = parseHexColorOrNull(themeConfig.customBgHex) ?: palette.background
                parsed.luminance() < 0.45f
            }
        }

        val effectiveBg = when (themeConfig.backgroundMode) {
            BackgroundThemeMode.CUSTOM_THEME -> parseHexColorOrNull(themeConfig.customBgHex) ?: palette.background
            BackgroundThemeMode.AMOLED_BLACK -> Color(0xFF000000)
            BackgroundThemeMode.DARK -> if (palette.isDarkPalette && palette.background.luminance() < 0.08f) {
                palette.background
            } else {
                Color(0xFF08080C)
            }
            BackgroundThemeMode.MIDNIGHT_BLUE -> Color(0xFF070B18)
            BackgroundThemeMode.PURPLE -> Color(0xFF100720)
            BackgroundThemeMode.PURE_WHITE -> Color(0xFFFFFFFF)
            BackgroundThemeMode.LIGHT -> if (!palette.isDarkPalette) palette.background else Color(0xFFF7F7F7)
        }

        val effectiveCard = if (isDark) {
            if (palette.isDarkPalette && palette.card.luminance() in 0.01f..0.12f &&
                themeConfig.backgroundMode != BackgroundThemeMode.AMOLED_BLACK
            ) {
                palette.card
            } else {
                Color(0xFF141418)
            }
        } else {
            if (!palette.isDarkPalette) palette.card else Color(0xFFFFFFFF)
        }

        val effectiveTextPrimary = if (isDark) {
            Color(0xFFFFFFFF)
        } else {
            if (!palette.isDarkPalette && palette.textPrimary.luminance() < 0.15f) {
                palette.textPrimary
            } else {
                Color(0xFF111111)
            }
        }

        val effectiveTextSecondary = if (isDark) {
            Color(0xFFBDBDBD)
        } else {
            Color(0xFF555555)
        }

        val effectiveBorder = if (isDark) {
            if (palette.border.luminance() >= 0.45f) palette.border else Color(0xFFF2F2F7)
        } else {
            if (palette.border.luminance() <= 0.35f) palette.border else Color(0xFF080808)
        }

        val effectiveShadow = if (isDark) {
            Color(0xFF000000)
        } else {
            if (palette.shadow.luminance() <= 0.35f) palette.shadow else Color(0xFF080808)
        }

        val rawPink = when (themeConfig.accent) {
            AccentColorTheme.CUSTOM -> parseHexColorOrNull(themeConfig.customAccentHex) ?: palette.pink
            AccentColorTheme.PINK -> palette.pink
            else -> themeConfig.accent.primary
        }

        val effectivePink = adaptAccentForSurface(rawPink, isDark)
        val effectiveYellow = adaptAccentForSurface(palette.yellow, isDark)
        val effectiveCyan = adaptAccentForSurface(palette.cyan, isDark)

        val onPinkColor = accessibleForegroundOn(effectivePink)
        val onYellowColor = accessibleForegroundOn(effectiveYellow)
        val onCyanColor = accessibleForegroundOn(effectiveCyan)

        return NeoBrutalColors(
            background = effectiveBg,
            card = effectiveCard,
            textPrimary = effectiveTextPrimary,
            textSecondary = effectiveTextSecondary,
            border = effectiveBorder,
            shadow = effectiveShadow,
            pink = effectivePink,
            yellow = effectiveYellow,
            cyan = effectiveCyan,
            seekTrack = if (isDark) Color(0xFF393646) else Color(0xFF4A4656),
            sectionHeaderAccent = if (isDark) effectiveYellow else Color(0xFF9C7B00),
            onPink = onPinkColor,
            onYellow = onYellowColor,
            onCyan = onCyanColor,
            isDark = isDark
        )
    }

    /**
     * Automatically adapts dark-ink or white-frost accents when inverted between Light & Dark
     * themes so icons, active pills, and switches always keep crisp contrast.
     */
    fun adaptAccentForSurface(color: Color, isDark: Boolean): Color {
        val lum = color.luminance()
        val maxChannel = max(color.red, max(color.green, color.blue))
        val minChannel = min(color.red, min(color.green, color.blue))
        val saturation = if (maxChannel == 0f) 0f else (maxChannel - minChannel) / maxChannel

        return when {
            isDark && lum < 0.14f -> {
                if (saturation < 0.18f) {
                    // Invert near-achromatic dark ink (e.g. Monochrome Ink #111111 -> #EEEEEE)
                    Color(
                        red = (1f - color.red).coerceIn(0.82f, 0.96f),
                        green = (1f - color.green).coerceIn(0.82f, 0.96f),
                        blue = (1f - color.blue).coerceIn(0.82f, 0.96f),
                        alpha = color.alpha
                    )
                } else {
                    // Lift dark chromatic accent into vivid pastel-neon range on black cards
                    Color(
                        red = (color.red + 0.35f).coerceAtMost(1f),
                        green = (color.green + 0.35f).coerceAtMost(1f),
                        blue = (color.blue + 0.35f).coerceAtMost(1f),
                        alpha = color.alpha
                    )
                }
            }
            !isDark && lum > 0.85f -> {
                // Bright white frost accents on white cards invert cleanly to crisp dark charcoal
                if (saturation < 0.18f) {
                    Color(0xFF141418)
                } else {
                    Color(
                        red = (color.red * 0.55f).coerceAtLeast(0.08f),
                        green = (color.green * 0.55f).coerceAtLeast(0.08f),
                        blue = (color.blue * 0.55f).coerceAtLeast(0.08f),
                        alpha = color.alpha
                    )
                }
            }
            else -> color
        }
    }

    fun accessibleForegroundOn(background: Color): Color {
        return if (background.luminance() > 0.42f) Color(0xFF111111) else Color.White
    }

    /**
     * Pure hex parser independent of android.graphics.Color so JVM unit tests run natively.
     */
    fun parseHexColorOrNull(hex: String?): Color? {
        val cleaned = hex?.trim()?.removePrefix("#") ?: return null
        val value = cleaned.toLongOrNull(16) ?: return null
        return when (cleaned.length) {
            6 -> Color(
                red = ((value shr 16) and 0xFF).toInt(),
                green = ((value shr 8) and 0xFF).toInt(),
                blue = (value and 0xFF).toInt(),
                alpha = 255
            )
            8 -> Color(
                alpha = ((value shr 24) and 0xFF).toInt(),
                red = ((value shr 16) and 0xFF).toInt(),
                green = ((value shr 8) and 0xFF).toInt(),
                blue = (value and 0xFF).toInt()
            )
            else -> null
        }
    }
}

@Composable
fun SoniqTheme(
    themeConfig: CustomThemeConfig = CustomThemeConfig(),
    content: @Composable () -> Unit
) {
    val neoBrutalColors = remember(themeConfig) {
        SoniqThemeEngine.resolveNeoBrutalColors(themeConfig)
    }

    val isDark = neoBrutalColors.isDark
    val effectiveBg = neoBrutalColors.background
    val effectiveCard = neoBrutalColors.card
    val effectiveTextPrimary = neoBrutalColors.textPrimary
    val effectiveTextSecondary = neoBrutalColors.textSecondary
    val effectiveBorder = neoBrutalColors.border
    val effectivePink = neoBrutalColors.pink
    val effectiveYellow = neoBrutalColors.yellow
    val effectiveCyan = neoBrutalColors.cyan

    val colorScheme = if (!isDark) {
        lightColorScheme(
            primary = effectivePink,
            onPrimary = neoBrutalColors.onPink,
            primaryContainer = effectiveYellow,
            onPrimaryContainer = neoBrutalColors.onYellow,
            secondary = effectiveCyan,
            onSecondary = neoBrutalColors.onCyan,
            secondaryContainer = Color(0xFFEDEDEF),
            onSecondaryContainer = effectiveTextPrimary,
            tertiary = effectiveYellow,
            onTertiary = neoBrutalColors.onYellow,
            background = effectiveBg,
            onBackground = effectiveTextPrimary,
            surface = effectiveCard,
            onSurface = effectiveTextPrimary,
            surfaceVariant = Color(0xFFEDEDEF),
            onSurfaceVariant = effectiveTextSecondary,
            surfaceContainerLowest = effectiveCard,
            surfaceContainerLow = effectiveCard,
            surfaceContainer = effectiveCard,
            surfaceContainerHigh = effectiveCard,
            surfaceContainerHighest = Color(0xFFEBEBED),
            outline = effectiveBorder,
            outlineVariant = effectiveBorder
        )
    } else {
        darkColorScheme(
            primary = effectivePink,
            onPrimary = neoBrutalColors.onPink,
            primaryContainer = effectiveYellow,
            onPrimaryContainer = neoBrutalColors.onYellow,
            secondary = effectiveCyan,
            onSecondary = neoBrutalColors.onCyan,
            secondaryContainer = Color(0xFF22222A),
            onSecondaryContainer = effectiveTextPrimary,
            tertiary = effectiveYellow,
            onTertiary = neoBrutalColors.onYellow,
            background = effectiveBg,
            onBackground = effectiveTextPrimary,
            surface = effectiveCard,
            onSurface = effectiveTextPrimary,
            surfaceVariant = Color(0xFF1E1E26),
            onSurfaceVariant = effectiveTextSecondary,
            surfaceContainerLowest = effectiveBg,
            surfaceContainerLow = effectiveCard,
            surfaceContainer = effectiveCard,
            surfaceContainerHigh = Color(0xFF1E1E26),
            surfaceContainerHighest = Color(0xFF262630),
            outline = effectiveBorder,
            outlineVariant = effectiveBorder
        )
    }

    val liquidGlassTheme = remember(themeConfig, neoBrutalColors) {
        LiquidGlassTheme(
            blur = LiquidGlassBlur(regular = themeConfig.blurIntensity.dp),
            translucency = LiquidGlassTranslucency(standard = themeConfig.glassTransparency),
            specular = LiquidGlassSpecular(),
            gradients = LiquidGlassGradients(
                primaryAccent = effectivePink,
                secondaryAccent = effectiveCyan,
                backgroundBase = effectiveBg,
                isDark = isDark
            ),
            accent = themeConfig.accent,
            backgroundMode = themeConfig.backgroundMode,
            isDark = isDark,
            userTransparencyLevel = themeConfig.glassTransparency,
            userBlurRadius = themeConfig.blurIntensity.dp,
            uiInterfaceStyle = themeConfig.uiInterfaceStyle
        )
    }

    CompositionLocalProvider(
        LocalThemeConfig provides themeConfig,
        LocalNeoBrutalColors provides neoBrutalColors,
        LocalLiquidGlassTheme provides liquidGlassTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
