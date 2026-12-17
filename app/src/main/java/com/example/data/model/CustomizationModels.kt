package com.example.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class ThemeCategory(val displayName: String) {
    PREMIUM("Premium"),
    DARK("Dark"),
    COLOURFUL("Colourful"),
    RETRO("Retro"),
    CUSTOM("Custom")
}

/**
 * 35 distinct full-app visual themes transforming surfaces, radii, borders, shadows,
 * sliders, progress bars, tabs, nav bars, and accent tokens across all of SONIQ.
 */
enum class AppThemePreset(
    val id: String,
    val displayName: String,
    val tagline: String,
    val category: ThemeCategory,
    val isDark: Boolean,
    val backgroundHex: String,
    val cardHex: String,
    val primaryHex: String,
    val secondaryHex: String,
    val accentHex: String,
    val buttonHex: String,
    val iconHex: String,
    val textPrimaryHex: String,
    val textSecondaryHex: String,
    val borderHex: String,
    val shadowHex: String,
    val sliderHex: String,
    val progressBarHex: String,
    val selectedTabHex: String,
    val cornerRadiusDp: Float,
    val borderWidthDp: Float,
    val shadowOffsetDp: Float
) {
    KOMI_INDUSTRIAL(
        id = "komi_industrial",
        displayName = "KOMI Red & Cream",
        tagline = "Warm cream & crimson retro-industrial",
        category = ThemeCategory.RETRO,
        isDark = false,
        backgroundHex = "#F5EFE2",
        cardHex = "#FFFDF8",
        primaryHex = "#E12626",
        secondaryHex = "#2B6E7D",
        accentHex = "#E8B529",
        buttonHex = "#E12626",
        iconHex = "#111111",
        textPrimaryHex = "#111111",
        textSecondaryHex = "#5A554C",
        borderHex = "#111111",
        shadowHex = "#111111",
        sliderHex = "#E12626",
        progressBarHex = "#E12626",
        selectedTabHex = "#E12626",
        cornerRadiusDp = 5f,
        borderWidthDp = 2f,
        shadowOffsetDp = 3f
    ),
    LIQUID_GLASS(
        id = "liquid_glass",
        displayName = "Liquid Glass",
        tagline = "Translucent icy cyan frosted glass panels",
        category = ThemeCategory.PREMIUM,
        isDark = true,
        backgroundHex = "#0A1424",
        cardHex = "#14243B",
        primaryHex = "#38BDF8",
        secondaryHex = "#818CF8",
        accentHex = "#22D3EE",
        buttonHex = "#0EA5E9",
        iconHex = "#E0F2FE",
        textPrimaryHex = "#F8FAFC",
        textSecondaryHex = "#94A3B8",
        borderHex = "#38BDF8",
        shadowHex = "#020617",
        sliderHex = "#38BDF8",
        progressBarHex = "#22D3EE",
        selectedTabHex = "#0EA5E9",
        cornerRadiusDp = 18f,
        borderWidthDp = 1.2f,
        shadowOffsetDp = 1.5f
    ),
    APPLE_MUSIC(
        id = "apple_music",
        displayName = "Apple Music Inspired",
        tagline = "Crisp crimson studio white with soft curves",
        category = ThemeCategory.PREMIUM,
        isDark = false,
        backgroundHex = "#FFFFFF",
        cardHex = "#F5F5F7",
        primaryHex = "#FA243C",
        secondaryHex = "#FF375F",
        accentHex = "#FA243C",
        buttonHex = "#FA243C",
        iconHex = "#1D1D1F",
        textPrimaryHex = "#1D1D1F",
        textSecondaryHex = "#6E6E73",
        borderHex = "#E5E5EA",
        shadowHex = "#D1D1D6",
        sliderHex = "#FA243C",
        progressBarHex = "#FA243C",
        selectedTabHex = "#FA243C",
        cornerRadiusDp = 14f,
        borderWidthDp = 1f,
        shadowOffsetDp = 1f
    ),
    SPOTIFY_INSPIRED(
        id = "spotify_inspired",
        displayName = "Spotify Inspired",
        tagline = "Deep charcoal canvas with vibrant emerald green",
        category = ThemeCategory.PREMIUM,
        isDark = true,
        backgroundHex = "#121212",
        cardHex = "#1E1E1E",
        primaryHex = "#1DB954",
        secondaryHex = "#1ED760",
        accentHex = "#1DB954",
        buttonHex = "#1DB954",
        iconHex = "#FFFFFF",
        textPrimaryHex = "#FFFFFF",
        textSecondaryHex = "#B3B3B3",
        borderHex = "#2A2A2A",
        shadowHex = "#000000",
        sliderHex = "#1DB954",
        progressBarHex = "#1ED760",
        selectedTabHex = "#1DB954",
        cornerRadiusDp = 12f,
        borderWidthDp = 1f,
        shadowOffsetDp = 0f
    ),
    MINIMAL_IOS(
        id = "minimal_ios",
        displayName = "Minimal iOS",
        tagline = "Airy Cupertino system blue & frosted pill cards",
        category = ThemeCategory.PREMIUM,
        isDark = false,
        backgroundHex = "#F2F2F7",
        cardHex = "#FFFFFF",
        primaryHex = "#007AFF",
        secondaryHex = "#5856D6",
        accentHex = "#34C759",
        buttonHex = "#007AFF",
        iconHex = "#1C1C1E",
        textPrimaryHex = "#000000",
        textSecondaryHex = "#6C6C70",
        borderHex = "#E5E5EA",
        shadowHex = "#D1D1D6",
        sliderHex = "#007AFF",
        progressBarHex = "#007AFF",
        selectedTabHex = "#007AFF",
        cornerRadiusDp = 16f,
        borderWidthDp = 0.8f,
        shadowOffsetDp = 0.5f
    ),
    AMOLED_BLACK(
        id = "amoled_black",
        displayName = "AMOLED Black",
        tagline = "True #000000 OLED pitch black battery saver",
        category = ThemeCategory.DARK,
        isDark = true,
        backgroundHex = "#000000",
        cardHex = "#0D0D10",
        primaryHex = "#00E5FF",
        secondaryHex = "#A855F7",
        accentHex = "#00E5FF",
        buttonHex = "#00E5FF",
        iconHex = "#FFFFFF",
        textPrimaryHex = "#FFFFFF",
        textSecondaryHex = "#A1A1AA",
        borderHex = "#27272A",
        shadowHex = "#000000",
        sliderHex = "#00E5FF",
        progressBarHex = "#00E5FF",
        selectedTabHex = "#00E5FF",
        cornerRadiusDp = 10f,
        borderWidthDp = 1.2f,
        shadowOffsetDp = 0f
    ),
    MATERIAL_YOU(
        id = "material_you",
        displayName = "Material You",
        tagline = "Warm organic tonal sage & terracotta surfaces",
        category = ThemeCategory.PREMIUM,
        isDark = false,
        backgroundHex = "#F7F9F4",
        cardHex = "#EAEFE5",
        primaryHex = "#386A20",
        secondaryHex = "#55624C",
        accentHex = "#386A20",
        buttonHex = "#386A20",
        iconHex = "#1A1C18",
        textPrimaryHex = "#1A1C18",
        textSecondaryHex = "#43483E",
        borderHex = "#C3C8BC",
        shadowHex = "#D4DACD",
        sliderHex = "#386A20",
        progressBarHex = "#386A20",
        selectedTabHex = "#386A20",
        cornerRadiusDp = 20f,
        borderWidthDp = 1f,
        shadowOffsetDp = 0f
    ),
    MINIMAL_WHITE(
        id = "minimal_white",
        displayName = "Minimal White",
        tagline = "Gallery-grade monochrome ink & alabaster",
        category = ThemeCategory.PREMIUM,
        isDark = false,
        backgroundHex = "#FAFAFA",
        cardHex = "#FFFFFF",
        primaryHex = "#111111",
        secondaryHex = "#404040",
        accentHex = "#111111",
        buttonHex = "#111111",
        iconHex = "#171717",
        textPrimaryHex = "#111111",
        textSecondaryHex = "#737373",
        borderHex = "#E5E5E5",
        shadowHex = "#E5E5E5",
        sliderHex = "#111111",
        progressBarHex = "#111111",
        selectedTabHex = "#111111",
        cornerRadiusDp = 8f,
        borderWidthDp = 1f,
        shadowOffsetDp = 0f
    ),
    DARK_PURPLE(
        id = "dark_purple",
        displayName = "Dark Purple",
        tagline = "Deep obsidian plum with velvet amethyst accents",
        category = ThemeCategory.DARK,
        isDark = true,
        backgroundHex = "#0D0816",
        cardHex = "#171026",
        primaryHex = "#9D4EDD",
        secondaryHex = "#C77DFF",
        accentHex = "#E0AAFF",
        buttonHex = "#7B2CBF",
        iconHex = "#F3E8FF",
        textPrimaryHex = "#FAF5FF",
        textSecondaryHex = "#C4B5FD",
        borderHex = "#3C1E5E",
        shadowHex = "#040208",
        sliderHex = "#C77DFF",
        progressBarHex = "#9D4EDD",
        selectedTabHex = "#7B2CBF",
        cornerRadiusDp = 12f,
        borderWidthDp = 1.4f,
        shadowOffsetDp = 1.5f
    ),
    CARBON_BLACK(
        id = "carbon_black",
        displayName = "Carbon Black",
        tagline = "Matte graphite & titanium precision audio deck",
        category = ThemeCategory.DARK,
        isDark = true,
        backgroundHex = "#111214",
        cardHex = "#1B1D21",
        primaryHex = "#F97316",
        secondaryHex = "#9CA3AF",
        accentHex = "#FB923C",
        buttonHex = "#EA580C",
        iconHex = "#F3F4F6",
        textPrimaryHex = "#F9FAFB",
        textSecondaryHex = "#9CA3AF",
        borderHex = "#2E323A",
        shadowHex = "#000000",
        sliderHex = "#F97316",
        progressBarHex = "#FB923C",
        selectedTabHex = "#EA580C",
        cornerRadiusDp = 8f,
        borderWidthDp = 1.3f,
        shadowOffsetDp = 1f
    ),
    DARK_EMERALD(
        id = "dark_emerald",
        displayName = "Dark Emerald",
        tagline = "Nocturnal pine canvas & luminous jade highlights",
        category = ThemeCategory.DARK,
        isDark = true,
        backgroundHex = "#061511",
        cardHex = "#0D241D",
        primaryHex = "#10B981",
        secondaryHex = "#34D399",
        accentHex = "#6EE7B7",
        buttonHex = "#059669",
        iconHex = "#ECFDF5",
        textPrimaryHex = "#F0FDF4",
        textSecondaryHex = "#A7F3D0",
        borderHex = "#115E46",
        shadowHex = "#020A08",
        sliderHex = "#34D399",
        progressBarHex = "#10B981",
        selectedTabHex = "#059669",
        cornerRadiusDp = 12f,
        borderWidthDp = 1.3f,
        shadowOffsetDp = 1.5f
    ),
    CLASSIC_RETRO(
        id = "classic_retro",
        displayName = "Classic Retro",
        tagline = "Warm analog cassette amber & olive studio",
        category = ThemeCategory.RETRO,
        isDark = true,
        backgroundHex = "#1B1612",
        cardHex = "#261F1A",
        primaryHex = "#E76F51",
        secondaryHex = "#2A9D8F",
        accentHex = "#E9C46A",
        buttonHex = "#E76F51",
        iconHex = "#F4ECE1",
        textPrimaryHex = "#FAF5EF",
        textSecondaryHex = "#BDB0A2",
        borderHex = "#E9C46A",
        shadowHex = "#0B0907",
        sliderHex = "#E9C46A",
        progressBarHex = "#E76F51",
        selectedTabHex = "#E76F51",
        cornerRadiusDp = 6f,
        borderWidthDp = 2f,
        shadowOffsetDp = 3f
    ),
    RETRO_MUSIC_PLAYER(
        id = "retro_music_player",
        displayName = "Retro Music Player",
        tagline = "Walkman brushed silver, cobalt deck & tangerine",
        category = ThemeCategory.RETRO,
        isDark = false,
        backgroundHex = "#E8ECEF",
        cardHex = "#F8FAFC",
        primaryHex = "#FF6B00",
        secondaryHex = "#1E40AF",
        accentHex = "#F59E0B",
        buttonHex = "#FF6B00",
        iconHex = "#1E293B",
        textPrimaryHex = "#0F172A",
        textSecondaryHex = "#475569",
        borderHex = "#1E293B",
        shadowHex = "#0F172A",
        sliderHex = "#FF6B00",
        progressBarHex = "#1E40AF",
        selectedTabHex = "#1E40AF",
        cornerRadiusDp = 5f,
        borderWidthDp = 2f,
        shadowOffsetDp = 2.5f
    ),
    VINTAGE_VINYL(
        id = "vintage_vinyl",
        displayName = "Vintage Vinyl",
        tagline = "Warm espresso wax, brass gold & crimson label",
        category = ThemeCategory.RETRO,
        isDark = true,
        backgroundHex = "#17110E",
        cardHex = "#241B16",
        primaryHex = "#D97706",
        secondaryHex = "#B91C1C",
        accentHex = "#F59E0B",
        buttonHex = "#D97706",
        iconHex = "#FEF3C7",
        textPrimaryHex = "#FFFBEB",
        textSecondaryHex = "#D6C5B3",
        borderHex = "#92400E",
        shadowHex = "#090605",
        sliderHex = "#F59E0B",
        progressBarHex = "#D97706",
        selectedTabHex = "#B91C1C",
        cornerRadiusDp = 8f,
        borderWidthDp = 1.8f,
        shadowOffsetDp = 2.5f
    ),
    RETRO_INDUSTRIAL(
        id = "retro_industrial",
        displayName = "Retro Industrial",
        tagline = "Blueprint steel, caution yellow & brutal black",
        category = ThemeCategory.RETRO,
        isDark = false,
        backgroundHex = "#EAE6DF",
        cardHex = "#FFFFFF",
        primaryHex = "#111111",
        secondaryHex = "#D97706",
        accentHex = "#FACC15",
        buttonHex = "#FACC15",
        iconHex = "#111111",
        textPrimaryHex = "#111111",
        textSecondaryHex = "#525252",
        borderHex = "#111111",
        shadowHex = "#111111",
        sliderHex = "#111111",
        progressBarHex = "#D97706",
        selectedTabHex = "#111111",
        cornerRadiusDp = 3f,
        borderWidthDp = 2.2f,
        shadowOffsetDp = 3.5f
    ),
    NEON_CYBERPUNK(
        id = "neon_cyberpunk",
        displayName = "Neon Cyberpunk",
        tagline = "High-voltage cyber yellow & hot magenta dark",
        category = ThemeCategory.COLOURFUL,
        isDark = true,
        backgroundHex = "#090814",
        cardHex = "#141229",
        primaryHex = "#FF007F",
        secondaryHex = "#00F0FF",
        accentHex = "#FCEE09",
        buttonHex = "#FF007F",
        iconHex = "#00F0FF",
        textPrimaryHex = "#F8FAFC",
        textSecondaryHex = "#A5B4FC",
        borderHex = "#00F0FF",
        shadowHex = "#FF007F",
        sliderHex = "#FCEE09",
        progressBarHex = "#00F0FF",
        selectedTabHex = "#FF007F",
        cornerRadiusDp = 4f,
        borderWidthDp = 1.8f,
        shadowOffsetDp = 3f
    ),
    MIDNIGHT_BLUE(
        id = "midnight_blue",
        displayName = "Midnight Blue",
        tagline = "Deep cobalt nocturnal atmosphere & sky highlights",
        category = ThemeCategory.DARK,
        isDark = true,
        backgroundHex = "#060D1F",
        cardHex = "#0E1B38",
        primaryHex = "#3B82F6",
        secondaryHex = "#60A5FA",
        accentHex = "#38BDF8",
        buttonHex = "#2563EB",
        iconHex = "#DBEAFE",
        textPrimaryHex = "#F8FAFC",
        textSecondaryHex = "#93C5FD",
        borderHex = "#1E3A8A",
        shadowHex = "#020617",
        sliderHex = "#3B82F6",
        progressBarHex = "#60A5FA",
        selectedTabHex = "#2563EB",
        cornerRadiusDp = 12f,
        borderWidthDp = 1.4f,
        shadowOffsetDp = 1.5f
    ),
    SUNSET(
        id = "sunset",
        displayName = "Sunset Orange",
        tagline = "Golden hour tangerine, coral & dusk plum warmth",
        category = ThemeCategory.COLOURFUL,
        isDark = true,
        backgroundHex = "#1E111B",
        cardHex = "#2C1826",
        primaryHex = "#FF6B4A",
        secondaryHex = "#FFB703",
        accentHex = "#FB7185",
        buttonHex = "#FF6B4A",
        iconHex = "#FFE4D6",
        textPrimaryHex = "#FFF7ED",
        textSecondaryHex = "#FDBA74",
        borderHex = "#FB7185",
        shadowHex = "#0F070D",
        sliderHex = "#FFB703",
        progressBarHex = "#FF6B4A",
        selectedTabHex = "#FF6B4A",
        cornerRadiusDp = 14f,
        borderWidthDp = 1.5f,
        shadowOffsetDp = 2f
    ),
    OCEAN(
        id = "ocean",
        displayName = "Ocean Blue",
        tagline = "Deep abyssal teal & sunlit seafoam accents",
        category = ThemeCategory.COLOURFUL,
        isDark = true,
        backgroundHex = "#041C24",
        cardHex = "#092D39",
        primaryHex = "#14B8A6",
        secondaryHex = "#06B6D4",
        accentHex = "#2DD4BF",
        buttonHex = "#0D9488",
        iconHex = "#CCFBF1",
        textPrimaryHex = "#F0FDFA",
        textSecondaryHex = "#99F6E4",
        borderHex = "#115E59",
        shadowHex = "#020E12",
        sliderHex = "#2DD4BF",
        progressBarHex = "#14B8A6",
        selectedTabHex = "#0D9488",
        cornerRadiusDp = 14f,
        borderWidthDp = 1.4f,
        shadowOffsetDp = 1.5f
    ),
    PURPLE_GALAXY(
        id = "purple_galaxy",
        displayName = "Purple Galaxy",
        tagline = "Cosmic nebula violet & starlight orchid",
        category = ThemeCategory.COLOURFUL,
        isDark = true,
        backgroundHex = "#110722",
        cardHex = "#1D0E38",
        primaryHex = "#A855F7",
        secondaryHex = "#EC4899",
        accentHex = "#C084FC",
        buttonHex = "#9333EA",
        iconHex = "#F3E8FF",
        textPrimaryHex = "#FAF5FF",
        textSecondaryHex = "#D8B4FE",
        borderHex = "#6B21A8",
        shadowHex = "#070210",
        sliderHex = "#C084FC",
        progressBarHex = "#A855F7",
        selectedTabHex = "#9333EA",
        cornerRadiusDp = 16f,
        borderWidthDp = 1.5f,
        shadowOffsetDp = 2f
    ),
    CHERRY_RED(
        id = "cherry_red",
        displayName = "Cherry Red",
        tagline = "Velvet dark ruby with vibrant crimson punch",
        category = ThemeCategory.COLOURFUL,
        isDark = true,
        backgroundHex = "#19070B",
        cardHex = "#290D14",
        primaryHex = "#F43F5E",
        secondaryHex = "#FB7185",
        accentHex = "#FDA4AF",
        buttonHex = "#E11D48",
        iconHex = "#FFF1F2",
        textPrimaryHex = "#FFF1F2",
        textSecondaryHex = "#FECDD3",
        borderHex = "#9F1239",
        shadowHex = "#0A0204",
        sliderHex = "#FB7185",
        progressBarHex = "#F43F5E",
        selectedTabHex = "#E11D48",
        cornerRadiusDp = 12f,
        borderWidthDp = 1.5f,
        shadowOffsetDp = 2f
    ),
    ELECTRIC_GREEN(
        id = "electric_green",
        displayName = "Electric Green",
        tagline = "Hyper-volt acid lime on stealth jet black",
        category = ThemeCategory.COLOURFUL,
        isDark = true,
        backgroundHex = "#08120A",
        cardHex = "#102014",
        primaryHex = "#22C55E",
        secondaryHex = "#A3E635",
        accentHex = "#84CC16",
        buttonHex = "#22C55E",
        iconHex = "#ECFCCB",
        textPrimaryHex = "#F7FEE7",
        textSecondaryHex = "#BEF264",
        borderHex = "#3F6212",
        shadowHex = "#000000",
        sliderHex = "#A3E635",
        progressBarHex = "#22C55E",
        selectedTabHex = "#22C55E",
        cornerRadiusDp = 8f,
        borderWidthDp = 1.6f,
        shadowOffsetDp = 2f
    ),
    PASTEL_DREAM(
        id = "pastel_dream",
        displayName = "Pastel Dream",
        tagline = "Soft lavender cloud, peach sorbet & mint cream",
        category = ThemeCategory.COLOURFUL,
        isDark = false,
        backgroundHex = "#FAF5FF",
        cardHex = "#FFFFFF",
        primaryHex = "#A855F7",
        secondaryHex = "#F472B6",
        accentHex = "#34D399",
        buttonHex = "#9333EA",
        iconHex = "#3B0764",
        textPrimaryHex = "#2E1065",
        textSecondaryHex = "#6B21A8",
        borderHex = "#DDD6FE",
        shadowHex = "#E9D5FF",
        sliderHex = "#F472B6",
        progressBarHex = "#A855F7",
        selectedTabHex = "#9333EA",
        cornerRadiusDp = 18f,
        borderWidthDp = 1.2f,
        shadowOffsetDp = 1.5f
    ),
    CLASSIC_80S(
        id = "classic_80s",
        displayName = "Classic 80s",
        tagline = "Retro-pop hot pink, electric cyan & sunny yellow",
        category = ThemeCategory.RETRO,
        isDark = false,
        backgroundHex = "#F7F7F7",
        cardHex = "#FFFFFF",
        primaryHex = "#F00078",
        secondaryHex = "#00DDE5",
        accentHex = "#FFD900",
        buttonHex = "#F00078",
        iconHex = "#111111",
        textPrimaryHex = "#111111",
        textSecondaryHex = "#666666",
        borderHex = "#080808",
        shadowHex = "#080808",
        sliderHex = "#F00078",
        progressBarHex = "#00DDE5",
        selectedTabHex = "#F00078",
        cornerRadiusDp = 8f,
        borderWidthDp = 2.2f,
        shadowOffsetDp = 3.5f
    ),
    CUSTOM_THEME(
        id = "custom_theme",
        displayName = "Custom Theme",
        tagline = "Your personalized Theme Studio palette",
        category = ThemeCategory.CUSTOM,
        isDark = false,
        backgroundHex = "#F5EFE2",
        cardHex = "#FFFDF8",
        primaryHex = "#E12626",
        secondaryHex = "#2B6E7D",
        accentHex = "#E8B529",
        buttonHex = "#E12626",
        iconHex = "#111111",
        textPrimaryHex = "#111111",
        textSecondaryHex = "#5A554C",
        borderHex = "#111111",
        shadowHex = "#111111",
        sliderHex = "#E12626",
        progressBarHex = "#E12626",
        selectedTabHex = "#E12626",
        cornerRadiusDp = 6f,
        borderWidthDp = 2f,
        shadowOffsetDp = 3f
    ),
    FROSTED_GLASS(
        id = "frosted_glass",
        displayName = "Frosted Glass",
        tagline = "Luminous mist acrylic glass with cool sapphire edge",
        category = ThemeCategory.PREMIUM,
        isDark = false,
        backgroundHex = "#EBF2FA",
        cardHex = "#F7FBFF",
        primaryHex = "#2563EB",
        secondaryHex = "#06B6D4",
        accentHex = "#38BDF8",
        buttonHex = "#2563EB",
        iconHex = "#0F172A",
        textPrimaryHex = "#0F172A",
        textSecondaryHex = "#475569",
        borderHex = "#93C5FD",
        shadowHex = "#CBD5E1",
        sliderHex = "#2563EB",
        progressBarHex = "#06B6D4",
        selectedTabHex = "#2563EB",
        cornerRadiusDp = 18f,
        borderWidthDp = 1.2f,
        shadowOffsetDp = 1.5f
    ),
    PURE_BLACK(
        id = "pure_black",
        displayName = "Pure Black",
        tagline = "Absolute stark black monochrome obsidian",
        category = ThemeCategory.DARK,
        isDark = true,
        backgroundHex = "#000000",
        cardHex = "#0A0A0A",
        primaryHex = "#FFFFFF",
        secondaryHex = "#A3A3A3",
        accentHex = "#E5E5E5",
        buttonHex = "#FFFFFF",
        iconHex = "#FFFFFF",
        textPrimaryHex = "#FFFFFF",
        textSecondaryHex = "#8E8E93",
        borderHex = "#262626",
        shadowHex = "#000000",
        sliderHex = "#FFFFFF",
        progressBarHex = "#FFFFFF",
        selectedTabHex = "#FFFFFF",
        cornerRadiusDp = 8f,
        borderWidthDp = 1f,
        shadowOffsetDp = 0f
    ),
    SYNTHWAVE(
        id = "synthwave",
        displayName = "Synthwave",
        tagline = "80s sunset laser grid violet & electric magenta",
        category = ThemeCategory.COLOURFUL,
        isDark = true,
        backgroundHex = "#120428",
        cardHex = "#1E0B3B",
        primaryHex = "#FF2A85",
        secondaryHex = "#00F5D4",
        accentHex = "#FF9E00",
        buttonHex = "#FF2A85",
        iconHex = "#FDE047",
        textPrimaryHex = "#FDF4FF",
        textSecondaryHex = "#D8B4FE",
        borderHex = "#FF2A85",
        shadowHex = "#00F5D4",
        sliderHex = "#FF9E00",
        progressBarHex = "#FF2A85",
        selectedTabHex = "#FF2A85",
        cornerRadiusDp = 8f,
        borderWidthDp = 1.8f,
        shadowOffsetDp = 2.5f
    ),
    LAVENDER_DREAM(
        id = "lavender_dream",
        displayName = "Lavender Dream",
        tagline = "Serene twilight lilac silk & periwinkle tones",
        category = ThemeCategory.COLOURFUL,
        isDark = false,
        backgroundHex = "#F3EFFC",
        cardHex = "#FFFFFF",
        primaryHex = "#7C3AED",
        secondaryHex = "#EC4899",
        accentHex = "#A78BFA",
        buttonHex = "#7C3AED",
        iconHex = "#3B0764",
        textPrimaryHex = "#2E1065",
        textSecondaryHex = "#6D28D9",
        borderHex = "#C4B5FD",
        shadowHex = "#DDD6FE",
        sliderHex = "#7C3AED",
        progressBarHex = "#A78BFA",
        selectedTabHex = "#7C3AED",
        cornerRadiusDp = 16f,
        borderWidthDp = 1.2f,
        shadowOffsetDp = 1.5f
    ),
    ARCTIC_BLUE(
        id = "arctic_blue",
        displayName = "Arctic Blue",
        tagline = "Glacial crisp polar ice & cobalt ink precision",
        category = ThemeCategory.COLOURFUL,
        isDark = false,
        backgroundHex = "#E6F4F9",
        cardHex = "#F9FDFF",
        primaryHex = "#0284C7",
        secondaryHex = "#0EA5E9",
        accentHex = "#38BDF8",
        buttonHex = "#0369A1",
        iconHex = "#0C4A6E",
        textPrimaryHex = "#082F49",
        textSecondaryHex = "#0369A1",
        borderHex = "#7DD3FC",
        shadowHex = "#BAE6FD",
        sliderHex = "#0284C7",
        progressBarHex = "#0EA5E9",
        selectedTabHex = "#0369A1",
        cornerRadiusDp = 14f,
        borderWidthDp = 1.2f,
        shadowOffsetDp = 1.5f
    ),
    ROSE_GOLD(
        id = "rose_gold",
        displayName = "Rose Gold",
        tagline = "Warm champagne satin & brushed rose copper",
        category = ThemeCategory.PREMIUM,
        isDark = false,
        backgroundHex = "#FDF2F0",
        cardHex = "#FFF9F8",
        primaryHex = "#B76E79",
        secondaryHex = "#D49A6A",
        accentHex = "#E6B8A2",
        buttonHex = "#B76E79",
        iconHex = "#4A252B",
        textPrimaryHex = "#3A1C21",
        textSecondaryHex = "#7E4B53",
        borderHex = "#E2BEB8",
        shadowHex = "#EDD5D0",
        sliderHex = "#B76E79",
        progressBarHex = "#D49A6A",
        selectedTabHex = "#B76E79",
        cornerRadiusDp = 14f,
        borderWidthDp = 1.2f,
        shadowOffsetDp = 1.5f
    ),
    MONOCHROME(
        id = "monochrome",
        displayName = "Monochrome",
        tagline = "Editorial stark silver & charcoal typographic ink",
        category = ThemeCategory.PREMIUM,
        isDark = false,
        backgroundHex = "#ECECEC",
        cardHex = "#F8F8F8",
        primaryHex = "#181818",
        secondaryHex = "#525252",
        accentHex = "#737373",
        buttonHex = "#181818",
        iconHex = "#181818",
        textPrimaryHex = "#121212",
        textSecondaryHex = "#525252",
        borderHex = "#181818",
        shadowHex = "#262626",
        sliderHex = "#181818",
        progressBarHex = "#404040",
        selectedTabHex = "#181818",
        cornerRadiusDp = 4f,
        borderWidthDp = 1.8f,
        shadowOffsetDp = 2.5f
    ),
    TRANSPARENT_GLASS(
        id = "transparent_glass",
        displayName = "Transparent Glass",
        tagline = "Smoked obsidian crystal with sheer teal highlights",
        category = ThemeCategory.DARK,
        isDark = true,
        backgroundHex = "#0B111A",
        cardHex = "#162231",
        primaryHex = "#5EEAD4",
        secondaryHex = "#93C5FD",
        accentHex = "#2DD4BF",
        buttonHex = "#14B8A6",
        iconHex = "#E2E8F0",
        textPrimaryHex = "#F1F5F9",
        textSecondaryHex = "#94A3B8",
        borderHex = "#475569",
        shadowHex = "#020617",
        sliderHex = "#5EEAD4",
        progressBarHex = "#2DD4BF",
        selectedTabHex = "#14B8A6",
        cornerRadiusDp = 20f,
        borderWidthDp = 1f,
        shadowOffsetDp = 1f
    ),
    DYNAMIC_GRADIENT(
        id = "dynamic_gradient",
        displayName = "Dynamic Gradient",
        tagline = "Deep indigo aura with radiant coral & gold accents",
        category = ThemeCategory.COLOURFUL,
        isDark = true,
        backgroundHex = "#131129",
        cardHex = "#1E1B3F",
        primaryHex = "#F43F5E",
        secondaryHex = "#6366F1",
        accentHex = "#FBBF24",
        buttonHex = "#F43F5E",
        iconHex = "#EEF2FF",
        textPrimaryHex = "#FFFFFF",
        textSecondaryHex = "#C7D2FE",
        borderHex = "#4F46E5",
        shadowHex = "#09081A",
        sliderHex = "#FBBF24",
        progressBarHex = "#F43F5E",
        selectedTabHex = "#6366F1",
        cornerRadiusDp = 16f,
        borderWidthDp = 1.4f,
        shadowOffsetDp = 2f
    ),
    CLASSIC_MUSIC_PLAYER(
        id = "classic_music_player",
        displayName = "Classic Music Player",
        tagline = "Timeless brushed pearl & deep hi-fi navy chrome",
        category = ThemeCategory.RETRO,
        isDark = false,
        backgroundHex = "#DFE4EA",
        cardHex = "#F1F4F8",
        primaryHex = "#1E3A8A",
        secondaryHex = "#3B82F6",
        accentHex = "#F59E0B",
        buttonHex = "#1E3A8A",
        iconHex = "#1E293B",
        textPrimaryHex = "#0F172A",
        textSecondaryHex = "#475569",
        borderHex = "#64748B",
        shadowHex = "#94A3B8",
        sliderHex = "#1E3A8A",
        progressBarHex = "#3B82F6",
        selectedTabHex = "#1E3A8A",
        cornerRadiusDp = 8f,
        borderWidthDp = 1.5f,
        shadowOffsetDp = 2f
    )
}

