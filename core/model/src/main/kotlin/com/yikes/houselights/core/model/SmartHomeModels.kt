// ABOUTME: Defines the provider-neutral smart-home domain models shared across the entire application.
// ABOUTME: Keeps structures, rooms, lights, settings, and command results independent from any provider SDK.
package com.yikes.houselights.core.model

enum class ConnectivityStatus {
    ONLINE,
    OFFLINE,
    DEGRADED,
    UNKNOWN,
}

data class HomeStructure(
    val id: String,
    val name: String,
)

data class HomeRoom(
    val id: String,
    val structureId: String,
    val name: String,
)

data class LightCapabilities(
    val canOnOff: Boolean = true,
    val canDim: Boolean = false,
    val canColorTemperature: Boolean = false,
    val canColor: Boolean = false,
    val minColorTemperatureKelvin: Int? = null,
    val maxColorTemperatureKelvin: Int? = null,
)

data class LightState(
    val isOn: Boolean? = null,
    val brightnessPercent: Int? = null,
    val colorTemperatureKelvin: Int? = null,
    val hue: Float? = null,
    val saturation: Float? = null,
    val connectivity: ConnectivityStatus = ConnectivityStatus.UNKNOWN,
    val lastUpdatedEpochMs: Long? = null,
)

data class LightDevice(
    val id: String,
    val structureId: String,
    val roomId: String?,
    val name: String,
    val manufacturer: String? = null,
    val model: String? = null,
    val capabilities: LightCapabilities,
    val state: LightState,
)

sealed interface CommandResult {
    data object Success : CommandResult

    data class Failure(
        val message: String,
        val retryable: Boolean = false,
    ) : CommandResult
}

data class AppSettings(
    val selectedStructureId: String? = null,
    val selectedProvider: String = "fake",
    val showOfflineDevices: Boolean = true,
)
