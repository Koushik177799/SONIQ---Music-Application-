package com.example.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import com.example.data.model.AnimationPerformanceMode
import com.example.data.model.NavAnimationStyle
import com.example.data.model.NavIconPack
import com.example.data.model.NavTabId
import com.example.data.model.NavigationBarStyle
import com.example.data.model.NavigationCustomizationSettings
import com.example.data.model.NavigationLayoutMode
import com.example.ui.theme.LocalAnimationPerformanceMode
import com.example.ui.theme.SoniqThemeEngine
import com.example.ui.theme.fontStudio
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.MainNavDestination

data class NeoNavItem(
    val tabId: NavTabId,
    val destination: MainNavDestination,
    val title: String,
    val activePillLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private fun resolveNavIcons(tabId: NavTabId, pack: NavIconPack): Pair<ImageVector, ImageVector> = when (pack) {
    NavIconPack.DEFAULT_FILLED -> when (tabId) {
        NavTabId.MUSIC -> Icons.Default.MusicNote to Icons.Default.MusicNote
        NavTabId.SEARCH -> Icons.Default.Search to Icons.Default.Search
        NavTabId.PLAYLISTS -> Icons.AutoMirrored.Filled.QueueMusic to Icons.AutoMirrored.Filled.QueueMusic
        NavTabId.SETTINGS -> Icons.Default.Settings to Icons.Default.Settings
    }
    NavIconPack.OUTLINED_CLEAN -> when (tabId) {
        NavTabId.MUSIC -> Icons.Default.Home to Icons.Outlined.Home
        NavTabId.SEARCH -> Icons.Default.Search to Icons.Outlined.Search
        NavTabId.PLAYLISTS -> Icons.AutoMirrored.Filled.QueueMusic to Icons.AutoMirrored.Outlined.QueueMusic
        NavTabId.SETTINGS -> Icons.Default.Settings to Icons.Outlined.Settings
    }
    NavIconPack.ROUNDED_STUDIO -> when (tabId) {
        NavTabId.MUSIC -> Icons.Default.Headphones to Icons.Outlined.MusicNote
        NavTabId.SEARCH -> Icons.Default.Explore to Icons.Outlined.Search
        NavTabId.PLAYLISTS -> Icons.Default.LibraryMusic to Icons.Default.Album
        NavTabId.SETTINGS -> Icons.Default.Tune to Icons.Outlined.Settings
    }
    NavIconPack.MINIMAL_DOT -> when (tabId) {
        NavTabId.MUSIC -> Icons.Default.MusicNote to Icons.Outlined.MusicNote
        NavTabId.SEARCH -> Icons.Default.Search to Icons.Outlined.Search
        NavTabId.PLAYLISTS -> Icons.Default.LibraryMusic to Icons.AutoMirrored.Outlined.QueueMusic
        NavTabId.SETTINGS -> Icons.Default.Settings to Icons.Outlined.Settings
    }
}

@Composable
fun rememberVisibleNavItems(
    tabOrder: List<String>,
    hiddenTabs: Set<String>,
    navCustomization: NavigationCustomizationSettings
): List<NeoNavItem> {
    return remember(tabOrder, hiddenTabs, navCustomization.iconPack, navCustomization.customLabels) {
        val buildItem: (NavTabId) -> NeoNavItem = { id ->
            val (selIcon, unselIcon) = resolveNavIcons(id, navCustomization.iconPack)
            val customLabel = navCustomization.customLabels[id.name]?.trim().orEmpty()
            val defaultTitle = when (id) {
                NavTabId.MUSIC -> "Music"
                NavTabId.SEARCH -> "Search"
                NavTabId.PLAYLISTS -> "Playlists"
                NavTabId.SETTINGS -> "Settings"
            }
            val defaultActive = when (id) {
                NavTabId.MUSIC -> "HOME"
                NavTabId.SEARCH -> "SEARCH"
                NavTabId.PLAYLISTS -> "PLAYLISTS"
                NavTabId.SETTINGS -> "SETTINGS"
            }
            val title = customLabel.ifBlank { defaultTitle }
            val activeLabel = if (customLabel.isNotBlank()) customLabel.uppercase() else defaultActive
            val dest = when (id) {
                NavTabId.MUSIC -> MainNavDestination.HOME
                NavTabId.SEARCH -> MainNavDestination.SEARCH
                NavTabId.PLAYLISTS -> MainNavDestination.LIBRARY
                NavTabId.SETTINGS -> MainNavDestination.SETTINGS
            }
            val tag = when (id) {
                NavTabId.MUSIC -> "nav_home"
                NavTabId.SEARCH -> "nav_search"
                NavTabId.PLAYLISTS -> "nav_library"
                NavTabId.SETTINGS -> "nav_settings"
            }
            NeoNavItem(id, dest, title, activeLabel, selIcon, unselIcon, tag)
        }
        val byId = NavTabId.entries.associate { it.name to buildItem(it) }
        val ordered = tabOrder.mapNotNull { byId[it] }
        val remaining = NavTabId.entries.mapNotNull { id ->
            if (ordered.none { it.tabId == id }) byId[id.name] else null
        }
        (ordered + remaining).filter { it.tabId.name !in hiddenTabs || it.tabId == NavTabId.SETTINGS }
    }
}

/**
 * Customizable Navigation Bar supporting Floating, Docked, Minimal Icons, and Top Tab modes,
 * custom tab order, custom labels, custom icon packs, and custom bar/tab/icon colors.
 */
@Composable
fun SoniqBottomNavBar(
    currentDestination: MainNavDestination,
    onNavigate: (MainNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.neoBrutal.selectedTabBg,
    navBarStyle: NavigationBarStyle = NavigationBarStyle.FLOATING_PILL,
    tabOrder: List<String> = listOf("MUSIC", "SEARCH", "PLAYLISTS", "SETTINGS"),
    hiddenTabs: Set<String> = emptySet(),
    navCustomization: NavigationCustomizationSettings = NavigationCustomizationSettings(),
    isTopMode: Boolean = false
) {
    val neo = MaterialTheme.neoBrutal
    val fontStudio = MaterialTheme.fontStudio
    val visibleItems = rememberVisibleNavItems(tabOrder, hiddenTabs, navCustomization)

    val defaultNavBg = if (neo.navBarBg != Color.Unspecified) neo.navBarBg else neo.card
    val barBg = remember(navCustomization.navBarBgHex, defaultNavBg) {
        SoniqThemeEngine.parseHexColorOrNull(navCustomization.navBarBgHex) ?: defaultNavBg
    }
    val selectedTabBg = remember(navCustomization.selectedTabBgHex, neo.selectedTabBg) {
        SoniqThemeEngine.parseHexColorOrNull(navCustomization.selectedTabBgHex) ?: neo.selectedTabBg
    }
    val selectedIconTint = remember(navCustomization.selectedIconColorHex, selectedTabBg) {
        SoniqThemeEngine.parseHexColorOrNull(navCustomization.selectedIconColorHex)
            ?: SoniqThemeEngine.accessibleForegroundOn(selectedTabBg)
    }
    val unselectedIconTint = remember(navCustomization.unselectedIconColorHex, neo.iconPrimary) {
        SoniqThemeEngine.parseHexColorOrNull(navCustomization.unselectedIconColorHex) ?: neo.iconPrimary
    }

    val isDocked = navCustomization.layoutMode == NavigationLayoutMode.BOTTOM_DOCKED ||
        navBarStyle == NavigationBarStyle.DOCKED_CAPSULE
    val isMinimal = navCustomization.layoutMode == NavigationLayoutMode.BOTTOM_MINIMAL
    val isCompact = navCustomization.compactMode
    val iconScale = neo.iconSizeScale * (if (isCompact) 0.90f else 1.0f)
    val animPerf = LocalAnimationPerformanceMode.current
    val resolvedHeight = if (isCompact) {
        (navCustomization.navBarHeightDp - 10).coerceIn(48, 72).dp
    } else if (isMinimal) {
        navCustomization.navBarHeightDp.coerceIn(48, 76).coerceAtMost(58).dp
    } else {
        navCustomization.navBarHeightDp.coerceIn(48, 84).dp
    }

    val outerModifier = if (isTopMode) {
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = if (isCompact) 8.dp else 12.dp, vertical = if (isCompact) 3.dp else 6.dp)
    } else if (isDocked) {
        modifier
            .fillMaxWidth()
            .background(barBg)
            .windowInsetsPadding(WindowInsets.navigationBars)
    } else {
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = if (isCompact) 8.dp else 12.dp, vertical = if (isCompact) 3.dp else 6.dp)
    }

    Box(
        modifier = outerModifier,
        contentAlignment = Alignment.Center
    ) {
        NeoBrutalCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(resolvedHeight),
            backgroundColor = barBg,
            borderColor = neo.border,
            shadowColor = neo.shadow,
            cornerRadius = if (isDocked) 0.dp else neo.cornerRadius,
            borderWidth = if (isDocked) 1.5.dp else neo.borderWidth,
            shadowOffsetX = if (isDocked) 0.dp else neo.shadowOffsetX,
            shadowOffsetY = if (isDocked) 0.dp else neo.shadowOffsetY
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(resolvedHeight)
                    .padding(horizontal = if (isCompact) 4.dp else 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                visibleItems.forEach { item ->
                    val isSelected = currentDestination == item.destination
                    val interactionSource = remember { MutableInteractionSource() }
                    val allowNavAnim = animPerf == AnimationPerformanceMode.FULL &&
                        navCustomization.navAnimationStyle != NavAnimationStyle.INSTANT
                    val targetScale = when {
                        !allowNavAnim -> 1.0f
                        isSelected && navCustomization.navAnimationStyle == NavAnimationStyle.SPRING_SCALE -> 1.04f
                        !isSelected && navCustomization.navAnimationStyle == NavAnimationStyle.SPRING_SCALE -> 0.96f
                        else -> 1.0f
                    }
                    val animScale = if (allowNavAnim && navCustomization.navAnimationStyle == NavAnimationStyle.SPRING_SCALE) {
                        animateFloatAsState(
                            targetValue = targetScale,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "nav_scale"
                        ).value
                    } else 1.0f
                    val animAlpha = if (allowNavAnim && navCustomization.navAnimationStyle == NavAnimationStyle.SOFT_FADE) {
                        animateFloatAsState(
                            targetValue = if (isSelected) 1f else 0.72f,
                            animationSpec = tween(180),
                            label = "nav_alpha"
                        ).value
                    } else 1.0f
                    val animTranslateY = if (allowNavAnim && navCustomization.navAnimationStyle == NavAnimationStyle.SMOOTH_SLIDE) {
                        animateFloatAsState(
                            targetValue = if (isSelected) -2f else 0f,
                            animationSpec = tween(180),
                            label = "nav_slide"
                        ).value
                    } else 0f

                    if (isSelected && !isMinimal) {
                        NeoBrutalCard(
                            modifier = Modifier
                                .height((resolvedHeight.value * 0.70f).coerceIn(36f, 52f).dp)
                                .graphicsLayer {
                                    scaleX = animScale
                                    scaleY = animScale
                                    alpha = animAlpha
                                    translationY = animTranslateY
                                }
                                .testTag(item.testTag),
                            backgroundColor = selectedTabBg,
                            borderColor = neo.border,
                            shadowColor = neo.shadow,
                            cornerRadius = (neo.cornerRadius.value * 0.85f).coerceAtLeast(4f).dp,
                            borderWidth = neo.borderWidth,
                            shadowOffsetX = (neo.shadowOffsetX.value * 0.6f).dp,
                            shadowOffsetY = (neo.shadowOffsetY.value * 0.6f).dp,
                            onClick = { onNavigate(item.destination) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = if (isCompact) 9.dp else 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = item.selectedIcon,
                                    contentDescription = item.title,
                                    tint = selectedIconTint,
                                    modifier = Modifier.size((18f * iconScale).dp)
                                )
                                if (navCustomization.showLabels) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = item.activePillLabel,
                                        style = fontStudio.navLabelStyle.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = if (isCompact) 10.5.sp else 11.5.sp,
                                            letterSpacing = 0.6.sp
                                        ),
                                        color = selectedIconTint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .graphicsLayer {
                                    scaleX = animScale
                                    scaleY = animScale
                                    alpha = animAlpha
                                    translationY = animTranslateY
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = LocalIndication.current,
                                    onClick = { onNavigate(item.destination) }
                                )
                                .testTag(item.testTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.title,
                                    tint = if (isSelected) selectedTabBg else unselectedIconTint,
                                    modifier = Modifier.size((20f * iconScale).dp)
                                )
                                if (isMinimal && isSelected) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(selectedTabBg)
                                    )
                                } else if (!isMinimal && navCustomization.showLabels) {
                                    Text(
                                        text = item.title.uppercase(),
                                        style = fontStudio.navLabelStyle.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.3.sp
                                        ),
                                        color = neo.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact Side Navigation Rail for NavigationLayoutMode.SIDE_RAIL.
 */
@Composable
fun SoniqSideNavRail(
    currentDestination: MainNavDestination,
    onNavigate: (MainNavDestination) -> Unit,
    tabOrder: List<String>,
    hiddenTabs: Set<String>,
    navCustomization: NavigationCustomizationSettings,
    modifier: Modifier = Modifier
) {
    val neo = MaterialTheme.neoBrutal
    val fontStudio = MaterialTheme.fontStudio
    val visibleItems = rememberVisibleNavItems(tabOrder, hiddenTabs, navCustomization)
    val defaultNavBg = if (neo.navBarBg != Color.Unspecified) neo.navBarBg else neo.card
    val barBg = remember(navCustomization.navBarBgHex, defaultNavBg) {
        SoniqThemeEngine.parseHexColorOrNull(navCustomization.navBarBgHex) ?: defaultNavBg
    }
    val selectedTabBg = remember(navCustomization.selectedTabBgHex, neo.selectedTabBg) {
        SoniqThemeEngine.parseHexColorOrNull(navCustomization.selectedTabBgHex) ?: neo.selectedTabBg
    }
    val selectedIconTint = remember(navCustomization.selectedIconColorHex, selectedTabBg) {
        SoniqThemeEngine.parseHexColorOrNull(navCustomization.selectedIconColorHex)
            ?: SoniqThemeEngine.accessibleForegroundOn(selectedTabBg)
    }
    val unselectedIconTint = remember(navCustomization.unselectedIconColorHex, neo.iconPrimary) {
        SoniqThemeEngine.parseHexColorOrNull(navCustomization.unselectedIconColorHex) ?: neo.iconPrimary
    }

    Column(
        modifier = modifier
            .width(68.dp)
            .fillMaxHeight()
            .background(barBg)
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(vertical = 14.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        visibleItems.forEach { item ->
            val isSelected = currentDestination == item.destination
            NeoBrutalCard(
                modifier = Modifier
                    .size(52.dp)
                    .testTag(item.testTag),
                backgroundColor = if (isSelected) selectedTabBg else neo.background,
                cornerRadius = neo.cornerRadius,
                shadowOffsetX = if (isSelected) 2.dp else 0.dp,
                shadowOffsetY = if (isSelected) 2.dp else 0.dp,
                onClick = { onNavigate(item.destination) }
            ) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.title,
                        tint = if (isSelected) selectedIconTint else unselectedIconTint,
                        modifier = Modifier.size((20f * neo.iconSizeScale).dp)
                    )
                    if (navCustomization.showLabels) {
                        Text(
                            text = item.title.take(5).uppercase(),
                            style = fontStudio.navLabelStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.ExtraBold),
                            color = if (isSelected) selectedIconTint else neo.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
