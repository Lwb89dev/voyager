package com.voyager.voyager.legacy.migration

import app.roadstr.core.protocol.nostr.NostrSchnorr
import app.roadstr.feature.profile.NativeProfileIdentityFlavor
import org.junit.Assert.*
import org.junit.Test

class LegacyNostrIdentityTest {
    private val secret = "1".padStart(64, '0')
    private val public = NostrSchnorr.publicKey(secret)
    @Test fun recognizesAmberWithoutImportingAnyStoredPrivateKey() {
        val identity = LegacyNostrIdentity.decode(mapOf("nostr_pub_hex" to public, "nostr_flavor" to "amber", "nostr_priv_hex" to "invalid"))!!
        assertEquals(NativeProfileIdentityFlavor.Amber, identity.flavor)
        assertFalse(identity.toString().contains(public))
    }
    @Test fun validatesAndRedactsSyntheticNsecIdentity() {
        val identity = LegacyNostrIdentity.decode(mapOf("nostr_pub_hex" to public, "nostr_flavor" to "nsec", "nostr_priv_hex" to secret))!!
        assertEquals(NativeProfileIdentityFlavor.Nsec, identity.flavor)
        assertFalse(identity.toString().contains(secret))
        assertFalse(identity.toString().contains(public))
    }
    @Test fun mismatchedPrivateAndPublicKeysAreRejectedWithoutEchoingEither() {
        val failure = runCatching { LegacyNostrIdentity.decode(mapOf("nostr_pub_hex" to "0".repeat(64), "nostr_flavor" to "nsec", "nostr_priv_hex" to secret)) }.exceptionOrNull()!!
        assertFalse(failure.toString().contains(secret))
        assertFalse(failure.toString().contains("0".repeat(64)))
    }
}
