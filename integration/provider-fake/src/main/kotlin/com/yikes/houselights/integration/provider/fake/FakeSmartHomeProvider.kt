// ABOUTME: Implements the demo-mode smart-home provider with realistic lights, latency, and connectivity changes.
// ABOUTME: Supplies the app with reactive fake data for previews, UI tests, emulator runs, and degraded-provider fallback.
package com.yikes.houselights.integration.provider.fake

import com.yikes.houselights.core.model.CommandResult
import com.yikes.houselights.core.model.ConnectivityStatus
import com.yikes.houselights.core.model.HomeRoom
import com.yikes.houselights.core.model.HomeStructure
import com.yikes.houselights.core.model.LightCapabilities
import com.yikes.houselights.core.model.LightDevice
import com.yikes.houselights.core.model.LightState
import com.yikes.houselights.integration.provider.api.FAKE_PROVIDER_ID
import com.yikes.houselights.integration.provider.api.ProviderAvailability
import com.yikes.houselights.integration.provider.api.SmartHomeProvider
import com.yikes.houselights.integration.provider.api.SmartHomeProviderBinding
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

typealias FakeFailureDecider = (command: String, lightId: String) -> CommandResult.Failure?

data class FakeProviderConfig(
    val commandDelayMs: Long = 250L,
    val connectivityToggleIntervalMs: Long = 7_500L,
    val connectivitySeed: Int = 7,
    val enableConnectivitySimulation: Boolean = true,
    val failureDecider: FakeFailureDecider = { _, _ -> null },
)

