package me.rerere.rikkahub.ui.pages.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.getSelectedTTSProvider
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.TtsVoiceCatalog
import me.rerere.rikkahub.data.model.TtsVoice
import me.rerere.rikkahub.data.model.refreshTtsVoices
import me.rerere.rikkahub.data.model.canRefreshTtsVoices
import me.rerere.tts.provider.TTSProviderSetting
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import org.koin.compose.koinInject

/** Both the call overlay and character editor use field deltas against the latest character. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VoiceCallSettingsSheet(
    character: Character,
    settings: Settings,
    update: ((Character) -> Character) -> Unit,
    onDismiss: () -> Unit,
) {
    val client = koinInject<OkHttpClient>()
    val scope = rememberCoroutineScope()
    val provider = settings.ttsProviders.firstOrNull { it.id == character.ttsProviderId }
        ?: settings.getSelectedTTSProvider()
    var onlineVoices by remember(provider) { mutableStateOf<List<TtsVoice>>(emptyList()) }
    var refreshing by remember(provider) { mutableStateOf(false) }
    var refreshFailed by remember(provider) { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.voice_call_settings))
            FilterChip(selected = character.ttsProviderId == null,
                onClick = { update { it.copy(ttsProviderId = null, ttsVoice = "") } },
                label = { Text(stringResource(R.string.voice_call_provider)) })
            settings.ttsProviders.forEach { provider ->
                FilterChip(selected = character.ttsProviderId == provider.id,
                    onClick = { update { it.copy(ttsProviderId = provider.id, ttsVoice = "") } },
                    label = { Text(provider.name.ifBlank { stringResource(R.string.setting_tts_page_default_name) }) })
            }
            OutlinedTextField(value = character.ttsVoice, onValueChange = { voice -> update { it.copy(ttsVoice = voice) } },
                label = { Text(stringResource(R.string.setting_tts_page_voice_id)) },
                placeholder = { Text(stringResource(R.string.voice_call_voice_default)) }, modifier = Modifier.fillMaxWidth())
            provider?.let { selected ->
                (TtsVoiceCatalog.builtIn.filter { it.provider == TtsVoiceCatalog.type(selected) } + onlineVoices)
                    .distinctBy { it.id }.forEach { voice ->
                    FilterChip(selected = character.ttsVoice == voice.id,
                        onClick = { update { it.copy(ttsProviderId = selected.id, ttsVoice = voice.id) } }, label = { Text(voice.name) })
                }
                TextButton(enabled = !refreshing && canRefreshTtsVoices(selected),
                    onClick = { scope.launch {
                        refreshing = true
                        refreshFailed = false
                        try { onlineVoices = refreshTtsVoices(selected, client) }
                        catch (e: CancellationException) { throw e }
                        catch (_: Exception) { refreshFailed = true }
                        finally { refreshing = false }
                    } }) { Text(stringResource(R.string.refresh)) }
                if (refreshFailed) Text(stringResource(R.string.voice_call_refresh_failed))
                if (!canRefreshTtsVoices(selected)) Text(stringResource(if (selected is TTSProviderSetting.Volcengine)
                    R.string.voice_call_refresh_credentials else R.string.voice_call_refresh_unavailable))
            }
            Text("${stringResource(R.string.setting_tts_page_speed)}: %.2f×".format(character.speechRate))
            Slider(value = character.speechRate.coerceIn(0.5f, 2f), valueRange = 0.5f..2f,
                onValueChange = { speed -> update { it.copy(speechRate = speed) } })
            OutlinedTextField(value = character.voiceGreeting,
                onValueChange = { greeting -> update { it.copy(voiceGreeting = greeting) } },
                label = { Text(stringResource(R.string.voice_call_greeting)) }, modifier = Modifier.fillMaxWidth())
        }
    }
}