@Immutable
data class ThemeScheduleSettings(
    val enabled: Boolean = false,
    val dayStartHour: Int = 7,
    val nightStartHour: Int = 19,
    val dayPreset: AppThemePreset = AppThemePreset.KOMI_INDUSTRIAL,
    val nightPreset: AppThemePreset = AppThemePreset.AMOLED_BLACK
) {
    fun resolvePresetForHour(hourOfDay: Int): AppThemePreset {
        val h = hourOfDay.coerceIn(0, 23)
        val isDay = if (dayStartHour < nightStartHour) {
            h in dayStartHour until nightStartHour
        } else {
            h >= dayStartHour || h < nightStartHour
        }
        return if (isDay) dayPreset else nightPreset
    }
}

/**
 * Full 14-color Theme Studio custom theme definition that can be saved, renamed,
 * duplicated, deleted, and applied live.
 */
@Immutable
data class CustomThemeStudioData(
    val id: String = "default_studio",
    val name: String = "My Studio Theme",
    val primaryHex: String = "#E12626",
    val secondaryHex: String = "#2B6E7D",
    val accentHex: String = "#E8B529",
    val backgroundHex: String = "#F5EFE2",
    val cardHex: String = "#FFFDF8",
    val buttonHex: String = "#E12626",
    val iconHex: String = "#111111",
    val textHex: String = "#111111",
    val borderHex: String = "#111111",
    val shadowHex: String = "#111111",
    val sliderHex: String = "#E12626",
    val progressBarHex: String = "#E12626",
    val selectedTabHex: String = "#E12626",
    val navBarHex: String = "",
    val cornerRadiusDp: Float = 6f,
    val borderWidthDp: Float = 2f,
    val shadowOffsetDp: Float = 3f
) {
    fun getSlotHex(slot: ThemeColorSlot): String = when (slot) {
        ThemeColorSlot.PRIMARY -> primaryHex
        ThemeColorSlot.SECONDARY -> secondaryHex
        ThemeColorSlot.ACCENT -> accentHex
        ThemeColorSlot.BACKGROUND -> backgroundHex
        ThemeColorSlot.CARD -> cardHex
        ThemeColorSlot.BUTTON -> buttonHex
        ThemeColorSlot.ICON -> iconHex
        ThemeColorSlot.TEXT -> textHex
        ThemeColorSlot.BORDER -> borderHex
        ThemeColorSlot.SHADOW -> shadowHex
        ThemeColorSlot.SLIDER -> sliderHex
        ThemeColorSlot.PROGRESS_BAR -> progressBarHex
        ThemeColorSlot.SELECTED_TAB -> selectedTabHex
        ThemeColorSlot.NAV_BAR -> navBarHex.ifBlank { cardHex }
    }

    fun withSlotHex(slot: ThemeColorSlot, hex: String): CustomThemeStudioData = when (slot) {
        ThemeColorSlot.PRIMARY -> copy(primaryHex = hex)
        ThemeColorSlot.SECONDARY -> copy(secondaryHex = hex)
        ThemeColorSlot.ACCENT -> copy(accentHex = hex)
        ThemeColorSlot.BACKGROUND -> copy(backgroundHex = hex)
        ThemeColorSlot.CARD -> copy(cardHex = hex)
        ThemeColorSlot.BUTTON -> copy(buttonHex = hex)
        ThemeColorSlot.ICON -> copy(iconHex = hex)
        ThemeColorSlot.TEXT -> copy(textHex = hex)
        ThemeColorSlot.BORDER -> copy(borderHex = hex)
        ThemeColorSlot.SHADOW -> copy(shadowHex = hex)
        ThemeColorSlot.SLIDER -> copy(sliderHex = hex)
        ThemeColorSlot.PROGRESS_BAR -> copy(progressBarHex = hex)
        ThemeColorSlot.SELECTED_TAB -> copy(selectedTabHex = hex)
        ThemeColorSlot.NAV_BAR -> copy(navBarHex = hex)
    }
}

