package com.voyager.voyager.legacy.migration

import java.util.Base64

internal object LegacySecureStorageFormat {
    private val configurationStores = listOf(
        "FlutterSecureStorageConfiguration:FlutterSecureStorage",
        "FlutterSecureStorageConfiguration",
        "FlutterSecureStorage",
    )

    fun algorithmMarker(name: String, read: (store: String, key: String) -> String?): String? =
        configurationStores.firstNotNullOfOrNull { store -> read(store, name) }

    fun decode(encoded: String): ByteArray =
        // Android Base64.DEFAULT wraps the persisted RSA ciphertext at 76
        // columns; XML can add indentation. Accept ASCII whitespace while
        // keeping strict validation of every other character.
        Base64.getDecoder().decode(encoded.filterNot { it == '\r' || it == '\n' || it == ' ' || it == '\t' })
}
