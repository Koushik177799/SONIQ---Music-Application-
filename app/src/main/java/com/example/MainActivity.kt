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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AnimatedLiquidAuroraBackground
import com.example.ui.components.DynamicIslandView
import com.example.ui.components.MiniPlayer
import com.example.ui.components.SleepTimerSheet
import com.example.ui.components.SoniqBottomNavBar
import com.example.ui.screens.equalizer.EqualizerScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.library.LibraryScreen
import com.example.ui.screens.library.PlaylistDetailScreen
import com.example.ui.screens.player.FullPlayerScreen
import com.example.ui.screens.player.QueueSheet
import com.example.ui.screens.search.SearchScreen
import com.example.ui.screens.scanner.DuplicateSongsScreen
import com.example.ui.screens.scanner.ExcludedFilesScreen
import com.example.ui.screens.scanner.SmartScannerSettingsScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.SongOrderManagementScreen
import com.example.data.model.UiInterfaceStyle
import com.example.ui.theme.BackgroundThemeMode
import com.example.ui.theme.CustomThemeConfig
import com.example.ui.theme.SoniqTheme
import com.example.ui.viewmodel.MainNavDestination
import com.example.ui.viewmodel.SoniqSubScreen
import com.example.ui.viewmodel.SoniqViewModel
import com.example.util.configureAppCheck

class MainActivity : ComponentActivity() {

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

            val playerSettings by viewModel.playerSettings.collectAsState()
            val currentDestination by viewModel.currentDestination.collectAsState()
            val activeSubScreen by viewModel.activeSubScreen.collectAsState()
            val selectedPlaylist by viewModel.selectedPlaylist.collectAsState()
            val isFullPlayerOpen by viewModel.isFullPlayerOpen.collectAsState()
            val isQueueOpen by viewModel.isQueueOpen.collectAsState()
            val playbackState by viewModel.playbackState.collectAsState()
            val isDynamicIslandExpanded by viewModel.isDynamicIslandExpanded.collectAsState()
            val isSleepTimerOpen by viewModel.isSleepTimerSheetOpen.collectAsState()

            val themeConfig = CustomThemeConfig(
                uiInterfaceStyle = playerSettings.uiInterfaceStyle,
                themePalette = playerSettings.themePalette,
                accent = playerSettings.accentTheme,
                backgroundMode = playerSettings.bgTheme,
                customAccentHex = playerSettings.customAccentHex,
                customBgHex = playerSettings.customBgHex,
                glassTransparency = playerSettings.glassTransparency,
                blurIntensity = playerSettings.blurIntensity
            )

            // BackHandler logic for smooth gesture navigation
            BackHandler(
                enabled = isSleepTimerOpen ||
                    isDynamicIslandExpanded ||
                    isQueueOpen ||
                    isFullPlayerOpen ||
                    activeSubScreen != null ||
                    selectedPlaylist != null ||
                    currentDestination != MainNavDestination.HOME
            ) {
                when {
                    isSleepTimerOpen -> viewModel.closeSleepTimerSheet()
                    isDynamicIslandExpanded -> viewModel.setDynamicIslandExpanded(false)
                    isQueueOpen -> viewModel.closeQueueSheet()
                    isFullPlayerOpen -> viewModel.closeFullPlayer()
                    activeSubScreen != null -> viewModel.closeSubScreen()
                    selectedPlaylist != null -> viewModel.selectPlaylist(null)
                    currentDestination != MainNavDestination.HOME -> viewModel.navigateTo(MainNavDestination.HOME)
                }
            }

            SoniqTheme(themeConfig = themeConfig) {
                // Neo-Brutalist Theme Surface Background
                AnimatedLiquidAuroraBackground(
                    enabled = playerSettings.isGradientBgEnabled,
                    isDark = playerSettings.isDarkMode,
                    accentColor = playerSettings.accentTheme.primary,
                    animationIntensity = if (playerSettings.isAnimationsEnabled) playerSettings.animationIntensity else 0f
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Main Scaffold
                        Scaffold(
                            containerColor = Color.Transparent,
                            bottomBar = {
                                Column {
                                    MiniPlayer(
                                        playbackState = playbackState,
                                        onExpandPlayer = { viewModel.openFullPlayer() },
                                        onOpenLyrics = { viewModel.openFullPlayerWithLyrics() },
                                        onTogglePlayPause = { viewModel.togglePlayPause() },
                                        onNextTrack = { viewModel.playNextTrack() },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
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

                        // Dynamic Island-Style Floating Interactive Player (iOS 26 Interface)
                        if (playerSettings.uiInterfaceStyle == UiInterfaceStyle.IOS_26 &&
                            playerSettings.isDynamicIslandEnabled &&
                            playbackState.currentTrack != null
                        ) {
                            DynamicIslandView(
                                playbackState = playbackState,
                                activeDeviceName = playbackState.audioOutputDevice,
                                isExpanded = isDynamicIslandExpanded,
                                onToggleExpand = { viewModel.toggleDynamicIslandExpanded() },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onNextTrack = { viewModel.playNextTrack() },
                                onPreviousTrack = { viewModel.playPreviousTrack() },
                                onSeekTo = { viewModel.seekTo(it) },
                                onOpenFullPlayer = { viewModel.openFullPlayer() },
                                onOpenDevicePicker = {
                                    viewModel.setDynamicIslandExpanded(false)
                                    viewModel.navigateTo(MainNavDestination.EQUALIZER)
                                },
                                isDark = playerSettings.isDarkMode,
                                accentColor = playerSettings.accentTheme.primary
                            )
                        }

                        // Full Player Liquid Glass Overlay
                        AnimatedVisibility(
                            visible = isFullPlayerOpen,
                            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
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
                            enter = slideInVertically(initialOffsetY = { it }),
                            exit = slideOutVertically(targetOffsetY = { it })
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
                                isDark = playerSettings.isDarkMode,
                                accentColor = playerSettings.accentTheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
