package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.AnimationPerformanceMode
import com.example.data.model.ArtworkStyle
import com.example.data.model.CustomAppIcon
import com.example.data.model.EqualizerBandsMode
import com.example.data.model.HomeSortOption
import com.example.data.model.ListeningStatistics
import com.example.data.model.LyricsAlignment
import com.example.data.model.LyricsCustomizationSettings
import com.example.data.model.LyricsFontWeight
import com.example.data.model.LyricsHighlightColor
import com.example.data.model.NavTabId
import com.example.data.model.NavigationBarStyle
import com.example.data.model.PlayerLayout
import com.example.data.model.PlayerSettings
import com.example.data.model.RefreshRateOption
import com.example.data.model.SmartScannerSettings
import com.example.data.model.UiInterfaceStyle
import com.example.data.model.VisualizerType
import com.example.ui.theme.AccentColorTheme
import com.example.ui.theme.AppTypographyOption
import com.example.ui.theme.BackgroundThemeMode
import com.example.ui.theme.ThemePaletteOption
import org.json.JSONArray
import org.json.JSONObject

/**
 * Robust, permanent local settings persistence for SONIQ.
 *
 * Ensures all preferences (Theme Palettes, Nav Tab order/visibility, Dark/Light mode,
 * App Icons, Audio Engine settings, Lyrics configuration, Smart Music Scanner rules,
 * and Listening stats) are preserved across app restarts, reboots, and updates.
 */
