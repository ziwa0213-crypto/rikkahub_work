package me.rerere.rikkahub.service.shizuku

import android.content.Context
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import me.rerere.rikkahub.data.db.entity.WorkspaceEntity
import me.rerere.rikkahub.data.repository.WorkspaceRepository
import me.rerere.workspace.WorkspaceFileSystem
import me.rerere.workspace.WorkspaceManager
import me.rerere.workspace.WorkspaceType
import java.io.ByteArrayInputStream
import java.io.File
import kotlin.uuid.Uuid

/** Captures a files binding, never a device path supplied by the model. */
internal class ShizukuWorkspaceAccess(
    private val context: Context,
    private val repository: WorkspaceRepository,
    private val expected: WorkspaceEntity,
    private val actorStillBound: suspend () -> Boolean,
    // Only used while executeCommand holds the owning workspace's shared permit.
    // Do not acquire a nested permit: a queued writer must not deadlock the running shell.
    private val shellFilesRoot: File? = null,
) {
    private val files = WorkspaceFileSystem()

    suspend fun validate() {
        if (shellFilesRoot != null) check(ShizukuBridge.enabled("proot")) { "Container bridge disabled." }
        val current = repository.getById(expected.id)
        require(
            actorStillBound() && current?.root == expected.root && current.owner == expected.owner &&
                current.type == WorkspaceType.LOCAL.name
        ) { "Workspace binding changed or is unavailable." }
    }

    private suspend fun <T> withFiles(block: (File) -> T): T {
        validate()
        return if (shellFilesRoot != null) block(shellFilesRoot) else repository.withBoundLocalFiles(expected, block)
    }

    suspend fun install(path: String): ShizukuOutput? {
        val relative = relativePath(path)
        require(relative.endsWith(".apk", true)) { "Expected an APK in workspace files." }
        val temporary = "/data/local/tmp/rikkahub-${Uuid.random()}.apk"
        val input = withFiles { root ->
            val file = files.resolve(root, relative)
            require(file.isFile && file.length() in 1..(128L * 1024 * 1024)) { "Expected an APK of at most 128 MiB." }
            file.inputStream()
        }
        return input.use {
            try {
                check(ShizukuBridge.uploadApk(input, temporary)) { "APK transfer failed or exceeded 128 MiB." }
                validate()
                ShizukuBridge.execute(listOf("pm", "install", "-r", temporary), 120_000)
            } finally {
                withContext(NonCancellable) { ShizukuBridge.removeTemporary(temporary) }
            }
        }
    }

    suspend fun record(seconds: Int, path: String): ShizukuOutput? {
        require(seconds in 1..180)
        val relative = relativePath(path)
        require(relative.endsWith(".mp4", true)) { "Expected an MP4 destination in workspace files." }
        // Validate containment before recording as well as immediately before writing.
        withFiles { files.resolve(it, relative) }
        val temporary = "/data/local/tmp/rikkahub-${Uuid.random()}.mp4"
        return try {
            val result = ShizukuBridge.execute(
                listOf("screenrecord", "--time-limit", "$seconds", temporary),
                seconds * 1000L + 30_000
            )
            if (result == null || result.exitCode != 0) return result
            val bytes = ShizukuBridge.downloadRecording(temporary) ?: return null
            check(ShizukuBridge.enabled("screen_record")) { "Screen recording was disabled." }
            val entry = withFiles { root ->
                ByteArrayInputStream(bytes).use { files.importBytes(root, relative, it) }
            }
            ShizukuOutput(0, ("${WorkspaceManager.ROOTFS_WORKSPACE_DIR}/${entry.path}\n").toByteArray(), false)
        } finally {
            withContext(NonCancellable) { ShizukuBridge.removeTemporary(temporary) }
        }
    }

    fun requireInstalled(packageName: String): String {
        require(ShizukuCommandPolicy.packageName(packageName)) { "Invalid package name." }
        context.packageManager.getPackageInfo(packageName, 0)
        return packageName
    }

    suspend fun executeFromShell(argv: List<String>): ShizukuOutput? {
        if (!ShizukuBridge.enabled("proot") || !ShizukuCommandPolicy.validArguments(argv)) return null
        validate()
        if (argv.size == 4 && argv.take(3) == listOf("pm", "install", "-r")) {
            return install(argv[3].also { require(it.startsWith("${WorkspaceManager.ROOTFS_WORKSPACE_DIR}/")) })
        }
        if (argv.size == 4 && argv.take(2) == listOf("screenrecord", "--time-limit")) {
            return record(
                argv[2].toInt(),
                argv[3].also { require(it.startsWith("${WorkspaceManager.ROOTFS_WORKSPACE_DIR}/")) }
            )
        }
        val capability = ShizukuCommandPolicy.capability(argv) ?: return null
        if (capability == "install_apk" || capability == "force_stop") requireInstalled(argv.last())
        if (capability == "open_app") requireInstalled(argv[2])
        return ShizukuBridge.execute(argv, limit = if (capability ==
            "screenshot") {
            32 * 1024 * 1024
        } else {
            4 * 1024 * 1024
        })
    }

    companion object {
        internal fun relativePath(path: String): String {
            val relative = path.removePrefix("${WorkspaceManager.ROOTFS_WORKSPACE_DIR}/")
            require(relative.isNotBlank() && !relative.startsWith('/') && '\\' !in relative &&
                relative.split(
                    '/'
                ).none { it == ".." } && relative.none { it == '\u0000' || it == '\r' || it == '\n' }) {
                "Expected a path inside the bound workspace files area."
            }
            return relative
        }
    }
}