enum class ThemeColorSlot(val label: String, val key: String) {
    PRIMARY("Primary", "primary"),
    SECONDARY("Secondary", "secondary"),
    ACCENT("Accent", "accent"),
    BACKGROUND("Background", "background"),
    CARD("Card", "card"),
    BUTTON("Button", "button"),
    ICON("Icon", "icon"),
    TEXT("Text", "text"),
    BORDER("Border", "border"),
    SHADOW("Shadow", "shadow"),
    SLIDER("Slider", "slider"),
    PROGRESS_BAR("Progress Bar", "progress_bar"),
    SELECTED_TAB("Selected Tab", "selected_tab"),
    NAV_BAR("Nav Bar", "nav_bar")
}

// ── Font Studio Customization (22 Locally Bundled Fonts) ───────────────────

enum class FontCategory(val displayName: String) {
    MODERN("Modern"),
    EDITORIAL("Editorial"),
    MINIMAL("Minimal"),
    TECHNICAL_FUTURISTIC("Futuristic"),
    RETRO_CLASSIC("Retro")
}

enum class SoniqFontFamily(
    val displayName: String,
    val category: FontCategory,
    val previewLine: String
) {
    // Modern
    INTER("Inter", FontCategory.MODERN, "Crisp studio clarity for 120Hz lists"),
    ROBOTO("Roboto", FontCategory.MODERN, "Clean Android-native geometric precision"),
    POPPINS("Poppins", FontCategory.MODERN, "Friendly rounded modern warmth"),
    MONTSERRAT("Montserrat", FontCategory.MODERN, "Bold urban poster headline energy"),
    NUNITO_SANS("Nunito Sans", FontCategory.MODERN, "Balanced humanist warmth for lyrics"),
    MANROPE("Manrope", FontCategory.MODERN, "Sharp modern neo-grotesk audio UI"),
    DM_SANS("DM Sans", FontCategory.MODERN, "Low-contrast clean Swiss tech clarity"),
    // Editorial
    PLAYFAIR_DISPLAY("Playfair Display", FontCategory.EDITORIAL, "High-contrast classic vinyl editorial"),
    LORA("Lora", FontCategory.EDITORIAL, "Contemporary serif with poetic flow"),
    MERRIWEATHER("Merriweather", FontCategory.EDITORIAL, "Rich screen-optimized reading serif"),
    DM_SERIF_DISPLAY("DM Serif Display", FontCategory.EDITORIAL, "Dramatic magazine cover headings"),
    // Minimal
    OUTFIT("Outfit", FontCategory.MINIMAL, "Sleek geometric minimal display"),
    URBANIST("Urbanist", FontCategory.MINIMAL, "Airy low-contrast minimalist sans"),
    PLUS_JAKARTA_SANS("Plus Jakarta Sans", FontCategory.MINIMAL, "Fresh modern editorial minimalism"),
    RUBIK("Rubik", FontCategory.MINIMAL, "Soft-cornered minimal UI harmony"),
    NUNITO("Nunito", FontCategory.MINIMAL, "Warm rounded friendly audio labels"),
    // Technical / Futuristic
    SPACE_GROTESK("Space Grotesk", FontCategory.TECHNICAL_FUTURISTIC, "Proportional neo-grotesk synth display"),
    ORBITRON("Orbitron", FontCategory.TECHNICAL_FUTURISTIC, "Sci-fi digital deck instrumentation"),
    RAJDHANI("Rajdhani", FontCategory.TECHNICAL_FUTURISTIC, "Squared technical motorsport precision"),
    EXO_2("Exo 2", FontCategory.TECHNICAL_FUTURISTIC, "Aerodynamic futuristic audio console"),
    // Retro / Classic
    OSWALD("Oswald", FontCategory.RETRO_CLASSIC, "KOMI retro-industrial condensed display"),
    ROBOTO_CONDENSED("Roboto Condensed", FontCategory.RETRO_CLASSIC, "Tight retro-print high-density tracks"),
    SPACE_MONO("Space Mono", FontCategory.RETRO_CLASSIC, "Fixed-width studio rack telemetry"),
    SYSTEM_DEFAULT("System Default", FontCategory.MINIMAL, "Device system default sans-serif")
}

