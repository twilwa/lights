// ABOUTME: Implements the room detail screen for viewing and controlling lights within a selected room.
// ABOUTME: Keeps the room-level view reactive to provider and cache updates while exposing quick light actions.
package com.yikes.houselights.feature.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.yikes.houselights.core.data.repository.LightRepository
import com.yikes.houselights.core.data.repository.RoomRepository
import com.yikes.houselights.core.data.repository.SettingsRepository
import com.yikes.houselights.core.designsystem.HouseLightsSpacing
import com.yikes.houselights.core.designsystem.HouseLightsTheme
import com.yikes.houselights.core.model.ConnectivityStatus
import com.yikes.houselights.core.model.HomeRoom
import com.yikes.houselights.core.model.LightCapabilities
import com.yikes.houselights.core.model.LightDevice
import com.yikes.houselights.core.model.LightState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RoomUiState(
    val isLoading: Boolean = true,
    val room: HomeRoom? = null,
    val lights: List<LightDevice> = emptyList(),
    val message: String? = null,
)

@HiltViewModel
class RoomViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val settingsRepository: SettingsRepository,
    private val roomRepository: RoomRepository,
    private val lightRepository: LightRepository,
) : ViewModel() {
    private val roomId: String = checkNotNull(savedStateHandle["roomId"])

    val uiState = settingsRepository.settings
        .flatMapLatest { settings ->
            val structureId = settings.selectedStructureId
            if (structureId == null) {
                flowOf(
                    RoomUiState(
                        isLoading = false,
                        message = "Select a structure before viewing rooms.",
                    ),
                )
            } else {
                combine(
                    roomRepository.observeRooms(structureId),
                    lightRepository.observeLights(structureId, roomId),
                ) { rooms, lights ->
                    RoomUiState(
                        isLoading = false,
                        room = rooms.firstOrNull { room -> room.id == roomId },
                        lights = lights,
                    )
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RoomUiState(),
        )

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
fun RoomRoute(
    contentPadding: PaddingValues,
    onOpenLight: (String) -> Unit,
    viewModel: RoomViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RoomScreen(
        uiState = uiState,
        contentPadding = contentPadding,
        onOpenLight = onOpenLight,
        onTogglePower = viewModel::togglePower,
        onBrightnessChange = viewModel::setBrightness,
    )
}

@Composable
fun RoomScreen(
    uiState: RoomUiState,
    contentPadding: PaddingValues,
    onOpenLight: (String) -> Unit,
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
            Text(
                text = uiState.room?.name ?: "Room",
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        uiState.message?.let { message ->
            item {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        items(uiState.lights, key = { light -> light.id }) { light ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenLight(light.id) },
            ) {
                Column(
                    modifier = Modifier.padding(HouseLightsSpacing.section),
                    verticalArrangement = Arrangement.spacedBy(HouseLightsSpacing.compact),
                ) {
                    Text(
                        text = light.name,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = light.state.connectivity.name.lowercase().replaceFirstChar(Char::uppercase),
                        color = if (light.state.connectivity == ConnectivityStatus.ONLINE) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )
                    Switch(
                        checked = light.state.isOn == true,
                        onCheckedChange = { enabled -> onTogglePower(light, enabled) },
                        enabled = light.state.connectivity == ConnectivityStatus.ONLINE,
                    )
                    if (light.capabilities.canDim) {
                        Text("Brightness: ${light.state.brightnessPercent ?: 0}%")
                        Slider(
                            value = (light.state.brightnessPercent ?: 0).toFloat(),
                            onValueChange = { value -> onBrightnessChange(light, value.toInt()) },
                            valueRange = 0f..100f,
                            modifier = Modifier.semantics {
                                contentDescription = "Brightness slider for ${light.name}"
                            },
                            enabled = light.state.connectivity == ConnectivityStatus.ONLINE,
                        )
                    }
                    Text(
                        text = "Open full controls",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RoomScreenPreview() {
    HouseLightsTheme {
        RoomScreen(
            uiState = RoomUiState(
                isLoading = false,
                room = HomeRoom(id = "room-bedroom", structureId = "home-primary", name = "Bedroom"),
                lights = listOf(
                    LightDevice(
                        id = "bedroom-strip",
                        structureId = "home-primary",
                        roomId = "room-bedroom",
                        name = "Bedroom Strip",
                        capabilities = LightCapabilities(canOnOff = true, canDim = true, canColor = true),
                        state = LightState(isOn = true, brightnessPercent = 42, connectivity = ConnectivityStatus.ONLINE),
                    ),
                ),
            ),
            contentPadding = PaddingValues(),
            onOpenLight = {},
            onTogglePower = { _, _ -> },
            onBrightnessChange = { _, _ -> },
        )
    }
}
