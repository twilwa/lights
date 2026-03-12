// ABOUTME: Implements the settings, provider status, and smart-home repositories used by the app layer.
// ABOUTME: Connects provider flows, local cache persistence, and runtime provider selection behind stable APIs.
package com.yikes.houselights.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.remove
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room.withTransaction
import com.yikes.houselights.core.data.local.CachedLightEntity
import com.yikes.houselights.core.data.local.CachedRoomEntity
import com.yikes.houselights.core.data.local.CachedStructureEntity
import com.yikes.houselights.core.data.local.HouseLightsDatabase
import com.yikes.houselights.core.model.AppSettings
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
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProviderStatus(
    val providerId: String,
    val displayName: String,
    val availability: ProviderAvailability,
)

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setSelectedProvider(providerId: String)

    suspend fun setSelectedStructure(structureId: String?)

    suspend fun setShowOfflineDevices(showOfflineDevices: Boolean)
}

interface ProviderStatusRepository {
    val providerStatuses: StateFlow<List<ProviderStatus>>
    val selectedProviderStatus: Flow<ProviderStatus?>

    suspend fun refreshStatuses()

    suspend fun initializeSelectedProvider(): Result<Unit>

    suspend fun requestPermissionsForSelectedProvider(): Result<Unit>

    suspend fun reconnectSelectedProvider(): Result<Unit>
}

interface StructureRepository {
    fun observeStructures(): Flow<List<HomeStructure>>
}

interface RoomRepository {
    fun observeRooms(structureId: String): Flow<List<HomeRoom>>
}

interface LightRepository {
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

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {
    private object Keys {
        val selectedStructureId = stringPreferencesKey("selected_structure_id")
        val selectedProvider = stringPreferencesKey("selected_provider")
        val showOfflineDevices = booleanPreferencesKey("show_offline_devices")
    }

    override val settings: Flow<AppSettings> =
        dataStore.data.map { preferences ->
            AppSettings(
                selectedStructureId = preferences[Keys.selectedStructureId],
                selectedProvider = preferences[Keys.selectedProvider] ?: FAKE_PROVIDER_ID,
                showOfflineDevices = preferences[Keys.showOfflineDevices] ?: true,
            )
        }

    override suspend fun setSelectedProvider(providerId: String) {
        dataStore.edit { preferences ->
            preferences[Keys.selectedProvider] = providerId
        }
    }

    override suspend fun setSelectedStructure(structureId: String?) {
        dataStore.edit { preferences ->
            if (structureId == null) {
                preferences.remove(Keys.selectedStructureId)
            } else {
                preferences[Keys.selectedStructureId] = structureId
            }
        }
    }

    override suspend fun setShowOfflineDevices(showOfflineDevices: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.showOfflineDevices] = showOfflineDevices
        }
    }
}

@Singleton
class SmartHomeProviderRegistry @Inject constructor(
    bindings: Set<@JvmSuppressWildcards SmartHomeProviderBinding>,
    settingsRepository: SettingsRepository,
) {
    private val bindingMap = bindings.associateBy { it.providerId }
    private val fallbackBinding = requireNotNull(bindingMap[FAKE_PROVIDER_ID]) {
        "A fake provider binding is required for demo mode."
    }

    private val registryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val selectedBinding: StateFlow<SmartHomeProviderBinding> =
        settingsRepository.settings
            .map { settings -> bindingMap[settings.selectedProvider] ?: fallbackBinding }
            .distinctUntilChanged { old, new -> old.providerId == new.providerId }
            .stateIn(
                scope = registryScope,
                started = SharingStarted.Eagerly,
                initialValue = fallbackBinding,
            )

    fun allBindings(): List<SmartHomeProviderBinding> = bindingMap.values.sortedBy { it.displayName }

    suspend fun currentBinding(): SmartHomeProviderBinding = selectedBinding.first()
}