enum class FontWeightPreset(val displayName: String, val weightValue: Int) {
    LIGHT("Light", 300),
    REGULAR("Regular", 400),
    MEDIUM("Medium", 500),
    SEMI_BOLD("SemiBold", 600),
    BOLD("Bold", 700),
    EXTRA_BOLD("ExtraBold", 800)
}

enum class FontRoleTarget(val displayName: String) {
    APP_WIDE("App-Wide"),
    HEADINGS("Headings"),
    SONG_TITLES("Song Titles"),
    ARTIST_NAMES("Artist Names"),
    ALBUM_NAMES("Album Names"),
    BUTTONS("Buttons"),
    SETTINGS("Settings"),
    PLAYER("Player"),
    LYRICS("Lyrics"),
    NAVIGATION("Navigation")
}

@Immutable
data class FontStudioSettings(
    val useCustomStudioFonts: Boolean = false,
    val appWideFont: SoniqFontFamily = SoniqFontFamily.ROBOTO_CONDENSED,
    val headingFont: SoniqFontFamily = SoniqFontFamily.OSWALD,
    val songTitleFont: SoniqFontFamily = SoniqFontFamily.ROBOTO_CONDENSED,
    val artistFont: SoniqFontFamily = SoniqFontFamily.ROBOTO_CONDENSED,
    val albumNameFont: SoniqFontFamily = SoniqFontFamily.ROBOTO_CONDENSED,
    val buttonFont: SoniqFontFamily = SoniqFontFamily.OSWALD,
    val settingsFont: SoniqFontFamily = SoniqFontFamily.ROBOTO_CONDENSED,
    val playerFont: SoniqFontFamily = SoniqFontFamily.OSWALD,
    val lyricsFont: SoniqFontFamily = SoniqFontFamily.ROBOTO_CONDENSED,
    val navigationFont: SoniqFontFamily = SoniqFontFamily.ROBOTO_CONDENSED,
    val fontSizeScale: Float = 1.0f,
    val fontWeight: FontWeightPreset = FontWeightPreset.BOLD,
    val letterSpacingSp: Float = 0.0f,
    val lineHeightMultiplier: Float = 1.25f,
    val italicEnabled: Boolean = false
) {
    fun getFontForRole(role: FontRoleTarget): SoniqFontFamily = when (role) {
        FontRoleTarget.APP_WIDE -> appWideFont
        FontRoleTarget.HEADINGS -> headingFont
        FontRoleTarget.SONG_TITLES -> songTitleFont
        FontRoleTarget.ARTIST_NAMES -> artistFont
        FontRoleTarget.ALBUM_NAMES -> albumNameFont
        FontRoleTarget.BUTTONS -> buttonFont
        FontRoleTarget.SETTINGS -> settingsFont
        FontRoleTarget.PLAYER -> playerFont
        FontRoleTarget.LYRICS -> lyricsFont
        FontRoleTarget.NAVIGATION -> navigationFont
    }

    fun withFontForRole(role: FontRoleTarget, font: SoniqFontFamily): FontStudioSettings = when (role) {
        FontRoleTarget.APP_WIDE -> copy(
            useCustomStudioFonts = true,
            appWideFont = font
        )
        FontRoleTarget.HEADINGS -> copy(useCustomStudioFonts = true, headingFont = font)
        FontRoleTarget.SONG_TITLES -> copy(useCustomStudioFonts = true, songTitleFont = font)
        FontRoleTarget.ARTIST_NAMES -> copy(useCustomStudioFonts = true, artistFont = font)
        FontRoleTarget.ALBUM_NAMES -> copy(useCustomStudioFonts = true, albumNameFont = font)
        FontRoleTarget.BUTTONS -> copy(useCustomStudioFonts = true, buttonFont = font)
        FontRoleTarget.SETTINGS -> copy(useCustomStudioFonts = true, settingsFont = font)
        FontRoleTarget.PLAYER -> copy(useCustomStudioFonts = true, playerFont = font)
        FontRoleTarget.LYRICS -> copy(useCustomStudioFonts = true, lyricsFont = font)
        FontRoleTarget.NAVIGATION -> copy(useCustomStudioFonts = true, navigationFont = font)
    }

    fun applyFontToAll(font: SoniqFontFamily): FontStudioSettings = copy(
        useCustomStudioFonts = true,
        appWideFont = font,
        headingFont = font,
        songTitleFont = font,
        artistFont = font,
        albumNameFont = font,
        buttonFont = font,
        settingsFont = font,
        playerFont = font,
        lyricsFont = font,
        navigationFont = font
    )
}

