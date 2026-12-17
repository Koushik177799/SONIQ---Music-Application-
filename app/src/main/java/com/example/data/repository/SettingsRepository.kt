package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.AdvancedPlaybackSettings
import com.example.data.model.AnimationPerformanceMode
import com.example.data.model.AppIconStyleOption
import com.example.data.model.AppThemePreset
import com.example.data.model.ArtworkStyle
import com.example.data.model.CustomAppIcon
import com.example.data.model.CustomThemeStudioData
import com.example.data.model.CustomizationProfile
import com.example.data.model.DisplayCustomizationSettings
import com.example.data.model.EqualizerBandsMode
import com.example.data.model.FontStudioSettings
import com.example.data.model.FontWeightPreset
import com.example.data.model.FullPlayerLayoutStyle
import com.example.data.model.GestureAction
import com.example.data.model.GestureCustomizationSettings
import com.example.data.model.GranularAnimationSettings
import com.example.data.model.HomeCustomizationSettings
import com.example.data.model.HomeLayoutMode
import com.example.data.model.HomeSectionId
import com.example.data.model.HomeSortOption
import com.example.data.model.IconCustomizationSettings
import com.example.data.model.InterfaceScaleMode
import com.example.data.model.ListeningStatistics
import com.example.data.model.LyricsAlignment
import com.example.data.model.LyricsAnimationStyle
import com.example.data.model.LyricsBackgroundStyle
import com.example.data.model.LyricsCustomizationSettings
import com.example.data.model.LyricsFontFamily
import com.example.data.model.LyricsFontWeight
import com.example.data.model.LyricsHighlightColor
import com.example.data.model.NavAnimationStyle
import com.example.data.model.NavIconPack
import com.example.data.model.NavTabId
import com.example.data.model.NavigationBarStyle
import com.example.data.model.NavigationCustomizationSettings
import com.example.data.model.NavigationLayoutMode
import com.example.data.model.PlaybackControlArrangement
import com.example.data.model.PlayerBackgroundStyle
import com.example.data.model.PlayerButtonShape
import com.example.data.model.PlayerControlPosition
import com.example.data.model.PlayerCustomizationSettings
import com.example.data.model.PlayerIconPack
import com.example.data.model.PlayerLayout
import com.example.data.model.PlayerSettings
import com.example.data.model.ProgressBarStyle
import com.example.data.model.RefreshRateOption
import com.example.data.model.RepeatBehaviour
import com.example.data.model.ShuffleBehaviour
import com.example.data.model.SmartScannerSettings
import com.example.data.model.SongCardStyle
import com.example.data.model.SoniqFontFamily
import com.example.data.model.ThemeScheduleSettings
import com.example.data.model.UiInterfaceStyle
import com.example.data.model.VisualizerCustomizationSettings
import com.example.data.model.VisualizerPosition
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
 * Persists all core settings plus Theme Studio custom themes, Home/Player/Lyrics/Navigation/Icon/
 * Animation/Display customizations, and multi-profile JSON snapshots across app restarts & updates.
 */
