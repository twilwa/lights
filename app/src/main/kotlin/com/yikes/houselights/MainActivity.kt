// ABOUTME: Hosts the single-activity Compose entrypoint for the HouseLights app shell.
// ABOUTME: Attaches the navigation graph and shared theme to the Android activity lifecycle.
package com.yikes.houselights

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dagger.hilt.android.AndroidEntryPoint
import com.yikes.houselights.core.designsystem.HouseLightsTheme
import com.yikes.houselights.navigation.HouseLightsApp

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HouseLightsTheme {
                HouseLightsApp()
            }
        }
    }
}
