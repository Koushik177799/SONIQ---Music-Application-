package com.example

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AnimationPerformanceMode
import com.example.data.model.NavigationLayoutMode
import com.example.data.model.PlayerCustomizationSettings
import com.example.ui.components.AnimatedLiquidAuroraBackground
import com.example.ui.components.MiniPlayer
import com.example.ui.components.SleepTimerSheet
import com.example.ui.components.SoniqBottomNavBar
import com.example.ui.components.SoniqSideNavRail
import com.example.ui.screens.equalizer.EqualizerScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.library.LibraryScreen
import com.example.ui.screens.library.PlaylistDetailScreen
import com.example.ui.screens.player.FullPlayerScreen
import com.example.ui.screens.player.QueueSheet
import com.example.ui.screens.scanner.DuplicateSongsScreen
import com.example.ui.screens.scanner.ExcludedFilesScreen
import com.example.ui.screens.scanner.SmartScannerSettingsScreen
import com.example.ui.screens.search.SearchScreen
import com.example.ui.screens.settings.AdvancedPlaybackStudioScreen
import com.example.ui.screens.settings.AnimationsCustomizationScreen
import com.example.ui.screens.settings.DisplayAndPerformanceScreen
import com.example.ui.screens.settings.FontStudioScreen
import com.example.ui.screens.settings.GestureStudioScreen
import com.example.ui.screens.settings.HomeCustomizationScreen
import com.example.ui.screens.settings.IconsPersonalizationScreen
import com.example.ui.screens.settings.LyricsCustomizationScreen
import com.example.ui.screens.settings.NavigationCustomizationScreen
import com.example.ui.screens.settings.PlayerCustomizationScreen
import com.example.ui.screens.settings.ProfilesManagerScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.SongOrderManagementScreen
import com.example.ui.screens.settings.ThemeStudioScreen
import com.example.ui.screens.settings.VisualizerStudioScreen
import com.example.ui.theme.LocalAnimationPerformanceMode
import com.example.ui.theme.SoniqTheme
import com.example.ui.viewmodel.MainNavDestination
import com.example.ui.viewmodel.SoniqSubScreen
import com.example.ui.viewmodel.SoniqViewModel
import com.example.util.DisplayRefreshRateManager
import com.example.util.SoniqPerformanceMonitor
import com.example.util.configureAppCheck

class MainActivity : ComponentActivity() {

    override fun onStart() {
        super.onStart()
        runCatching {
            DisplayRefreshRateManager.startObserving(this)
            SoniqPerformanceMonitor.attach(window) {
                DisplayRefreshRateManager.displayState.value.activeRefreshRateHz
            }
        }
    }

    override fun onStop() {
        runCatching {
            SoniqPerformanceMonitor.detach(window)
            DisplayRefreshRateManager.stopObserving()
        }
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val viewModel: SoniqViewModel = viewModel()

            // Request only missing permissions; NEVER trigger a full-storage rescan on every launch
            // when audio permission is already granted (catalog initializes automatically if empty).
            val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                android.Manifest.permission.READ_MEDIA_AUDIO
            } else {
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            }
            val permissionsToRequest = remember {
                buildList {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(android.Manifest.permission.POST_NOTIFICATIONS)
                        add(android.Manifest.permission.READ_MEDIA_AUDIO)
                    } else {
                        add(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                    }
                }
            }

