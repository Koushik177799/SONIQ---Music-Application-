package com.example.data.model

import androidx.compose.runtime.Immutable
import com.example.ui.theme.AccentColorTheme
import com.example.ui.theme.AppTypographyOption
import com.example.ui.theme.BackgroundThemeMode
import com.example.ui.theme.ThemePaletteOption

enum class RefreshRateOption(val targetHz: Int, val displayName: String, val shortLabel: String) {
    AUTO(0, "Auto (System Default)", "Auto"),
    HZ_30(30, "30 Hz", "30 Hz"),
    HZ_60(60, "60 Hz", "60 Hz"),
    HZ_90(90, "90 Hz", "90 Hz"),
    HZ_120(120, "120 Hz", "120 Hz"),
    HZ_144(144, "144 Hz", "144 Hz")
}

enum class AnimationPerformanceMode(val displayName: String, val subtitle: String) {
    FULL("Full Animations", "Smooth transitions, vinyl spin & lyric motion"),
    REDUCED("Reduced Animations", "Short crisp transitions, minimal GPU work"),
    MINIMAL("Minimal Animations", "Essential feedback only with crisp fades"),
    DISABLED_NON_ESSENTIAL("Disable Non-essential", "Instant transitions & maximum battery/FPS")
}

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
    HOT_PINK("Vox Pink", 0xFFF00078),
    ELECTRIC_BLUE("Electric Blue", 0xFF0070F3),
    CYAN_GLOW("Cyan Neon", 0xFF00DDE5),
    VOX_YELLOW("Vox Yellow", 0xFFFFD900),
    NEON_PURPLE("Neon Violet", 0xFFA855F7),
    EMERALD_MINT("Emerald Mint", 0xFF10B981),
    CORAL_GOLD("Golden Amber", 0xFFF59E0B),
    PURE_WHITE("Ink Black", 0xFF111111)
}

@Immutable
data class LyricsCustomizationSettings(
    val fontFamily: LyricsFontFamily = LyricsFontFamily.ROBOTO_CONDENSED,
    val fontWeight: LyricsFontWeight = LyricsFontWeight.BOLD,
    val fontSizeSp: Float = 24f,
    val lineSpacingFactor: Float = 1.35f,
    val letterSpacingSp: Float = 0.2f,
    val alignment: LyricsAlignment = LyricsAlignment.CENTER,
    val textOpacity: Float = 0.95f,
    val highlightColor: LyricsHighlightColor = LyricsHighlightColor.HOT_PINK,
    val customActiveColorHex: String = "",
    val customUnfocusedColorHex: String = "",
    val currentLyricGlowEnabled: Boolean = true,
    val glowIntensity: Float = 0.85f,
    val inactiveBlurDp: Float = 0f,
    val backgroundStyle: LyricsBackgroundStyle = LyricsBackgroundStyle.THEME_SOLID,
    val animationStyle: LyricsAnimationStyle = LyricsAnimationStyle.SMOOTH_SPRING,
    val autoScrollEnabled: Boolean = true,
    val autoScrollSpeed: Float = 1.0f,
    val studioFontOverride: SoniqFontFamily? = null,
    val defaultOffsetMs: Long = 0L,
    val fullScreenMode: Boolean = false,
    val isWordByWordKaraokeEnabled: Boolean = false,
    val showTranslation: Boolean = false,
    val autoDisplayLyrics: Boolean = false,
    val selectedLanguage: String = "Original"
)

enum class EqualizerBandsMode(val displayName: String, val bandCount: Int) {
    BANDS_5("5 Bands", 5),
    BANDS_10("10 Bands", 10),
    BANDS_20("20 Bands", 20)
}

enum class ArtworkStyle(val displayName: String) {
    FLOATING_GLASS("Neo-Brutal Frame"),
    ROUNDED("Smooth Rounded"),
    VINYL("Spinning Vinyl"),
    CIRCLE("Circular Disc")
}

enum class PlayerLayout(val displayName: String) {
    CLASSIC_PLAYER("Classic Player"),
    FULLSCREEN_LYRICS("Full-Screen Lyrics Player")
}

enum class NavigationBarStyle(val displayName: String) {
    FLOATING_PILL("Neo-Brutal Floating Bar"),
    DOCKED_CAPSULE("Docked Capsule")
}

