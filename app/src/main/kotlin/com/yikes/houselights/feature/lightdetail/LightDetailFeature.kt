// ABOUTME: Implements the per-light detail screen with capability-driven controls for power, brightness, and color.
// ABOUTME: Keeps advanced light control logic in a single focused screen that reacts to live provider state updates.
package com.yikes.houselights.feature.lightdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.yikes.houselights.core.data.repository.LightRepository
import com.yikes.houselights.core.designsystem.HouseLightsSpacing
import com.yikes.houselights.core.designsystem.HouseLightsTheme
import com.yikes.houselights.core.model.ConnectivityStatus
import com.yikes.houselights.core.model.LightCapabilities
import com.yikes.houselights.core.model.LightDevice
import com.yikes.houselights.core.model.LightState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LightDetailUiState(
    val isLoading: Boolean = true,
    val light: LightDevice? = null,
    val message: String? = null,
)

@HiltViewModel
class LightDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val lightRepository: LightRepository,
) : ViewModel() {
    private val lightId: String = checkNotNull(savedStateHandle["lightId"])

    val uiState = lightRepository.observeLight(lightId)
        .map { light ->
            LightDetailUiState(
                isLoading = false,
                light = light,
                message = if (light == null) "The selected light is unavailable." else null,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LightDetailUiState(),
        )

    fun togglePower(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                lightRepository.turnOn(lightId)
            } else {
                lightRepository.turnOff(lightId)
            }
        }
    }

    fun setBrightness(brightnessPercent: Int) {
        viewModelScope.launch {
            lightRepository.setBrightnessPercent(lightId, brightnessPercent)
        }
    }

    fun setColorTemperature(kelvin: Int) {
        viewModelScope.launch {
            lightRepository.setColorTemperatureKelvin(lightId, kelvin)
        }
    }

    fun setHue(hue: Float, saturation: Float) {
        viewModelScope.launch {
            lightRepository.setColor(lightId, hue, saturation)
        }
    }
}

@Composable
fun LightDetailRoute(
    contentPadding: PaddingValues,
    viewModel: LightDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LightDetailScreen(
        uiState = uiState,
        contentPadding = contentPadding,
        onTogglePower = viewModel::togglePower,
        onBrightnessChange = viewModel::setBrightness,
        onColorTemperatureChange = viewModel::setColorTemperature,
        onColorChange = viewModel::setHue,
    )
}

@Composable
fun LightDetailScreen(
    uiState: LightDetailUiState,
    contentPadding: PaddingValues,
    onTogglePower: (Boolean) -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onColorTemperatureChange: (Int) -> Unit,
    onColorChange: (Float, Float) -> Unit,
) {
    val light = uiState.light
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
                text = light?.name ?: "Light",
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

        light?.let { currentLight ->
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(HouseLightsSpacing.section),
                        verticalArrangement = Arrangement.spacedBy(HouseLightsSpacing.item),
                    ) {
                        Text("Connectivity: ${currentLight.state.connectivity.name.lowercase().replaceFirstChar(Char::uppercase)}")
                        Text("Manufacturer: ${currentLight.manufacturer ?: "Unknown"}")
                        Text("Model: ${currentLight.model ?: "Unknown"}")
                        Switch(
                            checked = currentLight.state.isOn == true,
                            onCheckedChange = onTogglePower,
                            enabled = currentLight.state.connectivity == ConnectivityStatus.ONLINE,
                        )
                    }
                }
            }

            if (currentLight.capabilities.canDim) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(HouseLightsSpacing.section),
                            verticalArrangement = Arrangement.spacedBy(HouseLightsSpacing.compact),
                        ) {
                            Text("Brightness: ${currentLight.state.brightnessPercent ?: 0}%")
                            Slider(
                                value = (currentLight.state.brightnessPercent ?: 0).toFloat(),
                                onValueChange = { value -> onBrightnessChange(value.toInt()) },
                                valueRange = 0f..100f,
                                enabled = currentLight.state.connectivity == ConnectivityStatus.ONLINE,
                                modifier = Modifier.semantics {
                                    contentDescription = "Brightness slider"
                                },
                            )
                        }
                    }
                }
            }

            if (currentLight.capabilities.canColorTemperature) {
                val minKelvin = currentLight.capabilities.minColorTemperatureKelvin ?: 2200
                val maxKelvin = currentLight.capabilities.maxColorTemperatureKelvin ?: 6500
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(HouseLightsSpacing.section),
                            verticalArrangement = Arrangement.spacedBy(HouseLightsSpacing.compact),
                        ) {
                            Text("Color temperature: ${currentLight.state.colorTemperatureKelvin ?: minKelvin}K")
                            Slider(
                                value = (currentLight.state.colorTemperatureKelvin ?: minKelvin).toFloat(),
                                onValueChange = { value -> onColorTemperatureChange(value.toInt()) },
                                valueRange = minKelvin.toFloat()..maxKelvin.toFloat(),
                                enabled = currentLight.state.connectivity == ConnectivityStatus.ONLINE,
                                modifier = Modifier.semantics {
                                    contentDescription = "Color temperature slider"
                                },
                            )
                        }
                    }
                }
            }

            if (currentLight.capabilities.canColor) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(HouseLightsSpacing.section),
                            verticalArrangement = Arrangement.spacedBy(HouseLightsSpacing.compact),
                        ) {
                            Text("Hue: ${(currentLight.state.hue ?: 0f).toInt()}°")
                            Slider(
                                value = currentLight.state.hue ?: 0f,
                                onValueChange = { value -> onColorChange(value, currentLight.state.saturation ?: 0.5f) },
                                valueRange = 0f..360f,
                                enabled = currentLight.state.connectivity == ConnectivityStatus.ONLINE,
                                modifier = Modifier.semantics {
                                    contentDescription = "Hue slider"
                                },
                            )
                            Text("Saturation: ${((currentLight.state.saturation ?: 0f) * 100).toInt()}%")
                            Slider(
                                value = currentLight.state.saturation ?: 0f,
                                onValueChange = { value -> onColorChange(currentLight.state.hue ?: 0f, value) },
                                valueRange = 0f..1f,
                                enabled = currentLight.state.connectivity == ConnectivityStatus.ONLINE,
                                modifier = Modifier.semantics {
                                    contentDescription = "Saturation slider"
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LightDetailScreenPreview() {
    HouseLightsTheme {
        LightDetailScreen(
            uiState = LightDetailUiState(
                isLoading = false,
                light = LightDevice(
                    id = "bedroom-strip",
                    structureId = "home-primary",
                    roomId = "room-bedroom",
                    name = "Bedroom Strip",
                    manufacturer = "HouseLights Demo",
                    model = "v1",
                    capabilities = LightCapabilities(
                        canOnOff = true,
                        canDim = true,
                        canColorTemperature = true,
                        canColor = true,
                        minColorTemperatureKelvin = 2200,
                        maxColorTemperatureKelvin = 6500,
                    ),
                    state = LightState(
                        isOn = true,
                        brightnessPercent = 55,
                        colorTemperatureKelvin = 3200,
                        hue = 210f,
                        saturation = 0.75f,
                        connectivity = ConnectivityStatus.ONLINE,
                    ),
                ),
            ),
            contentPadding = PaddingValues(),
            onTogglePower = {},
            onBrightnessChange = {},
            onColorTemperatureChange = {},
            onColorChange = { _, _ -> },
        )
    }
}
