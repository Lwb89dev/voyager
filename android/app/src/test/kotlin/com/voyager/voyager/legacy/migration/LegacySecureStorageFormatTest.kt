package com.voyager.voyager.legacy.migration

import java.util.Base64
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegacySecureStorageFormatTest {
    private val marker = "FlutterSecureSAlgorithmKey"

    private fun read(stores: Map<String, String>): String? =
        LegacySecureStorageFormat.algorithmMarker(marker) { store, key ->
            assertEquals(marker, key)
            stores[store]
        }

    @Test fun namespacedConfigurationTakesPrecedence() {
        assertEquals("oaep", read(mapOf(
            "FlutterSecureStorageConfiguration:FlutterSecureStorage" to "oaep",
            "FlutterSecureStorageConfiguration" to "old",
            "FlutterSecureStorage" to "older",
        )))
    }

    @Test fun globalConfigurationIsTheFirstFallback() {
        assertEquals("global", read(mapOf(
            "FlutterSecureStorageConfiguration" to "global",
            "FlutterSecureStorage" to "data",
        )))
    }

    @Test fun legacyDataMarkersRemainReadable() {
        assertEquals("data", read(mapOf("FlutterSecureStorage" to "data")))
    }

    @Test fun absentMarkerKeepsHistoricalDefaults() {
        assertNull(read(emptyMap()))
    }

    @Test fun androidWrappedCiphertextAcceptsLineBreaks() {
        val bytes = ByteArray(256) { it.toByte() }
        for (separator in listOf("\n", "\r\n", "\n ", "\r\n\t")) {
            val encoded = Base64.getMimeEncoder(76, separator.toByteArray()).encodeToString(bytes) + separator
            assertArrayEquals(bytes, LegacySecureStorageFormat.decode(encoded))
        }
    }

    @Test fun unwrappedCiphertextRemainsReadable() {
        val bytes = byteArrayOf(1, 2, 3, 4)
        assertArrayEquals(bytes, LegacySecureStorageFormat.decode(Base64.getEncoder().encodeToString(bytes)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidBase64IsRejected() {
        LegacySecureStorageFormat.decode("AQID!\n")
    }
}
