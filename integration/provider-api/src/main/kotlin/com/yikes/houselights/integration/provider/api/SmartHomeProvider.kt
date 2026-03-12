// ABOUTME: Defines the provider contract and provider metadata used to integrate smart-home backends.
// ABOUTME: Lets the app select fake, real, or degraded providers without leaking provider-specific types upward.
package com.yikes.houselights.integration.provider.api

import com.yikes.houselights.core.model.CommandResult
import com.yikes.houselights.core.model.HomeRoom
import com.yikes.houselights.core.model.HomeStructure
import com.yikes.houselights.core.model.LightDevice
import kotlinx.coroutines.flow.Flow

const val FAKE_PROVIDER_ID = "fake"
const val GOOGLE_HOME_PROVIDER_ID = "google_home"

data class ProviderAvailability(
    val providerId: String,
    val displayName: String,
    val isConfigured: Boolean,
    val isOperational: Boolean,
    val supportsPermissionRequest: Boolean = false,
    val statusMessage: String? = null,
)

interface SmartHomeProvider {
    val providerId: String

    suspend fun initialize(): Result<Unit>

    suspend fun requestPermissions(): Result<Unit>

    suspend fun revokeOrDisconnectIfSupported(): Result<Unit>

    fun observeStructures(): Flow<List<HomeStructure>>

    fun observeRooms(structureId: String): Flow<List<HomeRoom>>

    fun observeLights(
        structureId: String,
        roomId: String? = null,
    ): Flow<List<LightDevice>>

    fun observeLight(lightId: String): Flow<LightDevice?>

    suspend fun turnOn(lightId: String): CommandResult

    suspend fun turnOff(lightId: String): CommandResult

    suspend fun setBrightnessPercent(
        lightId: String,
        percent: Int,
    ): CommandResult

    suspend fun setColorTemperatureKelvin(
        lightId: String,
        kelvin: Int,
    ): CommandResult

    suspend fun setColor(
        lightId: String,
        hue: Float,
        saturation: Float,
    ): CommandResult

    suspend fun refresh(
        structureId: String? = null,
        lightId: String? = null,
    ): Result<Unit>
}

interface SmartHomeProviderBinding {
    val providerId: String
    val displayName: String
    val provider: SmartHomeProvider

    suspend fun availability(): ProviderAvailability
}
