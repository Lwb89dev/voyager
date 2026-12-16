package com.voyager.voyager.feature.profile

import app.roadstr.core.protocol.nostr.*
import app.roadstr.feature.profile.NativeLocalKeySigner
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class NativeLocalKeySignerTest {
    // Public, synthetic test scalars. No relay connection or publishing occurs.
    private val firstKey = "1".padStart(64, '0')
    private val secondKey = "2".padStart(64, '0')
    private val firstPublic = NostrSchnorr.publicKey(firstKey)
    private val secondPublic = NostrSchnorr.publicKey(secondKey)

    @Test fun signsOnlyDraftsForTheCurrentAccount() = runTest {
        val signer = NativeLocalKeySigner({ firstPublic }, { firstKey })
        val own = NostrEventDraft(firstPublic, 1, 1, emptyList(), "synthetic")
        assertEquals(128, (signer.sign(own)?.get("sig") as String).length)
        assertNull(signer.sign(NostrEventDraft(secondPublic, 1, 1, emptyList(), "wrong author")))
        assertFalse(signer.toString().contains(firstKey))
    }

    @Test fun logoutAndAccountSwitchInvalidatePreviouslyObtainedSigner() = runTest {
        var account: String? = firstPublic
        val signer = NativeLocalKeySigner({ account }, { firstKey })
        val own = NostrEventDraft(firstPublic, 1, 1, emptyList(), "synthetic")
        account = null
        assertFalse(signer.signsSilently)
        assertNull(signer.sign(own))
        assertNull(signer.nip44Encrypt(secondPublic, "test"))
        account = secondPublic
        assertNull(signer.sign(own))
        assertNull(signer.nip44Encrypt(firstPublic, "test"))
    }

    @Test fun nip44RoundTripAndTamperFailure() = runTest {
        val first = NativeLocalKeySigner({ firstPublic }, { firstKey })
        val second = NativeLocalKeySigner({ secondPublic }, { secondKey })
        val encrypted = first.nip44Encrypt(secondPublic, "local synthetic fixture")!!
        assertEquals("local synthetic fixture", second.nip44Decrypt(firstPublic, encrypted))
        assertNull(second.nip44Decrypt(firstPublic, encrypted.dropLast(10)))
        assertNull(first.nip44Encrypt("invalid", "test"))
    }
}
