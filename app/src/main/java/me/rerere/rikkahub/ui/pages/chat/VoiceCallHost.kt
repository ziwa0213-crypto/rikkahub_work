package me.rerere.rikkahub.ui.pages.chat

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.*
import me.rerere.ai.ui.UIMessagePart
import me.rerere.asr.ASRController
import me.rerere.asr.ASRProviderSetting
import me.rerere.asr.providers.*
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.*
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.TtsVoiceCatalog
import me.rerere.rikkahub.data.model.findCharacter
import me.rerere.rikkahub.data.model.isGroupChat
import me.rerere.rikkahub.data.model.isPulseChat
import me.rerere.rikkahub.ui.components.message.ChatMessageToolStep
import me.rerere.rikkahub.ui.components.ui.ChainOfThought
import me.rerere.rikkahub.ui.components.ui.permission.*
import me.rerere.rikkahub.ui.context.LocalASRState
import me.rerere.rikkahub.ui.context.LocalTTSState
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.utils.stripMarkdown
import me.rerere.tts.controller.TtsController
import me.rerere.tts.model.PlaybackStatus
import me.rerere.tts.provider.TTSManager
import okhttp3.OkHttpClient
import org.koin.compose.koinInject

internal val LocalStartVoiceCall = staticCompositionLocalOf<(() -> Unit)?> { null }

@Composable
internal fun VoiceCallHost(vm: ChatVM, settings: Settings, assistant: Assistant, content: @Composable () -> Unit) {
    val conversation by vm.conversation.collectAsStateWithLifecycle()
    val character = settings.findCharacter(conversation.assistantId)
        ?.takeUnless { conversation.isGroupChat() || conversation.isPulseChat() }
    // Disabled/non-character chats do not instantiate a player, permission UI or audio focus request.
    if (!settings.experimentalVoiceCall || character == null) {
        content()
        return
    }
    val context = LocalContext.current.applicationContext
    val client = koinInject<OkHttpClient>()
    val manager = koinInject<TTSManager>()
    val store = koinInject<SettingsStore>()
    val scope = rememberCoroutineScope()
    val tts = remember(vm) { TtsController(context, manager) }
    val call = vm.voiceCall
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val focus = remember(call) { AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
        .setOnAudioFocusChangeListener { change -> if (change < 0) call.stop() }.build() }
    val state by call.state.collectAsStateWithLifecycle()
    val provider = settings.getSelectedASRProvider()
    val voiceProvider = character?.let { TtsVoiceCatalog.resolve(it, settings.ttsProviders, settings.getSelectedTTSProvider()) }
    val permission = rememberPermissionState(PermissionRecordAudio)
    PermissionManager(permission)
    val toaster = LocalToaster.current
    val dictation = LocalASRState.current
    val globalTts = LocalTTSState.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var showSettings by remember { mutableStateOf(false) }
    val pending = conversation.currentMessages.flatMap { it.parts }.filterIsInstance<UIMessagePart.Tool>().filter { it.isPending }
    val askTool = pending.firstOrNull { it.toolName == "ask_user" }
    val questions = remember(askTool) { askTool?.let(::voiceCallQuestions).orEmpty() }
    val answers = remember(askTool?.toolCallId) { mutableStateMapOf<String, String>() }
    val nextQuestion = questions.firstOrNull { it.questionId !in answers }
    val handleAnswer by rememberUpdatedState<(VoiceCallQuestion, String) -> Unit>({ q, text ->
        answers[q.questionId] = text
        if (questions.all { it.questionId in answers }) {
            askTool?.let { tool -> vm.handleToolAnswer(tool.toolCallId, buildJsonObject {
                put("answers", buildJsonObject { answers.forEach { (id, answer) -> put(id, answer) } })
            }.toString()) }
        }
    })
    val currentVoice by rememberUpdatedState(voiceProvider)
    val currentSpeed by rememberUpdatedState(character?.speechRate ?: 1f)

    LaunchedEffect(state.active, pending, nextQuestion) {
        if (state.active) call.approval(pending.isNotEmpty(), nextQuestion)
    }
    DisposableEffect(call, lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) call.stop() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); call.stop(); tts.dispose() }
    }
    LaunchedEffect(settings.experimentalVoiceCall, character?.id, provider, voiceProvider) {
        if (!settings.experimentalVoiceCall || character == null || provider == null || voiceProvider == null) call.stop()
    }
    if (state.active) {
        DisposableEffect(focus) {
            if (audioManager.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) call.stop()
            onDispose { audioManager.abandonAudioFocusRequest(focus) }
        }
        val view = LocalView.current
        DisposableEffect(view) {
            val previous = view.keepScreenOn
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = previous }
        }
    }
    val start: () -> Unit = {
        val error = when {
            character == null || !settings.experimentalVoiceCall -> context.getString(R.string.voice_call_description)
            provider == null -> context.getString(R.string.chat_page_voice_configure_asr)
            !voiceCallAsrConfigured(provider) -> context.getString(R.string.chat_page_voice_configure_key)
            voiceProvider == null -> context.getString(R.string.voice_call_configure_tts)
            vm.currentChatModel.value == null -> context.getString(R.string.chat_page_voice_select_model)
            dictation.state.value.isRecording -> context.getString(R.string.chat_page_voice_finish_dictation)
            pending.isNotEmpty() -> context.getString(R.string.chat_page_voice_pending_tools)
            vm.messageQueue.value.paused -> context.getString(R.string.chat_page_voice_resume_queue)
            else -> null
        }
        when {
            error != null -> toaster.show(message = error)
            !permission.allRequiredPermissionsGranted -> permission.requestPermissions()
            else -> {
                vm.voiceSession.stop()
                globalTts.stop()
                tts.setProvider(voiceProvider)
                tts.setSpeed(checkNotNull(character).speechRate.coerceIn(0.5f, 2f))
                call.start(
                    createAsr = { createCallAsr(context, client, checkNotNull(provider)) },
                    serverVad = checkNotNull(provider).supportsServerVadVoiceMode,
                    speak = { reply ->
                        val spoken = filterVoiceCallSpeech(reply).stripMarkdown()
                        if (spoken.isNotBlank()) {
                            tts.stopAndJoin()
                            tts.setProvider(currentVoice)
                            tts.setSpeed(currentSpeed.coerceIn(0.5f, 2f))
                            tts.speak(spoken)
                            combine(tts.isSpeaking, tts.error) { speaking, error ->
                                check(error == null) { error.orEmpty() }; !speaking
                            }.first { it }
                        }
                    },
                    stopSpeaking = tts::stop,
                    isPlaying = { tts.playbackState.value.status == PlaybackStatus.Playing },
                    greeting = character.voiceGreeting,
                    answerQuestion = { q, text -> handleAnswer(q, text) },
                )
            }
        }
    }
    CompositionLocalProvider(LocalStartVoiceCall provides start) {
        Box(Modifier.fillMaxSize()) {
            Box(if (state.active) Modifier.clearAndSetSemantics {} else Modifier) { content() }
            if (state.active && character != null) VoiceCallOverlay(call, character, assistant, tts.amplitude,
                onSettings = { showSettings = true }, approvalContent = {
                    Box(Modifier.verticalScroll(rememberScrollState()).padding(8.dp)) {
                        ChainOfThought(steps = pending, collapsedVisibleCount = pending.size) { tool ->
                            ChatMessageToolStep(tool, assistant = assistant,
                                onToolApproval = vm::handleToolApproval, onToolAnswer = vm::handleToolAnswer)
                        }
                    }
                })
        }
    }
    if (showSettings && character != null) VoiceCallSettingsSheet(character, settings,
        update = { change -> scope.launch { store.update { latest -> latest.copy(characters = latest.characters.map {
            if (it.id == character.id) change(it) else it
        }) } } }, onDismiss = { showSettings = false })
}

