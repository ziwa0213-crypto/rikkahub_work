package me.rerere.rikkahub.plugin.repository

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import me.rerere.rikkahub.plugin.data.PluginDataStore
import me.rerere.rikkahub.plugin.data.savePluginData
import me.rerere.rikkahub.plugin.model.PluginFolder
import me.rerere.rikkahub.plugin.model.PluginInfo
import me.rerere.rikkahub.plugin.model.PluginManifest
import me.rerere.rikkahub.plugin.scanner.PluginScanner
import java.io.File

@Serializable
internal data class Installation(
    val id: String,
    val pin: String,
    val enabled: Boolean = false,
    val config: Map<String, JsonElement> = emptyMap(),
    val folderId: String? = null,
)

@Serializable
internal data class PluginIndex(
    val plugins: List<Installation> = emptyList(),
    val folders: List<PluginFolder> = emptyList(),
)

internal class PluginRepository(private val root: File) {
    private val state = root.resolve("index.json")
    val packages = root.resolve("packages")
    private fun data(id: String): File {
        PluginScanner.validateId(id)
        return root.resolve("data/$id.json")
    }
    fun store(id: String) = PluginDataStore(data(id))
    fun delete(id: String) {
        PluginScanner.validateId(id)
        PluginScanner.delete(packages.resolve(id))
        data(id).delete()
    }

    fun read(): PluginIndex = if (!state.exists()) PluginIndex() else Json.decodeFromString(state.readText())
    fun write(value: PluginIndex) = state.savePluginData(Json.encodeToString(value))

    fun inspect(entry: Installation): PluginInfo {
        PluginScanner.validateId(entry.id)
        val dir = packages.resolve(entry.id)
        val manifest = try {
            require(PluginScanner.verify(dir, entry.pin))
            PluginScanner.parse(dir).also { require(it.id == entry.id) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            return PluginInfo(
                PluginManifest(entry.id, entry.id),
                dir,
                false,
                loadError = "integrity",
                folderId = entry.folderId
            )
        }
        return PluginInfo(manifest, dir, entry.enabled, entry.config, folderId = entry.folderId)
    }
}
