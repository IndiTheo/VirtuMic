package com.indidevs.virtumic.ui

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.indidevs.virtumic.R
import com.indidevs.virtumic.ui.component.TroubleshootingMenuAction
import com.indidevs.virtumic.ui.feature.settings.SettingsScreen
import com.indidevs.virtumic.ui.feature.start.StartScreen

enum class Section(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val contentDescription: String
) {
    START("start", "Start", Icons.Default.Home, "Start"),
    SETTINGS("settings", "Settings", Icons.Default.Settings, "Settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val startSection = Section.START
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: startSection.route

    val title = when (currentRoute) {
        Section.START.route -> "VirtuMic"
        Section.SETTINGS.route -> "Settings"
        else -> "VirtuMic"
    }

    Row(modifier = modifier.fillMaxSize()) {
        if (isLandscape) {
            SideNavBar(navController, startSection)
        }
        Scaffold(
            modifier = Modifier.weight(1f),
            contentWindowInsets = WindowInsets.statusBars,
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        colorResource(
                                            id = R.color.ic_launcher_background
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(
                                        id = R.drawable.ic_launcher_foreground
                                    ),
                                    contentDescription = "App Logo",
                                    modifier = Modifier
                                        .size(32.dp)
                                        .graphicsLayer(scaleX = 1.5f, scaleY = 1.5f)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(title)
                        }
                    },
                    actions = {
                        TroubleshootingMenuAction()
                    }
                )
            },
            bottomBar = {
                if (!isLandscape) {
                    BottomNavBar(navController, startSection)
                }
            }
        ) { contentPadding ->
            AppNavHost(
                navController = navController,
                startSection = startSection,
                modifier = Modifier.padding(contentPadding)
            )
        }
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    startSection: Section,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = startSection.route,
        modifier = modifier
    ) {
        composable(Section.START.route) {
            StartScreen()
        }
        composable(Section.SETTINGS.route) {
            SettingsScreen()
        }
    }
}

@Composable
private fun SideNavBar(navController: NavHostController, startSection: Section) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: startSection.route

    NavigationRail(
        windowInsets = WindowInsets.statusBars
    ) {
        Section.entries.forEach { section ->
            NavigationRailItem(
                selected = currentRoute == section.route,
                onClick = {
                    if (currentRoute != section.route) {
                        navController.navigate(route = section.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = {
                    Icon(
                        section.icon,
                        contentDescription = section.contentDescription
                    )
                },
                label = { Text(section.label) }
            )
        }
    }
}

@Composable
private fun BottomNavBar(navController: NavHostController, startSection: Section) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: startSection.route

    NavigationBar(
        windowInsets = WindowInsets(0, 0, 0, 0)
    ) {
        Section.entries.forEach { section ->
            NavigationBarItem(
                selected = currentRoute == section.route,
                onClick = {
                    if (currentRoute != section.route) {
                        navController.navigate(route = section.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = {
                    Icon(
                        section.icon,
                        contentDescription = section.contentDescription
                    )
                },
                label = { Text(section.label) }
            )
        }
    }
}
