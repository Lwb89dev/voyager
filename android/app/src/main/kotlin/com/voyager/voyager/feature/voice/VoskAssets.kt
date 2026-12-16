package com.voyager.voyager.feature.voice

import android.content.Context
import java.io.Closeable
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import com.voyager.voyager.core.network.ServerUrlPolicy

enum class VoskAssetStatus { MISSING, DOWNLOADING, READY, FAILED, UNSUPPORTED }
data class VoskAssetState(val status: VoskAssetStatus = VoskAssetStatus.MISSING, val progress: Double = 0.0)

/** Retains Voyager's original downloadable Vosk assets, independently of Roadstr's STT engine. */
class VoskAssets(context: Context) : Closeable {
    private val root = File(context.applicationInfo.dataDir, "app_flutter/vosk")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutableState = MutableStateFlow(VoskAssetState())
    val state: StateFlow<VoskAssetState> = mutableState
    private var language = context.resources.configuration.locales[0].language
    private var job: Job? = null
    private val client = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS).callTimeout(10, TimeUnit.MINUTES)
        .followRedirects(false).followSslRedirects(false).build()

    init { refresh() }
    fun selectLanguage(value: String) {
        if (value == language) return
        job?.cancel(); language = value; refresh()
    }
    private fun refresh() {
        val selected = language
        job = scope.launch {
            mutableState.value = VoskAssetState(when {
                selected !in MODELS -> VoskAssetStatus.UNSUPPORTED
                VoskArchiveInstaller.isReady(File(root, selected)) -> VoskAssetStatus.READY
                else -> VoskAssetStatus.MISSING
            })
        }
    }
    fun download() {
        if (mutableState.value.status == VoskAssetStatus.DOWNLOADING) return
        val selected = language
        val spec = MODELS[selected] ?: return
        mutableState.value = VoskAssetState(VoskAssetStatus.DOWNLOADING)
        job = scope.launch {
            val part = File(root, ".download-$selected.zip.part")
            try {
                check(root.isDirectory || root.mkdirs()) { "Model storage unavailable" }
                check(root.usableSpace >= 600L * 1024 * 1024) { "Insufficient model storage" }
                var url = "https://alphacephei.com/vosk/models/${spec.name}.zip"
                var received = false
                for (redirect in 0..4) {
                    ensureActive()
                    val accepted = ServerUrlPolicy.requireAllowed(url)
                    val call = client.newCall(Request.Builder().url(accepted.toString()).header("Accept-Encoding", "identity").build())
                    val cancellation = currentCoroutineContext().job.invokeOnCompletion { if (it != null) call.cancel() }
                    try {
                        call.execute().use { response ->
                            if (response.code in 300..399) {
                                check(redirect < 4)
                                url = accepted.resolve(requireNotNull(response.header("Location"))).toString()
                            } else {
                                check(response.code == 200) { "Model server unavailable" }
                                val body = requireNotNull(response.body)
                                val total = body.contentLength()
                                check(total <= MAX_ARCHIVE_BYTES) { "Model archive too large" }
                                var bytes = 0L
                                body.byteStream().use { input -> part.outputStream().use { output ->
                                    val buffer = ByteArray(64 * 1024)
                                    while (true) {
                                        ensureActive()
                                        val count = input.read(buffer)
                                        if (count < 0) break
                                        bytes += count
                                        check(bytes <= MAX_ARCHIVE_BYTES) { "Model archive too large" }
                                        output.write(buffer, 0, count)
                                        mutableState.value = VoskAssetState(VoskAssetStatus.DOWNLOADING,
                                            (bytes.toDouble() / (if (total > 0) total else spec.approximateBytes) * .9).coerceIn(0.0, .9))
                                    }
                                } }
                                received = true
                            }
                        }
                    } finally { cancellation.dispose() }
                    if (received) break
                }
                check(received) { "Model redirect failed" }
                VoskArchiveInstaller().install(part, root, spec.name, selected, spec.sha256) { ensureActive() }
                mutableState.value = VoskAssetState(VoskAssetStatus.READY, 1.0)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.value = VoskAssetState(VoskAssetStatus.FAILED)
            } finally { part.delete() }
        }
    }
    override fun close() { scope.cancel() }

    private data class Model(val name: String, val approximateBytes: Long, val sha256: String)
    private companion object {
        const val MAX_ARCHIVE_BYTES = 90L * 1024 * 1024
        // Original Voyager catalogue. Archive hashes verified against the HTTPS origin, 2026-12-16.
        val MODELS = mapOf(
            "en" to Model("vosk-model-small-en-us-0.15", 40L * 1024 * 1024, "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498"),
            "it" to Model("vosk-model-small-it-0.22", 48L * 1024 * 1024, "9ec65e75861d1c6c2e457cccd932705340dcdf233f5b239f00733b4de0bf3267"),
        )
    }
}
