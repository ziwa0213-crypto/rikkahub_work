package me.rerere.rikkahub.ui.pages.setting

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Column
import me.rerere.rikkahub.data.datastore.UiMode
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import me.rerere.rikkahub.IM_MODE_PREFERENCE
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.data.datastore.AUTO_COMPRESS_THRESHOLD_RANGE
import me.rerere.rikkahub.data.datastore.BackgroundEffectType
import me.rerere.rikkahub.data.datastore.ChatScrollMode
import me.rerere.rikkahub.data.datastore.DisplaySetting
import me.rerere.rikkahub.ui.components.ai.LiquidGlassCircuitBreaker
import me.rerere.rikkahub.ui.components.ai.shouldUseNativeLiquidGlass
import me.rerere.rikkahub.ui.components.group.rememberModeSwitchAction
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.CardGroup
import me.rerere.rikkahub.ui.components.ui.CardGroupValue
import me.rerere.rikkahub.ui.components.ui.ConnectedChoiceButtons
import me.rerere.rikkahub.ui.components.ui.ConnectedChoiceLabel
import me.rerere.rikkahub.ui.components.ui.switchItem
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.hooks.rememberSharedPreferenceBoolean
import me.rerere.rikkahub.ui.theme.CustomColors
import me.rerere.rikkahub.utils.plus
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingPreferencesGeneralPage(vm: SettingVM = koinViewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var alarmOverlayAllowed by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    LifecycleResumeEffect(context) {
        alarmOverlayAllowed = Settings.canDrawOverlays(context)
        onPauseOrDispose {}
    }
    val navController = LocalNavController.current
    val switchMode = rememberModeSwitchAction(navController)
    val settings by vm.settings.collectAsStateWithLifecycle()
    var chooseDefaultMode by remember { mutableStateOf(false) }
    val liquidUnavailable by LiquidGlassCircuitBreaker.unavailable.collectAsStateWithLifecycle()
    var displaySetting by remember(settings) { mutableStateOf(settings.displaySetting) }
    var ttsPlaybackSpeed by remember(settings.defaultTTSPlaybackSpeed) {
        mutableFloatStateOf(settings.defaultTTSPlaybackSpeed)
    }

    fun updateDisplaySetting(setting: DisplaySetting) {
        displaySetting = setting
        vm.updateSettings { it.copy(displaySetting = setting) }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    if (chooseDefaultMode) {
        ModalBottomSheet(onDismissRequest = { chooseDefaultMode = false }) {
            Column {
                listOf(UiMode.CHAT, UiMode.ROLE).forEach { choice ->
                    TextButton(onClick = {
                        vm.updateSettings { it.copy(defaultMode = choice, defaultModeChosen = true) }
                        chooseDefaultMode = false
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(if (choice == UiMode.CHAT) R.string.default_mode_work else R.string.default_mode_role))
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(stringResource(R.string.setting_page_preferences_general))
                },
                navigationIcon = {
                    BackButton()
                },
                scrollBehavior = scrollBehavior,
                colors = CustomColors.topBarColors
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = CustomColors.topBarColors.containerColor
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding + PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                CardGroup {
                    item(onClick = { chooseDefaultMode = true },
                        headlineContent = { Text(stringResource(R.string.setting_default_mode)) },
                        supportingContent = { Text(stringResource(R.string.default_mode_desc)) },
                        trailingContent = { CardGroupValue(stringResource(if (settings.defaultMode == UiMode.ROLE)
                            R.string.default_mode_role else R.string.default_mode_work)) })
                    item(onClick = { navController.navigate(Screen.PulseBackgroundSettings) },
                        headlineContent = { Text(stringResource(R.string.pulse_background_title)) },
                        supportingContent = { Text(stringResource(R.string.pulse_keepalive_description)) })
                    item(
                        onClick = {
                            context.startActivity(Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                "package:${context.packageName}".toUri(),
                            ))
                        },
                        headlineContent = { Text(stringResource(R.string.setting_alarm_background_title)) },
                        supportingContent = { Text(stringResource(R.string.setting_alarm_background_description)) },
                        trailingContent = {
                            CardGroupValue(stringResource(if (alarmOverlayAllowed) {
                                R.string.setting_alarm_background_granted
                            } else R.string.pulse_permission_missing))
                        },
                    )
                }
            }
            item {
                var createNewConversationOnStart by rememberSharedPreferenceBoolean(
                    "create_new_conversation_on_start",
                    true
                )
                var imMode by rememberSharedPreferenceBoolean(IM_MODE_PREFERENCE, false)
                val navController = LocalNavController.current
                CardGroup {
                    switchItem(
                        checked = imMode,
                        onCheckedChange = { enabled ->
                            imMode = enabled
                            if (enabled) {
                                scope.launch {
                                    vm.updateSettingsAndAwait { latest -> latest }
                                    // All modes share IM navigation; keep the current mode when enabling it.
                                    navController.clearAndNavigate(Screen.Home)
                                }
                            } else {
                                // Reuse each mode's classic entry instead of inventing an unowned work chat.
                                switchMode(settings.uiMode)
                            }
                        },
                        supportingContent = { Text(stringResource(R.string.setting_page_im_mode_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_page_im_mode)) },
                    )
                    switchItem(
                        checked = createNewConversationOnStart,
                        onCheckedChange = { createNewConversationOnStart = it },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_create_new_conversation_on_start_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_create_new_conversation_on_start_title)) },
                    )
                    switchItem(
                        checked = displaySetting.sendOnEnter,
                        onCheckedChange = { updateDisplaySetting(displaySetting.copy(sendOnEnter = it)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_send_on_enter_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_send_on_enter_title)) },
                    )
                }
            }

            item {
                CardGroup {
                    switchItem(
                        checked = settings.enableAutoCompress,
                        onCheckedChange = {
                            vm.updateSettings { latest -> latest.copy(enableAutoCompress = it) }
                        },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_auto_compress_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_auto_compress_title)) },
                    )
                    if (settings.enableAutoCompress) {
                        formItem(
                            headlineContent = { Text(stringResource(R.string.setting_display_page_auto_compress_threshold_title)) },
                            supportingContent = { Text(stringResource(R.string.setting_display_page_auto_compress_threshold_desc)) },
                            trailingContent = {
                                CardGroupValue("${(settings.autoCompressThreshold * 100).roundToInt()}%")
                            },
                        ) {
                            Slider(
                                value = settings.autoCompressThreshold,
                                onValueChange = {
                                    // 按 5% 取整，避免浮点误差存成 0.79999995 之类的值
                                    val value = (it * 20).roundToInt() / 20f
                                    vm.updateSettings { latest -> latest.copy(autoCompressThreshold = value) }
                                },
                                valueRange = AUTO_COMPRESS_THRESHOLD_RANGE,
                                steps = 8,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    switchItem(
                        checked = displaySetting.swipeToConversationMap,
                        onCheckedChange = { updateDisplaySetting(displaySetting.copy(swipeToConversationMap = it)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_swipe_to_conversation_map_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_swipe_to_conversation_map_title)) },
                    )
                }
            }

            item {
                CardGroup {
                    switchItem(
                        checked = displaySetting.showMessageJumper,
                        onCheckedChange = { updateDisplaySetting(displaySetting.copy(showMessageJumper = it)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_show_message_jumper_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_show_message_jumper_title)) },
                    )
                    if (displaySetting.showMessageJumper) {
                        switchItem(
                            checked = displaySetting.messageJumperOnLeft,
                            onCheckedChange = { updateDisplaySetting(displaySetting.copy(messageJumperOnLeft = it)) },
                            supportingContent = { Text(stringResource(R.string.setting_display_page_message_jumper_position_desc)) },
                            headlineContent = { Text(stringResource(R.string.setting_display_page_message_jumper_position_title)) },
                        )
                    }
                    formItem(
                        headlineContent = { Text(stringResource(R.string.setting_display_page_chat_scroll_mode_title)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_chat_scroll_mode_desc)) },
                    ) {
                        ConnectedChoiceButtons(
                            options = ChatScrollMode.entries,
                            selected = displaySetting.chatScrollMode,
                            onSelect = { updateDisplaySetting(displaySetting.copy(chatScrollMode = it)) },
                        ) { mode, selected ->
                            ConnectedChoiceLabel(
                                text = when (mode) {
                                    ChatScrollMode.PIN_MESSAGE -> stringResource(R.string.setting_display_page_chat_scroll_mode_pin)
                                    ChatScrollMode.FOLLOW_REPLY -> stringResource(R.string.setting_display_page_chat_scroll_mode_follow)
                                },
                                selected = selected,
                            )
                        }
                    }
                    switchItem(
                        checked = displaySetting.swipeToConversationMap,
                        onCheckedChange = { updateDisplaySetting(displaySetting.copy(swipeToConversationMap = it)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_swipe_to_conversation_map_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_swipe_to_conversation_map_title)) },
                    )
                }
            }

            item {
                CardGroup {
                    switchItem(
                        checked = displaySetting.enableBlurEffect,
                        onCheckedChange = { updateDisplaySetting(displaySetting.copy(enableBlurEffect = it)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_background_effect_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_background_effect_title)) },
                    )
                    if (displaySetting.enableBlurEffect) {
                        formItem(
                            headlineContent = { Text(stringResource(R.string.setting_display_page_background_effect_type)) },
                        ) {
                            ConnectedChoiceButtons(
                                options = listOf(BackgroundEffectType.LIQUID, BackgroundEffectType.BLUR),
                                selected = if (displaySetting.backgroundEffectType == BackgroundEffectType.GLASS) {
                                    BackgroundEffectType.LIQUID
                                } else displaySetting.backgroundEffectType,
                                onSelect = { updateDisplaySetting(displaySetting.copy(backgroundEffectType = it)) },
                            ) { type, selected ->
                                ConnectedChoiceLabel(
                                    text = when (type) {
                                        BackgroundEffectType.BLUR -> stringResource(R.string.setting_display_page_background_effect_blur)
                                        BackgroundEffectType.GLASS, BackgroundEffectType.LIQUID -> stringResource(R.string.setting_display_page_background_effect_liquid)
                                    },
                                    selected = selected,
                                )
                            }
                            if (displaySetting.backgroundEffectType == BackgroundEffectType.LIQUID) {
                                val effective = shouldUseNativeLiquidGlass(
                                    apiLevel = Build.VERSION.SDK_INT,
                                    setting = displaySetting,
                                    unavailable = liquidUnavailable,
                                )
                                val status = when {
                                    effective ->
                                        R.string.setting_display_page_background_effect_status_active
                                    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ->
                                        R.string.setting_display_page_background_effect_status_low_api
                                    else ->
                                        R.string.setting_display_page_background_effect_status_failed
                                }
                                Text(
                                    text = stringResource(status),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (liquidUnavailable) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                    switchItem(
                        checked = displaySetting.enableMessageGenerationHapticEffect,
                        onCheckedChange = {
                            updateDisplaySetting(displaySetting.copy(enableMessageGenerationHapticEffect = it))
                        },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_enable_message_generation_haptic_effect_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_enable_message_generation_haptic_effect_title)) },
                    )
                }
            }

            item {
                CardGroup {
                    switchItem(
                        checked = displaySetting.skipCropImage,
                        onCheckedChange = { updateDisplaySetting(displaySetting.copy(skipCropImage = it)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_skip_crop_image_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_skip_crop_image_title)) },
                    )
                    switchItem(
                        checked = displaySetting.pasteLongTextAsFile,
                        onCheckedChange = { updateDisplaySetting(displaySetting.copy(pasteLongTextAsFile = it)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_paste_long_text_as_file_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_paste_long_text_as_file_title)) },
                    )
                    if (displaySetting.pasteLongTextAsFile) {
                        formItem(
                            headlineContent = { Text(stringResource(R.string.setting_display_page_paste_long_text_threshold_title)) },
                            trailingContent = { CardGroupValue("${displaySetting.pasteLongTextThreshold}") },
                        ) {
                            Slider(
                                value = displaySetting.pasteLongTextThreshold.toFloat(),
                                onValueChange = {
                                    updateDisplaySetting(displaySetting.copy(pasteLongTextThreshold = it.toInt()))
                                },
                                valueRange = 100f..10000f,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            item {
                CardGroup {
                    switchItem(
                        checked = displaySetting.enableVolumeKeyScroll,
                        onCheckedChange = { updateDisplaySetting(displaySetting.copy(enableVolumeKeyScroll = it)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_volume_key_scroll_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_volume_key_scroll_title)) },
                    )
                    if (displaySetting.enableVolumeKeyScroll) {
                        formItem(
                            headlineContent = { Text(stringResource(R.string.setting_display_page_volume_key_scroll_ratio)) },
                            trailingContent = { CardGroupValue("${(displaySetting.volumeKeyScrollRatio * 100).toInt()}%") },
                        ) {
                            Slider(
                                value = displaySetting.volumeKeyScrollRatio,
                                onValueChange = {
                                    updateDisplaySetting(displaySetting.copy(volumeKeyScrollRatio = it))
                                },
                                valueRange = 0.25f..1.0f,
                                steps = 2,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            item {
                CardGroup(
                    title = { Text(stringResource(R.string.setting_page_tts_settings)) },
                ) {
                    formItem(
                        headlineContent = { Text(stringResource(R.string.setting_tts_page_default_playback_speed)) },
                        supportingContent = { Text(stringResource(R.string.setting_tts_page_default_playback_speed_description)) },
                        trailingContent = { CardGroupValue("x${"%.1f".format(ttsPlaybackSpeed)}") },
                    ) {
                        Slider(
                            value = ttsPlaybackSpeed,
                            onValueChange = {
                                ttsPlaybackSpeed = (it * 10).roundToInt() / 10f
                            },
                            onValueChangeFinished = {
                                vm.updateSettings {
                                    it.copy(defaultTTSPlaybackSpeed = ttsPlaybackSpeed)
                                }
                            },
                            valueRange = 0.5f..2.0f,
                            steps = 14,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    switchItem(
                        checked = displaySetting.ttsOnlyReadQuoted,
                        onCheckedChange = { updateDisplaySetting(displaySetting.copy(ttsOnlyReadQuoted = it)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_tts_only_read_quoted_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_tts_only_read_quoted_title)) },
                    )
                    switchItem(
                        checked = displaySetting.ttsOnlyReadOutsideBrackets,
                        onCheckedChange = { updateDisplaySetting(displaySetting.copy(ttsOnlyReadOutsideBrackets = it)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_tts_read_outside_brackets_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_tts_read_outside_brackets_title)) },
                    )
                    switchItem(
                        checked = displaySetting.autoPlayTTSAfterGeneration,
                        onCheckedChange = { updateDisplaySetting(displaySetting.copy(autoPlayTTSAfterGeneration = it)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_auto_play_tts_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_auto_play_tts_title)) },
                    )
                    switchItem(
                        checked = displaySetting.voiceModeListenWhileReplying,
                        onCheckedChange = { updateDisplaySetting(displaySetting.copy(voiceModeListenWhileReplying = it)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_voice_listen_while_replying_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_voice_listen_while_replying_title)) },
                    )
                }
            }
        }
    }
}