internal fun voiceCallQuestions(tool: UIMessagePart.Tool): List<VoiceCallQuestion> = try {
    tool.inputAsJson().jsonObject["questions"]?.jsonArray.orEmpty().map { value ->
        val obj = value.jsonObject
        val id = obj["id"]?.jsonPrimitive?.content.orEmpty()
        val options = obj["options"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
        VoiceCallQuestion("${tool.toolCallId}:$id", id,
            listOf(obj["question"]?.jsonPrimitive?.content.orEmpty(), options.joinToString("、"))
                .filter(String::isNotBlank).joinToString("。"))
    }
} catch (_: IllegalArgumentException) { emptyList() }

private fun createCallAsr(context: Context, client: OkHttpClient, provider: ASRProviderSetting): ASRController = when (provider) {
    is ASRProviderSetting.OpenAIRealtime -> OpenAIRealtimeASRController(context, client, provider)
    is ASRProviderSetting.DashScope -> DashScopeASRController(context, client, provider)
    is ASRProviderSetting.Volcengine -> VolcengineASRController(context, client, provider)
    is ASRProviderSetting.MiMo -> MiMoASRController(context, client, provider)
    is ASRProviderSetting.Step -> StepASRController(context, client, provider)
    is ASRProviderSetting.DeepSeek -> DeepSeekASRController(context, client, provider)
}
