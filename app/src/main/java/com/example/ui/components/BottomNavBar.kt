package com.example.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NavTabId
import com.example.data.model.NavigationBarStyle
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.MainNavDestination

data class NeoNavItem(
    val tabId: NavTabId,
    val destination: MainNavDestination,
    val title: String,
    val activePillLabel: String,
    val icon: ImageVector,
    val testTag: String
)

/**
 * Floating Neo-Brutalist Bottom Navigation Bar matching References #1, #4, #5, #6:
 * - Rounded white container with crisp black border and offset shadow
 * - Respects user-customized tab order and hidden tabs
 * - Active tab highlights inside bright Pink (#F00078) pill with white icon & white bold uppercase text
 * - Inactive tabs render crisp dark minimalist icons (and subtle caption on tablet/desktop or clean icon)
 */
@Composable
fun SoniqBottomNavBar(
    currentDestination: MainNavDestination,
    onNavigate: (MainNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.neoBrutal.pink,
    navBarStyle: NavigationBarStyle = NavigationBarStyle.FLOATING_PILL,
    tabOrder: List<String> = listOf("MUSIC", "SEARCH", "PLAYLISTS", "SETTINGS"),
    hiddenTabs: Set<String> = emptySet()
) {
    val neo = MaterialTheme.neoBrutal

    val itemById = remember {
        mapOf(
            NavTabId.MUSIC.name to NeoNavItem(
                tabId = NavTabId.MUSIC,
                destination = MainNavDestination.HOME,
                title = "Music",
                activePillLabel = "HOME",
                icon = Icons.Default.MusicNote,
                testTag = "nav_home"
            ),
            NavTabId.SEARCH.name to NeoNavItem(
                tabId = NavTabId.SEARCH,
                destination = MainNavDestination.SEARCH,
                title = "Search",
                activePillLabel = "SEARCH",
                icon = Icons.Default.Search,
                testTag = "nav_search"
            ),
            NavTabId.PLAYLISTS.name to NeoNavItem(
                tabId = NavTabId.PLAYLISTS,
                destination = MainNavDestination.LIBRARY,
                title = "Playlists",
                activePillLabel = "PLAYLISTS",
                icon = Icons.AutoMirrored.Filled.QueueMusic,
                testTag = "nav_library"
            ),
            NavTabId.SETTINGS.name to NeoNavItem(
                tabId = NavTabId.SETTINGS,
                destination = MainNavDestination.SETTINGS,
                title = "Settings",
                activePillLabel = "SETTINGS",
                icon = Icons.Default.Settings,
                testTag = "nav_settings"
            )
        )
    }

    val visibleItems = remember(tabOrder, hiddenTabs) {
        val ordered = tabOrder.mapNotNull { itemById[it] }
        val remaining = NavTabId.entries.mapNotNull { id ->
            if (ordered.none { it.tabId == id }) itemById[id.name] else null
        }
        (ordered + remaining).filter { it.tabId.name !in hiddenTabs || it.tabId == NavTabId.SETTINGS }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        NeoBrutalCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            backgroundColor = neo.card,
            borderColor = neo.border,
            shadowColor = neo.shadow,
            cornerRadius = 5.dp,
            borderWidth = 2.dp,
            shadowOffsetX = 2.5.dp,
            shadowOffsetY = 3.5.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                visibleItems.forEach { item ->
                    val isSelected = currentDestination == item.destination
                    val interactionSource = remember { MutableInteractionSource() }

                    if (isSelected) {
                        NeoBrutalCard(
                            modifier = Modifier
                                .height(42.dp)
                                .testTag(item.testTag),
                            backgroundColor = neo.buttonBg,
                            borderColor = neo.border,
                            shadowColor = neo.shadow,
                            cornerRadius = 4.dp,
                            borderWidth = 2.dp,
                            shadowOffsetX = 1.5.dp,
                            shadowOffsetY = 2.dp,
                            onClick = { onNavigate(item.destination) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = neo.onButtonBg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = item.activePillLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.5.sp,
                                        letterSpacing = 0.6.sp
                                    ),
                                    color = neo.onButtonBg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(bounded = false, color = neo.border.copy(alpha = 0.15f)),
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
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = neo.iconPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = item.title.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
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
