package me.rerere.rikkahub.data.st.runtime

import android.content.Context
import kotlinx.coroutines.runInterruptible
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.UiMode
import me.rerere.rikkahub.data.db.entity.WorkspaceEntity
import me.rerere.rikkahub.data.model.GROUP_CHAT_ASSISTANT_ID
import me.rerere.rikkahub.data.model.PULSE_ASSISTANT_ID
import me.rerere.rikkahub.data.model.WorkspaceOwnerScope
import me.rerere.rikkahub.data.repository.WorkspaceRepository
import me.rerere.workspace.NodeArchive
import me.rerere.workspace.WorkspaceBackgroundCommand
import me.rerere.workspace.rootfs.RootfsArch
import java.io.File
import java.io.IOException
import java.net.URL
import java.nio.file.Files
import java.util.UUID
import javax.net.ssl.HttpsURLConnection

internal data class NodeBinding(val actor: String, val id: String, val scope: WorkspaceOwnerScope)

internal fun Settings.nodeBinding(assistantId: String? = null, conversationId: String? = null): NodeBinding? {
    val actor = assistantId ?: when (uiMode) {
        UiMode.CHAT -> this.assistantId.toString()
        UiMode.ROLE -> characterId?.toString() ?: return null
        UiMode.GROUP -> GROUP_CHAT_ASSISTANT_ID.toString()
        UiMode.PULSE -> PULSE_ASSISTANT_ID.toString()
    }
    if (actor == GROUP_CHAT_ASSISTANT_ID.toString()) {
        val group = groups.singleOrNull { g ->
            conversationId == null ||
                g.conversationIds.any { it.toString() == conversationId }
        }
        return group?.workspaceId?.let { NodeBinding(group.id.toString(), it.toString(), WorkspaceOwnerScope.GROUP) }
    }
    if (actor == PULSE_ASSISTANT_ID.toString()) {
        return pulse.workspaceId?.let { NodeBinding(actor, it.toString(), WorkspaceOwnerScope.PULSE) }
    }
    characters.firstOrNull { it.id.toString() == actor }?.let { char ->
        return char.workspaceId?.let { NodeBinding(actor, it.toString(), WorkspaceOwnerScope.CHARACTER) }
    }
    return assistants.firstOrNull { it.id.toString() == actor }?.workspaceId?.let {
        NodeBinding(actor, it.toString(), WorkspaceOwnerScope.CHAT)
    }
}

