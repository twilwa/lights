// ABOUTME: Defines the navigation graph and top-level app shell for the HouseLights Compose application.
// ABOUTME: Connects bootstrap, onboarding, home, room, light detail, and settings routes inside the single-activity runtime.
package com.yikes.houselights.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.yikes.houselights.feature.bootstrap.BootstrapDestination
import com.yikes.houselights.feature.bootstrap.BootstrapRoute
import com.yikes.houselights.feature.home.HomeRoute
import com.yikes.houselights.feature.lightdetail.LightDetailRoute
import com.yikes.houselights.feature.onboarding.OnboardingRoute
import com.yikes.houselights.feature.room.RoomRoute
import com.yikes.houselights.feature.settings.SettingsRoute

object AppRoute {
    const val bootstrap = "bootstrap"
    const val onboarding = "onboarding"
    const val home = "home"
    const val room = "room/{roomId}"
    const val lightDetail = "light/{lightId}"
    const val settings = "settings"

    fun room(roomId: String): String = "room/$roomId"

    fun light(lightId: String): String = "light/$lightId"
}

@Composable
fun HouseLightsApp(
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val currentRoute = destination?.route

    Scaffold(
        topBar = {
            HouseLightsTopBar(
                currentRoute = currentRoute,
                navController = navController,
            )
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoute.bootstrap,
            modifier = Modifier,
        ) {
            composable(AppRoute.bootstrap) {
                BootstrapRoute(
                    onNavigate = { destination ->
                        when (destination) {
                            BootstrapDestination.Home -> navController.replaceRoot(AppRoute.home)
                            BootstrapDestination.Onboarding -> navController.replaceRoot(AppRoute.onboarding)
                        }
                    },
                )
            }

            composable(AppRoute.onboarding) {
                OnboardingRoute(
                    onOpenHome = {
                        navController.replaceRoot(AppRoute.home)
                    },
                )
            }

            composable(AppRoute.home) {
                HomeRoute(
                    contentPadding = innerPadding,
                    onOpenRoom = { roomId -> navController.navigate(AppRoute.room(roomId)) },
                    onOpenLight = { lightId -> navController.navigate(AppRoute.light(lightId)) },
                    onOpenSettings = { navController.navigate(AppRoute.settings) },
                )
            }

            composable(
                route = AppRoute.room,
                arguments = listOf(navArgument("roomId") { type = NavType.StringType }),
            ) {
                RoomRoute(
                    contentPadding = innerPadding,
                    onOpenLight = { lightId -> navController.navigate(AppRoute.light(lightId)) },
                )
            }

            composable(
                route = AppRoute.lightDetail,
                arguments = listOf(navArgument("lightId") { type = NavType.StringType }),
            ) {
                LightDetailRoute(contentPadding = innerPadding)
            }

            composable(AppRoute.settings) {
                SettingsRoute(contentPadding = innerPadding)
            }
        }
    }
}

@Composable
private fun HouseLightsTopBar(
    currentRoute: String?,
    navController: NavHostController,
) {
    val title = when (currentRoute) {
        AppRoute.home -> "HouseLights"
        AppRoute.settings -> "Settings"
        AppRoute.room -> "Room"
        AppRoute.lightDetail -> "Light"
        AppRoute.bootstrap -> "Starting up"
        else -> "Get Started"
    }
    val canNavigateBack = navController.previousBackStackEntry != null &&
        currentRoute != AppRoute.home &&
        currentRoute != AppRoute.onboarding &&
        currentRoute != AppRoute.bootstrap

    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        navigationIcon = {
            if (canNavigateBack) {
                IconButton(onClick = { navController.navigateUp() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                }
            }
        },
        actions = {
            val isHomeDestination = currentRoute == AppRoute.home
            if (isHomeDestination) {
                IconButton(onClick = { navController.navigate(AppRoute.settings) }) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                    )
                }
            }
        },
    )
}

private fun NavHostController.replaceRoot(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            inclusive = true
        }
        launchSingleTop = true
    }
}
