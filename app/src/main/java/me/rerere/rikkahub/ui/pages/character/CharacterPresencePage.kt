package me.rerere.rikkahub.ui.pages.character

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.CancellationException
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.rikkahub.BuildConfig
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.PresenceConfig
import me.rerere.rikkahub.data.model.findCharacter
import me.rerere.rikkahub.phoneuse.PhoneUseManager
import me.rerere.rikkahub.phoneuse.isPhoneUseCheckedInSystem
import me.rerere.rikkahub.service.character.*
import me.rerere.rikkahub.service.pulse.hasNotificationAccess
import me.rerere.rikkahub.service.pulse.openNotificationAccessSettings
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.CardGroup
import me.rerere.rikkahub.ui.components.ui.switchItem
import org.koin.compose.koinInject
import java.text.DateFormat
import java.util.Date
import kotlin.uuid.Uuid

private data class PresenceApp(val packageName: String, val label: String)

@Composable
internal fun CharacterPresencePage(id: String) {
    val context = LocalContext.current
    val store: SettingsStore = koinInject()
    val settings by store.settingsFlow.collectAsState()
    val scope = rememberCoroutineScope()
    val owner = remember(id) { Uuid.parse(id) }
    val character = settings.findCharacter(owner)
    val config = character?.presence ?: PresenceConfig()
    var picker by remember { mutableStateOf<String?>(null) }
    var apps by remember { mutableStateOf<List<PresenceApp>?>(null) }
    var notificationAccess by remember { mutableStateOf(hasNotificationAccess(context)) }
    var usageAccess by remember { mutableStateOf(PresenceForegroundProbe.hasPermission(context)) }
    var accessibility by remember { mutableStateOf(PhoneUseManager.isSupported && isPhoneUseCheckedInSystem(context)) }
    val runtime = koinInject<CharacterPresenceRuntime>()
    val runtimeRevision by PresenceRuntimeStore.changes.collectAsState()
    val runState = remember(owner) { mutableStateOf(PresenceRuntimeStore.load(context, owner)) }
    LaunchedEffect(owner, runtimeRevision) {
        runState.value = withContext(Dispatchers.IO) { PresenceRuntimeStore.load(context, owner) }
    }
    fun update(transform: (PresenceConfig) -> PresenceConfig) {
        scope.launch {
            store.update { latest -> latest.findCharacter(owner)?.let { current ->
                latest.copy(characters = latest.characters.map { if (it.id == owner) it.copy(presence = transform(current.presence)) else it })
            } ?: latest }
            runState.value = PresenceRuntimeStore.load(context, owner)
        }
    }
    LifecycleResumeEffect(owner) {
        notificationAccess = hasNotificationAccess(context)
        usageAccess = PresenceForegroundProbe.hasPermission(context)
        accessibility = PhoneUseManager.isSupported && isPhoneUseCheckedInSystem(context)
        runState.value = PresenceRuntimeStore.load(context, owner)
        onPauseOrDispose { }
    }
    LaunchedEffect(picker) {
        apps = null
        if (picker != null) apps = withContext(Dispatchers.IO) {
            try {
                val pm = context.packageManager
                pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                    .map { it.activityInfo.applicationInfo }.filter { it.enabled && it.packageName != context.packageName }
                    .distinctBy { it.packageName }.map { PresenceApp(it.packageName, pm.getApplicationLabel(it).toString()) }
                    .sortedBy { it.label.lowercase() }
                    .let { installed ->
                        if (picker != "sensitive") installed else (installed + SensitiveAppPolicy.BUILT_IN
                            .filterNot { pkg -> installed.any { it.packageName == pkg } }
                            .map { PresenceApp(it, it) }).sortedBy { it.label.lowercase() }
                    }
            } catch (error: CancellationException) { throw error }
            catch (_: Exception) { emptyList() }
        }
    }
    val enabledCount = settings.characters.count { it.presence.enabled }
    val maxTotal = settings.characters.filter { it.presence.enabled }.sumOf { it.presence.dailyMax.coerceIn(0, 1000) }
    val today = runState.value.takeIf { it.day == java.time.LocalDate.now().toString() }
    val next = today?.let {
        nextPlannedSlotAt(
            it,
            PresenceScreenState.current(context),
            PresenceScreenState.screenOnSince(context),
            System.currentTimeMillis(),
        )
    }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.character_presence_title)) }, navigationIcon = { BackButton() }) }) { padding ->
        if (character == null) return@Scaffold
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                CardGroup(title = { Text(stringResource(R.string.character_presence_summary, enabledCount, maxTotal)) }) {
                    switchItem(config.enabled, { value -> update { cfg -> cfg.copy(enabled = value) } },
                        headlineContent = { Text(stringResource(R.string.character_presence_enabled)) },
                        supportingContent = { Text(stringResource(R.string.character_presence_desc)) })
                    item(headlineContent = { Text(stringResource(R.string.character_presence_today_used, today?.used ?: 0, today?.dailyTarget ?: 0)) })
                }
            }
            item {
                CardGroup(title = { Text(stringResource(R.string.character_presence_frequency)) }) {
                    formItem { PresenceNumber(stringResource(R.string.character_presence_daily_min), config.dailyMin, 1000) { n ->
                        update { it.copy(dailyMin = n, dailyMax = it.dailyMax.coerceIn(n, 1000)) }
                    } }
                    formItem { PresenceNumber(stringResource(R.string.character_presence_daily_max), config.dailyMax, 1000) { n ->
                        update { it.copy(dailyMax = n, dailyMin = it.dailyMin.coerceIn(0, n)) }
                    } }
                    formItem { PresenceNumber(stringResource(R.string.character_presence_daily_gap), config.maxGapMinutes, 1440) { n -> update { it.copy(maxGapMinutes = n) } } }
                    item(
                        headlineContent = { Text(stringResource(R.string.character_presence_max_gap_recommend, recommendedMaxGapMinutes(config))) },
                        trailingContent = {
                            TextButton(onClick = {
                                update { it.copy(maxGapMinutes = recommendedMaxGapMinutes(it)) }
                            }) { Text(stringResource(R.string.character_presence_max_gap_apply)) }
                        },
                    )
                    switchItem(
                        checked = config.autoMaxGap,
                        onCheckedChange = { checked ->
                            update { current ->
                                current.copy(
                                    autoMaxGap = checked,
                                    maxGapMinutes = if (checked) recommendedMaxGapMinutes(current) else current.maxGapMinutes,
                                )
                            }
                        },
                        headlineContent = { Text(stringResource(R.string.character_presence_auto_max_gap)) },
                        supportingContent = { Text(stringResource(R.string.character_presence_auto_max_gap_desc)) },
                    )
                    formItem { PresenceNumber(stringResource(R.string.character_entry_probability), config.hitProbability, 100) { n -> update { it.copy(hitProbability = n) } } }
                    formItem { PresenceMinute(stringResource(R.string.character_presence_quiet_start), config.quietStartMinutes) { n -> update { it.copy(quietStartMinutes = n) } } }
                    formItem { PresenceMinute(stringResource(R.string.character_presence_quiet_end), config.quietEndMinutes) { n -> update { it.copy(quietEndMinutes = n) } } }
                    item(headlineContent = { Text(stringResource(R.string.character_presence_replan_note)) })
                }
            }
            item {
                CardGroup(title = { Text(stringResource(R.string.character_presence_sensing)) }) {
                    switchItem(config.notificationEnabled, { value -> update { cfg -> cfg.copy(notificationEnabled = value) } }, headlineContent = { Text(stringResource(R.string.character_presence_notification)) })
                    if (config.notificationEnabled) item(onClick = { picker = "notifications" }, headlineContent = { Text(stringResource(R.string.character_presence_notification_whitelist)) },
                        supportingContent = { Text(stringResource(R.string.character_presence_selected, config.notificationWhitelist.size)) })
                    switchItem(config.mediaEnabled, { value -> update { cfg -> cfg.copy(mediaEnabled = value) } }, headlineContent = { Text(stringResource(R.string.character_presence_media)) })
                    switchItem(config.foregroundDetect, { value -> update { cfg -> cfg.copy(foregroundDetect = value) } }, headlineContent = { Text(stringResource(R.string.character_presence_foreground)) })
                    item(onClick = { picker = "sensitive" }, headlineContent = { Text(stringResource(R.string.character_presence_sensitive)) },
                        supportingContent = { Text(stringResource(R.string.character_presence_sensitive_count, (SensitiveAppPolicy.BUILT_IN - config.disabledSensitivePackages + config.sensitivePackages).size)) })
                    switchItem(config.screenshotEnabled, { value -> update { cfg -> cfg.copy(screenshotEnabled = value) } }, headlineContent = { Text(stringResource(R.string.character_presence_screenshot)) })
                    item(headlineContent = { Text(stringResource(R.string.character_presence_screenshot_privacy)) })
                    if (config.screenshotEnabled) {
                        item(onClick = { picker = "screenshots" }, headlineContent = { Text(stringResource(R.string.character_presence_screenshot_whitelist)) },
                            supportingContent = { Text(stringResource(R.string.character_presence_selected, config.screenshotWhitelist.size)) })
                        formItem { PresenceNumber(stringResource(R.string.character_presence_screenshot_max), config.screenshotDailyMax, 1000) { n -> update { it.copy(screenshotDailyMax = n) } } }
                        formItem {
                            PresenceNumber(stringResource(R.string.character_presence_screenshot_probability), config.screenshotProbability, 100) {
                                n -> update { it.copy(screenshotProbability = n) }
                            }
                        }
                    }
                    switchItem(config.moodEnabled, { value -> update { cfg -> cfg.copy(moodEnabled = value) } }, headlineContent = { Text(stringResource(R.string.character_presence_mood)) })
                }
            }
            item {
                CardGroup(title = { Text(stringResource(R.string.character_presence_permissions)) }) {
                    item(onClick = { openNotificationAccessSettings(context) }, headlineContent = { Text(stringResource(R.string.character_presence_permission_notification)) }, supportingContent = { Text(permissionState(notificationAccess)) })
                    item(onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }, headlineContent = { Text(stringResource(R.string.character_presence_permission_usage)) }, supportingContent = { Text(permissionState(usageAccess)) })
                    item(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }, headlineContent = { Text(stringResource(R.string.character_presence_permission_accessibility)) }, supportingContent = { Text(if (PhoneUseManager.isSupported) permissionState(accessibility) else stringResource(R.string.character_presence_unsupported)) })
                }
            }
            item {
                CardGroup(title = { Text(stringResource(R.string.character_presence_status)) }) {
                    item(headlineContent = { Text(stringResource(R.string.character_presence_today_used, today?.used ?: 0, today?.dailyTarget ?: 0)) })
                    item(headlineContent = { Text(stringResource(R.string.character_presence_today_screenshot, today?.screenshotUsed ?: 0, config.screenshotDailyMax)) })
                    if (settings.experimentalPresenceNextCheck) {
                        item(headlineContent = { Text(stringResource(R.string.character_presence_next_time, next?.let { DateFormat.getDateTimeInstance().format(Date(it)) } ?: stringResource(R.string.character_presence_none))) })
                    }
                    if (BuildConfig.DEBUG) item(onClick = { runtime.triggerManualNow(owner) }, headlineContent = { Text(stringResource(R.string.character_presence_test_now)) })
                }
            }
        }
    }
    if (picker != null) PresenceAppPicker(mode = picker!!, apps = apps, config = config, update = ::update, onDismiss = { picker = null })
}

