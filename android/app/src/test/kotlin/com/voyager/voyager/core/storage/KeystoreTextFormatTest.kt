package com.voyager.voyager.core.storage

import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class KeystoreTextFormatTest {
    private val key = SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")

    @Test fun roundTripsUnicodeWithTheCurrentFormat() {
        val encoded = KeystoreTextFormat.encrypt("Voyager · città", key)
        assertEquals(2.toByte(), encoded.first())
        assertEquals("Voyager · città", KeystoreTextFormat.decrypt(encoded, key))
    }

    @Test fun eachWriteUsesAFreshIv() {
        val first = KeystoreTextFormat.encrypt("fixture", key)
        val second = KeystoreTextFormat.encrypt("fixture", key)
        assertFalse(first.copyOfRange(1, 13).contentEquals(second.copyOfRange(1, 13)))
    }

    @Test fun readsVersionOneWithItsOriginalTagLength() {
        val iv = ByteArray(12) { (it + 1).toByte() }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(96, iv))
        val fixture = byteArrayOf(1) + iv + cipher.doFinal("legacy fixture".toByteArray())
        assertEquals("legacy fixture", KeystoreTextFormat.decrypt(fixture, key))
    }

    @Test(expected = AEADBadTagException::class)
    fun refusesTamperedCiphertext() {
        val encoded = KeystoreTextFormat.encrypt("fixture", key)
        encoded[encoded.lastIndex] = (encoded.last().toInt() xor 1).toByte()
        KeystoreTextFormat.decrypt(encoded, key)
    }

    @Test(expected = AEADBadTagException::class)
    fun refusesTheWrongKey() {
        val encoded = KeystoreTextFormat.encrypt("fixture", key)
        KeystoreTextFormat.decrypt(encoded, SecretKeySpec(ByteArray(32), "AES"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesUnknownVersions() {
        val encoded = KeystoreTextFormat.encrypt("fixture", key)
        encoded[0] = 3
        KeystoreTextFormat.decrypt(encoded, key)
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesTruncatedValues() {
        KeystoreTextFormat.decrypt(byteArrayOf(2, 0), key)
    }
}
