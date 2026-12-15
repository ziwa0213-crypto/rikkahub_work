package me.rerere.rikkahub.ui.pages.chat

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.Canvas
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Menu03
import me.rerere.hugeicons.stroke.Settings03

@Composable
internal fun VoiceCallOverlay(
    controller: VoiceCallController,
    character: Character,
    assistant: Assistant,
    amplitude: StateFlow<Float>,
    onSettings: () -> Unit,
    approvalContent: @Composable () -> Unit,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    val currentState by rememberUpdatedState(state)
    val amp by amplitude.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val breathing = rememberInfiniteTransition(label = "callBreathing")
    val breath by breathing.animateFloat(1f, 1.055f,
        infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "listening")
    val thought by breathing.animateFloat(1f, 1.025f,
        infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "thinking")
    val scale = when {
        state.phase == VoicePhase.Speaking -> 1f + amp.coerceIn(0f, 1f) * 0.18f
        state.phase == VoicePhase.Waiting -> thought
        state.phase == VoicePhase.Listening && !state.muted -> breath
        else -> 1f
    }
    BackHandler { controller.stop() }
    Box(Modifier.fillMaxSize().background(colors.background).pointerInput(controller) {
        // The full-screen layer owns empty-space touches too; they must not reach chat input below it.
        awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
    }) {
        AssistantBackground(assistant, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                FilledTonalIconButton(onClick = controller::stop, modifier = Modifier.size(48.dp)) {
                    Icon(HugeIcons.Menu03, stringResource(R.string.chat_page_open_conversation_list))
                }
                FilledTonalIconButton(onClick = onSettings, modifier = Modifier.size(48.dp)) {
                    Icon(HugeIcons.Settings03, stringResource(R.string.voice_call_settings))
                }
            }
            Spacer(Modifier.weight(0.5f))
            Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
                val haloScale = if (state.phase == VoicePhase.Speaking) 1f + amp * 0.16f else breath
                if (state.phase in listOf(VoicePhase.Listening, VoicePhase.Speaking) && !state.muted) {
                    Box(Modifier.size(232.dp).graphicsLayer { scaleX = haloScale; scaleY = haloScale }
                        .background(colors.primary.copy(alpha = 0.12f), CircleShape))
                }
                val avatarModifier = Modifier.size(220.dp).graphicsLayer {
                        scaleX = scale; scaleY = scale
                        translationY = if (state.phase == VoicePhase.Speaking) -amp * 6.dp.toPx() else 0f
                    }.clip(CircleShape).background(Brush.linearGradient(listOf(colors.primaryContainer,
                        colors.secondaryContainer, colors.tertiaryContainer)))
                if (character.avatar == Avatar.Dummy) {
                    Box(avatarModifier, contentAlignment = Alignment.Center) {
                        Text(character.name.take(1), style = MaterialTheme.typography.displayLarge,
                            color = colors.onPrimaryContainer)
                    }
                } else UIAvatar(name = character.name, value = character.avatar, shape = CircleShape,
                    modifier = avatarModifier)
            }
            Spacer(Modifier.height(20.dp))
            Text(character.name, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            Text(state.error ?: stringResource(when {
                state.awaitingApproval -> R.string.voice_call_approval
                state.muted -> R.string.voice_call_muted
                state.phase == VoicePhase.Speaking -> R.string.voice_call_speaking
                state.phase == VoicePhase.Waiting -> R.string.voice_call_thinking
                state.phase == VoicePhase.Connecting -> R.string.chat_page_voice_connecting
                state.phase == VoicePhase.Transcribing -> R.string.chat_page_voice_transcribing
                else -> R.string.voice_call_listening
            }), color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.weight(0.5f))
            if (state.awaitingApproval) Box(Modifier.fillMaxWidth().heightIn(max = 260.dp)) { approvalContent() }
            val text = if (state.phase == VoicePhase.Speaking) state.response else state.transcript
            if (text.isNotBlank()) Surface(color = colors.surfaceContainer.copy(alpha = 0.9f),
                shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Text(text, Modifier.padding(16.dp), maxLines = 5, textAlign = TextAlign.Center,
                    color = colors.onSurfaceVariant)
            }
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                var held by remember { mutableStateOf(false) }
                val label = stringResource(when {
                    state.phase == VoicePhase.Speaking -> R.string.voice_call_interrupt
                    held -> R.string.voice_call_release
                    !state.muted && state.phase == VoicePhase.Listening -> R.string.voice_call_cancel
                    else -> R.string.voice_call_hold
                })
                Surface(color = colors.primaryContainer, shape = CircleShape,
                    modifier = Modifier.weight(1f).semantics { contentDescription = label }
                        .pointerInput(controller) {
                            detectTapGestures(onPress = {
                                if (currentState.phase != VoicePhase.Speaking) coroutineScope {
                                    val timer = launch { delay(180); held = true; controller.setMuted(false) }
                                    val released = tryAwaitRelease()
                                    timer.cancel()
                                    if (held && released) controller.submit()
                                    else if (released) controller.setMuted(!currentState.muted)
                                    held = false
                                } else if (tryAwaitRelease()) controller.interrupt()
                            })
                        }) { Text(label, Modifier.padding(20.dp), textAlign = TextAlign.Center) }
                val micDescription = stringResource(if (state.muted) R.string.voice_call_unmute else R.string.voice_call_mute)
                FilledTonalIconButton(onClick = { controller.setMuted(!state.muted) }, modifier = Modifier.size(54.dp)
                    .semantics { contentDescription = micDescription }) {
                    Canvas(Modifier.size(24.dp)) {
                        drawRoundRect(colors.onSecondaryContainer, topLeft = Offset(size.width * .38f, 0f),
                            size = androidx.compose.ui.geometry.Size(size.width * .24f, size.height * .6f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * .12f))
                        drawLine(colors.onSecondaryContainer, Offset(size.width * .5f, size.height * .6f),
                            Offset(size.width * .5f, size.height), strokeWidth = 2.dp.toPx())
                        if (state.muted) drawLine(colors.onSecondaryContainer, Offset.Zero,
                            Offset(size.width, size.height), strokeWidth = 2.dp.toPx())
                    }
                }
                val hangup = stringResource(R.string.voice_call_hangup)
                FilledIconButton(onClick = controller::stop,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.error, contentColor = colors.onError),
                    modifier = Modifier.size(54.dp).semantics { contentDescription = hangup }) { Text("×") }
            }
        }
    }
}
