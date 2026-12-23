package me.rerere.rikkahub.plugin.scanner

import kotlinx.serialization.json.Json
import me.rerere.rikkahub.plugin.loader.FetchPolicy
import me.rerere.rikkahub.plugin.loader.PluginToolNaming
import me.rerere.rikkahub.plugin.model.PluginManifest
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.LinkOption
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/** Restrict imports to regular, bounded files. Never interpret external attributes as links. */
internal object PluginScanner {
    private const val MAX_FILES = 512
    private const val MAX_SIZE = 16 * 1024 * 1024
    private const val MAX_FILE = 4 * 1024 * 1024
    private val idPattern = Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,95}")
    private val json = Json { ignoreUnknownKeys = true }

    fun resolve(root: File, relative: String): File {
        require(relative.isNotBlank() && relative.length <= 240 && relative.split('/').size <= 12)
        require(relative.none { it.code < 32 || it in "\\:" })
        var file = root.canonicalFile
        for (part in relative.split('/')) {
            require(part.isNotEmpty() && part != "." && part != ".." && part != ".integrity")
            file = file.resolve(part)
            require(!Files.isSymbolicLink(file.toPath()))
        }
        require(file.absoluteFile == file.canonicalFile && file.toPath().startsWith(root.canonicalFile.toPath()))
        return file
    }

    fun validateId(id: String) = require(idPattern.matches(id) && ".." !in id)

    fun parse(dir: File): PluginManifest {
        val file = resolve(dir, "manifest.json")
        require(file.isFile && file.length() in 2..262144)
        val m = json.decodeFromString<PluginManifest>(file.readText())
        validateId(m.id)
        require(m.name.isNotBlank() && m.name.length <= 160)
        require(m.allowedHosts.size <= 32 && m.allowedHosts.all(FetchPolicy::validHost))
        require(m.providers == null && m.settings.isEmpty() && m.frontend == null &&
            m.messageActions.isEmpty() && m.regexes.isEmpty()) { "Unsupported host capability" }
        require(m.tools.size <= 64 && m.config.size <= 128 && m.sections.size <= 64)
        val names = m.tools.map { PluginToolNaming.buildToolName(m.id, it.name) }
        require(names.distinct().size == m.tools.size && "plugin_author" !in names)
        m.tools.forEach { tool ->
            validateId(tool.name)
            require(tool.parameters.map { it.name }.distinct().size == tool.parameters.size)
            tool.parameters.forEach {
                validateId(it.name)
                require(it.type in listOf("integer", "number", "string", "boolean", "object", "array"))
            }
        }
        if (m.tools.isNotEmpty() || m.entry.isNotBlank()) {
            require(m.entry.endsWith(".js") && resolve(dir, m.entry).isFile)
        }
        m.miniApps.forEach {
            validateId(it.id)
            require(it.entry.endsWith(".html") && resolve(dir, it.entry).isFile)
        }
        m.config.forEach { validateId(it.name) }
        require(m.config.map { it.name }.toSet().size == m.config.size)
        (listOfNotNull(m.systemPrompt) + m.sections.map { it.file } + m.injections.map { it.file }).forEach { ref ->
            require(!ref.startsWith("enc:"))
            if (ref.startsWith("file:")) require(resolve(dir, ref.removePrefix("file:")).isFile)
        }
        return m
    }

    /** The pin is also kept *outside* the writable package. Replacing .integrity alone never blesses a change. */
    fun digest(dir: File): String {
        require(dir.isDirectory && !Files.isSymbolicLink(dir.toPath()))
        val hash = MessageDigest.getInstance("SHA-256")
        var size = 0L
        val entries = dir.walkTopDown().onEnter {
            require(!Files.isSymbolicLink(it.toPath()))
            true
        }.onFail { _, e -> throw e }.drop(1).take(MAX_FILES * 2 + 2).toList()
        require(entries.size <= MAX_FILES * 2 + 1)
        for (file in entries.sortedBy { it.relativeTo(dir).invariantSeparatorsPath }) {
            val name = file.relativeTo(dir).invariantSeparatorsPath
            if (name == ".integrity") continue
            require(resolve(dir, name) == file.canonicalFile)
            if (file.isDirectory) continue
            require(Files.isRegularFile(file.toPath(), LinkOption.NOFOLLOW_LINKS))
            size += file.length()
            require(file.length() <= MAX_FILE && size <= MAX_SIZE)
            hash.update("$name\u0000${file.length()}\u0000".encodeToByteArray())
            file.inputStream().buffered().use { input ->
                val buf = ByteArray(16384)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    hash.update(buf, 0, n)
                }
            }
        }
        return hash.digest().toHexString()
    }

    fun verify(dir: File, pin: String): Boolean {
        val stamp = dir.resolve(".integrity")
        return pin.length == 64 && !Files.isSymbolicLink(dir.toPath()) &&
            Files.isRegularFile(stamp.toPath(), LinkOption.NOFOLLOW_LINKS) &&
            stamp.length() == 64L && stamp.readText() == pin && digest(dir) == pin
    }

    fun install(root: File, input: InputStream, expectedId: String? = null): Pair<PluginManifest, String> {
        check(root.isDirectory || root.mkdirs())
        val staging = Files.createTempDirectory(root.toPath(), ".import-").toFile()
        try {
            var total = 0L
            var count = 0
            val manifests = mutableListOf<File>()
            ZipInputStream(input.buffered()).use { zip ->
                val buf = ByteArray(16384)
                while (true) {
                    val entry = zip.nextEntry ?: break
                    require(++count <= MAX_FILES)
                    val dest = resolve(staging, entry.name.removeSuffix("/"))
                    if (entry.isDirectory) {
                        require(dest.isDirectory || dest.mkdirs())
                    } else {
                        val parent = dest.parentFile!!
                        require(parent.isDirectory || parent.mkdirs())
                        require(dest.createNewFile())
                        var written = 0
                        dest.outputStream().use { output ->
                            while (true) {
                                val n = zip.read(buf)
                                if (n < 0) break
                                written += n
                                total += n
                                require(written <= MAX_FILE && total <= MAX_SIZE)
                                output.write(buf, 0, n)
                            }
                        }
                        if (dest.name == "manifest.json") manifests.add(dest)
                    }
                    zip.closeEntry()
                }
            }
            val pkg = manifests.single().parentFile!!
            val manifest = parse(pkg)
            if (expectedId != null) require(manifest.id == expectedId)
            val target = resolve(root, manifest.id)
            require(!target.exists())
            val pin = digest(pkg)
            pkg.resolve(".integrity").writeText(pin)
            Files.move(pkg.toPath(), target.toPath())
            return manifest to pin
        } finally {
            if (staging.exists()) staging.deleteRecursively()
        }
    }

    fun delete(file: File) {
        if (Files.isDirectory(file.toPath(), LinkOption.NOFOLLOW_LINKS)) file.listFiles()?.forEach(::delete)
        Files.deleteIfExists(file.toPath())
    }
}
