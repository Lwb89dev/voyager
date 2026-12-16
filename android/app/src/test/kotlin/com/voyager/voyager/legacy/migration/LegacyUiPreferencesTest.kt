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
}
