package me.rerere.rikkahub.data.sync

import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.db.entity.WorkspaceEntity
import java.io.File
import java.nio.file.Files

internal data class WorkspaceBackupOwner(val type: String, val entityId: String)
internal data class WorkspaceBackupEntry(val owner: WorkspaceBackupOwner, val relativePath: String)

/** Names and on-disk roots never identify an owner. Orphaned/unknown owners retain all local files. */
internal fun workspaceBackupOwner(workspace: WorkspaceEntity, settings: Settings): WorkspaceBackupOwner {
    val entityId = when (workspace.owner) {
        "chat" -> settings.assistants.firstOrNull { it.workspaceId?.toString() == workspace.id }?.id?.toString()
        "group" -> settings.groups.firstOrNull { it.workspaceId?.toString() == workspace.id }?.id?.toString()
        "character" -> settings.characters.firstOrNull { it.workspaceId?.toString() == workspace.id }?.id?.toString()
        "pulse" -> "default".takeIf { settings.pulse.workspaceId?.toString() == workspace.id }
        else -> null
    }
    return if (entityId != null) {
        WorkspaceBackupOwner(requireNotNull(workspace.owner), entityId)
    } else {
        WorkspaceBackupOwner("unassigned", workspace.id)
    }
}

/** Select only local user files; neither rootfs nor linked directories/files are traversed. */
internal fun workspaceBackupFiles(
    filesDir: File,
    workspaces: List<WorkspaceEntity>,
    settings: Settings,
): Sequence<Pair<File, String>> = sequence {
    val base = File(filesDir, "workspaces")
    if (!base.isDirectory || Files.isSymbolicLink(base.toPath())) return@sequence
    for (workspace in workspaces.sortedBy { it.id }) {
        if (!workspace.capabilities().localFiles) continue
        if (Files.isSymbolicLink(File(base, workspace.root).toPath())) continue
        val directory = PendingRestore.resolveInside(base, workspace.root)
        val filesRoot = File(directory, "files")
        if (!filesRoot.isDirectory || Files.isSymbolicLink(filesRoot.toPath())) continue
        val owner = workspaceBackupOwner(workspace, settings)
        for (file in filesRoot.walkTopDown().onEnter { !Files.isSymbolicLink(it.toPath()) }) {
            if (!file.isFile || Files.isSymbolicLink(file.toPath())) continue
            val relative = file.relativeTo(filesRoot).invariantSeparatorsPath
            PendingRestore.resolveInside(filesRoot, relative)
            val name = "workspaces/${owner.type}/${owner.entityId}/files/$relative"
            require(parseWorkspaceBackupEntry(name) != null)
            yield(file to name)
        }
    }
}

/** Unknown sections (including linux/) are ignored; unsafe paths are rejected, never normalized. */
internal fun parseWorkspaceBackupEntry(name: String): WorkspaceBackupEntry? {
    if (!name.startsWith("workspaces/")) return null
    val path = name.removeSuffix("/")
    val parts = path.split('/')
    require('\\' !in path && parts.none { it.isBlank() || it == "." || it == ".." }) {
        "Invalid workspace backup path: $name"
    }
    if (parts.size < 5 || parts[1] !in setOf("unassigned", "chat", "group", "character", "pulse") ||
        parts[3] != "files") {
        return null
    }
    return WorkspaceBackupEntry(WorkspaceBackupOwner(parts[1], parts[2]), parts.drop(4).joinToString("/"))
}

/** Built exclusively from the staged Settings and staged DB, never from the live installation. */
internal class WorkspaceRestoreIndex(private val settings: Settings, workspaces: List<WorkspaceEntity>) {
    private val workspaces = workspaces.associateBy { it.id }

    fun relativeDestination(entry: WorkspaceBackupEntry): String? {
        val id = entry.owner.entityId
        val workspaceId = when (entry.owner.type) {
            "unassigned" -> id
            "chat" -> settings.assistants.firstOrNull { it.id.toString() == id }?.workspaceId?.toString()
            "group" -> settings.groups.firstOrNull { it.id.toString() == id }?.workspaceId?.toString()
            "character" -> settings.characters.firstOrNull { it.id.toString() == id }?.workspaceId?.toString()
            "pulse" -> settings.pulse.workspaceId?.toString().takeIf { id == "default" }
            else -> null
        } ?: return null
        val workspace = workspaces[workspaceId]?.takeIf { it.capabilities().localFiles } ?: return null
        if (entry.owner.type != "unassigned" && workspace.owner != entry.owner.type) return null
        // root is a directory name, not a path supplied by the archive.
        require(workspace.root.isNotBlank() && workspace.root !in setOf(".", "..") &&
            '/' !in workspace.root && '\\' !in workspace.root) { "Invalid workspace root" }
        return "workspaces/${workspace.root}/files/${entry.relativePath}"
    }
}

/** Also protects imported/older configs that contain WORKSPACES without DATABASE. */
internal fun <T> List<T>.withWorkspaceDatabaseDependency(database: T, workspaces: T): List<T> =
    if (workspaces in this && database !in this) this + database else this