@Singleton
class FakeSmartHomeProvider internal constructor(
    private val config: FakeProviderConfig = FakeProviderConfig(),
) : SmartHomeProvider {
    @Inject
    constructor() : this(FakeProviderConfig())

    override val providerId: String = FAKE_PROVIDER_ID
    private val providerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val structures = MutableStateFlow(seedStructures())
    private val rooms = MutableStateFlow(seedRooms())
    private val lights = MutableStateFlow(seedLights())
    private val random = Random(config.connectivitySeed)

    init {
        if (config.enableConnectivitySimulation) {
            providerScope.launch {
                while (isActive) {
                    delay(config.connectivityToggleIntervalMs)
                    maybeTogglePatioConnectivity()
                }
            }
        }
    }

    override suspend fun initialize(): Result<Unit> = Result.success(Unit)

    override suspend fun requestPermissions(): Result<Unit> = Result.success(Unit)

    override suspend fun revokeOrDisconnectIfSupported(): Result<Unit> = Result.success(Unit)

    override fun observeStructures(): Flow<List<HomeStructure>> = structures

    override fun observeRooms(structureId: String): Flow<List<HomeRoom>> =
        rooms.map { currentRooms ->
            currentRooms.filter { room -> room.structureId == structureId }
        }

    override fun observeLights(
        structureId: String,
        roomId: String?,
    ): Flow<List<LightDevice>> =
        lights.map { currentLights ->
            currentLights.filter { light ->
                light.structureId == structureId && (roomId == null || light.roomId == roomId)
            }
        }

    override fun observeLight(lightId: String): Flow<LightDevice?> =
        lights.map { currentLights ->
            currentLights.firstOrNull { light -> light.id == lightId }
        }

    override suspend fun turnOn(lightId: String): CommandResult =
        mutateLight(command = "turnOn", lightId = lightId) { light ->
            light.copy(
                state = light.state.copy(
                    isOn = true,
                    brightnessPercent = light.state.brightnessPercent
                        ?.takeIf { brightness -> brightness > 0 }
                        ?: 100,
                    lastUpdatedEpochMs = now(),
                ),
            )
        }

    override suspend fun turnOff(lightId: String): CommandResult =
        mutateLight(command = "turnOff", lightId = lightId) { light ->
            light.copy(
                state = light.state.copy(
                    isOn = false,
                    brightnessPercent = 0,
                    lastUpdatedEpochMs = now(),
                ),
            )
        }

    override suspend fun setBrightnessPercent(
        lightId: String,
        percent: Int,
    ): CommandResult {
        val brightness = percent.coerceIn(0, 100)
        if (brightness == 0) {
            return turnOff(lightId)
        }

        return mutateLight(command = "setBrightnessPercent", lightId = lightId) { light ->
            if (!light.capabilities.canDim) {
                return@mutateLight light
            }
            light.copy(
                state = light.state.copy(
                    isOn = true,
                    brightnessPercent = brightness,
                    lastUpdatedEpochMs = now(),
                ),
            )
        }
    }

    override suspend fun setColorTemperatureKelvin(
        lightId: String,
        kelvin: Int,
    ): CommandResult =
        mutateLight(command = "setColorTemperatureKelvin", lightId = lightId) { light ->
            val minKelvin = light.capabilities.minColorTemperatureKelvin ?: kelvin
            val maxKelvin = light.capabilities.maxColorTemperatureKelvin ?: kelvin
            light.copy(
                state = light.state.copy(
                    isOn = true,
                    colorTemperatureKelvin = kelvin.coerceIn(minKelvin, maxKelvin),
                    lastUpdatedEpochMs = now(),
                ),
            )
        }

    override suspend fun setColor(
        lightId: String,
        hue: Float,
        saturation: Float,
    ): CommandResult =
        mutateLight(command = "setColor", lightId = lightId) { light ->
            light.copy(
                state = light.state.copy(
                    isOn = true,
                    hue = hue.coerceIn(0f, 360f),
                    saturation = saturation.coerceIn(0f, 1f),
                    lastUpdatedEpochMs = now(),
                ),
            )
        }

    override suspend fun refresh(
        structureId: String? = null,
        lightId: String? = null,
    ): Result<Unit> {
        if (structureId == null && lightId == null) {
            resetDemoState()
        }
        return Result.success(Unit)
    }

    private suspend fun mutateLight(
        command: String,
        lightId: String,
        mutate: (LightDevice) -> LightDevice,
    ): CommandResult {
        config.failureDecider(command, lightId)?.let { failure ->
            delay(config.commandDelayMs)
            return failure
        }

        delay(config.commandDelayMs)

        val existingLight = lights.value.firstOrNull { light -> light.id == lightId }
            ?: return CommandResult.Failure(
                message = "Demo light not found.",
                retryable = false,
            )

        if (existingLight.state.connectivity != ConnectivityStatus.ONLINE) {
            return CommandResult.Failure(
                message = "${existingLight.name} is offline.",
                retryable = true,
            )
        }

        if (command == "setBrightnessPercent" && !existingLight.capabilities.canDim) {
            return CommandResult.Failure(
                message = "${existingLight.name} does not support brightness changes.",
                retryable = false,
            )
        }

        if (command == "setColorTemperatureKelvin" && !existingLight.capabilities.canColorTemperature) {
            return CommandResult.Failure(
                message = "${existingLight.name} does not support color temperature changes.",
                retryable = false,
            )
        }

        if (command == "setColor" && !existingLight.capabilities.canColor) {
            return CommandResult.Failure(
                message = "${existingLight.name} does not support full color control.",
                retryable = false,
            )
        }

        lights.update { currentLights ->
            currentLights.map { light ->
                if (light.id == lightId) {
                    mutate(light)
                } else {
                    light
                }
            }
        }

        return CommandResult.Success
    }

    private fun resetDemoState() {
        structures.value = seedStructures()
        rooms.value = seedRooms()
        lights.value = seedLights()
    }

    private fun maybeTogglePatioConnectivity() {
        val shouldBeOffline = random.nextBoolean()
        lights.update { currentLights ->
            currentLights.map { light ->
                if (light.id != "patio-light") {
                    light
                } else {
                    light.copy(
                        state = light.state.copy(
                            connectivity = if (shouldBeOffline) {
                                ConnectivityStatus.OFFLINE
                            } else {
                                ConnectivityStatus.ONLINE
                            },
                            lastUpdatedEpochMs = now(),
                        ),
                    )
                }
            }
        }
    }

    private fun seedStructures(): List<HomeStructure> =
        listOf(
            HomeStructure(
                id = "home-primary",
                name = "Primary Home",
            ),
        )

    private fun seedRooms(): List<HomeRoom> =
        listOf(
            HomeRoom(id = "room-hallway", structureId = "home-primary", name = "Hallway"),
            HomeRoom(id = "room-living", structureId = "home-primary", name = "Living Room"),
            HomeRoom(id = "room-office", structureId = "home-primary", name = "Office"),
            HomeRoom(id = "room-bedroom", structureId = "home-primary", name = "Bedroom"),
            HomeRoom(id = "room-patio", structureId = "home-primary", name = "Patio"),
        )

    private fun seedLights(): List<LightDevice> {
        val now = now()
        return listOf(
            demoLight(
                id = "hallway-lamp",
                roomId = "room-hallway",
                name = "Hallway Lamp",
                capabilities = LightCapabilities(canOnOff = true),
                state = LightState(isOn = true, brightnessPercent = 100, connectivity = ConnectivityStatus.ONLINE, lastUpdatedEpochMs = now),
            ),
            demoLight(
                id = "living-main",
                roomId = "room-living",
                name = "Living Room Lamp",
                capabilities = LightCapabilities(canOnOff = true, canDim = true),
                state = LightState(isOn = true, brightnessPercent = 72, connectivity = ConnectivityStatus.ONLINE, lastUpdatedEpochMs = now),
            ),
            demoLight(
                id = "living-accent",
                roomId = "room-living",
                name = "Reading Nook Lamp",
                capabilities = LightCapabilities(canOnOff = true, canDim = true, canColorTemperature = true, minColorTemperatureKelvin = 2200, maxColorTemperatureKelvin = 6500),
                state = LightState(isOn = false, brightnessPercent = 0, colorTemperatureKelvin = 3200, connectivity = ConnectivityStatus.ONLINE, lastUpdatedEpochMs = now),
            ),
            demoLight(
                id = "office-desk",
                roomId = "room-office",
                name = "Office Desk Light",
                capabilities = LightCapabilities(canOnOff = true, canDim = true, canColorTemperature = true, minColorTemperatureKelvin = 2700, maxColorTemperatureKelvin = 6500),
                state = LightState(isOn = true, brightnessPercent = 84, colorTemperatureKelvin = 4500, connectivity = ConnectivityStatus.ONLINE, lastUpdatedEpochMs = now),
            ),
            demoLight(
                id = "office-panel",
                roomId = "room-office",
                name = "Focus Panel",
                capabilities = LightCapabilities(canOnOff = true, canDim = true),
                state = LightState(isOn = true, brightnessPercent = 65, connectivity = ConnectivityStatus.DEGRADED, lastUpdatedEpochMs = now),
            ),
            demoLight(
                id = "bedroom-strip",
                roomId = "room-bedroom",
                name = "Bedroom Strip",
                capabilities = LightCapabilities(canOnOff = true, canDim = true, canColorTemperature = true, canColor = true, minColorTemperatureKelvin = 2200, maxColorTemperatureKelvin = 6500),
                state = LightState(isOn = true, brightnessPercent = 44, colorTemperatureKelvin = 3000, hue = 215f, saturation = 0.72f, connectivity = ConnectivityStatus.ONLINE, lastUpdatedEpochMs = now),
            ),
            demoLight(
                id = "bedside-lamp",
                roomId = "room-bedroom",
                name = "Bedside Lamp",
                capabilities = LightCapabilities(canOnOff = true, canDim = true),
                state = LightState(isOn = false, brightnessPercent = 0, connectivity = ConnectivityStatus.ONLINE, lastUpdatedEpochMs = now),
            ),
            demoLight(
                id = "patio-light",
                roomId = "room-patio",
                name = "Patio Light",
                capabilities = LightCapabilities(canOnOff = true, canDim = true),
                state = LightState(isOn = true, brightnessPercent = 100, connectivity = ConnectivityStatus.OFFLINE, lastUpdatedEpochMs = now),
            ),
        )
    }

    private fun demoLight(
        id: String,
        roomId: String,
        name: String,
        capabilities: LightCapabilities,
        state: LightState,
    ): LightDevice =
        LightDevice(
            id = id,
            structureId = "home-primary",
            roomId = roomId,
            name = name,
            manufacturer = "HouseLights Demo",
            model = "v1",
            capabilities = capabilities,
            state = state,
        )

    private fun now(): Long = System.currentTimeMillis()
}

@Singleton
class FakeProviderBinding @Inject constructor(
    override val provider: FakeSmartHomeProvider,
) : SmartHomeProviderBinding {
    override val providerId: String = FAKE_PROVIDER_ID
    override val displayName: String = "Demo Mode"

    override suspend fun availability(): ProviderAvailability =
        ProviderAvailability(
            providerId = providerId,
            displayName = displayName,
            isConfigured = true,
            isOperational = true,
            supportsPermissionRequest = false,
            statusMessage = "Demo mode is always available.",
        )
}

@Module
@InstallIn(SingletonComponent::class)
abstract class FakeProviderModule {
    @Binds
    @IntoSet
    abstract fun bindFakeProviderBinding(
        binding: FakeProviderBinding,
    ): SmartHomeProviderBinding
}
