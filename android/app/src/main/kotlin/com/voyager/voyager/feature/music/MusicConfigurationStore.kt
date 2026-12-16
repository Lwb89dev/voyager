package com.voyager.voyager.feature.music

import android.content.Context
import com.voyager.voyager.core.storage.KeystoreTextStore
import org.json.JSONObject

enum class MusicBackend { LOCAL, NAVIDROME, JELLYFIN }

data class MusicConfiguration(
    val backend: MusicBackend = MusicBackend.LOCAL,
    val endpoint: String = "",
    val username: String = "",
    val password: String = "",
    val userId: String = "",
) {
    override fun toString(): String = "MusicConfiguration(backend=$backend, credentials=redacted)"
}

class MusicConfigurationStore(context: Context) {
    private val store = KeystoreTextStore(context, "voyager-music-v1", "com.voyager.voyager.music.v1")

    fun load(): MusicConfiguration = MusicConfigurationCodec.active(read())
    fun loadBackend(backend: MusicBackend): MusicConfiguration =
        MusicConfigurationCodec.backend(read(), backend)

    fun save(configuration: MusicConfiguration) {
        store.write(MusicConfigurationCodec.update(read(), configuration).toString())
    }

    private fun read(): JSONObject = store.read()?.let(::JSONObject) ?: JSONObject()
}

/** Keeps both server configurations encrypted, while retaining the legacy active fields. */
internal object MusicConfigurationCodec {
    fun backend(json: JSONObject, backend: MusicBackend): MusicConfiguration {
        val entry = json.optJSONObject("backends")?.optJSONObject(backend.name)
            ?: json.takeIf { it.optString("backend") == backend.name }
            ?: return MusicConfiguration(backend)
        return MusicConfiguration(backend, entry.optString("endpoint"), entry.optString("username"),
            entry.optString("password"), entry.optString("userId"))
    }

    fun active(json: JSONObject): MusicConfiguration {
        if (!json.has("backends")) {
            val legacy = MusicBackend.entries.firstOrNull { it.name == json.optString("backend") } ?: MusicBackend.LOCAL
            return backend(json, legacy)
        }
        return listOf(MusicBackend.NAVIDROME, MusicBackend.JELLYFIN).map { backend(json, it) }
            .firstOrNull(::complete) ?: MusicConfiguration()
    }

    fun complete(config: MusicConfiguration): Boolean = config.endpoint.isNotBlank() && config.password.isNotBlank() &&
        when (config.backend) {
            MusicBackend.NAVIDROME -> config.username.isNotBlank()
            MusicBackend.JELLYFIN -> config.userId.isNotBlank()
            MusicBackend.LOCAL -> false
        }

    fun update(json: JSONObject, config: MusicConfiguration): JSONObject {
        val servers = JSONObject()
        for (backend in listOf(MusicBackend.NAVIDROME, MusicBackend.JELLYFIN)) {
            servers.put(backend.name, encode(if (backend == config.backend) config else backend(json, backend)))
        }
        val result = JSONObject().put("backends", servers)
        val selected = active(result)
        val fields = encode(selected)
        for (key in fields.keys()) result.put(key, fields.get(key))
        return result
    }

    private fun encode(config: MusicConfiguration) = JSONObject().put("backend", config.backend.name)
        .put("endpoint", config.endpoint).put("username", config.username)
        .put("password", config.password).put("userId", config.userId)
}
