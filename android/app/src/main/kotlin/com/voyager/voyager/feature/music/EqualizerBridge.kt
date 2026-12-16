package com.voyager.voyager.feature.music

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class EqualizerSettings(
    val enabled: Boolean = false,
    val preset: EqualizerPreset = EqualizerPreset.FLAT,
    val gains: List<Double>? = null,
)

object EqualizerBridge {
    data class Capabilities(val frequencies: List<Double>, val minimumDb: Double, val maximumDb: Double)
    private val _capabilities = MutableStateFlow<Capabilities?>(null)
    val capabilities: StateFlow<Capabilities?> = _capabilities
    fun publishCapabilities(value: Capabilities?) { _capabilities.value = value }
    private val _settings = MutableStateFlow(EqualizerSettings())
    val settings: StateFlow<EqualizerSettings> = _settings

    fun update(settings: EqualizerSettings) {
        _settings.value = settings
    }
}
