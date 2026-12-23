package me.rerere.rikkahub.ui.pages.setting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.repository.WorkspaceRepository
import me.rerere.rikkahub.data.st.runtime.NodeState
import me.rerere.rikkahub.data.st.runtime.TavernNodeServiceManager
import me.rerere.rikkahub.data.st.runtime.nodeBinding
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.theme.CustomColors
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
internal fun NodeServicePage(vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val repository = koinInject<WorkspaceRepository>()
    val workspaces by remember(repository) { repository.listFlow() }.collectAsStateWithLifecycle(emptyList())
    val service = TavernNodeServiceManager
    val status by service.statusFlow.collectAsStateWithLifecycle()
    val binding = settings.nodeBinding()
    val workspace = workspaces.firstOrNull { it.id == binding?.id && binding.scope.includes(it) }
    val available by produceState(false, workspace) {
        value = workspace != null && repository.hasLocalRuntime(workspace)
    }
    val busy = status.state == NodeState.INSTALLING || status.state == NodeState.STARTING
    Scaffold(topBar = {
        LargeFlexibleTopAppBar(
            title = { Text(stringResource(R.string.node_page_title)) },
            navigationIcon = { BackButton() }, colors = CustomColors.topBarColors,
        )
    }) { padding ->
        if (!settings.experimentalNodeService) return@Scaffold
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.node_page_description))
            workspace?.let { Text(it.name) }
            if (!available) Text(stringResource(R.string.node_install_hint))
            Text("127.0.0.1:18181 · " + stringResource(when (status.state) {
                NodeState.STOPPED -> R.string.node_status_stopped
                NodeState.INSTALLING -> R.string.node_status_installing
                NodeState.STARTING -> R.string.node_status_starting
                NodeState.BUILTIN -> R.string.node_status_builtin
                NodeState.READY -> R.string.node_status_ready
                NodeState.FAILED -> R.string.node_status_failed
            }))
            Button(enabled = available && binding != null && !busy,
                onClick = { binding?.let(service::install) }) { Text(stringResource(R.string.node_install)) }
            OutlinedButton(enabled = !busy, onClick = { service.startService(binding) }) {
                Text(stringResource(R.string.node_start))
            }
            OutlinedButton(enabled = status.state != NodeState.STOPPED, onClick = service::stopService) {
                Text(stringResource(R.string.node_stop))
            }
        }
    }
}
