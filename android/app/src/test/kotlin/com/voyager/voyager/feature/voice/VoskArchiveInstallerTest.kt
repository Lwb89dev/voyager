package com.voyager.voyager.feature.voice

import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class VoskArchiveInstallerTest {
    @get:Rule val folder = TemporaryFolder(File("build/tmp/vosk-tests").apply { mkdirs() })
    private fun archive(entries: List<Pair<String, ByteArray>>): File = folder.newFile().also { file ->
        ZipOutputStream(file.outputStream()).use { zip -> entries.forEach { (name, bytes) ->
            zip.putNextEntry(ZipEntry(name)); zip.write(bytes); zip.closeEntry()
        } }
    }
    private fun sha(file: File) = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
    private val valid get() = listOf("fixture/am/final.mdl" to byteArrayOf(1, 2), "fixture/conf/model.conf" to byteArrayOf(3))

    @Test fun installsOnlyACompleteVerifiedModel() {
        val file = archive(valid)
        val root = folder.newFolder()
        VoskArchiveInstaller().install(file, root, "fixture", "en", sha(file))
        assertTrue(VoskArchiveInstaller.isReady(File(root, "en")))
        assertArrayEquals(byteArrayOf(1, 2), File(root, "en/am/final.mdl").readBytes())
        assertEquals(listOf("en"), root.list()?.toList())
        assertTrue(file.isFile)
    }

    @Test fun wrongHashPreservesTheExistingModel() {
        val file = archive(valid)
        val root = folder.newFolder()
        File(root, "en/am").mkdirs(); File(root, "en/conf").mkdirs()
        File(root, "en/am/final.mdl").writeBytes(byteArrayOf(9))
        assertThrows(IllegalStateException::class.java) { VoskArchiveInstaller().install(file, root, "fixture", "en", "0".repeat(64)) }
        assertArrayEquals(byteArrayOf(9), File(root, "en/am/final.mdl").readBytes())
    }

    @Test fun traversalAndAbsolutePathsAreRejectedWithoutLeavingAnInstallation() {
        for (path in listOf("fixture/../../escaped", "/escaped", "fixture/../escaped", "fixture\\am\\escaped", "other/am/final.mdl")) {
            val file = archive(valid + (path to byteArrayOf(1)))
            val root = folder.newFolder()
            assertThrows(IllegalStateException::class.java) { VoskArchiveInstaller().install(file, root, "fixture", "en", sha(file)) }
            assertTrue(root.list().isNullOrEmpty())
        }
    }

    @Test fun expandedBudgetAndIncompleteArchivesFailClosed() {
        for (file in listOf(archive(valid + ("fixture/large" to ByteArray(100))), archive(listOf("fixture/am/final.mdl" to byteArrayOf(1))))) {
            val root = folder.newFolder()
            assertThrows(IllegalStateException::class.java) { VoskArchiveInstaller(maximumExpandedBytes = 20).install(file, root, "fixture", "en", sha(file)) }
            assertFalse(File(root, "en").exists())
            assertTrue(root.list().isNullOrEmpty())
        }
    }
}
