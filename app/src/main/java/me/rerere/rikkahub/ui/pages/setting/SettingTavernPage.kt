package me.rerere.rikkahub.ui.pages.setting

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.model.selectedCharacter
import me.rerere.rikkahub.data.model.toAssistant
import me.rerere.rikkahub.data.st.extensions.TavernExtensionInfo
import me.rerere.rikkahub.data.st.extensions.installAllFromZipUri
import me.rerere.rikkahub.data.st.extensions.listExtensions
import me.rerere.rikkahub.data.st.extensions.queryDisplayName
import me.rerere.rikkahub.data.st.extensions.removeExtension
import me.rerere.rikkahub.data.st.preset.importTavernPreset
import me.rerere.rikkahub.data.st.preset.importTavernScripts
import me.rerere.rikkahub.data.st.preset.readTavernJson
import me.rerere.rikkahub.data.st.preset.removeTavernPreset
import me.rerere.rikkahub.data.st.runtime.TavernScriptBrief
import me.rerere.rikkahub.data.st.runtime.TavernRuntimeAssets
import me.rerere.rikkahub.data.st.runtime.cardView
import me.rerere.rikkahub.data.st.runtime.listCardScripts
import me.rerere.rikkahub.data.st.runtime.listGlobalScripts
import me.rerere.rikkahub.data.st.runtime.listPresetScriptBuckets
import me.rerere.rikkahub.data.st.runtime.removeGlobalScript
import me.rerere.rikkahub.data.st.runtime.setCardScriptEnabled
import me.rerere.rikkahub.data.st.runtime.setGlobalScriptEnabled
import me.rerere.rikkahub.data.st.runtime.setPresetScriptEnabled
import me.rerere.rikkahub.data.st.script.selectTavernPreset
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.theme.CustomColors
import org.koin.androidx.compose.koinViewModel

private enum class TavernImport { PRESET, SCRIPT, EXTENSION }
private data class TavernRemoval(val name: String, val remove: suspend () -> Unit)

