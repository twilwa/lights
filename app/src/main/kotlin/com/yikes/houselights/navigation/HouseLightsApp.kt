// ABOUTME: Provides a stable entrypoint to the active top-level HouseLights app shell.
// ABOUTME: Delegates to the UI-layer navigation host so callers do not depend on its package location.
package com.yikes.houselights.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.yikes.houselights.ui.HouseLightsApp as UiHouseLightsApp

@Composable
fun HouseLightsApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    UiHouseLightsApp(navController = navController)
}
