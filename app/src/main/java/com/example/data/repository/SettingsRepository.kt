package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.ArtworkStyle
import com.example.data.model.CustomAppIcon
import com.example.data.model.EqualizerBandsMode
import com.example.data.model.ListeningStatistics
import com.example.data.model.LyricsAlignment
import com.example.data.model.LyricsCustomizationSettings
import com.example.data.model.LyricsFontWeight
import com.example.data.model.LyricsHighlightColor
import com.example.data.model.NavigationBarStyle
import com.example.data.model.PlayerLayout
import com.example.data.model.PlayerSettings
import com.example.data.model.UiInterfaceStyle
import com.example.data.model.VisualizerType
import com.example.ui.theme.AccentColorTheme
import com.example.ui.theme.BackgroundThemeMode
import org.json.JSONObject

/**
 * Robust, permanent local settings persistence for SONIQ.
 *
 * Ensures all preferences (Dark/Light mode, Themes, Accent colours, App Icons,
 * Audio Engine settings, Lyrics configuration, and Listening stats) are preserved
 * across app restarts, reboots, and updates.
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

            val bgTheme = try {
                BackgroundThemeMode.valueOf(json.optString("bgTheme", BackgroundThemeMode.AMOLED_BLACK.name))
            } catch (_: Exception) { BackgroundThemeMode.AMOLED_BLACK }

            val accentTheme = try {
                AccentColorTheme.valueOf(json.optString("accentTheme", AccentColorTheme.ELECTRIC_BLUE.name))
            } catch (_: Exception) { AccentColorTheme.ELECTRIC_BLUE }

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
                    LyricsHighlightColor.valueOf(lyricsJson.optString("highlightColor", LyricsHighlightColor.ELECTRIC_BLUE.name))
                } catch (_: Exception) { LyricsHighlightColor.ELECTRIC_BLUE }

                LyricsCustomizationSettings(
                    fontSizeSp = lyricsJson.optDouble("fontSizeSp", 24.0).toFloat(),
                    alignment = align,
                    fontWeight = weight,
                    glowIntensity = lyricsJson.optDouble("glowIntensity", 0.85).toFloat(),
                    highlightColor = highlight,
                    isWordByWordKaraokeEnabled = lyricsJson.optBoolean("isWordByWordKaraokeEnabled", true)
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

            PlayerSettings(
                uiInterfaceStyle = uiInterfaceStyle,
                bgTheme = bgTheme,
                accentTheme = accentTheme,
                customAccentHex = json.optString("customAccentHex", "#00D2FF"),
                customBgHex = json.optString("customBgHex", "#05070E"),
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
                visualizerType = visualizerType,
                isDarkMode = json.optBoolean("isDarkMode", true),
                glassTransparency = json.optDouble("glassTransparency", 0.25).toFloat(),
                blurIntensity = json.optDouble("blurIntensity", 25.0).toFloat(),
                animationIntensity = json.optDouble("animationIntensity", 1.0).toFloat(),
                isAnimationsEnabled = json.optBoolean("isAnimationsEnabled", true),
                isGradientBgEnabled = json.optBoolean("isGradientBgEnabled", true),
                isBlurredBackgroundEnabled = json.optBoolean("isBlurredBackgroundEnabled", true),
                isDynamicIslandEnabled = json.optBoolean("isDynamicIslandEnabled", true),
                autoExpandDynamicIsland = json.optBoolean("autoExpandDynamicIsland", false)
            )
        } catch (_: Exception) {
            PlayerSettings()
        }
    }

    fun saveSettings(settings: PlayerSettings) {
        try {
            val json = JSONObject().apply {
                put("uiInterfaceStyle", settings.uiInterfaceStyle.name)
                put("bgTheme", settings.bgTheme.name)
                put("accentTheme", settings.accentTheme.name)
                put("customAccentHex", settings.customAccentHex)
                put("customBgHex", settings.customBgHex)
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
                put("visualizerType", settings.visualizerType.name)
                put("isDarkMode", settings.isDarkMode)
                put("glassTransparency", settings.glassTransparency.toDouble())
                put("blurIntensity", settings.blurIntensity.toDouble())
                put("animationIntensity", settings.animationIntensity.toDouble())
                put("isAnimationsEnabled", settings.isAnimationsEnabled)
                put("isGradientBgEnabled", settings.isGradientBgEnabled)
                put("isBlurredBackgroundEnabled", settings.isBlurredBackgroundEnabled)
                put("isDynamicIslandEnabled", settings.isDynamicIslandEnabled)
                put("autoExpandDynamicIsland", settings.autoExpandDynamicIsland)

                val lyricsJson = JSONObject().apply {
                    put("fontSizeSp", settings.lyricsSettings.fontSizeSp.toDouble())
                    put("alignment", settings.lyricsSettings.alignment.name)
                    put("fontWeight", settings.lyricsSettings.fontWeight.name)
                    put("glowIntensity", settings.lyricsSettings.glowIntensity.toDouble())
                    put("highlightColor", settings.lyricsSettings.highlightColor.name)
                    put("isWordByWordKaraokeEnabled", settings.lyricsSettings.isWordByWordKaraokeEnabled)
                }
                put("lyricsSettings", lyricsJson)

                val offsetsJson = JSONObject()
                settings.songLyricsOffsets.forEach { (k, v) -> offsetsJson.put(k, v) }
                put("songLyricsOffsets", offsetsJson)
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
