package com.example.data.model

import com.example.ui.theme.AccentColorTheme
import com.example.ui.theme.BackgroundThemeMode

enum class LyricsFontWeight(val displayName: String) {
    EXTRA_LIGHT("Extra Light"),
    LIGHT("Light"),
    NORMAL("Regular / Normal"),
    MEDIUM("Medium"),
    SEMI_BOLD("Semi Bold"),
    BOLD("Bold"),
    EXTRA_BOLD("Extra Bold")
}

enum class LyricsAlignment(val displayName: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

enum class LyricsHighlightColor(val displayName: String, val colorHex: Long) {
    ELECTRIC_BLUE("Electric Blue", 0xFF00D2FF),
    CYAN_GLOW("Cyan Neon", 0xFF00E5FF),
    AZURE_SKY("Azure Sky", 0xFF38BDF8),
    NEON_PURPLE("Neon Violet", 0xFFA855F7),
    EMERALD_MINT("Emerald Mint", 0xFF10B981),
    CORAL_GOLD("Golden Amber", 0xFFF59E0B),
    PURE_WHITE("Pure White", 0xFFFFFFFF)
}

data class LyricsCustomizationSettings(
    val fontWeight: LyricsFontWeight = LyricsFontWeight.BOLD,
    val fontSizeSp: Float = 24f,
    val lineSpacingFactor: Float = 1.35f,
    val letterSpacingSp: Float = 0.5f,
    val alignment: LyricsAlignment = LyricsAlignment.LEFT,
    val textOpacity: Float = 0.95f,
    val highlightColor: LyricsHighlightColor = LyricsHighlightColor.ELECTRIC_BLUE,
    val glowIntensity: Float = 0.85f,
    val inactiveBlurDp: Float = 1.8f,
    val isWordByWordKaraokeEnabled: Boolean = true,
    val showTranslation: Boolean = false,
    val selectedLanguage: String = "Original"
)

enum class EqualizerBandsMode(val displayName: String, val bandCount: Int) {
    BANDS_5("5 Bands", 5),
    BANDS_10("10 Bands", 10),
    BANDS_20("20 Bands", 20)
}

enum class ArtworkStyle(val displayName: String) {
    FLOATING_GLASS("Liquid Glass 3D"),
    ROUNDED("iOS Smooth (16dp)"),
    VINYL("Spinning Vinyl"),
    CIRCLE("Circular Disc")
}

enum class PlayerLayout(val displayName: String) {
    CLASSIC_PLAYER("Classic Player"),
    FULLSCREEN_LYRICS("Full-Screen Lyrics Player")
}

enum class NavigationBarStyle(val displayName: String) {
    FLOATING_PILL("Floating Glass Pill"),
    DOCKED_CAPSULE("Docked Edge Capsule")
}

enum class CustomAppIcon(val displayName: String, val colorHex: Long) {
    ORIGINAL_SONIQ("Original SONIQ", 0xFF00D2FF),
    AMOLED_BLACK("AMOLED Black", 0xFF000000),
    PURE_WHITE("Pure White", 0xFFFFFFFF),
    ELECTRIC_BLUE("Electric Blue", 0xFF0070F3),
    PURPLE_NEON("Purple Neon", 0xFFA855F7),
    RED_EDITION("Red Edition", 0xFFEF4444),
    MINIMAL_WHITE("Minimal White", 0xFFF8FAFC),
    MINIMAL_BLACK("Minimal Black", 0xFF18181B),
    GRADIENT_EDITION("Gradient Edition", 0xFFFF007A),
    BRUTALIST_EDITION("Brutalist Edition", 0xFFFACC15)
}

enum class VisualizerType(val displayName: String) {
    SPECTRUM_BARS("Liquid Glass Bars"),
    SOUND_WAVE("Fluid Refraction Wave"),
    CIRCULAR_PULSE("Ambient Sonic Rings"),
    GLOWING_ORB("Luminescent Aura")
}

data class AudioTelemetry(
    val sampleRateHz: Int = 48000,
    val bitDepth: Int = 24,
    val format: String = "FLAC",
    val bitrateKbps: Int = 920,
    val channels: String = "Stereo (2.0)"
)

enum class UiInterfaceStyle(val displayName: String, val subtitle: String) {
    IOS_26("iOS 26", "Liquid Glass, specular rims & Dynamic Island"),
    MATERIAL_3("Material 3", "Tonal surfaces, expressive squircles & M3 bar")
}

data class PlayerSettings(
    val uiInterfaceStyle: UiInterfaceStyle = UiInterfaceStyle.IOS_26,
    val bgTheme: BackgroundThemeMode = BackgroundThemeMode.AMOLED_BLACK,
    val accentTheme: AccentColorTheme = AccentColorTheme.ELECTRIC_BLUE,
    val customAccentHex: String = "#00D2FF",
    val customBgHex: String = "#05070E",
    val appIcon: CustomAppIcon = CustomAppIcon.ORIGINAL_SONIQ,
    val crossfadeSeconds: Int = 3,
    val isGaplessEnabled: Boolean = true,
    val isVolumeNormalizationEnabled: Boolean = true,
    val isReplayGainEnabled: Boolean = true,
    val stereoBalance: Float = 0.0f, // -1.0f (left) to 1.0f (right)
    val preampGainDb: Float = 0.0f, // -6dB to +6dB
    val trebleBoostStrength: Int = 200, // 0 to 1000
    val bassBoostStrength: Int = 300,
    val virtualizerStrength: Int = 250,
    val eqBandsMode: EqualizerBandsMode = EqualizerBandsMode.BANDS_10,
    val lyricsSettings: LyricsCustomizationSettings = LyricsCustomizationSettings(),
    val songLyricsOffsets: Map<String, Long> = emptyMap(),
    val sleepTimerRemainingMinutes: Int = 0,
    val isSleepTimerActive: Boolean = false,
    val artworkStyle: ArtworkStyle = ArtworkStyle.FLOATING_GLASS,
    val playerLayout: PlayerLayout = PlayerLayout.CLASSIC_PLAYER,
    val navBarStyle: NavigationBarStyle = NavigationBarStyle.FLOATING_PILL,
    val visualizerType: VisualizerType = VisualizerType.SPECTRUM_BARS,
    val isDarkMode: Boolean = true,
    val glassTransparency: Float = 0.25f,
    val blurIntensity: Float = 25f,
    val animationIntensity: Float = 1.0f,
    val isAnimationsEnabled: Boolean = true,
    val isGradientBgEnabled: Boolean = true,
    val isBlurredBackgroundEnabled: Boolean = true,
    val isDynamicIslandEnabled: Boolean = true,
    val autoExpandDynamicIsland: Boolean = false
)

data class ListeningStatistics(
    val totalPlaySeconds: Long = 0L,
    val tracksCompleted: Int = 0,
    val topGenre: String = "Local Audio",
    val topArtist: String = "Device Storage",
    val streakDays: Int = 1
)
