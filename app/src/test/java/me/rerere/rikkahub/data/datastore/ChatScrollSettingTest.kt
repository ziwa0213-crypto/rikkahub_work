package me.rerere.rikkahub.data.datastore

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.rikkahub.utils.JsonInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatScrollSettingTest {
    @Test
    fun `both legacy toggle values fall back to follow reply and preserve local display settings`() {
        val legacyKey = "enableAuto" + "Scroll"
        for (enabled in listOf(true, false)) {
            val legacyJson = buildJsonObject {
                put(legacyKey, enabled)
                put("enableBlurEffect", true)
                put("backgroundEffectType", "liquid")
                put("fontSizeRatio", 1.25f)
            }

            val restored = JsonInstant.decodeFromString<DisplaySetting>(legacyJson.toString())

            assertEquals(ChatScrollMode.FOLLOW_REPLY, restored.chatScrollMode)
            assertTrue(restored.enableBlurEffect)
            assertEquals(BackgroundEffectType.LIQUID, restored.backgroundEffectType)
            assertEquals(1.25f, restored.fontSizeRatio, 0f)
        }
    }

    @Test
    fun `selected scroll mode round trips with local glass display settings`() {
        for (mode in ChatScrollMode.entries) {
            val settings = DisplaySetting(
                chatScrollMode = mode,
                enableBlurEffect = true,
                backgroundEffectType = BackgroundEffectType.GLASS,
            )

            assertEquals(settings, JsonInstant.decodeFromString<DisplaySetting>(JsonInstant.encodeToString(settings)))
        }
    }
}
