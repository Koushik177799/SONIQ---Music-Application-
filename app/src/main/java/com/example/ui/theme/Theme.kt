package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.data.model.UiInterfaceStyle

data class CustomThemeConfig(
    val uiInterfaceStyle: UiInterfaceStyle = UiInterfaceStyle.IOS_26,
    val accent: AccentColorTheme = AccentColorTheme.ELECTRIC_BLUE,
    val backgroundMode: BackgroundThemeMode = BackgroundThemeMode.AMOLED_BLACK,
    val customAccentHex: String = "#00D2FF",
    val customBgHex: String = "#05070E",
    val glassTransparency: Float = 0.25f,
    val blurIntensity: Float = 24f
)

val LocalThemeConfig = staticCompositionLocalOf { CustomThemeConfig() }

@Composable
fun SoniqTheme(
    themeConfig: CustomThemeConfig = CustomThemeConfig(),
    content: @Composable () -> Unit
) {
    val isLight = themeConfig.backgroundMode == BackgroundThemeMode.LIGHT ||
            themeConfig.backgroundMode == BackgroundThemeMode.PURE_WHITE
    val isMaterial3 = themeConfig.uiInterfaceStyle == UiInterfaceStyle.MATERIAL_3

    val primaryAccent = if (themeConfig.accent == AccentColorTheme.CUSTOM) {
        try {
            Color(android.graphics.Color.parseColor(themeConfig.customAccentHex))
        } catch (_: Exception) {
            themeConfig.accent.primary
        }
    } else {
        themeConfig.accent.primary
    }

    val secondaryAccent = if (themeConfig.accent == AccentColorTheme.CUSTOM) {
        primaryAccent.copy(alpha = 0.75f)
    } else {
        themeConfig.accent.secondary
    }

    val onPrimaryColor = if (primaryAccent.luminance() > 0.55f) Color(0xFF0A0D14) else Color.White

    val baseBg = when (themeConfig.backgroundMode) {
        BackgroundThemeMode.AMOLED_BLACK -> if (isMaterial3) Color(0xFF0E1014) else AmoledBackground
        BackgroundThemeMode.DARK -> if (isMaterial3) Color(0xFF121318) else DarkBackground
        BackgroundThemeMode.MIDNIGHT_BLUE -> MidnightBlueBackground
        BackgroundThemeMode.PURPLE -> PurpleBackground
        BackgroundThemeMode.LIGHT -> if (isMaterial3) Color(0xFFF8F9FD) else LightBackground
        BackgroundThemeMode.PURE_WHITE -> PureWhiteBackground
        BackgroundThemeMode.CUSTOM_THEME -> {
            try {
                Color(android.graphics.Color.parseColor(themeConfig.customBgHex))
            } catch (_: Exception) {
                DarkBackground
            }
        }
    }

    val bg = if (isMaterial3 && themeConfig.backgroundMode != BackgroundThemeMode.PURE_WHITE) {
        lerp(baseBg, primaryAccent, if (isLight) 0.03f else 0.04f)
    } else {
        baseBg
    }

    val surface = if (isMaterial3) {
        lerp(if (isLight) Color(0xFFFBFCFF) else Color(0xFF13151B), primaryAccent, if (isLight) 0.03f else 0.05f)
    } else {
        when (themeConfig.backgroundMode) {
            BackgroundThemeMode.AMOLED_BLACK -> Color(0xFF09090B)
            BackgroundThemeMode.DARK -> DarkSurface
            BackgroundThemeMode.MIDNIGHT_BLUE -> Color(0xFF0B1428)
            BackgroundThemeMode.PURPLE -> Color(0xFF180D2E)
            BackgroundThemeMode.LIGHT -> LightSurface
            BackgroundThemeMode.PURE_WHITE -> Color(0xFFF8FAFC)
            BackgroundThemeMode.CUSTOM_THEME -> Color(0xFF111726)
        }
    }

    val surfaceVariant = if (isMaterial3) {
        lerp(if (isLight) Color(0xFFE7EAF4) else Color(0xFF21242E), primaryAccent, if (isLight) 0.08f else 0.10f)
    } else {
        when (themeConfig.backgroundMode) {
            BackgroundThemeMode.AMOLED_BLACK -> Color(0xFF18181B)
            BackgroundThemeMode.DARK -> DarkSurfaceVariant
            BackgroundThemeMode.MIDNIGHT_BLUE -> Color(0xFF121E3B)
            BackgroundThemeMode.PURPLE -> Color(0xFF241444)
            BackgroundThemeMode.LIGHT -> LightSurfaceVariant
            BackgroundThemeMode.PURE_WHITE -> Color(0xFFF1F5F9)
            BackgroundThemeMode.CUSTOM_THEME -> Color(0xFF1A2338)
        }
    }

    val colorScheme = if (isLight) {
        val m3Primary = if (isMaterial3 && primaryAccent.luminance() > 0.72f) Color(0xFF0B57D0) else primaryAccent
        val primaryContainer = lerp(Color.White, m3Primary, 0.22f)
        val onPrimaryContainer = lerp(Color(0xFF08101C), m3Primary, 0.25f)
        val secondaryContainer = lerp(Color(0xFFF0F4FA), m3Primary, 0.16f)
        val onSecondaryContainer = lerp(Color(0xFF101828), m3Primary, 0.22f)
        lightColorScheme(
            primary = m3Primary,
            onPrimary = if (m3Primary.luminance() > 0.55f) Color(0xFF0A0D14) else Color.White,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondaryAccent,
            onSecondary = Color.White,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            background = bg,
            onBackground = Color(0xFF141820),
            surface = surface,
            onSurface = Color(0xFF141820),
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = Color(0xFF475467),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = lerp(Color(0xFFF5F7FC), m3Primary, 0.04f),
            surfaceContainer = lerp(Color(0xFFEEF2F9), m3Primary, 0.07f),
            surfaceContainerHigh = lerp(Color(0xFFE6ECF6), m3Primary, 0.10f),
            surfaceContainerHighest = lerp(Color(0xFFDDE5F2), m3Primary, 0.13f),
            outline = Color(0xFF79747E),
            outlineVariant = lerp(Color(0xFFD0D5DD), m3Primary, 0.12f)
        )
    } else {
        val m3Primary = if (isMaterial3) lerp(primaryAccent, Color.White, 0.18f) else primaryAccent
        val primaryContainer = lerp(Color(0xFF151924), primaryAccent, 0.34f)
        val onPrimaryContainer = lerp(Color.White, primaryAccent, 0.18f)
        val secondaryContainer = lerp(Color(0xFF191D29), primaryAccent, 0.24f)
        val onSecondaryContainer = lerp(Color(0xFFEAF0FA), primaryAccent, 0.15f)
        darkColorScheme(
            primary = m3Primary,
            onPrimary = onPrimaryColor,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondaryAccent,
            onSecondary = Color.Black,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            background = bg,
            onBackground = DarkTextPrimary,
            surface = surface,
            onSurface = DarkTextPrimary,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = Color(0xFFB8C0D0),
            surfaceContainerLowest = Color(0xFF0A0C10),
            surfaceContainerLow = lerp(Color(0xFF151820), primaryAccent, 0.04f),
            surfaceContainer = lerp(Color(0xFF1A1E28), primaryAccent, 0.07f),
            surfaceContainerHigh = lerp(Color(0xFF212633), primaryAccent, 0.10f),
            surfaceContainerHighest = lerp(Color(0xFF292F3F), primaryAccent, 0.13f),
            outline = Color(0xFF8E9199),
            outlineVariant = lerp(Color(0xFF333846), primaryAccent, 0.14f)
        )
    }

    val liquidGlassTheme = remember(themeConfig, primaryAccent, secondaryAccent, bg) {
        LiquidGlassTheme(
            blur = LiquidGlassBlur(regular = themeConfig.blurIntensity.dp),
            translucency = LiquidGlassTranslucency(standard = themeConfig.glassTransparency),
            specular = LiquidGlassSpecular(),
            gradients = LiquidGlassGradients(
                primaryAccent = primaryAccent,
                secondaryAccent = secondaryAccent,
                backgroundBase = bg
            ),
            accent = themeConfig.accent,
            backgroundMode = themeConfig.backgroundMode,
            isDark = !isLight,
            userTransparencyLevel = themeConfig.glassTransparency,
            userBlurRadius = themeConfig.blurIntensity.dp,
            uiInterfaceStyle = themeConfig.uiInterfaceStyle
        )
    }

    CompositionLocalProvider(
        LocalThemeConfig provides themeConfig,
        LocalLiquidGlassTheme provides liquidGlassTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
