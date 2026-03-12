// ABOUTME: Resolves the initial app destination by combining provider status, selection state, and structure availability.
// ABOUTME: Shows a minimal bootstrap screen while the app refreshes providers and determines whether onboarding is required.
package com.yikes.houselights.feature.bootstrap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.yikes.houselights.core.model.AppSettings
import com.yikes.houselights.core.model.HomeStructure
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class BootstrapDestination {
    Onboarding,
    Home,
}

data class BootstrapUiState(
    val isLoading: Boolean = true,
    val providerName: String = "HouseLights",
    val message: String = "Checking your provider and saved home selection.",
    val destination: BootstrapDestination? = null,
)

internal fun resolveBootstrapDestination(
    settings: AppSettings,
    selectedProviderStatus: ProviderStatus?,
    structures: List<HomeStructure>,
): BootstrapDestination? {
    if (selectedProviderStatus == null) {
        return null
    }

    val hasSelectedStructure = settings.selectedStructureId != null &&
        structures.any { structure -> structure.id == settings.selectedStructureId }

    return if (selectedProviderStatus.availability.isOperational && hasSelectedStructure) {
        BootstrapDestination.Home
    } else {
        BootstrapDestination.Onboarding
    }
}

@HiltViewModel
class BootstrapViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val providerStatusRepository: ProviderStatusRepository,
    private val structureRepository: StructureRepository,
) : ViewModel() {
    val uiState: StateFlow<BootstrapUiState> =
        combine(
            settingsRepository.settings,
            providerStatusRepository.providerStatuses,
            structureRepository.observeStructures(),
        ) { settings, statuses, structures ->
            val selectedProviderStatus = statuses.firstOrNull { status ->
                status.providerId == settings.selectedProvider
            }
            val destination = resolveBootstrapDestination(
                settings = settings,
                selectedProviderStatus = selectedProviderStatus,
                structures = structures,
            )

            BootstrapUiState(
                isLoading = destination == null,
                providerName = selectedProviderStatus?.displayName ?: "HouseLights",
                message = selectedProviderStatus?.availability?.statusMessage
                    ?: "Checking your provider and saved home selection.",
                destination = destination,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BootstrapUiState(),
        )

    init {
        viewModelScope.launch {
            providerStatusRepository.refreshStatuses()
            providerStatusRepository.initializeSelectedProvider()
            providerStatusRepository.refreshStatuses()
        }
    }
}

@Composable
fun BootstrapRoute(
    onNavigate: (BootstrapDestination) -> Unit,
    viewModel: BootstrapViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.destination) {
        uiState.destination?.let(onNavigate)
    }

    BootstrapScreen(uiState = uiState)
}

@Composable
fun BootstrapScreen(
    uiState: BootstrapUiState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(HouseLightsScreenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            space = 16.dp,
            alignment = Alignment.CenterVertically,
        ),
    ) {
        CircularProgressIndicator()
        Text(
            text = uiState.providerName,
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = uiState.message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