enum class CustomAppIcon(val displayName: String, val colorHex: Long) {
    ORIGINAL_SONIQ("Original SONIQ", 0xFFE12626),
    AMOLED_BLACK("AMOLED Black", 0xFF000000),
    PURE_WHITE("Pure White", 0xFFFFFFFF),
    ELECTRIC_BLUE("Electric Blue", 0xFF0070F3),
    PURPLE_NEON("Purple Neon", 0xFFA855F7),
    RED_EDITION("Red Edition", 0xFFEF4444),
    MINIMAL_WHITE("Minimal White", 0xFFF8FAFC),
    MINIMAL_BLACK("Minimal Black", 0xFF18181B),
    GRADIENT_EDITION("Gradient Edition", 0xFFFF007A),
    BRUTALIST_EDITION("KOMI Brutalist", 0xFFFACC15),
    NEON_CYBER("Neon Cyber", 0xFF00F0FF),
    PREMIUM_DARK("Premium Dark", 0xFF1F2937),
    RETRO_SONIQ("Retro SONIQ", 0xFFE76F51)
}

enum class VisualizerType(val displayName: String) {
    SPECTRUM_BARS("Spectrum Bars"),
    SOUND_WAVE("Waveform"),
    CIRCULAR_PULSE("Circular Spectrum"),
    CIRCULAR_WAVEFORM("Circular Waveform"),
    RETRO_EQUALIZER("Retro Equalizer"),
    NEON_VISUALIZER("Neon Visualizer"),
    MINIMAL_VISUALIZER("Minimal Visualizer"),
    ARTWORK_REACTIVE("Artwork Reactive"),
    GLOWING_ORB("Luminescent Aura")
}

@Immutable
data class AudioTelemetry(
    val sampleRateHz: Int = 48000,
    val bitDepth: Int = 24,
    val format: String = "FLAC",
    val bitrateKbps: Int = 920,
    val channels: String = "Stereo (2.0)"
)

enum class UiInterfaceStyle(val displayName: String, val subtitle: String) {
    IOS_26("iOS 26", "Neo-Brutal Retro-Pop aesthetic with pill chrome"),
    MATERIAL_3("Material 3", "Expressive high-contrast tonal surfaces")
}

enum class NavTabId(val label: String) {
    MUSIC("Music"),
    SEARCH("Search"),
    PLAYLISTS("Playlists"),
    SETTINGS("Settings")
}

enum class DurationPreset(val seconds: Int, val label: String) {
    TEN_S(10, "10s"),
    FIFTEEN_S(15, "15s"),
    TWENTY_S(20, "20s (Default)"),
    THIRTY_S(30, "30s"),
    FORTY_FIVE_S(45, "45s"),
    SIXTY_S(60, "60s"),
    NINETY_S(90, "90s"),
    ONE_TWENTY_S(120, "120s"),
    CUSTOM(-1, "Custom")
}

enum class BitrateFilterTier(val displayName: String) {
    ALL("All Bitrates"),
    HIGH_256_PLUS("High (256+ kbps)"),
    LOW_UNDER_192("Low (<192 kbps)")
}

@Immutable
data class LibraryQualityFilter(
    val selectedFormats: Set<String> = emptySet(),
    val losslessOnly: Boolean = false,
    val hiResOnly: Boolean = false,
    val bitrateTier: BitrateFilterTier = BitrateFilterTier.ALL,
    val minSampleRateHz: Int = 0,
    val minBitDepth: Int = 0
) {
    val isActive: Boolean
        get() = selectedFormats.isNotEmpty() ||
                losslessOnly ||
                hiResOnly ||
                bitrateTier != BitrateFilterTier.ALL ||
                minSampleRateHz > 0 ||
                minBitDepth > 0
}

@Immutable
data class SmartScannerSettings(
    val isSmartScannerEnabled: Boolean = true,
    val scanMusicOnly: Boolean = true,
    val excludeRingtones: Boolean = true,
    val excludeNotifications: Boolean = true,
    val excludeAlarms: Boolean = true,
    val excludeSystemSounds: Boolean = true,
    val excludeVoiceRecordings: Boolean = true,
    val excludePodcasts: Boolean = false,
    val excludeAudiobooks: Boolean = true,
    val excludeShortClips: Boolean = true,
    val excludeDuplicates: Boolean = false,
    val minDurationSeconds: Int = 20, // Default MUST be 20 seconds (strictly < 20s excluded; == 20s kept)
    val maxDurationSeconds: Int = 0,  // 0 = Unlimited
    val includedFolderPaths: List<String> = emptyList(),
    val excludedFolderPaths: List<String> = emptyList()
)

