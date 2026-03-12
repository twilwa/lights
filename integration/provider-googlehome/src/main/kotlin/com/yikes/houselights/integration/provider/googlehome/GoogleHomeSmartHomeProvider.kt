// ABOUTME: Implements the degraded Google Home provider seam for environments without local SDK setup.
// ABOUTME: Preserves the real-provider contract while returning recoverable failures until Google Home artifacts are configured.
package com.yikes.houselights.integration.provider.googlehome

import com.yikes.houselights.core.model.CommandResult
import com.yikes.houselights.core.model.HomeRoom
import com.yikes.houselights.core.model.HomeStructure
import com.yikes.houselights.core.model.LightDevice
import com.yikes.houselights.integration.provider.api.GOOGLE_HOME_PROVIDER_ID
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

@Singleton
class GoogleHomeSmartHomeProvider @Inject constructor() : SmartHomeProvider {
    override val providerId: String = GOOGLE_HOME_PROVIDER_ID

    override suspend fun initialize(): Result<Unit> =
        Result.failure(IllegalStateException(BuildConfig.GOOGLE_HOME_SETUP_MESSAGE))

    override suspend fun requestPermissions(): Result<Unit> =
        Result.failure(IllegalStateException(BuildConfig.GOOGLE_HOME_SETUP_MESSAGE))

    override suspend fun revokeOrDisconnectIfSupported(): Result<Unit> = Result.success(Unit)

    override fun observeStructures(): Flow<List<HomeStructure>> = flowOf(emptyList())

    override fun observeRooms(structureId: String): Flow<List<HomeRoom>> = flowOf(emptyList())

    override fun observeLights(
        structureId: String,
        roomId: String?,
    ): Flow<List<LightDevice>> = flowOf(emptyList())

    override fun observeLight(lightId: String): Flow<LightDevice?> = flowOf(null)

    override suspend fun turnOn(lightId: String): CommandResult = unavailable()

    override suspend fun turnOff(lightId: String): CommandResult = unavailable()

    override suspend fun setBrightnessPercent(
        lightId: String,
        percent: Int,
    ): CommandResult = unavailable()

    override suspend fun setColorTemperatureKelvin(
        lightId: String,
        kelvin: Int,
    ): CommandResult = unavailable()

    override suspend fun setColor(
        lightId: String,
        hue: Float,
        saturation: Float,
    ): CommandResult = unavailable()

    override suspend fun refresh(
        structureId: String?,
        lightId: String?,
    ): Result<Unit> = Result.failure(IllegalStateException(BuildConfig.GOOGLE_HOME_SETUP_MESSAGE))

    private fun unavailable(): CommandResult =
        CommandResult.Failure(
            message = BuildConfig.GOOGLE_HOME_SETUP_MESSAGE,
            retryable = false,
        )
}

@Singleton
class GoogleHomeProviderBinding @Inject constructor(
    override val provider: GoogleHomeSmartHomeProvider,
) : SmartHomeProviderBinding {
    override val providerId: String = GOOGLE_HOME_PROVIDER_ID
    override val displayName: String = "Google Home"

    override suspend fun availability(): ProviderAvailability =
        ProviderAvailability(
            providerId = providerId,
            displayName = displayName,
            isConfigured = false,
            isOperational = false,
            supportsPermissionRequest = false,
            statusMessage = BuildConfig.GOOGLE_HOME_SETUP_MESSAGE,
        )
}

@Module
@InstallIn(SingletonComponent::class)
abstract class GoogleHomeProviderModule {
    @Binds
    @IntoSet
    abstract fun bindGoogleHomeProviderBinding(
        binding: GoogleHomeProviderBinding,
    ): SmartHomeProviderBinding
}
