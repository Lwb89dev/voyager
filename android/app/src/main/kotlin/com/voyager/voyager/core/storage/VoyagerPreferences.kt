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
        // Same seed-once rule as Flutter: region selects units, and Voyager defaults to Minimal speedometer.
        val seedImperial = !roadstr.contains("imperial")
        val seedSpeedometer = !roadstr.contains("speedometer")
        if (seedImperial || seedSpeedometer) {
            val current = native.load()
            native.save(
                current.copy(
                    imperialUnits = if (seedImperial) app.resources.configuration.locales[0].country == "US" else current.imperialUnits,
                    speedometerStyle = if (seedSpeedometer) NativeSpeedometerStyle.Minimal else current.speedometerStyle,
                ),
            )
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
}
