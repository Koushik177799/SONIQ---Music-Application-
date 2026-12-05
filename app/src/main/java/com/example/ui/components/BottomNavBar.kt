package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NavigationBarStyle
import com.example.ui.theme.isMaterial3
import com.example.ui.theme.liquidGlass
import com.example.ui.viewmodel.MainNavDestination

import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings

data class LiquidNavItem(
    val destination: MainNavDestination,
    val title: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val testTag: String
)

@Composable
fun SoniqBottomNavBar(
    currentDestination: MainNavDestination,
    onNavigate: (MainNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    navBarStyle: NavigationBarStyle = NavigationBarStyle.FLOATING_PILL
) {
    val theme = MaterialTheme.liquidGlass
    val isDark = theme.isDark
    val isM3 = MaterialTheme.isMaterial3
    val colorScheme = MaterialTheme.colorScheme

    val navItems = listOf(
        LiquidNavItem(MainNavDestination.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
        LiquidNavItem(MainNavDestination.LIBRARY, "Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
        LiquidNavItem(MainNavDestination.SEARCH, "Search", Icons.Filled.Search, Icons.Outlined.Search, "nav_search"),
        LiquidNavItem(MainNavDestination.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
    )

    // Authentic Material 3 NavigationBar with tonal surface & pill active indicator
    if (isM3) {
        NavigationBar(
            modifier = modifier.fillMaxWidth(),
            containerColor = colorScheme.surfaceContainer,
            contentColor = colorScheme.onSurface,
            tonalElevation = 3.dp,
            windowInsets = WindowInsets.navigationBars
        ) {
            navItems.forEach { item ->
                val isSelected = currentDestination == item.destination
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onNavigate(item.destination) },
                    modifier = Modifier.testTag(item.testTag),
                    icon = {
                        Icon(
                            imageVector = if (isSelected) item.activeIcon else item.inactiveIcon,
                            contentDescription = item.title,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    label = {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colorScheme.onSecondaryContainer,
                        selectedTextColor = colorScheme.onSurface,
                        indicatorColor = colorScheme.secondaryContainer,
                        unselectedIconColor = colorScheme.onSurfaceVariant,
                        unselectedTextColor = colorScheme.onSurfaceVariant
                    )
                )
            }
        }
        return
    }

    // Apple iOS 26 Liquid Glass Floating Capsule Tab Bar
    val barShape = if (navBarStyle == NavigationBarStyle.FLOATING_PILL) CircleShape else RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val outerPadding = if (navBarStyle == NavigationBarStyle.FLOATING_PILL) Modifier.padding(horizontal = 20.dp, vertical = 8.dp) else Modifier.padding(top = 4.dp)

    val bgBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.22f),
                Color(0xFF0A0F22).copy(alpha = 0.80f),
                Color(0xFF04060E).copy(alpha = 0.92f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                Color(0xFFF1F5F9).copy(alpha = 0.92f),
                Color(0xFFE2E8F0).copy(alpha = 0.94f)
            )
        )
    }

    val borderBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.68f),
                Color.White.copy(alpha = 0.22f),
                accentColor.copy(alpha = 0.18f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.98f),
                Color(0x28000000),
                Color(0x12000000)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .then(outerPadding),
        contentAlignment = Alignment.Center
    ) {
        // Floating iOS 26 Frosted Liquid Glass Capsule
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .shadow(
                    elevation = 22.dp,
                    shape = barShape,
                    spotColor = if (isDark) accentColor.copy(alpha = 0.35f) else accentColor.copy(alpha = 0.16f),
                    ambientColor = if (isDark) Color.Black.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.12f)
                )
                .clip(barShape)
                .background(bgBrush)
                .border(width = 1.dp, brush = borderBrush, shape = barShape)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { item ->
                    val isSelected = currentDestination == item.destination
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.06f else 1.0f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "icon_scale"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) {
                            if (isDark) Color(0xFFFFFFFF) else accentColor
                        } else {
                            if (isDark) Color(0xFFBDBDBD) else Color(0xFF666666)
                        },
                        label = "icon_tint"
                    )

                    val interactionSource = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(CircleShape)
                            .then(
                                if (isSelected) {
                                    Modifier
                                        .background(
                                            if (isDark) {
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = 0.28f),
                                                        accentColor.copy(alpha = 0.36f)
                                                    )
                                                )
                                            } else {
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = 0.95f),
                                                        accentColor.copy(alpha = 0.18f)
                                                    )
                                                )
                                            }
                                        )
                                        .border(
                                            1.dp,
                                            Brush.verticalGradient(
                                                listOf(
                                                    if (isDark) Color.White.copy(alpha = 0.72f) else Color.White,
                                                    accentColor.copy(alpha = 0.28f)
                                                )
                                            ),
                                            CircleShape
                                        )
                                } else Modifier
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true, color = if (isDark) Color.White.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.1f)),
                                onClick = { onNavigate(item.destination) }
                            )
                            .testTag(item.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.scale(scale)
                        ) {
                            Icon(
                                imageVector = if (isSelected) item.activeIcon else item.inactiveIcon,
                                contentDescription = item.title,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = iconTint
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
