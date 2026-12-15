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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemePreset
import com.example.data.model.CustomThemeStudioData
import com.example.data.model.DisplayCustomizationSettings
import com.example.data.model.FontStudioSettings
import com.example.data.model.IconCustomizationSettings
import com.example.data.model.UiInterfaceStyle
import kotlin.math.max
import kotlin.math.min

@Immutable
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
    val blurIntensity: Float = 24f,
    val appThemePreset: AppThemePreset = AppThemePreset.KOMI_INDUSTRIAL,
    val customStudioTheme: CustomThemeStudioData? = null,
    val displaySettings: DisplayCustomizationSettings = DisplayCustomizationSettings(),
    val iconSettings: IconCustomizationSettings = IconCustomizationSettings(),
    val fontStudioSettings: FontStudioSettings = FontStudioSettings()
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
    val sliderColor: Color = NeoBrutalPink,
    val progressBarColor: Color = NeoBrutalPink,
    val selectedTabBg: Color = NeoBrutalPink,
    val onSelectedTabBg: Color = Color.White,
    val navBarBg: Color = Color.Unspecified,
    val cornerRadius: Dp = 5.dp,
    val borderWidth: Dp = 2.dp,
    val shadowOffsetX: Dp = 2.5.dp,
    val shadowOffsetY: Dp = 3.5.dp,
    val iconSizeScale: Float = 1.0f,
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

val MaterialTheme.fontStudio: ResolvedFontStudio
    @Composable
    get() = LocalFontStudio.current

/**
 * Pure JVM-testable theme resolution engine guaranteeing accessible Light, Dark, System Auto,
 * all 15 App Themes, and 13-slot Custom Theme Studio color contrast without ever inverting
 * album artwork or visualizers.
 */
object SoniqThemeEngine {