class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("soniq_user_settings", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_SETTINGS_JSON = "player_settings_json"
        private const val KEY_STATS_JSON = "listening_stats_json"
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return try {
            enumValueOf<T>(raw)
        } catch (_: Exception) {
            fallback
        }
    }

    fun loadSettings(): PlayerSettings {
        val jsonStr = prefs.getString(KEY_SETTINGS_JSON, null) ?: return PlayerSettings()
        return parseSettingsJson(jsonStr) ?: PlayerSettings()
    }

    fun saveSettings(settings: PlayerSettings) {
        try {
            val json = serializeSettingsToJsonObject(settings)
            prefs.edit().putString(KEY_SETTINGS_JSON, json.toString()).apply()
        } catch (_: Exception) {}
    }

    /**
     * Serializes the full customization state into portable, indented JSON for profiles & export.
     */
    fun exportCustomizationJson(settings: PlayerSettings): String {
        val json = serializeSettingsToJsonObject(settings, includeProfiles = false)
        json.put("soniqCustomizationSchemaVersion", 2)
        return json.toString(2)
    }

    /**
     * Imports a portable JSON snapshot onto [current], preserving saved profiles, scanner rules,
     * and custom song order unless explicitly included.
     */
    fun importCustomizationJson(current: PlayerSettings, rawJson: String): PlayerSettings? {
        val parsed = parseSettingsJson(rawJson) ?: return null
        return parsed.copy(
            savedProfiles = current.savedProfiles,
            activeProfileId = current.activeProfileId,
            smartScannerSettings = current.smartScannerSettings,
            customSongOrderIds = current.customSongOrderIds,
            songLyricsOffsets = current.songLyricsOffsets,
            advancedPlayback = parsed.advancedPlayback.copy(
                lastPlayedTrackId = current.advancedPlayback.lastPlayedTrackId,
                lastPlaybackPositionMs = current.advancedPlayback.lastPlaybackPositionMs
            )
        )
    }

    private fun parseStudioTheme(obj: JSONObject?): CustomThemeStudioData {
        if (obj == null) return CustomThemeStudioData()
        val d = CustomThemeStudioData()
        return CustomThemeStudioData(
            id = obj.optString("id", d.id),
            name = obj.optString("name", d.name),
            primaryHex = obj.optString("primaryHex", d.primaryHex),
            secondaryHex = obj.optString("secondaryHex", d.secondaryHex),
            accentHex = obj.optString("accentHex", d.accentHex),
            backgroundHex = obj.optString("backgroundHex", d.backgroundHex),
            cardHex = obj.optString("cardHex", d.cardHex),
            buttonHex = obj.optString("buttonHex", d.buttonHex),
            iconHex = obj.optString("iconHex", d.iconHex),
            textHex = obj.optString("textHex", d.textHex),
            borderHex = obj.optString("borderHex", d.borderHex),
            shadowHex = obj.optString("shadowHex", d.shadowHex),
            sliderHex = obj.optString("sliderHex", d.sliderHex),
            progressBarHex = obj.optString("progressBarHex", d.progressBarHex),
            selectedTabHex = obj.optString("selectedTabHex", d.selectedTabHex),
            navBarHex = obj.optString("navBarHex", d.navBarHex),
            cornerRadiusDp = obj.optDouble("cornerRadiusDp", d.cornerRadiusDp.toDouble()).toFloat().coerceIn(0f, 24f),
            borderWidthDp = obj.optDouble("borderWidthDp", d.borderWidthDp.toDouble()).toFloat().coerceIn(0f, 3.5f),
            shadowOffsetDp = obj.optDouble("shadowOffsetDp", d.shadowOffsetDp.toDouble()).toFloat().coerceIn(0f, 5f)
        )
    }

    private fun serializeStudioTheme(t: CustomThemeStudioData): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("name", t.name)
        put("primaryHex", t.primaryHex)
        put("secondaryHex", t.secondaryHex)
        put("accentHex", t.accentHex)
        put("backgroundHex", t.backgroundHex)
        put("cardHex", t.cardHex)
        put("buttonHex", t.buttonHex)
        put("iconHex", t.iconHex)
        put("textHex", t.textHex)
        put("borderHex", t.borderHex)
        put("shadowHex", t.shadowHex)
        put("sliderHex", t.sliderHex)
        put("progressBarHex", t.progressBarHex)
        put("selectedTabHex", t.selectedTabHex)
        put("navBarHex", t.navBarHex)
        put("cornerRadiusDp", t.cornerRadiusDp.toDouble())
        put("borderWidthDp", t.borderWidthDp.toDouble())
        put("shadowOffsetDp", t.shadowOffsetDp.toDouble())
    }

    private fun parseSettingsJson(jsonStr: String): PlayerSettings? {
        return try {
            val json = JSONObject(jsonStr)
            val uiInterfaceStyle = parseEnum(json.optString("uiInterfaceStyle"), UiInterfaceStyle.IOS_26)
            val themePalette = parseEnum(json.optString("themePalette"), ThemePaletteOption.KOMI_INDUSTRIAL)
            val bgTheme = parseEnum(json.optString("bgTheme"), BackgroundThemeMode.LIGHT)
            val accentTheme = parseEnum(json.optString("accentTheme"), AccentColorTheme.KOMI_RED)
            val typographyOption = parseEnum(json.optString("typographyOption"), AppTypographyOption.INDUSTRIAL_CONDENSED)
            val appIcon = parseEnum(json.optString("appIcon"), CustomAppIcon.ORIGINAL_SONIQ)
            val eqBandsMode = parseEnum(json.optString("eqBandsMode"), EqualizerBandsMode.BANDS_10)
            val artworkStyle = parseEnum(json.optString("artworkStyle"), ArtworkStyle.FLOATING_GLASS)
            val playerLayout = parseEnum(json.optString("playerLayout"), PlayerLayout.CLASSIC_PLAYER)
            val navBarStyle = parseEnum(json.optString("navBarStyle"), NavigationBarStyle.FLOATING_PILL)
            val visualizerType = parseEnum(json.optString("visualizerType"), VisualizerType.SPECTRUM_BARS)

            // Navigation tab customization
            val validTabs = NavTabId.entries.map { it.name }.toSet()
            val navOrderArr = json.optJSONArray("navTabOrder")
            val parsedOrder = if (navOrderArr != null) {
                List(navOrderArr.length()) { navOrderArr.optString(it) }
                    .filter { it in validTabs }
                    .distinct()
            } else emptyList()
            val finalNavOrder = parsedOrder + validTabs.filterNot { it in parsedOrder }

            val hiddenTabsArr = json.optJSONArray("hiddenNavTabs")
            val parsedHidden = if (hiddenTabsArr != null) {
                List(hiddenTabsArr.length()) { hiddenTabsArr.optString(it) }
                    .filter { it in validTabs && it != NavTabId.SETTINGS.name }
                    .toSet()
            } else emptySet()

            // Lyrics Settings
            val lyricsJson = json.optJSONObject("lyricsSettings")
            val lyricsSettings = if (lyricsJson != null) {
                LyricsCustomizationSettings(
                    fontFamily = parseEnum(lyricsJson.optString("fontFamily"), LyricsFontFamily.ROBOTO_CONDENSED),
                    fontSizeSp = lyricsJson.optDouble("fontSizeSp", 24.0).toFloat().coerceIn(14f, 40f),
                    lineSpacingFactor = lyricsJson.optDouble("lineSpacingFactor", 1.35).toFloat().coerceIn(1.0f, 2.2f),
                    letterSpacingSp = lyricsJson.optDouble("letterSpacingSp", 0.2).toFloat(),
                    alignment = parseEnum(lyricsJson.optString("alignment"), LyricsAlignment.CENTER),
                    fontWeight = parseEnum(lyricsJson.optString("fontWeight"), LyricsFontWeight.BOLD),
                    textOpacity = lyricsJson.optDouble("textOpacity", 0.95).toFloat().coerceIn(0.3f, 1.0f),
                    highlightColor = parseEnum(lyricsJson.optString("highlightColor"), LyricsHighlightColor.HOT_PINK),
                    customActiveColorHex = lyricsJson.optString("customActiveColorHex", ""),
                    customUnfocusedColorHex = lyricsJson.optString("customUnfocusedColorHex", ""),
                    currentLyricGlowEnabled = lyricsJson.optBoolean("currentLyricGlowEnabled", true),
                    glowIntensity = lyricsJson.optDouble("glowIntensity", 0.85).toFloat().coerceIn(0f, 1f),
                    inactiveBlurDp = lyricsJson.optDouble("inactiveBlurDp", 0.0).toFloat().coerceIn(0f, 12f),
                    backgroundStyle = parseEnum(lyricsJson.optString("backgroundStyle"), LyricsBackgroundStyle.THEME_SOLID),
                    animationStyle = parseEnum(lyricsJson.optString("animationStyle"), LyricsAnimationStyle.SMOOTH_SPRING),
                    autoScrollEnabled = lyricsJson.optBoolean("autoScrollEnabled", true),
                    autoScrollSpeed = lyricsJson.optDouble("autoScrollSpeed", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                    studioFontOverride = lyricsJson.optString("studioFontOverride", "").takeIf { it.isNotBlank() }?.let {
                        parseEnum(it, SoniqFontFamily.ROBOTO_CONDENSED)
                    },
                    defaultOffsetMs = lyricsJson.optLong("defaultOffsetMs", 0L).coerceIn(-5000L, 5000L),
                    fullScreenMode = lyricsJson.optBoolean("fullScreenMode", false),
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

            val homeSortOption = parseEnum(json.optString("homeSortOption"), HomeSortOption.RECENTLY_ADDED)

            val customOrderArr = json.optJSONArray("customSongOrderIds")
            val customSongOrderIds = if (customOrderArr != null) {
                List(customOrderArr.length()) { idx -> customOrderArr.optString(idx) }
                    .filter { it.isNotBlank() }
                    .distinct()
            } else emptyList()

            val preferredRefreshRate = parseEnum(json.optString("preferredRefreshRate"), RefreshRateOption.AUTO)

            val isAnimationsEnabledFlag = json.optBoolean("isAnimationsEnabled", true)
            val animationPerformanceMode = run {
                val raw = json.optString("animationPerformanceMode", "")
                if (raw.isNotBlank()) {
                    parseEnum(raw, AnimationPerformanceMode.FULL)
                } else {
                    if (isAnimationsEnabledFlag) AnimationPerformanceMode.FULL else AnimationPerformanceMode.DISABLED_NON_ESSENTIAL
                }
            }

            // Deep Customization Engine fields
            val appThemePreset = parseEnum(json.optString("appThemePreset"), AppThemePreset.KOMI_INDUSTRIAL)
            val activeCustomTheme = parseStudioTheme(json.optJSONObject("activeCustomTheme"))
            val savedThemesArr = json.optJSONArray("savedCustomThemes")
            val savedCustomThemes = if (savedThemesArr != null) {
                List(savedThemesArr.length()) { idx -> parseStudioTheme(savedThemesArr.optJSONObject(idx)) }
            } else emptyList()

            val homeJson = json.optJSONObject("homeCustomization")
            val homeCustomization = if (homeJson != null) {
                val orderArr = homeJson.optJSONArray("sectionOrder")
                val parsedSecOrder = if (orderArr != null) {
                    List(orderArr.length()) { idx ->
                        try { HomeSectionId.valueOf(orderArr.optString(idx)) } catch (_: Exception) { null }
                    }.filterNotNull().distinct()
                } else emptyList()
                val fullOrder = parsedSecOrder + HomeSectionId.entries.filterNot { it in parsedSecOrder }
                val customTitlesObj = homeJson.optJSONObject("customSectionTitles")
                val customTitlesMap = mutableMapOf<HomeSectionId, String>()
                if (customTitlesObj != null) {
                    val keys = customTitlesObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val sec = try { HomeSectionId.valueOf(k) } catch (_: Exception) { null }
                        val v = customTitlesObj.optString(k, "")
                        if (sec != null && v.isNotBlank()) customTitlesMap[sec] = v
                    }
                }
                HomeCustomizationSettings(
                    sectionOrder = fullOrder,
                    showRecentlyPlayed = homeJson.optBoolean("showRecentlyPlayed", false),
                    showRecentlyAdded = homeJson.optBoolean("showRecentlyAdded", false),
                    showFavouriteSongs = homeJson.optBoolean("showFavouriteSongs", false),
                    showAlbums = homeJson.optBoolean("showAlbums", false),
                    showArtists = homeJson.optBoolean("showArtists", false),
                    showPlaylists = homeJson.optBoolean("showPlaylists", false),
                    showRecommendedLocal = homeJson.optBoolean("showRecommendedLocal", false),
                    showAllSongs = homeJson.optBoolean("showAllSongs", true),
                    layoutMode = parseEnum(homeJson.optString("layoutMode"), HomeLayoutMode.LIST),
                    gridColumns = homeJson.optInt("gridColumns", 2).coerceIn(2, 4),
                    songCardStyle = parseEnum(homeJson.optString("songCardStyle"), SongCardStyle.NEO_BRUTAL),
                    artworkSizeDp = homeJson.optInt("artworkSizeDp", 46).coerceIn(36, 72),
                    sectionSpacingDp = homeJson.optInt("sectionSpacingDp", 10).coerceIn(4, 24),
                    customSectionTitles = customTitlesMap,
                    compactMode = homeJson.optBoolean("compactMode", false),
                    cardCornerRadiusDp = homeJson.optInt("cardCornerRadiusDp", -1).coerceIn(-1, 24)
                )
            } else HomeCustomizationSettings()

            val playerCustJson = json.optJSONObject("playerCustomization")
            val playerCustomization = if (playerCustJson != null) {
                PlayerCustomizationSettings(
                    layoutStyle = parseEnum(playerCustJson.optString("layoutStyle"), FullPlayerLayoutStyle.KOMI_CLASSIC),
                    artworkSizeFraction = playerCustJson.optDouble("artworkSizeFraction", 0.68).toFloat().coerceIn(0.45f, 0.92f),
                    artworkCornerRadiusDp = playerCustJson.optInt("artworkCornerRadiusDp", 5).coerceIn(0, 36),
                    backgroundStyle = parseEnum(playerCustJson.optString("backgroundStyle"), PlayerBackgroundStyle.SOLID_THEME),
                    buttonShape = parseEnum(playerCustJson.optString("buttonShape"), PlayerButtonShape.RECTANGULAR),
                    buttonColorHex = playerCustJson.optString("buttonColorHex", ""),
                    progressBarStyle = parseEnum(playerCustJson.optString("progressBarStyle"), ProgressBarStyle.NEO_BRUTAL_BLOCK),
                    controlArrangement = parseEnum(playerCustJson.optString("controlArrangement"), PlaybackControlArrangement.CLASSIC_5_BTN),
                    controlPosition = parseEnum(playerCustJson.optString("controlPosition"), PlayerControlPosition.STANDARD_BOTTOM),
                    titleFontSizeSp = playerCustJson.optDouble("titleFontSizeSp", 18.0).toFloat().coerceIn(14f, 28f),
                    titleBold = playerCustJson.optBoolean("titleBold", true),
                    artistFontSizeSp = playerCustJson.optDouble("artistFontSizeSp", 15.0).toFloat().coerceIn(11f, 20f),
                    miniPlayerHeightDp = playerCustJson.optInt("miniPlayerHeightDp", 58).coerceIn(50, 80),
                    miniPlayerArtworkSizeDp = playerCustJson.optInt("miniPlayerArtworkSizeDp", 40).coerceIn(32, 56),
                    playerAnimationsEnabled = playerCustJson.optBoolean("playerAnimationsEnabled", true),
                    showAlbumInfo = playerCustJson.optBoolean("showAlbumInfo", true),
                    showQualityBadge = playerCustJson.optBoolean("showQualityBadge", true),
                    centerTrackInfo = playerCustJson.optBoolean("centerTrackInfo", true)
                )
            } else PlayerCustomizationSettings()

            val navCustJson = json.optJSONObject("navCustomization")
            val navCustomization = if (navCustJson != null) {
                val labelsObj = navCustJson.optJSONObject("customLabels")
                val labelsMap = mutableMapOf<String, String>()
                if (labelsObj != null) {
                    val keys = labelsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = labelsObj.optString(k, "")
                        if (v.isNotBlank()) labelsMap[k] = v
                    }
                }
                NavigationCustomizationSettings(
                    layoutMode = parseEnum(navCustJson.optString("layoutMode"), NavigationLayoutMode.BOTTOM_FLOATING),
                    iconPack = parseEnum(navCustJson.optString("iconPack"), NavIconPack.DEFAULT_FILLED),
                    customLabels = labelsMap,
                    selectedIconColorHex = navCustJson.optString("selectedIconColorHex", ""),
                    unselectedIconColorHex = navCustJson.optString("unselectedIconColorHex", ""),
                    navBarBgHex = navCustJson.optString("navBarBgHex", ""),
                    selectedTabBgHex = navCustJson.optString("selectedTabBgHex", ""),
                    showLabels = navCustJson.optBoolean("showLabels", true),
                    navBarHeightDp = navCustJson.optInt("navBarHeightDp", 64).coerceIn(50, 84),
                    compactMode = navCustJson.optBoolean("compactMode", false),
                    navAnimationStyle = parseEnum(navCustJson.optString("navAnimationStyle"), NavAnimationStyle.SPRING_SCALE)
                )
            } else NavigationCustomizationSettings()

            val iconCustJson = json.optJSONObject("iconCustomization")
            val iconCustomization = if (iconCustJson != null) {
                IconCustomizationSettings(
                    iconStyle = parseEnum(iconCustJson.optString("iconStyle"), AppIconStyleOption.FILLED),
                    playerIconPack = parseEnum(iconCustJson.optString("playerIconPack"), PlayerIconPack.CLASSIC),
                    iconSizeScale = iconCustJson.optDouble("iconSizeScale", 1.0).toFloat().coerceIn(0.85f, 1.25f),
                    accentHexOverride = iconCustJson.optString("accentHexOverride", "")
                )
            } else IconCustomizationSettings()

            val granAnimJson = json.optJSONObject("granularAnimations")
            val granularAnimations = if (granAnimJson != null) {
                GranularAnimationSettings(
                    smoothTransitions = granAnimJson.optBoolean("smoothTransitions", true),
                    albumArtworkAnimations = granAnimJson.optBoolean("albumArtworkAnimations", true),
                    playerTransitions = granAnimJson.optBoolean("playerTransitions", true),
                    lyricsAnimations = granAnimJson.optBoolean("lyricsAnimations", true),
                    buttonAnimations = granAnimJson.optBoolean("buttonAnimations", true),
                    screenOpeningAnimations = granAnimJson.optBoolean("screenOpeningAnimations", true),
                    miniPlayerExpansionAnimations = granAnimJson.optBoolean("miniPlayerExpansionAnimations", true)
                )
            } else GranularAnimationSettings()

            val dispCustJson = json.optJSONObject("displayCustomization")
            val displayCustomization = if (dispCustJson != null) {
                DisplayCustomizationSettings(
                    fontScale = dispCustJson.optDouble("fontScale", 1.0).toFloat().coerceIn(0.85f, 1.35f),
                    densityScale = dispCustJson.optDouble("densityScale", 1.0).toFloat().coerceIn(0.90f, 1.15f),
                    interfaceScaleMode = parseEnum(dispCustJson.optString("interfaceScaleMode"), InterfaceScaleMode.STANDARD),
                    reducedMotion = dispCustJson.optBoolean("reducedMotion", false),
                    batteryFriendlyMode = dispCustJson.optBoolean("batteryFriendlyMode", false)
                )
            } else DisplayCustomizationSettings()

            val fontStudioJson = json.optJSONObject("fontStudioSettings")
            val fontStudioSettings = if (fontStudioJson != null) {
                FontStudioSettings(
                    useCustomStudioFonts = fontStudioJson.optBoolean("useCustomStudioFonts", false),
                    appWideFont = parseEnum(fontStudioJson.optString("appWideFont"), SoniqFontFamily.ROBOTO_CONDENSED),
                    headingFont = parseEnum(fontStudioJson.optString("headingFont"), SoniqFontFamily.OSWALD),
                    songTitleFont = parseEnum(fontStudioJson.optString("songTitleFont"), SoniqFontFamily.ROBOTO_CONDENSED),
                    artistFont = parseEnum(fontStudioJson.optString("artistFont"), SoniqFontFamily.ROBOTO_CONDENSED),
                    albumNameFont = parseEnum(fontStudioJson.optString("albumNameFont"), SoniqFontFamily.ROBOTO_CONDENSED),
                    buttonFont = parseEnum(fontStudioJson.optString("buttonFont"), SoniqFontFamily.OSWALD),
                    settingsFont = parseEnum(fontStudioJson.optString("settingsFont"), SoniqFontFamily.ROBOTO_CONDENSED),
                    playerFont = parseEnum(fontStudioJson.optString("playerFont"), SoniqFontFamily.OSWALD),
                    lyricsFont = parseEnum(fontStudioJson.optString("lyricsFont"), SoniqFontFamily.ROBOTO_CONDENSED),
                    navigationFont = parseEnum(fontStudioJson.optString("navigationFont"), SoniqFontFamily.ROBOTO_CONDENSED),
                    fontSizeScale = fontStudioJson.optDouble("fontSizeScale", 1.0).toFloat().coerceIn(0.85f, 1.30f),
                    fontWeight = parseEnum(fontStudioJson.optString("fontWeight"), FontWeightPreset.BOLD),
                    letterSpacingSp = fontStudioJson.optDouble("letterSpacingSp", 0.0).toFloat().coerceIn(-0.5f, 2.5f),
                    lineHeightMultiplier = fontStudioJson.optDouble("lineHeightMultiplier", 1.25).toFloat().coerceIn(1.0f, 1.8f),
                    italicEnabled = fontStudioJson.optBoolean("italicEnabled", false)
                )
            } else FontStudioSettings()

            val themeScheduleJson = json.optJSONObject("themeSchedule")
            val themeSchedule = if (themeScheduleJson != null) {
                ThemeScheduleSettings(
                    enabled = themeScheduleJson.optBoolean("enabled", false),
                    dayStartHour = themeScheduleJson.optInt("dayStartHour", 7).coerceIn(0, 23),
                    nightStartHour = themeScheduleJson.optInt("nightStartHour", 19).coerceIn(0, 23),
                    dayPreset = parseEnum(themeScheduleJson.optString("dayPreset"), AppThemePreset.KOMI_INDUSTRIAL),
                    nightPreset = parseEnum(themeScheduleJson.optString("nightPreset"), AppThemePreset.AMOLED_BLACK)
                )
            } else ThemeScheduleSettings()

            val visCustJson = json.optJSONObject("visualizerCustomization")
            val visualizerCustomization = if (visCustJson != null) {
                VisualizerCustomizationSettings(
                    enabled = visCustJson.optBoolean("enabled", true),
                    position = parseEnum(visCustJson.optString("position"), VisualizerPosition.PLAYER_CARD_BOTTOM),
                    primaryColorHex = visCustJson.optString("primaryColorHex", ""),
                    secondaryColorHex = visCustJson.optString("secondaryColorHex", ""),
                    animationSpeed = visCustJson.optDouble("animationSpeed", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                    barSizeDp = visCustJson.optDouble("barSizeDp", 4.0).toFloat().coerceIn(2f, 10f),
                    sensitivity = visCustJson.optDouble("sensitivity", 1.0).toFloat().coerceIn(0.4f, 2.2f),
                    backgroundAlpha = visCustJson.optDouble("backgroundAlpha", 0.16).toFloat().coerceIn(0f, 0.85f)
                )
            } else VisualizerCustomizationSettings()

            val gestureJson = json.optJSONObject("gestureCustomization")
            val gestureCustomization = if (gestureJson != null) {
                GestureCustomizationSettings(
                    gesturesEnabled = gestureJson.optBoolean("gesturesEnabled", true),
                    swipeLeftAction = parseEnum(gestureJson.optString("swipeLeftAction"), GestureAction.NEXT_TRACK),
                    swipeRightAction = parseEnum(gestureJson.optString("swipeRightAction"), GestureAction.PREVIOUS_TRACK),
                    doubleTapArtworkAction = parseEnum(gestureJson.optString("doubleTapArtworkAction"), GestureAction.TOGGLE_PLAY_PAUSE),
                    longPressArtworkAction = parseEnum(gestureJson.optString("longPressArtworkAction"), GestureAction.TOGGLE_FAVORITE),
                    swipeDownAction = parseEnum(gestureJson.optString("swipeDownAction"), GestureAction.MINIMIZE_PLAYER),
                    swipeUpAction = parseEnum(gestureJson.optString("swipeUpAction"), GestureAction.OPEN_LYRICS)
                )
            } else GestureCustomizationSettings()

            val advPbJson = json.optJSONObject("advancedPlayback")
            val advancedPlayback = if (advPbJson != null) {
                AdvancedPlaybackSettings(
                    fadeInMs = advPbJson.optInt("fadeInMs", 350).coerceIn(0, 3000),
                    fadeOutMs = advPbJson.optInt("fadeOutMs", 350).coerceIn(0, 3000),
                    resumePlaybackPosition = advPbJson.optBoolean("resumePlaybackPosition", true),
                    lastPlayedTrackId = advPbJson.optString("lastPlayedTrackId", ""),
                    lastPlaybackPositionMs = advPbJson.optLong("lastPlaybackPositionMs", 0L).coerceAtLeast(0L),
                    autoPlayOnHeadphones = advPbJson.optBoolean("autoPlayOnHeadphones", false),
                    pauseOnHeadphonesDisconnect = advPbJson.optBoolean("pauseOnHeadphonesDisconnect", true),
                    bluetoothAutoPlay = advPbJson.optBoolean("bluetoothAutoPlay", false),
                    bluetoothShowTrackMeta = advPbJson.optBoolean("bluetoothShowTrackMeta", true),
                    shuffleBehaviour = parseEnum(advPbJson.optString("shuffleBehaviour"), ShuffleBehaviour.STANDARD),
                    repeatBehaviour = parseEnum(advPbJson.optString("repeatBehaviour"), RepeatBehaviour.STANDARD_CYCLE),
                    sleepTimerDefaultMinutes = advPbJson.optInt("sleepTimerDefaultMinutes", 30).coerceIn(5, 180),
                    sleepTimerFadeOut = advPbJson.optBoolean("sleepTimerFadeOut", true)
                )
            } else AdvancedPlaybackSettings()

            val profilesArr = json.optJSONArray("savedProfiles")
            val savedProfiles = if (profilesArr != null) {
                List(profilesArr.length()) { idx ->
                    val po = profilesArr.optJSONObject(idx)
                    if (po != null) {
                        CustomizationProfile(
                            id = po.optString("id", "profile_$idx"),
                            name = po.optString("name", "Profile ${idx + 1}"),
                            createdAtMs = po.optLong("createdAtMs", 0L),
                            snapshotJson = po.optString("snapshotJson", "{}")
                        )
                    } else null
                }.filterNotNull()
            } else emptyList()

            val activeProfileId = json.optString("activeProfileId", "").ifBlank { null }

            val gainsArr = json.optJSONArray("eqBandGains")
            val eqBandGains = if (gainsArr != null && gainsArr.length() == 10) {
                List(10) { idx -> gainsArr.optDouble(idx, 0.0).toFloat().coerceIn(-12f, 12f) }
            } else List(10) { 0f }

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
                animationPerformanceMode = animationPerformanceMode,
                appThemePreset = appThemePreset,
                activeCustomTheme = activeCustomTheme,
                savedCustomThemes = savedCustomThemes,
                homeCustomization = homeCustomization,
                playerCustomization = playerCustomization,
                navCustomization = navCustomization,
                iconCustomization = iconCustomization,
                granularAnimations = granularAnimations,
                displayCustomization = displayCustomization,
                fontStudioSettings = fontStudioSettings,
                themeSchedule = themeSchedule,
                visualizerCustomization = visualizerCustomization,
                gestureCustomization = gestureCustomization,
                advancedPlayback = advancedPlayback,
                activeProfileId = activeProfileId,
                savedProfiles = savedProfiles,
                showPlaybackNotifications = json.optBoolean("showPlaybackNotifications", true),
                showLockScreenControls = json.optBoolean("showLockScreenControls", true),
                showNotificationArtwork = json.optBoolean("showNotificationArtwork", true),
                isEqEnabled = json.optBoolean("isEqEnabled", true),
                eqBandGains = eqBandGains,
                activePresetName = json.optString("activePresetName", "Flat").ifBlank { "Flat" },
                isVirtualSurroundEnabled = json.optBoolean("isVirtualSurroundEnabled", true)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun serializeSettingsToJsonObject(
        settings: PlayerSettings,
        includeProfiles: Boolean = true
    ): JSONObject = JSONObject().apply {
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

        val lyr = settings.lyricsSettings
        put("lyricsSettings", JSONObject().apply {
            put("fontFamily", lyr.fontFamily.name)
            put("fontSizeSp", lyr.fontSizeSp.toDouble())
            put("lineSpacingFactor", lyr.lineSpacingFactor.toDouble())
            put("letterSpacingSp", lyr.letterSpacingSp.toDouble())
            put("alignment", lyr.alignment.name)
            put("fontWeight", lyr.fontWeight.name)
            put("textOpacity", lyr.textOpacity.toDouble())
            put("highlightColor", lyr.highlightColor.name)
            put("customActiveColorHex", lyr.customActiveColorHex)
            put("customUnfocusedColorHex", lyr.customUnfocusedColorHex)
            put("currentLyricGlowEnabled", lyr.currentLyricGlowEnabled)
            put("glowIntensity", lyr.glowIntensity.toDouble())
            put("inactiveBlurDp", lyr.inactiveBlurDp.toDouble())
            put("backgroundStyle", lyr.backgroundStyle.name)
            put("animationStyle", lyr.animationStyle.name)
            put("autoScrollEnabled", lyr.autoScrollEnabled)
            put("autoScrollSpeed", lyr.autoScrollSpeed.toDouble())
            put("studioFontOverride", lyr.studioFontOverride?.name ?: "")
            put("defaultOffsetMs", lyr.defaultOffsetMs)
            put("fullScreenMode", lyr.fullScreenMode)
            put("isWordByWordKaraokeEnabled", lyr.isWordByWordKaraokeEnabled)
            put("showTranslation", lyr.showTranslation)
            put("autoDisplayLyrics", lyr.autoDisplayLyrics)
        })

        val offsetsJson = JSONObject()
        settings.songLyricsOffsets.forEach { (k, v) -> offsetsJson.put(k, v) }
        put("songLyricsOffsets", offsetsJson)

        val scanner = settings.smartScannerSettings
        put("smartScannerSettings", JSONObject().apply {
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
        })

        put("homeSortOption", settings.homeSortOption.name)
        put("homeSortAscending", settings.homeSortAscending)
        put("customSongOrderIds", JSONArray(settings.customSongOrderIds.distinct()))
        put("preferredRefreshRate", settings.preferredRefreshRate.name)
        put("animationPerformanceMode", settings.animationPerformanceMode.name)

        // Deep Customization Engine serialization
        put("appThemePreset", settings.appThemePreset.name)
        put("activeCustomTheme", serializeStudioTheme(settings.activeCustomTheme))
        put("savedCustomThemes", JSONArray().apply {
            settings.savedCustomThemes.forEach { put(serializeStudioTheme(it)) }
        })

        val h = settings.homeCustomization
        put("homeCustomization", JSONObject().apply {
            put("sectionOrder", JSONArray(h.sectionOrder.map { it.name }))
            put("showRecentlyPlayed", h.showRecentlyPlayed)
            put("showRecentlyAdded", h.showRecentlyAdded)
            put("showFavouriteSongs", h.showFavouriteSongs)
            put("showAlbums", h.showAlbums)
            put("showArtists", h.showArtists)
            put("showPlaylists", h.showPlaylists)
            put("showRecommendedLocal", h.showRecommendedLocal)
            put("showAllSongs", h.showAllSongs)
            put("layoutMode", h.layoutMode.name)
            put("gridColumns", h.gridColumns)
            put("songCardStyle", h.songCardStyle.name)
            put("artworkSizeDp", h.artworkSizeDp)
            put("sectionSpacingDp", h.sectionSpacingDp)
            put("customSectionTitles", JSONObject().apply {
                h.customSectionTitles.forEach { (sec, title) -> put(sec.name, title) }
            })
            put("compactMode", h.compactMode)
            put("cardCornerRadiusDp", h.cardCornerRadiusDp)
        })

        val pc = settings.playerCustomization
        put("playerCustomization", JSONObject().apply {
            put("layoutStyle", pc.layoutStyle.name)
            put("artworkSizeFraction", pc.artworkSizeFraction.toDouble())
            put("artworkCornerRadiusDp", pc.artworkCornerRadiusDp)
            put("backgroundStyle", pc.backgroundStyle.name)
            put("buttonShape", pc.buttonShape.name)
            put("buttonColorHex", pc.buttonColorHex)
            put("progressBarStyle", pc.progressBarStyle.name)
            put("controlArrangement", pc.controlArrangement.name)
            put("controlPosition", pc.controlPosition.name)
            put("titleFontSizeSp", pc.titleFontSizeSp.toDouble())
            put("titleBold", pc.titleBold)
            put("artistFontSizeSp", pc.artistFontSizeSp.toDouble())
            put("miniPlayerHeightDp", pc.miniPlayerHeightDp)
            put("miniPlayerArtworkSizeDp", pc.miniPlayerArtworkSizeDp)
            put("playerAnimationsEnabled", pc.playerAnimationsEnabled)
            put("showAlbumInfo", pc.showAlbumInfo)
            put("showQualityBadge", pc.showQualityBadge)
            put("centerTrackInfo", pc.centerTrackInfo)
        })

        val nc = settings.navCustomization
        put("navCustomization", JSONObject().apply {
            put("layoutMode", nc.layoutMode.name)
            put("iconPack", nc.iconPack.name)
            put("customLabels", JSONObject().apply {
                nc.customLabels.forEach { (k, v) -> put(k, v) }
            })
            put("selectedIconColorHex", nc.selectedIconColorHex)
            put("unselectedIconColorHex", nc.unselectedIconColorHex)
            put("navBarBgHex", nc.navBarBgHex)
            put("selectedTabBgHex", nc.selectedTabBgHex)
            put("showLabels", nc.showLabels)
            put("navBarHeightDp", nc.navBarHeightDp)
            put("compactMode", nc.compactMode)
            put("navAnimationStyle", nc.navAnimationStyle.name)
        })

        val ic = settings.iconCustomization
        put("iconCustomization", JSONObject().apply {
            put("iconStyle", ic.iconStyle.name)
            put("playerIconPack", ic.playerIconPack.name)
            put("iconSizeScale", ic.iconSizeScale.toDouble())
            put("accentHexOverride", ic.accentHexOverride)
        })

        val ga = settings.granularAnimations
        put("granularAnimations", JSONObject().apply {
            put("smoothTransitions", ga.smoothTransitions)
            put("albumArtworkAnimations", ga.albumArtworkAnimations)
            put("playerTransitions", ga.playerTransitions)
            put("lyricsAnimations", ga.lyricsAnimations)
            put("buttonAnimations", ga.buttonAnimations)
            put("screenOpeningAnimations", ga.screenOpeningAnimations)
            put("miniPlayerExpansionAnimations", ga.miniPlayerExpansionAnimations)
        })

        val dc = settings.displayCustomization
        put("displayCustomization", JSONObject().apply {
            put("fontScale", dc.fontScale.toDouble())
            put("densityScale", dc.densityScale.toDouble())
            put("interfaceScaleMode", dc.interfaceScaleMode.name)
            put("reducedMotion", dc.reducedMotion)
            put("batteryFriendlyMode", dc.batteryFriendlyMode)
        })

        val fs = settings.fontStudioSettings
        put("fontStudioSettings", JSONObject().apply {
            put("useCustomStudioFonts", fs.useCustomStudioFonts)
            put("appWideFont", fs.appWideFont.name)
            put("headingFont", fs.headingFont.name)
            put("songTitleFont", fs.songTitleFont.name)
            put("artistFont", fs.artistFont.name)
            put("albumNameFont", fs.albumNameFont.name)
            put("buttonFont", fs.buttonFont.name)
            put("settingsFont", fs.settingsFont.name)
            put("playerFont", fs.playerFont.name)
            put("lyricsFont", fs.lyricsFont.name)
            put("navigationFont", fs.navigationFont.name)
            put("fontSizeScale", fs.fontSizeScale.toDouble())
            put("fontWeight", fs.fontWeight.name)
            put("letterSpacingSp", fs.letterSpacingSp.toDouble())
            put("lineHeightMultiplier", fs.lineHeightMultiplier.toDouble())
            put("italicEnabled", fs.italicEnabled)
        })

        val ts = settings.themeSchedule
        put("themeSchedule", JSONObject().apply {
            put("enabled", ts.enabled)
            put("dayStartHour", ts.dayStartHour)
            put("nightStartHour", ts.nightStartHour)
            put("dayPreset", ts.dayPreset.name)
            put("nightPreset", ts.nightPreset.name)
        })

        val vc = settings.visualizerCustomization
        put("visualizerCustomization", JSONObject().apply {
            put("enabled", vc.enabled)
            put("position", vc.position.name)
            put("primaryColorHex", vc.primaryColorHex)
            put("secondaryColorHex", vc.secondaryColorHex)
            put("animationSpeed", vc.animationSpeed.toDouble())
            put("barSizeDp", vc.barSizeDp.toDouble())
            put("sensitivity", vc.sensitivity.toDouble())
            put("backgroundAlpha", vc.backgroundAlpha.toDouble())
        })

        val gc = settings.gestureCustomization
        put("gestureCustomization", JSONObject().apply {
            put("gesturesEnabled", gc.gesturesEnabled)
            put("swipeLeftAction", gc.swipeLeftAction.name)
            put("swipeRightAction", gc.swipeRightAction.name)
            put("doubleTapArtworkAction", gc.doubleTapArtworkAction.name)
            put("longPressArtworkAction", gc.longPressArtworkAction.name)
            put("swipeDownAction", gc.swipeDownAction.name)
            put("swipeUpAction", gc.swipeUpAction.name)
        })

        val ap = settings.advancedPlayback
        put("advancedPlayback", JSONObject().apply {
            put("fadeInMs", ap.fadeInMs)
            put("fadeOutMs", ap.fadeOutMs)
            put("resumePlaybackPosition", ap.resumePlaybackPosition)
            put("lastPlayedTrackId", ap.lastPlayedTrackId)
            put("lastPlaybackPositionMs", ap.lastPlaybackPositionMs)
            put("autoPlayOnHeadphones", ap.autoPlayOnHeadphones)
            put("pauseOnHeadphonesDisconnect", ap.pauseOnHeadphonesDisconnect)
            put("bluetoothAutoPlay", ap.bluetoothAutoPlay)
            put("bluetoothShowTrackMeta", ap.bluetoothShowTrackMeta)
            put("shuffleBehaviour", ap.shuffleBehaviour.name)
            put("repeatBehaviour", ap.repeatBehaviour.name)
            put("sleepTimerDefaultMinutes", ap.sleepTimerDefaultMinutes)
            put("sleepTimerFadeOut", ap.sleepTimerFadeOut)
        })

        put("showPlaybackNotifications", settings.showPlaybackNotifications)
        put("showLockScreenControls", settings.showLockScreenControls)
        put("showNotificationArtwork", settings.showNotificationArtwork)
        put("isEqEnabled", settings.isEqEnabled)
        put("eqBandGains", JSONArray().apply { settings.eqBandGains.forEach { put(it.toDouble()) } })
        put("activePresetName", settings.activePresetName)
        put("isVirtualSurroundEnabled", settings.isVirtualSurroundEnabled)

        if (includeProfiles) {
            put("activeProfileId", settings.activeProfileId ?: "")
            put("savedProfiles", JSONArray().apply {
                settings.savedProfiles.forEach { prof ->
                    put(JSONObject().apply {
                        put("id", prof.id)
                        put("name", prof.name)
                        put("createdAtMs", prof.createdAtMs)
                        put("snapshotJson", prof.snapshotJson)
                    })
                }
            })
        }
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
