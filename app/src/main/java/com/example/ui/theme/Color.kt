package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Pure AMOLED & Deep Dark Bases
val AmoledBackground = Color(0xFF000000)
val DarkBackground = Color(0xFF161513)
val MidnightBlueBackground = Color(0xFF060B1C)
val PurpleBackground = Color(0xFF100720)

val DarkSurface = Color(0xFF211F1C)
val DarkSurfaceVariant = Color(0xFF292622)
val DarkSurfaceElevated = Color(0xFF312E29)
val DarkCardBorder = Color(0xFFF2ECE1)
val DarkTextPrimary = Color(0xFFFFFFFF)
val DarkTextSecondary = Color(0xFFBDBDBD)
val DarkTextTertiary = Color(0xFF9E9E9E)

// Warm Cream / Retro-Industrial Light Bases (KOMI STORE Reference)
val LightBackground = Color(0xFFF5EFE2)
val PureWhiteBackground = Color(0xFFFFFFFF)
val LightSurface = Color(0xFFFFFDF8)
val LightSurfaceVariant = Color(0xFFEDE6D6)
val LightSurfaceElevated = Color(0xFFE3DAC6)
val LightCardBorder = Color(0xFF111111)
val LightTextPrimary = Color(0xFF111111)
val LightTextSecondary = Color(0xFF5A554C)
val LightTextTertiary = Color(0xFF7B7468)

// Retro-Industrial Default ("KOMI Cream & Red") Palette Tokens
val NeoBrutalBg = Color(0xFFF5EFE2)
val NeoBrutalCard = Color(0xFFFFFDF8)
val NeoBrutalTextPrimary = Color(0xFF111111)
val NeoBrutalTextSecondary = Color(0xFF5A554C)
val NeoBrutalBorder = Color(0xFF111111)
val NeoBrutalPink = Color(0xFFE12626)
val NeoBrutalYellow = Color(0xFFE8B529)
val NeoBrutalCyan = Color(0xFF2B6E7D)
val NeoBrutalSeekTrack = Color(0xFFD6CEBE)

// Typography Styles
enum class AppTypographyOption(val displayName: String, val subtitle: String) {
    INDUSTRIAL_CONDENSED("Industrial Condensed", "Oswald display + Roboto Condensed body"),
    GEOMETRIC_SANS("Geometric Sans", "Space Grotesk crisp modern sans"),
    TECH_MONO("Tech Mono", "Space Mono retro-industrial grid"),
    SYSTEM_DEFAULT("System Sans", "Native Android sans-serif")
}

