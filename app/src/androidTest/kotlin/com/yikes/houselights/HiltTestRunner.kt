// ABOUTME: Provides the Android instrumentation runner used by Hilt-backed app tests.
// ABOUTME: Swaps the application class to HiltTestApplication for isolated instrumentation execution.
package com.yikes.houselights

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner

class HiltTestRunner : AndroidJUnitRunner() {
    override fun newApplication(
        cl: ClassLoader,
        className: String,
        context: Context,
    ): Application = super.newApplication(
        cl,
        "dagger.hilt.android.testing.HiltTestApplication",
        context,
    )
}
