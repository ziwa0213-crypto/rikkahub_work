package me.rerere.rikkahub.plugin.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.theme.CustomColors
import org.koin.androidx.compose.koinViewModel

@Composable
internal fun PluginScreen(vm: PluginViewModel, title: Int, content: @Composable () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val feedback by vm.feedback.collectAsStateWithLifecycle()
    val nav = LocalNavController.current
    if (!settings.experimentalPluginSystem) {
        LaunchedEffect(settings.init) { if (!settings.init) nav.popBackStack() }
        return
    }
    Scaffold(topBar = {
        LargeFlexibleTopAppBar(
            title = { Text(stringResource(title)) }, navigationIcon = { BackButton() },
            colors = CustomColors.topBarColors,
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            feedback?.let { Text(stringResource(it), Modifier.padding(16.dp)) }
            content()
        }
    }
}

@Composable
internal fun PluginManagePage(vm: PluginViewModel = koinViewModel()) {
    val nav = LocalNavController.current
    val context = LocalContext.current
    val catalog by vm.entries.collectAsStateWithLifecycle()
    var folder by rememberSaveable { mutableStateOf<String?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.run {
            val id = vm.manager.install { requireNotNull(context.contentResolver.openInputStream(uri)) }
            nav.navigate(Screen.PluginDetail(id))
        }
    }
    PluginScreen(vm, R.string.plugin_manage_title) {
        val selected = folder?.takeIf { key -> catalog.folders.any { it.id == key } }
        val plugins = catalog.plugins.filter { selected == null || selected == it.folderId }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(stringResource(R.string.plugin_manage_info))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { pick.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) }) {
                        Text(stringResource(R.string.plugin_manage_import))
                    }
                    TextButton(onClick = { nav.navigate(Screen.PluginFolders) }) { Text(stringResource(R.string.plugin_managed_folders)) }
                }
            }
            if (catalog.folders.isNotEmpty()) item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected == null, { folder = null }, { Text(stringResource(R.string.plugin_all_folders)) })
                    catalog.folders.forEach { f ->
                        FilterChip(selected == f.id, { folder = f.id }, { Text(f.name) })
                    }
                }
            }
            if (plugins.isEmpty()) item { Text(stringResource(R.string.plugin_manage_none)) }
            items(plugins, key = { it.manifest.id }) { info ->
                ListItem(
                    modifier = Modifier.clickable { nav.navigate(Screen.PluginDetail(info.manifest.id)) },
                    headlineContent = { Text(info.manifest.name) },
                    supportingContent = { Text(info.manifest.description, maxLines = 3) },
                    trailingContent = {
                        Text(stringResource(if (info.isEnabled) R.string.plugin_manage_on else R.string.plugin_manage_off))
                    },
                )
            }
        }
    }
}
