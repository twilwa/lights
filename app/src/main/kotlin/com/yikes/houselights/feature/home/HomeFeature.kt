// ABOUTME: Implements the HouseLights home overview screen and its demo-first light controls.
// ABOUTME: Shows the selected structure, room list, light summaries, and quick per-light interactions.
package com.yikes.houselights.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.yikes.houselights.core.data.repository.LightRepository
import com.yikes.houselights.core.data.repository.ProviderStatusRepository
import com.yikes.houselights.core.data.repository.RoomRepository
import com.yikes.houselights.core.data.repository.SettingsRepository
import com.yikes.houselights.core.data.repository.StructureRepository
import com.yikes.houselights.core.designsystem.HouseLightsScreenPadding
import com.yikes.houselights.core.designsystem.HouseLightsSectionCard
import com.yikes.houselights.core.designsystem.HouseLightsSpacing
import com.yikes.houselights.core.designsystem.HouseLightsTheme
import com.yikes.houselights.core.model.ConnectivityStatus
import com.yikes.houselights.core.model.HomeRoom
import com.yikes.houselights.core.model.HomeStructure
import com.yikes.houselights.core.model.LightCapabilities
import com.yikes.houselights.core.model.LightDevice
import com.yikes.houselights.core.model.LightState
import com.yikes.houselights.integration.provider.api.FAKE_PROVIDER_ID
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val structure: HomeStructure? = null,
    val rooms: List<HomeRoom> = emptyList(),
    val allLights: List<LightDevice> = emptyList(),
    val message: String? = null,
    val isDemoMode: Boolean = false,
    val totalLights: Int = 0,
    val onlineLights: Int = 0,
    val offlineLights: Int = 0,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val structureRepository: StructureRepository,
    private val roomRepository: RoomRepository,
    private val lightRepository: LightRepository,
    private val providerStatusRepository: ProviderStatusRepository,
) : ViewModel() {
    private val structures = structureRepository.observeStructures()

    val uiState = combine(
        settingsRepository.settings,
        providerStatusRepository.selectedProviderStatus,
        structures,
    ) { settings, providerStatus, structures ->
        val selectedStructure = structures.firstOrNull { structure ->
            structure.id == settings.selectedStructureId
        } ?: structures.firstOrNull()
        Triple(settings, providerStatus, selectedStructure)
    }.flatMapLatest { (settings, providerStatus, selectedStructure) ->
        if (selectedStructure == null) {
            flowOf(
                HomeUiState(
                    isLoading = false,
                    message = "No structures are available for the selected provider.",
                    isDemoMode = settings.selectedProvider == FAKE_PROVIDER_ID,
                ),
            )
        } else {
            combine(
                roomRepository.observeRooms(selectedStructure.id),
                lightRepository.observeLights(selectedStructure.id),
            ) { rooms, lights ->
                val visibleLights = if (settings.showOfflineDevices) {
                    lights
                } else {
                    lights.filter { light -> light.state.connectivity == ConnectivityStatus.ONLINE }
                }
                HomeUiState(
                    isLoading = false,
                    structure = selectedStructure,
                    rooms = rooms,
                    allLights = visibleLights,
                    message = providerStatus?.availability?.statusMessage,
                    isDemoMode = settings.selectedProvider == FAKE_PROVIDER_ID,
                    totalLights = visibleLights.size,
                    onlineLights = visibleLights.count { light ->
                        light.state.connectivity == ConnectivityStatus.ONLINE
                    },
                    offlineLights = visibleLights.count { light ->
                        light.state.connectivity != ConnectivityStatus.ONLINE
                    },
                )
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    init {
        viewModelScope.launch {
            providerStatusRepository.refreshStatuses()
            val structures = structures.firstOrNull().orEmpty()
            val settings = settingsRepository.settings.firstOrNull()
            if (settings?.selectedStructureId == null && structures.isNotEmpty()) {
                settingsRepository.setSelectedStructure(structures.first().id)
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            lightRepository.refresh()
            providerStatusRepository.refreshStatuses()
        }
    }

    fun togglePower(light: LightDevice, enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                lightRepository.turnOn(light.id)
            } else {
                lightRepository.turnOff(light.id)
            }
        }
    }

    fun setBrightness(light: LightDevice, brightnessPercent: Int) {
        viewModelScope.launch {
            lightRepository.setBrightnessPercent(light.id, brightnessPercent)
        }
    }
}

@Composable
fun HomeRoute(
    contentPadding: PaddingValues,
    onOpenRoom: (String) -> Unit,
    onOpenLight: (String) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        uiState = uiState,
        contentPadding = contentPadding,
        onRefresh = viewModel::refresh,
        onOpenRoom = onOpenRoom,
        onOpenLight = onOpenLight,
        onOpenSettings = onOpenSettings,
        onTogglePower = viewModel::togglePower,
        onBrightnessChange = viewModel::setBrightness,
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    contentPadding: PaddingValues,
    onRefresh: () -> Unit,
    onOpenRoom: (String) -> Unit,
    onOpenLight: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onTogglePower: (LightDevice, Boolean) -> Unit,
    onBrightnessChange: (LightDevice, Int) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(
            start = HouseLightsSpacing.screen,
            top = contentPadding.calculateTopPadding() + HouseLightsSpacing.section,
            end = HouseLightsSpacing.screen,
            bottom = contentPadding.calculateBottomPadding() + HouseLightsSpacing.screen,
        ),
        verticalArrangement = Arrangement.spacedBy(HouseLightsSpacing.section),
    ) {
        item {
            HouseLightsSectionCard(title = uiState.structure?.name ?: "No structure") {
                Text(
                    text = if (uiState.isDemoMode) {
                        "Demo mode is active."
                    } else {
                        "Connected provider mode."
                    },
                )
                Text("Total lights: ${uiState.totalLights}")
                Text("Online: ${uiState.onlineLights} · Offline: ${uiState.offlineLights}")
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HouseLightsSpacing.compact),
            ) {
                OutlinedButton(onClick = onRefresh, modifier = Modifier.weight(1f)) {
                    Text("Refresh")
                }
                OutlinedButton(onClick = onOpenSettings, modifier = Modifier.weight(1f)) {
                    Text("Settings")
                }
            }
        }

        uiState.message?.let { message ->
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                ) {
                    Text(
                        text = message,
                        modifier = Modifier.padding(HouseLightsSpacing.item),
                    )
                }
            }
        }

        item {
            HouseLightsSectionCard(title = "Rooms") {
                uiState.rooms.forEach { room ->
                    Text(
                        text = room.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenRoom(room.id) }
                            .padding(vertical = 4.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        item {
            Text(
                text = "Lights",
                style = MaterialTheme.typography.titleLarge,
            )
        }

        items(uiState.allLights, key = { light -> light.id }) { light ->
            LightSummaryCard(
                light = light,
                onOpenLight = { onOpenLight(light.id) },
                onTogglePower = { enabled -> onTogglePower(light, enabled) },
                onBrightnessChange = { brightness -> onBrightnessChange(light, brightness) },
            )
        }
    }
}

@Composable
private fun LightSummaryCard(
    light: LightDevice,
    onOpenLight: () -> Unit,
    onTogglePower: (Boolean) -> Unit,
    onBrightnessChange: (Int) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenLight),
    ) {
        Column(
            modifier = Modifier.padding(HouseLightsSpacing.section),
            verticalArrangement = Arrangement.spacedBy(HouseLightsSpacing.compact),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = light.name,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = light.state.connectivity.name.lowercase().replaceFirstChar(Char::uppercase),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (light.state.connectivity == ConnectivityStatus.ONLINE) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )
                }
                Switch(
                    checked = light.state.isOn == true,
                    onCheckedChange = onTogglePower,
                    enabled = light.state.connectivity == ConnectivityStatus.ONLINE,
                )
            }

            if (light.capabilities.canDim) {
                Text(
                    text = "Brightness: ${light.state.brightnessPercent ?: 0}%",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Slider(
                    value = (light.state.brightnessPercent ?: 0).toFloat(),
                    onValueChange = { value -> onBrightnessChange(value.toInt()) },
                    valueRange = 0f..100f,
                    enabled = light.state.connectivity == ConnectivityStatus.ONLINE,
                    modifier = Modifier.semantics {
                        contentDescription = "Brightness slider for ${light.name}"
                    },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    HouseLightsTheme {
        HomeScreen(
            uiState = HomeUiState(
                isLoading = false,
                structure = HomeStructure(id = "home-primary", name = "Primary Home"),
                rooms = listOf(HomeRoom(id = "room-office", structureId = "home-primary", name = "Office")),
                allLights = listOf(
                    LightDevice(
                        id = "office-desk",
                        structureId = "home-primary",
                        roomId = "room-office",
                        name = "Office Desk Light",
                        capabilities = LightCapabilities(canOnOff = true, canDim = true, canColorTemperature = true),
                        state = LightState(isOn = true, brightnessPercent = 78, connectivity = ConnectivityStatus.ONLINE),
                    ),
                ),
                isDemoMode = true,
                totalLights = 1,
                onlineLights = 1,
                offlineLights = 0,
            ),
            contentPadding = PaddingValues(),
            onRefresh = {},
            onOpenRoom = {},
            onOpenLight = {},
            onOpenSettings = {},
            onTogglePower = { _, _ -> },
            onBrightnessChange = { _, _ -> },
        )
    }
}
