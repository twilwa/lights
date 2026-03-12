// ABOUTME: Declares the Hilt-enabled application class for the HouseLights Android app.
// ABOUTME: Provides the process entrypoint so repositories and providers can be injected app-wide.
package com.yikes.houselights

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class HouseLightsApplication : Application()
