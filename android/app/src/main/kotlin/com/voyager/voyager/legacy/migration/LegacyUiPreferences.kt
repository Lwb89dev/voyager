package com.voyager.voyager.legacy.migration

import app.roadstr.feature.performance.NativePerformanceProfile
import app.roadstr.feature.settings.NativeSettingsCursorColor
import app.roadstr.feature.settings.NativeSettingsCursorStyle
import app.roadstr.feature.settings.NativeSettingsPresenter
import app.roadstr.feature.settings.NativeSettingsSearchEngine
import app.roadstr.feature.settings.NativeSettingsVoiceGender

/** Explicit non-secret Hive keys accepted by the current UI preferences owner. */
internal object LegacyUiPreferences {
    private val booleans = mapOf(
        "imperialUnits" to "imperial",
        "autoDark" to "auto_dark",
        "darkMapEnabled" to "dark_map",
        "showAltitude" to "show_altitude",
        "voiceEnabled" to "voice_enabled",
        "favoritesSyncAutoEnabled" to "favorites_sync_auto",
        "autoCenterOnLaunch" to "auto_center",
        "keepScreenOn" to "keep_screen_on",
        "keepScreenOnAlways" to "keep_screen_on_always",
        "showCrosswalks" to "show_crosswalks",
        "showTrafficLights" to "show_traffic_lights",
        "avoidUnpavedRoads" to "avoid_unpaved",
    )
    private val choices = mapOf(
        "speedometerStyle" to ("speedometer" to setOf("classic", "digital", "analog", "sport", "minimal")),
        "movementCursorStyle" to ("cursor_style" to NativeSettingsCursorStyle.entries.map { it.storageValue }),
        "movementCursorColor" to ("cursor_color" to NativeSettingsCursorColor.entries.map { it.storageValue }),
        "kokoroVoiceGender" to ("voice_gender" to NativeSettingsVoiceGender.entries.map { it.storageValue }),
        "language" to ("language" to NativeSettingsPresenter.SUPPORTED_LANGUAGE_CODES),
    )
    val supportedKeys = booleans.keys + choices.keys +
        setOf("themeId", "mapEngine", "searchEngine", "kokoroSpeedStage", "kokoroVolume", "minBrightness")

    fun map(values: Map<String, Any?>): Map<String, Any> = buildMap {
        booleans.forEach { (legacy, native) ->
            values[legacy]?.let {
                require(it is Boolean) { "Invalid map preference: $legacy" }
                put(native, it)
            }
        }
        choices.forEach { (legacy, choice) ->
            val (native, options) = choice
            values[legacy]?.let {
                require(it is String && it in options) { "Invalid map preference: $legacy" }
                put(native, it)
            }
        }
        values["searchEngine"]?.let {
            require(it is String) { "Invalid search engine" }
            // Flutter also offered retired providers. Use the same fallback as native settings.
            put("search_engine", NativeSettingsSearchEngine.fromStorage(it).storageValue)
        }
        fun integer(legacy: String, native: String, range: IntRange) {
            values[legacy]?.let {
                require(it is Number && it.toDouble() == it.toInt().toDouble() && it.toInt() in range) {
                    "Invalid map preference: $legacy"
                }
                put(native, it.toInt())
            }
        }
        fun fraction(legacy: String, native: String, minimum: Double) {
            values[legacy]?.let {
                require(it is Number && it.toDouble() in minimum..1.0) { "Invalid map preference: $legacy" }
                put(native, it.toFloat())
            }
        }
        integer("themeId", "theme", 0..7)
        integer("kokoroSpeedStage", "voice_speed_stage", NativeSettingsPresenter.VOICE_SPEED_STAGES.indices)
        fraction("kokoroVolume", "voice_volume", 0.2)
        fraction("minBrightness", "min_brightness", 0.0)
        values["mapEngine"]?.let {
            require(it is String && it in setOf("osm", "maplibre")) { "Invalid map engine" }
            put("performance_profile", (if (it == "maplibre") NativePerformanceProfile.Default else NativePerformanceProfile.Balanced).storageValue)
        }
    }
}
