package com.voyager.voyager.legacy.migration

import app.roadstr.feature.performance.NativePerformanceProfile

/** Explicit non-secret Hive keys accepted by the current UI preferences owner. */
internal object LegacyUiPreferences {
    fun map(values: Map<String, Any?>): Map<String, Any> = buildMap {
        val booleans = mapOf("imperialUnits" to "imperial", "autoDark" to "auto_dark",
            "darkMapEnabled" to "dark_map", "showAltitude" to "show_altitude", "voiceEnabled" to "voice_enabled",
            "favoritesSyncAutoEnabled" to "favorites_sync_auto")
        booleans.forEach { (legacy, native) -> values[legacy]?.let {
            require(it is Boolean) { "Invalid map preference: $legacy" }; put(native, it)
        } }
        values["themeId"]?.let {
            require(it is Number && it.toDouble() == it.toInt().toDouble() && it.toInt() in 0..7) { "Invalid theme preference" }
            put("theme", it.toInt())
        }
        fun choice(legacy: String, native: String, choices: Set<String>) {
            values[legacy]?.let { require(it is String && it in choices) { "Invalid map preference: $legacy" }; put(native, it) }
        }
        choice("speedometerStyle", "speedometer", setOf("classic", "digital", "analog", "sport", "minimal"))
        choice("movementCursorStyle", "cursor_style", setOf("arrow", "formula1", "suv", "racing", "electric", "city", "classic500"))
        values["mapEngine"]?.let {
            require(it is String && it in setOf("osm", "maplibre")) { "Invalid map engine" }
            put("performance_profile", (if (it == "maplibre") NativePerformanceProfile.Default else NativePerformanceProfile.Balanced).storageValue)
        }
    }
}