/** Only the workspace selected by the owner is ever touched. No rootfs provisioning, host fallback or global Node. */
internal class NodeRuntimeManager(
    private val app: Context,
    private val workspaces: WorkspaceRepository,
) {
    suspend fun resolve(binding: NodeBinding?): WorkspaceEntity? {
        if (binding == null) return null
        return workspaces.getById(binding.id)?.takeIf { binding.scope.includes(it) && workspaces.hasLocalRuntime(it) }
    }

    suspend fun install(workspace: WorkspaceEntity, authorized: suspend () -> Boolean) {
        workspaces.withLocalRuntime(workspace, authorized) { manager, current ->
            val arch = requireNotNull(RootfsArch.current())
            runInterruptible {
                val file = File.createTempFile("node-", ".tar.xz", app.cacheDir)
                try {
                    download(file, arch)
                    NodeArchive.install(manager, current.root, file, arch)
                } finally {
                    file.delete()
                }
            }
        }
        check(probe(workspace, authorized))
    }

    suspend fun probe(workspace: WorkspaceEntity, authorized: suspend () -> Boolean): Boolean {
        val result = workspaces.executeCommand(
            workspace,
            authorized,
            "/usr/local/node/bin/node --version",
            null,
            15_000,
            listOf("/usr/local/node/bin"),
        )
        return !result.timedOut && result.exitCode == 0 && result.stdout.trim() == NodeArchive.VERSION
    }

    suspend fun start(
        workspace: WorkspaceEntity,
        token: String,
        authorized: suspend () -> Boolean,
        onStart: (WorkspaceBackgroundCommand) -> Unit,
    ) {
        TavernRuntimeAssets.ensure(app)
        workspaces.withLocalRuntime(workspace, authorized) { manager, current ->
            check(token.matches(Regex("[a-f0-9]{64}")))
            val linux = manager.linuxDir(current.root).canonicalFile
            val local = linux.resolve("usr/local/node")
            require(local.canonicalFile == local && local.resolve("bin/node").isFile)
            val host = Files.createTempDirectory(local.toPath(), ".host-").toFile()
            try {
                stage("st-runtime/node-host", host)
                val rootfsHost = "/usr/local/node/${host.name}"
                // Avoid putting the port credential in argv, the workspace files area, or logs.
                val secret = host.resolve(".token")
                secret.writeText(token)
                val command = """
                    cd '$rootfsHost' || exit 1
                    export PATH='$NODE_PATH_PREFIX'
                    RIKKA_NODE_TOKEN=$(cat .token) || exit 1
                    rm -f .token
                    test -n "${'$'}RIKKA_NODE_TOKEN" || exit 1
                    export RIKKA_NODE_TOKEN RIKKA_NODE_PORT=18181 RIKKA_NODE_MAX_BODY_BYTES=2097152
                    exec /usr/local/node/bin/node server-bootstrap.cjs
                """.trimIndent()
                check(authorized())
                val process = manager.startBackgroundCommand(
                    current.root,
                    command,
                    "",
                    "tavern-${UUID.randomUUID()}",
                    current.shellCompatibilityMode
                )
                onStart(object : WorkspaceBackgroundCommand by process {
                    override fun kill() {
                        try {
                            process.kill()
                        } finally {
                            removeHost(host)
                        }
                    }
                })
            } catch (e: Throwable) {
                removeHost(host)
                throw e
            }
        }
    }

    private fun removeHost(dir: File) {
        if (Files.isDirectory(dir.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            dir.listFiles()?.forEach(::removeHost)
        }
        dir.delete()
    }

    private fun stage(path: String, dir: File) {
        val relative = path.removePrefix("st-runtime/")
        val source = TavernRuntimeAssets.runtimeDir(app).resolve(relative).canonicalFile
        check(source.isDirectory) { "Tavern runtime assets are not installed" }
        copyDirectory(source, dir)
    }

    private fun copyDirectory(source: File, destination: File) {
        check(!Files.isSymbolicLink(source.toPath()))
        check(destination.mkdirs() || destination.isDirectory)
        source.listFiles().orEmpty().forEach { child ->
            check(!Files.isSymbolicLink(child.toPath()))
            val target = destination.resolve(child.name)
            if (child.isDirectory) {
                copyDirectory(child, target)
            } else {
                child.inputStream().use { input -> target.outputStream().use { output -> input.copyTo(output) } }
            }
        }
    }

    private fun download(file: File, arch: RootfsArch) {
        val suffix = "${NodeArchive.VERSION}/${NodeArchive.fileName(arch)}"
        for (base in listOf("https://nodejs.org/dist/", "https://mirrors.tuna.tsinghua.edu.cn/nodejs-release/")) {
            val conn = URL(base + suffix).openConnection() as HttpsURLConnection
            try {
                conn.connectTimeout = 15_000
                conn.readTimeout = 45_000
                conn.instanceFollowRedirects = false
                if (conn.responseCode != 200) continue
                conn.inputStream.use { input ->
                    file.outputStream().use { output ->
                        val buf = ByteArray(65536)
                        var size = 0
                        while (true) {
                            if (Thread.interrupted()) throw InterruptedException()
                            val n = input.read(buf)
                            if (n < 0) break
                            size += n
                            if (size > 48 * 1024 * 1024) throw IOException("Node archive too large")
                            output.write(buf, 0, n)
                        }
                    }
                }
                if (NodeArchive.verify(file, arch)) return
            } catch (_: IOException) {
                if (Thread.interrupted()) throw InterruptedException()
            } finally {
                conn.disconnect()
            }
        }
        error("Node download or SHA-256 verification failed")
    }

    companion object {
        const val DEFAULT_PORT = 18181
        const val NODE_PATH_PREFIX = "/usr/local/node/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
    }
}
