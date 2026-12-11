package me.rerere.rikkahub.data.model

import kotlinx.serialization.Serializable

@Serializable
data class PresenceConfig(
    val enabled: Boolean = false,
    val dailyMin: Int = 2,
    val dailyMax: Int = 5,
    val hitProbability: Int = 100,
    val minGapMinutes: Int = 90,
    val maxGapMinutes: Int = 1440,
    val autoMaxGap: Boolean = false,
    val activeStartMinutes: Int = 480,
    val activeEndMinutes: Int = 1380,
    val quietStartMinutes: Int = 1380,
    val quietEndMinutes: Int = 480,
    val nightIdleAfter22Minutes: Int = 10,
    val morningAwakeMinutes: Int = 5,
    val notificationEnabled: Boolean = true,
    val notificationWhitelist: Set<String> = emptySet(),
    val notificationRetentionHours: Int = 6,
    val notificationBufferLimit: Int = 50,
    val mediaEnabled: Boolean = false,
    val idleHours: Int = 6,
    val foregroundDetect: Boolean = true,
    val sensitivePackages: Set<String> = emptySet(),
    val disabledSensitivePackages: Set<String> = emptySet(),
    val sensitiveCooldownSeconds: Int = 30,
    val screenshotEnabled: Boolean = false,
    val screenshotWhitelist: Set<String> = emptySet(),
    val screenshotDailyMax: Int = 2,
    val screenshotProbability: Int = 50,
    val moodEnabled: Boolean = false,
)
