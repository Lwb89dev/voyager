package com.voyager.voyager.legacy.migration

import org.junit.Assert.*
import org.junit.Test

class LegacyUiPreferencesTest {
    @Test fun mapsUnitsThemeAndVehicleStylesWithoutCopyingOtherHiveData() {
        val mapped = LegacyUiPreferences.map(mapOf("imperialUnits" to true, "themeId" to 2,
            "speedometerStyle" to "minimal", "movementCursorStyle" to "suv", "showAltitude" to true,
            "nostrPrivateKey" to "synthetic-unrelated-value"))
        assertEquals(true, mapped["imperial"])
        assertEquals(2, mapped["theme"])
        assertEquals("minimal", mapped["speedometer"])
        assertEquals("suv", mapped["cursor_style"])
        assertFalse(mapped.containsKey("nostrPrivateKey"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun malformedBooleanIsRejected() { LegacyUiPreferences.map(mapOf("imperialUnits" to "true")) }

    @Test(expected = IllegalArgumentException::class)
    fun arbitraryRendererIsRejected() { LegacyUiPreferences.map(mapOf("mapEngine" to "untrusted")) }

    @Test fun partialServerDraftAndFolderChoicesSurviveImport() {
        val result = VoyagerLegacySnapshotMapper.map(mapOf("voyager_navidrome_endpoint" to "unfinished",
            "voyager_music_folders" to listOf("/storage/emulated/0/Music/", "/storage/emulated/0/Music"),
            "voyager_light_theme" to true, "voyager_chrome_collapsed" to true))
        assertEquals("unfinished", result.musicBackends[0].endpoint)
        assertEquals(listOf("/storage/emulated/0/Music"), result.musicFolders)
        assertTrue(result.lightTheme)
        assertTrue(result.chromeCollapsed)
    }

    @Test(expected = IllegalArgumentException::class)
    fun parentTraversalInImportedFolderIsRejected() {
        VoyagerLegacySnapshotMapper.map(mapOf("voyager_music_folders" to listOf("/storage/emulated/0/../../data")))
    }

    @Test fun preservesVoiceDisplayAndMapPreferencesUsingNativeStorageTypes() {
        val snapshot = VoyagerLegacySnapshotMapper.map(mapOf(
            "kokoroVoiceGender" to "f", "kokoroSpeedStage" to 5L, "kokoroVolume" to 0.65,
            "movementCursorColor" to "blue", "searchEngine" to "ddg", "language" to "it",
            "minBrightness" to 0.25, "autoCenterOnLaunch" to false, "showCrosswalks" to true,
            "showTrafficLights" to true, "keepScreenOn" to false, "keepScreenOnAlways" to true,
            "avoidUnpavedRoads" to true,
        ))
        assertTrue(snapshot.unsupportedData.isEmpty())
        assertEquals(mapOf(
            "voice_gender" to "f", "voice_speed_stage" to 5, "voice_volume" to 0.65f,
            "cursor_color" to "blue", "search_engine" to "ddg", "language" to "it",
            "min_brightness" to 0.25f, "auto_center" to false, "show_crosswalks" to true,
            "show_traffic_lights" to true, "keep_screen_on" to false, "keep_screen_on_always" to true,
            "avoid_unpaved" to true,
        ), snapshot.nativePreferences)
    }

    @Test fun retiredSearchProvidersDoNotBlockTheRestOfTheImport() {
        for (engine in listOf("google", "startpage")) {
            val result = LegacyUiPreferences.map(mapOf("searchEngine" to engine, "showAltitude" to true))
            assertEquals("qwant", result["search_engine"])
            assertEquals(true, result["show_altitude"])
        }
    }

    @Test fun rejectsInvalidNativePreferenceRangesAndTypes() {
        listOf(
            "kokoroVoiceGender" to "invalid", "kokoroSpeedStage" to 2.5, "kokoroSpeedStage" to 6,
            "kokoroVolume" to 0.19, "minBrightness" to Double.NaN, "minBrightness" to 1.01,
            "movementCursorColor" to "invalid", "showTrafficLights" to 1, "language" to "invalid",
        ).forEach { entry ->
            assertThrows(IllegalArgumentException::class.java) { LegacyUiPreferences.map(mapOf(entry)) }
        }
    }
}
