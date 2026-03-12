// ABOUTME: Tests the fake smart-home provider used for demo mode, previews, and integration-style app flows.
// ABOUTME: Verifies command handling, capability enforcement, and demo reset behavior against real provider logic.
package com.yikes.houselights.integration.provider.fake

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.yikes.houselights.core.model.CommandResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FakeSmartHomeProviderTest {
    @Test
    fun `turnOn updates light state`() = runTest {
        val provider = FakeSmartHomeProvider(
            config = FakeProviderConfig(
                commandDelayMs = 0L,
                enableConnectivitySimulation = false,
            ),
        )

        provider.turnOn("bedside-lamp")

        provider.observeLight("bedside-lamp").test {
            val light = awaitItem()
            assertThat(light?.state?.isOn).isTrue()
            assertThat(light?.state?.brightnessPercent).isEqualTo(100)
        }
    }

    @Test
    fun `unsupported command returns failure`() = runTest {
        val provider = FakeSmartHomeProvider(
            config = FakeProviderConfig(
                commandDelayMs = 0L,
                enableConnectivitySimulation = false,
            ),
        )

        val result = provider.setColor("hallway-lamp", hue = 45f, saturation = 0.5f)

        assertThat(result).isInstanceOf(CommandResult.Failure::class.java)
    }

    @Test
    fun `refresh with no target resets demo state`() = runTest {
        val provider = FakeSmartHomeProvider(
            config = FakeProviderConfig(
                commandDelayMs = 0L,
                enableConnectivitySimulation = false,
            ),
        )

        provider.turnOff("living-main")
        provider.refresh()

        provider.observeLight("living-main").test {
            val light = awaitItem()
            assertThat(light?.state?.isOn).isTrue()
            assertThat(light?.state?.brightnessPercent).isEqualTo(72)
        }
    }
}
