package com.voyager.voyager.feature.music

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class MusicConfigurationCodecTest {
    private val nav = MusicConfiguration(MusicBackend.NAVIDROME, "http://192.168.1.2:4533", "fixture", "test-password")
    private val jelly = MusicConfiguration(MusicBackend.JELLYFIN, "http://192.168.1.3:8096", password = "test-token", userId = "fixture")

    @Test fun bothBackendsSurviveSavingAndPriorityMatchesFlutter() {
        val saved = MusicConfigurationCodec.update(MusicConfigurationCodec.update(JSONObject(), nav), jelly)
        assertEquals(nav, MusicConfigurationCodec.active(saved))
        assertEquals(jelly, MusicConfigurationCodec.backend(saved, MusicBackend.JELLYFIN))
        val cleared = MusicConfigurationCodec.update(saved, nav.copy(endpoint = ""))
        assertEquals(jelly, MusicConfigurationCodec.active(cleared))
        assertEquals("test-password", MusicConfigurationCodec.backend(cleared, MusicBackend.NAVIDROME).password)
    }

    @Test fun legacyActiveConfigurationSurvivesFirstSaveOfOtherBackend() {
        val legacy = JSONObject().put("backend", "NAVIDROME").put("endpoint", nav.endpoint)
            .put("username", nav.username).put("password", nav.password)
        assertEquals(nav, MusicConfigurationCodec.active(legacy))
        assertEquals(nav, MusicConfigurationCodec.active(MusicConfigurationCodec.update(legacy, jelly)))
    }

    @Test fun incompleteAndUnknownConfigurationFallsBackToLocal() {
        assertEquals(MusicBackend.LOCAL, MusicConfigurationCodec.active(JSONObject().put("backend", "future")).backend)
        assertEquals(MusicBackend.LOCAL, MusicConfigurationCodec.active(MusicConfigurationCodec.update(JSONObject(), nav.copy(password = " "))).backend)
        assertFalse(nav.toString().contains(nav.password))
        assertFalse(jelly.toString().contains(jelly.password))
    }
}