// 8 Retro-Industrial & Neo-Brutalist Theme Palettes
enum class ThemePaletteOption(
    val id: String,
    val displayName: String,
    val isDarkPalette: Boolean,
    val background: Color,
    val card: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val shadow: Color,
    val pink: Color,
    val yellow: Color,
    val cyan: Color,
    val wheelColors: List<Color>
) {
    KOMI_INDUSTRIAL(
        id = "komi_industrial",
        displayName = "KOMI Cream & Red",
        isDarkPalette = false,
        background = Color(0xFFF5EFE2),
        card = Color(0xFFFFFDF8),
        textPrimary = Color(0xFF111111),
        textSecondary = Color(0xFF5A554C),
        border = Color(0xFF111111),
        shadow = Color(0xFF111111),
        pink = Color(0xFFE12626),
        yellow = Color(0xFFE8B529),
        cyan = Color(0xFF2B6E7D),
        wheelColors = listOf(
            Color(0xFFE12626),
            Color(0xFFF5EFE2),
            Color(0xFF111111),
            Color(0xFFE8B529),
            Color(0xFF2B6E7D),
            Color(0xFFFFFDF8)
        )
    ),
    CLASSIC_80S_VOX(
        id = "classic_80s_vox",
        displayName = "Classic 80s Vox",
        isDarkPalette = false,
        background = Color(0xFFF7F7F7),
        card = Color(0xFFFFFFFF),
        textPrimary = Color(0xFF111111),
        textSecondary = Color(0xFF777777),
        border = Color(0xFF080808),
        shadow = Color(0xFF080808),
        pink = Color(0xFFF00078),
        yellow = Color(0xFFFFD900),
        cyan = Color(0xFF00DDE5),
        wheelColors = listOf(
            Color(0xFFFF7A59),
            Color(0xFFF00078),
            Color(0xFFE11D48),
            Color(0xFFFFD900),
            Color(0xFFFF9F1C),
            Color(0xFFFF595E)
        )
    ),
    CYBER_POP(
        id = "cyber_pop",
        displayName = "Cyber Pop",
        isDarkPalette = false,
        background = Color(0xFFF4F7FB),
        card = Color(0xFFFFFFFF),
        textPrimary = Color(0xFF0E1117),
        textSecondary = Color(0xFF5A6577),
        border = Color(0xFF080808),
        shadow = Color(0xFF080808),
        pink = Color(0xFFFF006E),
        yellow = Color(0xFFD4FF00),
        cyan = Color(0xFF00C2FF),
        wheelColors = listOf(
            Color(0xFF00C2FF),
            Color(0xFF0066FF),
            Color(0xFF1E293B),
            Color(0xFFFF006E),
            Color(0xFFD4FF00),
            Color(0xFF06B6D4)
        )
    ),
    PASTEL_CANDY(
        id = "pastel_candy",
        displayName = "Pastel Candy",
        isDarkPalette = false,
        background = Color(0xFFFFF8F3),
        card = Color(0xFFFFFFFF),
        textPrimary = Color(0xFF141414),
        textSecondary = Color(0xFF6E6A68),
        border = Color(0xFF080808),
        shadow = Color(0xFF080808),
        pink = Color(0xFFFF5C8A),
        yellow = Color(0xFFFFD166),
        cyan = Color(0xFF06D6A0),
        wheelColors = listOf(
            Color(0xFF06D6A0),
            Color(0xFFFFD166),
            Color(0xFFFF9F1C),
            Color(0xFFFF5C8A),
            Color(0xFFFFC6FF),
            Color(0xFF9BF6FF)
        )
    ),
    MONOCHROME_INK(
        id = "monochrome_ink",
        displayName = "Monochrome Ink",
        isDarkPalette = false,
        background = Color(0xFFF2F2F2),
        card = Color(0xFFFFFFFF),
        textPrimary = Color(0xFF111111),
        textSecondary = Color(0xFF666666),
        border = Color(0xFF080808),
        shadow = Color(0xFF080808),
        pink = Color(0xFF111111),
        yellow = Color(0xFFDADADA),
        cyan = Color(0xFF333333),
        wheelColors = listOf(
            Color(0xFFE5E5E5),
            Color(0xFFBDBDBD),
            Color(0xFF9E9E9E),
            Color(0xFFD4D4D4),
            Color(0xFFEEEEEE),
            Color(0xFF757575)
        )
    ),
    MIDNIGHT_SYNTH(
        id = "midnight_synth",
        displayName = "Midnight Synth",
        isDarkPalette = true,
        background = Color(0xFF101018),
        card = Color(0xFF1A1A26),
        textPrimary = Color(0xFFF8F8FC),
        textSecondary = Color(0xFFA0A4B8),
        border = Color(0xFFF0F0F5),
        shadow = Color(0xFF000000),
        pink = Color(0xFFF00078),
        yellow = Color(0xFFFFB703),
        cyan = Color(0xFF00DDE5),
        wheelColors = listOf(
            Color(0xFF00DDE5),
            Color(0xFF080808),
            Color(0xFFF00078),
            Color(0xFF111111),
            Color(0xFFFF9F1C),
            Color(0xFF0E7490)
        )
    ),
    VINTAGE_GROOVE(
        id = "vintage_groove",
        displayName = "Vintage Groove",
        isDarkPalette = true,
        background = Color(0xFF171311),
        card = Color(0xFF231D19),
        textPrimary = Color(0xFFFAF5EF),
        textSecondary = Color(0xFFB5A99E),
        border = Color(0xFFEBDCCB),
        shadow = Color(0xFF000000),
        pink = Color(0xFFE76F51),
        yellow = Color(0xFFE9C46A),
        cyan = Color(0xFF2A9D8F),
        wheelColors = listOf(
            Color(0xFF2A9D8F),
            Color(0xFFE76F51),
            Color(0xFF4A3F35),
            Color(0xFF264653),
            Color(0xFFE9C46A),
            Color(0xFF6B705C)
        )
    ),
    MINT_ARCADE(
        id = "mint_arcade",
        displayName = "Mint Arcade",
        isDarkPalette = false,
        background = Color(0xFFF4FBF7),
        card = Color(0xFFFFFFFF),
        textPrimary = Color(0xFF111111),
        textSecondary = Color(0xFF5D6B63),
        border = Color(0xFF080808),
        shadow = Color(0xFF080808),
        pink = Color(0xFFFF4D8D),
        yellow = Color(0xFFFFC300),
        cyan = Color(0xFF10B981),
        wheelColors = listOf(
            Color(0xFF10B981),
            Color(0xFFFF4D8D),
            Color(0xFF080808),
            Color(0xFFFFC300),
            Color(0xFF111111),
            Color(0xFF34D399)
        )
    )
}

