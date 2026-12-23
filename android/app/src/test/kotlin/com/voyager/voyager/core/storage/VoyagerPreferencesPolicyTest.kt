package com.voyager.voyager.core.storage

import app.roadstr.feature.navigation.NativeSpeedometerStyle
import app.roadstr.feature.settings.NativeSettingsInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoyagerPreferencesPolicyTest {
    @Test
    fun freshInstallLeavesSystemBrightnessUntouched() {
        val seeded = VoyagerInitialSettingsPolicy.seedIfNeeded(
            current = NativeSettingsInput(),
            country = "IT",
            hasImperial = false,
            hasSpeedometer = false,
            hasMinBrightness = false,
            brightnessDefaultApplied = false,
        )!!
        assertFalse(seeded.imperialUnits)
        assertEquals(NativeSpeedometerStyle.Minimal, seeded.speedometerStyle)
        assertEquals(0.0, seeded.minimumBrightness, 0.0)
    }

    @Test
    fun freshUsInstallSeedsImperialAndBrightnessOff() {
        val seeded = VoyagerInitialSettingsPolicy.seedIfNeeded(
            current = NativeSettingsInput(),
            country = "US",
            hasImperial = false,
            hasSpeedometer = false,
            hasMinBrightness = false,
            brightnessDefaultApplied = false,
        )!!
        assertTrue(seeded.imperialUnits)
        assertEquals(0.0, seeded.minimumBrightness, 0.0)
    }

    @Test
    fun upgradeResetsAccidentalRoadstrDefaultBrightnessOnce() {
        val seeded = VoyagerInitialSettingsPolicy.seedIfNeeded(
            current = NativeSettingsInput(
                speedometerStyle = NativeSpeedometerStyle.Minimal,
                minimumBrightness = NativeSettingsInput.DEFAULT_MINIMUM_BRIGHTNESS,
            ),
            country = "IT",
            hasImperial = true,
            hasSpeedometer = true,
            hasMinBrightness = true,
            brightnessDefaultApplied = false,
        )!!
        assertEquals(0.0, seeded.minimumBrightness, 0.0)
    }

    @Test
    fun upgradePreservesCustomNonDefaultBrightness() {
        val seeded = VoyagerInitialSettingsPolicy.seedIfNeeded(
            current = NativeSettingsInput(
                speedometerStyle = NativeSpeedometerStyle.Minimal,
                minimumBrightness = 0.35,
            ),
            country = "IT",
            hasImperial = true,
            hasSpeedometer = true,
            hasMinBrightness = true,
            brightnessDefaultApplied = false,
        )
        assertNull(seeded)
    }

    @Test
    fun explicitUserBrightnessChoiceIsPreservedAfterMigration() {
        val seeded = VoyagerInitialSettingsPolicy.seedIfNeeded(
            current = NativeSettingsInput(
                speedometerStyle = NativeSpeedometerStyle.Minimal,
                minimumBrightness = NativeSettingsInput.DEFAULT_MINIMUM_BRIGHTNESS,
            ),
            country = "IT",
            hasImperial = true,
            hasSpeedometer = true,
            hasMinBrightness = true,
            brightnessDefaultApplied = true,
        )
        assertNull(seeded)
    }
}
