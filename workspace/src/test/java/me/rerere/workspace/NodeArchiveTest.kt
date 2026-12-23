package me.rerere.workspace

import me.rerere.workspace.rootfs.RootfsArch
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class NodeArchiveTest {
    @get:Rule val temp = TemporaryFolder()

    @Test
    fun officialArchivesSelectedByAbiAndBadFilesRejected() {
        assertEquals("node-v20.18.1-linux-arm64.tar.xz", NodeArchive.fileName(RootfsArch.current(arrayOf("arm64-v8a"))!!))
        assertEquals("node-v20.18.1-linux-x64.tar.xz", NodeArchive.fileName(RootfsArch.current(arrayOf("x86_64"))!!))
        assertNull(RootfsArch.current(arrayOf("armeabi-v7a")))
        val invalid = temp.newFile().apply { writeText("not a node archive") }
        for (arch in RootfsArch.entries) {
            assertEquals(64, NodeArchive.sha256(arch).length)
            assertFalse(NodeArchive.verify(invalid, arch))
        }
    }

    @Test
    fun onlyScopedCallsHaveExtraStdoutCapacity() {
        val root = temp.newFolder()
        val manager = WorkspaceManager(root)
        manager.ensureWorkspace("sample")
        val source = "head -c 160000 /dev/zero | tr '\\\\0' a"
        val normal = manager.executeCommand("sample", source)
        assertEquals(MAX_OUTPUT_CHARS, normal.stdout.length)
        assertTrue(normal.truncated)
        val scoped = manager.executeCommand("sample", source, stdoutLimit = 2 * 1024 * 1024)
        assertFalse(scoped.truncated)
        assertEquals(160000, scoped.stdout.length)
    }

    @Test
    fun officialArchiveExtractionAndWorkspaceIsolation() {
        val directory = System.getenv("RIKKA_TEST_NODE_ARCHIVE_DIR")?.let { java.io.File(it) }
        org.junit.Assume.assumeTrue("Pinned Node archive fixtures not provided", directory?.isDirectory == true)
        for (arch in RootfsArch.entries) {
            val archive = java.io.File(directory, NodeArchive.fileName(arch))
            assertTrue(NodeArchive.verify(archive, arch))
            val manager = WorkspaceManager(temp.newFolder())
            val linux = manager.linuxDir("a")
            linux.resolve("bin").mkdirs()
            linux.resolve("bin/sh").writeText("fixture")
            manager.linuxDir("b").mkdirs()
            NodeArchive.install(manager, "a", archive, arch)
            val binary = linux.resolve("usr/local/node/bin/node")
            assertTrue(binary.isFile)
            val elf = binary.inputStream().use { input -> ByteArray(20).also { input.read(it) } }
            assertEquals(0x7f, elf[0].toInt())
            assertEquals(if (arch == RootfsArch.ARM64) 183 else 62, elf[18].toInt() and 255)
            assertFalse(manager.linuxDir("b").resolve("usr/local/node").exists())
            assertTrue(java.nio.file.Files.isSymbolicLink(linux.resolve("usr/local/bin/npm").toPath()))
            NodeArchive.install(manager, "a", archive, arch)
            assertTrue(binary.isFile)
        }
    }
}
