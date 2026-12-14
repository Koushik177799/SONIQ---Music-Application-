package com.example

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AnimationPerformanceMode
import com.example.ui.components.AnimatedLiquidAuroraBackground
import com.example.ui.components.MiniPlayer
import com.example.ui.components.SleepTimerSheet
import com.example.ui.components.SoniqBottomNavBar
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
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.SongOrderManagementScreen
import com.example.ui.theme.CustomThemeConfig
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

            // Request Audio and Notification Permissions for Android 13+ (POST_NOTIFICATIONS & READ_MEDIA_AUDIO)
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

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { perms ->
                val hasAudio = perms[android.Manifest.permission.READ_MEDIA_AUDIO] == true ||
                    perms[android.Manifest.permission.READ_EXTERNAL_STORAGE] == true
                if (hasAudio) {
                    viewModel.rescanDeviceStorage()
                }
            }

            LaunchedEffect(Unit) {
                permissionLauncher.launch(permissionsToRequest.toTypedArray())
            }

            val playerSettings by viewModel.playerSettings.collectAsStateWithLifecycle()
            val currentDestination by viewModel.currentDestination.collectAsStateWithLifecycle()
            val activeSubScreen by viewModel.activeSubScreen.collectAsStateWithLifecycle()
            val selectedPlaylist by viewModel.selectedPlaylist.collectAsStateWithLifecycle()
            val isFullPlayerOpen by viewModel.isFullPlayerOpen.collectAsStateWithLifecycle()
            val isQueueOpen by viewModel.isQueueOpen.collectAsStateWithLifecycle()
            val isSleepTimerOpen by viewModel.isSleepTimerSheetOpen.collectAsStateWithLifecycle()

            // Apply and restore preferred display refresh rate across all SONIQ screens
            LaunchedEffect(playerSettings.preferredRefreshRate) {
                runCatching {
                    DisplayRefreshRateManager.applyToActivity(
                        activity = this@MainActivity,
                        option = playerSettings.preferredRefreshRate
                    )
                }
            }

            val themeConfig = remember(
                playerSettings.uiInterfaceStyle,
                playerSettings.themePalette,
                playerSettings.accentTheme,
                playerSettings.typographyOption,
                playerSettings.bgTheme,
                playerSettings.customAccentHex,
                playerSettings.customBgHex,
                playerSettings.customButtonHex,
                playerSettings.customIconHex,
                playerSettings.glassTransparency,
                playerSettings.blurIntensity
            ) {
                CustomThemeConfig(
                    uiInterfaceStyle = playerSettings.uiInterfaceStyle,
                    themePalette = playerSettings.themePalette,
                    accent = playerSettings.accentTheme,
                    typographyOption = playerSettings.typographyOption,
                    backgroundMode = playerSettings.bgTheme,
                    customAccentHex = playerSettings.customAccentHex,
                    customBgHex = playerSettings.customBgHex,
                    customButtonHex = playerSettings.customButtonHex,
                    customIconHex = playerSettings.customIconHex,
                    glassTransparency = playerSettings.glassTransparency,
                    blurIntensity = playerSettings.blurIntensity
                )
            }

            val animMode = playerSettings.animationPerformanceMode
            val overlayEnter = remember(animMode) {
                when (animMode) {
                    AnimationPerformanceMode.FULL -> slideInVertically(initialOffsetY = { it }) + fadeIn()
                    AnimationPerformanceMode.REDUCED -> fadeIn(animationSpec = tween(120))
                    AnimationPerformanceMode.DISABLED_NON_ESSENTIAL -> EnterTransition.None
                }
            }
            val overlayExit = remember(animMode) {
                when (animMode) {
                    AnimationPerformanceMode.FULL -> slideOutVertically(targetOffsetY = { it }) + fadeOut()
                    AnimationPerformanceMode.REDUCED -> fadeOut(animationSpec = tween(100))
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
                        AnimationPerformanceMode.FULL -> if (playerSettings.isAnimationsEnabled) playerSettings.animationIntensity else 0f
                        AnimationPerformanceMode.REDUCED,
                        AnimationPerformanceMode.DISABLED_NON_ESSENTIAL -> 0f
                    }
                    // Retro-Industrial Surface Background
                    AnimatedLiquidAuroraBackground(
                        enabled = playerSettings.isGradientBgEnabled,
                        isDark = activeNeo.isDark,
                        accentColor = activeNeo.buttonBg,
                        animationIntensity = bgAnimIntensity
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            // Main Scaffold — insulated from 200ms playback progress ticks
                            Scaffold(
                                containerColor = Color.Transparent,
                                bottomBar = {
                                    Column {
                                        MiniPlayerHost(
                                            viewModel = viewModel,
                                            accentColor = playerSettings.accentTheme.primary
                                        )
                                        SoniqBottomNavBar(
                                            currentDestination = currentDestination,
                                            onNavigate = { viewModel.navigateTo(it) },
                                            accentColor = playerSettings.accentTheme.primary,
                                            navBarStyle = playerSettings.navBarStyle,
                                            tabOrder = playerSettings.navTabOrder,
                                            hiddenTabs = playerSettings.hiddenNavTabs
                                        )
                                    }
                                }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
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
                                        playlist != null -> {
                                            PlaylistDetailScreen(
                                                playlist = playlist,
                                                viewModel = viewModel,
                                                onBack = { viewModel.selectPlaylist(null) }
                                            )
                                        }
                                        else -> {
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
    accentColor: Color
) {
    val nowPlaying by viewModel.nowPlayingMeta.collectAsStateWithLifecycle()
    MiniPlayer(
        nowPlaying = nowPlaying,
        onExpandPlayer = { viewModel.openFullPlayer() },
        onOpenLyrics = { viewModel.openFullPlayerWithLyrics() },
        onTogglePlayPause = { viewModel.togglePlayPause() },
        onNextTrack = { viewModel.playNextTrack() },
        onToggleFavorite = { viewModel.toggleFavorite(it) },
        accentColor = accentColor
    )
}
