package me.rerere.rikkahub.service

import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.AppScope
import me.rerere.rikkahub.CHAT_COMPLETED_NOTIFICATION_CHANNEL_ID
import me.rerere.rikkahub.CHAT_LIVE_UPDATE_NOTIFICATION_CHANNEL_ID
import me.rerere.rikkahub.R
import me.rerere.rikkahub.conversationIntent
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.event.AppEvent
import me.rerere.rikkahub.data.event.AppEventBus
import me.rerere.rikkahub.data.event.GenerationOutcome
import me.rerere.rikkahub.data.model.GenerationPhase
import me.rerere.rikkahub.data.model.findCharacter
import me.rerere.rikkahub.data.model.generationPhase
import me.rerere.rikkahub.data.model.isPulseChat
import me.rerere.rikkahub.service.character.SensitiveAppPolicy
import me.rerere.rikkahub.service.character.shouldNotifyPresence
import me.rerere.rikkahub.utils.cancelNotification
import me.rerere.rikkahub.utils.sendNotification
import java.util.concurrent.ConcurrentHashMap
import kotlin.uuid.Uuid

// Live Update 通知节流间隔：流式输出每个chunk都会触发一次更新，
// notify() 是 binder IPC 且系统本身会对高频更新限流，必须在应用侧节流
private const val LIVE_UPDATE_NOTIFICATION_THROTTLE_MS = 1000L

/**
 * 订阅 [AppEventBus] 上的聊天生成事件，负责后台生成相关的系统通知
 * （Live Update 进度通知和生成完成通知）。
 */
