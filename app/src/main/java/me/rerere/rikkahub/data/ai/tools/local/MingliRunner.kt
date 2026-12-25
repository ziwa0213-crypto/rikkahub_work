package me.rerere.rikkahub.data.ai.tools.local

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.model.WorkspaceOwnerScope
import me.rerere.rikkahub.data.repository.WorkspaceRepository
import me.rerere.workspace.WorkspaceType
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.security.MessageDigest

/** workspaceCwd is a relative directory, never a workspace identifier. Always run from the binding root. */
internal class MingliRunner(
    private val context: Context,
    private val workspaces: WorkspaceRepository,
    private val workspaceId: String?,
    private val owner: WorkspaceOwnerScope,
    private val authorized: suspend () -> Boolean,
) {
    suspend fun run(system: String, params: JsonObject): String = withContext(Dispatchers.IO) {
        val workspace = workspaceId?.let { workspaces.getById(it) }
        if (workspace == null || workspace.type != WorkspaceType.LOCAL.name ||
            !owner.includes(workspace) || !authorized()
        ) {
            return@withContext context.getString(R.string.mingli_workspace_error)
        }
        if (!workspaces.hasLocalRuntime(workspace)) return@withContext context.getString(R.string.mingli_linux_error)

        val input = params.toString().encodeToByteArray()
        require(input.size <= 65536)
        val command = mingliCommand(system)
        val assets = context.assets
        val manifest = assets.open("mingli/files.sha256").bufferedReader().use { it.readLines() }
        val files = MingliFiles(manifest) { assets.open(it) }
        try {
            if (!workspaces.withBoundLocalFiles(workspace) { files.isInstalled(it) }) {
                workspaces.withLocalRuntime(workspace, authorized) { manager, current ->
                    files.install(manager.filesDir(current.root))
                }
            }
            val result = workspaces.executeCommand(
                expected = workspace,
                authorize = authorized,
                command = command,
                stdin = input,
                timeoutMillis = 60_000L,
                commandPathEntries = listOf("/usr/local/node/bin"),
                stdoutLimit = 2 * 1024 * 1024,
                verify = files::verify,
            )
            if (result.exitCode == 81) return@withContext context.getString(R.string.mingli_deps_error)
            val output = result.stdout.lineSequence().lastOrNull { it.isNotBlank() }
            if (result.exitCode != 0 || result.timedOut || output == null || result.truncated) {
                return@withContext context.getString(R.string.mingli_execution_error)
            }
            val chart = Json.parseToJsonElement(output) as? JsonObject
                ?: return@withContext context.getString(R.string.mingli_execution_error)
            val error = chart["error"]?.toString().orEmpty()
            when {
                "node 未安装" in error -> context.getString(R.string.mingli_node_error)
                "No module named" in error || "install-mingli.sh" in error -> context.getString(
                    R.string.mingli_deps_error
                )
                else -> output
            }
        } catch (_: MingliConflict) {
            context.getString(R.string.mingli_conflict)
        }
    }
}

internal fun mingliCommand(system: String): String {
    require(system.matches(Regex("[a-zA-Z0-9_\\u4e00-\\u9fff]{1,48}"))) { "Invalid chart system" }
    return """
        v=/workspace/.rikkahub/venv/bin/python
        test -x "${'$'}v" || exit 81
        "${'$'}v" -I -B -c 'import arcanite,flatlib,jhora,stellium,swisseph,lunar_python; from ichingshifa import Iching; from pathlib import Path; import sysconfig; assert (Path(sysconfig.get_path("purelib"))/"jhora/lang/msg_strings_en.txt").is_file()' || exit 81
        exec "${'$'}v" -I -B -c 'import sys,runpy; sys.path.insert(0,"/workspace/.rikkahub/mingli/py"); runpy.run_module("mingli_cli",run_name="__main__")' '$system' --params-file -
    """.trimIndent()
}

internal class MingliConflict : Exception("Workspace chart assets changed")

/** Files are seeded only when absent. Treat user edits as untrusted, never replace or execute them as a read tool. */
internal class MingliFiles(manifest: List<String>, private val openAsset: (String) -> InputStream) {
    private val removedLegacy = setOf(
        "js/de440s.bsp",
        "js/node-jhora-engine.js",
        "js/horoscope-engine.js",
        "js/lunar-engine.js",
    )
    private val assets = manifest.associate { line ->
        val name = line.substringAfter("  ")
        require(name.startsWith("mingli/") || name.startsWith("character/"))
        val path = name.substringAfter('/')
        require(path.split('/').all { it.isNotEmpty() && it != "." && it != ".." && '\\' !in it })
        path to (name to line.substringBefore("  "))
    }

    private fun directory(files: File): File {
        val root = files.canonicalFile
        return root.resolve(".rikkahub/mingli").also {
            safe(it.parentFile!!)
            safe(it)
        }
    }

    private fun safe(file: File) {
        if (Files.isSymbolicLink(file.toPath()) || file.canonicalFile != file.absoluteFile) throw MingliConflict()
    }

    fun isInstalled(files: File): Boolean {
        val dir = directory(files)
        return assets.keys.all { dir.resolve(it).isFile }
    }

    fun install(files: File) {
        val dir = directory(files)
        assets.forEach { (path, asset) ->
            val target = dir.resolve(path)
            var parent = dir
            for (part in path.split('/').dropLast(1)) {
                parent = parent.resolve(part)
                safe(parent)
            }
            safe(target)
            if (!target.exists()) {
                val folder = target.parentFile!!
                check(folder.mkdirs() || folder.isDirectory)
                val temp = File.createTempFile(".seed-", ".tmp", folder)
                try {
                    openAsset(asset.first).use { source -> temp.outputStream().use { source.copyTo(it) } }
                    Files.move(temp.toPath(), target.toPath())
                } finally {
                    temp.delete()
                }
            }
        }
    }

    fun verify(files: File) {
        val dir = directory(files)
        val dirs = assets.keys.flatMap { path ->
            val segments = path.split('/')
            (1 until segments.size).map { segments.take(it).joinToString("/") }
        }.toSet()
        var count = 0
        for (file in dir.walkTopDown().onEnter {
            safe(it)
            if (it != dir && it.relativeTo(dir).invariantSeparatorsPath !in dirs) throw MingliConflict()
            true
        }) {
            if (file.isDirectory) continue
            safe(file)
            val rel = file.relativeTo(dir).invariantSeparatorsPath
            if (rel in removedLegacy) continue
            val expected = assets[rel] ?: throw MingliConflict()
            if (!file.isFile || file.length() > 40L * 1024 * 1024) throw MingliConflict()
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    if (Thread.interrupted()) throw InterruptedException()
                    val n = input.read(buf)
                    if (n < 0) break
                    digest.update(buf, 0, n)
                }
            }
            if (digest.digest().toHexString() != expected.second) throw MingliConflict()
            count++
        }
        if (count != assets.size) throw MingliConflict()
    }
}