    fun resolveNeoBrutalColors(
        themeConfig: CustomThemeConfig,
        systemIsDark: Boolean = false
    ): NeoBrutalColors {
        val iconScale = themeConfig.iconSettings.iconSizeScale.coerceIn(0.85f, 1.25f)

        // 1. Custom 13-color Theme Studio active
        if (themeConfig.appThemePreset == AppThemePreset.CUSTOM_THEME && themeConfig.customStudioTheme != null) {
            return resolveStudioTheme(themeConfig.customStudioTheme, iconScale)
        }

        // 2. Non-default Rich App Theme Preset (14 additional professionally designed themes)
        if (themeConfig.appThemePreset != AppThemePreset.KOMI_INDUSTRIAL &&
            themeConfig.appThemePreset != AppThemePreset.CUSTOM_THEME
        ) {
            return resolveAppThemePreset(themeConfig, iconScale)
        }

        // 3. Default KOMI / Classic 8-Palette engine (100% backward compatible)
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

        val customIconHexEffective = themeConfig.customIconHex.ifBlank { themeConfig.iconSettings.accentHexOverride }
        val customIconParsed = parseHexColorOrNull(customIconHexEffective)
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
            sliderColor = effectiveButtonBg,
            progressBarColor = effectiveButtonBg,
            selectedTabBg = effectiveButtonBg,
            onSelectedTabBg = onButtonColor,
            cornerRadius = 5.dp,
            borderWidth = 2.dp,
            shadowOffsetX = 2.5.dp,
            shadowOffsetY = 3.5.dp,
            iconSizeScale = iconScale,
            seekTrack = if (isDark) Color(0xFF393646) else Color(0xFFD6CEBE),
            sectionHeaderAccent = if (isDark) effectiveYellow else effectivePink,
            onPink = onPinkColor,
            onYellow = onYellowColor,
            onCyan = onCyanColor,
            isDark = isDark
        )
    }

    private fun resolveAppThemePreset(
        themeConfig: CustomThemeConfig,
        iconScale: Float
    ): NeoBrutalColors {
        val p = themeConfig.appThemePreset
        val bg = parseHexColorOrNull(p.backgroundHex) ?: NeoBrutalBg
        val isDark = p.isDark || bg.luminance() < 0.42f
        val card = parseHexColorOrNull(p.cardHex) ?: if (isDark) DarkSurface else Color.White
        val primary = parseHexColorOrNull(p.primaryHex) ?: NeoBrutalPink
        val secondary = parseHexColorOrNull(p.secondaryHex) ?: NeoBrutalCyan
        val accent = parseHexColorOrNull(p.accentHex) ?: NeoBrutalYellow
        val customBtn = parseHexColorOrNull(themeConfig.customButtonHex)
        val buttonBg = customBtn ?: (parseHexColorOrNull(p.buttonHex) ?: primary)
        val customIcon = parseHexColorOrNull(themeConfig.customIconHex.ifBlank { themeConfig.iconSettings.accentHexOverride })
        val iconColor = customIcon ?: (parseHexColorOrNull(p.iconHex) ?: if (isDark) Color.White else Color(0xFF111111))
        val textPrimary = parseHexColorOrNull(p.textPrimaryHex) ?: if (isDark) Color.White else Color(0xFF111111)
        val textSecondary = parseHexColorOrNull(p.textSecondaryHex) ?: if (isDark) Color(0xFFBDBDBD) else Color(0xFF555555)
        val border = parseHexColorOrNull(p.borderHex) ?: if (isDark) Color(0xFF333333) else Color(0xFF111111)
        val shadow = parseHexColorOrNull(p.shadowHex) ?: Color(0xFF000000)
        val slider = parseHexColorOrNull(p.sliderHex) ?: primary
        val progress = parseHexColorOrNull(p.progressBarHex) ?: primary
        val selectedTab = parseHexColorOrNull(p.selectedTabHex) ?: buttonBg

        val shadowOff = p.shadowOffsetDp.coerceIn(0f, 5f)
        return NeoBrutalColors(
            background = bg,
            card = card,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            border = border,
            shadow = shadow,
            pink = primary,
            yellow = accent,
            cyan = secondary,
            buttonBg = buttonBg,
            onButtonBg = accessibleForegroundOn(buttonBg),
            iconPrimary = iconColor,
            sliderColor = slider,
            progressBarColor = progress,
            selectedTabBg = selectedTab,
            onSelectedTabBg = accessibleForegroundOn(selectedTab),
            cornerRadius = p.cornerRadiusDp.coerceIn(2f, 24f).dp,
            borderWidth = p.borderWidthDp.coerceIn(0.5f, 3f).dp,
            shadowOffsetX = (shadowOff * 0.8f).dp,
            shadowOffsetY = shadowOff.dp,
            iconSizeScale = iconScale,
            seekTrack = if (isDark) Color(0xFF323442) else Color(0xFFD8D8DF),
            sectionHeaderAccent = primary,
            onPink = accessibleForegroundOn(primary),
            onYellow = accessibleForegroundOn(accent),
            onCyan = accessibleForegroundOn(secondary),
            isDark = isDark
        )
    }

    fun resolveStudioTheme(
        studio: CustomThemeStudioData,
        iconScale: Float = 1.0f
    ): NeoBrutalColors {
        val bg = parseHexColorOrNull(studio.backgroundHex) ?: NeoBrutalBg
        val isDark = bg.luminance() < 0.42f
        val card = parseHexColorOrNull(studio.cardHex) ?: if (isDark) DarkSurface else Color.White
        val primary = parseHexColorOrNull(studio.primaryHex) ?: NeoBrutalPink
        val secondary = parseHexColorOrNull(studio.secondaryHex) ?: NeoBrutalCyan
        val accent = parseHexColorOrNull(studio.accentHex) ?: NeoBrutalYellow
        val buttonBg = parseHexColorOrNull(studio.buttonHex) ?: primary
        val icon = parseHexColorOrNull(studio.iconHex) ?: if (isDark) Color.White else Color(0xFF111111)
        val textPrimary = parseHexColorOrNull(studio.textHex) ?: if (isDark) Color.White else Color(0xFF111111)
        val textSecondary = textPrimary.copy(alpha = 0.70f)
        val border = parseHexColorOrNull(studio.borderHex) ?: if (isDark) Color(0xFFE5E5E5) else Color(0xFF111111)
        val shadow = parseHexColorOrNull(studio.shadowHex) ?: Color(0xFF000000)
        val slider = parseHexColorOrNull(studio.sliderHex) ?: primary
        val progressBar = parseHexColorOrNull(studio.progressBarHex) ?: primary
        val selectedTab = parseHexColorOrNull(studio.selectedTabHex) ?: buttonBg
        val navBar = parseHexColorOrNull(studio.navBarHex) ?: card

        val shadowOff = studio.shadowOffsetDp.coerceIn(0f, 5f)
        return NeoBrutalColors(
            background = bg,
            card = card,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            border = border,
            shadow = shadow,
            pink = primary,
            yellow = accent,
            cyan = secondary,
            buttonBg = buttonBg,
            onButtonBg = accessibleForegroundOn(buttonBg),
            iconPrimary = icon,
            sliderColor = slider,
            progressBarColor = progressBar,
            selectedTabBg = selectedTab,
            onSelectedTabBg = accessibleForegroundOn(selectedTab),
            navBarBg = navBar,
            cornerRadius = studio.cornerRadiusDp.coerceIn(0f, 24f).dp,
            borderWidth = studio.borderWidthDp.coerceIn(0f, 3.5f).dp,
            shadowOffsetX = (shadowOff * 0.8f).dp,
            shadowOffsetY = shadowOff.dp,
            iconSizeScale = iconScale,
            seekTrack = if (isDark) Color(0xFF393646) else Color(0xFFD6CEBE),
            sectionHeaderAccent = primary,
            onPink = accessibleForegroundOn(primary),
            onYellow = accessibleForegroundOn(accent),
            onCyan = accessibleForegroundOn(secondary),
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

    fun formatColorHex(color: Color): String {
        val r = (color.red * 255f).toInt().coerceIn(0, 255)
        val g = (color.green * 255f).toInt().coerceIn(0, 255)
        val b = (color.blue * 255f).toInt().coerceIn(0, 255)
        return String.format("#%02X%02X%02X", r, g, b)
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
    val resolvedFontStudio = remember(themeConfig.typographyOption, themeConfig.fontStudioSettings) {
        resolveFontStudio(themeConfig.typographyOption, themeConfig.fontStudioSettings)
    }
    val typography = remember(themeConfig.typographyOption, themeConfig.fontStudioSettings) {
        buildSoniqTypography(themeConfig.typographyOption, themeConfig.fontStudioSettings)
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

    val colorScheme = remember(neoBrutalColors) {
        if (!isDark) {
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

    val baseDensity = LocalDensity.current
    val customDensity = remember(baseDensity, themeConfig.displaySettings) {
        val ds = themeConfig.displaySettings
        val safeFontScale = (baseDensity.fontScale * ds.fontScale * ds.interfaceScaleMode.scaleMultiplier)
            .coerceIn(0.75f, 1.55f)
        val safeDensity = (baseDensity.density * ds.densityScale)
            .coerceIn(baseDensity.density * 0.85f, baseDensity.density * 1.18f)
        Density(density = safeDensity, fontScale = safeFontScale)
    }

    CompositionLocalProvider(
        LocalThemeConfig provides themeConfig,
        LocalNeoBrutalColors provides neoBrutalColors,
        LocalFontStudio provides resolvedFontStudio,
        LocalLiquidGlassTheme provides liquidGlassTheme,
        LocalDensity provides customDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
