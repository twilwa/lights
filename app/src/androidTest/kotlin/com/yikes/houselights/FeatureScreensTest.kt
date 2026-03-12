// ABOUTME: Verifies that the main HouseLights Compose screens render the expected demo-mode controls.
// ABOUTME: Covers the onboarding and light-detail UI surfaces with lightweight instrumentation assertions.
package com.yikes.houselights

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.PaddingValues
import com.yikes.houselights.core.designsystem.HouseLightsTheme
import com.yikes.houselights.core.model.ConnectivityStatus
import com.yikes.houselights.core.model.HomeStructure
import com.yikes.houselights.core.model.LightCapabilities
import com.yikes.houselights.core.model.LightDevice
import com.yikes.houselights.core.model.LightState
import com.yikes.houselights.feature.lightdetail.LightDetailScreen
import com.yikes.houselights.feature.lightdetail.LightDetailUiState
import com.yikes.houselights.feature.onboarding.OnboardingScreen
import com.yikes.houselights.feature.onboarding.OnboardingUiState
import org.junit.Rule
import org.junit.Test

class FeatureScreensTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun onboardingScreenShowsOpenLightsAction() {
        composeRule.setContent {
            HouseLightsTheme {
                OnboardingScreen(
                    uiState = OnboardingUiState(
                        isLoading = false,
                        structures = listOf(HomeStructure(id = "home-primary", name = "Primary Home")),
                        readyForHome = true,
                    ),
                    onRefresh = {},
                    onRequestPermissions = {},
                    onContinueInDemoMode = {},
                    onOpenHome = {},
                )
            }
        }

        composeRule.onNodeWithText("Open lights").assertIsDisplayed()
        composeRule.onNodeWithText("Continue in demo mode").assertIsDisplayed()
    }

    @Test
    fun lightDetailScreenShowsCapabilityDrivenControls() {
        composeRule.setContent {
            HouseLightsTheme {
                LightDetailScreen(
                    uiState = LightDetailUiState(
                        isLoading = false,
                        light = LightDevice(
                            id = "bedroom-strip",
                            structureId = "home-primary",
                            roomId = "room-bedroom",
                            name = "Bedroom Strip",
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
                                saturation = 0.7f,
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

        composeRule.onNodeWithText("Brightness: 55%").assertIsDisplayed()
        composeRule.onNodeWithText("Color temperature: 3200K").assertIsDisplayed()
        composeRule.onNodeWithText("Saturation: 70%").assertIsDisplayed()
    }
}