// ── Home Screen Customization ──────────────────────────────────────────────

enum class HomeSectionId(val displayName: String, val shortTag: String) {
    RECENTLY_PLAYED("Recently Played", "RECENT"),
    RECENTLY_ADDED("Recently Added", "NEW"),
    FAVOURITE_SONGS("Favourite Songs", "FAVS"),
    ALBUMS("Albums", "ALBUMS"),
    ARTISTS("Artists", "ARTISTS"),
    PLAYLISTS("Playlists", "LISTS"),
    RECOMMENDED_LOCAL("Recommended Local Songs", "PICKS"),
    ALL_SONGS("All Songs Feed", "ALL")
}

enum class HomeLayoutMode(val displayName: String) {
    LIST("List View"),
    GRID("Grid View")
}

enum class SongCardStyle(val displayName: String) {
    NEO_BRUTAL("Neo-Brutal Box"),
    COMPACT_MINIMAL("Compact Minimal"),
    ELEVATED_ROUNDED("Rounded Soft"),
    OUTLINED_FLAT("Flat Outlined")
}

@Immutable
data class HomeCustomizationSettings(
    val sectionOrder: List<HomeSectionId> = listOf(
        HomeSectionId.RECENTLY_PLAYED,
        HomeSectionId.RECENTLY_ADDED,
        HomeSectionId.FAVOURITE_SONGS,
        HomeSectionId.ALBUMS,
        HomeSectionId.ARTISTS,
        HomeSectionId.PLAYLISTS,
        HomeSectionId.RECOMMENDED_LOCAL,
        HomeSectionId.ALL_SONGS
    ),
    val showRecentlyPlayed: Boolean = false,
    val showRecentlyAdded: Boolean = false,
    val showFavouriteSongs: Boolean = false,
    val showAlbums: Boolean = false,
    val showArtists: Boolean = false,
    val showPlaylists: Boolean = false,
    val showRecommendedLocal: Boolean = false,
    val showAllSongs: Boolean = true,
    val layoutMode: HomeLayoutMode = HomeLayoutMode.LIST,
    val gridColumns: Int = 2,
    val songCardStyle: SongCardStyle = SongCardStyle.NEO_BRUTAL,
    val artworkSizeDp: Int = 46,
    val sectionSpacingDp: Int = 10,
    val customSectionTitles: Map<HomeSectionId, String> = emptyMap(),
    val compactMode: Boolean = false,
    val cardCornerRadiusDp: Int = -1
) {
    fun getSectionTitle(section: HomeSectionId): String =
        customSectionTitles[section]?.takeIf { it.isNotBlank() } ?: section.displayName.uppercase()

    fun isSectionVisible(section: HomeSectionId): Boolean = when (section) {
        HomeSectionId.RECENTLY_PLAYED -> showRecentlyPlayed
        HomeSectionId.RECENTLY_ADDED -> showRecentlyAdded
        HomeSectionId.FAVOURITE_SONGS -> showFavouriteSongs
        HomeSectionId.ALBUMS -> showAlbums
        HomeSectionId.ARTISTS -> showArtists
        HomeSectionId.PLAYLISTS -> showPlaylists
        HomeSectionId.RECOMMENDED_LOCAL -> showRecommendedLocal
        HomeSectionId.ALL_SONGS -> showAllSongs
    }

    fun withSectionVisibility(section: HomeSectionId, visible: Boolean): HomeCustomizationSettings = when (section) {
        HomeSectionId.RECENTLY_PLAYED -> copy(showRecentlyPlayed = visible)
        HomeSectionId.RECENTLY_ADDED -> copy(showRecentlyAdded = visible)
        HomeSectionId.FAVOURITE_SONGS -> copy(showFavouriteSongs = visible)
        HomeSectionId.ALBUMS -> copy(showAlbums = visible)
        HomeSectionId.ARTISTS -> copy(showArtists = visible)
        HomeSectionId.PLAYLISTS -> copy(showPlaylists = visible)
        HomeSectionId.RECOMMENDED_LOCAL -> copy(showRecommendedLocal = visible)
        HomeSectionId.ALL_SONGS -> copy(showAllSongs = visible)
    }
}

