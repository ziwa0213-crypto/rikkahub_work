package me.rerere.rikkahub.service.character

import me.rerere.rikkahub.data.model.PresenceConfig

internal fun updatePresenceAppSelection(
    config: PresenceConfig,
    mode: String,
    packageNames: Set<String>,
    selected: Boolean,
): PresenceConfig = when (mode) {
    "notifications" -> config.copy(
        notificationWhitelist = if (selected) config.notificationWhitelist + packageNames else emptySet(),
    )
    "screenshots" -> config.copy(
        screenshotWhitelist = if (selected) config.screenshotWhitelist + packageNames else emptySet(),
    )
    else -> config.copy(
        sensitivePackages = if (selected) config.sensitivePackages + (packageNames - SensitiveAppPolicy.BUILT_IN) else emptySet(),
        disabledSensitivePackages = if (selected) {
            config.disabledSensitivePackages - packageNames.intersect(SensitiveAppPolicy.BUILT_IN)
        } else {
            config.disabledSensitivePackages + SensitiveAppPolicy.BUILT_IN
        },
    )
}