@Composable
internal fun SettingTavernPage(vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val nav = LocalNavController.current
    val runtimeAssetState by TavernRuntimeAssets.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var revision by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableIntStateOf(0) }
    var inspect by remember { mutableStateOf<TavernScriptBrief?>(null) }
    var removal by remember { mutableStateOf<TavernRemoval?>(null) }

    fun perform(success: Int = 0, block: suspend () -> Unit) {
        if (busy) return
        busy = true
        result = 0
        scope.launch {
            try {
                withContext(Dispatchers.IO) { block() }
                revision++
                result = success
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                result = R.string.tavern_import_failure
            } finally {
                busy = false
            }
        }
    }

    fun importFile(uri: Uri?, kind: TavernImport) {
        if (uri == null || !settings.experimentalTavernRuntime) return
        perform(R.string.tavern_import_complete) {
            if (kind == TavernImport.EXTENSION) {
                installAllFromZipUri(context, uri) { folders ->
                    vm.updateSettingsAndAwait {
                        require(it.experimentalTavernRuntime)
                        it.copy(tavernThirdPartyDisabled = it.tavernThirdPartyDisabled + folders)
                    }
                }.getOrThrow()
            } else {
                val root = context.contentResolver.openInputStream(uri)?.use(::readTavernJson) ?: error("No data")
                val name = queryDisplayName(context, uri) ?: uri.lastPathSegment.orEmpty()
                vm.updateSettingsAndAwait {
                    require(it.experimentalTavernRuntime)
                    if (kind == TavernImport.SCRIPT) it.importTavernScripts(root)
                    else it.importTavernPreset(root as JsonObject, name)
                }
            }
        }
    }

    val preset = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { importFile(it, TavernImport.PRESET) }
    val script = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { importFile(it, TavernImport.SCRIPT) }
    val extension = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { importFile(it, TavernImport.EXTENSION) }

    Scaffold(topBar = {
        LargeFlexibleTopAppBar(
            title = { Text(stringResource(R.string.tavern_title)) },
            navigationIcon = { BackButton() }, colors = CustomColors.topBarColors,
        )
    }) { padding ->
        if (!settings.experimentalTavernRuntime) return@Scaffold
        val character = settings.selectedCharacter()
        val cards by produceState(emptyList<TavernScriptBrief>(), character?.id, character?.rawExtensions) {
            value = withContext(Dispatchers.Default) {
                listCardScripts(character?.toAssistant(settings)?.copy(tavernData = cardView(character)))
            }
        }
        val globals by produceState(emptyList<TavernScriptBrief>(), settings.tavernGlobalScripts) {
            value = withContext(Dispatchers.Default) { listGlobalScripts(settings.tavernGlobalScripts) }
        }
        val presets by produceState(emptyList<TavernScriptBrief>(), settings.tavernSelectedPreset, settings.tavernPresetScripts) {
            value = withContext(Dispatchers.Default) {
                listPresetScriptBuckets(settings.tavernPresetScripts)[settings.tavernSelectedPreset].orEmpty()
            }
        }
        val extensions by produceState(emptyList<TavernExtensionInfo>(), revision) {
            value = withContext(Dispatchers.IO) { listExtensions(context) }
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (val state = runtimeAssetState) {
                TavernRuntimeAssets.State.Installed -> Unit
                TavernRuntimeAssets.State.Idle -> item {
                    Text(stringResource(R.string.tavern_runtime_assets_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.tavern_runtime_assets_missing), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = {
                        scope.launch {
                            try {
                                TavernRuntimeAssets.retry(context)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                            }
                        }
                    }) { Text(stringResource(R.string.tavern_runtime_assets_download)) }
                }
                is TavernRuntimeAssets.State.Downloading -> item {
                    Text(stringResource(R.string.tavern_runtime_assets_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.tavern_runtime_assets_downloading, state.progress ?: 0))
                }
                is TavernRuntimeAssets.State.Failed -> item {
                    Text(stringResource(R.string.tavern_runtime_assets_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.tavern_runtime_assets_failed), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = {
                        scope.launch {
                            try {
                                TavernRuntimeAssets.retry(context)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                            }
                        }
                    }) { Text(stringResource(R.string.tavern_runtime_assets_retry)) }
                }
            }
            item {
                Text(stringResource(R.string.tavern_trust), style = MaterialTheme.typography.bodyMedium)
                TavernToggle(stringResource(R.string.tavern_mode), settings.enableTavernMode) { enabled ->
                    vm.updateSettings { it.copy(enableTavernMode = enabled) }
                }
                TavernToggle(stringResource(R.string.tavern_keep_tools), settings.tavernModeKeepTools,
                    detail = stringResource(R.string.tavern_keep_tools_desc)) { keep ->
                    vm.updateSettings { it.copy(tavernModeKeepTools = keep) }
                }
                if (settings.experimentalCharacterMode) {
                    Row {
                        TextButton(onClick = { nav.navigate(Screen.CharacterList) }) { Text(stringResource(R.string.tavern_characters)) }
                        TextButton(onClick = { nav.navigate(Screen.CharacterLorebooks) }) { Text(stringResource(R.string.tavern_worldbooks)) }
                    }
                }
                if (result != 0) Text(stringResource(result), color = if (result == R.string.tavern_import_failure)
                    MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                SectionTitle(R.string.tavern_presets)
                OutlinedButton(enabled = !busy, onClick = { preset.launch(arrayOf("*/*")) }) {
                    Text(stringResource(R.string.tavern_import_preset))
                }
            }
            items(listOf("") + settings.tavernPresets.keys.sorted()) { name ->
                val select = { vm.updateSettings { it.selectTavernPreset(name) } }
                ListItem(
                    modifier = Modifier.clickable(onClick = select),
                    leadingContent = { RadioButton(settings.tavernSelectedPreset == name, onClick = null) },
                    headlineContent = { Text(name.ifEmpty { stringResource(R.string.tavern_none) }) },
                    trailingContent = {
                        if (name.isNotEmpty()) TextButton(onClick = {
                            removal = TavernRemoval(name) { vm.updateSettingsAndAwait { it.removeTavernPreset(name) } }
                        }) { Text(stringResource(R.string.delete)) }
                    },
                )
            }
            if (presets.isNotEmpty()) {
                item { SectionTitle(R.string.tavern_preset_scripts) }
                val group = settings.tavernSelectedPreset
                items(presets) { entry ->
                    ScriptRow(entry, { inspect = entry }) { enabled ->
                        vm.updateSettings { latest ->
                            val raw = setPresetScriptEnabled(latest.tavernPresetScripts, group, entry.id, enabled)
                            if (raw != null) latest.copy(tavernPresetScripts = raw) else latest
                        }
                    }
                }
            }
            item {
                TavernToggle(stringResource(R.string.tavern_global_scripts), settings.tavernGlobalScriptsEnabled) { enabled ->
                    vm.updateSettings { it.copy(tavernGlobalScriptsEnabled = enabled) }
                }
                OutlinedButton(enabled = !busy, onClick = { script.launch(arrayOf("*/*")) }) {
                    Text(stringResource(R.string.tavern_import_script))
                }
            }
            items(globals) { entry ->
                ScriptRow(entry, { inspect = entry }, remove = {
                    removal = TavernRemoval(entry.name) {
                        vm.updateSettingsAndAwait {
                            val raw = removeGlobalScript(it.tavernGlobalScripts, entry.id)
                            if (raw != null) it.copy(tavernGlobalScripts = raw) else it
                        }
                    }
                }) { enabled ->
                    vm.updateSettings {
                        val raw = setGlobalScriptEnabled(it.tavernGlobalScripts, entry.id, enabled)
                        if (raw != null) it.copy(tavernGlobalScripts = raw) else it
                    }
                }
            }
            if (character != null && cards.isNotEmpty()) {
                item { Text(stringResource(R.string.tavern_card_scripts, character.name), style = MaterialTheme.typography.titleMedium) }
                items(cards) { entry ->
                    ScriptRow(entry, { inspect = entry }) { enabled ->
                        vm.updateSettings { latest ->
                            latest.copy(characters = latest.characters.map { current ->
                                if (current.id != character.id) current else {
                                    val raw = setCardScriptEnabled(current.rawExtensions, entry.id, enabled)
                                    if (raw == null) current else current.copy(rawExtensions = raw, updatedAt = System.currentTimeMillis())
                                }
                            })
                        }
                    }
                }
            }
            item {
                SectionTitle(R.string.tavern_extensions)
                OutlinedButton(enabled = !busy, onClick = { extension.launch(arrayOf("*/*")) }) {
                    Text(stringResource(R.string.tavern_import_extension))
                }
            }
            items(extensions, key = { "extension/" + it.folder }) { ext ->
                TavernToggle(ext.displayName, ext.folder !in settings.tavernThirdPartyDisabled,
                    detail = listOf(ext.author, ext.version, ext.folder).filter { it.isNotBlank() }.joinToString(" · "),
                    remove = {
                        removal = TavernRemoval(ext.displayName) {
                            vm.updateSettingsAndAwait { it.copy(tavernThirdPartyDisabled = it.tavernThirdPartyDisabled + ext.folder) }
                            check(removeExtension(context, ext.folder))
                            vm.updateSettingsAndAwait { it.copy(tavernThirdPartyDisabled = it.tavernThirdPartyDisabled - ext.folder) }
                        }
                    }) { enabled ->
                    vm.updateSettings {
                        val disabled = it.tavernThirdPartyDisabled
                        it.copy(tavernThirdPartyDisabled = if (enabled) disabled - ext.folder else disabled + ext.folder)
                    }
                }
            }
        }
        inspect?.let { entry ->
            AlertDialog(
                onDismissRequest = { inspect = null },
                title = { Text(entry.name.ifBlank { stringResource(R.string.tavern_script_info) }) },
                text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                    SelectionContainer { Text(entry.content.take(32000), style = MaterialTheme.typography.bodySmall) }
                } },
                confirmButton = { TextButton(onClick = { inspect = null }) { Text(stringResource(android.R.string.ok)) } },
            )
        }
        removal?.let { action ->
            AlertDialog(
                onDismissRequest = { removal = null },
                text = { Text(stringResource(R.string.tavern_delete_confirm, action.name)) },
                confirmButton = { TextButton(enabled = !busy, onClick = { removal = null; perform(block = action.remove) }) {
                    Text(stringResource(R.string.delete))
                } },
                dismissButton = { TextButton(onClick = { removal = null }) { Text(stringResource(R.string.cancel)) } },
            )
        }
    }
}

@Composable
private fun SectionTitle(label: Int) {
    Text(stringResource(label), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun ScriptRow(
    entry: TavernScriptBrief,
    inspect: () -> Unit,
    remove: (() -> Unit)? = null,
    toggle: (Boolean) -> Unit,
) {
    TavernToggle(entry.name.ifBlank { entry.id }, entry.enabled, detail = entry.info.take(160), remove = remove, inspect = inspect, toggle = toggle)
}

@Composable
private fun TavernToggle(
    label: String,
    checked: Boolean,
    detail: String = "",
    remove: (() -> Unit)? = null,
    inspect: (() -> Unit)? = null,
    toggle: (Boolean) -> Unit,
) {
    ListItem(
        headlineContent = { Text(label) },
        supportingContent = {
            if (detail.isNotEmpty()) Text(detail)
            if (inspect != null) TextButton(onClick = inspect) { Text(stringResource(R.string.tavern_script_info)) }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                remove?.let { TextButton(onClick = it) { Text(stringResource(R.string.delete)) } }
                Switch(checked = checked, onCheckedChange = toggle)
            }
        },
    )
}
