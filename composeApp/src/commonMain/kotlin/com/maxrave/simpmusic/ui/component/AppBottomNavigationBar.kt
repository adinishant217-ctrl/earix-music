package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import com.maxrave.simpmusic.ui.icon.Groups
import com.maxrave.simpmusic.ui.icon.Home
import com.maxrave.simpmusic.ui.icon.LibraryMusic
import com.maxrave.simpmusic.ui.icon.Notifications
import com.maxrave.simpmusic.ui.icon.Search
import com.maxrave.simpmusic.ui.icon.Settings
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.extension.greyScale
import com.maxrave.simpmusic.ui.navigation.destination.home.HomeDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.NotificationDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.SettingsDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDestination
import com.maxrave.simpmusic.ui.navigation.destination.listentogether.ListenTogetherDestination
import com.maxrave.simpmusic.ui.navigation.destination.search.SearchDestination
import com.maxrave.simpmusic.ui.theme.typo
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.earix_background
import simpmusic.composeapp.generated.resources.home
import simpmusic.composeapp.generated.resources.library
import simpmusic.composeapp.generated.resources.search
import kotlin.reflect.KClass

private val EarixPurple = Color(0xFFA855F7)
private val EarixMuted = Color(0xFFB0A5C0)
private val PillShape = RoundedCornerShape(24.dp)
private val CircleBtnSize = 44.dp
private val CircleBg = Color(0x1FA855F7)
private val CircleBorder = Color(0x33A855F7)

@Composable
fun AppBottomNavigationBar(
    startDestination: Any = HomeDestination,
    navController: NavController,
    isTranslucentBackground: Boolean = false,
    showAnalyticsTab: Boolean = false,
    showMixForYouTab: Boolean = false,
    reloadDestinationIfNeeded: (KClass<*>) -> Unit = { _ -> },
) {
    val currentBackStackEntry by navController.currentBackStackEntryAsState()

    var selectedIndex by rememberSaveable {
        mutableIntStateOf(
            when (startDestination) {
                is HomeDestination -> 0
                is SearchDestination -> 1
                is LibraryDestination -> 2
                else -> 0
            },
        )
    }

    LaunchedEffect(currentBackStackEntry) {
        val destination = currentBackStackEntry?.destination?.hierarchy
        selectedIndex = when {
            destination?.any { it.hasRoute(HomeDestination::class) } == true -> 0
            destination?.any { it.hasRoute(SearchDestination::class) } == true -> 1
            destination?.any { it.hasRoute(LibraryDestination::class) } == true -> 2
            destination?.any { it.hasRoute(ListenTogetherDestination::class) } == true -> 3
            destination?.any { it.hasRoute(NotificationDestination::class) } == true -> 4
            destination?.any { it.hasRoute(SettingsDestination::class) } == true -> 5
            else -> selectedIndex
        }
    }

    LaunchedEffect(showAnalyticsTab, showMixForYouTab) {
        if ((!showAnalyticsTab && selectedIndex == 3) ||
            (!showMixForYouTab && selectedIndex == 4)
        ) {
            selectedIndex = 0
        }
    }

    fun navigateTo(destination: Any) {
        navController.navigate(destination) {
            popUpTo(navController.graph.startDestinationId) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun checkAndReload(destination: Any, clazz: KClass<*>) {
        if (currentBackStackEntry?.destination?.hierarchy?.any {
                it.hasRoute(clazz)
            } == true
        ) {
            reloadDestinationIfNeeded(clazz)
        } else {
            navigateTo(destination)
        }
    }

    val dockShape = RoundedCornerShape(32.dp)
    val buttonShape = RoundedCornerShape(20.dp)
    val selectedBubbleOffset by animateDpAsState(
        targetValue = (CircleBtnSize + 2.dp) * selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "dock-selection-bubble",
    )
    val dockBackground = Brush.verticalGradient(
        colors = listOf(
            Color(0x662A1545),
            Color(0x551A0B2E),
        ),
    )
    val dockBorder = Color(0x66A855F7)

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        // ONE unified, floating, pill-shaped Liquid Glass dock holding all six destinations.
        Box(
            modifier = Modifier
                .clip(dockShape)
                .background(dockBackground)
                .border(1.dp, dockBorder, dockShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            // A single lightweight glass-like selection surface glides behind every dock icon.
            // It uses translucent fills and a fine highlight only—no blur or backdrop sampling.
            Box(
                modifier = Modifier
                    .offset(x = selectedBubbleOffset)
                    .size(CircleBtnSize)
                    .clip(buttonShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xBBA855F7), Color(0x778B5CF6)),
                        ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.22f), buttonShape),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
            // Home
            DockIconButton(
                icon = SimpIcons.Home,
                contentDescription = stringResource(Res.string.home),
                isSelected = selectedIndex == 0,
                selectedColor = EarixPurple,
                onClick = {
                    selectedIndex = 0
                    checkAndReload(HomeDestination, HomeDestination::class)
                },
                buttonShape = buttonShape,
            )
            // Library
            DockIconButton(
                icon = SimpIcons.LibraryMusic,
                contentDescription = stringResource(Res.string.library),
                isSelected = selectedIndex == 2,
                selectedColor = EarixPurple,
                onClick = {
                    selectedIndex = 2
                    checkAndReload(LibraryDestination, LibraryDestination::class)
                },
                buttonShape = buttonShape,
            )
            // Search
            DockIconButton(
                icon = SimpIcons.Search,
                contentDescription = stringResource(Res.string.search),
                isSelected = selectedIndex == 1,
                selectedColor = EarixPurple,
                onClick = {
                    selectedIndex = 1
                    navigateTo(SearchDestination)
                },
                buttonShape = buttonShape,
            )
            // Together (Listen Together)
            DockIconButton(
                icon = SimpIcons.Groups,
                contentDescription = null,
                isSelected = selectedIndex == 3,
                selectedColor = EarixPurple,
                onClick = {
                    selectedIndex = 3
                    navigateTo(ListenTogetherDestination)
                },
                buttonShape = buttonShape,
            )
            // Notifications
            DockIconButton(
                icon = SimpIcons.Notifications,
                contentDescription = null,
                isSelected = selectedIndex == 4,
                selectedColor = EarixPurple,
                onClick = {
                    selectedIndex = 4
                    navigateTo(NotificationDestination)
                },
                buttonShape = buttonShape,
            )
            // Settings
            DockIconButton(
                icon = SimpIcons.Settings,
                contentDescription = null,
                isSelected = selectedIndex == 5,
                selectedColor = EarixPurple,
                onClick = {
                    selectedIndex = 5
                    navigateTo(SettingsDestination)
                },
                buttonShape = buttonShape,
            )
            }
        }
    }
}

