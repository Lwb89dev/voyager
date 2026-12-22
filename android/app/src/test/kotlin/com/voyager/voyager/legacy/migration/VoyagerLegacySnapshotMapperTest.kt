package com.voyager.voyager.legacy.migration

import com.voyager.voyager.feature.music.EqualizerPreset
import com.voyager.voyager.feature.music.MusicBackend
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoyagerLegacySnapshotMapperTest {
    @Test
    fun mapsRealVoyagerFixtureIntoNativeStores() {
        val values = LegacyHiveReader().read(fixture(), ByteArray(32) { it.toByte() })

        val snapshot = VoyagerLegacySnapshotMapper.map(values)

        assertEquals(MusicBackend.NAVIDROME, snapshot.music.backend)
        assertEquals("http://192.168.1.20:4533", snapshot.music.endpoint)
        assertEquals("driver", snapshot.music.username)
        assertEquals("not-a-real-password", snapshot.music.password)
        assertEquals("Fixture show", snapshot.podcasts.single().title)
        assertEquals(true, snapshot.equalizer.enabled)
        assertEquals(EqualizerPreset.CUSTOM, snapshot.equalizer.preset)
        assertEquals(listOf(1.5, -2.0, 0.25, 0.0, 3.0), snapshot.equalizer.gains)
        assertEquals(false, snapshot.nightDimming)
        assertEquals(true, snapshot.remapVolume)
        assertEquals(true, snapshot.onboardingCompleted)
        assertEquals(listOf("/storage/emulated/0/Music"), snapshot.musicFolders)
        assertTrue("roadstr:profile_pending" in snapshot.unsupportedData)
    }

    @Test
    fun secondConfiguredBackendIsRetainedAlongsideTheActiveOne() {
        val snapshot = VoyagerLegacySnapshotMapper.map(
            mapOf(
                "voyager_navidrome_endpoint" to "https://nav.example.com",
                "voyager_navidrome_username" to "user",
                "voyager_navidrome_password" to "secret",
                "voyager_jellyfin_endpoint" to "https://jelly.example.com",
                "voyager_jellyfin_api_key" to "key",
                "voyager_jellyfin_user_id" to "id",
            ),
        )

        assertEquals(MusicBackend.NAVIDROME, snapshot.music.backend)
        assertEquals(2, snapshot.musicBackends.size)
        assertEquals("https://jelly.example.com", snapshot.musicBackends[1].endpoint)
        assertTrue("music:secondary_backend" !in snapshot.unsupportedData)
    }

    @Test
    fun importsFlutterPlacesInOrderWithoutReportingRecognizedKeys() {
        val history = (1..5).map { """{"label":"Stop $it","lat":$it,"lon":-3.5}""" }
        val snapshot = VoyagerLegacySnapshotMapper.map(mapOf(
            "searchHistory" to history,
            "parking_position" to """{"lat":41.9,"lon":12.5,"ts":1234567890123}""",
            "themeId" to 1,
            "favorites" to emptyList<String>(),
            "voyager_vosk_model_path" to null,
        ))
        assertTrue(snapshot.unsupportedData.isEmpty())
        assertEquals((1..5).map { "Stop $it" }, snapshot.searchHistory.map { it.label })
        assertEquals(-3.5, snapshot.searchHistory.first().longitude, 0.0)
        val parking = requireNotNull(snapshot.parking)
        assertEquals(41.9, parking.point.latitude, 0.0)
        assertEquals(12.5, parking.point.longitude, 0.0)
        assertEquals(1234567890123L, parking.savedAtEpochMillis)
        assertTrue("Stop 1" !in snapshot.toString())
    }

    @Test
    fun malformedLocationsAndOverflowAreReportedWithoutExposingUserInput() {
        val valid = (1..6).map { """{"label":"Stop $it","lat":$it,"lon":0}""" }
        val snapshot = VoyagerLegacySnapshotMapper.map(mapOf(
            "searchHistory" to listOf("invalid", """{"label":"invalid","lat":91,"lon":0}""") + valid,
            "parking_position" to """{"lat":0,"lon":181}""",
            "voyager_unrecognized_personal_label" to "ignored",
            "voyager_vosk_model_path" to "/untrusted/path",
        ))
        assertEquals((1..5).map { "Stop $it" }, snapshot.searchHistory.map { it.label })
        assertEquals(null, snapshot.parking)
        assertEquals(setOf("roadstr:search_history_partial", "roadstr:parking_invalid",
            "voyager:other_settings", "voyager:model_path"), snapshot.unsupportedData)
    }

    private fun fixture(): ByteArray = requireNotNull(
        javaClass.getResourceAsStream("/legacy/settings.hive"),
    ).use { it.readBytes() }
}