@Singleton
class ProviderStatusRepositoryImpl @Inject constructor(
    private val providerRegistry: SmartHomeProviderRegistry,
    settingsRepository: SettingsRepository,
) : ProviderStatusRepository {
    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutableStatuses = MutableStateFlow<List<ProviderStatus>>(emptyList())

    override val providerStatuses: StateFlow<List<ProviderStatus>> = mutableStatuses.asStateFlow()

    override val selectedProviderStatus: Flow<ProviderStatus?> =
        combine(settingsRepository.settings, providerStatuses) { settings, statuses ->
            statuses.firstOrNull { it.providerId == settings.selectedProvider }
        }

    init {
        repositoryScope.launch {
            refreshStatuses()
        }
    }

    override suspend fun refreshStatuses() {
        val statuses = providerRegistry
            .allBindings()
            .map { binding ->
                ProviderStatus(
                    providerId = binding.providerId,
                    displayName = binding.displayName,
                    availability = binding.availability(),
                )
            }
        mutableStatuses.value = statuses
    }

    override suspend fun initializeSelectedProvider(): Result<Unit> {
        val binding = providerRegistry.currentBinding()
        val availability = binding.availability()
        refreshStatuses()
        if (!availability.isOperational) {
            return Result.failure(
                IllegalStateException(
                    availability.statusMessage ?: "${binding.displayName} is not available.",
                ),
            )
        }
        return binding.provider.initialize()
    }

    override suspend fun requestPermissionsForSelectedProvider(): Result<Unit> {
        val binding = providerRegistry.currentBinding()
        val result = binding.provider.requestPermissions()
        refreshStatuses()
        return result
    }

    override suspend fun reconnectSelectedProvider(): Result<Unit> {
        val binding = providerRegistry.currentBinding()
        val result = binding.provider.revokeOrDisconnectIfSupported()
            .fold(
                onSuccess = { binding.provider.initialize() },
                onFailure = { Result.failure(it) },
            )
        refreshStatuses()
        return result
    }
}

@Singleton
class StructureRepositoryImpl @Inject constructor(
    val database: HouseLightsDatabase,
    val providerRegistry: SmartHomeProviderRegistry,
    val providerStatusRepository: ProviderStatusRepository,
) : StructureRepository {
    override fun observeStructures(): Flow<List<HomeStructure>> =
        combineProviderState().flatMapLatest { (provider, isOperational) ->
            if (isOperational) {
                provider.observeStructures()
                    .onEach { structures ->
                        database.withTransaction {
                            database.structureDao().deleteAll()
                            database.structureDao().upsertAll(structures.map(HomeStructure::toEntity))
                        }
                    }
            } else {
                database.structureDao().observeAll().map { entities ->
                    entities.map(CachedStructureEntity::toDomain)
                }
            }
        }
}

@Singleton
class RoomRepositoryImpl @Inject constructor(
    val database: HouseLightsDatabase,
    val providerRegistry: SmartHomeProviderRegistry,
    val providerStatusRepository: ProviderStatusRepository,
) : RoomRepository {
    override fun observeRooms(structureId: String): Flow<List<HomeRoom>> =
        combineProviderState().flatMapLatest { (provider, isOperational) ->
            if (isOperational) {
                provider.observeRooms(structureId)
                    .onEach { rooms ->
                        database.withTransaction {
                            database.roomDao().deleteByStructure(structureId)
                            database.roomDao().upsertAll(rooms.map(HomeRoom::toEntity))
                        }
                    }
            } else {
                database.roomDao().observeByStructure(structureId).map { entities ->
                    entities.map(CachedRoomEntity::toDomain)
                }
            }
        }
}

@Singleton
class LightRepositoryImpl @Inject constructor(
    val database: HouseLightsDatabase,
    val providerRegistry: SmartHomeProviderRegistry,
    val providerStatusRepository: ProviderStatusRepository,
) : LightRepository {
    override fun observeLights(
        structureId: String,
        roomId: String?,
    ): Flow<List<LightDevice>> =
        combineProviderState().flatMapLatest { (provider, isOperational) ->
            if (isOperational) {
                provider.observeLights(structureId, roomId)
                    .onEach { lights ->
                        if (roomId == null) {
                            database.withTransaction {
                                database.lightDao().deleteByStructure(structureId)
                                database.lightDao().upsertAll(lights.map(LightDevice::toEntity))
                            }
                        } else {
                            lights.forEach { light ->
                                database.lightDao().upsert(light.toEntity())
                            }
                        }
                    }
            } else {
                when (roomId) {
                    null -> database.lightDao().observeByStructure(structureId)
                    else -> database.lightDao().observeByRoom(structureId, roomId)
                }.map { entities ->
                    entities.map(CachedLightEntity::toDomain)
                }
            }
        }

    override fun observeLight(lightId: String): Flow<LightDevice?> =
        combineProviderState().flatMapLatest { (provider, isOperational) ->
            if (isOperational) {
                provider.observeLight(lightId)
                    .onEach { light ->
                        if (light != null) {
                            database.lightDao().upsert(light.toEntity())
                        }
                    }
            } else {
                database.lightDao().observeById(lightId).map { entity -> entity?.toDomain() }
            }
        }

    override suspend fun turnOn(lightId: String): CommandResult {
        val provider = providerRegistry.currentBinding().provider
        return provider.turnOn(lightId).also { provider.refresh(lightId = lightId) }
    }

    override suspend fun turnOff(lightId: String): CommandResult {
        val provider = providerRegistry.currentBinding().provider
        return provider.turnOff(lightId).also { provider.refresh(lightId = lightId) }
    }

    override suspend fun setBrightnessPercent(
        lightId: String,
        percent: Int,
    ): CommandResult {
        val provider = providerRegistry.currentBinding().provider
        return provider.setBrightnessPercent(lightId, percent).also {
            provider.refresh(lightId = lightId)
        }
    }

    override suspend fun setColorTemperatureKelvin(
        lightId: String,
        kelvin: Int,
    ): CommandResult {
        val provider = providerRegistry.currentBinding().provider
        return provider.setColorTemperatureKelvin(lightId, kelvin).also {
            provider.refresh(lightId = lightId)
        }
    }

    override suspend fun setColor(
        lightId: String,
        hue: Float,
        saturation: Float,
    ): CommandResult {
        val provider = providerRegistry.currentBinding().provider
        return provider.setColor(lightId, hue, saturation).also {
            provider.refresh(lightId = lightId)
        }
    }

    override suspend fun refresh(
        structureId: String?,
        lightId: String?,
    ): Result<Unit> = providerRegistry.currentBinding().provider.refresh(
        structureId = structureId,
        lightId = lightId,
    )
}