@Composable
private fun DockIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    isSelected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    buttonShape: RoundedCornerShape,
) {
    Box(
        modifier =
            Modifier
                .size(CircleBtnSize)
                .clip(buttonShape)
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isSelected) Color.White else EarixMuted,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun AppNavigationRail(
    startDestination: Any = HomeDestination,
    navController: NavController,
    showAnalyticsTab: Boolean = false,
    showMixForYouTab: Boolean = false,
    reloadDestinationIfNeeded: (KClass<*>) -> Unit = { _ -> },
) {
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val bottomNavScreens =
        listOfNotNull(
            BottomNavScreen.Home,
            BottomNavScreen.MixForYou.takeIf { showMixForYouTab },
            BottomNavScreen.Analytics.takeIf { showAnalyticsTab },
            BottomNavScreen.Library,
            BottomNavScreen.Search,
        )
    var selectedIndex by rememberSaveable {
        mutableIntStateOf(
            when (startDestination) {
                is HomeDestination -> BottomNavScreen.Home.ordinal
                is SearchDestination -> BottomNavScreen.Search.ordinal
                is LibraryDestination -> BottomNavScreen.Library.ordinal
                is com.maxrave.simpmusic.ui.navigation.destination.home.AnalyticsDestination -> BottomNavScreen.Analytics.ordinal
                is com.maxrave.simpmusic.ui.navigation.destination.library.MixForYouDestination -> BottomNavScreen.MixForYou.ordinal
                else -> BottomNavScreen.Home.ordinal
            },
        )
    }
    LaunchedEffect(showAnalyticsTab, showMixForYouTab) {
        if ((!showAnalyticsTab && selectedIndex == BottomNavScreen.Analytics.ordinal) ||
            (!showMixForYouTab && selectedIndex == BottomNavScreen.MixForYou.ordinal)
        ) {
            selectedIndex = BottomNavScreen.Home.ordinal
        }
    }
    androidx.compose.material3.NavigationRail {
        Spacer(Modifier.height(16.dp))
        Box(Modifier.padding(horizontal = 16.dp)) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(Res.drawable.earix_background),
                    contentDescription = null,
                    modifier =
                        Modifier
                            .height(32.dp)
                            .clip(CircleShape),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        bottomNavScreens.forEach { screen ->
            androidx.compose.material3.NavigationRailItem(
                icon = screen.icon,
                label = {
                    androidx.compose.material3.Text(
                        stringResource(screen.title),
                        style =
                            if (selectedIndex == screen.ordinal) {
                                typo().bodySmall
                            } else {
                                typo().bodySmall.greyScale()
                            },
                    )
                },
                selected = selectedIndex == screen.ordinal,
                onClick = {
                    if (selectedIndex == screen.ordinal) {
                        if (currentBackStackEntry?.destination?.hierarchy?.any {
                                it.hasRoute(screen.destination::class)
                            } == true
                        ) {
                            reloadDestinationIfNeeded(
                                screen.destination::class,
                            )
                        } else {
                            navController.navigate(screen.destination)
                        }
                    } else {
                        selectedIndex = screen.ordinal
                        navController.navigate(screen.destination) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
            )
        }
        Spacer(Modifier.height(32.dp))
    }
}
