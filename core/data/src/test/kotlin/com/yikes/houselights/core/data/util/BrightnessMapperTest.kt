// ABOUTME: Verifies brightness conversion behavior between UI percentages and provider-specific device levels.
// ABOUTME: Locks down clamping and rounding so the app never exposes raw provider scales in the UI.
package com.yikes.houselights.core.data.util

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BrightnessMapperTest {
    @Test
    fun `percentToProviderLevel maps zero to zero`() {
        assertThat(BrightnessMapper.percentToProviderLevel(0)).isEqualTo(0)
    }

    @Test
    fun `percentToProviderLevel clamps values into provider range`() {
        assertThat(BrightnessMapper.percentToProviderLevel(-10)).isEqualTo(0)
        assertThat(BrightnessMapper.percentToProviderLevel(1)).isEqualTo(2)
        assertThat(BrightnessMapper.percentToProviderLevel(100)).isEqualTo(254)
        assertThat(BrightnessMapper.percentToProviderLevel(120)).isEqualTo(254)
    }

    @Test
    fun `providerLevelToPercent maps provider values into UI range`() {
        assertThat(BrightnessMapper.providerLevelToPercent(0)).isEqualTo(0)
        assertThat(BrightnessMapper.providerLevelToPercent(1)).isEqualTo(1)
        assertThat(BrightnessMapper.providerLevelToPercent(127)).isEqualTo(50)
        assertThat(BrightnessMapper.providerLevelToPercent(254)).isEqualTo(100)
        assertThat(BrightnessMapper.providerLevelToPercent(400)).isEqualTo(100)
    }
}
