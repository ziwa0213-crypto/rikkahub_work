package me.rerere.workspace

import me.rerere.workspace.rootfs.RootfsArch
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest

/** Install only the pinned distribution. No rootfs creation or sharing. Caller owns the ID's exclusive permit. */
object NodeArchive {
    const val VERSION = "v20.18.1"
    const val PREFIX = "/usr/local/node"
    fun fileName(arch: RootfsArch): String = "node-$VERSION-linux-" + when (arch) {
        RootfsArch.ARM64 -> "arm64"
        RootfsArch.AMD64 -> "x64"
    } + ".tar.xz"

    fun sha256(arch: RootfsArch): String = when (arch) {
        RootfsArch.ARM64 -> "44d1ffc5905c005ace4515ca6f8c090c4c7cfce3a9a67df0dba35c727590b8f6"
        RootfsArch.AMD64 -> "c6fa75c841cbffac851678a472f2a5bd612fff8308ef39236190e1f8dbb0e567"
    }

    fun verify(archive: File, arch: RootfsArch): Boolean {
        val digest = MessageDigest.getInstance("SHA-256")
        archive.inputStream().buffered().use { input ->
            val buf = ByteArray(65536)
            while (true) {
                if (Thread.interrupted()) throw InterruptedException()
                val count = input.read(buf)
                if (count < 0) break
                digest.update(buf, 0, count)
            }
        }
        return digest.digest().toHexString() == sha256(arch)
    }

    private fun directory(parent: File, name: String): File {
        val file = File(parent, name)
        require(!Files.isSymbolicLink(file.toPath()) && file.canonicalFile == file.absoluteFile)
        check(file.isDirectory || file.mkdir())
        return file
    }

    private fun removeTree(path: Path) {
        if (Files.isDirectory(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            Files.newDirectoryStream(path).use { children -> children.forEach(::removeTree) }
        }
        Files.deleteIfExists(path)
    }

    fun install(manager: WorkspaceManager, root: String, archive: File, arch: RootfsArch) {
        require(manager.hasRootfs(root))
        manager.rootfsStamp(root)?.arch?.takeIf(String::isNotBlank)?.let { require(RootfsArch.of(it) == arch) }
        require(verify(archive, arch)) { "Node SHA-256 mismatch" }
        val linux = manager.linuxDir(root)
        require(!Files.isSymbolicLink(linux.toPath()))
        val local = directory(directory(linux.canonicalFile, "usr"), "local")
        val bin = directory(local, "bin")
        val target = local.resolve("node")
        require(!Files.isSymbolicLink(target.toPath()))
        val tmp = Files.createTempDirectory(local.toPath(), ".node-install-").toFile()
        val old = tmp.resolve("old")
        try {
            RootfsInstaller(manager).extractTar(archive, tmp, RootfsInstaller.ArchiveFormat.TAR_XZ) {}
            val dist = tmp.resolve(fileName(arch).removeSuffix(".tar.xz"))
            val executable = dist.resolve("bin/node")
            check(executable.isFile && (executable.canExecute() || executable.setExecutable(true)))
            if (target.exists()) {
                // Leave a user-managed distribution alone.
                require(target.resolve(".rikkahub-distribution").isFile) { "Node directory already exists" }
                check(target.renameTo(old))
            }
            dist.resolve(".rikkahub-distribution").writeText(sha256(arch))
            if (!dist.renameTo(target)) {
                if (old.exists()) check(old.renameTo(target))
                error("Cannot install Node")
            }
            for (name in listOf("node", "npm", "npx", "corepack")) {
                val link = bin.resolve(name)
                if (!link.exists() && !Files.isSymbolicLink(link.toPath())) {
                    Files.createSymbolicLink(link.toPath(), File("../node/bin/$name").toPath())
                }
            }
        } finally {
            if (!old.exists() || target.exists()) removeTree(tmp.toPath())
        }
    }
}
