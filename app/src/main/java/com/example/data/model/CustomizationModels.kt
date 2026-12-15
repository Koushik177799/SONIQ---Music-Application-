package com.example.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * 15 distinct full-app visual themes transforming surfaces, radii, borders, shadows,
 * sliders, progress bars, tabs, and accent tokens across all of SONIQ.
 */
enum class AppThemePreset(
    val id: String,
    val displayName: String,
    val tagline: String,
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
        displayName = "KOMI Industrial",
        tagline = "Warm cream & crimson retro-industrial",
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
    AMOLED_BLACK(
        id = "amoled_black",
        displayName = "AMOLED Black",
        tagline = "True #000000 OLED pitch black battery saver",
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
    CLASSIC_RETRO(
        id = "classic_retro",
        displayName = "Classic Retro",
        tagline = "Warm analog cassette amber & olive studio",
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
    NEON_CYBERPUNK(
        id = "neon_cyberpunk",
        displayName = "Neon Cyberpunk",
        tagline = "High-voltage cyber yellow & hot magenta dark",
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
        displayName = "Sunset",
        tagline = "Golden hour coral, amber & dusk plum warmth",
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
        displayName = "Ocean",
        tagline = "Deep abyssal teal & sunlit seafoam accents",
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
    CLASSIC_80S(
        id = "classic_80s",
        displayName = "Classic 80s",
        tagline = "Retro-pop hot pink, electric cyan & sunny yellow",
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
    )
}

/**
 * Full 13-color Theme Studio custom theme definition that can be saved, renamed,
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
    SELECTED_TAB("Selected Tab", "selected_tab")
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
    val sectionSpacingDp: Int = 10
) {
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
    FULLSCREEN_LYRICS("Lyrics First", "Opens directly into synchronized lyrics view")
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
    val titleFontSizeSp: Float = 18f,
    val titleBold: Boolean = true,
    val artistFontSizeSp: Float = 15f,
    val miniPlayerHeightDp: Int = 58,
    val miniPlayerArtworkSizeDp: Int = 40,
    val playerAnimationsEnabled: Boolean = true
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

@Immutable
data class NavigationCustomizationSettings(
    val layoutMode: NavigationLayoutMode = NavigationLayoutMode.BOTTOM_FLOATING,
    val iconPack: NavIconPack = NavIconPack.DEFAULT_FILLED,
    val customLabels: Map<String, String> = emptyMap(),
    val selectedIconColorHex: String = "",
    val unselectedIconColorHex: String = "",
    val navBarBgHex: String = "",
    val selectedTabBgHex: String = "",
    val showLabels: Boolean = true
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
