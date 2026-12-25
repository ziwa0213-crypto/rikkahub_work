package me.rerere.rikkahub.data.repository

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.workspace.WorkspaceActivityGate
import me.rerere.rikkahub.data.db.dao.WorkspaceDAO
import me.rerere.rikkahub.data.db.entity.WorkspaceEntity
import me.rerere.rikkahub.data.model.SshJumpHostDraft
import me.rerere.rikkahub.data.model.SshJumpHostSettings
import me.rerere.rikkahub.data.model.SshWorkspaceDraft
import me.rerere.rikkahub.data.model.SshWorkspaceSettings
import me.rerere.rikkahub.data.model.normalizeGroupData
import me.rerere.rikkahub.data.model.WorkspaceOwnerScope
import me.rerere.rikkahub.data.model.WorkspaceStorageMount
import me.rerere.rikkahub.data.model.normalizeStorageMountPath
import me.rerere.rikkahub.utils.JsonInstant
import me.rerere.rikkahub.utils.SecretCipher
import me.rerere.workspace.RootfsInstallProgress
import me.rerere.workspace.RootfsInstaller
import me.rerere.workspace.WorkspaceBackend
import me.rerere.workspace.WorkspaceBackgroundCommand
import me.rerere.workspace.WorkspaceCommandResult
import me.rerere.workspace.WorkspaceFileEntry
import me.rerere.workspace.WorkspaceBindMount
import me.rerere.workspace.WorkspaceLayout
import me.rerere.workspace.WorkspaceManager
import me.rerere.workspace.WorkspaceShellStatus
import me.rerere.workspace.WorkspaceStorageArea
import me.rerere.workspace.WorkspaceType
import me.rerere.workspace.rootfs.EntrySpec
import me.rerere.workspace.rootfs.RootfsEntry
import me.rerere.workspace.rootfs.RootfsStamp
import me.rerere.workspace.ssh.SshAuthType
import me.rerere.workspace.ssh.SshConnectionConfig
import me.rerere.workspace.ssh.SshConnectionPool
import me.rerere.workspace.ssh.SshJumpHostConfig
import me.rerere.workspace.ssh.SshProbeResult
import me.rerere.workspace.ssh.SshShell
import me.rerere.workspace.ssh.SshWorkspaceBackend
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlin.uuid.Uuid