enum class HomeSortOption(val displayName: String) {
    RECENTLY_ADDED("Recently Added"),
    RECENTLY_PLAYED("Recently Played"),
    TITLE_ASC("Song Name (A–Z)"),
    TITLE_DESC("Song Name (Z–A)"),
    ARTIST_ASC("Artist Name (A–Z)"),
    ARTIST_DESC("Artist Name (Z–A)"),
    ALBUM_ASC("Album Name (A–Z)"),
    DURATION_ASC("Duration (Shortest First)"),
    DURATION_DESC("Duration (Longest First)"),
    CUSTOM_ORDER("Custom Order")
}

@Immutable
data class PlayerSettings(
    val uiInterfaceStyle: UiInterfaceStyle = UiInterfaceStyle.IOS_26,
    val themePalette: ThemePaletteOption = ThemePaletteOption.KOMI_INDUSTRIAL,
    val bgTheme: BackgroundThemeMode = BackgroundThemeMode.LIGHT,
    val accentTheme: AccentColorTheme = AccentColorTheme.KOMI_RED,
    val typographyOption: AppTypographyOption = AppTypographyOption.INDUSTRIAL_CONDENSED,
    val customAccentHex: String = "#E12626",
    val customBgHex: String = "#F5EFE2",
    val customButtonHex: String = "",
    val customIconHex: String = "",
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
    val navTabOrder: List<String> = listOf("MUSIC", "SEARCH", "PLAYLISTS", "SETTINGS"),
    val hiddenNavTabs: Set<String> = emptySet(),
    val visualizerType: VisualizerType = VisualizerType.SPECTRUM_BARS,
    val isDarkMode: Boolean = false,
    val glassTransparency: Float = 0.25f,
    val blurIntensity: Float = 25f,
    val animationIntensity: Float = 1.0f,
    val isAnimationsEnabled: Boolean = true,
    val isGradientBgEnabled: Boolean = true,
    val isBlurredBackgroundEnabled: Boolean = true,
    val smartScannerSettings: SmartScannerSettings = SmartScannerSettings(),
    val homeSortOption: HomeSortOption = HomeSortOption.RECENTLY_ADDED,
    val homeSortAscending: Boolean = false,
    val customSongOrderIds: List<String> = emptyList(),
    val preferredRefreshRate: RefreshRateOption = RefreshRateOption.AUTO,
    val animationPerformanceMode: AnimationPerformanceMode = AnimationPerformanceMode.FULL,
    // Deep Customization Engine
    val appThemePreset: AppThemePreset = AppThemePreset.KOMI_INDUSTRIAL,
    val activeCustomTheme: CustomThemeStudioData = CustomThemeStudioData(),
    val savedCustomThemes: List<CustomThemeStudioData> = emptyList(),
    val homeCustomization: HomeCustomizationSettings = HomeCustomizationSettings(),
    val playerCustomization: PlayerCustomizationSettings = PlayerCustomizationSettings(),
    val navCustomization: NavigationCustomizationSettings = NavigationCustomizationSettings(),
    val iconCustomization: IconCustomizationSettings = IconCustomizationSettings(),
    val granularAnimations: GranularAnimationSettings = GranularAnimationSettings(),
    val displayCustomization: DisplayCustomizationSettings = DisplayCustomizationSettings(),
    val fontStudioSettings: FontStudioSettings = FontStudioSettings(),
    val themeSchedule: ThemeScheduleSettings = ThemeScheduleSettings(),
    val visualizerCustomization: VisualizerCustomizationSettings = VisualizerCustomizationSettings(),
    val gestureCustomization: GestureCustomizationSettings = GestureCustomizationSettings(),
    val advancedPlayback: AdvancedPlaybackSettings = AdvancedPlaybackSettings(),
    val activeProfileId: String? = null,
    val savedProfiles: List<CustomizationProfile> = emptyList(),
    val showPlaybackNotifications: Boolean = true,
    val showLockScreenControls: Boolean = true,
    val showNotificationArtwork: Boolean = true,
    val isEqEnabled: Boolean = true,
    val eqBandGains: List<Float> = List(10) { 0f },
    val activePresetName: String = "Flat",
    val isVirtualSurroundEnabled: Boolean = true
)

@Immutable
data class ListeningStatistics(
    val totalPlaySeconds: Long = 0L,
    val tracksCompleted: Int = 0,
    val topGenre: String = "Local Audio",
    val topArtist: String = "Device Storage",
    val streakDays: Int = 1
)