            val hadAudioPermissionBeforeRequest = remember {
                ContextCompat.checkSelfPermission(this@MainActivity, audioPermission) ==
                    PackageManager.PERMISSION_GRANTED
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { perms ->
                val hasAudioNow = perms[android.Manifest.permission.READ_MEDIA_AUDIO] == true ||
                    perms[android.Manifest.permission.READ_EXTERNAL_STORAGE] == true
                if (hasAudioNow && !hadAudioPermissionBeforeRequest) {
                    viewModel.rescanDeviceStorage()
                }
            }

            LaunchedEffect(Unit) {
                val missingPermissions = permissionsToRequest.filter { perm ->
                    ContextCompat.checkSelfPermission(this@MainActivity, perm) !=
                        PackageManager.PERMISSION_GRANTED
                }
                if (missingPermissions.isNotEmpty()) {
                    permissionLauncher.launch(missingPermissions.toTypedArray())
                }
            }

            // Narrowed root state flows: unrelated setting changes (crossfade, scanner, lyrics, etc.)
            // will NEVER recompose MainActivity or the root Scaffold.
            val themeConfig by viewModel.rootThemeConfig.collectAsStateWithLifecycle()
            val shellState by viewModel.rootShellState.collectAsStateWithLifecycle()
            val currentDestination by viewModel.currentDestination.collectAsStateWithLifecycle()
            val activeSubScreen by viewModel.activeSubScreen.collectAsStateWithLifecycle()
            val selectedPlaylist by viewModel.selectedPlaylist.collectAsStateWithLifecycle()
            val isFullPlayerOpen by viewModel.isFullPlayerOpen.collectAsStateWithLifecycle()
            val isQueueOpen by viewModel.isQueueOpen.collectAsStateWithLifecycle()
            val isSleepTimerOpen by viewModel.isSleepTimerSheetOpen.collectAsStateWithLifecycle()

            // Apply and restore preferred display refresh rate across all SONIQ screens
            LaunchedEffect(shellState.preferredRefreshRate) {
                runCatching {
                    DisplayRefreshRateManager.applyToActivity(
                        activity = this@MainActivity,
                        option = shellState.preferredRefreshRate
                    )
                }
            }

            // Re-evaluate automatic Day/Night Theme Schedule whenever SONIQ returns to foreground
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, viewModel) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshScheduledThemeIfNeeded()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val animMode = shellState.animationPerformanceMode
            val allowPlayerTransitions = shellState.playerTransitions
            val overlayEnter = remember(animMode, allowPlayerTransitions) {
                if (!allowPlayerTransitions) EnterTransition.None else when (animMode) {
                    AnimationPerformanceMode.FULL -> slideInVertically(initialOffsetY = { it }) + fadeIn()
                    AnimationPerformanceMode.REDUCED,
                    AnimationPerformanceMode.MINIMAL -> fadeIn(animationSpec = tween(110))
                    AnimationPerformanceMode.DISABLED_NON_ESSENTIAL -> EnterTransition.None
                }
            }
            val overlayExit = remember(animMode, allowPlayerTransitions) {
                if (!allowPlayerTransitions) ExitTransition.None else when (animMode) {
                    AnimationPerformanceMode.FULL -> slideOutVertically(targetOffsetY = { it }) + fadeOut()
                    AnimationPerformanceMode.REDUCED,
                    AnimationPerformanceMode.MINIMAL -> fadeOut(animationSpec = tween(100))
                    AnimationPerformanceMode.DISABLED_NON_ESSENTIAL -> ExitTransition.None
                }
            }

            // BackHandler logic for smooth gesture navigation
            BackHandler(
                enabled = isSleepTimerOpen ||
                    isQueueOpen ||
                    isFullPlayerOpen ||
                    activeSubScreen != null ||
                    selectedPlaylist != null ||
                    currentDestination != MainNavDestination.HOME
            ) {
                when {
                    isSleepTimerOpen -> viewModel.closeSleepTimerSheet()
                    isQueueOpen -> viewModel.closeQueueSheet()
                    isFullPlayerOpen -> viewModel.closeFullPlayer()
                    activeSubScreen != null -> viewModel.closeSubScreen()
                    selectedPlaylist != null -> viewModel.selectPlaylist(null)
                    currentDestination != MainNavDestination.HOME -> viewModel.navigateTo(MainNavDestination.HOME)
                }
            }

