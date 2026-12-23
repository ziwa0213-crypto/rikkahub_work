package me.rerere.rikkahub.plugin.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.ui.context.LocalNavController
import org.koin.androidx.compose.koinViewModel

@Composable
internal fun PluginDetailPage(id: String, vm: PluginViewModel = koinViewModel()) {
    val nav = LocalNavController.current
    val catalog by vm.entries.collectAsStateWithLifecycle()
    PluginScreen(vm, R.string.plugin_manage_detail) {
        val info = catalog.plugins.firstOrNull { it.manifest.id == id } ?: return@PluginScreen
        val manifest = info.manifest
        var enable by remember(info) { mutableStateOf(info.isEnabled) }
        var folder by remember(info) { mutableStateOf(info.folderId) }
        val values = remember(info) { mutableStateMapOf<String, JsonElement>().apply { putAll(info.config) } }
        var deleting by remember { mutableStateOf(false) }
        @Composable fun toggle(label: String, name: String) {
            val value = (values[name] ?: info.getConfigValue(name)) as? JsonPrimitive
            ListItem(headlineContent = { Text(label) }, trailingContent = {
                Switch(value?.content == "true", { values[name] = JsonPrimitive(it) })
            })
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(listOf(manifest.name, manifest.version, manifest.author).filter(String::isNotBlank).joinToString(" · "))
                Text(id)
                Text(manifest.description)
            }
            if (info.loadError != null) {
                item { Text(stringResource(R.string.plugin_integrity_error)) }
            } else {
                item {
                    Text(stringResource(R.string.plugin_manage_network))
                    Text(manifest.allowedHosts.joinToString().ifBlank { stringResource(R.string.plugin_manage_offline) })
                    if (manifest.tools.isNotEmpty()) Text(stringResource(R.string.plugin_manage_tools))
                    if (manifest.systemPrompt != null || manifest.sections.isNotEmpty() || manifest.injections.isNotEmpty()) {
                        Text(stringResource(R.string.plugin_manage_prompt))
                    }
                }
                items(manifest.tools) { Text(it.name + " · " + it.description) }
                items(manifest.config) { field ->
                    val key = field.name
                    val current = ((values[key] ?: field.default) as? JsonPrimitive)?.content.orEmpty()
                    when {
                        field.type in listOf("bool", "boolean", "switch") -> toggle(field.label, key)
                        !field.options.isNullOrEmpty() -> {
                            Text(field.label)
                            Row(Modifier.horizontalScroll(rememberScrollState())) {
                                field.options.forEach { option ->
                                    FilterChip(current == option.value, { values[key] = JsonPrimitive(option.value) },
                                        { Text(option.label) })
                                }
                            }
                        }
                        else -> OutlinedTextField(value = current, label = { Text(field.label) },
                            onValueChange = { values[key] = JsonPrimitive(it) }, modifier = Modifier.fillMaxWidth(),
                            supportingText = { Text(field.description.orEmpty()) },
                            visualTransformation = if (field.type in listOf("password", "secret")) PasswordVisualTransformation()
                                else VisualTransformation.None)
                    }
                }
                items(manifest.sections.filterNot { section -> manifest.config.any { it.name == "enable_" + section.name } }) {
                    toggle(it.label, "enable_" + it.name)
                }
                if (catalog.folders.isNotEmpty()) item {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(folder == null, { folder = null }, { Text(stringResource(R.string.plugin_no_folder)) })
                        catalog.folders.forEach { f -> FilterChip(folder == f.id, { folder = f.id }, { Text(f.name) }) }
                    }
                }
                item {
                    ListItem(headlineContent = { Text(stringResource(R.string.plugin_manage_enabled)) },
                        trailingContent = { Switch(enable, { enable = it }) })
                    Button(onClick = {
                        vm.run(saved = true) {
                            val typed = values.mapValues { (key, value) ->
                                val field = manifest.config.find { it.name == key }
                                when (field?.type) {
                                    "number" -> JsonPrimitive(value.jsonPrimitive.content.toDouble())
                                    "integer" -> JsonPrimitive(value.jsonPrimitive.content.toLong())
                                    else -> value
                                }
                            }
                            vm.manager.configure(id, enable, typed, folder)
                        }
                    }) { Text(stringResource(R.string.plugin_manage_save)) }
                }
                if (info.isEnabled) items(manifest.miniApps) { app ->
                    TextButton(onClick = { nav.navigate(Screen.PluginMiniApp(id, app.id)) }) { Text(app.name) }
                }
            }
            item {
                TextButton(onClick = { deleting = true }) { Text(stringResource(R.string.delete)) }
            }
        }
        if (deleting) AlertDialog(onDismissRequest = { deleting = false },
            text = { Text(stringResource(R.string.plugin_manage_delete)) },
            confirmButton = {
                TextButton(onClick = { deleting = false; vm.run { vm.manager.delete(id); nav.popBackStack() } }) {
                    Text(stringResource(R.string.delete))
                }
            }, dismissButton = {
                TextButton(onClick = { deleting = false }) { Text(stringResource(R.string.cancel)) }
            })
    }
}