// Accent Color Themes
enum class AccentColorTheme(
    val id: String,
    val displayName: String,
    val primary: Color,
    val secondary: Color,
    val glow: Color
) {
    KOMI_RED("komi_red", "KOMI Red", Color(0xFFE12626), Color(0xFFB91C1C), Color(0x66E12626)),
    ELECTRIC_BLUE("blue", "Electric Blue", Color(0xFF0070F3), Color(0xFF00D2FF), Color(0x660070F3)),
    PURPLE("purple", "Neon Purple", Color(0xFF9D4EDD), Color(0xFF7928CA), Color(0x669D4EDD)),
    CYAN("cyan", "Cyan Neon", Color(0xFF00DDE5), Color(0xFF00B0FF), Color(0x6600DDE5)),
    PINK("pink", "Vox Pink", Color(0xFFF00078), Color(0xFFFF2A85), Color(0x66F00078)),
    GOLD("gold", "Industrial Gold", Color(0xFFE8B529), Color(0xFFD97706), Color(0x66E8B529)),
    LIME("lime", "Neon Lime", Color(0xFF84CC16), Color(0xFF65A30D), Color(0x6684CC16)),
    MINT("mint", "Aqua Mint", Color(0xFF14B8A6), Color(0xFF0D9488), Color(0x6614B8A6)),
    MAGENTA("magenta", "Hyper Magenta", Color(0xFFE11D48), Color(0xFFBE123C), Color(0x66E11D48)),
    LAVENDER("lavender", "Pastel Lavender", Color(0xFFA855F7), Color(0xFF9333EA), Color(0x66A855F7)),
    INDIGO("indigo", "Deep Indigo", Color(0xFF6366F1), Color(0xFF4F46E5), Color(0x666366F1)),
    CORAL("coral", "Liquid Coral", Color(0xFFFB7185), Color(0xFFF43F5E), Color(0x66FB7185)),
    TEAL_NEON("teal_neon", "Steel Teal", Color(0xFF2B6E7D), Color(0xFF0891B2), Color(0x662B6E7D)),
    AMBER("amber", "Amber Flame", Color(0xFFF59E0B), Color(0xFFD97706), Color(0x66F59E0B)),
    ROSE_GOLD("rose_gold", "Rose Gold", Color(0xFFF472B6), Color(0xFFDB2777), Color(0x66F472B6)),
    VIOLET_GLOW("violet_glow", "Ultraviolet", Color(0xFF7C3AED), Color(0xFF5B21B6), Color(0x667C3AED)),
    RED("red", "Crimson Red", Color(0xFFEF4444), Color(0xFFB91C1C), Color(0x66EF4444)),
    GREEN("green", "Emerald Green", Color(0xFF10B981), Color(0xFF059669), Color(0x6610B981)),
    ORANGE("orange", "Solar Orange", Color(0xFFF97316), Color(0xFFEA580C), Color(0x66F97316)),
    ICE("ice", "Glacial Ice", Color(0xFF38BDF8), Color(0xFF0284C7), Color(0x6638BDF8)),
    WHITE("white", "Frost White", Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0x66FFFFFF)),
    CUSTOM("custom", "Custom Hex", Color(0xFFE12626), Color(0xFF2B6E7D), Color(0x66E12626))
}

// Background Theme Modes (including Automatic System Theme)
enum class BackgroundThemeMode(val displayName: String) {
    SYSTEM_AUTO("Auto (System)"),
    LIGHT("Light Cream"),
    DARK("Dark"),
    AMOLED_BLACK("AMOLED Black"),
    PURE_WHITE("Pure White"),
    MIDNIGHT_BLUE("Midnight Blue"),
    PURPLE("Purple"),
    CUSTOM_THEME("Custom Theme")
}
