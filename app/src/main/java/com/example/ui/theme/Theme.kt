package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.UiInterfaceStyle
import kotlin.math.max
import kotlin.math.min

data class CustomThemeConfig(
    val uiInterfaceStyle: UiInterfaceStyle = UiInterfaceStyle.IOS_26,
    val themePalette: ThemePaletteOption = ThemePaletteOption.KOMI_INDUSTRIAL,
    val accent: AccentColorTheme = AccentColorTheme.KOMI_RED,
    val typographyOption: AppTypographyOption = AppTypographyOption.INDUSTRIAL_CONDENSED,
    val backgroundMode: BackgroundThemeMode = BackgroundThemeMode.LIGHT,
    val customAccentHex: String = "#E12626",
    val customBgHex: String = "#F5EFE2",
    val customButtonHex: String = "",
    val customIconHex: String = "",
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
    val buttonBg: Color = NeoBrutalPink,
    val onButtonBg: Color = Color.White,
    val iconPrimary: Color = NeoBrutalTextPrimary,
    val cornerRadius: Dp = 5.dp,
    val seekTrack: Color = NeoBrutalSeekTrack,
    val sectionHeaderAccent: Color = Color(0xFFB31D1D),
    val onPink: Color = Color.White,
    val onYellow: Color = Color(0xFF111111),
    val onCyan: Color = Color.White,
    val isDark: Boolean = false
)

val LocalThemeConfig = staticCompositionLocalOf { CustomThemeConfig() }
val LocalNeoBrutalColors = staticCompositionLocalOf { NeoBrutalColors() }

val MaterialTheme.neoBrutal: NeoBrutalColors
    @Composable
    get() = LocalNeoBrutalColors.current

/**
 * Pure JVM-testable theme resolution engine guaranteeing accessible Light, Dark & System Auto
 * color contrast without ever inverting album artwork or visualizers.
 */
object SoniqThemeEngine {