class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("soniq_user_settings", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_SETTINGS_JSON = "player_settings_json"
        private const val KEY_STATS_JSON = "listening_stats_json"
    }

    fun loadSettings(): PlayerSettings {
        val jsonStr = prefs.getString(KEY_SETTINGS_JSON, null) ?: return PlayerSettings()
        return try {
            val json = JSONObject(jsonStr)

            val uiInterfaceStyle = try {
                UiInterfaceStyle.valueOf(json.optString("uiInterfaceStyle", UiInterfaceStyle.IOS_26.name))
            } catch (_: Exception) { UiInterfaceStyle.IOS_26 }

            val themePalette = try {
                ThemePaletteOption.valueOf(json.optString("themePalette", ThemePaletteOption.KOMI_INDUSTRIAL.name))
            } catch (_: Exception) { ThemePaletteOption.KOMI_INDUSTRIAL }

            val bgTheme = try {
                BackgroundThemeMode.valueOf(json.optString("bgTheme", BackgroundThemeMode.LIGHT.name))
            } catch (_: Exception) { BackgroundThemeMode.LIGHT }

            val accentTheme = try {
                AccentColorTheme.valueOf(json.optString("accentTheme", AccentColorTheme.KOMI_RED.name))
            } catch (_: Exception) { AccentColorTheme.KOMI_RED }

            val typographyOption = try {
                AppTypographyOption.valueOf(json.optString("typographyOption", AppTypographyOption.INDUSTRIAL_CONDENSED.name))
            } catch (_: Exception) { AppTypographyOption.INDUSTRIAL_CONDENSED }

            val appIcon = try {
                CustomAppIcon.valueOf(json.optString("appIcon", CustomAppIcon.ORIGINAL_SONIQ.name))
            } catch (_: Exception) { CustomAppIcon.ORIGINAL_SONIQ }

            val eqBandsMode = try {
                EqualizerBandsMode.valueOf(json.optString("eqBandsMode", EqualizerBandsMode.BANDS_10.name))
            } catch (_: Exception) { EqualizerBandsMode.BANDS_10 }

            val artworkStyle = try {
                ArtworkStyle.valueOf(json.optString("artworkStyle", ArtworkStyle.FLOATING_GLASS.name))
            } catch (_: Exception) { ArtworkStyle.FLOATING_GLASS }

            val playerLayout = try {
                PlayerLayout.valueOf(json.optString("playerLayout", PlayerLayout.CLASSIC_PLAYER.name))
            } catch (_: Exception) { PlayerLayout.CLASSIC_PLAYER }

            val navBarStyle = try {
                NavigationBarStyle.valueOf(json.optString("navBarStyle", NavigationBarStyle.FLOATING_PILL.name))
            } catch (_: Exception) { NavigationBarStyle.FLOATING_PILL }

            val visualizerType = try {
                VisualizerType.valueOf(json.optString("visualizerType", VisualizerType.SPECTRUM_BARS.name))
            } catch (_: Exception) { VisualizerType.SPECTRUM_BARS }

            // Navigation tab customization
            val validTabs = NavTabId.entries.map { it.name }.toSet()
            val navOrderArr = json.optJSONArray("navTabOrder")
            val parsedOrder = if (navOrderArr != null) {
                List(navOrderArr.length()) { navOrderArr.optString(it) }
                    .filter { it in validTabs }
                    .distinct()
            } else emptyList()
            val finalNavOrder = (parsedOrder + validTabs.filterNot { it in parsedOrder })

            val hiddenTabsArr = json.optJSONArray("hiddenNavTabs")
            val parsedHidden = if (hiddenTabsArr != null) {
                List(hiddenTabsArr.length()) { hiddenTabsArr.optString(it) }
                    .filter { it in validTabs && it != NavTabId.SETTINGS.name }
                    .toSet()
            } else emptySet()

            // Lyrics Settings
            val lyricsJson = json.optJSONObject("lyricsSettings")
            val lyricsSettings = if (lyricsJson != null) {
                val align = try {
                    LyricsAlignment.valueOf(lyricsJson.optString("alignment", LyricsAlignment.CENTER.name))
                } catch (_: Exception) { LyricsAlignment.CENTER }

                val weight = try {
                    LyricsFontWeight.valueOf(lyricsJson.optString("fontWeight", LyricsFontWeight.BOLD.name))
                } catch (_: Exception) { LyricsFontWeight.BOLD }

                val highlight = try {
                    LyricsHighlightColor.valueOf(lyricsJson.optString("highlightColor", LyricsHighlightColor.HOT_PINK.name))
                } catch (_: Exception) { LyricsHighlightColor.HOT_PINK }

                LyricsCustomizationSettings(
                    fontSizeSp = lyricsJson.optDouble("fontSizeSp", 24.0).toFloat(),
                    alignment = align,
                    fontWeight = weight,
                    glowIntensity = lyricsJson.optDouble("glowIntensity", 0.85).toFloat(),
                    inactiveBlurDp = lyricsJson.optDouble("inactiveBlurDp", 0.0).toFloat(),
                    highlightColor = highlight,
                    isWordByWordKaraokeEnabled = lyricsJson.optBoolean("isWordByWordKaraokeEnabled", false),
                    showTranslation = lyricsJson.optBoolean("showTranslation", false),
                    autoDisplayLyrics = lyricsJson.optBoolean("autoDisplayLyrics", false)
                )
            } else {
                LyricsCustomizationSettings()
            }

            // Song lyrics offsets map
            val offsetsJson = json.optJSONObject("songLyricsOffsets")
            val offsetsMap = mutableMapOf<String, Long>()
            if (offsetsJson != null) {
                val keys = offsetsJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    offsetsMap[key] = offsetsJson.optLong(key, 0L)
                }
            }

            // Smart Scanner Settings
            val scannerJson = json.optJSONObject("smartScannerSettings")
            val smartScannerSettings = if (scannerJson != null) {
                val includedArr = scannerJson.optJSONArray("includedFolderPaths")
                val includedList = if (includedArr != null) {
                    List(includedArr.length()) { idx -> includedArr.optString(idx) }.filter { it.isNotBlank() }
                } else emptyList()

                val excludedArr = scannerJson.optJSONArray("excludedFolderPaths")
                val excludedList = if (excludedArr != null) {
                    List(excludedArr.length()) { idx -> excludedArr.optString(idx) }.filter { it.isNotBlank() }
                } else emptyList()

                SmartScannerSettings(
                    isSmartScannerEnabled = scannerJson.optBoolean("isSmartScannerEnabled", true),
                    scanMusicOnly = scannerJson.optBoolean("scanMusicOnly", true),
                    excludeRingtones = scannerJson.optBoolean("excludeRingtones", true),
                    excludeNotifications = scannerJson.optBoolean("excludeNotifications", true),
                    excludeAlarms = scannerJson.optBoolean("excludeAlarms", true),
                    excludeSystemSounds = scannerJson.optBoolean("excludeSystemSounds", true),
                    excludeVoiceRecordings = scannerJson.optBoolean("excludeVoiceRecordings", true),
                    excludePodcasts = scannerJson.optBoolean("excludePodcasts", false),
                    excludeAudiobooks = scannerJson.optBoolean("excludeAudiobooks", true),
                    excludeShortClips = scannerJson.optBoolean("excludeShortClips", true),
                    excludeDuplicates = scannerJson.optBoolean("excludeDuplicates", false),
                    minDurationSeconds = scannerJson.optInt("minDurationSeconds", 20).coerceAtLeast(0),
                    maxDurationSeconds = scannerJson.optInt("maxDurationSeconds", 0).coerceAtLeast(0),
                    includedFolderPaths = includedList,
                    excludedFolderPaths = excludedList
                )
            } else {
                SmartScannerSettings()
            }

            val homeSortOption = try {
                HomeSortOption.valueOf(json.optString("homeSortOption", HomeSortOption.RECENTLY_ADDED.name))
            } catch (_: Exception) { HomeSortOption.RECENTLY_ADDED }

            val customOrderArr = json.optJSONArray("customSongOrderIds")
            val customSongOrderIds = if (customOrderArr != null) {
                List(customOrderArr.length()) { idx -> customOrderArr.optString(idx) }
                    .filter { it.isNotBlank() }
                    .distinct()
            } else emptyList()

            val preferredRefreshRate = try {
                RefreshRateOption.valueOf(json.optString("preferredRefreshRate", RefreshRateOption.AUTO.name))
            } catch (_: Exception) { RefreshRateOption.AUTO }

            val isAnimationsEnabledFlag = json.optBoolean("isAnimationsEnabled", true)
            val animationPerformanceMode = try {
                val raw = json.optString("animationPerformanceMode", "")
                if (raw.isNotBlank()) {
                    AnimationPerformanceMode.valueOf(raw)
                } else {
                    if (isAnimationsEnabledFlag) AnimationPerformanceMode.FULL else AnimationPerformanceMode.DISABLED_NON_ESSENTIAL
                }
            } catch (_: Exception) {
                if (isAnimationsEnabledFlag) AnimationPerformanceMode.FULL else AnimationPerformanceMode.DISABLED_NON_ESSENTIAL
            }

            PlayerSettings(
                uiInterfaceStyle = uiInterfaceStyle,
                themePalette = themePalette,
                bgTheme = bgTheme,
                accentTheme = accentTheme,
                typographyOption = typographyOption,
                customAccentHex = json.optString("customAccentHex", "#E12626"),
                customBgHex = json.optString("customBgHex", "#F5EFE2"),
                customButtonHex = json.optString("customButtonHex", ""),
                customIconHex = json.optString("customIconHex", ""),
                appIcon = appIcon,
                crossfadeSeconds = json.optInt("crossfadeSeconds", 3),
                isGaplessEnabled = json.optBoolean("isGaplessEnabled", true),
                isVolumeNormalizationEnabled = json.optBoolean("isVolumeNormalizationEnabled", true),
                isReplayGainEnabled = json.optBoolean("isReplayGainEnabled", true),
                stereoBalance = json.optDouble("stereoBalance", 0.0).toFloat(),
                preampGainDb = json.optDouble("preampGainDb", 0.0).toFloat(),
                trebleBoostStrength = json.optInt("trebleBoostStrength", 200),
                bassBoostStrength = json.optInt("bassBoostStrength", 300),
                virtualizerStrength = json.optInt("virtualizerStrength", 250),
                eqBandsMode = eqBandsMode,
                lyricsSettings = lyricsSettings,
                songLyricsOffsets = offsetsMap,
                artworkStyle = artworkStyle,
                playerLayout = playerLayout,
                navBarStyle = navBarStyle,
                navTabOrder = finalNavOrder,
                hiddenNavTabs = parsedHidden,
                visualizerType = visualizerType,
                isDarkMode = json.optBoolean("isDarkMode", false),
                glassTransparency = json.optDouble("glassTransparency", 0.25).toFloat(),
                blurIntensity = json.optDouble("blurIntensity", 25.0).toFloat(),
                animationIntensity = json.optDouble("animationIntensity", 1.0).toFloat(),
                isAnimationsEnabled = animationPerformanceMode != AnimationPerformanceMode.DISABLED_NON_ESSENTIAL,
                isGradientBgEnabled = json.optBoolean("isGradientBgEnabled", true),
                isBlurredBackgroundEnabled = json.optBoolean("isBlurredBackgroundEnabled", true),
                smartScannerSettings = smartScannerSettings,
                homeSortOption = homeSortOption,
                homeSortAscending = json.optBoolean("homeSortAscending", false),
                customSongOrderIds = customSongOrderIds,
                preferredRefreshRate = preferredRefreshRate,
                animationPerformanceMode = animationPerformanceMode
            )
        } catch (_: Exception) {
            PlayerSettings()
        }
    }

    fun saveSettings(settings: PlayerSettings) {
        try {
            val json = JSONObject().apply {
                put("uiInterfaceStyle", settings.uiInterfaceStyle.name)
                put("themePalette", settings.themePalette.name)
                put("bgTheme", settings.bgTheme.name)
                put("accentTheme", settings.accentTheme.name)
                put("typographyOption", settings.typographyOption.name)
                put("customAccentHex", settings.customAccentHex)
                put("customBgHex", settings.customBgHex)
                put("customButtonHex", settings.customButtonHex)
                put("customIconHex", settings.customIconHex)
                put("appIcon", settings.appIcon.name)
                put("crossfadeSeconds", settings.crossfadeSeconds)
                put("isGaplessEnabled", settings.isGaplessEnabled)
                put("isVolumeNormalizationEnabled", settings.isVolumeNormalizationEnabled)
                put("isReplayGainEnabled", settings.isReplayGainEnabled)
                put("stereoBalance", settings.stereoBalance.toDouble())
                put("preampGainDb", settings.preampGainDb.toDouble())
                put("trebleBoostStrength", settings.trebleBoostStrength)
                put("bassBoostStrength", settings.bassBoostStrength)
                put("virtualizerStrength", settings.virtualizerStrength)
                put("eqBandsMode", settings.eqBandsMode.name)
                put("artworkStyle", settings.artworkStyle.name)
                put("playerLayout", settings.playerLayout.name)
                put("navBarStyle", settings.navBarStyle.name)
                put("navTabOrder", JSONArray(settings.navTabOrder))
                put("hiddenNavTabs", JSONArray(settings.hiddenNavTabs.toList()))
                put("visualizerType", settings.visualizerType.name)
                put("isDarkMode", settings.isDarkMode)
                put("glassTransparency", settings.glassTransparency.toDouble())
                put("blurIntensity", settings.blurIntensity.toDouble())
                put("animationIntensity", settings.animationIntensity.toDouble())
                put("isAnimationsEnabled", settings.isAnimationsEnabled)
                put("isGradientBgEnabled", settings.isGradientBgEnabled)
                put("isBlurredBackgroundEnabled", settings.isBlurredBackgroundEnabled)

                val lyricsJson = JSONObject().apply {
                    put("fontSizeSp", settings.lyricsSettings.fontSizeSp.toDouble())
                    put("alignment", settings.lyricsSettings.alignment.name)
                    put("fontWeight", settings.lyricsSettings.fontWeight.name)
                    put("glowIntensity", settings.lyricsSettings.glowIntensity.toDouble())
                    put("inactiveBlurDp", settings.lyricsSettings.inactiveBlurDp.toDouble())
                    put("highlightColor", settings.lyricsSettings.highlightColor.name)
                    put("isWordByWordKaraokeEnabled", settings.lyricsSettings.isWordByWordKaraokeEnabled)
                    put("showTranslation", settings.lyricsSettings.showTranslation)
                    put("autoDisplayLyrics", settings.lyricsSettings.autoDisplayLyrics)
                }
                put("lyricsSettings", lyricsJson)

                val offsetsJson = JSONObject()
                settings.songLyricsOffsets.forEach { (k, v) -> offsetsJson.put(k, v) }
                put("songLyricsOffsets", offsetsJson)

                val scanner = settings.smartScannerSettings
                val scannerJson = JSONObject().apply {
                    put("isSmartScannerEnabled", scanner.isSmartScannerEnabled)
                    put("scanMusicOnly", scanner.scanMusicOnly)
                    put("excludeRingtones", scanner.excludeRingtones)
                    put("excludeNotifications", scanner.excludeNotifications)
                    put("excludeAlarms", scanner.excludeAlarms)
                    put("excludeSystemSounds", scanner.excludeSystemSounds)
                    put("excludeVoiceRecordings", scanner.excludeVoiceRecordings)
                    put("excludePodcasts", scanner.excludePodcasts)
                    put("excludeAudiobooks", scanner.excludeAudiobooks)
                    put("excludeShortClips", scanner.excludeShortClips)
                    put("excludeDuplicates", scanner.excludeDuplicates)
                    put("minDurationSeconds", scanner.minDurationSeconds)
                    put("maxDurationSeconds", scanner.maxDurationSeconds)
                    put("includedFolderPaths", JSONArray(scanner.includedFolderPaths))
                    put("excludedFolderPaths", JSONArray(scanner.excludedFolderPaths))
                }
                put("smartScannerSettings", scannerJson)
                put("homeSortOption", settings.homeSortOption.name)
                put("homeSortAscending", settings.homeSortAscending)
                put("customSongOrderIds", JSONArray(settings.customSongOrderIds.distinct()))
                put("preferredRefreshRate", settings.preferredRefreshRate.name)
                put("animationPerformanceMode", settings.animationPerformanceMode.name)
            }

            prefs.edit().putString(KEY_SETTINGS_JSON, json.toString()).apply()
        } catch (_: Exception) {}
    }

    fun loadStats(): ListeningStatistics {
        val jsonStr = prefs.getString(KEY_STATS_JSON, null) ?: return ListeningStatistics()
        return try {
            val json = JSONObject(jsonStr)
            ListeningStatistics(
                totalPlaySeconds = json.optLong("totalPlaySeconds", 0L),
                tracksCompleted = json.optInt("tracksCompleted", 0),
                topGenre = json.optString("topGenre", "Local Audio"),
                topArtist = json.optString("topArtist", "Device Storage"),
                streakDays = json.optInt("streakDays", 1)
            )
        } catch (_: Exception) {
            ListeningStatistics()
        }
    }

    fun saveStats(stats: ListeningStatistics) {
        try {
            val json = JSONObject().apply {
                put("totalPlaySeconds", stats.totalPlaySeconds)
                put("tracksCompleted", stats.tracksCompleted)
                put("topGenre", stats.topGenre)
                put("topArtist", stats.topArtist)
                put("streakDays", stats.streakDays)
            }
            prefs.edit().putString(KEY_STATS_JSON, json.toString()).apply()
        } catch (_: Exception) {}
    }
}