// ── Music Player Customization ─────────────────────────────────────────────

enum class FullPlayerLayoutStyle(val displayName: String, val subtitle: String) {
    KOMI_CLASSIC("KOMI Classic", "Bold framed cover, pill title & 5-button deck"),
    APPLE_MINIMAL("Apple Minimal", "Clean spacious artwork & left-aligned title"),
    SPOTIFY_IMMERSIVE("Spotify Immersive", "Large edge-to-edge cover with bold controls"),
    VINYL_STUDIO("Vinyl Studio", "Centered spinning vinyl disc & studio meter"),
    COMPACT_CARD("Compact Card", "High-density controls with quick actions up front"),
    FULLSCREEN_LYRICS("Lyrics First", "Opens directly into synchronized lyrics view"),
    FULL_ARTWORK("Full Artwork", "Expansive full-bleed album cover with overlay deck"),
    LIQUID_GLASS("Liquid Glass Player", "Translucent frosted deck over dynamic backdrop"),
    RETRO_PLAYER("Retro Cassette", "Analog hardware chassis with VU deck & boxy keys"),
    CUSTOM_PLAYER("Custom Layout", "Adaptive layout honoring every custom slider")
}

enum class PlayerControlPosition(val displayName: String) {
    STANDARD_BOTTOM("Bottom Deck"),
    SPLIT_MID("Split Middle"),
    COMPACT_TOP("Controls First")
}

