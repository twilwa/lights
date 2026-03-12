// ABOUTME: Defines the provider-specific mapping seam for translating Google Home capabilities into app models.
// ABOUTME: Keeps future Google Home SDK normalization logic centralized inside the provider module.
package com.yikes.houselights.integration.provider.googlehome

import com.yikes.houselights.core.model.ConnectivityStatus
import com.yikes.houselights.core.model.LightCapabilities
import com.yikes.houselights.core.model.LightState

data class GoogleHomeCapabilitySnapshot(
    val supportsOnOff: Boolean = true,
    val supportsBrightness: Boolean = false,
    val supportsColorTemperature: Boolean = false,
    val supportsColor: Boolean = false,
    val minColorTemperatureKelvin: Int? = null,
    val maxColorTemperatureKelvin: Int? = null,
)

data class GoogleHomeStateSnapshot(
    val isOn: Boolean? = null,
    val brightnessPercent: Int? = null,
    val colorTemperatureKelvin: Int? = null,
    val hue: Float? = null,
    val saturation: Float? = null,
    val connectivity: ConnectivityStatus = ConnectivityStatus.UNKNOWN,
    val lastUpdatedEpochMs: Long? = null,
)

object GoogleHomeLightMapper {
    fun toCapabilities(snapshot: GoogleHomeCapabilitySnapshot): LightCapabilities =
        LightCapabilities(
            canOnOff = snapshot.supportsOnOff,
            canDim = snapshot.supportsBrightness,
            canColorTemperature = snapshot.supportsColorTemperature,
            canColor = snapshot.supportsColor,
            minColorTemperatureKelvin = snapshot.minColorTemperatureKelvin,
            maxColorTemperatureKelvin = snapshot.maxColorTemperatureKelvin,
        )

    fun toState(snapshot: GoogleHomeStateSnapshot): LightState =
        LightState(
            isOn = snapshot.isOn,
            brightnessPercent = snapshot.brightnessPercent,
            colorTemperatureKelvin = snapshot.colorTemperatureKelvin,
            hue = snapshot.hue,
            saturation = snapshot.saturation,
            connectivity = snapshot.connectivity,
            lastUpdatedEpochMs = snapshot.lastUpdatedEpochMs,
        )
}