@Composable
private fun permissionState(granted: Boolean) = stringResource(if (granted) R.string.character_presence_granted else R.string.character_presence_not_granted)

@Composable
private fun PresenceNumber(label: String, value: Int, maxValue: Int, onValue: (Int) -> Unit) {
    var text by remember { mutableStateOf(value.coerceIn(0, maxValue).toString()) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(value, focused) { if (!focused) text = value.coerceIn(0, maxValue).toString() }
    OutlinedTextField(text, { input ->
        text = input
        if (input.isNotEmpty()) onValue(parsePresenceNumber(input, maxValue))
    }, Modifier.fillMaxWidth().onFocusChanged { focus ->
        if (focused && !focus.isFocused) {
            val parsed = parsePresenceNumber(text, maxValue)
            text = parsed.toString()
            onValue(parsed)
        }
        focused = focus.isFocused
    }, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
}

@Composable
private fun PresenceMinute(label: String, value: Int, onValue: (Int) -> Unit) {
    var text by remember { mutableStateOf("%02d:%02d".format(value / 60, value % 60)) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(value, focused) { if (!focused) text = "%02d:%02d".format(value / 60, value % 60) }
    OutlinedTextField(text, { input ->
        if (input.length <= 5 && input.all { it.isDigit() || it == ':' }) {
            text = input
            val bits = input.split(':')
            val hour = bits.getOrNull(0)?.toIntOrNull()
            val minute = bits.getOrNull(1)?.toIntOrNull()
            if (hour in 0..23 && minute in 0..59) onValue(hour!! * 60 + minute!!)
        }
    }, Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }, label = { Text(label) }, singleLine = true, supportingText = { Text("HH:mm") })
}

@Composable
private fun PresenceAppPicker(mode: String, apps: List<PresenceApp>?, config: PresenceConfig,
                              update: ((PresenceConfig) -> PresenceConfig) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val selected = when (mode) {
        "notifications" -> config.notificationWhitelist
        "screenshots" -> config.screenshotWhitelist
        else -> SensitiveAppPolicy.BUILT_IN - config.disabledSensitivePackages + config.sensitivePackages
    }
    val builtIn = SensitiveAppPolicy.BUILT_IN
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(when (mode) {
        "notifications" -> R.string.character_presence_notification_whitelist
        "screenshots" -> R.string.character_presence_screenshot_whitelist
        else -> R.string.character_presence_sensitive
    })) }, text = {
        if (apps == null) CircularProgressIndicator()
        else Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = {
                    update { cfg ->
                        updatePresenceAppSelection(cfg, mode, apps.map { it.packageName }.toSet(), selected = true)
                    }
                }) { Text(stringResource(R.string.character_presence_select_all)) }
                TextButton(onClick = {
                    update { cfg ->
                        updatePresenceAppSelection(cfg, mode, apps.map { it.packageName }.toSet(), selected = false)
                    }
                }) { Text(stringResource(R.string.character_presence_clear_all)) }
            }
            LazyColumn(Modifier.heightIn(max = 460.dp)) {
                items(apps.size) { index ->
                    val app = apps[index]
                    val checked = app.packageName in selected
                    Row(Modifier.fillMaxWidth().clickable {
                        when (mode) {
                            "notifications" -> update { cfg -> cfg.copy(notificationWhitelist = if (checked) cfg.notificationWhitelist - app.packageName else cfg.notificationWhitelist + app.packageName) }
                            "screenshots" -> update { cfg -> cfg.copy(screenshotWhitelist = if (checked) cfg.screenshotWhitelist - app.packageName else cfg.screenshotWhitelist + app.packageName) }
                            else -> update { cfg ->
                                if (app.packageName in builtIn) cfg.copy(disabledSensitivePackages = if (checked) cfg.disabledSensitivePackages + app.packageName else cfg.disabledSensitivePackages - app.packageName)
                                else cfg.copy(sensitivePackages = if (checked) cfg.sensitivePackages - app.packageName else cfg.sensitivePackages + app.packageName)
                            }
                        }
                    }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = checked, onCheckedChange = null)
                        Column(Modifier.weight(1f).padding(start = 8.dp)) { Text(app.label); Text(app.packageName, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) } })
}
