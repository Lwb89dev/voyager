package com.voyager.voyager.legacy.migration

import app.roadstr.core.protocol.nostr.NostrNip19
import app.roadstr.core.protocol.nostr.NostrSchnorr
import app.roadstr.feature.profile.NativeProfileIdentityFlavor
import app.roadstr.roadtest.NativeRoadTestIdentityGateway

/** Sensitive values stay in memory and go straight to the native encrypted identity owner. */
class LegacyNostrIdentity private constructor(
    val publicKey: String,
    val flavor: NativeProfileIdentityFlavor,
    private val privateHex: String?,
    private val name: String?,
    private val picture: String?,
) {
    fun importInto(gateway: NativeRoadTestIdentityGateway): Boolean = when (flavor) {
        NativeProfileIdentityFlavor.Amber -> gateway.importIdentity(publicKey, flavor, name, picture)
        NativeProfileIdentityFlavor.Nsec -> gateway.importNsecIdentity(NostrNip19.encodePrivateKey(requireNotNull(privateHex)), publicKey, name, picture)
        NativeProfileIdentityFlavor.Bunker -> false
    }

    override fun toString(): String = "LegacyNostrIdentity(<redacted>)"

    companion object {
        val storageKeys = setOf("nostr_pub_hex", "nostr_priv_hex", "nostr_flavor", "nostr_name", "nostr_picture")
        fun decode(values: Map<String, String>): LegacyNostrIdentity? {
            val public = values["nostr_pub_hex"]?.lowercase() ?: return null
            require(public.matches(Regex("[0-9a-f]{64}"))) { "Invalid legacy identity" }
            val flavor = NativeProfileIdentityFlavor.fromWire(values["nostr_flavor"])
            require(flavor == NativeProfileIdentityFlavor.Amber || flavor == NativeProfileIdentityFlavor.Nsec) { "Unsupported legacy identity" }
            val privateHex = if (flavor == NativeProfileIdentityFlavor.Nsec) {
                val secret = values["nostr_priv_hex"]?.lowercase() ?: error("Incomplete legacy identity")
                require(NostrSchnorr.publicKey(secret) == public) { "Inconsistent legacy identity" }
                secret
            } else null
            return LegacyNostrIdentity(public, flavor, privateHex, values["nostr_name"]?.take(256), values["nostr_picture"]?.take(2048))
        }
    }
}
