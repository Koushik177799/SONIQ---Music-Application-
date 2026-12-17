package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.AudioEngine
import com.example.data.audio.LocalLyricsParser
import com.example.data.audio.PlaybackState
import com.example.data.audio.RepeatMode
import com.example.data.audio.TrackSorter
import com.example.data.model.ArtworkStyle
import com.example.data.model.CustomAppIcon
import com.example.data.model.CustomEqualizerPreset
import com.example.data.model.EqualizerBandsMode
import com.example.data.model.HomeSortOption
import com.example.data.model.ListeningStatistics
import com.example.data.model.LocalAlbum
import com.example.data.model.LocalArtist
import com.example.data.model.LocalFolder
import com.example.data.model.LocalGenre
import com.example.data.model.LyricsAlignment
import com.example.data.model.LyricsCustomizationSettings
import com.example.data.model.LyricsFontWeight
import com.example.data.model.LyricsHighlightColor
import com.example.data.model.LyricsLine
import com.example.data.model.NavigationBarStyle
import com.example.data.model.PlayerLayout
import com.example.data.model.PlayerSettings
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.data.model.UiInterfaceStyle
import com.example.data.model.UpdateCheckState
import com.example.data.model.VisualizerType
import com.example.data.repository.MusicRepository
import com.example.data.repository.UpdateRepository
import com.example.data.service.MusicPlaybackService
import com.example.ui.theme.AccentColorTheme
import com.example.ui.theme.AppTypographyOption
import com.example.ui.theme.BackgroundThemeMode
import com.example.ui.theme.ThemePaletteOption
import com.example.util.AppIconManager
import com.example.util.AppIconVariant
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray

import android.content.IntentSender
import androidx.compose.runtime.Immutable
import com.example.data.audio.DuplicateDetectionEngine
import com.example.data.model.AnimationPerformanceMode
import com.example.data.model.BitrateFilterTier
import com.example.data.model.DuplicateGroup
import com.example.data.model.ExcludedAudioEntity
import com.example.data.model.ExclusionCategory
import com.example.data.model.LibraryQualityFilter
import com.example.data.model.RefreshRateOption
import com.example.data.model.ScanProgressState
import com.example.data.model.ScanReport
import com.example.data.model.SmartScannerSettings
import com.example.data.model.UserOverrideDecision
import com.example.data.repository.FileDeleteResult
import com.example.util.DisplayRefreshRateManager
import com.example.util.DisplayRefreshRateState
import com.example.util.PerformanceMetricsSnapshot
import com.example.util.SoniqPerformanceMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.util.Locale

enum class MainNavDestination {
    HOME, LIBRARY, SEARCH, SETTINGS, EQUALIZER
}

/**
 * Lightweight playback header slice that changes ONLY when the active track,
 * play/pause status, or buffering status changes — completely insulated from
 * 200ms progress position ticks so list screens never recompose 5x/second.
 */
@Immutable
data class NowPlayingMeta(
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false
)

@Immutable
data class SearchResultsSnapshot(
    val query: String = "",
    val songs: List<Track> = emptyList(),
    val albums: List<LocalAlbum> = emptyList(),
    val artists: List<LocalArtist> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val folders: List<LocalFolder> = emptyList()
) {
    val hasAnyResults: Boolean
        get() = songs.isNotEmpty() || albums.isNotEmpty() || artists.isNotEmpty() ||
            playlists.isNotEmpty() || folders.isNotEmpty()
}

private data class IndexedTrack(
    val track: Track,
    val titleLower: String,
    val artistLower: String,
    val albumLower: String,
    val folderLower: String,
    val lyricsLower: String,
    val genreLower: String
)

@Immutable
data class RootShellState(
    val preferredRefreshRate: RefreshRateOption = RefreshRateOption.AUTO,
    val animationPerformanceMode: AnimationPerformanceMode = AnimationPerformanceMode.FULL,
    val isAnimationsEnabled: Boolean = true,
    val animationIntensity: Float = 1.0f,
    val isGradientBgEnabled: Boolean = true,
    val playerTransitions: Boolean = true,
    val miniPlayerExpansionAnimations: Boolean = true,
    val accentPrimary: androidx.compose.ui.graphics.Color = com.example.ui.theme.AccentColorTheme.KOMI_RED.primary,
    val navBarStyle: NavigationBarStyle = NavigationBarStyle.FLOATING_PILL,
    val navTabOrder: List<String> = listOf("MUSIC", "SEARCH", "PLAYLISTS", "SETTINGS"),
    val hiddenNavTabs: Set<String> = emptySet(),
    val navCustomization: com.example.data.model.NavigationCustomizationSettings = com.example.data.model.NavigationCustomizationSettings(),
    val playerCustomization: com.example.data.model.PlayerCustomizationSettings = com.example.data.model.PlayerCustomizationSettings()
)

enum class SoniqSubScreen {
    SMART_SCANNER_SETTINGS,
    DUPLICATE_SONGS,
    EXCLUDED_FILES,
    SONG_ORDER_MANAGEMENT,
    THEME_STUDIO,
    FONT_STUDIO,
    HOME_CUSTOMIZATION,
    PLAYER_CUSTOMIZATION,
    LYRICS_CUSTOMIZATION,
    NAV_CUSTOMIZATION,
    ICONS_PERSONALIZATION,
    ANIMATIONS_CUSTOMIZATION,
    DISPLAY_PERFORMANCE,
    VISUALIZER_STUDIO,
    GESTURE_STUDIO,
    PLAYBACK_STUDIO,
    PROFILES_MANAGER
}

@Immutable
data class AudioHardwareCapabilities(
    val activeOutputDevices: List<String> = listOf("Phone Speaker"),
    val supportedFormats: List<String> = listOf("FLAC (Lossless)", "WAV (PCM)", "MP3", "AAC / M4A", "OGG Vorbis", "OPUS"),
    val maxSupportedSampleRateHz: Int = 48000,
    val supportsSpatialAudioHardware: Boolean = false
)

class SoniqViewModel(application: Application) : AndroidViewModel(application), MusicPlaybackService.ServicePlaybackCallback {

    val repository = MusicRepository(application)
    val audioEngine = AudioEngine(application)
    val updateRepository = UpdateRepository(application)
    val settingsRepository = com.example.data.repository.SettingsRepository(application)

    // Navigation State
    private val _currentDestination = MutableStateFlow(MainNavDestination.HOME)
    val currentDestination: StateFlow<MainNavDestination> = _currentDestination.asStateFlow()

    private val _activeSubScreen = MutableStateFlow<SoniqSubScreen?>(null)
    val activeSubScreen: StateFlow<SoniqSubScreen?> = _activeSubScreen.asStateFlow()

    private val _selectedPlaylist = MutableStateFlow<Playlist?>(null)
    val selectedPlaylist: StateFlow<Playlist?> = _selectedPlaylist.asStateFlow()

    private val _selectedAlbum = MutableStateFlow<LocalAlbum?>(null)
    val selectedAlbum: StateFlow<LocalAlbum?> = _selectedAlbum.asStateFlow()

    private val _selectedArtist = MutableStateFlow<LocalArtist?>(null)
    val selectedArtist: StateFlow<LocalArtist?> = _selectedArtist.asStateFlow()

    private val _selectedFolder = MutableStateFlow<LocalFolder?>(null)
    val selectedFolder: StateFlow<LocalFolder?> = _selectedFolder.asStateFlow()

    // Full Player Visibility & Sheets
    private val _isFullPlayerOpen = MutableStateFlow(false)
    val isFullPlayerOpen: StateFlow<Boolean> = _isFullPlayerOpen.asStateFlow()

    private val _isQueueOpen = MutableStateFlow(false)
    val isQueueOpen: StateFlow<Boolean> = _isQueueOpen.asStateFlow()

    private val _isLyricsOpen = MutableStateFlow(false)
    val isLyricsOpen: StateFlow<Boolean> = _isLyricsOpen.asStateFlow()

    private val _isSleepTimerSheetOpen = MutableStateFlow(false)
    val isSleepTimerSheetOpen: StateFlow<Boolean> = _isSleepTimerSheetOpen.asStateFlow()

    // Tracks & Local Library Flows
    val allTracks: StateFlow<List<Track>> = repository.getAllTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteTracks: StateFlow<List<Track>> = repository.getFavoriteTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedTracks: StateFlow<List<Track>> = repository.getDownloadedTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<LocalAlbum>> = repository.getLocalAlbums()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<LocalArtist>> = repository.getLocalArtists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<LocalFolder>> = repository.getLocalFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val genres: StateFlow<List<LocalGenre>> = repository.getLocalGenres()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyAddedTracks: StateFlow<List<Track>>
        get() = allTracks

