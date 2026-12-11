package me.rerere.rikkahub.service.character

import android.content.Context
import me.rerere.rikkahub.data.model.PresenceConfig
import java.util.concurrent.ConcurrentHashMap

object SensitiveAppPolicy {
    suspend fun isSensitiveNow(context: Context, cfg: PresenceConfig): Boolean =
        isSensitive(context, cfg, PresenceForegroundProbe.currentWithFallback(context))
    val BUILT_IN = setOf("com.icbc", "com.chinamworld.main", "com.ccb.longjiLife", "com.bankcomm.Bankcomm",
        "com.cmbchina.ccd.pluto.cmbActivity", "com.android.bankabc", "com.eg.android.AlipayGphone",
        "com.unionpay", "com.cmbchina", "com.x8bit.bitwarden", "com.onepassword.android",
        "com.agilebits.onepassword", "keepass2android.keepass2android", "com.android.dazhihui")
    private val lastSensitiveAt = ConcurrentHashMap<PresenceConfig, Long>()
    internal fun matches(packageName: String, configured: Set<String>): Boolean = configured.any {
        packageName == it || packageName.startsWith("$it.")
    }
    fun isSensitive(
        context: Context,
        cfg: PresenceConfig,
        packageName: String? = PresenceForegroundProbe.current(context)
    ): Boolean {
        val now = System.currentTimeMillis()
        val blocked = (BUILT_IN - cfg.disabledSensitivePackages) + cfg.sensitivePackages
        if (packageName != null && matches(packageName, blocked)) {
            lastSensitiveAt[cfg] = now
            return true
        }
        val last = lastSensitiveAt[cfg] ?: return false
        return now - last < cfg.sensitiveCooldownSeconds.coerceIn(0, 3600) * 1000L
    }
}
