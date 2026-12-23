package com.voyager.voyager.core.storage

import android.content.Context
import android.content.SharedPreferences
import app.roadstr.feature.navigation.NativeSpeedometerStyle
import app.roadstr.feature.settings.NativeSettingsInput
import app.roadstr.roadtest.NativeLiveStoreNames
import app.roadstr.roadtest.NativeRoadTestUiPreferences
import java.io.Closeable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class VoyagerPreferencesState(
    val lightTheme: Boolean = false,
    val native: NativeSettingsInput = NativeSettingsInput(),
)

internal object VoyagerInitialSettingsPolicy {
    fun seedIfNeeded(
        current: NativeSettingsInput,
        country: String,
        hasImperial: Boolean,
        hasSpeedometer: Boolean,
        hasMinBrightness: Boolean,
        brightnessDefaultApplied: Boolean,
    ): NativeSettingsInput? {
        val seedImperial = !hasImperial
        val seedSpeedometer = !hasSpeedometer
        val seedBrightness = !hasMinBrightness ||
            (!brightnessDefaultApplied &&
                current.minimumBrightness == NativeSettingsInput.DEFAULT_MINIMUM_BRIGHTNESS)
        if (!seedImperial && !seedSpeedometer && !seedBrightness) return null
        return current.copy(
            imperialUnits = if (seedImperial) country == "US" else current.imperialUnits,
            speedometerStyle = if (seedSpeedometer) NativeSpeedometerStyle.Minimal else current.speedometerStyle,
            minimumBrightness = if (seedBrightness) 0.0 else current.minimumBrightness,
        )
    }
}

/** Non-secret Voyager preferences; map settings retain Roadstr's single owner. */
class VoyagerPreferences(context: Context) : Closeable {
    private val app = context.applicationContext
    private val host = app.getSharedPreferences("voyager_automotive", Context.MODE_PRIVATE)
    private val roadstr = app.getSharedPreferences("live_ui_preferences", Context.MODE_PRIVATE)
    private val native = NativeRoadTestUiPreferences(app, NativeLiveStoreNames(NativeLiveStoreNames.LIVE))
    private val _state = MutableStateFlow(read())
    val state: StateFlow<VoyagerPreferencesState> = _state
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> _state.value = read() }

    init {
        // Same seed-once rule as Flutter: region selects units, Voyager defaults to Minimal
        // speedometer, and leaves system screen brightness untouched unless explicitly changed.
        val brightnessDefaultApplied = host.getBoolean(KEY_BRIGHTNESS_DEFAULT_OFF, false)
        val seeded = VoyagerInitialSettingsPolicy.seedIfNeeded(
            current = native.load(),
            country = app.resources.configuration.locales[0].country,
            hasImperial = roadstr.contains("imperial"),
            hasSpeedometer = roadstr.contains("speedometer"),
            hasMinBrightness = roadstr.contains("min_brightness"),
            brightnessDefaultApplied = brightnessDefaultApplied,
        )
        if (seeded != null) native.save(seeded)
        if (!brightnessDefaultApplied) {
            host.edit().putBoolean(KEY_BRIGHTNESS_DEFAULT_OFF, true).apply()
        }
        host.registerOnSharedPreferenceChangeListener(listener)
        roadstr.registerOnSharedPreferenceChangeListener(listener)
        _state.value = read()
    }

    private fun read() = VoyagerPreferencesState(host.getBoolean("light_theme", false), native.load())
    fun setLightTheme(value: Boolean) { host.edit().putBoolean("light_theme", value).apply() }
    fun updateNative(change: (NativeSettingsInput) -> NativeSettingsInput) { native.save(change(native.load())) }
    override fun close() {
        host.unregisterOnSharedPreferenceChangeListener(listener)
        roadstr.unregisterOnSharedPreferenceChangeListener(listener)
    }

    companion object {
        private const val KEY_BRIGHTNESS_DEFAULT_OFF = "voyager_brightness_default_off_v1"
    }
}