private fun StructureRepositoryImpl.combineProviderState(): Flow<Pair<SmartHomeProvider, Boolean>> =
    combine(
        providerRegistry.selectedBinding,
        providerStatusRepository.selectedProviderStatus,
    ) { binding, status ->
        binding.provider to (status?.availability?.isOperational ?: false)
    }

private fun RoomRepositoryImpl.combineProviderState(): Flow<Pair<SmartHomeProvider, Boolean>> =
    combine(
        providerRegistry.selectedBinding,
        providerStatusRepository.selectedProviderStatus,
    ) { binding, status ->
        binding.provider to (status?.availability?.isOperational ?: false)
    }

private fun LightRepositoryImpl.combineProviderState(): Flow<Pair<SmartHomeProvider, Boolean>> =
    combine(
        providerRegistry.selectedBinding,
        providerStatusRepository.selectedProviderStatus,
    ) { binding, status ->
        binding.provider to (status?.availability?.isOperational ?: false)
    }

private fun HomeStructure.toEntity(): CachedStructureEntity =
    CachedStructureEntity(
        id = id,
        name = name,
    )

private fun HomeRoom.toEntity(): CachedRoomEntity =
    CachedRoomEntity(
        id = id,
        structureId = structureId,
        name = name,
    )

private fun LightDevice.toEntity(): CachedLightEntity =
    CachedLightEntity(
        id = id,
        structureId = structureId,
        roomId = roomId,
        name = name,
        manufacturer = manufacturer,
        model = model,
        canOnOff = capabilities.canOnOff,
        canDim = capabilities.canDim,
        canColorTemperature = capabilities.canColorTemperature,
        canColor = capabilities.canColor,
        minColorTemperatureKelvin = capabilities.minColorTemperatureKelvin,
        maxColorTemperatureKelvin = capabilities.maxColorTemperatureKelvin,
        isOn = state.isOn,
        brightnessPercent = state.brightnessPercent,
        colorTemperatureKelvin = state.colorTemperatureKelvin,
        hue = state.hue,
        saturation = state.saturation,
        connectivity = state.connectivity.name,
        lastUpdatedEpochMs = state.lastUpdatedEpochMs,
    )

private fun CachedStructureEntity.toDomain(): HomeStructure =
    HomeStructure(
        id = id,
        name = name,
    )

private fun CachedRoomEntity.toDomain(): HomeRoom =
    HomeRoom(
        id = id,
        structureId = structureId,
        name = name,
    )

private fun CachedLightEntity.toDomain(): LightDevice =
    LightDevice(
        id = id,
        structureId = structureId,
        roomId = roomId,
        name = name,
        manufacturer = manufacturer,
        model = model,
        capabilities = LightCapabilities(
            canOnOff = canOnOff,
            canDim = canDim,
            canColorTemperature = canColorTemperature,
            canColor = canColor,
            minColorTemperatureKelvin = minColorTemperatureKelvin,
            maxColorTemperatureKelvin = maxColorTemperatureKelvin,
        ),
        state = LightState(
            isOn = isOn,
            brightnessPercent = brightnessPercent,
            colorTemperatureKelvin = colorTemperatureKelvin,
            hue = hue,
            saturation = saturation,
            connectivity = ConnectivityStatus.valueOf(connectivity),
            lastUpdatedEpochMs = lastUpdatedEpochMs,
        ),
    )
