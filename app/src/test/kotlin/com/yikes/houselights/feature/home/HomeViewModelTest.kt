// ABOUTME: Tests the HouseLights home ViewModel using fake repository implementations.
// ABOUTME: Verifies that the home screen state reflects the selected structure and current light summary data.
package com.yikes.houselights.feature.home

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.yikes.houselights.core.data.repository.LightRepository
import com.yikes.houselights.core.data.repository.ProviderStatus
import com.yikes.houselights.core.data.repository.ProviderStatusRepository
import com.yikes.houselights.core.data.repository.RoomRepository
import com.yikes.houselights.core.data.repository.SettingsRepository
import com.yikes.houselights.core.data.repository.StructureRepository
import com.yikes.houselights.core.model.AppSettings
import com.yikes.houselights.core.model.CommandResult
import com.yikes.houselights.core.model.ConnectivityStatus
import com.yikes.houselights.core.model.HomeRoom
import com.yikes.houselights.core.model.HomeStructure
import com.yikes.houselights.core.model.LightCapabilities
import com.yikes.houselights.core.model.LightDevice
import com.yikes.houselights.core.model.LightState
import com.yikes.houselights.core.testing.MainDispatcherRule
import com.yikes.houselights.integration.provider.api.FAKE_PROVIDER_ID
import com.yikes.houselights.integration.provider.api.ProviderAvailability
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `home ui state exposes structure and light counts`() = runTest {
        val settingsRepository = FakeSettingsRepository()
        val providerStatusRepository = FakeProviderStatusRepository()
        val viewModel = HomeViewModel(
            settingsRepository = settingsRepository,
            structureRepository = FakeStructureRepository(),
            roomRepository = FakeRoomRepository(),
            lightRepository = FakeLightRepository(),
            providerStatusRepository = providerStatusRepository,
        )

        advanceUntilIdle()

        viewModel.uiState.test {
            awaitItem()
            val state = awaitItem()
            assertThat(state.structure?.name).isEqualTo("Primary Home")
            assertThat(state.totalLights).isEqualTo(1)
            assertThat(state.onlineLights).isEqualTo(1)
            assertThat(state.isDemoMode).isTrue()
        }
    }
}

private class FakeSettingsRepository : SettingsRepository {
    private val state = MutableStateFlow(AppSettings(selectedProvider = FAKE_PROVIDER_ID))

    override val settings: Flow<AppSettings> = state

    override suspend fun setSelectedProvider(providerId: String) {
        state.value = state.value.copy(selectedProvider = providerId)
    }

    override suspend fun setSelectedStructure(structureId: String?) {
        state.value = state.value.copy(selectedStructureId = structureId)
    }

    override suspend fun setShowOfflineDevices(showOfflineDevices: Boolean) {
        state.value = state.value.copy(showOfflineDevices = showOfflineDevices)
    }
}

private class FakeProviderStatusRepository : ProviderStatusRepository {
    private val status = ProviderStatus(
        providerId = FAKE_PROVIDER_ID,
        displayName = "Demo Mode",
        availability = ProviderAvailability(
            providerId = FAKE_PROVIDER_ID,
            displayName = "Demo Mode",
            isConfigured = true,
            isOperational = true,
        ),
    )

    override val providerStatuses = MutableStateFlow(listOf(status))
    override val selectedProviderStatus: Flow<ProviderStatus?> = MutableStateFlow(status)

    override suspend fun refreshStatuses() = Unit

    override suspend fun initializeSelectedProvider(): Result<Unit> = Result.success(Unit)

    override suspend fun requestPermissionsForSelectedProvider(): Result<Unit> = Result.success(Unit)

    override suspend fun reconnectSelectedProvider(): Result<Unit> = Result.success(Unit)
}

private class FakeStructureRepository : StructureRepository {
    override fun observeStructures(): Flow<List<HomeStructure>> =
        flowOf(listOf(HomeStructure(id = "home-primary", name = "Primary Home")))
}

private class FakeRoomRepository : RoomRepository {
    override fun observeRooms(structureId: String): Flow<List<HomeRoom>> =
        flowOf(listOf(HomeRoom(id = "room-office", structureId = structureId, name = "Office")))
}

private class FakeLightRepository : LightRepository {
    private val light = LightDevice(
        id = "office-desk",
        structureId = "home-primary",
        roomId = "room-office",
        name = "Office Desk Light",
        capabilities = LightCapabilities(canOnOff = true, canDim = true),
        state = LightState(isOn = true, brightnessPercent = 80, connectivity = ConnectivityStatus.ONLINE),
    )

    override fun observeLights(
        structureId: String,
        roomId: String?,
    ): Flow<List<LightDevice>> = flowOf(listOf(light))

    override fun observeLight(lightId: String): Flow<LightDevice?> = flowOf(light.takeIf { it.id == lightId })

    override suspend fun turnOn(lightId: String): CommandResult = CommandResult.Success

    override suspend fun turnOff(lightId: String): CommandResult = CommandResult.Success

    override suspend fun setBrightnessPercent(
        lightId: String,
        percent: Int,
    ): CommandResult = CommandResult.Success

    override suspend fun setColorTemperatureKelvin(
        lightId: String,
        kelvin: Int,
    ): CommandResult = CommandResult.Success

    override suspend fun setColor(
        lightId: String,
        hue: Float,
        saturation: Float,
    ): CommandResult = CommandResult.Success

    override suspend fun refresh(
        structureId: String?,
        lightId: String?,
    ): Result<Unit> = Result.success(Unit)
}
