// ABOUTME: Converts brightness values between the app's percentage scale and provider-specific device levels.
// ABOUTME: Keeps raw provider level semantics out of UI code and centralizes clamping and rounding behavior.
package com.yikes.houselights.core.data.util

object BrightnessMapper {
    fun percentToProviderLevel(percent: Int): Int {
        val clamped = percent.coerceIn(0, 100)
        if (clamped == 0) {
            return 0
        }

        return ((clamped / 100.0) * 254.0).toInt().coerceIn(1, 254)
    }

    fun providerLevelToPercent(level: Int): Int {
        val clamped = level.coerceIn(0, 254)
        if (clamped == 0) {
            return 0
        }

        return ((clamped / 254.0) * 100.0).toInt().coerceIn(1, 100)
    }
}
