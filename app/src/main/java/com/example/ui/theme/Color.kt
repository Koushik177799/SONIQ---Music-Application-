package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Pure AMOLED & Deep Dark Bases
val AmoledBackground = Color(0xFF000000)
val DarkBackground = Color(0xFF0A0E17)
val MidnightBlueBackground = Color(0xFF060B1C)
val PurpleBackground = Color(0xFF100720)

val DarkSurface = Color(0xFF0F1424)
val DarkSurfaceVariant = Color(0xFF161E34)
val DarkSurfaceElevated = Color(0xFF1E2845)
val DarkCardBorder = Color(0x33FFFFFF)
val DarkTextPrimary = Color(0xFFFFFFFF)
val DarkTextSecondary = Color(0xFFBDBDBD)
val DarkTextTertiary = Color(0xFF9E9E9E)

// Light & Pure White Bases
val LightBackground = Color(0xFFF1F5F9)
val PureWhiteBackground = Color(0xFFFFFFFF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE2E8F0)
val LightSurfaceElevated = Color(0xFFCBD5E1)
val LightCardBorder = Color(0x22000000)
val LightTextPrimary = Color(0xFF000000)
val LightTextSecondary = Color(0xFF666666)
val LightTextTertiary = Color(0xFF888888)

// Accent Color Themes
enum class AccentColorTheme(
    val id: String,
    val displayName: String,
    val primary: Color,
    val secondary: Color,
    val glow: Color
) {
    ELECTRIC_BLUE("blue", "Electric Blue", Color(0xFF0070F3), Color(0xFF00D2FF), Color(0x660070F3)),
    PURPLE("purple", "Neon Purple", Color(0xFF9D4EDD), Color(0xFF7928CA), Color(0x669D4EDD)),
    CYAN("cyan", "Cyan Neon", Color(0xFF00E5FF), Color(0xFF00B0FF), Color(0x6600E5FF)),
    PINK("pink", "Sunset Pink", Color(0xFFFF2A85), Color(0xFFFF007A), Color(0x66FF2A85)),
    GOLD("gold", "Liquid Gold", Color(0xFFFFB800), Color(0xFFFF9100), Color(0x66FFB800)),
    LIME("lime", "Neon Lime", Color(0xFF84CC16), Color(0xFF65A30D), Color(0x6684CC16)),
    MINT("mint", "Aqua Mint", Color(0xFF14B8A6), Color(0xFF0D9488), Color(0x6614B8A6)),
    MAGENTA("magenta", "Hyper Magenta", Color(0xFFE11D48), Color(0xFFBE123C), Color(0x66E11D48)),
    LAVENDER("lavender", "Pastel Lavender", Color(0xFFA855F7), Color(0xFF9333EA), Color(0x66A855F7)),
    INDIGO("indigo", "Deep Indigo", Color(0xFF6366F1), Color(0xFF4F46E5), Color(0x666366F1)),
    CORAL("coral", "Liquid Coral", Color(0xFFFB7185), Color(0xFFF43F5E), Color(0x66FB7185)),
    TEAL_NEON("teal_neon", "Teal Neon", Color(0xFF06B6D4), Color(0xFF0891B2), Color(0x6606B6D4)),
    AMBER("amber", "Amber Flame", Color(0xFFF59E0B), Color(0xFFD97706), Color(0x66F59E0B)),
    ROSE_GOLD("rose_gold", "Rose Gold", Color(0xFFF472B6), Color(0xFFDB2777), Color(0x66F472B6)),
    VIOLET_GLOW("violet_glow", "Ultraviolet", Color(0xFF7C3AED), Color(0xFF5B21B6), Color(0x667C3AED)),
    RED("red", "Crimson Red", Color(0xFFEF4444), Color(0xFFB91C1C), Color(0x66EF4444)),
    GREEN("green", "Emerald Green", Color(0xFF10B981), Color(0xFF059669), Color(0x6610B981)),
    ORANGE("orange", "Solar Orange", Color(0xFFF97316), Color(0xFFEA580C), Color(0x66F97316)),
    ICE("ice", "Glacial Ice", Color(0xFF38BDF8), Color(0xFF0284C7), Color(0x6638BDF8)),
    WHITE("white", "Frost White", Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0x66FFFFFF)),
    CUSTOM("custom", "Custom Hex", Color(0xFF38BDF8), Color(0xFF0284C7), Color(0x6638BDF8))
}

// Background Theme Modes
enum class BackgroundThemeMode(val displayName: String) {
    AMOLED_BLACK("AMOLED Black"),
    DARK("Dark"),
    LIGHT("Light"),
    PURE_WHITE("Pure White"),
    MIDNIGHT_BLUE("Midnight Blue"),
    PURPLE("Purple"),
    CUSTOM_THEME("Custom Theme")
}
