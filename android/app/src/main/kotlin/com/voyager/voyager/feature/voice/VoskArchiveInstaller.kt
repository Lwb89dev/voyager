package com.voyager.voyager.feature.voice

import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipInputStream

/** Installs a pinned model without exposing a partial directory or following archive paths. */
internal class VoskArchiveInstaller(
    private val maximumExpandedBytes: Long = 512L * 1024 * 1024,
    private val maximumEntries: Int = 10_000,
) {
    fun install(archive: File, root: File, modelName: String, language: String, sha256: String,
                checkCancelled: () -> Unit = {}) {
        require(modelName.matches(Regex("[A-Za-z0-9._-]+")) && language.matches(Regex("[a-z]{2}")))
        require(sha256.matches(Regex("[a-f0-9]{64}")))
        val digest = MessageDigest.getInstance("SHA-256")
        archive.inputStream().use { input ->
            val bytes = ByteArray(64 * 1024)
            while (true) {
                checkCancelled()
                val count = input.read(bytes)
                if (count < 0) break
                digest.update(bytes, 0, count)
            }
        }
        check(digest.digest().joinToString("") { "%02x".format(it) } == sha256) { "Model archive integrity mismatch" }
        val owner = root.canonicalFile
        check(owner.isDirectory || owner.mkdirs()) { "Model storage unavailable" }
        val scratch = Files.createTempDirectory(owner.toPath(), ".install-$language-").toFile()
        try {
            var expanded = 0L
            var count = 0
            val seen = hashSetOf<String>()
            ZipInputStream(archive.inputStream().buffered()).use { zip ->
                while (true) {
                    checkCancelled()
                    val entry = zip.nextEntry ?: break
                    check(++count <= maximumEntries) { "Too many model entries" }
                    val name = entry.name
                    check(name.length <= 1024 && '\\' !in name && '\u0000' !in name && ':' !in name &&
                        !name.startsWith('/') && name.split('/').none { it == ".." || it == "." } &&
                        (name == "$modelName/" || name.startsWith("$modelName/"))) { "Unsafe model archive path" }
                    check(seen.add(name.trimEnd('/'))) { "Duplicate model entry" }
                    val output = File(scratch, name).canonicalFile
                    check(output.path.startsWith(scratch.canonicalPath + File.separator)) { "Model archive path escaped storage" }
                    if (entry.isDirectory) {
                        check(entry.size <= 0 && zip.read() == -1) { "Directory entry contains data" }
                        check(output.isDirectory || output.mkdirs())
                    }
                    else {
                        check(entry.size <= maximumExpandedBytes) { "Model entry too large" }
                        check(output.parentFile?.let { it.isDirectory || it.mkdirs() } == true)
                        output.outputStream().use { stream ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                checkCancelled()
                                val read = zip.read(buffer)
                                if (read < 0) break
                                expanded += read
                                check(expanded <= maximumExpandedBytes) { "Expanded model exceeds budget" }
                                stream.write(buffer, 0, read)
                            }
                        }
                    }
                    zip.closeEntry()
                }
            }
            val candidate = File(scratch, modelName)
            check(isReady(candidate)) { "Incomplete Vosk model" }
            checkCancelled()
            val target = File(owner, language)
            val backup = File(owner, ".backup-$language-${UUID.randomUUID()}")
            val hadExisting = target.exists()
            if (hadExisting) check(target.renameTo(backup)) { "Existing model could not be preserved" }
            if (!candidate.renameTo(target)) {
                if (hadExisting) check(backup.renameTo(target)) { "Previous model needs recovery" }
                error("Model could not be installed")
            }
            if (hadExisting) deleteOwnedTree(backup, owner)
        } finally { deleteOwnedTree(scratch, owner) }
    }

    companion object {
        fun isReady(directory: File): Boolean = File(directory, "am/final.mdl").let { it.isFile && it.length() > 0 } &&
            File(directory, "conf").isDirectory

        private fun deleteOwnedTree(directory: File, root: File) {
            check(directory.parentFile?.canonicalFile == root && directory.name.startsWith('.'))
            // No FOLLOW_LINKS: a symlink is deleted as a link and cannot redirect cleanup.
            Files.walkFileTree(directory.toPath(), object : java.nio.file.SimpleFileVisitor<java.nio.file.Path>() {
                override fun visitFile(file: java.nio.file.Path, attributes: java.nio.file.attribute.BasicFileAttributes): java.nio.file.FileVisitResult {
                    Files.delete(file); return java.nio.file.FileVisitResult.CONTINUE
                }
                override fun postVisitDirectory(dir: java.nio.file.Path, error: java.io.IOException?): java.nio.file.FileVisitResult {
                    if (error != null) throw error
                    Files.delete(dir); return java.nio.file.FileVisitResult.CONTINUE
                }
            })
        }
    }
}