    fun resolveNeoBrutalColors(
        themeConfig: CustomThemeConfig,
        systemIsDark: Boolean = false
    ): NeoBrutalColors {
        val palette = themeConfig.themePalette
        val isDark = when (themeConfig.backgroundMode) {
            BackgroundThemeMode.SYSTEM_AUTO -> systemIsDark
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
            BackgroundThemeMode.SYSTEM_AUTO -> {
                if (isDark) {
                    if (palette == ThemePaletteOption.KOMI_INDUSTRIAL) DarkBackground
                    else if (palette.isDarkPalette && palette.background.luminance() < 0.08f) palette.background
                    else Color(0xFF141312)
                } else {
                    if (!palette.isDarkPalette) palette.background else NeoBrutalBg
                }
            }
            BackgroundThemeMode.CUSTOM_THEME -> parseHexColorOrNull(themeConfig.customBgHex) ?: palette.background
            BackgroundThemeMode.AMOLED_BLACK -> Color(0xFF000000)
            BackgroundThemeMode.DARK -> when {
                palette == ThemePaletteOption.KOMI_INDUSTRIAL -> DarkBackground
                palette.isDarkPalette && palette.background.luminance() < 0.08f -> palette.background
                else -> Color(0xFF08080C)
            }
            BackgroundThemeMode.MIDNIGHT_BLUE -> Color(0xFF070B18)
            BackgroundThemeMode.PURPLE -> Color(0xFF100720)
            BackgroundThemeMode.PURE_WHITE -> Color(0xFFFFFFFF)
            BackgroundThemeMode.LIGHT -> if (!palette.isDarkPalette) palette.background else Color(0xFFF7F7F7)
        }

        val effectiveCard = if (isDark) {
            when {
                themeConfig.backgroundMode == BackgroundThemeMode.AMOLED_BLACK -> Color(0xFF141418)
                palette == ThemePaletteOption.KOMI_INDUSTRIAL -> DarkSurface
                palette.isDarkPalette && palette.card.luminance() in 0.01f..0.12f -> palette.card
                else -> Color(0xFF141418)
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
            if (palette == ThemePaletteOption.KOMI_INDUSTRIAL && themeConfig.backgroundMode == BackgroundThemeMode.LIGHT) {
                palette.textSecondary
            } else {
                Color(0xFF555555)
            }
        }

        val effectiveBorder = if (isDark) {
            if (palette.border.luminance() >= 0.45f) palette.border else Color(0xFFF2ECE1)
        } else {
            if (palette.border.luminance() <= 0.35f) palette.border else Color(0xFF111111)
        }

        val effectiveShadow = if (isDark) {
            Color(0xFF000000)
        } else {
            if (palette.shadow.luminance() <= 0.35f) palette.shadow else Color(0xFF111111)
        }

        val rawPink = when (themeConfig.accent) {
            AccentColorTheme.CUSTOM -> parseHexColorOrNull(themeConfig.customAccentHex) ?: palette.pink
            AccentColorTheme.KOMI_RED -> if (palette == ThemePaletteOption.KOMI_INDUSTRIAL) palette.pink else AccentColorTheme.KOMI_RED.primary
            AccentColorTheme.PINK -> if (palette != ThemePaletteOption.KOMI_INDUSTRIAL) palette.pink else AccentColorTheme.PINK.primary
            else -> themeConfig.accent.primary
        }

        val effectivePink = adaptAccentForSurface(rawPink, isDark)
        val effectiveYellow = adaptAccentForSurface(palette.yellow, isDark)
        val effectiveCyan = adaptAccentForSurface(palette.cyan, isDark)

        val customBtnParsed = parseHexColorOrNull(themeConfig.customButtonHex)
        val effectiveButtonBg = if (customBtnParsed != null) {
            adaptAccentForSurface(customBtnParsed, isDark)
        } else {
            effectivePink
        }

        val customIconParsed = parseHexColorOrNull(themeConfig.customIconHex)
        val effectiveIconPrimary = if (customIconParsed != null) {
            adaptAccentForSurface(customIconParsed, isDark)
        } else {
            effectiveTextPrimary
        }

        val onPinkColor = accessibleForegroundOn(effectivePink)
        val onYellowColor = accessibleForegroundOn(effectiveYellow)
        val onCyanColor = accessibleForegroundOn(effectiveCyan)
        val onButtonColor = accessibleForegroundOn(effectiveButtonBg)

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
            buttonBg = effectiveButtonBg,
            onButtonBg = onButtonColor,
            iconPrimary = effectiveIconPrimary,
            cornerRadius = 5.dp,
            seekTrack = if (isDark) Color(0xFF393646) else Color(0xFFD6CEBE),
            sectionHeaderAccent = if (isDark) effectiveYellow else effectivePink,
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
                    Color(
                        red = (1f - color.red).coerceIn(0.82f, 0.96f),
                        green = (1f - color.green).coerceIn(0.82f, 0.96f),
                        blue = (1f - color.blue).coerceIn(0.82f, 0.96f),
                        alpha = color.alpha
                    )
                } else {
                    Color(
                        red = (color.red + 0.25f).coerceAtMost(1f),
                        green = (color.green + 0.25f).coerceAtMost(1f),
                        blue = (color.blue + 0.25f).coerceAtMost(1f),
                        alpha = color.alpha
                    )
                }
            }
            !isDark && lum > 0.85f -> {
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
        if (cleaned.isEmpty()) return null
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
    val systemIsDark = isSystemInDarkTheme()
    val neoBrutalColors = remember(themeConfig, systemIsDark) {
        SoniqThemeEngine.resolveNeoBrutalColors(themeConfig, systemIsDark)
    }
    val typography = remember(themeConfig.typographyOption) {
        buildSoniqTypography(themeConfig.typographyOption)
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
            primary = neoBrutalColors.buttonBg,
            onPrimary = neoBrutalColors.onButtonBg,
            primaryContainer = effectiveYellow,
            onPrimaryContainer = neoBrutalColors.onYellow,
            secondary = effectiveCyan,
            onSecondary = neoBrutalColors.onCyan,
            secondaryContainer = Color(0xFFEDE6D6),
            onSecondaryContainer = effectiveTextPrimary,
            tertiary = effectiveYellow,
            onTertiary = neoBrutalColors.onYellow,
            background = effectiveBg,
            onBackground = effectiveTextPrimary,
            surface = effectiveCard,
            onSurface = effectiveTextPrimary,
            surfaceVariant = Color(0xFFEDE6D6),
            onSurfaceVariant = effectiveTextSecondary,
            surfaceContainerLowest = effectiveCard,
            surfaceContainerLow = effectiveCard,
            surfaceContainer = effectiveCard,
            surfaceContainerHigh = effectiveCard,
            surfaceContainerHighest = Color(0xFFE3DAC6),
            outline = effectiveBorder,
            outlineVariant = effectiveBorder
        )
    } else {
        darkColorScheme(
            primary = neoBrutalColors.buttonBg,
            onPrimary = neoBrutalColors.onButtonBg,
            primaryContainer = effectiveYellow,
            onPrimaryContainer = neoBrutalColors.onYellow,
            secondary = effectiveCyan,
            onSecondary = neoBrutalColors.onCyan,
            secondaryContainer = Color(0xFF2B2823),
            onSecondaryContainer = effectiveTextPrimary,
            tertiary = effectiveYellow,
            onTertiary = neoBrutalColors.onYellow,
            background = effectiveBg,
            onBackground = effectiveTextPrimary,
            surface = effectiveCard,
            onSurface = effectiveTextPrimary,
            surfaceVariant = Color(0xFF26231F),
            onSurfaceVariant = effectiveTextSecondary,
            surfaceContainerLowest = effectiveBg,
            surfaceContainerLow = effectiveCard,
            surfaceContainer = effectiveCard,
            surfaceContainerHigh = Color(0xFF26231F),
            surfaceContainerHighest = Color(0xFF312E29),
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
            typography = typography,
            content = content
        )
    }
}
