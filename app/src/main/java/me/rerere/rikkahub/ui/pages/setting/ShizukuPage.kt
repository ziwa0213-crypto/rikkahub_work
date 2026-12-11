package me.rerere.rikkahub.ui.pages.setting

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.R
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.SmartPhone01
import me.rerere.rikkahub.service.shizuku.ShizukuBridge
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.CardGroup
import me.rerere.rikkahub.ui.components.ui.CardGroupIcon
import me.rerere.rikkahub.ui.components.ui.CardGroupScope
import me.rerere.rikkahub.ui.components.ui.CardGroupValue
import me.rerere.rikkahub.ui.theme.CustomColors
import me.rerere.rikkahub.utils.plus
import org.koin.androidx.compose.koinViewModel

internal fun shizukuStatus(context: Context): Int = when {
    ShizukuBridge.state() == ShizukuBridge.State.READY -> R.string.shizuku_connected
    !ShizukuBridge.managerInstalled(context) && !ShizukuBridge.plusInstalled(context) -> R.string.shizuku_missing
    ShizukuBridge.state() == ShizukuBridge.State.UNAUTHORIZED -> R.string.shizuku_unauthorized
    else -> R.string.shizuku_disconnected
}

internal fun openShizuku(context: Context, openPage: () -> Unit) {
    when (shizukuStatus(context)) {
        R.string.shizuku_missing -> context.startActivity(Intent(Intent.ACTION_VIEW,
            (if (Build.VERSION.SDK_INT >= 37) "https://github.com/thejaustin/ShizukuPlus"
            else "https://github.com/RikkaApps/Shizuku").toUri()))
        R.string.shizuku_unauthorized -> ShizukuBridge.requestPermission()
        else -> openPage()
    }
}

internal fun CardGroupScope.ShizukuSettingsItem(context: Context, openPage: () -> Unit) {
    item(
        onClick = { openShizuku(context, openPage) },
        leadingContent = { CardGroupIcon(HugeIcons.SmartPhone01) },
        headlineContent = { Text(stringResource(R.string.shizuku_title)) },
        trailingContent = {
            val revision by ShizukuBridge.revisions.collectAsStateWithLifecycle()
            LifecycleResumeEffect(Unit) { ShizukuBridge.notifyChange(); onPauseOrDispose {} }
            key(revision) {
                CardGroupValue(stringResource(shizukuStatus(context)) + " ›")
            }
        }
    )
}

@Composable
fun ShizukuPage(vm: SettingVM = koinViewModel()) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val revision by ShizukuBridge.revisions.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) { ShizukuBridge.notifyChange(); onPauseOrDispose {} }
    val allowedMode = settings.uiMode in setOf(me.rerere.rikkahub.data.datastore.UiMode.CHAT, me.rerere.rikkahub.data.datastore.UiMode.ROLE)
    val ready = allowedMode && key(revision) { ShizukuBridge.state() == ShizukuBridge.State.READY }
    fun toggle(capability: String, enabled: Boolean) {
        if (!allowedMode) return
        if (!ready) { ShizukuBridge.requestPermission(); return }
        vm.updateSettings { latest -> latest.copy(shizukuCapabilities =
            if (enabled) latest.shizukuCapabilities + capability else latest.shizukuCapabilities - capability) }
    }
    fun CardGroupScope.capability(name: String, label: Int) {
        item(headlineContent = { Text(stringResource(label)) },
            onClick = { if (allowedMode) { if (ready) toggle(name, name !in settings.shizukuCapabilities) else ShizukuBridge.requestPermission() } },
            trailingContent = { Switch(checked = name in settings.shizukuCapabilities, enabled = ready,
                onCheckedChange = { toggle(name, it) }) })
    }
    Scaffold(topBar = { LargeFlexibleTopAppBar(
        title = { Text(stringResource(R.string.shizuku_title)) }, navigationIcon = { BackButton() },
        colors = CustomColors.topBarColors,
    ) }, containerColor = CustomColors.topBarColors.containerColor) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = padding + PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                CardGroup {
                    item(onClick = { if (allowedMode) openShizuku(context) {} },
                        headlineContent = { Text(stringResource(shizukuStatus(context))) },
                        trailingContent = {
                            if (allowedMode && ShizukuBridge.state() == ShizukuBridge.State.UNAUTHORIZED) {
                                TextButton(onClick = ShizukuBridge::requestPermission) {
                                    Text(stringResource(R.string.pulse_shizuku_grant))
                                }
                            }
                        },
                        supportingContent = { Text(stringResource(R.string.shizuku_variant,
                            if (ShizukuBridge.plusInstalled(context)) "Shizuku Plus" else "Shizuku")) })
                }
            }
            if (allowedMode) item { CardGroup(title = { Text(stringResource(R.string.shizuku_basic)) }) {
                capability("screenshot", R.string.shizuku_screenshot)
                capability("gesture", R.string.shizuku_gesture)
                capability("key", R.string.shizuku_key)
                capability("open_app", R.string.shizuku_open_app)
                capability("observe", R.string.shizuku_observe)
                capability("text", R.string.shizuku_text)
                capability("alarm", R.string.shizuku_alarm)
                capability("clipboard", R.string.shizuku_clipboard)
                capability("doze", R.string.shizuku_doze)
            } }
            if (allowedMode) item { CardGroup(title = { Text(stringResource(R.string.shizuku_advanced)) }) {
                capability("force_stop", R.string.shizuku_force_stop)
                capability("kill_all", R.string.shizuku_kill_all)
                capability("settings_put", R.string.shizuku_settings_put)
                capability("install_apk", R.string.shizuku_install_apk)
                capability("screen_record", R.string.shizuku_screen_record)
                capability("wifi", R.string.shizuku_wifi)
                capability("dumpsys", R.string.shizuku_dumpsys)
            } }
            if (allowedMode) item { CardGroup(title = { Text(stringResource(R.string.shizuku_container)) }) {
                capability("proot", R.string.shizuku_proot)
            } }
            item { Text(stringResource(R.string.shizuku_note)) }
        }
    }
}
