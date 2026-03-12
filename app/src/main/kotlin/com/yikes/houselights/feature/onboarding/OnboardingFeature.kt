// ABOUTME: Implements the onboarding and provider bootstrap flow for HouseLights.
// ABOUTME: Lets users recover from missing real-provider setup and continue into demo mode when needed.
package com.yikes.houselights.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.yikes.houselights.core.data.repository.ProviderStatus
import com.yikes.houselights.core.data.repository.ProviderStatusRepository
import com.yikes.houselights.core.data.repository.SettingsRepository
import com.yikes.houselights.core.data.repository.StructureRepository
import com.yikes.houselights.core.designsystem.HouseLightsScreenPadding
import com.yikes.houselights.core.designsystem.HouseLightsSectionCard
import com.yikes.houselights.core.designsystem.HouseLightsSpacing
import com.yikes.houselights.core.designsystem.HouseLightsTheme
import com.yikes.houselights.core.model.HomeStructure
import com.yikes.houselights.integration.provider.api.FAKE_PROVIDER_ID
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val isLoading: Boolean = true,
    val selectedProvider: String = FAKE_PROVIDER_ID,
    val providerStatuses: List<ProviderStatus> = emptyList(),
    val structures: List<HomeStructure> = emptyList(),
    val message: String? = null,
    val readyForHome: Boolean = false,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val providerStatusRepository: ProviderStatusRepository,
    private val structureRepository: StructureRepository,
) : ViewModel() {
    private val transientMessage = MutableStateFlow<String?>(null)

    val uiState = combine(
        settingsRepository.settings,
        providerStatusRepository.providerStatuses,
        structureRepository.observeStructures(),
        transientMessage,
    ) { settings, statuses, structures, message ->
        val selectedStatus = statuses.firstOrNull { status ->
            status.providerId == settings.selectedProvider
        }
        val readyForHome = when {
            settings.selectedProvider == FAKE_PROVIDER_ID -> structures.isNotEmpty()
            selectedStatus?.availability?.isOperational == true -> structures.isNotEmpty()
            else -> false
        }

        OnboardingUiState(
            isLoading = statuses.isEmpty(),
            selectedProvider = settings.selectedProvider,
            providerStatuses = statuses,
            structures = structures,
            message = message ?: selectedStatus?.availability?.statusMessage,
            readyForHome = readyForHome,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OnboardingUiState(),
    )

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            transientMessage.value = null
            providerStatusRepository.refreshStatuses()
            providerStatusRepository.initializeSelectedProvider()
                .onFailure { error -> transientMessage.value = error.message }
        }
    }

    fun continueInDemoMode() {
        viewModelScope.launch {
            settingsRepository.setSelectedProvider(FAKE_PROVIDER_ID)
            transientMessage.value = null
            providerStatusRepository.refreshStatuses()
            providerStatusRepository.initializeSelectedProvider()
        }
    }

    fun requestPermissions() {
        viewModelScope.launch {
            providerStatusRepository.requestPermissionsForSelectedProvider()
                .onFailure { error -> transientMessage.value = error.message }
            providerStatusRepository.refreshStatuses()
            providerStatusRepository.initializeSelectedProvider()
                .onFailure { error -> transientMessage.value = error.message }
        }
    }
}

@Composable
fun OnboardingRoute(
    onOpenHome: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    OnboardingScreen(
        uiState = uiState,
        onRefresh = viewModel::refresh,
        onRequestPermissions = viewModel::requestPermissions,
        onContinueInDemoMode = viewModel::continueInDemoMode,
        onOpenHome = onOpenHome,
    )
}

@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    onRefresh: () -> Unit,
    onRequestPermissions: () -> Unit,
    onContinueInDemoMode: () -> Unit,
    onOpenHome: () -> Unit,
) {
    LazyColumn(
        contentPadding = HouseLightsScreenPadding,
        verticalArrangement = Arrangement.spacedBy(HouseLightsSpacing.section),
    ) {
        item {
            Text(
                text = "Control lights without binding the UI to any single provider.",
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        item {
            HouseLightsSectionCard(title = "Provider Status") {
                if (uiState.isLoading) {
                    CircularProgressIndicator()
                } else {
                    uiState.providerStatuses.forEach { status ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (status.providerId == uiState.selectedProvider) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                            ),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(HouseLightsSpacing.item),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = status.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = status.availability.statusMessage
                                        ?: if (status.availability.isOperational) {
                                            "Ready"
                                        } else {
                                            "Setup required"
                                        },
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            HouseLightsSectionCard(title = "Available Structures") {
                if (uiState.structures.isEmpty()) {
                    Text(
                        text = "No structures are available yet. Demo mode will populate a sample home automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text(
                        text = uiState.structures.joinToString { structure -> structure.name },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        uiState.message?.let { message ->
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                ) {
                    Text(
                        text = message,
                        modifier = Modifier.padding(HouseLightsSpacing.item),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(HouseLightsSpacing.compact),
            ) {
                Button(
                    onClick = onOpenHome,
                    enabled = uiState.readyForHome,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open lights")
                }

                OutlinedButton(
                    onClick = onContinueInDemoMode,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Continue in demo mode")
                }

                OutlinedButton(
                    onClick = onRequestPermissions,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Request provider permissions")
                }

                OutlinedButton(
                    onClick = onRefresh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Refresh provider status")
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingScreenPreview() {
    HouseLightsTheme {
        OnboardingScreen(
            uiState = OnboardingUiState(
                isLoading = false,
                providerStatuses = emptyList(),
                structures = listOf(HomeStructure(id = "home-primary", name = "Primary Home")),
                message = "Google Home setup is not configured in this workspace.",
                readyForHome = true,
            ),
            onRefresh = {},
            onRequestPermissions = {},
            onContinueInDemoMode = {},
            onOpenHome = {},
        )
    }
}