enum class PlayerBackgroundStyle(val displayName: String) {
    SOLID_THEME("Theme Solid"),
    ARTWORK_GRADIENT("Dynamic Gradient"),
    AMBIENT_GLOW("Ambient Glow"),
    AMOLED_PURE("Pure AMOLED Black")
}

enum class PlayerButtonShape(val displayName: String, val cornerDp: Float, val isCircle: Boolean = false) {
    RECTANGULAR("Sharp Box", 4f),
    ROUNDED_SQUARE("Rounded", 14f),
    CIRCLE("Circle", 99f, isCircle = true),
    PILL("Wide Pill", 28f)
}

enum class ProgressBarStyle(val displayName: String) {
    NEO_BRUTAL_BLOCK("Industrial Block"),
    SLIM_PILL("Slim Modern Pill"),
    WAVEFORM_BARS("Acoustic Waveform"),
    ROUNDED_CAPSULE("Thick Capsule")
}

enum class PlaybackControlArrangement(val displayName: String) {
    CLASSIC_5_BTN("Classic 5-Button"),
    CENTERED_3_BTN("Minimal 3-Button"),
    COMPACT_SPLIT("Split Deck")
}

@Immutable
data class PlayerCustomizationSettings(
    val layoutStyle: FullPlayerLayoutStyle = FullPlayerLayoutStyle.KOMI_CLASSIC,
    val artworkSizeFraction: Float = 0.68f,
    val artworkCornerRadiusDp: Int = 5,
    val backgroundStyle: PlayerBackgroundStyle = PlayerBackgroundStyle.SOLID_THEME,
    val buttonShape: PlayerButtonShape = PlayerButtonShape.RECTANGULAR,
    val buttonColorHex: String = "",
    val progressBarStyle: ProgressBarStyle = ProgressBarStyle.NEO_BRUTAL_BLOCK,
    val controlArrangement: PlaybackControlArrangement = PlaybackControlArrangement.CLASSIC_5_BTN,
    val controlPosition: PlayerControlPosition = PlayerControlPosition.STANDARD_BOTTOM,
    val titleFontSizeSp: Float = 18f,
    val titleBold: Boolean = true,
    val artistFontSizeSp: Float = 15f,
    val miniPlayerHeightDp: Int = 58,
    val miniPlayerArtworkSizeDp: Int = 40,
    val playerAnimationsEnabled: Boolean = true,
    val showAlbumInfo: Boolean = true,
    val showQualityBadge: Boolean = true,
    val centerTrackInfo: Boolean = true
)

// ── Lyrics Extended Customization ──────────────────────────────────────────

enum class LyricsFontFamily(val displayName: String) {
    SYSTEM_SANS("System Sans"),
    OSWALD("Oswald Condensed"),
    ROBOTO_CONDENSED("Roboto Condensed"),
    SPACE_GROTESK("Space Grotesk"),
    SPACE_MONO("Space Mono"),
    PLAYFAIR_SERIF("Playfair Serif"),
    PLUS_JAKARTA("Plus Jakarta Sans")
}

enum class LyricsBackgroundStyle(val displayName: String) {
    THEME_SOLID("Theme Canvas"),
    SOFT_TINT("Accent Tint"),
    DARK_CINEMA("Dark Cinema"),
    GLASS_CARD("Frosted Card")
}

enum class LyricsAnimationStyle(val displayName: String) {
    SMOOTH_SPRING("Smooth Spring"),
    FADE_ONLY("Gentle Fade"),
    SCALE_POP("Dynamic Scale"),
    INSTANT("Instant Snap")
}

// ── Navigation Customization ───────────────────────────────────────────────

enum class NavigationLayoutMode(val displayName: String, val subtitle: String) {
    BOTTOM_FLOATING("Floating Bar", "Elevated framed bottom bar"),
    BOTTOM_DOCKED("Docked Bar", "Edge-to-edge solid bottom bar"),
    BOTTOM_MINIMAL("Minimal Icons", "Clean icon-only bottom strip"),
    TOP_TABS("Top Tab Strip", "Navigation pinned under status bar"),
    SIDE_RAIL("Side Rail", "Vertical rail on the left edge")
}

enum class NavIconPack(val displayName: String) {
    DEFAULT_FILLED("Classic Filled"),
    OUTLINED_CLEAN("Clean Outlined"),
    ROUNDED_STUDIO("Studio Rounded"),
    MINIMAL_DOT("Minimalist Dot")
}

enum class NavAnimationStyle(val displayName: String) {
    SPRING_SCALE("Spring Pop"),
    SMOOTH_SLIDE("Smooth Slide"),
    SOFT_FADE("Gentle Fade"),
    INSTANT("None")
}

@Immutable
data class NavigationCustomizationSettings(
    val layoutMode: NavigationLayoutMode = NavigationLayoutMode.BOTTOM_FLOATING,
    val iconPack: NavIconPack = NavIconPack.DEFAULT_FILLED,
    val customLabels: Map<String, String> = emptyMap(),
    val selectedIconColorHex: String = "",
    val unselectedIconColorHex: String = "",
    val navBarBgHex: String = "",
    val selectedTabBgHex: String = "",
    val showLabels: Boolean = true,
    val navBarHeightDp: Int = 64,
    val compactMode: Boolean = false,
    val navAnimationStyle: NavAnimationStyle = NavAnimationStyle.SPRING_SCALE
)

// ── Icon & App Personalization ─────────────────────────────────────────────

enum class AppIconStyleOption(val displayName: String) {
    FILLED("Filled"),
    OUTLINED("Outlined"),
    TWO_TONE("Bold Accent")
}

enum class PlayerIconPack(val displayName: String) {
    CLASSIC("Classic"),
    ROUNDED("Soft Rounded"),
    SHARP_INDUSTRIAL("Sharp Studio")
}

@Immutable
data class IconCustomizationSettings(
    val iconStyle: AppIconStyleOption = AppIconStyleOption.FILLED,
    val playerIconPack: PlayerIconPack = PlayerIconPack.CLASSIC,
    val iconSizeScale: Float = 1.0f,
    val accentHexOverride: String = ""
)

// ── Granular Animations ────────────────────────────────────────────────────

@Immutable
data class GranularAnimationSettings(
    val smoothTransitions: Boolean = true,
    val albumArtworkAnimations: Boolean = true,
    val playerTransitions: Boolean = true,
    val lyricsAnimations: Boolean = true,
    val buttonAnimations: Boolean = true,
    val screenOpeningAnimations: Boolean = true,
    val miniPlayerExpansionAnimations: Boolean = true
)

// ── Display & Interface Scaling ────────────────────────────────────────────

enum class InterfaceScaleMode(val displayName: String, val scaleMultiplier: Float, val subtitle: String) {
    COMPACT("Compact", 0.90f, "Fit more tracks and controls on screen"),
    STANDARD("Standard", 1.00f, "Balanced SONIQ default proportions"),
    LARGE("Large", 1.12f, "Bigger text and easier touch targets")
}

@Immutable
data class DisplayCustomizationSettings(
    val fontScale: Float = 1.0f,
    val densityScale: Float = 1.0f,
    val interfaceScaleMode: InterfaceScaleMode = InterfaceScaleMode.STANDARD,
    val reducedMotion: Boolean = false,
    val batteryFriendlyMode: Boolean = false
)

// ── Visualizer, Gesture & Advanced Playback Customization ──────────────────

enum class VisualizerPosition(val displayName: String) {
    PLAYER_CARD_BOTTOM("Under Artwork"),
    ARTWORK_OVERLAY("Artwork Overlay"),
    PLAYER_BACKGROUND("Full Backdrop"),
    HIDDEN("Off")
}

