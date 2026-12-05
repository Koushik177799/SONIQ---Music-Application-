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

@Composable
fun SoniqTheme(
    themeConfig: CustomThemeConfig = CustomThemeConfig(),
    content: @Composable () -> Unit
) {
    val palette = themeConfig.themePalette
    val isDark = when (themeConfig.backgroundMode) {
        BackgroundThemeMode.AMOLED_BLACK,
        BackgroundThemeMode.DARK,
        BackgroundThemeMode.MIDNIGHT_BLUE,
        BackgroundThemeMode.PURPLE -> true
        BackgroundThemeMode.LIGHT,
        BackgroundThemeMode.PURE_WHITE -> palette.isDarkPalette
        BackgroundThemeMode.CUSTOM_THEME -> {
            val parsed = try {
                Color(android.graphics.Color.parseColor(themeConfig.customBgHex))
            } catch (_: Exception) {
                palette.background
            }
            parsed.luminance() < 0.45f
        }
    }

    val effectiveBg = when (themeConfig.backgroundMode) {
        BackgroundThemeMode.CUSTOM_THEME -> {
            try {
                Color(android.graphics.Color.parseColor(themeConfig.customBgHex))
            } catch (_: Exception) {
                palette.background
            }
        }
        BackgroundThemeMode.AMOLED_BLACK -> if (palette.isDarkPalette) palette.background else Color(0xFF0E0E14)
        BackgroundThemeMode.DARK -> if (palette.isDarkPalette) palette.background else Color(0xFF14141C)
        BackgroundThemeMode.MIDNIGHT_BLUE -> Color(0xFF0D1321)
        BackgroundThemeMode.PURPLE -> Color(0xFF160E24)
        BackgroundThemeMode.PURE_WHITE -> Color(0xFFFFFFFF)
        BackgroundThemeMode.LIGHT -> palette.background
    }

    val effectiveCard = if (isDark && !palette.isDarkPalette) Color(0xFF1B1B24) else palette.card
    val effectiveTextPrimary = if (isDark && !palette.isDarkPalette) Color(0xFFF7F7F7) else palette.textPrimary
    val effectiveTextSecondary = if (isDark && !palette.isDarkPalette) Color(0xFFA0A4B4) else palette.textSecondary
    val effectiveBorder = if (isDark && !palette.isDarkPalette) Color(0xFFF2F2F7) else palette.border
    val effectiveShadow = if (isDark) Color(0xFF000000) else palette.shadow

    val effectivePink = if (themeConfig.accent == AccentColorTheme.CUSTOM) {
        try {
            Color(android.graphics.Color.parseColor(themeConfig.customAccentHex))
        } catch (_: Exception) {
            palette.pink
        }
    } else {
        palette.pink
    }

    val onPinkColor = if (effectivePink.luminance() > 0.62f) Color(0xFF111111) else Color.White
    val onYellowColor = if (palette.yellow.luminance() > 0.42f) Color(0xFF111111) else Color.White
    val onCyanColor = if (palette.cyan.luminance() > 0.42f) Color(0xFF111111) else Color.White

    val neoBrutalColors = remember(
        effectiveBg,
        effectiveCard,
        effectiveTextPrimary,
        effectiveTextSecondary,
        effectiveBorder,
        effectiveShadow,
        effectivePink,
        palette.yellow,
        palette.cyan,
        isDark
    ) {
        NeoBrutalColors(
            background = effectiveBg,
            card = effectiveCard,
            textPrimary = effectiveTextPrimary,
            textSecondary = effectiveTextSecondary,
            border = effectiveBorder,
            shadow = effectiveShadow,
            pink = effectivePink,
            yellow = palette.yellow,
            cyan = palette.cyan,
            seekTrack = if (isDark) Color(0xFF393646) else Color(0xFF4A4656),
            onPink = onPinkColor,
            onYellow = onYellowColor,
            onCyan = onCyanColor,
            isDark = isDark
        )
    }

    val colorScheme = if (!isDark) {
        lightColorScheme(
            primary = effectivePink,
            onPrimary = onPinkColor,
            primaryContainer = palette.yellow,
            onPrimaryContainer = onYellowColor,
            secondary = palette.cyan,
            onSecondary = onCyanColor,
            secondaryContainer = Color(0xFFEDEDED),
            onSecondaryContainer = effectiveTextPrimary,
            tertiary = palette.yellow,
            onTertiary = onYellowColor,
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
            onPrimary = onPinkColor,
            primaryContainer = palette.yellow,
            onPrimaryContainer = onYellowColor,
            secondary = palette.cyan,
            onSecondary = onCyanColor,
            secondaryContainer = Color(0xFF282834),
            onSecondaryContainer = effectiveTextPrimary,
            tertiary = palette.yellow,
            onTertiary = onYellowColor,
            background = effectiveBg,
            onBackground = effectiveTextPrimary,
            surface = effectiveCard,
            onSurface = effectiveTextPrimary,
            surfaceVariant = Color(0xFF232330),
            onSurfaceVariant = effectiveTextSecondary,
            surfaceContainerLowest = effectiveBg,
            surfaceContainerLow = effectiveCard,
            surfaceContainer = effectiveCard,
            surfaceContainerHigh = Color(0xFF232330),
            surfaceContainerHighest = Color(0xFF2C2C3C),
            outline = effectiveBorder,
            outlineVariant = effectiveBorder
        )
    }

    val liquidGlassTheme = remember(themeConfig, effectivePink, palette.cyan, effectiveBg, isDark) {
        LiquidGlassTheme(
            blur = LiquidGlassBlur(regular = themeConfig.blurIntensity.dp),
            translucency = LiquidGlassTranslucency(standard = themeConfig.glassTransparency),
            specular = LiquidGlassSpecular(),
            gradients = LiquidGlassGradients(
                primaryAccent = effectivePink,
                secondaryAccent = palette.cyan,
                backgroundBase = effectiveBg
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
