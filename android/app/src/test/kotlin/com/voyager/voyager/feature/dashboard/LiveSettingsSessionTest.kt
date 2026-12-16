package com.voyager.voyager.feature.dashboard

import app.roadstr.feature.settings.*
import org.junit.Assert.*
import org.junit.Test

class LiveSettingsSessionTest {
    @Test fun hostChangesKeepPanelClosedAndAccountSummariesRedacted() {
        val session = NativeSettingsSession()
        session.adoptExternal(NativeSettingsInput(imperialUnits = true, syncIdentityAvailable = true,
            syncPassphraseConfigured = true, customSyncRelay = "wss://relay.example.com"))
        assertEquals(NativeSettingsStatus.Hidden, session.state.value.status)
        assertTrue(session.state.value.values.imperialUnits)
        assertFalse(session.state.value.values.syncIdentityAvailable)
        assertFalse(session.state.value.values.syncPassphraseConfigured)
        assertNull(session.state.value.values.customSyncRelay)
        assertTrue(session.reopen(0))
        assertTrue(session.state.value.values.syncIdentityAvailable)
        assertTrue(session.state.value.values.syncPassphraseConfigured)
    }

    @Test fun openPanelKeepsRevisionAndRemainsUsableAfterHostUpdate() {
        val session = NativeSettingsSession()
        assertTrue(session.reopen(5))
        session.adoptExternal(session.state.value.values.copy(imperialUnits = true))
        assertEquals(5L, session.state.value.revision)
        assertNotNull(session.updateBoolean(5, NativeSettingsBooleanKey.ShowAltitude, true))
        assertTrue(session.state.value.values.imperialUnits)
        assertTrue(session.state.value.values.showAltitude)
    }
}