            CompositionLocalProvider(LocalAnimationPerformanceMode provides animMode) {
                SoniqTheme(themeConfig = themeConfig) {
                    val activeNeo = com.example.ui.theme.LocalNeoBrutalColors.current
                    val bgAnimIntensity = when (animMode) {
                        AnimationPerformanceMode.FULL -> if (shellState.isAnimationsEnabled) shellState.animationIntensity else 0f
                        AnimationPerformanceMode.REDUCED,
                        AnimationPerformanceMode.MINIMAL,
                        AnimationPerformanceMode.DISABLED_NON_ESSENTIAL -> 0f
                    }
                    val navLayoutMode = shellState.navCustomization.layoutMode

                    // Retro-Industrial / Active Theme Surface Background
                    AnimatedLiquidAuroraBackground(
                        enabled = shellState.isGradientBgEnabled,
                        isDark = activeNeo.isDark,
                        accentColor = activeNeo.buttonBg,
                        animationIntensity = bgAnimIntensity
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                if (navLayoutMode == NavigationLayoutMode.SIDE_RAIL) {
                                    SoniqSideNavRail(
                                        currentDestination = currentDestination,
                                        onNavigate = { viewModel.navigateTo(it) },
                                        tabOrder = shellState.navTabOrder,
                                        hiddenTabs = shellState.hiddenNavTabs,
                                        navCustomization = shellState.navCustomization
                                    )
                                }

                                // Main Scaffold — insulated from 200ms playback progress ticks
                                Scaffold(
                                    modifier = Modifier.weight(1f),
                                    containerColor = Color.Transparent,
                                    topBar = {
                                        if (navLayoutMode == NavigationLayoutMode.TOP_TABS) {
                                            Box(modifier = Modifier.statusBarsPadding()) {
                                                SoniqBottomNavBar(
                                                    currentDestination = currentDestination,
                                                    onNavigate = { viewModel.navigateTo(it) },
                                                    accentColor = shellState.accentPrimary,
                                                    navBarStyle = shellState.navBarStyle,
                                                    tabOrder = shellState.navTabOrder,
                                                    hiddenTabs = shellState.hiddenNavTabs,
                                                    navCustomization = shellState.navCustomization
                                                )
                                            }
                                        }
                                    },
                                    bottomBar = {
                                        Column {
                                            MiniPlayerHost(
                                                viewModel = viewModel,
                                                accentColor = shellState.accentPrimary,
                                                playerCustomization = shellState.playerCustomization,
                                                animateExpansion = shellState.miniPlayerExpansionAnimations
                                            )
                                            if (navLayoutMode != NavigationLayoutMode.TOP_TABS &&
                                                navLayoutMode != NavigationLayoutMode.SIDE_RAIL
                                            ) {
                                                SoniqBottomNavBar(
                                                    currentDestination = currentDestination,
                                                    onNavigate = { viewModel.navigateTo(it) },
                                                    accentColor = shellState.accentPrimary,
                                                    navBarStyle = shellState.navBarStyle,
                                                    tabOrder = shellState.navTabOrder,
                                                    hiddenTabs = shellState.hiddenNavTabs,
                                                    navCustomization = shellState.navCustomization
                                                )
                                            }
                                        }
                                    }
                                ) { innerPadding ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(innerPadding)
                                    ) {
                                        val saveableStateHolder = rememberSaveableStateHolder()
                                        val subScreen = activeSubScreen
                                        val playlist = selectedPlaylist
                                        when {
                                            subScreen == SoniqSubScreen.SMART_SCANNER_SETTINGS -> {
                                                SmartScannerSettingsScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.DUPLICATE_SONGS -> {
                                                DuplicateSongsScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.EXCLUDED_FILES -> {
                                                ExcludedFilesScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.SONG_ORDER_MANAGEMENT -> {
                                                SongOrderManagementScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.THEME_STUDIO -> {
                                                ThemeStudioScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.FONT_STUDIO -> {
                                                FontStudioScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.HOME_CUSTOMIZATION -> {
                                                HomeCustomizationScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.PLAYER_CUSTOMIZATION -> {
                                                PlayerCustomizationScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.LYRICS_CUSTOMIZATION -> {
                                                LyricsCustomizationScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.NAV_CUSTOMIZATION -> {
                                                NavigationCustomizationScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.ICONS_PERSONALIZATION -> {
                                                IconsPersonalizationScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.ANIMATIONS_CUSTOMIZATION -> {
                                                AnimationsCustomizationScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.DISPLAY_PERFORMANCE -> {
                                                DisplayAndPerformanceScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.PROFILES_MANAGER -> {
                                                ProfilesManagerScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.VISUALIZER_STUDIO -> {
                                                VisualizerStudioScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.GESTURE_STUDIO -> {
                                                GestureStudioScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            subScreen == SoniqSubScreen.PLAYBACK_STUDIO -> {
                                                AdvancedPlaybackStudioScreen(
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.closeSubScreen() }
                                                )
                                            }
                                            playlist != null -> {
                                                PlaylistDetailScreen(
                                                    playlist = playlist,
                                                    viewModel = viewModel,
                                                    onBack = { viewModel.selectPlaylist(null) }
                                                )
                                            }
                                            else -> {
                                                saveableStateHolder.SaveableStateProvider(currentDestination.name) {
                                                    when (currentDestination) {
                                                        MainNavDestination.HOME -> HomeScreen(viewModel = viewModel)
                                                        MainNavDestination.LIBRARY -> LibraryScreen(viewModel = viewModel)
                                                        MainNavDestination.SEARCH -> SearchScreen(viewModel = viewModel)
                                                        MainNavDestination.SETTINGS -> SettingsScreen(viewModel = viewModel)
                                                        MainNavDestination.EQUALIZER -> EqualizerScreen(viewModel = viewModel)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Full Player Overlay
                            AnimatedVisibility(
                                visible = isFullPlayerOpen,
                                enter = overlayEnter,
                                exit = overlayExit
                            ) {
                                FullPlayerScreen(
                                    viewModel = viewModel,
                                    onClose = { viewModel.closeFullPlayer() },
                                    onOpenQueue = { viewModel.openQueueSheet() },
                                    onOpenEqualizer = {
                                        viewModel.closeFullPlayer()
                                        viewModel.navigateTo(MainNavDestination.EQUALIZER)
                                    }
                                )
                            }

                            // Up Next Queue Sheet Overlay
                            AnimatedVisibility(
                                visible = isQueueOpen,
                                enter = overlayEnter,
                                exit = overlayExit
                            ) {
                                QueueSheet(
                                    viewModel = viewModel,
                                    onClose = { viewModel.closeQueueSheet() }
                                )
                            }

                            // Sleep Timer Sheet
                            if (isSleepTimerOpen) {
                                SleepTimerSheet(
                                    viewModel = viewModel,
                                    onDismiss = { viewModel.closeSleepTimerSheet() },
                                    isDark = activeNeo.isDark,
                                    accentColor = activeNeo.buttonBg
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Isolates MiniPlayer state collection so MainActivity and active screens
 * never recompose when playback state updates.
 */
@Composable
private fun MiniPlayerHost(
    viewModel: SoniqViewModel,
    accentColor: Color,
    playerCustomization: PlayerCustomizationSettings,
    animateExpansion: Boolean
) {
    val nowPlaying by viewModel.nowPlayingMeta.collectAsStateWithLifecycle()
    MiniPlayer(
        nowPlaying = nowPlaying,
        onExpandPlayer = { viewModel.openFullPlayer() },
        onOpenLyrics = { viewModel.openFullPlayerWithLyrics() },
        onTogglePlayPause = { viewModel.togglePlayPause() },
        onNextTrack = { viewModel.playNextTrack() },
        onToggleFavorite = { viewModel.toggleFavorite(it) },
        accentColor = accentColor,
        playerCustomization = playerCustomization,
        animateExpansion = animateExpansion
    )
}

