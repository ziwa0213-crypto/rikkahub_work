package me.rerere.rikkahub.data.st.runtime

import java.io.File
import me.rerere.rikkahub.data.st.extensions.resolveExtensionFile

/** The bridge is local-only. A disabled extension must not be reachable via a folder alias either. */
internal object TavernResourceRoute {
    private val prefixes = listOf(
        "/scripts/extensions/third-party/", "/st-runtime/scripts/extensions/third-party/", "/third-party/",
    )

    fun isExtension(path: String) = prefixes.any { path.startsWith(it) }

    fun safePath(path: String): Boolean = path.length <= 2048 &&
        path.none { it == '\\' || it.code < 32 } &&
        path.split('/').none { it == "." || it == ".." }

    fun extension(base: File, path: String, allowed: Set<String>): File? {
        val prefix = prefixes.firstOrNull { path.startsWith(it) } ?: return null
        if (!safePath(path) || allowed.isEmpty()) return null
        val rel = path.removePrefix(prefix)
        val folder = rel.substringBefore('/')
        val file = resolveExtensionFile(base, folder, rel.substringAfter('/', "")) ?: return null
        return file.takeIf { file.relativeTo(base.canonicalFile).firstComponent() in allowed }
    }

    private fun File.firstComponent() = path.substringBefore(File.separatorChar)

    fun bundled(path: String) = safePath(path) && (path.startsWith("lib/") ||
        path.startsWith("st-runtime/") && !path.startsWith("st-runtime/node-host/"))
}
