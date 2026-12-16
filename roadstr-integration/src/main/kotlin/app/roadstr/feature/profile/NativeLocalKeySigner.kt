package app.roadstr.feature.profile

import app.roadstr.core.protocol.nostr.Nip44V2
import app.roadstr.core.protocol.nostr.NostrEventDraft
import app.roadstr.core.protocol.nostr.NostrSchnorr
import app.roadstr.service.nostr.NativeNostrSigner

/** Reads a decrypted key only for a single operation and checks the current account each time. */
class NativeLocalKeySigner(
    private val publicKey: () -> String?,
    private val readKey: () -> String?,
) : NativeNostrSigner {
    override val pubkeyHex: String? get() = publicKey()
    override val signsSilently: Boolean get() = pubkeyHex != null

    private fun <T> perform(operation: (String) -> T): T? = runCatching {
        val expected = publicKey() ?: return null
        val secret = readKey() ?: return null
        require(NostrSchnorr.publicKey(secret) == expected)
        // Logout or an account switch invalidates even an already obtained signer.
        require(publicKey() == expected)
        operation(secret)
    }.getOrNull()

    override suspend fun sign(draft: NostrEventDraft): Map<String, Any?>? =
        perform { NostrSchnorr.signEvent(draft, it) }

    override suspend fun nip44Encrypt(peerPubkeyHex: String, plaintext: String): String? =
        perform { Nip44V2.encrypt(it, peerPubkeyHex, plaintext) }

    override suspend fun nip44Decrypt(peerPubkeyHex: String, payload: String): String? =
        perform { Nip44V2.decrypt(it, peerPubkeyHex, payload) }

    override fun toString(): String = "NativeLocalKeySigner(<redacted>)"
}
