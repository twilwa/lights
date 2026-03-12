// ABOUTME: Implements the settings screen for provider selection, structure selection, and debug-friendly actions.
// ABOUTME: Lets the user switch modes, refresh state, reconnect providers, and reset demo data without leaving the app.
package com.yikes.houselights.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.yikes.houselights.core.data.repository.LightRepository
import com.yikes.houselights.core.data.repository.ProviderStatus
import com.yikes.houselights.core.data.repository.ProviderStatusRepository
import com.yikes.houselights.core.data.repository.SettingsRepository
import com.yikes.houselights.core.data.repository.StructureRepository
import com.yikes.houselights.core.designsystem.HouseLightsSectionCard
import com.yikes.houselights.core.designsystem.HouseLightsSpacing
import com.yikes.houselights.core.designsystem.HouseLightsTheme
import com.yikes.houselights.core.model.AppSettings
import com.yikes.houselights.core.model.HomeStructure
import com.yikes.houselights.integration.provider.api.FAKE_PROVIDER_ID
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val providerStatuses: List<ProviderStatus> = emptyList(),
    val structures: List<HomeStructure> = emptyList(),
    val message: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val providerStatusRepository: ProviderStatusRepository,
    private val structureRepository: StructureRepository,
    private val lightRepository: LightRepository,
) : ViewModel() {
    private val transientMessage = MutableStateFlow<String?>(null)

    val uiState = combine(
        settingsRepository.settings,
        providerStatusRepository.providerStatuses,
        structureRepository.observeStructures(),
        transientMessage,
    ) { settings, statuses, structures, message ->
        SettingsUiState(
            settings = settings,
            providerStatuses = statuses,
            structures = structures,
            message = message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    init {
        viewModelScope.launch {
            providerStatusRepository.refreshStatuses()
        }
    }

    fun selectProvider(providerId: String) {
        viewModelScope.launch {
            settingsRepository.setSelectedProvider(providerId)
            providerStatusRepository.refreshStatuses()
            providerStatusRepository.initializeSelectedProvider()
                .onFailure { error -> transientMessage.value = error.message }
        }
    }

    fun selectStructure(structureId: String?) {
        viewModelScope.launch {
            settingsRepository.setSelectedStructure(structureId)
        }
    }

    fun setShowOfflineDevices(showOfflineDevices: Boolean) {
        viewModelScope.launch {
            settingsRepository.setShowOfflineDevices(showOfflineDevices)
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            lightRepository.refresh()
            providerStatusRepository.refreshStatuses()
            transientMessage.value = "Refresh requested."
        }
    }

    fun reconnectProvider() {
        viewModelScope.launch {
            providerStatusRepository.reconnectSelectedProvider()
                .onFailure { error -> transientMessage.value = error.message }
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            if (uiState.value.settings.selectedProvider == FAKE_PROVIDER_ID) {
                lightRepository.refresh()
                transientMessage.value = "Demo state reset."
            }
        }
    }
}

@Composable
fun SettingsRoute(
    contentPadding: PaddingValues,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        uiState = uiState,
        contentPadding = contentPadding,
        onSelectProvider = viewModel::selectProvider,
        onSelectStructure = viewModel::selectStructure,
        onSetShowOfflineDevices = viewModel::setShowOfflineDevices,
        onRefreshAll = viewModel::refreshAll,
        onReconnectProvider = viewModel::reconnectProvider,
        onResetDemoData = viewModel::resetDemoData,
    )
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    contentPadding: PaddingValues,
    onSelectProvider: (String) -> Unit,
    onSelectStructure: (String?) -> Unit,
    onSetShowOfflineDevices: (Boolean) -> Unit,
    onRefreshAll: () -> Unit,
    onReconnectProvider: () -> Unit,
    onResetDemoData: () -> Unit,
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
            HouseLightsSectionCard(title = "Providers") {
                uiState.providerStatuses.forEach { status ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        RowSetting(
                            title = status.displayName,
                            selected = uiState.settings.selectedProvider == status.providerId,
                            subtitle = status.availability.statusMessage,
                            onClick = { onSelectProvider(status.providerId) },
                        )
                    }
                }
            }
        }

        item {
            HouseLightsSectionCard(title = "Structures") {
                if (uiState.structures.isEmpty()) {
                    Text("No structures are available.")
                } else {
                    uiState.structures.forEach { structure ->
                        RowSetting(
                            title = structure.name,
                            selected = uiState.settings.selectedStructureId == structure.id,
                            subtitle = null,
                            onClick = { onSelectStructure(structure.id) },
                        )
                    }
                }
            }
        }

        item {
            HouseLightsSectionCard(title = "Preferences") {
                RowSetting(
                    title = "Show offline devices",
                    selected = uiState.settings.showOfflineDevices,
                    subtitle = "Keep offline or degraded lights visible in lists.",
                    onClick = { onSetShowOfflineDevices(!uiState.settings.showOfflineDevices) },
                )
            }
        }

        item {
            HouseLightsSectionCard(title = "Actions") {
                Button(onClick = onRefreshAll, modifier = Modifier.fillMaxWidth()) {
                    Text("Refresh")
                }
                Button(onClick = onReconnectProvider, modifier = Modifier.fillMaxWidth()) {
                    Text("Reconnect provider")
                }
                Button(onClick = onResetDemoData, modifier = Modifier.fillMaxWidth()) {
                    Text("Reset demo data")
                }
            }
        }

        uiState.message?.let { message ->
            item {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun RowSetting(
    title: String,
    selected: Boolean,
    subtitle: String?,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = HouseLightsSpacing.compact),
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(HouseLightsSpacing.compact),
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Column {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    HouseLightsTheme {
        SettingsScreen(
            uiState = SettingsUiState(
                settings = AppSettings(selectedStructureId = "home-primary", selectedProvider = FAKE_PROVIDER_ID),
                providerStatuses = emptyList(),
                structures = listOf(HomeStructure(id = "home-primary", name = "Primary Home")),
                message = "Demo state reset.",
            ),
            contentPadding = PaddingValues(),
            onSelectProvider = {},
            onSelectStructure = {},
            onSetShowOfflineDevices = {},
            onRefreshAll = {},
            onReconnectProvider = {},
            onResetDemoData = {},
        )
    }
}
