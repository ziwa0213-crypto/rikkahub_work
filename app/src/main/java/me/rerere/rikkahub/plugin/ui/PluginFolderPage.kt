package me.rerere.rikkahub.plugin.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.R
import org.koin.androidx.compose.koinViewModel

@Composable
internal fun PluginFolderPage(vm: PluginViewModel = koinViewModel()) {
    val catalog by vm.entries.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }
    var removing by remember { mutableStateOf<String?>(null) }
    PluginScreen(vm, R.string.plugin_managed_folders) {
        LazyColumn(contentPadding = PaddingValues(16.dp)) {
            item {
                OutlinedTextField(value = name, onValueChange = { name = it.take(64) }, singleLine = true,
                    label = { Text(stringResource(R.string.plugin_folder_name)) })
                Button(enabled = name.isNotBlank(), onClick = { vm.run { vm.manager.folder(name); name = "" } }) {
                    Text(stringResource(R.string.add))
                }
            }
            items(catalog.folders, key = { it.id }) { folder ->
                ListItem(headlineContent = { Text(folder.name) }, trailingContent = {
                    TextButton(onClick = { removing = folder.id }) { Text(stringResource(R.string.delete)) }
                })
            }
        }
        removing?.let { id ->
            AlertDialog(onDismissRequest = { removing = null }, text = { Text(stringResource(R.string.plugin_manage_folder_remove)) },
                confirmButton = {
                    TextButton(onClick = { removing = null; vm.run { vm.manager.removeFolder(id) } }) {
                        Text(stringResource(R.string.delete))
                    }
                }, dismissButton = {
                    TextButton(onClick = { removing = null }) { Text(stringResource(R.string.cancel)) }
                })
        }
    }
}