    val recentlyPlayedTracks: StateFlow<List<Track>> = combine(allTracks, repository.getRecentHistory()) { tracks, history ->
        if (history.isNotEmpty()) {
            val trackMap = tracks.associateBy { it.id }
            val histTracks = history.mapNotNull { trackMap[it.trackId] }.distinctBy { it.id }
            if (histTracks.isNotEmpty()) histTracks else tracks.take(6)
        } else {
            tracks.take(6)
        }
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<Playlist>> = repository.getAllPlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customPresets: StateFlow<List<CustomEqualizerPreset>> = repository.getAllPresets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Queue Management
    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    val queue: StateFlow<List<Track>> = _queue.asStateFlow()

    private val _queueIndex = MutableStateFlow(0)
    val queueIndex: StateFlow<Int> = _queueIndex.asStateFlow()

    // Audio Playback State & Visualizer from Engine
    val playbackState: StateFlow<PlaybackState> = audioEngine.playbackState
    val visualizerAmplitudes: StateFlow<List<Float>> = audioEngine.visualizerAmplitudes

    // Tick-isolated playback metadata for list screens & MiniPlayer (0 recompositions during playback ticks)
    val nowPlayingMeta: StateFlow<NowPlayingMeta> = playbackState
        .map { state ->
            NowPlayingMeta(
                currentTrack = state.currentTrack,
                isPlaying = state.isPlaying,
                isBuffering = state.isBuffering
            )
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NowPlayingMeta())

    // Display Refresh Rate & Live Performance Telemetry
    val displayRefreshRateState: StateFlow<DisplayRefreshRateState> = DisplayRefreshRateManager.displayState
    val performanceMetrics: StateFlow<PerformanceMetricsSnapshot> = SoniqPerformanceMonitor.metrics

    // Current Parsed Lyrics
    private val _parsedLyrics = MutableStateFlow<List<LyricsLine>>(emptyList())
    val parsedLyrics: StateFlow<List<LyricsLine>> = _parsedLyrics.asStateFlow()

    // Pre-normalized in-memory Search Index (rebuilt off-Main ONLY when library changes)
    private val searchIndex: StateFlow<List<IndexedTrack>> = allTracks
        .map { tracks ->
            tracks.map { t ->
                IndexedTrack(
                    track = t,
                    titleLower = t.title.lowercase(Locale.US),
                    artistLower = t.artist.lowercase(Locale.US),
                    albumLower = t.album.lowercase(Locale.US),
                    folderLower = t.folderName.lowercase(Locale.US),
                    lyricsLower = if (t.lyrics.isNotEmpty()) t.lyrics.lowercase(Locale.US) else "",
                    genreLower = t.genre.lowercase(Locale.US)
                )
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Pre-built O(1) track lookup map (computed off-Main once when library changes)
    val trackByIdMap: StateFlow<Map<String, Track>> = allTracks
        .map { tracks -> tracks.associateBy { it.id } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Search (Debounced background search using pre-normalized index)
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchCategoryIndex = MutableStateFlow(0)
    val searchCategoryIndex: StateFlow<Int> = _searchCategoryIndex.asStateFlow()

    @OptIn(FlowPreview::class)
    val searchResults: StateFlow<SearchResultsSnapshot> = combine(
        _searchQuery.debounce(150L).map { it.trim().lowercase(Locale.US) }.distinctUntilChanged(),
        _searchCategoryIndex,
        searchIndex,
        albums,
        artists
    ) { q, catIdx, indexedTracks, albumList, artistList ->
        Triple(q, catIdx, Triple(indexedTracks, albumList, artistList))
    }.combine(combine(playlists, folders) { pl, fl -> pl to fl }) { firstTriple, secondPair ->
        val q = firstTriple.first
        val catIdx = firstTriple.second
        val (indexedTracks, albumList, artistList) = firstTriple.third
        val (playlistList, folderList) = secondPair
        if (q.isEmpty()) {
            SearchResultsSnapshot()
        } else {
            val matchedSongs = when (catIdx) {
                0 -> indexedTracks.asSequence()
                    .filter {
                        it.titleLower.contains(q) ||
                            it.artistLower.contains(q) ||
                            it.albumLower.contains(q) ||
                            it.folderLower.contains(q) ||
                            (it.lyricsLower.isNotEmpty() && it.lyricsLower.contains(q))
                    }
                    .map { it.track }
                    .toList()
                1 -> indexedTracks.asSequence()
                    .filter { it.titleLower.contains(q) || it.artistLower.contains(q) }
                    .map { it.track }
                    .toList()
                6 -> indexedTracks.asSequence()
                    .filter { it.lyricsLower.isNotEmpty() && it.lyricsLower.contains(q) }
                    .map { it.track }
                    .toList()
                else -> emptyList()
            }
            val matchedAlbums = if (catIdx == 0 || catIdx == 2) {
                albumList.filter { it.title.contains(q, ignoreCase = true) || it.artist.contains(q, ignoreCase = true) }
            } else emptyList()
            val matchedArtists = if (catIdx == 0 || catIdx == 3) {
                artistList.filter { it.name.contains(q, ignoreCase = true) }
            } else emptyList()
            val matchedPlaylists = if (catIdx == 0 || catIdx == 4) {
                playlistList.filter { it.name.contains(q, ignoreCase = true) || it.description.contains(q, ignoreCase = true) }
            } else emptyList()
            val matchedFolders = if (catIdx == 0 || catIdx == 5) {
                folderList.filter { it.name.contains(q, ignoreCase = true) || it.path.contains(q, ignoreCase = true) }
            } else emptyList()

            SearchResultsSnapshot(
                query = q,
                songs = matchedSongs,
                albums = matchedAlbums,
                artists = matchedArtists,
                playlists = matchedPlaylists,
                folders = matchedFolders
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchResultsSnapshot())

    // Player Customization & Settings (Persistent)
    private val _playerSettings = MutableStateFlow(settingsRepository.loadSettings())
    val playerSettings: StateFlow<PlayerSettings> = _playerSettings.asStateFlow()

    // Listening Stats (Persistent)
    private val _listeningStats = MutableStateFlow(settingsRepository.loadStats())
    val listeningStats: StateFlow<ListeningStatistics> = _listeningStats.asStateFlow()

    // Sorted tracks for Home Screen (all 10 sort modes + Asc/Desc toggle + full coverage)
    val sortedHomeTracks: StateFlow<List<Track>> = combine(
        allTracks,
        repository.getRecentHistory(),
        _playerSettings
            .map { Triple(it.homeSortOption, it.homeSortAscending, it.customSongOrderIds) }
            .distinctUntilChanged()
    ) { tracks, history, (sortOption, sortAsc, customOrder) ->
        TrackSorter.sortTracks(
            tracks = tracks,
            option = sortOption,
            recentHistoryTrackIds = history.map { it.trackId },
            customOrderIds = customOrder,
            ascendingOverride = sortAsc
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Tracks ordered cleanly for Song Order Management screen
    val customOrderedTracks: StateFlow<List<Track>> = combine(
        allTracks,
        _playerSettings.map { it.customSongOrderIds }.distinctUntilChanged()
    ) { tracks, customOrderIds ->
        val reconciledIds = TrackSorter.reconcileCustomOrder(customOrderIds, tracks)
        val byId = tracks.associateBy { it.id }
        reconciledIds.mapNotNull { byId[it] }
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val settingsPersistLock = Any()

    fun persistSettings() {
        viewModelScope.launch(Dispatchers.IO) {
            synchronized(settingsPersistLock) {
                settingsRepository.saveSettings(_playerSettings.value)
            }
        }
    }

    private fun persistStats() {
        val snapshot = _listeningStats.value
        viewModelScope.launch(Dispatchers.IO) {
            settingsRepository.saveStats(snapshot)
        }
    }

    // Developer Update State
    val updateState: StateFlow<UpdateCheckState> = updateRepository.updateState

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanProgress = MutableStateFlow(ScanProgressState())
    val scanProgress: StateFlow<ScanProgressState> = _scanProgress.asStateFlow()

    val latestScanReport: StateFlow<ScanReport?> = repository.getLatestScanReport()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val excludedAudioFiles: StateFlow<List<ExcludedAudioEntity>> = repository.getAllExcludedAudio()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val ignoredDuplicateSignatures: StateFlow<Set<String>> = repository.getIgnoredDuplicateSignatures()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val duplicateGroups: StateFlow<List<DuplicateGroup>> = combine(
        allTracks,
        excludedAudioFiles,
        ignoredDuplicateSignatures
    ) { tracks, excluded, ignored ->
        val excludedDuplicatesAsTracks = excluded
            .filter { it.categoryName == ExclusionCategory.DUPLICATE_TRACK.name }
            .map { ex ->
                Track(
                    id = ex.id,
                    title = ex.title,
                    artist = ex.artist,
                    album = ex.album,
                    durationMs = ex.durationMs,
                    audioUrl = ex.audioUrl,
                    coverUrl = "",
                    qualityBadge = "${ex.fileFormat} ${ex.bitrateKbps}K",
                    localFilePath = ex.localFilePath.ifBlank { null },
                    bitrateKbps = ex.bitrateKbps,
                    fileFormat = ex.fileFormat,
                    fileSizeBytes = ex.fileSizeBytes,
                    sampleRateHz = ex.sampleRateHz,
                    bitDepth = ex.bitDepth,
                    folderPath = ex.folderPath,
                    folderName = ex.folderName
                )
            }
        val combined = (tracks + excludedDuplicatesAsTracks).distinctBy { it.id }
        DuplicateDetectionEngine.detectDuplicates(combined, ignored)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _libraryQualityFilter = MutableStateFlow(LibraryQualityFilter())
    val libraryQualityFilter: StateFlow<LibraryQualityFilter> = _libraryQualityFilter.asStateFlow()

    val filteredAllTracks: StateFlow<List<Track>> = combine(allTracks, _libraryQualityFilter) { tracks, filter ->
        if (!filter.isActive) return@combine tracks
        val losslessFormats = setOf("FLAC", "WAV", "ALAC", "AIFF", "APE")
        tracks.filter { track ->
            val fmt = track.fileFormat.uppercase()
            val matchesFormat = filter.selectedFormats.isEmpty() || fmt in filter.selectedFormats
            val matchesLossless = !filter.losslessOnly || fmt in losslessFormats
            val matchesHiRes = !filter.hiResOnly || track.bitDepth >= 24 || track.sampleRateHz >= 48000
            val matchesBitrate = when (filter.bitrateTier) {
                BitrateFilterTier.ALL -> true
                BitrateFilterTier.HIGH_256_PLUS -> track.bitrateKbps >= 256
                BitrateFilterTier.LOW_UNDER_192 -> track.bitrateKbps < 192
            }
            val matchesSampleRate = filter.minSampleRateHz <= 0 || track.sampleRateHz >= filter.minSampleRateHz
            val matchesBitDepth = filter.minBitDepth <= 0 || track.bitDepth >= filter.minBitDepth

            matchesFormat && matchesLossless && matchesHiRes && matchesBitrate && matchesSampleRate && matchesBitDepth
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Off-Main Home Category Filtering (eliminates O(N) main-thread string concatenation/lowercasing)
    private val _homeSelectedCategory = MutableStateFlow<String?>(null)
    val homeSelectedCategory: StateFlow<String?> = _homeSelectedCategory.asStateFlow()

    fun selectHomeCategory(category: String?) {
        _homeSelectedCategory.value = category
    }

    val filteredHomeTracks: StateFlow<List<Track>> = combine(
        sortedHomeTracks,
        recentlyPlayedTracks,
        favoriteTracks,
        _homeSelectedCategory
    ) { sorted, recent, favs, cat ->
        when (cat) {
            null -> sorted
            "__RECENT__" -> recent
            "__FAVOURITES__" -> favs
            else -> {
                val keywords = when (cat) {
                    "Romance" -> listOf("romance", "love", "romantic", "ballad", "r&b", "soul")
                    "Relax" -> listOf("relax", "chill", "acoustic", "ambient", "lofi", "lo-fi", "calm", "jazz")
                    "Feel good" -> listOf("feel good", "pop", "happy", "funk", "disco", "indie", "upbeat")
                    "Party" -> listOf("party", "dance", "edm", "hip hop", "hip-hop", "rap", "club", "electronic")
                    "Rock" -> listOf("rock", "metal", "alternative", "punk", "grunge", "guitar")
                    else -> listOf(cat.lowercase(Locale.US))
                }
                sorted.filter { track ->
                    val g = track.genre.lowercase(Locale.US)
                    val t = track.title.lowercase(Locale.US)
                    val a = track.album.lowercase(Locale.US)
                    val ar = track.artist.lowercase(Locale.US)
                    keywords.any { kw -> g.contains(kw) || t.contains(kw) || a.contains(kw) || ar.contains(kw) }
                }
            }
        }
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Off-Main Library All-Songs Sorting (eliminates O(N log N) sorting on the Main UI thread)
    private val _librarySortIndex = MutableStateFlow(0) // 0=Title, 1=Artist, 2=Album, 3=Duration, 4=Date Added
    val librarySortIndex: StateFlow<Int> = _librarySortIndex.asStateFlow()

    private val _librarySortAscending = MutableStateFlow(true)
    val librarySortAscending: StateFlow<Boolean> = _librarySortAscending.asStateFlow()

    fun setLibrarySort(index: Int, ascending: Boolean = _librarySortAscending.value) {
        _librarySortIndex.value = index
        _librarySortAscending.value = ascending
    }

    fun toggleLibrarySortDirection() {
        _librarySortAscending.value = !_librarySortAscending.value
    }

    val sortedLibraryAllTracks: StateFlow<List<Track>> = combine(
        filteredAllTracks,
        _librarySortIndex,
        _librarySortAscending
    ) { tracks, sortIdx, asc ->
        if (tracks.size <= 1) return@combine tracks
        val cmp: Comparator<Track> = when (sortIdx) {
            1 -> compareBy<Track, String>(String.CASE_INSENSITIVE_ORDER) { it.artist }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            2 -> compareBy<Track> { it.durationMs }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            3 -> compareBy<Track> { it.dateAdded }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            else -> compareBy<Track, String>(String.CASE_INSENSITIVE_ORDER) { it.title }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.artist }
        }
        tracks.sortedWith(if (asc) cmp else cmp.reversed())
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _scheduledHour = MutableStateFlow(
        java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    )

    fun refreshScheduledThemeIfNeeded(
        hourOfDay: Int = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    ) {
        val clamped = hourOfDay.coerceIn(0, 23)
        if (_scheduledHour.value != clamped) {
            _scheduledHour.value = clamped
        }
    }

    private fun buildRootThemeConfig(
        ps: PlayerSettings,
        hourOfDay: Int = _scheduledHour.value
    ): com.example.ui.theme.CustomThemeConfig {
        val effectivePreset = if (ps.themeSchedule.enabled) {
            ps.themeSchedule.resolvePresetForHour(hourOfDay)
        } else {
            ps.appThemePreset
        }
        return com.example.ui.theme.CustomThemeConfig(
            uiInterfaceStyle = ps.uiInterfaceStyle,
            appThemePreset = effectivePreset,
            customStudioTheme = ps.activeCustomTheme,
            themePalette = ps.themePalette,
            accent = ps.accentTheme,
            typographyOption = ps.typographyOption,
            backgroundMode = ps.bgTheme,
            customAccentHex = ps.customAccentHex,
            customBgHex = ps.customBgHex,
            customButtonHex = ps.customButtonHex,
            customIconHex = ps.customIconHex,
            glassTransparency = ps.glassTransparency,
            blurIntensity = ps.blurIntensity,
            displaySettings = ps.displayCustomization,
            iconSettings = ps.iconCustomization,
            fontStudioSettings = ps.fontStudioSettings
        )
    }

    private fun buildRootShellState(ps: PlayerSettings) = RootShellState(
        preferredRefreshRate = ps.preferredRefreshRate,
        animationPerformanceMode = ps.animationPerformanceMode,
        isAnimationsEnabled = ps.isAnimationsEnabled,
        animationIntensity = ps.animationIntensity,
        isGradientBgEnabled = ps.isGradientBgEnabled,
        playerTransitions = ps.granularAnimations.playerTransitions,
        miniPlayerExpansionAnimations = ps.granularAnimations.miniPlayerExpansionAnimations,
        accentPrimary = ps.accentTheme.primary,
        navBarStyle = ps.navBarStyle,
        navTabOrder = ps.navTabOrder,
        hiddenNavTabs = ps.hiddenNavTabs,
        navCustomization = ps.navCustomization,
        playerCustomization = ps.playerCustomization
    )

    // Narrowed Root UI State slices so MainActivity NEVER recomposes SoniqTheme or Scaffold on unrelated settings edits
    val rootThemeConfig: StateFlow<com.example.ui.theme.CustomThemeConfig> = combine(
        _playerSettings,
        _scheduledHour
    ) { ps, hour -> buildRootThemeConfig(ps, hour) }
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            buildRootThemeConfig(_playerSettings.value, _scheduledHour.value)
        )

    val rootShellState: StateFlow<RootShellState> = _playerSettings
        .map { buildRootShellState(it) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), buildRootShellState(_playerSettings.value))

    private val _lastIconSwitchResult = MutableStateFlow<com.example.util.IconSwitchResult?>(null)
    val lastIconSwitchResult: StateFlow<com.example.util.IconSwitchResult?> = _lastIconSwitchResult.asStateFlow()

    private val _pendingSystemDeleteRequest = MutableStateFlow<Pair<IntentSender, Track>?>(null)
    val pendingSystemDeleteRequest: StateFlow<Pair<IntentSender, Track>?> = _pendingSystemDeleteRequest.asStateFlow()

    private val _scannerStatusMessage = MutableStateFlow<String?>(null)
    val scannerStatusMessage: StateFlow<String?> = _scannerStatusMessage.asStateFlow()

    private var hasAttemptedResumeRestore = false
    private val recentSessionTrackIds = ArrayDeque<String>()
    private var lastPersistedPositionMs = 0L

    init {
        MusicPlaybackService.serviceCallback = this

        val initialSettings = _playerSettings.value
        MusicPlaybackService.publishBluetoothMetadata = initialSettings.advancedPlayback.bluetoothShowTrackMeta
        audioEngine.applyInitialDspSettings(
            bassStrength = initialSettings.bassBoostStrength,
            trebleStrength = initialSettings.trebleBoostStrength,
            virtualizerStrength = initialSettings.virtualizerStrength,
            stereoBalance = initialSettings.stereoBalance,
            preampGainDb = initialSettings.preampGainDb,
            isEqEnabled = initialSettings.isEqEnabled,
            eqBandGains = initialSettings.eqBandGains,
            activePresetName = initialSettings.activePresetName,
            isVirtualSurroundEnabled = initialSettings.isVirtualSurroundEnabled
        )

        viewModelScope.launch {
            repository.initializeCatalogIfNeeded()
            repository.healMissingCachedArtwork()
        }

        audioEngine.onTrackCompleted = {
            handleTrackCompleted()
        }

        audioEngine.onSleepTimerExpired = {
            _playerSettings.value = _playerSettings.value.copy(
                isSleepTimerActive = false,
                sleepTimerRemainingMinutes = 0
            )
        }

        audioEngine.onHeadphoneConnected = { isBluetooth ->
            val adv = _playerSettings.value.advancedPlayback
            val shouldAutoPlay = (isBluetooth && adv.bluetoothAutoPlay) || (!isBluetooth && adv.autoPlayOnHeadphones)
            if (shouldAutoPlay) {
                val state = audioEngine.playbackState.value
                if (!state.isPlaying) {
                    if (state.currentTrack != null) {
                        audioEngine.resume(adv.fadeInMs)
                    } else {
                        val fallbackList = sortedHomeTracks.value.ifEmpty { allTracks.value }
                        if (fallbackList.isNotEmpty()) {
                            playTrackList(fallbackList, 0)
                        }
                    }
                }
            }
        }

        audioEngine.onHeadphoneDisconnected = { _ ->
            val adv = _playerSettings.value.advancedPlayback
            if (adv.pauseOnHeadphonesDisconnect && audioEngine.playbackState.value.isPlaying) {
                audioEngine.pause(0)
                saveResumePositionSnapshot()
            }
        }

        // Restore last played track & timestamp cleanly on first library emission
        viewModelScope.launch {
            allTracks.collect { tracks ->
                if (!hasAttemptedResumeRestore && tracks.isNotEmpty()) {
                    hasAttemptedResumeRestore = true
                    val adv = _playerSettings.value.advancedPlayback
                    if (adv.resumePlaybackPosition &&
                        adv.lastPlayedTrackId.isNotBlank() &&
                        audioEngine.playbackState.value.currentTrack == null
                    ) {
                        val savedTrack = tracks.find { it.id == adv.lastPlayedTrackId }
                        if (savedTrack != null) {
                            val queueSource = sortedHomeTracks.value.ifEmpty { tracks }
                            val idx = queueSource.indexOfFirst { it.id == savedTrack.id }.coerceAtLeast(0)
                            _queue.value = queueSource
                            _queueIndex.value = idx
                            audioEngine.restorePausedTrackPosition(savedTrack, adv.lastPlaybackPositionMs)
                        }
                    }
                }
            }
        }

        // Persist playback position every 5s while playing (low overhead)
        viewModelScope.launch {
            playbackState.collect { st ->
                val track = st.currentTrack ?: return@collect
                if (_playerSettings.value.advancedPlayback.resumePlaybackPosition &&
                    (kotlin.math.abs(st.currentPositionMs - lastPersistedPositionMs) >= 5000L ||
                        track.id != _playerSettings.value.advancedPlayback.lastPlayedTrackId)
                ) {
                    lastPersistedPositionMs = st.currentPositionMs
                    saveResumePositionSnapshot(track.id, st.currentPositionMs)
                }
            }
        }

        // Observe track identity/metadata changes only (never re-parse lyrics on 200ms position ticks)
        viewModelScope.launch {
            playbackState
                .map { it.currentTrack }
                .distinctUntilChangedBy { t ->
                    t?.let { "${it.id}|${it.lyrics}|${it.coverUrl}|${it.title}|${it.artist}|${it.album}|${it.durationMs}" }
                }
                .collect { track ->
                    if (track != null) {
                        val savedOffset = _playerSettings.value.songLyricsOffsets[track.id] ?: 0L
                        audioEngine.setLyricsOffsetMs(savedOffset)
                        _parsedLyrics.value = LocalLyricsParser.parseLrc(track.lyrics)
                    }
                }
        }

        // Sync active queue snapshot to MusicPlaybackService for lock screen / Origin Island background skips
        viewModelScope.launch {
            _queue.collect { queueTracks ->
                audioEngine.syncQueueSnapshot(queueTracks)
            }
        }

        // Sync MusicPlaybackService only on track/play-state/output changes (not every 200ms position tick)
        viewModelScope.launch {
            playbackState
                .map { state ->
                    val t = state.currentTrack
                    if (t == null) {
                        null
                    } else {
                        Triple(
                            "${t.id}|${t.title}|${t.artist}|${t.album}|${t.coverUrl}|${state.durationMs}|${state.isPlaying}|${state.audioOutputDevice}",
                            t,
                            state
                        )
                    }
                }
                .distinctUntilChangedBy { it?.first }
                .collect { triple ->
                    if (triple != null) {
                        val (_, track, state) = triple
                        MusicPlaybackService.startAndSync(
                            context = getApplication(),
                            title = track.title,
                            artist = track.artist,
                            isPlaying = state.isPlaying,
                            album = track.album,
                            durationMs = state.durationMs.takeIf { it > 0L } ?: track.durationMs,
                            positionMs = state.currentPositionMs,
                            coverUrl = track.coverUrl,
                            audioOutputDevice = state.audioOutputDevice
                        )
                    }
                }
        }

        // Single Source of Truth Synchronization (offloaded to Dispatchers.Default so large libraries
        // never allocate 10k-entry HashMaps on the Main UI thread).
        viewModelScope.launch(Dispatchers.Default) {
            allTracks.collect { tracks ->
                val current = audioEngine.playbackState.value.currentTrack
                val existingQueue = _queue.value
                if (current == null && existingQueue.isEmpty()) return@collect

                val trackMap = tracks.associateBy { it.id }
                if (current != null) {
                    trackMap[current.id]?.let { updated ->
                        if (updated.isFavorite != current.isFavorite || updated.coverUrl != current.coverUrl) {
                            audioEngine.updateCurrentTrack(updated)
                        }
                    }
                }
                if (existingQueue.isNotEmpty()) {
                    var changed = false
                    val updatedQueue = existingQueue.map { qTrack ->
                        val fresh = trackMap[qTrack.id]
                        if (fresh != null && fresh != qTrack) {
                            changed = true
                            fresh
                        } else {
                            qTrack
                        }
                    }
                    if (changed) {
                        _queue.value = updatedQueue
                    }
                }
            }
        }

        // Automatically sync selected playlist whenever Room database updates
        viewModelScope.launch {
            playlists.collect { list ->
                val current = _selectedPlaylist.value
                if (current != null) {
                    val updated = list.find { it.id == current.id }
                    if (updated != null && updated != current) {
                        _selectedPlaylist.value = updated
                    }
                }
            }
        }
    }

    private fun saveResumePositionSnapshot(
        trackId: String = playbackState.value.currentTrack?.id ?: "",
        positionMs: Long = playbackState.value.currentPositionMs
    ) {
        if (trackId.isBlank()) return
        val cur = _playerSettings.value
        if (!cur.advancedPlayback.resumePlaybackPosition) return
        _playerSettings.value = cur.copy(
            advancedPlayback = cur.advancedPlayback.copy(
                lastPlayedTrackId = trackId,
                lastPlaybackPositionMs = positionMs.coerceAtLeast(0L)
            )
        )
        persistSettings()
    }

    private fun recordRecentSessionId(trackId: String) {
        recentSessionTrackIds.remove(trackId)
        recentSessionTrackIds.addLast(trackId)
        while (recentSessionTrackIds.size > 6) {
            recentSessionTrackIds.removeFirst()
        }
    }

    // Playback Controls
    fun playTrackList(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val clampedIndex = startIndex.coerceIn(0, tracks.lastIndex)
        _queue.value = tracks
        _queueIndex.value = clampedIndex
        val track = tracks[clampedIndex]
        val adv = _playerSettings.value.advancedPlayback
        if (adv.repeatBehaviour == com.example.data.model.RepeatBehaviour.SINGLE_TRACK_LOCK &&
            playbackState.value.repeatMode != RepeatMode.ONE
        ) {
            while (playbackState.value.repeatMode != RepeatMode.ONE) {
                audioEngine.cycleRepeatMode()
            }
        }
        recordRecentSessionId(track.id)
        audioEngine.playTrack(track, fadeInMs = adv.fadeInMs)
        viewModelScope.launch {
            repository.recordListening(track.id)
        }
    }

    fun playSingleTrack(track: Track) {
        val currentQ = _queue.value.toMutableList()
        val existingIndex = currentQ.indexOfFirst { it.id == track.id }
        if (existingIndex >= 0) {
            _queueIndex.value = existingIndex
        } else {
            currentQ.add(track)
            _queue.value = currentQ
            _queueIndex.value = currentQ.lastIndex
        }
        val adv = _playerSettings.value.advancedPlayback
        if (adv.repeatBehaviour == com.example.data.model.RepeatBehaviour.SINGLE_TRACK_LOCK &&
            playbackState.value.repeatMode != RepeatMode.ONE
        ) {
            while (playbackState.value.repeatMode != RepeatMode.ONE) {
                audioEngine.cycleRepeatMode()
            }
        }
        recordRecentSessionId(track.id)
        audioEngine.playTrack(track, fadeInMs = adv.fadeInMs)
        viewModelScope.launch {
            repository.recordListening(track.id)
        }
    }

    fun togglePlayPause() {
        val adv = _playerSettings.value.advancedPlayback
        if (playbackState.value.isPlaying) {
            saveResumePositionSnapshot()
        }
        audioEngine.togglePlayPause(fadeInMs = adv.fadeInMs, fadeOutMs = adv.fadeOutMs)
    }

    private fun handleTrackCompleted() {
        val curState = playbackState.value
        val finishedTrack = curState.currentTrack
        val playedDurationSec = (
            curState.durationMs.takeIf { it > 0L }
                ?: finishedTrack?.durationMs
                ?: 0L
            ) / 1000L

        if (finishedTrack != null) {
            recordCompletedTrackStats(finishedTrack, playedDurationSec)
        }

        if (curState.isSleepTimerEndOfTrack) {
            audioEngine.cancelSleepTimer()
            audioEngine.pause(_playerSettings.value.advancedPlayback.fadeOutMs.coerceAtMost(250))
            _playerSettings.value = _playerSettings.value.copy(
                isSleepTimerActive = false,
                sleepTimerRemainingMinutes = 0
            )
            return
        }

        playNextTrack(isAutoAdvance = true)
    }

    fun playNextTrack(isAutoAdvance: Boolean = false) {
        val q = _queue.value
        if (q.isEmpty()) return
        val isShuffle = playbackState.value.isShuffle
        val repeatMode = playbackState.value.repeatMode
        val adv = _playerSettings.value.advancedPlayback

        // Honor STOP_AFTER_QUEUE or RepeatMode.OFF at end of queue on auto-advance (and STOP_AFTER_QUEUE on manual skip)
        val atEndOfOrderedQueue = !isShuffle && _queueIndex.value >= q.lastIndex
        val shouldStopAtEnd = atEndOfOrderedQueue && (
            adv.repeatBehaviour == com.example.data.model.RepeatBehaviour.STOP_AFTER_QUEUE ||
                (isAutoAdvance && repeatMode == RepeatMode.OFF)
            )
        if (shouldStopAtEnd) {
            audioEngine.pause(adv.fadeOutMs)
            return
        }

        val currentIdx = _queueIndex.value.coerceIn(0, q.lastIndex)
        val nextIndex = if (isShuffle) {
            if (q.size > 1) {
                when (adv.shuffleBehaviour) {
                    com.example.data.model.ShuffleBehaviour.STANDARD -> {
                        var candidate = q.indices.random()
                        while (candidate == currentIdx) {
                            candidate = q.indices.random()
                        }
                        candidate
                    }
                    com.example.data.model.ShuffleBehaviour.SMART_AVOID_RECENT -> {
                        val freshIndices = q.indices.filter { idx ->
                            idx != currentIdx && q[idx].id !in recentSessionTrackIds
                        }
                        if (freshIndices.isNotEmpty()) {
                            freshIndices.random()
                        } else {
                            q.indices.filter { it != currentIdx }.random()
                        }
                    }
                    com.example.data.model.ShuffleBehaviour.ALBUM_GROUPED -> {
                        val currentAlbum = q[currentIdx].album
                        val nextInAlbum = ((currentIdx + 1) until q.size).firstOrNull {
                            q[it].album.equals(currentAlbum, ignoreCase = true)
                        }
                        if (nextInAlbum != null) {
                            nextInAlbum
                        } else {
                            val otherAlbumIndices = q.indices.filter {
                                !q[it].album.equals(currentAlbum, ignoreCase = true)
                            }
                            if (otherAlbumIndices.isNotEmpty()) otherAlbumIndices.random()
                            else (currentIdx + 1) % q.size
                        }
                    }
                }
            } else 0
        } else {
            (currentIdx + 1) % q.size
        }
        val safeIndex = nextIndex.coerceIn(0, q.lastIndex)
        _queueIndex.value = safeIndex
        val track = q[safeIndex]
        recordRecentSessionId(track.id)
        audioEngine.playTrack(track, fadeInMs = adv.fadeInMs)
        viewModelScope.launch {
            repository.recordListening(track.id)
        }
    }

    fun playPreviousTrack() {
        val q = _queue.value
        if (q.isEmpty()) return
        if (playbackState.value.currentPositionMs > 3000L) {
            audioEngine.seekTo(0L)
            return
        }
        val prevIndex = if (_queueIndex.value - 1 < 0) q.lastIndex else _queueIndex.value - 1
        val safeIndex = prevIndex.coerceIn(0, q.lastIndex)
        _queueIndex.value = safeIndex
        val track = q[safeIndex]
        val adv = _playerSettings.value.advancedPlayback
        recordRecentSessionId(track.id)
        audioEngine.playTrack(track, fadeInMs = adv.fadeInMs)
        viewModelScope.launch {
            repository.recordListening(track.id)
        }
    }

    fun seekTo(positionMs: Long) {
        audioEngine.seekTo(positionMs)
    }

    fun toggleShuffle() {
        audioEngine.toggleShuffle()
    }

    fun cycleRepeatMode() {
        audioEngine.cycleRepeatMode()
    }

    fun addToQueue(track: Track) {
        val current = _queue.value.toMutableList()
        current.add(track)
        _queue.value = current
    }

    fun playNext(track: Track) {
        val current = _queue.value.toMutableList()
        val insertIndex = (_queueIndex.value + 1).coerceAtMost(current.size)
        current.add(insertIndex, track)
        _queue.value = current
    }

    fun removeFromQueue(index: Int) {
        val current = _queue.value.toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            _queue.value = current
            if (_queueIndex.value >= current.size) {
                _queueIndex.value = (current.size - 1).coerceAtLeast(0)
            }
        }
    }

    fun clearQueue() {
        _queue.value = emptyList()
        _queueIndex.value = 0
    }

    // Favorites & Playlists
    fun toggleFavorite(track: Track) {
        val targetStatus = !track.isFavorite
        // 1. Immediate optimistic UI state update
        _queue.value = _queue.value.map { if (it.id == track.id) it.copy(isFavorite = targetStatus) else it }
        if (audioEngine.playbackState.value.currentTrack?.id == track.id) {
            audioEngine.updateCurrentTrackFavorite(targetStatus)
        }
        // 2. Persistent storage in Room database
        viewModelScope.launch {
            repository.setFavorite(track.id, targetStatus)
        }
    }

    fun rescanDeviceStorage() {
        viewModelScope.launch {
            if (_isScanning.value) return@launch
            _isScanning.value = true
            try {
                repository.scanLocalDeviceAudio(
                    settings = _playerSettings.value.smartScannerSettings,
                    onProgress = { progress -> _scanProgress.value = progress }
                )
            } finally {
                _isScanning.value = false
                _scanProgress.value = ScanProgressState(isScanning = false, phase = "Completed")
            }
        }
    }

    fun createPlaylist(name: String, description: String = "") {
        viewModelScope.launch {
            repository.createPlaylist(name, description)
        }
    }

    fun createPlaylistAndAddTrack(name: String, trackId: String) {
        viewModelScope.launch {
            val created = repository.createPlaylist(name.trim(), "")
            repository.addTrackToPlaylist(created.id, trackId)
        }
    }

    fun playLocalMixFromTrack(seedTrack: Track) {
        val library = allTracks.value
        if (library.isEmpty()) return
        val related = library.filter {
            it.id != seedTrack.id && (
                (seedTrack.genre.isNotBlank() && it.genre.equals(seedTrack.genre, ignoreCase = true)) ||
                    it.artist.equals(seedTrack.artist, ignoreCase = true)
                )
        }.shuffled()
        val others = library.filter { it.id != seedTrack.id && it !in related }.shuffled()
        val mixQueue = (listOf(seedTrack) + related + others).distinctBy { it.id }
        _queue.value = mixQueue
        _queueIndex.value = 0
        audioEngine.playTrack(seedTrack)
        _scannerStatusMessage.value = "Playing Local Mix from '${seedTrack.title}'"
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        viewModelScope.launch {
            val pl = playlists.value.find { it.id == playlistId } ?: return@launch
            val updated = pl.copy(name = newName.trim())
            repository.updatePlaylist(updated)
            if (_selectedPlaylist.value?.id == playlistId) {
                _selectedPlaylist.value = updated
            }
        }
    }

    fun reorderPlaylistTracks(playlistId: String, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            val pl = playlists.value.find { it.id == playlistId } ?: return@launch
            val ids = parseTrackIds(pl.trackIdsJson).toMutableList()
            if (fromIndex in ids.indices && toIndex in ids.indices) {
                val item = ids.removeAt(fromIndex)
                ids.add(toIndex, item)
                val updated = pl.copy(trackIdsJson = JSONArray(ids).toString())
                repository.updatePlaylist(updated)
                if (_selectedPlaylist.value?.id == playlistId) {
                    _selectedPlaylist.value = updated
                }
            }
        }
    }

    private fun parseTrackIds(json: String): List<String> {
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { arr.getString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addTrackToPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, trackId)
            val current = _selectedPlaylist.value
            if (current != null && current.id == playlistId) {
                val list = parseTrackIds(current.trackIdsJson).toMutableList()
                if (!list.contains(trackId)) {
                    list.add(trackId)
                    _selectedPlaylist.value = current.copy(trackIdsJson = JSONArray(list).toString())
                }
            }
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
            val current = _selectedPlaylist.value
            if (current != null && current.id == playlistId) {
                val list = parseTrackIds(current.trackIdsJson).toMutableList()
                list.remove(trackId)
                _selectedPlaylist.value = current.copy(trackIdsJson = JSONArray(list).toString())
            }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            if (_selectedPlaylist.value?.id == playlistId) {
                _selectedPlaylist.value = null
            }
        }
    }

    fun exportPlaylistJson(playlist: Playlist): String {
        return """{"id":"${playlist.id}","name":"${playlist.name}","description":"${playlist.description}","trackIds":${playlist.trackIdsJson}}"""
    }

    fun playNextInQueue(track: Track) = playNext(track)

    fun downloadTrack(track: Track) {
        viewModelScope.launch {
            repository.setTrackDownloaded(track.id, true, track.localFilePath ?: track.audioUrl)
        }
    }

    fun removeDownload(trackId: String) {
        viewModelScope.launch {
            repository.setTrackDownloaded(trackId, false, null)
        }
    }

    // Artwork Management
    fun updateTrackArtwork(trackId: String, imageUri: Uri) {
        viewModelScope.launch {
            val savedPath = repository.updateTrackArtwork(trackId, imageUri)
            if (savedPath.isBlank()) {
                _scannerStatusMessage.value = "Could not import selected image for artwork."
                return@launch
            }
            val current = playbackState.value.currentTrack
            if (current != null && current.id == trackId) {
                audioEngine.updateCurrentTrackCover(savedPath)
            }
            _queue.value = _queue.value.map { if (it.id == trackId) it.copy(coverUrl = savedPath) else it }
        }
    }

    fun updateAlbumArtwork(album: String, artist: String?, imageUri: Uri) {
        viewModelScope.launch {
            val savedPath = repository.updateAlbumArtwork(album, artist, imageUri)
            if (savedPath.isBlank()) {
                _scannerStatusMessage.value = "Album artwork requires a specific non-generic album and valid image."
                return@launch
            }
            val current = playbackState.value.currentTrack
            if (current != null && current.album.equals(album, ignoreCase = true) &&
                (artist.isNullOrBlank() || current.artist.equals(artist, ignoreCase = true) || current.albumArtist.equals(artist, ignoreCase = true))
            ) {
                audioEngine.updateCurrentTrackCover(savedPath)
            }
            _queue.value = _queue.value.map { qTrack ->
                if (qTrack.album.equals(album, ignoreCase = true) &&
                    (artist.isNullOrBlank() || qTrack.artist.equals(artist, ignoreCase = true) || qTrack.albumArtist.equals(artist, ignoreCase = true))
                ) {
                    qTrack.copy(coverUrl = savedPath)
                } else qTrack
            }
        }
    }

    fun removeCustomArtwork(trackId: String, album: String? = null, artist: String? = null) {
        viewModelScope.launch {
            val restoredCover = repository.removeCustomArtwork(trackId, album, artist)
            val current = playbackState.value.currentTrack
            if (current != null && current.id == trackId) {
                audioEngine.updateCurrentTrackCover(restoredCover)
            }
        }
    }

    // Lyrics & Offset Management
    fun getLyricsOffset(trackId: String): Long {
        return _playerSettings.value.songLyricsOffsets[trackId] ?: 0L
    }

    fun setLyricsOffset(trackId: String, offsetMs: Long) {
        val currentMap = _playerSettings.value.songLyricsOffsets.toMutableMap()
        currentMap[trackId] = offsetMs
        _playerSettings.value = _playerSettings.value.copy(songLyricsOffsets = currentMap)
        audioEngine.setLyricsOffsetMs(offsetMs)
        persistSettings()
    }

    fun adjustLyricsOffset(deltaMs: Long) {
        val current = playbackState.value.lyricsOffsetMs
        val newOffset = (current + deltaMs).coerceIn(-5000L, 5000L)
        audioEngine.setLyricsOffsetMs(newOffset)
        saveCurrentTrackLyricsOffset(newOffset)
    }

    fun setDirectLyricsOffset(offsetMs: Long) {
        val clamped = offsetMs.coerceIn(-5000L, 5000L)
        audioEngine.setLyricsOffsetMs(clamped)
        saveCurrentTrackLyricsOffset(clamped)
    }

    fun resetLyricsOffset() {
        audioEngine.setLyricsOffsetMs(0L)
        saveCurrentTrackLyricsOffset(0L)
    }

    private fun saveCurrentTrackLyricsOffset(offsetMs: Long) {
        val trackId = playbackState.value.currentTrack?.id ?: return
        val currentMap = _playerSettings.value.songLyricsOffsets.toMutableMap()
        currentMap[trackId] = offsetMs
        _playerSettings.value = _playerSettings.value.copy(songLyricsOffsets = currentMap)
        persistSettings()
    }

    fun importManualLyrics(trackId: String, newLyrics: String) {
        val current = playbackState.value.currentTrack
        if (current?.id == trackId) {
            _parsedLyrics.value = LocalLyricsParser.parseLrc(newLyrics)
            audioEngine.updateCurrentTrack(current.copy(lyrics = newLyrics))
        }
        viewModelScope.launch {
            repository.updateTrackLyrics(trackId, newLyrics)
        }
    }

    fun updateLyricsSettings(settings: LyricsCustomizationSettings) {
        _playerSettings.value = _playerSettings.value.copy(lyricsSettings = settings)
        persistSettings()
    }

    fun updateLyricsSettings(transform: (LyricsCustomizationSettings) -> LyricsCustomizationSettings) {
        val updated = transform(_playerSettings.value.lyricsSettings)
        _playerSettings.value = _playerSettings.value.copy(lyricsSettings = updated)
        persistSettings()
    }

    // Audio & Equalizer Controls
    fun setEqualizerEnabled(enabled: Boolean) {
        audioEngine.setEqualizerEnabled(enabled)
        _playerSettings.value = _playerSettings.value.copy(isEqEnabled = enabled)
        persistSettings()
    }

    fun setEqEnabled(enabled: Boolean) = setEqualizerEnabled(enabled)

    fun setBandGain(bandIndex: Int, gainDb: Float) {
        audioEngine.setBandGain(bandIndex, gainDb)
        val st = audioEngine.playbackState.value
        _playerSettings.value = _playerSettings.value.copy(
            eqBandGains = st.eqBandGains,
            activePresetName = st.activePresetName
        )
        persistSettings()
    }

    fun setEqBandGain(bandIndex: Int, gainDb: Float) = setBandGain(bandIndex, gainDb)

    fun applyPreset(preset: CustomEqualizerPreset) {
        val parsed = preset.bandGainsJson.split(",").mapNotNull { it.trim().toFloatOrNull() }
        val gains = if (parsed.size == 10) parsed else List(10) { idx -> parsed.getOrElse(idx) { 0f } }
        audioEngine.applyPreset(preset.name, gains, preset.bassBoost, preset.virtualizer)
        _playerSettings.value = _playerSettings.value.copy(
            activePresetName = preset.name,
            eqBandGains = gains,
            bassBoostStrength = preset.bassBoost,
            virtualizerStrength = preset.virtualizer
        )
        persistSettings()
    }

    fun saveCustomPreset(name: String, gains: List<Float>, bass: Int, virt: Int) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.saveCustomPreset(trimmed, gains, bass, virt)
        }
    }

    fun saveCurrentPreset(name: String) {
        val state = playbackState.value
        saveCustomPreset(name, state.eqBandGains, state.bassBoostStrength, state.virtualizerStrength)
    }

    fun deletePreset(presetId: String) {
        viewModelScope.launch {
            repository.deletePreset(presetId)
        }
    }

    fun deleteCustomPreset(presetId: String) = deletePreset(presetId)

    fun renameCustomPreset(presetId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.renamePreset(presetId, trimmed)
        }
    }

    fun exportPresetsJson(): String {
        val presets = customPresets.value
        val array = org.json.JSONArray()
        for (p in presets) {
            val obj = org.json.JSONObject()
            obj.put("id", p.id)
            obj.put("name", p.name)
            obj.put("bandGains", p.bandGainsJson)
            obj.put("bassBoost", p.bassBoost)
            obj.put("virtualizer", p.virtualizer)
            array.put(obj)
        }
        return array.toString(2)
    }

    fun importPresetsJson(json: String): Boolean {
        return try {
            val array = org.json.JSONArray(json.trim())
            if (array.length() == 0) return false
            val importedList = mutableListOf<Triple<String, List<Float>, Pair<Int, Int>>>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.isEmpty()) continue
                val gainsStr = obj.optString("bandGains", "")
                val parsed = gainsStr.split(",").mapNotNull { it.trim().toFloatOrNull() }
                if (parsed.isEmpty()) continue
                val gains = List(10) { idx -> parsed.getOrElse(idx) { 0f }.coerceIn(-12f, 12f) }
                val bass = obj.optInt("bassBoost", 200).coerceIn(0, 1000)
                val virt = obj.optInt("virtualizer", 200).coerceIn(0, 1000)
                importedList += Triple(name, gains, bass to virt)
            }
            if (importedList.isEmpty()) return false
            importedList.forEach { (name, gains, dsp) ->
                saveCustomPreset(name, gains, dsp.first, dsp.second)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun setBassBoost(strength: Int) {
        audioEngine.setBassBoost(strength)
        _playerSettings.value = _playerSettings.value.copy(bassBoostStrength = strength)
        persistSettings()
    }

    fun setTrebleBoost(strength: Int) {
        audioEngine.setTrebleBoost(strength)
        _playerSettings.value = _playerSettings.value.copy(trebleBoostStrength = strength)
        persistSettings()
    }

    fun setVirtualSurround(enabled: Boolean, strength: Int = _playerSettings.value.virtualizerStrength) {
        audioEngine.setVirtualSurround(enabled, strength)
        _playerSettings.value = _playerSettings.value.copy(
            isVirtualSurroundEnabled = enabled,
            virtualizerStrength = strength
        )
        persistSettings()
    }

    fun setStereoBalance(balance: Float) {
        audioEngine.setStereoBalance(balance)
        _playerSettings.value = _playerSettings.value.copy(stereoBalance = balance)
        persistSettings()
    }

    fun setPreampGain(gainDb: Float) {
        audioEngine.setPreampGain(gainDb)
        _playerSettings.value = _playerSettings.value.copy(preampGainDb = gainDb)
        persistSettings()
    }

    fun setEqBandsMode(mode: EqualizerBandsMode) {
        _playerSettings.value = _playerSettings.value.copy(eqBandsMode = mode)
        persistSettings()
    }

    // Sleep Timer
    fun startSleepTimer(minutes: Int) {
        audioEngine.startSleepTimer(minutes, _playerSettings.value.advancedPlayback.sleepTimerFadeOut)
        _playerSettings.value = _playerSettings.value.copy(
            isSleepTimerActive = true,
            sleepTimerRemainingMinutes = minutes
        )
    }

    fun startDefaultSleepTimer() {
        startSleepTimer(_playerSettings.value.advancedPlayback.sleepTimerDefaultMinutes.coerceIn(1, 240))
    }

    fun setSleepTimer(minutes: Int) = startSleepTimer(minutes)

    fun startSleepTimerEndOfTrack() {
        audioEngine.startSleepTimerEndOfTrack()
        _playerSettings.value = _playerSettings.value.copy(
            isSleepTimerActive = true,
            sleepTimerRemainingMinutes = -1
        )
    }

    fun setSleepTimerEndOfTrack() = startSleepTimerEndOfTrack()

    fun addSleepTimerMinutes(delta: Int) {
        val currentRemaining = (playbackState.value.sleepTimerRemainingSeconds / 60).coerceAtLeast(0)
        val target = (currentRemaining + delta).coerceIn(1, 240)
        startSleepTimer(target)
    }

    fun cancelSleepTimer() {
        audioEngine.cancelSleepTimer()
        _playerSettings.value = _playerSettings.value.copy(
            isSleepTimerActive = false,
            sleepTimerRemainingMinutes = 0
        )
    }

    // Local Scanning, Smart Music Scanner & Duplicate Management
    fun rescanLocalLibrary() {
        rescanDeviceStorage()
    }

    fun scanCustomFolder(uri: Uri) {
        viewModelScope.launch {
            try {
                getApplication<Application>().contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}

            val currentScanner = _playerSettings.value.smartScannerSettings
            val uriStr = uri.toString()
            if (uriStr !in currentScanner.includedFolderPaths) {
                val updated = currentScanner.copy(includedFolderPaths = currentScanner.includedFolderPaths + uriStr)
                _playerSettings.value = _playerSettings.value.copy(smartScannerSettings = updated)
                persistSettings()
            }

            _isScanning.value = true
            try {
                val added = repository.scanCustomFolder(uri, _playerSettings.value.smartScannerSettings)
                _scannerStatusMessage.value = "Scanned folder: $added music track(s) added"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun rescanFolder(folderPath: String) {
        viewModelScope.launch {
            if (folderPath.startsWith("content://")) {
                _isScanning.value = true
                try {
                    val added = repository.scanCustomFolder(
                        Uri.parse(folderPath),
                        _playerSettings.value.smartScannerSettings
                    )
                    _scannerStatusMessage.value = "Folder rescanned ($added track(s))"
                } finally {
                    _isScanning.value = false
                }
            } else {
                rescanDeviceStorage()
            }
        }
    }

    fun updateSmartScannerSettings(
        triggerRescan: Boolean = true,
        transform: (SmartScannerSettings) -> SmartScannerSettings
    ) {
        val updated = transform(_playerSettings.value.smartScannerSettings)
        _playerSettings.value = _playerSettings.value.copy(smartScannerSettings = updated)
        persistSettings()
        if (triggerRescan) {
            rescanDeviceStorage()
        }
    }

    fun addExcludedFolder(folderPath: String) {
        val trimmed = folderPath.trim()
        if (trimmed.isBlank()) return
        updateSmartScannerSettings(triggerRescan = true) { current ->
            if (trimmed in current.excludedFolderPaths) current
            else current.copy(excludedFolderPaths = current.excludedFolderPaths + trimmed)
        }
        _scannerStatusMessage.value = "Folder excluded from SONIQ library"
    }

    fun removeExcludedFolder(folderPath: String) {
        updateSmartScannerSettings(triggerRescan = true) { current ->
            current.copy(excludedFolderPaths = current.excludedFolderPaths.filterNot { it == folderPath })
        }
        _scannerStatusMessage.value = "Folder restored to SONIQ scanner"
    }

    fun removeIncludedFolder(folderPath: String) {
        updateSmartScannerSettings(triggerRescan = true) { current ->
            current.copy(includedFolderPaths = current.includedFolderPaths.filterNot { it == folderPath })
        }
    }

    fun updateLibraryQualityFilter(transform: (LibraryQualityFilter) -> LibraryQualityFilter) {
        _libraryQualityFilter.value = transform(_libraryQualityFilter.value)
    }

    fun resetLibraryQualityFilter() {
        _libraryQualityFilter.value = LibraryQualityFilter()
    }

    fun markExcludedAsMusic(excluded: ExcludedAudioEntity) {
        viewModelScope.launch {
            repository.applyUserAudioDecision(
                trackId = excluded.id,
                audioUrl = excluded.audioUrl,
                filePath = excluded.localFilePath,
                decision = UserOverrideDecision.INCLUDE_MUSIC
            )
            _scannerStatusMessage.value = "'${excluded.title}' added to Music Library"
        }
    }

    fun markTrackClassification(track: Track, decision: UserOverrideDecision) {
        viewModelScope.launch {
            repository.applyUserAudioDecision(
                trackId = track.id,
                audioUrl = track.audioUrl,
                filePath = track.localFilePath ?: "",
                decision = decision
            )
            _scannerStatusMessage.value = "'${track.title}' — ${decision.displayName}"
        }
    }

    fun keepDuplicateVersion(group: DuplicateGroup, trackToKeep: Track) {
        viewModelScope.launch {
            repository.applyUserAudioDecision(
                trackId = trackToKeep.id,
                audioUrl = trackToKeep.audioUrl,
                filePath = trackToKeep.localFilePath ?: "",
                decision = UserOverrideDecision.INCLUDE_MUSIC
            )
            group.tracks.filter { it.id != trackToKeep.id }.forEach { other ->
                repository.applyUserAudioDecision(
                    trackId = other.id,
                    audioUrl = other.audioUrl,
                    filePath = other.localFilePath ?: "",
                    decision = UserOverrideDecision.EXCLUDE_MANUAL
                )
            }
            _scannerStatusMessage.value = "Kept '${trackToKeep.title}' (${trackToKeep.fileFormat}) in Library"
        }
    }

    fun keepHighestQualityForGroup(group: DuplicateGroup) {
        val recommended = group.tracks.find { it.id == group.recommendedTrackId } ?: return
        keepDuplicateVersion(group, recommended)
    }

    fun removeDuplicateFromLibrary(track: Track) {
        markTrackClassification(track, UserOverrideDecision.EXCLUDE_MANUAL)
    }

    fun removeDuplicatesFromLibrary(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            tracks.forEach { track ->
                repository.applyUserAudioDecision(
                    trackId = track.id,
                    audioUrl = track.audioUrl,
                    filePath = track.localFilePath ?: "",
                    decision = UserOverrideDecision.EXCLUDE_MANUAL
                )
            }
            _scannerStatusMessage.value = "Removed ${tracks.size} selected duplicate(s) from Library"
        }
    }

    fun requestDeleteAudioFiles(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            var deletedCount = 0
            for (track in tracks) {
                when (val result = repository.deleteTrackFile(track)) {
                    is FileDeleteResult.Deleted -> deletedCount++
                    is FileDeleteResult.RequiresSystemConfirmation -> {
                        _pendingSystemDeleteRequest.value = result.intentSender to result.track
                    }
                    is FileDeleteResult.Failed -> Unit
                }
            }
            if (deletedCount > 0) {
                _scannerStatusMessage.value = "Deleted $deletedCount selected file(s) from device"
            }
        }
    }

    fun requestDeleteAudioFile(track: Track) {
        viewModelScope.launch {
            when (val result = repository.deleteTrackFile(track)) {
                is FileDeleteResult.Deleted -> {
                    _scannerStatusMessage.value = "Deleted '${track.title}' from device"
                }
                is FileDeleteResult.RequiresSystemConfirmation -> {
                    _pendingSystemDeleteRequest.value = result.intentSender to result.track
                }
                is FileDeleteResult.Failed -> {
                    _scannerStatusMessage.value = result.message
                }
            }
        }
    }

    fun onSystemDeleteResult(approved: Boolean) {
        val pending = _pendingSystemDeleteRequest.value
        _pendingSystemDeleteRequest.value = null
        if (approved && pending != null) {
            viewModelScope.launch {
                repository.finalizeTrackDeleted(pending.second.id)
                _scannerStatusMessage.value = "Deleted '${pending.second.title}' from storage"
            }
        }
    }

    fun ignoreDuplicateGroup(group: DuplicateGroup) {
        viewModelScope.launch {
            repository.ignoreDuplicateGroup(group.groupSignature)
            _scannerStatusMessage.value = "Marked as separate songs"
        }
    }

    fun mergeDuplicateMetadata(group: DuplicateGroup, targetTrack: Track) {
        viewModelScope.launch {
            repository.mergeDuplicateMetadata(group, targetTrack)
            _scannerStatusMessage.value = "Merged best album metadata into '${targetTrack.title}'"
        }
    }

    fun clearScannerStatusMessage() {
        _scannerStatusMessage.value = null
    }

    // Customization & Theming
    fun updateUiInterfaceStyle(style: UiInterfaceStyle) {
        _playerSettings.value = _playerSettings.value.copy(uiInterfaceStyle = style)
        persistSettings()
    }

    fun updateThemePalette(palette: ThemePaletteOption) {
        val current = _playerSettings.value
        val nextBg = when (current.bgTheme) {
            BackgroundThemeMode.SYSTEM_AUTO, BackgroundThemeMode.AMOLED_BLACK -> current.bgTheme
            else -> if (palette.isDarkPalette) BackgroundThemeMode.DARK else BackgroundThemeMode.LIGHT
        }
        val nextAccent = if (palette == ThemePaletteOption.KOMI_INDUSTRIAL) {
            AccentColorTheme.KOMI_RED
        } else {
            AccentColorTheme.PINK
        }
        _playerSettings.value = current.copy(
            appThemePreset = com.example.data.model.AppThemePreset.KOMI_INDUSTRIAL,
            themePalette = palette,
            accentTheme = nextAccent,
            isDarkMode = palette.isDarkPalette,
            bgTheme = nextBg,
            customButtonHex = ""
        )
        persistSettings()
    }

    fun updateTypography(option: AppTypographyOption) {
        _playerSettings.value = _playerSettings.value.copy(typographyOption = option)
        persistSettings()
    }

    fun updateCustomButtonHex(hex: String) {
        _playerSettings.value = _playerSettings.value.copy(customButtonHex = hex.trim())
        persistSettings()
    }

    fun updateCustomIconHex(hex: String) {
        _playerSettings.value = _playerSettings.value.copy(customIconHex = hex.trim())
        persistSettings()
    }

    fun updateNavTabs(order: List<String>, hidden: Set<String>) {
        val safeHidden = hidden.filter { it != com.example.data.model.NavTabId.SETTINGS.name }.toSet()
        _playerSettings.value = _playerSettings.value.copy(
            navTabOrder = order,
            hiddenNavTabs = safeHidden
        )
        persistSettings()
    }

    // Home Sort & Custom Song Order Management
    fun setHomeSortOption(option: HomeSortOption) {
        val updatedCustomOrder = if (option == HomeSortOption.CUSTOM_ORDER && _playerSettings.value.customSongOrderIds.isEmpty()) {
            TrackSorter.reconcileCustomOrder(emptyList(), allTracks.value)
        } else {
            _playerSettings.value.customSongOrderIds
        }
        val defaultAscending = when (option) {
            HomeSortOption.TITLE_ASC,
            HomeSortOption.ARTIST_ASC,
            HomeSortOption.ALBUM_ASC,
            HomeSortOption.DURATION_ASC,
            HomeSortOption.CUSTOM_ORDER -> true
            else -> false
        }
        _playerSettings.value = _playerSettings.value.copy(
            homeSortOption = option,
            homeSortAscending = defaultAscending,
            customSongOrderIds = updatedCustomOrder
        )
        persistSettings()
    }

    fun toggleHomeSortDirection() {
        val cur = _playerSettings.value
        val toggledOption = when (cur.homeSortOption) {
            HomeSortOption.TITLE_ASC -> HomeSortOption.TITLE_DESC
            HomeSortOption.TITLE_DESC -> HomeSortOption.TITLE_ASC
            HomeSortOption.ARTIST_ASC -> HomeSortOption.ARTIST_DESC
            HomeSortOption.ARTIST_DESC -> HomeSortOption.ARTIST_ASC
            HomeSortOption.DURATION_ASC -> HomeSortOption.DURATION_DESC
            HomeSortOption.DURATION_DESC -> HomeSortOption.DURATION_ASC
            else -> cur.homeSortOption
        }
        _playerSettings.value = cur.copy(
            homeSortOption = toggledOption,
            homeSortAscending = !cur.homeSortAscending
        )
        persistSettings()
    }

    fun saveCustomSongOrder(orderedIds: List<String>, activateCustomSort: Boolean = false) {
        val cleanIds = TrackSorter.reconcileCustomOrder(orderedIds, allTracks.value)
        _playerSettings.value = _playerSettings.value.copy(
            customSongOrderIds = cleanIds,
            homeSortOption = if (activateCustomSort) HomeSortOption.CUSTOM_ORDER else _playerSettings.value.homeSortOption,
            homeSortAscending = if (activateCustomSort) true else _playerSettings.value.homeSortAscending
        )
        persistSettings()
    }

    fun restoreOriginalSongOrder() {
        val defaultOrder = TrackSorter.sortTracks(allTracks.value, HomeSortOption.RECENTLY_ADDED).map { it.id }
        _playerSettings.value = _playerSettings.value.copy(customSongOrderIds = defaultOrder)
        persistSettings()
    }

    fun toggleDarkMode(isDark: Boolean) {
        val newBg = if (isDark) BackgroundThemeMode.DARK else BackgroundThemeMode.LIGHT
        _playerSettings.value = _playerSettings.value.copy(
            appThemePreset = com.example.data.model.AppThemePreset.KOMI_INDUSTRIAL,
            isDarkMode = isDark,
            bgTheme = newBg
        )
        persistSettings()
    }

    fun updateBackgroundTheme(mode: BackgroundThemeMode) {
        _playerSettings.value = _playerSettings.value.copy(
            appThemePreset = com.example.data.model.AppThemePreset.KOMI_INDUSTRIAL,
            bgTheme = mode,
            isDarkMode = (mode != BackgroundThemeMode.LIGHT && mode != BackgroundThemeMode.PURE_WHITE && mode != BackgroundThemeMode.SYSTEM_AUTO)
        )
        persistSettings()
    }

    fun updateAccentTheme(accent: AccentColorTheme) {
        _playerSettings.value = _playerSettings.value.copy(accentTheme = accent)
        persistSettings()
    }

    fun updateCustomAccentHex(hex: String) {
        _playerSettings.value = _playerSettings.value.copy(
            customAccentHex = hex,
            accentTheme = AccentColorTheme.CUSTOM
        )
        persistSettings()
    }

    fun updateCustomBgHex(hex: String) {
        _playerSettings.value = _playerSettings.value.copy(
            customBgHex = hex,
            bgTheme = BackgroundThemeMode.CUSTOM_THEME
        )
        persistSettings()
    }

    fun applyAppIcon(variant: AppIconVariant): com.example.util.IconSwitchResult {
        val result = AppIconManager.applyIcon(getApplication(), variant)
        _lastIconSwitchResult.value = result
        if (result.success) {
            _playerSettings.value = _playerSettings.value.copy(appIcon = variant.toCustomAppIcon())
            persistSettings()
        }
        return result
    }

    fun getVerifiedActiveAppIcon(): AppIconVariant {
        return AppIconManager.getActiveIconVariant(getApplication())
    }

    fun updateFontStudioSettings(transform: (com.example.data.model.FontStudioSettings) -> com.example.data.model.FontStudioSettings) {
        _playerSettings.value = _playerSettings.value.copy(
            fontStudioSettings = transform(_playerSettings.value.fontStudioSettings)
        )
        persistSettings()
    }

    fun applyFontToAllRoles(font: com.example.data.model.SoniqFontFamily) {
        _playerSettings.value = _playerSettings.value.copy(
            fontStudioSettings = _playerSettings.value.fontStudioSettings.applyFontToAll(font)
        )
        persistSettings()
    }

    fun resetFontStudio() {
        _playerSettings.value = _playerSettings.value.copy(
            fontStudioSettings = com.example.data.model.FontStudioSettings(),
            typographyOption = AppTypographyOption.INDUSTRIAL_CONDENSED
        )
        persistSettings()
    }

    fun setCrossfadeSeconds(seconds: Int) {
        _playerSettings.value = _playerSettings.value.copy(crossfadeSeconds = seconds.coerceIn(0, 10))
        persistSettings()
    }

    fun setGaplessEnabled(enabled: Boolean) {
        _playerSettings.value = _playerSettings.value.copy(isGaplessEnabled = enabled)
        persistSettings()
    }

    fun setVolumeNormalizationEnabled(enabled: Boolean) {
        _playerSettings.value = _playerSettings.value.copy(isVolumeNormalizationEnabled = enabled)
        persistSettings()
    }

    fun setReplayGainEnabled(enabled: Boolean) {
        _playerSettings.value = _playerSettings.value.copy(isReplayGainEnabled = enabled)
        persistSettings()
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        val targetMode = if (enabled) AnimationPerformanceMode.FULL else AnimationPerformanceMode.DISABLED_NON_ESSENTIAL
        _playerSettings.value = _playerSettings.value.copy(
            isAnimationsEnabled = enabled,
            animationPerformanceMode = targetMode
        )
        persistSettings()
    }

    fun setAnimationPerformanceMode(mode: AnimationPerformanceMode) {
        _playerSettings.value = _playerSettings.value.copy(
            animationPerformanceMode = mode,
            isAnimationsEnabled = mode != AnimationPerformanceMode.DISABLED_NON_ESSENTIAL
        )
        persistSettings()
    }

    fun setPreferredRefreshRate(option: RefreshRateOption) {
        val safeOption = DisplayRefreshRateManager.resolveSafeOption(
            option,
            displayRefreshRateState.value.supportedOptions
        )
        _playerSettings.value = _playerSettings.value.copy(preferredRefreshRate = safeOption)
        persistSettings()
    }

    fun refreshPerformanceMetrics() {
        SoniqPerformanceMonitor.refreshSnapshot(displayRefreshRateState.value.activeRefreshRateHz)
    }

    fun setBlurredBackgroundEnabled(enabled: Boolean) {
        _playerSettings.value = _playerSettings.value.copy(isBlurredBackgroundEnabled = enabled)
        persistSettings()
    }

    fun updateArtworkStyle(style: ArtworkStyle) {
        _playerSettings.value = _playerSettings.value.copy(artworkStyle = style)
        persistSettings()
    }

    fun updatePlayerLayout(layout: PlayerLayout) {
        _playerSettings.value = _playerSettings.value.copy(playerLayout = layout)
        persistSettings()
    }

    fun updateVisualizerType(type: VisualizerType) {
        _playerSettings.value = _playerSettings.value.copy(visualizerType = type)
        persistSettings()
    }

    // ── Deep Customization Engine APIs ─────────────────────────────────────────

    fun selectAppThemePreset(preset: com.example.data.model.AppThemePreset) {
        val updatedBg = when (preset) {
            com.example.data.model.AppThemePreset.AMOLED_BLACK -> BackgroundThemeMode.AMOLED_BLACK
            com.example.data.model.AppThemePreset.MINIMAL_WHITE -> BackgroundThemeMode.PURE_WHITE
            com.example.data.model.AppThemePreset.MIDNIGHT_BLUE -> BackgroundThemeMode.MIDNIGHT_BLUE
            com.example.data.model.AppThemePreset.PURPLE_GALAXY -> BackgroundThemeMode.PURPLE
            com.example.data.model.AppThemePreset.CUSTOM_THEME -> BackgroundThemeMode.CUSTOM_THEME
            com.example.data.model.AppThemePreset.KOMI_INDUSTRIAL -> BackgroundThemeMode.LIGHT
            else -> if (preset.isDark) BackgroundThemeMode.DARK else BackgroundThemeMode.LIGHT
        }
        _playerSettings.value = _playerSettings.value.copy(
            appThemePreset = preset,
            bgTheme = updatedBg,
            isDarkMode = preset.isDark
        )
        persistSettings()
    }

    fun updateActiveCustomTheme(
        activateCustomTheme: Boolean = true,
        transform: (com.example.data.model.CustomThemeStudioData) -> com.example.data.model.CustomThemeStudioData
    ) {
        val cur = _playerSettings.value
        val updated = transform(cur.activeCustomTheme)
        _playerSettings.value = cur.copy(
            activeCustomTheme = updated,
            appThemePreset = if (activateCustomTheme) com.example.data.model.AppThemePreset.CUSTOM_THEME else cur.appThemePreset
        )
        persistSettings()
    }

    fun saveCustomTheme(name: String, themeData: com.example.data.model.CustomThemeStudioData = _playerSettings.value.activeCustomTheme): com.example.data.model.CustomThemeStudioData {
        val trimmed = name.trim().ifBlank { "Custom Theme ${_playerSettings.value.savedCustomThemes.size + 1}" }
        val newEntry = themeData.copy(
            id = "theme_${System.currentTimeMillis()}_${_playerSettings.value.savedCustomThemes.size}",
            name = trimmed
        )
        _playerSettings.value = _playerSettings.value.copy(
            activeCustomTheme = newEntry,
            savedCustomThemes = _playerSettings.value.savedCustomThemes + newEntry,
            appThemePreset = com.example.data.model.AppThemePreset.CUSTOM_THEME
        )
        persistSettings()
        return newEntry
    }

    fun applySavedCustomTheme(themeId: String) {
        val target = _playerSettings.value.savedCustomThemes.find { it.id == themeId } ?: return
        _playerSettings.value = _playerSettings.value.copy(
            activeCustomTheme = target,
            appThemePreset = com.example.data.model.AppThemePreset.CUSTOM_THEME
        )
        persistSettings()
    }

    fun renameSavedCustomTheme(themeId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val cur = _playerSettings.value
        _playerSettings.value = cur.copy(
            savedCustomThemes = cur.savedCustomThemes.map { if (it.id == themeId) it.copy(name = trimmed) else it },
            activeCustomTheme = if (cur.activeCustomTheme.id == themeId) cur.activeCustomTheme.copy(name = trimmed) else cur.activeCustomTheme
        )
        persistSettings()
    }

    fun duplicateSavedCustomTheme(themeId: String): com.example.data.model.CustomThemeStudioData? {
        val source = _playerSettings.value.savedCustomThemes.find { it.id == themeId } ?: return null
        return saveCustomTheme("${source.name} Copy", source)
    }

    fun deleteSavedCustomTheme(themeId: String) {
        val cur = _playerSettings.value
        _playerSettings.value = cur.copy(
            savedCustomThemes = cur.savedCustomThemes.filterNot { it.id == themeId }
        )
        persistSettings()
    }

    fun resetThemeToDefault() {
        _playerSettings.value = _playerSettings.value.copy(
            appThemePreset = com.example.data.model.AppThemePreset.KOMI_INDUSTRIAL,
            themePalette = ThemePaletteOption.KOMI_INDUSTRIAL,
            bgTheme = BackgroundThemeMode.LIGHT,
            accentTheme = AccentColorTheme.KOMI_RED,
            customAccentHex = "#E12626",
            customBgHex = "#F5EFE2",
            customButtonHex = "",
            customIconHex = "",
            isDarkMode = false,
            activeCustomTheme = com.example.data.model.CustomThemeStudioData()
        )
        persistSettings()
    }

    fun updateHomeCustomization(transform: (com.example.data.model.HomeCustomizationSettings) -> com.example.data.model.HomeCustomizationSettings) {
        _playerSettings.value = _playerSettings.value.copy(
            homeCustomization = transform(_playerSettings.value.homeCustomization)
        )
        persistSettings()
    }

    fun updatePlayerCustomization(transform: (com.example.data.model.PlayerCustomizationSettings) -> com.example.data.model.PlayerCustomizationSettings) {
        val updated = transform(_playerSettings.value.playerCustomization)
        val mappedLegacyLayout = if (updated.layoutStyle == com.example.data.model.FullPlayerLayoutStyle.FULLSCREEN_LYRICS) {
            PlayerLayout.FULLSCREEN_LYRICS
        } else {
            PlayerLayout.CLASSIC_PLAYER
        }
        _playerSettings.value = _playerSettings.value.copy(
            playerCustomization = updated,
            playerLayout = mappedLegacyLayout
        )
        persistSettings()
    }

    fun updateNavCustomization(transform: (com.example.data.model.NavigationCustomizationSettings) -> com.example.data.model.NavigationCustomizationSettings) {
        _playerSettings.value = _playerSettings.value.copy(
            navCustomization = transform(_playerSettings.value.navCustomization)
        )
        persistSettings()
    }

    fun updateIconCustomization(transform: (com.example.data.model.IconCustomizationSettings) -> com.example.data.model.IconCustomizationSettings) {
        _playerSettings.value = _playerSettings.value.copy(
            iconCustomization = transform(_playerSettings.value.iconCustomization)
        )
        persistSettings()
    }

    fun updateGranularAnimations(transform: (com.example.data.model.GranularAnimationSettings) -> com.example.data.model.GranularAnimationSettings) {
        _playerSettings.value = _playerSettings.value.copy(
            granularAnimations = transform(_playerSettings.value.granularAnimations)
        )
        persistSettings()
    }

    fun updateDisplayCustomization(transform: (com.example.data.model.DisplayCustomizationSettings) -> com.example.data.model.DisplayCustomizationSettings) {
        val cur = _playerSettings.value
        val updated = transform(cur.displayCustomization)
        val newAnimMode = when {
            updated.batteryFriendlyMode -> AnimationPerformanceMode.MINIMAL
            updated.reducedMotion && cur.animationPerformanceMode == AnimationPerformanceMode.FULL -> AnimationPerformanceMode.REDUCED
            else -> cur.animationPerformanceMode
        }
        val newRefresh = if (updated.batteryFriendlyMode && cur.preferredRefreshRate.targetHz > 60) {
            RefreshRateOption.HZ_60
        } else {
            cur.preferredRefreshRate
        }
        _playerSettings.value = cur.copy(
            displayCustomization = updated,
            animationPerformanceMode = newAnimMode,
            preferredRefreshRate = newRefresh
        )
        persistSettings()
    }

    fun updateNotificationSettings(
        showPlaybackNotifications: Boolean = _playerSettings.value.showPlaybackNotifications,
        showLockScreenControls: Boolean = _playerSettings.value.showLockScreenControls,
        showNotificationArtwork: Boolean = _playerSettings.value.showNotificationArtwork
    ) {
        _playerSettings.value = _playerSettings.value.copy(
            showPlaybackNotifications = showPlaybackNotifications,
            showLockScreenControls = showLockScreenControls,
            showNotificationArtwork = showNotificationArtwork
        )
        persistSettings()
    }

    fun updateThemeSchedule(
        transform: (com.example.data.model.ThemeScheduleSettings) -> com.example.data.model.ThemeScheduleSettings
    ) {
        _playerSettings.value = _playerSettings.value.copy(
            themeSchedule = transform(_playerSettings.value.themeSchedule)
        )
        persistSettings()
    }

    fun updateVisualizerCustomization(
        transform: (com.example.data.model.VisualizerCustomizationSettings) -> com.example.data.model.VisualizerCustomizationSettings
    ) {
        _playerSettings.value = _playerSettings.value.copy(
            visualizerCustomization = transform(_playerSettings.value.visualizerCustomization)
        )
        persistSettings()
    }

    fun updateGestureCustomization(
        transform: (com.example.data.model.GestureCustomizationSettings) -> com.example.data.model.GestureCustomizationSettings
    ) {
        _playerSettings.value = _playerSettings.value.copy(
            gestureCustomization = transform(_playerSettings.value.gestureCustomization)
        )
        persistSettings()
    }

    fun updateAdvancedPlayback(
        transform: (com.example.data.model.AdvancedPlaybackSettings) -> com.example.data.model.AdvancedPlaybackSettings
    ) {
        val updated = transform(_playerSettings.value.advancedPlayback)
        MusicPlaybackService.publishBluetoothMetadata = updated.bluetoothShowTrackMeta
        _playerSettings.value = _playerSettings.value.copy(advancedPlayback = updated)
        persistSettings()
    }

    /**
     * Reverts live studio edits back to a captured snapshot (Cancel button behavior),
     * preserving saved themes, profiles, library scan rules, and custom song order.
     */
    fun restoreSettingsSnapshot(snapshot: PlayerSettings) {
        val cur = _playerSettings.value
        _playerSettings.value = snapshot.copy(
            savedCustomThemes = cur.savedCustomThemes,
            savedProfiles = cur.savedProfiles,
            smartScannerSettings = cur.smartScannerSettings,
            customSongOrderIds = cur.customSongOrderIds,
            songLyricsOffsets = cur.songLyricsOffsets
        )
        MusicPlaybackService.publishBluetoothMetadata = snapshot.advancedPlayback.bluetoothShowTrackMeta
        if (snapshot.appIcon != cur.appIcon) {
            _lastIconSwitchResult.value = AppIconManager.applyIcon(
                getApplication(),
                AppIconVariant.fromCustomAppIcon(snapshot.appIcon)
            )
        }
        persistSettings()
    }

    fun executeGestureAction(
        action: com.example.data.model.GestureAction,
        onShowTrackInfo: () -> Unit = {},
        onOpenLyrics: () -> Unit = {}
    ) {
        when (action) {
            com.example.data.model.GestureAction.NEXT_TRACK -> playNextTrack()
            com.example.data.model.GestureAction.PREVIOUS_TRACK -> playPreviousTrack()
            com.example.data.model.GestureAction.TOGGLE_PLAY_PAUSE -> togglePlayPause()
            com.example.data.model.GestureAction.TOGGLE_FAVORITE -> {
                playbackState.value.currentTrack?.let { toggleFavorite(it) }
            }
            com.example.data.model.GestureAction.SHOW_TRACK_INFO -> onShowTrackInfo()
            com.example.data.model.GestureAction.MINIMIZE_PLAYER -> closeFullPlayer()
            com.example.data.model.GestureAction.OPEN_LYRICS -> onOpenLyrics()
            com.example.data.model.GestureAction.OPEN_QUEUE -> openQueueSheet()
            com.example.data.model.GestureAction.DISABLED -> Unit
        }
    }

    // ── Customization Profiles & Export / Import ───────────────────────────────

    fun saveCustomizationProfile(name: String): com.example.data.model.CustomizationProfile {
        val cur = _playerSettings.value
        val trimmed = name.trim().ifBlank { "Profile ${cur.savedProfiles.size + 1}" }
        val snapshot = settingsRepository.exportCustomizationJson(cur)
        val profile = com.example.data.model.CustomizationProfile(
            id = "profile_${System.currentTimeMillis()}_${cur.savedProfiles.size}",
            name = trimmed,
            createdAtMs = System.currentTimeMillis(),
            snapshotJson = snapshot
        )
        _playerSettings.value = cur.copy(
            savedProfiles = cur.savedProfiles + profile,
            activeProfileId = profile.id
        )
        persistSettings()
        return profile
    }

    fun switchCustomizationProfile(profileId: String): Boolean {
        val cur = _playerSettings.value
        val profile = cur.savedProfiles.find { it.id == profileId } ?: return false
        val imported = settingsRepository.importCustomizationJson(cur, profile.snapshotJson) ?: return false
        _playerSettings.value = imported.copy(
            savedProfiles = cur.savedProfiles,
            activeProfileId = profile.id
        )
        if (imported.appIcon != cur.appIcon) {
            _lastIconSwitchResult.value = AppIconManager.applyIcon(
                getApplication(),
                AppIconVariant.fromCustomAppIcon(imported.appIcon)
            )
        }
        persistSettings()
        return true
    }

    fun renameCustomizationProfile(profileId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val cur = _playerSettings.value
        _playerSettings.value = cur.copy(
            savedProfiles = cur.savedProfiles.map { if (it.id == profileId) it.copy(name = trimmed) else it }
        )
        persistSettings()
    }

    fun duplicateCustomizationProfile(profileId: String): com.example.data.model.CustomizationProfile? {
        val cur = _playerSettings.value
        val source = cur.savedProfiles.find { it.id == profileId } ?: return null
        val dup = source.copy(
            id = "profile_${System.currentTimeMillis()}_${cur.savedProfiles.size}",
            name = "${source.name} Copy",
            createdAtMs = System.currentTimeMillis()
        )
        _playerSettings.value = cur.copy(savedProfiles = cur.savedProfiles + dup)
        persistSettings()
        return dup
    }

    fun deleteCustomizationProfile(profileId: String) {
        val cur = _playerSettings.value
        _playerSettings.value = cur.copy(
            savedProfiles = cur.savedProfiles.filterNot { it.id == profileId },
            activeProfileId = if (cur.activeProfileId == profileId) null else cur.activeProfileId
        )
        persistSettings()
    }

    fun exportCurrentCustomizationJson(): String {
        return settingsRepository.exportCustomizationJson(_playerSettings.value)
    }

    fun importCustomizationFromJson(rawJson: String): Boolean {
        val cur = _playerSettings.value
        val imported = settingsRepository.importCustomizationJson(cur, rawJson) ?: return false
        _playerSettings.value = imported
        if (imported.appIcon != cur.appIcon) {
            _lastIconSwitchResult.value = AppIconManager.applyIcon(
                getApplication(),
                AppIconVariant.fromCustomAppIcon(imported.appIcon)
            )
        }
        persistSettings()
        return true
    }

    fun restoreDefaultAppearance() {
        val cur = _playerSettings.value
        val defaults = PlayerSettings()
        _playerSettings.value = defaults.copy(
            smartScannerSettings = cur.smartScannerSettings,
            customSongOrderIds = cur.customSongOrderIds,
            homeSortOption = cur.homeSortOption,
            homeSortAscending = cur.homeSortAscending,
            songLyricsOffsets = cur.songLyricsOffsets,
            savedCustomThemes = cur.savedCustomThemes,
            savedProfiles = cur.savedProfiles,
            activeProfileId = null
        )
        if (cur.appIcon != CustomAppIcon.ORIGINAL_SONIQ) {
            _lastIconSwitchResult.value = AppIconManager.applyIcon(getApplication(), AppIconVariant.ORIGINAL_SONIQ)
        }
        persistSettings()
    }

    fun getAudioHardwareCapabilities(): AudioHardwareCapabilities {
        val ctx = getApplication<Application>()
        val audioManager = ctx.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager
        val outputs = mutableListOf<String>()
        var maxSampleRate = 48000
        try {
            val devices = audioManager?.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
            for (d in devices) {
                val label = when (d.type) {
                    android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Built-in Speaker"
                    android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                    android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headphones (3.5mm)"
                    android.media.AudioDeviceInfo.TYPE_USB_HEADSET,
                    android.media.AudioDeviceInfo.TYPE_USB_DEVICE -> "USB-C DAC / Audio"
                    android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth A2DP (${d.productName})"
                    android.media.AudioDeviceInfo.TYPE_BLE_HEADSET -> "Bluetooth LE Audio"
                    android.media.AudioDeviceInfo.TYPE_HDMI -> "HDMI Digital Out"
                    else -> null
                }
                if (label != null && label !in outputs) outputs.add(label)
                d.sampleRates.maxOrNull()?.let { if (it > maxSampleRate) maxSampleRate = it }
            }
        } catch (_: Exception) {}
        if (outputs.isEmpty()) outputs.add("Built-in Audio Output")
        val spatialSupported = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S_V2) {
            try {
                audioManager?.spatializer?.isAvailable == true && audioManager.spatializer.isEnabled
            } catch (_: Exception) { false }
        } else false
        return AudioHardwareCapabilities(
            activeOutputDevices = outputs,
            supportedFormats = listOf("FLAC (Lossless Hi-Res)", "WAV (PCM)", "MP3", "AAC / M4A", "OGG Vorbis", "OPUS"),
            maxSupportedSampleRateHz = maxSampleRate,
            supportsSpatialAudioHardware = spatialSupported
        )
    }

    // Developer Update Operations
    fun checkForUpdates(forceAvailable: Boolean = false) {
        viewModelScope.launch {
            updateRepository.checkForUpdates(forceAvailable)
        }
    }

    fun downloadUpdate() {
        val state = updateState.value
        if (state is UpdateCheckState.Available) {
            viewModelScope.launch {
                updateRepository.downloadUpdate(state.updateInfo)
            }
        }
    }

    fun promptInstallUpdate() {
        val state = updateState.value
        if (state is UpdateCheckState.ReadyToInstall) {
            updateRepository.promptInstall(state.localApkPath)
        }
    }

    fun resetUpdateState() {
        updateRepository.resetState()
    }

    // Navigation & Sheet Openers
    fun navigateTo(destination: MainNavDestination) {
        _activeSubScreen.value = null
        _selectedPlaylist.value = null
        _currentDestination.value = destination
    }

    fun openSubScreen(subScreen: SoniqSubScreen) {
        _activeSubScreen.value = subScreen
    }

    fun closeSubScreen() {
        _activeSubScreen.value = null
    }

    fun selectPlaylist(playlist: Playlist?) {
        _selectedPlaylist.value = playlist
    }

    fun selectAlbum(album: LocalAlbum?) {
        _selectedAlbum.value = album
    }

    fun selectArtist(artist: LocalArtist?) {
        _selectedArtist.value = artist
    }

    fun selectFolder(folder: LocalFolder?) {
        _selectedFolder.value = folder
    }

    private val _initialPlayerViewMode = MutableStateFlow(0)
    val initialPlayerViewMode: StateFlow<Int> = _initialPlayerViewMode.asStateFlow()

    fun openFullPlayer() {
        val currentTrack = playbackState.value.currentTrack
        val lyricsExist = _parsedLyrics.value.isNotEmpty() || (currentTrack?.lyrics?.isNotBlank() == true)
        val shouldShowLyrics = (_playerSettings.value.lyricsSettings.autoDisplayLyrics && lyricsExist) ||
            _playerSettings.value.playerLayout == PlayerLayout.FULLSCREEN_LYRICS
        _initialPlayerViewMode.value = if (shouldShowLyrics) 1 else 0
        _isFullPlayerOpen.value = true
    }

    fun closeFullPlayer() {
        _isFullPlayerOpen.value = false
    }

    fun openFullPlayerWithLyrics() {
        _initialPlayerViewMode.value = 1
        _isFullPlayerOpen.value = true
    }

    fun openQueueSheet() {
        _isQueueOpen.value = true
    }

    fun closeQueueSheet() {
        _isQueueOpen.value = false
    }

    fun openSleepTimerSheet() {
        _isSleepTimerSheetOpen.value = true
    }

    fun closeSleepTimerSheet() {
        _isSleepTimerSheetOpen.value = false
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSearchCategory(index: Int) {
        _searchCategoryIndex.value = index
    }

    private fun recordCompletedTrackStats(track: Track, playedSeconds: Long) {
        val current = _listeningStats.value
        val validSeconds = playedSeconds.coerceIn(0L, 7200L)
        _listeningStats.value = current.copy(
            tracksCompleted = current.tracksCompleted + 1,
            totalPlaySeconds = current.totalPlaySeconds + validSeconds,
            topGenre = track.genre.takeIf { it.isNotBlank() } ?: current.topGenre,
            topArtist = track.artist.takeIf { it.isNotBlank() && !it.equals("Unknown Artist", true) } ?: current.topArtist
        )
        persistStats()
    }

    // Service Notification & ExoPlayer State Callbacks
    override fun onNotificationPlay() {
        audioEngine.syncPlayingStateFromService(true)
    }

    override fun onNotificationPause() {
        audioEngine.syncPlayingStateFromService(false)
    }

    override fun onNotificationNext() = playNextTrack(isAutoAdvance = false)
    override fun onNotificationPrevious() = playPreviousTrack()
    override fun onNotificationSeek(positionMs: Long) = seekTo(positionMs)
    override fun onTrackCompleted() = handleTrackCompleted()

    override fun onPlaybackStateUpdated(isPlaying: Boolean, isBuffering: Boolean, positionMs: Long, durationMs: Long) {
        audioEngine.onServicePlaybackStateUpdated(isPlaying, isBuffering, positionMs, durationMs)
    }

    override fun onPlayerError(errorMessage: String) {
        audioEngine.setPlaybackError(errorMessage)
    }

    override fun onCleared() {
        super.onCleared()
        if (MusicPlaybackService.serviceCallback === this) {
            MusicPlaybackService.serviceCallback = null
        }
        audioEngine.release()
    }
}
