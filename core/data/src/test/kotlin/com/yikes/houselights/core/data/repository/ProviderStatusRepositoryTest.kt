// ABOUTME: Verifies provider selection and availability reporting in the HouseLights data layer.
// ABOUTME: Ensures demo-mode fallback and selected-provider initialization behavior stay deterministic.
package com.yikes.houselights.core.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.yikes.houselights.core.model.CommandResult
import com.yikes.houselights.core.model.HomeRoom
import com.yikes.houselights.core.model.HomeStructure
import com.yikes.houselights.core.model.LightDevice
import com.yikes.houselights.core.testing.MainDispatcherRule
import com.yikes.houselights.integration.provider.api.FAKE_PROVIDER_ID
import com.yikes.houselights.integration.provider.api.GOOGLE_HOME_PROVIDER_ID
import com.yikes.houselights.integration.provider.api.ProviderAvailability
import com.yikes.houselights.integration.provider.api.SmartHomeProvider
import com.yikes.houselights.integration.provider.api.SmartHomeProviderBinding
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProviderStatusRepositoryTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `selected provider status follows stored provider`() = runTest {
        val settingsRepository = createSettingsRepository()
        val registry = SmartHomeProviderRegistry(
            bindings = setOf(
                TestProviderBinding(
                    providerId = FAKE_PROVIDER_ID,
                    displayName = "Demo Mode",
                    availability = ProviderAvailability(
                        providerId = FAKE_PROVIDER_ID,
                        displayName = "Demo Mode",
                        isConfigured = true,
                        isOperational = true,
                    ),
                ),
                TestProviderBinding(
                    providerId = GOOGLE_HOME_PROVIDER_ID,
                    displayName = "Google Home",
                    availability = ProviderAvailability(
                        providerId = GOOGLE_HOME_PROVIDER_ID,
                        displayName = "Google Home",
                        isConfigured = false,
                        isOperational = false,
                        statusMessage = "Google Home is unavailable.",
                    ),
                ),
            ),
            settingsRepository = settingsRepository,
        )
        val repository = ProviderStatusRepositoryImpl(
            providerRegistry = registry,
            settingsRepository = settingsRepository,
        )

        repository.refreshStatuses()
        settingsRepository.setSelectedProvider(GOOGLE_HOME_PROVIDER_ID)

        repository.selectedProviderStatus.test {
            val status = awaitItem()
            assertThat(status?.providerId).isEqualTo(GOOGLE_HOME_PROVIDER_ID)
            assertThat(status?.availability?.isOperational).isFalse()
        }
    }

    @Test
    fun `initializeSelectedProvider fails when provider is unavailable`() = runTest {
        val settingsRepository = createSettingsRepository()
        settingsRepository.setSelectedProvider(GOOGLE_HOME_PROVIDER_ID)
        val registry = SmartHomeProviderRegistry(
            bindings = setOf(
                TestProviderBinding(
                    providerId = FAKE_PROVIDER_ID,
                    displayName = "Demo Mode",
                    availability = ProviderAvailability(
                        providerId = FAKE_PROVIDER_ID,
                        displayName = "Demo Mode",
                        isConfigured = true,
                        isOperational = true,
                    ),
                ),
                TestProviderBinding(
                    providerId = GOOGLE_HOME_PROVIDER_ID,
                    displayName = "Google Home",
                    availability = ProviderAvailability(
                        providerId = GOOGLE_HOME_PROVIDER_ID,
                        displayName = "Google Home",
                        isConfigured = false,
                        isOperational = false,
                        statusMessage = "Google Home is unavailable.",
                    ),
                ),
            ),
            settingsRepository = settingsRepository,
        )
        val repository = ProviderStatusRepositoryImpl(
            providerRegistry = registry,
            settingsRepository = settingsRepository,
        )

        val result = repository.initializeSelectedProvider()

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("Google Home is unavailable.")
    }

    private fun createSettingsRepository(): SettingsRepositoryImpl {
        val tempFile = File.createTempFile("house-lights-settings", ".preferences_pb")
        tempFile.deleteOnExit()
        return SettingsRepositoryImpl(
            dataStore = PreferenceDataStoreFactory.create(
                produceFile = { tempFile },
            ),
        )
    }
}

private class TestProviderBinding(
    override val providerId: String,
    override val displayName: String,
    private val availability: ProviderAvailability,
) : SmartHomeProviderBinding {
    override val provider: SmartHomeProvider = object : SmartHomeProvider {
        override val providerId: String = this@TestProviderBinding.providerId

        override suspend fun initialize(): Result<Unit> = Result.success(Unit)

        override suspend fun requestPermissions(): Result<Unit> = Result.success(Unit)

        override suspend fun revokeOrDisconnectIfSupported(): Result<Unit> = Result.success(Unit)

        override fun observeStructures(): Flow<List<HomeStructure>> = flowOf(emptyList())

        override fun observeRooms(structureId: String): Flow<List<HomeRoom>> = flowOf(emptyList())

        override fun observeLights(
            structureId: String,
            roomId: String?,
        ): Flow<List<LightDevice>> = flowOf(emptyList())

        override fun observeLight(lightId: String): Flow<LightDevice?> = flowOf(null)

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

    override suspend fun availability(): ProviderAvailability = availability
}