@Immutable
data class VisualizerCustomizationSettings(
    val enabled: Boolean = true,
    val position: VisualizerPosition = VisualizerPosition.PLAYER_CARD_BOTTOM,
    val primaryColorHex: String = "",
    val secondaryColorHex: String = "",
    val animationSpeed: Float = 1.0f,
    val barSizeDp: Float = 4.0f,
    val sensitivity: Float = 1.0f,
    val backgroundAlpha: Float = 0.16f
)

enum class GestureAction(val displayName: String) {
    NEXT_TRACK("Next Song"),
    PREVIOUS_TRACK("Previous Song"),
    TOGGLE_PLAY_PAUSE("Play / Pause"),
    TOGGLE_FAVORITE("Favourite / Like"),
    SHOW_TRACK_INFO("Song Info"),
    MINIMIZE_PLAYER("Minimize Player"),
    OPEN_LYRICS("Open Lyrics"),
    OPEN_QUEUE("Open Queue"),
    DISABLED("Disabled")
}

@Immutable
data class GestureCustomizationSettings(
    val gesturesEnabled: Boolean = true,
    val swipeLeftAction: GestureAction = GestureAction.NEXT_TRACK,
    val swipeRightAction: GestureAction = GestureAction.PREVIOUS_TRACK,
    val doubleTapArtworkAction: GestureAction = GestureAction.TOGGLE_PLAY_PAUSE,
    val longPressArtworkAction: GestureAction = GestureAction.TOGGLE_FAVORITE,
    val swipeDownAction: GestureAction = GestureAction.MINIMIZE_PLAYER,
    val swipeUpAction: GestureAction = GestureAction.OPEN_LYRICS
)

enum class ShuffleBehaviour(val displayName: String, val subtitle: String) {
    STANDARD("Standard Shuffle", "Full uniform randomization across queue"),
    SMART_AVOID_RECENT("Smart Anti-Repeat", "Avoids recently played songs"),
    ALBUM_GROUPED("Album Shuffle", "Shuffles full albums while keeping track order")
}

enum class RepeatBehaviour(val displayName: String, val subtitle: String) {
    STANDARD_CYCLE("Standard Cycle", "Cycles Off → Repeat All → Repeat One"),
    STOP_AFTER_QUEUE("Stop After Queue", "Always pauses cleanly at end of list"),
    SINGLE_TRACK_LOCK("Repeat Track Default", "Defaults new queues to Repeat One")
}

@Immutable
data class AdvancedPlaybackSettings(
    val fadeInMs: Int = 350,
    val fadeOutMs: Int = 350,
    val resumePlaybackPosition: Boolean = true,
    val lastPlayedTrackId: String = "",
    val lastPlaybackPositionMs: Long = 0L,
    val autoPlayOnHeadphones: Boolean = false,
    val pauseOnHeadphonesDisconnect: Boolean = true,
    val bluetoothAutoPlay: Boolean = false,
    val bluetoothShowTrackMeta: Boolean = true,
    val shuffleBehaviour: ShuffleBehaviour = ShuffleBehaviour.STANDARD,
    val repeatBehaviour: RepeatBehaviour = RepeatBehaviour.STANDARD_CYCLE,
    val sleepTimerDefaultMinutes: Int = 30,
    val sleepTimerFadeOut: Boolean = true
)

// ── Customization Profiles ─────────────────────────────────────────────────

@Immutable
data class CustomizationProfile(
    val id: String,
    val name: String,
    val createdAtMs: Long,
    val snapshotJson: String
)

/**
 * Curated Theme Studio quick-start palettes for instant one-tap color harmony.
 */
@Immutable
data class StudioColorPalettePreset(
    val name: String,
    val previewColors: List<Color>,
    val studioData: CustomThemeStudioData
)

val CURATED_STUDIO_PALETTES: List<StudioColorPalettePreset> = listOf(
    StudioColorPalettePreset(
        name = "KOMI Crimson",
        previewColors = listOf(Color(0xFFF5EFE2), Color(0xFFE12626), Color(0xFFE8B529), Color(0xFF2B6E7D)),
        studioData = CustomThemeStudioData(name = "KOMI Crimson")
    ),
    StudioColorPalettePreset(
        name = "Tokyo Neon",
        previewColors = listOf(Color(0xFF0A0817), Color(0xFFFF007F), Color(0xFF00F0FF), Color(0xFFFCEE09)),
        studioData = CustomThemeStudioData(
            name = "Tokyo Neon",
            primaryHex = "#FF007F", secondaryHex = "#00F0FF", accentHex = "#FCEE09",
            backgroundHex = "#0A0817", cardHex = "#16132E", buttonHex = "#FF007F",
            iconHex = "#00F0FF", textHex = "#FFFFFF", borderHex = "#00F0FF",
            shadowHex = "#FF007F", sliderHex = "#FCEE09", progressBarHex = "#00F0FF",
            selectedTabHex = "#FF007F", cornerRadiusDp = 6f, borderWidthDp = 2f, shadowOffsetDp = 3f
        )
    ),
    StudioColorPalettePreset(
        name = "Nordic Frost",
        previewColors = listOf(Color(0xFF0F172A), Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFFE2E8F0)),
        studioData = CustomThemeStudioData(
            name = "Nordic Frost",
            primaryHex = "#38BDF8", secondaryHex = "#818CF8", accentHex = "#22D3EE",
            backgroundHex = "#0F172A", cardHex = "#1E293B", buttonHex = "#0284C7",
            iconHex = "#E2E8F0", textHex = "#F8FAFC", borderHex = "#334155",
            shadowHex = "#020617", sliderHex = "#38BDF8", progressBarHex = "#22D3EE",
            selectedTabHex = "#0284C7", cornerRadiusDp = 14f, borderWidthDp = 1.2f, shadowOffsetDp = 1f
        )
    ),
    StudioColorPalettePreset(
        name = "Matcha Studio",
        previewColors = listOf(Color(0xFFF4F7F0), Color(0xFF3F6212), Color(0xFF65A30D), Color(0xFF1A2E05)),
        studioData = CustomThemeStudioData(
            name = "Matcha Studio",
            primaryHex = "#3F6212", secondaryHex = "#65A30D", accentHex = "#D9F99D",
            backgroundHex = "#F4F7F0", cardHex = "#FFFFFF", buttonHex = "#3F6212",
            iconHex = "#1A2E05", textHex = "#1A2E05", borderHex = "#3F6212",
            shadowHex = "#1A2E05", sliderHex = "#65A30D", progressBarHex = "#3F6212",
            selectedTabHex = "#3F6212", cornerRadiusDp = 12f, borderWidthDp = 1.6f, shadowOffsetDp = 2f
        )
    ),
    StudioColorPalettePreset(
        name = "Amber Vinyl",
        previewColors = listOf(Color(0xFF1A1410), Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFFFEF3C7)),
        studioData = CustomThemeStudioData(
            name = "Amber Vinyl",
            primaryHex = "#F59E0B", secondaryHex = "#EF4444", accentHex = "#FBBF24",
            backgroundHex = "#1A1410", cardHex = "#292019", buttonHex = "#F59E0B",
            iconHex = "#FEF3C7", textHex = "#FFFBEB", borderHex = "#D97706",
            shadowHex = "#000000", sliderHex = "#F59E0B", progressBarHex = "#EF4444",
            selectedTabHex = "#F59E0B", cornerRadiusDp = 8f, borderWidthDp = 1.8f, shadowOffsetDp = 2.5f
        )
    ),
    StudioColorPalettePreset(
        name = "Royal Violet",
        previewColors = listOf(Color(0xFF0E061C), Color(0xFFA855F7), Color(0xFFEC4899), Color(0xFFF3E8FF)),
        studioData = CustomThemeStudioData(
            name = "Royal Violet",
            primaryHex = "#A855F7", secondaryHex = "#EC4899", accentHex = "#C084FC",
            backgroundHex = "#0E061C", cardHex = "#1B0D33", buttonHex = "#9333EA",
            iconHex = "#F3E8FF", textHex = "#FAF5FF", borderHex = "#7E22CE",
            shadowHex = "#05010D", sliderHex = "#EC4899", progressBarHex = "#A855F7",
            selectedTabHex = "#9333EA", cornerRadiusDp = 14f, borderWidthDp = 1.5f, shadowOffsetDp = 2f
        )
    )
)
