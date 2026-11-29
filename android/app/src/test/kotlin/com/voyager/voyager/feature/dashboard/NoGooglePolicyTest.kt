package com.voyager.voyager.feature.dashboard

import app.roadstr.feature.settings.NativeSettingsSearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NoGooglePolicyTest {
    @Test
    fun `web search engines exclude Google and fall back to Qwant`() {
        val urls = NativeSettingsSearchEngine.entries.map { it.searchUrl("coffee") }
        assertFalse(urls.any { it.contains("google.", ignoreCase = true) })
        assertFalse(urls.any { it.contains("startpage.", ignoreCase = true) })
        assertEquals(NativeSettingsSearchEngine.Qwant, NativeSettingsSearchEngine.fromStorage("google"))
        assertEquals(NativeSettingsSearchEngine.Qwant, NativeSettingsSearchEngine.fromStorage("startpage"))
    }
}