/** Repository facade for local Rootfs-backed and remote SSH workspaces. */
class WorkspaceRepository internal constructor(
    private val dao: WorkspaceDAO,
    private val manager: WorkspaceManager,
    private val rootfsInstaller: RootfsInstaller,
    private val updateSettings: suspend ((Settings) -> Settings) -> Unit,
    private val sshPool: SshConnectionPool?,
    private val activityGate: WorkspaceActivityGate,
) {
    internal constructor(
        dao: WorkspaceDAO,
        manager: WorkspaceManager,
        rootfsInstaller: RootfsInstaller,
        settingsStore: SettingsStore,
        sshPool: SshConnectionPool,
    ) : this(
        dao,
        manager,
        rootfsInstaller,
        { transform -> settingsStore.update(transform) },
        sshPool,
        WorkspaceActivityGate(),
    )

    constructor(
        dao: WorkspaceDAO,
        manager: WorkspaceManager,
        rootfsInstaller: RootfsInstaller,
        updateSettings: suspend ((Settings) -> Settings) -> Unit,
    ) : this(dao, manager, rootfsInstaller, updateSettings, null, WorkspaceActivityGate())

    // Short cross-workspace metadata operations only. Always acquire the ID gate BEFORE this mutex.
    // Never wait for a gate or run a command/installation/recursive deletion while holding it.
    private val lifecycleMutex = Mutex()

    fun listFlow(): Flow<List<WorkspaceEntity>> = dao.listFlow()

    /** Short local transfers share the ID permit. Shell IPC already owns its command's permit. */
    internal suspend fun <T> withBoundLocalFiles(expected: WorkspaceEntity, block: (File) -> T): T =
        withContext(Dispatchers.IO) {
            activityGate.withShared(expected.id) {
                val current = dao.getById(expected.id)
                require(current?.root == expected.root && current.owner == expected.owner &&
                    current.type == WorkspaceType.LOCAL.name) { "Workspace binding changed." }
                block(manager.filesDir(expected.root))
            }
        }

    // Never enter another gate from the callback. Revalidate after waiting, not just in the UI.
    internal suspend fun <T> withLocalRuntime(
        expected: WorkspaceEntity,
        authorize: suspend () -> Boolean,
        block: suspend (WorkspaceManager, WorkspaceEntity) -> T,
    ): T = withContext(Dispatchers.IO) {
        activityGate.withExclusive(expected.id) {
            block(manager, requireReadyLocal(expected, authorize))
        }
    }

    /** Allow stopping our own process after unbinding/deletion too. No storage lookup or creation. */
    internal suspend fun stopRuntime(id: String, process: WorkspaceBackgroundCommand) = withContext(Dispatchers.IO) {
        activityGate.withExclusive(id, timeoutMillis = Long.MAX_VALUE) { process.kill() }
    }

    private suspend fun requireReadyLocal(
        expected: WorkspaceEntity,
        authorize: suspend () -> Boolean,
    ): WorkspaceEntity {
        val latest = dao.getById(expected.id)
        require(latest != null && latest.root == expected.root && latest.owner == expected.owner &&
            latest.type == WorkspaceType.LOCAL.name && latest.sharedRootfsFrom == null && authorize()) {
            "Workspace binding changed."
        }
        require(latest.shellStatus == WorkspaceShellStatus.READY.name && manager.hasRootfs(latest.root)) {
            "Install Linux (rootfs) in this workspace first."
        }
        return latest
    }

    /** Scoped, non-interactive command. Stdin carries the data, never interpolate model input into shell code. */
    internal suspend fun executeCommand(
        expected: WorkspaceEntity,
        authorize: suspend () -> Boolean,
        command: String,
        stdin: ByteArray?,
        timeoutMillis: Long,
        commandPathEntries: List<String>,
        stdoutLimit: Int = me.rerere.workspace.MAX_OUTPUT_CHARS,
        verify: (File) -> Unit = {},
    ): WorkspaceCommandResult = activityGate.withShared(expected.id) {
        val latest = requireReadyLocal(expected, authorize)
        runInterruptible(Dispatchers.IO) {
            verify(manager.filesDir(latest.root))
            manager.executeCommand(
                root = latest.root, command = command, timeoutMillis = timeoutMillis, stdin = stdin,
                shellCompatibilityMode = latest.shellCompatibilityMode, commandPathEntries = commandPathEntries,
                stdoutLimit = stdoutLimit,
            )
        }
    }

    internal suspend fun hasLocalRuntime(workspace: WorkspaceEntity): Boolean = withContext(Dispatchers.IO) {
        workspace.type == WorkspaceType.LOCAL.name && workspace.shellStatus == WorkspaceShellStatus.READY.name &&
            workspace.sharedRootfsFrom == null && manager.hasRootfs(workspace.root)
    }

    suspend fun checkIntegrity() = withContext(Dispatchers.IO) {
        val ids = lifecycleMutex.withLock { dao.getAll().map { it.id } }
        // Acquire each ID outside the global mutex; active installs must not be diagnosed as broken.
        for (id in ids) {
            activityGate.withExclusive(id) {
                lifecycleMutex.withLock {
                    val workspace = dao.getById(id) ?: return@withLock
                    if (workspace.sharedRootfsFrom != null && workspace.capabilities().localFiles) {
                        dao.upsert(
                            workspace.copy(
                                sharedRootfsFrom = null,
                                shellStatus = WorkspaceShellStatus.DISABLED.name,
                                updatedAt = System.currentTimeMillis(),
                            )
                        )
                    }
                }
            }
        }
        for (id in ids) {
            activityGate.withExclusive(id) {
                lifecycleMutex.withLock {
                    val workspace = dao.getById(id) ?: return@withLock
                    val firstPulse = dao.getAll().filter { it.owner == WorkspaceOwnerScope.PULSE.value }
                        .minWithOrNull(compareBy<WorkspaceEntity> { it.createdAt }.thenBy { it.id })
                    if (workspace.owner == WorkspaceOwnerScope.PULSE.value && firstPulse?.id != id) {
                        // Both locks are already held: do not call setOwner() recursively.
                        dao.upsert(workspace.copy(owner = null))
                        logIntegrityWarning("Converged Pulse workspace $id; kept ${firstPulse?.id}")
                    }
                    if (!workspace.capabilities().localFiles) return@withLock
                    val dir = manager.workspaceDir(workspace.root)
                    if (!dir.exists()) {
                        logIntegrityWarning("Workspace directory missing, marking as broken: id=${workspace.id}, root=${workspace.root}")
                        if (workspace.shellStatus != WorkspaceShellStatus.BROKEN.name) {
                            updateShellState(workspace.id, WorkspaceShellStatus.BROKEN.name)
                        }
                    } else if ((workspace.shellStatus == WorkspaceShellStatus.READY.name ||
                            workspace.shellStatus == WorkspaceShellStatus.INSTALLING.name) &&
                        !manager.hasRootfs(workspace.root)
                    ) {
                        logIntegrityWarning("Rootfs missing, resetting shell status: id=${workspace.id}")
                        updateShellState(workspace.id, WorkspaceShellStatus.DISABLED.name)
                    }
                }
            }
        }
        lifecycleMutex.withLock {
            val liveIds = dao.getAll().map { it.id }.toSet()
            updateSettings { settings -> settings.normalizeGroupData(liveIds) }
        }
    }

    // Diagnostics must not stop an integrity repair (including on a host JVM without Android Log).
    private fun logIntegrityWarning(message: String) { runCatching { Log.w(TAG, message) } }

    suspend fun getById(id: String): WorkspaceEntity? = withContext(Dispatchers.IO) {
        dao.getById(id)
    }

    suspend fun getByRoot(root: String): WorkspaceEntity? = withContext(Dispatchers.IO) {
        dao.getAll().firstOrNull { it.root == root }
    }

    /** Prepare a local terminal while keeping deletion/rootfs replacement serialized. */
    internal suspend fun prepareTerminalEnvironment(root: String, prepare: () -> Unit): Boolean =
        withContext(Dispatchers.IO) {
            val id = dao.getAll().firstOrNull { it.root == root }?.id ?: return@withContext false
            activityGate.withShared(id) {
                lifecycleMutex.withLock {
                    val workspace = dao.getById(id) ?: return@withLock false
                    if (workspace.root != root || !workspace.capabilities().localFiles ||
                        workspace.shellStatus != WorkspaceShellStatus.READY.name ||
                        !manager.hasRootfs(root)
                    ) return@withLock false
                    manager.ensureWorkspace(root)
                    prepare()
                    true
                }
            }
        }

    suspend fun cleanupTempDirs() = withContext(Dispatchers.IO) {
        val ids = lifecycleMutex.withLock { dao.getAll().map { it.id } }
        for (id in ids) {
            activityGate.withExclusive(id) {
                val workspace = lifecycleMutex.withLock { dao.getById(id) } ?: return@withExclusive
                if (workspace.capabilities().localFiles) {
                    manager.tempDir(workspace.root).let { if (it.exists()) it.deleteRecursively() }
                    manager.linuxDir(workspace.root).resolve("tmp").let { if (it.exists()) it.deleteRecursively() }
                    manager.linuxDir(workspace.root).resolve("var/tmp").let { if (it.exists()) it.deleteRecursively() }
                }
            }
        }
    }

    suspend fun create(name: String, owner: String? = null): WorkspaceEntity =
        withContext(Dispatchers.IO) {
            lifecycleMutex.withLock {
                require(owner == null || me.rerere.rikkahub.data.model.WorkspaceOwnerScope.entries.any { it.value == owner }) { "Invalid workspace owner" }
                if (owner == WorkspaceOwnerScope.PULSE.value) {
                    dao.getAll().filter { it.owner == WorkspaceOwnerScope.PULSE.value }
                        .minWithOrNull(compareBy<WorkspaceEntity> { it.createdAt }.thenBy { it.id })
                        ?.let { return@withLock it }
                }
                val finalName = name.trim().ifBlank { "Workspace" }
                require(!isNameTaken(finalName, excludeId = null)) {
                    "Workspace name already exists: $finalName"
                }
                val id = Uuid.random().toString()
                val now = System.currentTimeMillis()
                val workspace = WorkspaceEntity(
                    id = id,
                    name = finalName,
                    root = id,
                    createdAt = now,
                    updatedAt = now,
                    lastAccessAt = null,
                    owner = owner,
                    shellStatus = WorkspaceShellStatus.DISABLED.name,
                )
                manager.ensureWorkspace(workspace.root)
                dao.upsert(workspace)
                workspace
            }
        }

    /** Test an SSH draft without persisting it. */
    suspend fun probeSsh(id: String?, draft: SshWorkspaceDraft): SshProbeResult {
        val pool = sshPool ?: error("SSH workspace support is unavailable")
        val previous = id?.let { dao.getById(it)?.sshSettings() }
        return runInterruptible(Dispatchers.IO) {
            pool.probe(draft.toSettings(previous).toConnectionConfig())
        }
    }

    /** Create or update an SSH workspace. Credentials are encrypted before persistence. */
    suspend fun saveSsh(id: String?, draft: SshWorkspaceDraft): WorkspaceEntity =
        if (id == null) saveSshLocked(id, draft)
        else activityGate.withExclusive(id) { saveSshLocked(id, draft) }

    private suspend fun saveSshLocked(id: String?, draft: SshWorkspaceDraft): WorkspaceEntity {
        val saved = lifecycleMutex.withLock {
            val existing = id?.let { dao.getById(it) ?: error("Workspace not found: $it") }
            require(existing == null || existing.isSsh()) { "Not an SSH workspace: $id" }
            val finalName = draft.name.trim().ifBlank { "Workspace" }
            require(!isNameTaken(finalName, excludeId = id)) {
                "Workspace name already exists: $finalName"
            }
            val settings = draft.toSettings(existing?.sshSettings())
            val now = System.currentTimeMillis()
            val workspace = existing?.copy(
                name = finalName,
                sshConfig = JsonInstant.encodeToString(settings),
                shellStatus = WorkspaceShellStatus.READY.name,
                updatedAt = now,
            ) ?: Uuid.random().toString().let { newId ->
                WorkspaceEntity(
                    id = newId,
                    name = finalName,
                    root = newId,
                    shellStatus = WorkspaceShellStatus.READY.name,
                    createdAt = now,
                    updatedAt = now,
                    type = WorkspaceType.SSH.name,
                    sshConfig = JsonInstant.encodeToString(settings),
                )
            }
            dao.upsert(workspace)
            workspace
        }
        // Closing a remote connection may block: keep it outside the cross-workspace mutex.
        withContext(Dispatchers.IO) { sshPool?.close(saved.id) }
        return saved
    }

    suspend fun rename(id: String, name: String): Boolean = activityGate.withShared(id) {
        lifecycleMutex.withLock {
            val workspace = dao.getById(id) ?: return@withLock false
            val finalName = name.trim().ifBlank { workspace.name }
            require(!isNameTaken(finalName, excludeId = id)) {
                "Workspace name already exists: $finalName"
            }
            dao.upsert(workspace.copy(name = finalName, updatedAt = System.currentTimeMillis()))
            true
        }
    }

    suspend fun isNameTaken(name: String, excludeId: String?): Boolean {
        val target = name.trim()
        return dao.getAll().any { it.id != excludeId && it.name.trim() == target }
    }

    suspend fun setShellCompatibilityMode(id: String, enabled: Boolean) {
        activityGate.withShared(id) {
            lifecycleMutex.withLock {
                dao.setShellCompatibilityMode(id, enabled, System.currentTimeMillis())
            }
        }
    }

    suspend fun setOwner(id: String, owner: String?): Boolean = activityGate.withExclusive(id) {
        lifecycleMutex.withLock {
            require(owner == null || me.rerere.rikkahub.data.model.WorkspaceOwnerScope.entries.any { it.value == owner }) { "Invalid workspace owner" }
            val workspace = dao.getById(id) ?: return@withLock false
            dao.upsert(workspace.copy(owner = owner, updatedAt = System.currentTimeMillis()))
            true
        }
    }

    /**
     * 保存共享存储挂载列表, 路径规范化后按路径去重; 只对下次执行的命令和新开的终端生效。
     * 新加入的路径必须是可访问的目录, 已保存的路径不再校验, 这样 SD 卡拔出后仍能删除或修改其他条目。
     */
    suspend fun setStorageMounts(id: String, mounts: List<WorkspaceStorageMount>) = activityGate.withShared(id) {
        lifecycleMutex.withLock {
            val workspace = dao.getById(id) ?: error("Workspace not found: $id")
            require(workspace.capabilities().rootfs) { "Storage mounts are only available for local workspaces" }
            val savedPaths = workspace.storageMountList().mapTo(HashSet()) { it.path }
            val normalized = mounts
                .map { it.copy(path = normalizeStorageMountPath(it.path)) }
                .distinctBy { it.path }
            withContext(Dispatchers.IO) {
                normalized.filterNot { it.path in savedPaths }.forEach { mount ->
                    require(File(mount.path).isDirectory) {
                        "Folder does not exist, or all files access is not granted: ${mount.path}"
                    }
                }
            }
            dao.upsert(
                workspace.copy(
                    storageMounts = JsonInstant.encodeToString(normalized),
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun installRootfs(
        id: String,
        url: String,
        onProgress: (RootfsInstallProgress) -> Unit = {},
    ): Boolean = installRootfsUrl(id, url, null, onProgress)

    suspend fun installRootfsUrl(id: String, url: String, sha256: String?, onProgress: (RootfsInstallProgress) -> Unit = {}): Boolean =
        installRootfsWith(id) { rootfsInstaller.installUrl(it.root, url, sha256, onProgress) }

    suspend fun installRootfs(id: String, entry: RootfsEntry, onProgress: (RootfsInstallProgress) -> Unit = {}): Boolean =
        installRootfsWith(id) {
            if (entry.sha256.isBlank()) Log.w(TAG, "rootfs index unavailable, using builtin fallback; verified=0")
            rootfsInstaller.install(it.root, EntrySpec(entry), entry.sizeBytes, onProgress)
            Log.i(TAG, "rootfs installed id=${entry.id.value} verified=${if (entry.sha256.isBlank()) 0 else 1}")
        }

    suspend fun installLocalRootfs(
        id: String, fileName: String, sizeBytes: Long?, openStream: () -> InputStream,
        onProgress: (RootfsInstallProgress) -> Unit = {},
    ): Boolean = installRootfsWith(id) {
        rootfsInstaller.installLocal(it.root, fileName, sizeBytes, openStream, onProgress = onProgress)
        Log.i(TAG, "local rootfs installed; verified=0")
    }

    data class RootfsInfo(val installed: Boolean, val stamp: RootfsStamp?, val freeBytes: Long)

    suspend fun rootfsInfo(id: String): RootfsInfo = activityGate.withShared(id) {
        withContext(Dispatchers.IO) {
            val workspace = dao.getById(id)
            if (workspace == null || !workspace.capabilities().rootfs) return@withContext RootfsInfo(false, null, 0)
            RootfsInfo(manager.hasRootfs(workspace.root), manager.rootfsStamp(workspace.root), manager.workspaceDir(workspace.root).usableSpace)
        }
    }

    private suspend fun installRootfsWith(id: String, install: (WorkspaceEntity) -> Unit): Boolean = activityGate.withExclusive(
        id, busyMessage = "工作区仍有命令在执行，请先停止后再安装",
    ) {
        val workspace = dao.getById(id) ?: return@withExclusive false
        require(workspace.capabilities().rootfs) { "Rootfs is not available for ${workspace.type} workspaces" }
        updateShellState(workspace, WorkspaceShellStatus.INSTALLING.name)
        try {
            runInterruptible(Dispatchers.IO) {
                install(workspace)
            }
            updateShellState(workspace, WorkspaceShellStatus.READY.name)
            true
        } catch (e: CancellationException) {
            withContext(NonCancellable) { restoreShellState(workspace) }
            throw e
        } catch (e: InterruptedException) {
            withContext(NonCancellable) { restoreShellState(workspace) }
            throw CancellationException("Rootfs install cancelled").also { it.initCause(e) }
        } catch (e: Throwable) {
            withContext(NonCancellable + Dispatchers.IO) {
                updateShellState(
                    workspace,
                    if (manager.hasRootfs(workspace.root)) WorkspaceShellStatus.READY.name
                    else WorkspaceShellStatus.BROKEN.name,
                )
            }
            // Diagnostics must not prevent recovery or replace the original installation error.
            runCatching { Log.e(TAG, "installRootfs failed: workspace=${workspace.id}", e) }
            throw e
        }
    }

    suspend fun layout(id: String): WorkspaceLayout? = dao.getById(id)?.let { workspace ->
        if (workspace.isSsh()) {
            workspace.sshSettings()?.let { SshWorkspaceBackend.layoutOf(it.remoteDir) }
        } else {
            manager.layout(workspace.extraBindMounts())
        }
    }

    suspend fun listFiles(id: String, area: WorkspaceStorageArea, path: String): List<WorkspaceFileEntry> =
        readFromBackend(id) { it.listFiles(area, path) }

    suspend fun readText(id: String, path: String): String = readFromBackend(id) { it.readText(path) }

    suspend fun writeText(
        id: String,
        path: String,
        text: String,
        overwrite: Boolean,
    ): WorkspaceFileEntry = withBackend(id) { it.writeText(path, text, overwrite) }

    suspend fun readTextForPreview(
        id: String,
        area: WorkspaceStorageArea,
        path: String,
    ): String = readFromBackend(id) { backend ->
        when (area) {
            WorkspaceStorageArea.FILES -> backend.readText(path)
            WorkspaceStorageArea.LINUX -> {
                val size = backend.fileSize(area, path)
                require(size <= MAX_PREVIEW_BYTES) { "文件过大, 无法预览 ($size bytes)" }
                ByteArrayOutputStream().use { output ->
                    backend.exportFile(area, path, output)
                    output.toString(Charsets.UTF_8.name())
                }
            }
        }
    }

    suspend fun importFile(
        id: String,
        area: WorkspaceStorageArea,
        destinationPath: String,
        fileName: String,
        inputStream: InputStream,
    ): WorkspaceFileEntry = withBackend(id) {
        it.importFile(area, destinationPath, fileName, inputStream)
    }

    suspend fun createDirectory(
        id: String,
        area: WorkspaceStorageArea,
        path: String,
    ): WorkspaceFileEntry = withBackend(id) { it.createDirectory(area, path) }

    suspend fun fileSize(id: String, area: WorkspaceStorageArea, path: String): Long =
        readFromBackend(id) { it.fileSize(area, path) }

    suspend fun resolveFile(id: String, area: WorkspaceStorageArea, path: String): File? =
        activityGate.withShared(id) {
            withContext(Dispatchers.IO) {
                val workspace = dao.getById(id) ?: return@withContext null
                runCatching { backendOf(workspace).localFile(area, path) }.getOrNull()?.takeIf { it.isFile }
            }
        }

    suspend fun exportFile(
        id: String,
        area: WorkspaceStorageArea,
        path: String,
        outputStream: OutputStream,
    ) = readFromBackend(id) { it.exportFile(area, path, outputStream) }

    suspend fun rootfsFileSize(id: String, path: String): Long = absoluteFileSize(id, path)

    suspend fun resolveRootfsFile(id: String, path: String): File? = resolveAbsoluteFile(id, path)

    suspend fun rootfsShell(id: String): String = shell(id)

    suspend fun exportRootfsFile(id: String, path: String, outputStream: OutputStream) =
        exportAbsoluteFile(id, path, outputStream)

    suspend fun absoluteFileSize(id: String, path: String): Long = readFromBackend(id) { it.absoluteFileSize(path) }

    suspend fun resolveAbsoluteFile(id: String, path: String): File? = activityGate.withShared(id) {
        withContext(Dispatchers.IO) {
            val workspace = dao.getById(id) ?: return@withContext null
            runCatching { backendOf(workspace).localAbsoluteFile(path) }.getOrNull()?.takeIf { it.isFile }
        }
    }

    suspend fun shell(id: String): String = readFromBackend(id) { it.shell() }

    suspend fun writeAbsoluteText(
        id: String,
        path: String,
        text: String,
        overwrite: Boolean,
    ): WorkspaceFileEntry = withBackend(id) { it.writeAbsoluteText(path, text, overwrite) }

    suspend fun exportAbsoluteFile(id: String, path: String, outputStream: OutputStream) =
        readFromBackend(id) { it.exportAbsoluteFile(path, outputStream) }

    suspend fun deleteFile(
        id: String,
        area: WorkspaceStorageArea,
        path: String,
        recursive: Boolean,
    ): Boolean = withBackend(id) { it.deleteFile(area, path, recursive) }

    suspend fun moveFile(
        id: String,
        source: String,
        target: String,
        overwrite: Boolean,
    ): WorkspaceFileEntry = activityGate.withShared(id) {
        val workspace = dao.getById(id) ?: error("Workspace not found: $id")
        require(!workspace.isSsh()) { "Moving files is not supported by remote workspaces" }
        withContext(Dispatchers.IO) {
            manager.ensureWorkspace(workspace.root)
            manager.moveFile(workspace.root, source, target, overwrite)
        }
    }

    suspend fun executeCommand(
        id: String,
        command: String,
        cwd: String = "",
        timeoutMillis: Long = WorkspaceManager.DEFAULT_COMMAND_TIMEOUT_MS,
        stdin: ByteArray? = null,
        temporaryMounts: List<WorkspaceBindMount> = emptyList(),
        commandPathEntries: List<String> = emptyList(),
    ): WorkspaceCommandResult = readFromBackend(id) {
        it.executeCommand(command, cwd, timeoutMillis, stdin, temporaryMounts, commandPathEntries)
    }

    suspend fun delete(id: String): Boolean = withContext(Dispatchers.IO) {
        activityGate.withExclusive(id, busyMessage = "工作区仍有命令在执行，请先停止后再删除") {
            val workspace = dao.getById(id) ?: return@withExclusive false
            withContext(NonCancellable) {
                lifecycleMutex.withLock {
                    dao.deleteById(id)
                    cleanupAssistantReferences(id)
                }
                sshPool?.close(id)
                if (workspace.capabilities().localFiles) manager.deleteWorkspace(workspace.root)
            }
            true
        }
    }

    /** 在后台启动命令并立即返回, 进程的生命周期由调用方管理 */
    suspend fun startBackgroundCommand(
        id: String,
        command: String,
        cwd: String,
        taskId: String,
    ): WorkspaceBackgroundCommand = withBackend(id) { it.startBackgroundCommand(command, cwd, taskId) }

    /** 打开 SSH 工作区的交互式 shell, 阻塞到连接和 shell 都建立好, 不能在主线程调用 */
    fun openSshShell(workspace: WorkspaceEntity, columns: Int, rows: Int): SshShell {
        val backend = backendOf(workspace) as? SshWorkspaceBackend
            ?: error("Not an SSH workspace: ${workspace.id}")
        return backend.openShell(columns, rows)
    }

    private suspend fun cleanupAssistantReferences(workspaceId: String) {
        updateSettings { settings ->
            settings.copy(
                pulse = settings.pulse.copy(
                    workspaceId = settings.pulse.workspaceId?.takeUnless { it.toString() == workspaceId },
                    workspaceInitialized = if (settings.pulse.workspaceId?.toString() == workspaceId) false else settings.pulse.workspaceInitialized,
                    enableFileWrite = if (settings.pulse.workspaceId?.toString() == workspaceId) false else settings.pulse.enableFileWrite,
                    enableShell = if (settings.pulse.workspaceId?.toString() == workspaceId) false else settings.pulse.enableShell,
                ),
                assistants = settings.assistants.map { assistant ->
                    if (assistant.workspaceId?.toString() == workspaceId) assistant.copy(workspaceId = null) else assistant
                },
                characters = settings.characters.map { character ->
                    if (character.workspaceId?.toString() == workspaceId) character.copy(workspaceId = null, workspaceInitialized = false) else character
                },
                groups = settings.groups.map { group ->
                    if (group.workspaceId?.toString() == workspaceId) group.copy(workspaceId = null) else group
                },
            )
        }
    }

    private fun backendOf(workspace: WorkspaceEntity): WorkspaceBackend =
        if (workspace.isSsh()) {
            val pool = sshPool ?: error("SSH workspace support is unavailable")
            val settings = workspace.sshSettings() ?: error("SSH workspace config is missing: ${workspace.id}")
            SshWorkspaceBackend(pool, workspace.id, settings.toConnectionConfig())
        } else {
            manager.backend(workspace.root, workspace.shellCompatibilityMode, workspace.extraBindMounts())
        }

    private fun SshWorkspaceSettings.toConnectionConfig() = SshConnectionConfig(
        host = host,
        port = port,
        username = username,
        authType = authType,
        password = encryptedPassword?.let(::decryptSecret),
        privateKey = encryptedPrivateKey?.let(::decryptSecret),
        passphrase = encryptedPassphrase?.let(::decryptSecret),
        remoteDir = remoteDir,
        hostKey = hostKey,
        jumpHost = jumpHost?.let { jump ->
            SshJumpHostConfig(
                host = jump.host,
                port = jump.port,
                username = jump.username,
                authType = jump.authType,
                password = jump.encryptedPassword?.let(::decryptSecret),
                privateKey = jump.encryptedPrivateKey?.let(::decryptSecret),
                passphrase = jump.encryptedPassphrase?.let(::decryptSecret),
                hostKey = jump.hostKey,
            )
        },
    )

    /** 表单转成持久化配置并加密凭据。编辑时留空的凭据沿用 [previous] 的密文, 规则见 [encryptCredentials] */
    private fun SshWorkspaceDraft.toSettings(previous: SshWorkspaceSettings?): SshWorkspaceSettings {
        val normalizedRemoteDir = remoteDir.trim().trimEnd('/').ifEmpty { "/" }
        require(normalizedRemoteDir.startsWith("/")) { "Remote directory must be an absolute path" }
        require(host.isNotBlank()) { "Host is required" }
        require(username.isNotBlank()) { "Username is required" }
        require(port in 1..65535) { "Invalid port: $port" }
        val credentials = encryptCredentials(
            authType = authType,
            password = password,
            privateKey = privateKey,
            passphrase = passphrase,
            previous = previous?.let {
                EncryptedCredentials(it.encryptedPassword, it.encryptedPrivateKey, it.encryptedPassphrase)
            },
        )
        return SshWorkspaceSettings(
            host = host.trim(),
            port = port,
            username = username.trim(),
            authType = authType,
            remoteDir = normalizedRemoteDir,
            hostKey = hostKey,
            encryptedPassword = credentials.password,
            encryptedPrivateKey = credentials.privateKey,
            encryptedPassphrase = credentials.passphrase,
            jumpHost = jumpHost?.toSettings(previous?.jumpHost),
        )
    }

    private fun SshJumpHostDraft.toSettings(previous: SshJumpHostSettings?): SshJumpHostSettings {
        require(host.isNotBlank()) { "Jump host is required" }
        require(username.isNotBlank()) { "Jump host username is required" }
        require(port in 1..65535) { "Invalid jump host port: $port" }
        val credentials = encryptCredentials(
            authType = authType,
            password = password,
            privateKey = privateKey,
            passphrase = passphrase,
            previous = previous?.let {
                EncryptedCredentials(it.encryptedPassword, it.encryptedPrivateKey, it.encryptedPassphrase)
            },
        )
        return SshJumpHostSettings(
            host = host.trim(),
            port = port,
            username = username.trim(),
            authType = authType,
            hostKey = hostKey,
            encryptedPassword = credentials.password,
            encryptedPrivateKey = credentials.privateKey,
            encryptedPassphrase = credentials.passphrase,
        )
    }

    private class EncryptedCredentials(val password: String?, val privateKey: String?, val passphrase: String?)

    /**
     * 只保留当前认证方式需要的凭据并加密, 留空的沿用 [previous] 的密文;
     * 私钥口令跟随私钥: 换了新私钥就以表单为准, 沿用旧私钥时口令留空也沿用。
     */
    private fun encryptCredentials(
        authType: SshAuthType,
        password: String,
        privateKey: String,
        passphrase: String,
        previous: EncryptedCredentials?,
    ): EncryptedCredentials {
        val keepPrivateKey = privateKey.isBlank()
        return EncryptedCredentials(
            password = if (authType == SshAuthType.PASSWORD) {
                password.takeIf { it.isNotEmpty() }?.let(SecretCipher::encrypt) ?: previous?.password
            } else {
                null
            },
            privateKey = if (authType == SshAuthType.PRIVATE_KEY) {
                privateKey.takeIf { it.isNotBlank() }?.let { SecretCipher.encrypt(it.trim()) } ?: previous?.privateKey
            } else {
                null
            },
            passphrase = when {
                authType != SshAuthType.PRIVATE_KEY -> null
                passphrase.isNotEmpty() -> SecretCipher.encrypt(passphrase)
                keepPrivateKey -> previous?.passphrase
                else -> null
            },
        )
    }

    private fun decryptSecret(value: String): String = try {
        SecretCipher.decrypt(value)
    } catch (e: Exception) {
        throw IOException(
            "Saved SSH credentials cannot be decrypted (for example after restoring a backup on another device). " +
                "Re-enter them in the workspace settings.",
            e,
        )
    }

    private suspend fun <T> readFromBackend(id: String, block: (WorkspaceBackend) -> T): T {
        return try {
            activityGate.withShared(id) {
                // A queued delete or SSH reconfiguration may have completed while we waited.
                val workspace = dao.getById(id) ?: error("Workspace not found: $id")
                runInterruptible(Dispatchers.IO) { block(backendOf(workspace)) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            throw e
        }
    }

    private suspend fun <T> withBackend(id: String, block: (WorkspaceBackend) -> T): T =
        readFromBackend(id, block)

    private suspend fun restoreShellState(workspace: WorkspaceEntity) {
        updateShellState(workspace.id, workspace.shellStatus)
    }

    private suspend fun updateShellState(workspace: WorkspaceEntity, shellStatus: String) {
        updateShellState(workspace.id, shellStatus)
    }

    private suspend fun updateShellState(workspaceId: String, shellStatus: String) {
        dao.updateShellStatus(
            id = workspaceId,
            shellStatus = shellStatus,
            updatedAt = System.currentTimeMillis(),
        )
    }

    companion object {
        private const val TAG = "WorkspaceRepository"
        private const val MAX_PREVIEW_BYTES = 512L * 1024
    }
}
