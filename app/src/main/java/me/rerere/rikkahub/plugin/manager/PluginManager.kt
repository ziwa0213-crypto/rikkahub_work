package me.rerere.rikkahub.plugin.manager

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import me.rerere.ai.core.Tool
import me.rerere.rikkahub.AppScope
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.plugin.loader.PluginSandbox
import me.rerere.rikkahub.plugin.loader.PluginToolNaming
import me.rerere.rikkahub.plugin.model.PluginFolder
import me.rerere.rikkahub.plugin.model.PluginInfo
import me.rerere.rikkahub.plugin.provider.PluginToolProvider
import me.rerere.rikkahub.plugin.repository.Installation
import me.rerere.rikkahub.plugin.repository.PluginIndex
import me.rerere.rikkahub.plugin.repository.PluginRepository
import me.rerere.rikkahub.plugin.scanner.PluginScanner
import java.io.InputStream
import java.util.UUID

internal data class PluginCatalog(
    val plugins: List<PluginInfo> = emptyList(),
    val folders: List<PluginFolder> = emptyList(),
)

class PluginManager internal constructor(
    private val repo: PluginRepository,
    private val permitted: () -> Boolean,
) {
    private val lock = Mutex()
    private val runtimeEpoch = AtomicLong()
    private val pluginEpochs = ConcurrentHashMap<String, AtomicLong>()
    private fun epoch(id: String) = pluginEpochs.getOrPut(id) { AtomicLong() }
    internal fun isEnabled() = permitted()
    private val sandbox = PluginSandbox()
    private val catalog = MutableStateFlow(PluginCatalog())
    internal val entries = catalog.asStateFlow()
    internal val activeCount: Int get() = sandbox.size

    internal fun observe(store: SettingsStore, scope: AppScope) {
        scope.launch(Dispatchers.IO) {
            store.settingsFlow.map { !it.init && it.experimentalPluginSystem }.distinctUntilChanged().collect {
                if (!it) shutdown()
            }
        }
    }

    internal suspend fun shutdown() {
        runtimeEpoch.incrementAndGet()
        sandbox.destroy()
        lock.withLock { catalog.value = PluginCatalog() }
    }

    private suspend fun <T> update(block: (PluginIndex) -> T): T = withContext(Dispatchers.IO) {
        lock.withLock {
            check(permitted()) { "Plugin system disabled" }
            block(repo.read())
        }
    }

    private fun publish(index: PluginIndex, save: Boolean = false): PluginCatalog {
        val items = index.plugins.map(repo::inspect)
        val invalid = items.filter { it.loadError != null }.map { it.manifest.id }.toSet()
        invalid.forEach { epoch(it).incrementAndGet(); sandbox.destroy(it) }
        val corrected = if (invalid.isEmpty()) index else index.copy(
            plugins = index.plugins.map { if (it.id in invalid) it.copy(enabled = false) else it }
        )
        if (save || index != corrected) repo.write(corrected)
        return PluginCatalog(items, index.folders).also { catalog.value = it }
    }

    internal suspend fun refresh(): PluginCatalog = update { publish(it) }

    internal suspend fun install(open: () -> InputStream): String = update { index ->
        require(index.plugins.size < 64)
        val (manifest, pin) = open().use { PluginScanner.install(repo.packages, it) }
        try {
            val names = manifest.tools.map { PluginToolNaming.buildToolName(manifest.id, it.name) }
            val current = index.plugins.map(repo::inspect)
            require(index.plugins.none { it.id == manifest.id })
            require(current.none { p -> p.manifest.tools.any { PluginToolNaming.buildToolName(p.manifest.id, it.name) in names } })
            publish(index.copy(plugins = index.plugins + Installation(manifest.id, pin)), true)
            manifest.id
        } catch (e: Throwable) {
            PluginScanner.delete(repo.packages.resolve(manifest.id))
            throw e
        }
    }

    internal suspend fun configure(id: String, enabled: Boolean, config: Map<String, JsonElement>, folder: String?) = update { index ->
        val current = publish(index).plugins.single { it.manifest.id == id }
        require(current.loadError == null)
        require(folder == null || index.folders.any { it.id == folder })
        val keys = current.manifest.config.map { it.name } + current.manifest.sections.map { "enable_" + it.name }
        require(config.keys.all { it in keys } && JsonObject(config).toString().length <= 65536)
        if (enabled) current.manifest.config.filter { it.required }.forEach {
            require((config[it.name] ?: it.default)?.let { v -> v is JsonPrimitive && v.content.isNotBlank() } == true)
        }
        epoch(id).incrementAndGet()
        sandbox.destroy(id)
        publish(repo.read().let { latest -> latest.copy(plugins = latest.plugins.map { item ->
            if (item.id == id) item.copy(enabled = enabled, config = config, folderId = folder) else item
        }) }, true)
    }

    internal suspend fun folder(name: String) = update { index ->
        val label = name.trim()
        require(label.length in 1..64 && index.folders.size < 64 && index.folders.none { it.name == label })
        publish(index.copy(folders = index.folders + PluginFolder(UUID.randomUUID().toString(), label)), true)
    }

    internal suspend fun removeFolder(id: String) = update { index ->
        publish(index.copy(folders = index.folders.filterNot { it.id == id },
            plugins = index.plugins.map { if (it.folderId == id) it.copy(folderId = null) else it }), true)
    }

    internal suspend fun delete(id: String) = update { index ->
        require(index.plugins.any { it.id == id })
        epoch(id).incrementAndGet()
        sandbox.destroy(id)
        publish(index.copy(plugins = index.plugins.filterNot { it.id == id }), true)
        repo.delete(id)
    }

    internal fun active(info: PluginInfo): Boolean = permitted() && info.isEnabled && info in catalog.value.plugins

    internal suspend fun tools(): List<Tool> = if (!permitted()) emptyList() else refresh().plugins.filter(::active)
        .flatMap { PluginToolProvider.tools(it, this) }

    internal suspend fun prompts(): String = if (!permitted()) "" else update { index ->
        publish(index).plugins.filter(::active).mapNotNull { plugin ->
            try {
                PluginToolProvider.prompt(plugin).takeIf { it.isNotBlank() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }.joinToString("\n\n")
    }

    internal suspend fun miniApp(id: String, key: String): String = update { index ->
        val info = publish(index).plugins.single { it.manifest.id == id && active(it) }
        val app = info.manifest.miniApps.single { it.id == key }
        PluginScanner.resolve(info.directory, app.entry).readText()
    }

    internal suspend fun invoke(info: PluginInfo, name: String, args: JsonElement): String {
        val snapshot = update { index ->
            require(info in publish(index).plugins && active(info))
            val file = PluginScanner.resolve(info.directory, info.manifest.entry)
            require(file.length() <= 1024 * 1024)
            Triple(file.readText(), epoch(info.manifest.id).get(), runtimeEpoch.get())
        }
        val config = JsonObject(info.manifest.config.mapNotNull { field ->
            info.getConfigValue(field.name)?.let { field.name to it }
        }.toMap())
        return sandbox.invoke(info.manifest, snapshot.first, config, repo.store(info.manifest.id), name, args) {
            active(info) && epoch(info.manifest.id).get() == snapshot.second && runtimeEpoch.get() == snapshot.third
        }
    }
}
