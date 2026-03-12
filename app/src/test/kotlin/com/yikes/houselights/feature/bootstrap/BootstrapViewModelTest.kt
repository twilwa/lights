// ABOUTME: Tests the bootstrap route-selection logic that decides whether HouseLights opens onboarding or home.
// ABOUTME: Verifies the decision stays tied to provider readiness and a valid saved structure selection.
package com.yikes.houselights.feature.bootstrap

import com.google.common.truth.Truth.assertThat
import com.yikes.houselights.core.data.repository.ProviderStatus
import com.yikes.houselights.core.model.AppSettings
import com.yikes.houselights.core.model.HomeStructure
import com.yikes.houselights.integration.provider.api.ProviderAvailability
import org.junit.Test

class BootstrapViewModelTest {
    @Test
    fun `returns home when provider is operational and selected structure exists`() {
        val destination = resolveBootstrapDestination(
            settings = AppSettings(
                selectedProvider = "fake",
                selectedStructureId = "structure-1",
            ),
            selectedProviderStatus = readyProviderStatus(),
            structures = listOf(HomeStructure(id = "structure-1", name = "Main Home")),
        )

        assertThat(destination).isEqualTo(BootstrapDestination.Home)
    }

    @Test
    fun `returns onboarding when selected structure is missing`() {
        val destination = resolveBootstrapDestination(
            settings = AppSettings(
                selectedProvider = "fake",
                selectedStructureId = "missing-structure",
            ),
            selectedProviderStatus = readyProviderStatus(),
            structures = listOf(HomeStructure(id = "structure-1", name = "Main Home")),
        )

        assertThat(destination).isEqualTo(BootstrapDestination.Onboarding)
    }

    @Test
    fun `returns onboarding when provider is not operational`() {
        val destination = resolveBootstrapDestination(
            settings = AppSettings(
                selectedProvider = "google_home",
                selectedStructureId = "structure-1",
            ),
            selectedProviderStatus = ProviderStatus(
                providerId = "google_home",
                displayName = "Google Home",
                availability = ProviderAvailability(
                    providerId = "google_home",
                    displayName = "Google Home",
                    isConfigured = false,
                    isOperational = false,
                    statusMessage = "SDK missing",
                ),
            ),
            structures = listOf(HomeStructure(id = "structure-1", name = "Main Home")),
        )

        assertThat(destination).isEqualTo(BootstrapDestination.Onboarding)
    }

    private fun readyProviderStatus(): ProviderStatus =
        ProviderStatus(
            providerId = "fake",
            displayName = "Fake provider",
            availability = ProviderAvailability(
                providerId = "fake",
                displayName = "Fake provider",
                isConfigured = true,
                isOperational = true,
            ),
        )
}