class ChatNotificationManager(
    private val context: Application,
    appScope: AppScope,
    eventBus: AppEventBus,
    private val settingsStore: SettingsStore,
    private val lazyChatService: Lazy<ChatService>,
) {
    private val isForeground = MutableStateFlow(false)
    private val liveUpdateLastSentAt = ConcurrentHashMap<Uuid, Long>()
    private fun isPulse(conversationId: Uuid): Boolean =
        lazyChatService.value.getConversationFlow(conversationId).value.isPulseChat()

    private fun isTemporaryCharacterTurn(conversationId: Uuid): Boolean =
        lazyChatService.value.isTemporaryCharacterTurn(conversationId)

    init {
        // ProcessLifecycleOwner 要求在主线程注册观察者
        appScope.launch {
            ProcessLifecycleOwner.get().lifecycle.addObserver(
                LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> isForeground.value = true
                        Lifecycle.Event.ON_STOP -> isForeground.value = false
                        else -> {}
                    }
                }
            )
        }
        appScope.launch(Dispatchers.Default) {
            eventBus.events.collect { event ->
                when (event) {
                    is AppEvent.ChatGenerationUpdate -> handleGenerationUpdate(event)
                    is AppEvent.ChatGenerationEnded -> handleGenerationEnded(event)
                    else -> {}
                }
            }
        }
    }

    private fun handleGenerationUpdate(event: AppEvent.ChatGenerationUpdate) {
        if (isPulse(event.conversationId) || isTemporaryCharacterTurn(event.conversationId)) return
        if (isForeground.value) return
        val displaySetting = settingsStore.settingsFlow.value.displaySetting
        if (!displaySetting.enableNotificationOnMessageGeneration) return
        if (!displaySetting.enableLiveUpdateNotification) return

        val now = SystemClock.elapsedRealtime()
        val lastSentAt = liveUpdateLastSentAt[event.conversationId]
        if (lastSentAt != null && now - lastSentAt < LIVE_UPDATE_NOTIFICATION_THROTTLE_MS) return
        liveUpdateLastSentAt[event.conversationId] = now

        val message = if (event.conversationId == settingsStore.settingsFlow.value.pulse.conversationId) {
            UIMessage.assistant(context.getString(R.string.pulse_sensing_turn_summary))
        } else {
            event.lastMessage
        }
        sendLiveUpdateNotification(event.conversationId, message, event.senderName)
    }

    private suspend fun handleGenerationEnded(event: AppEvent.ChatGenerationEnded) {
        if (isPulse(event.conversationId)) return
        val settings = settingsStore.settingsFlow.value
        event.presenceCharacterId?.let { characterId ->
            val cfg = settings.findCharacter(characterId)?.presence ?: return
            if (!shouldNotifyPresence(
                    isForeground.value,
                    settings.displaySetting.enableNotificationOnMessageGeneration,
                    cfg.enabled,
                    SensitiveAppPolicy.isSensitiveNow(context, cfg)
                )) {
                return
            }
        }
        // Autonomous turns never own the live-update notification of another conversation.
        if (event.presenceCharacterId == null) cancelLiveUpdateNotification(event.conversationId)
        when (event.outcome) {
            GenerationOutcome.CANCELLED -> Unit
            GenerationOutcome.FAILED -> sendGenerationFailureNotification(event)
            GenerationOutcome.SUCCESS -> {
                val contentPreview = event.contentPreview?.takeIf { it.isNotBlank() } ?: return
                if (isForeground.value) return
                if (!settingsStore.settingsFlow.value.displaySetting.enableNotificationOnMessageGeneration) return
                sendGenerationDoneNotification(
                    event.conversationId,
                    event.senderName,
                    if (event.conversationId == settingsStore.settingsFlow.value.pulse.conversationId) {
                        context.getString(R.string.pulse_sensing_turn_summary)
                    } else {
                        contentPreview
                    }
                )
            }
        }
    }

    private fun sendGenerationFailureNotification(event: AppEvent.ChatGenerationEnded) {
        context.sendNotification(
            channelId = CHAT_COMPLETED_NOTIFICATION_CHANNEL_ID,
            notificationId = GENERATION_FAILURE_NOTIFICATION_ID,
        ) {
            title = context.getString(R.string.notification_generation_failed_title)
            content = if (event.conversationId == settingsStore.settingsFlow.value.pulse.conversationId) {
                context.getString(R.string.pulse_sensing_failure)
            } else {
                event.failureMessage?.takeIf { it.isNotBlank() }?.take(160)
                    ?: context.getString(R.string.notification_generation_failed_message)
            }
            subText = event.senderName
            autoCancel = true
            useDefaults = true
            category = NotificationCompat.CATEGORY_ERROR
            useBigTextStyle = true
            contentIntent = getPendingIntent(context, event.conversationId)
        }
    }

    private fun sendGenerationDoneNotification(
        conversationId: Uuid,
        senderName: String,
        contentPreview: String
    ) {
        context.sendNotification(
            channelId = CHAT_COMPLETED_NOTIFICATION_CHANNEL_ID,
            notificationId = 1
        ) {
            title = senderName
            content = contentPreview
            autoCancel = true
            useDefaults = true
            category = NotificationCompat.CATEGORY_MESSAGE
            contentIntent = getPendingIntent(context, conversationId)
        }
    }

    private fun sendLiveUpdateNotification(
        conversationId: Uuid,
        lastMessage: UIMessage,
        senderName: String
    ) {
        // 确定当前状态
        val (chipText, statusText, contentText) = determineNotificationContent(lastMessage)

        context.sendNotification(
            channelId = CHAT_LIVE_UPDATE_NOTIFICATION_CHANNEL_ID,
            // 更新前台服务正在使用的同一条通知，避免重复显示生成进度。
            notificationId = ChatGenerationForegroundService.NOTIFICATION_ID
        ) {
            title = senderName
            content = contentText
            subText = statusText
            ongoing = true
            onlyAlertOnce = true
            category = NotificationCompat.CATEGORY_PROGRESS
            useBigTextStyle = true
            contentIntent = getPendingIntent(context, conversationId)
            requestPromotedOngoing = true
            shortCriticalText = chipText
        }
    }

    private fun determineNotificationContent(message: UIMessage): Triple<String, String, String> =
        when (val phase = message.generationPhase()) {
            is GenerationPhase.RunningTool -> Triple(
                context.getString(R.string.notification_live_update_chip_tool),
                context.getString(R.string.notification_live_update_tool, phase.toolName),
                phase.input.take(100)
            )

            is GenerationPhase.Thinking -> Triple(
                context.getString(R.string.notification_live_update_chip_thinking),
                context.getString(R.string.notification_live_update_thinking),
                phase.reasoning.takeLast(200)
            )

            is GenerationPhase.Writing -> Triple(
                context.getString(R.string.notification_live_update_chip_writing),
                context.getString(R.string.notification_live_update_writing),
                phase.text.takeLast(200)
            )

            GenerationPhase.Waiting -> Triple(
                context.getString(R.string.notification_live_update_chip_writing),
                context.getString(R.string.notification_live_update_title),
                ""
            )
        }

    private fun cancelLiveUpdateNotification(conversationId: Uuid) {
        liveUpdateLastSentAt.remove(conversationId)
        // 前台服务持有通知时系统会保留它；启动失败时则清理普通 ongoing 通知。
        context.cancelNotification(ChatGenerationForegroundService.NOTIFICATION_ID)
    }

    private fun getPendingIntent(context: Context, conversationId: Uuid): PendingIntent {
        return PendingIntent.getActivity(
            context,
            conversationId.hashCode(),
            conversationIntent(context, conversationId.toString()),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private companion object {
        const val GENERATION_FAILURE_NOTIFICATION_ID = 2
    }
}
