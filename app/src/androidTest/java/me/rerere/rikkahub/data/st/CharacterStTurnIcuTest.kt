package me.rerere.rikkahub.data.st

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.data.ai.transformers.CharacterStTurn
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.st.macro.MacroStoreRegistry
import me.rerere.rikkahub.data.st.macro.ScopeVariableWriter
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.uuid.Uuid

/** JVM java.util.regex is not Android ICU. Run on a device/emulator to verify the real initializer. */
@RunWith(AndroidJUnit4::class)
class CharacterStTurnIcuTest {
    @Test
    fun characterTurnInitializesAndTransformsOnAndroidIcu() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val character = Character(name = "Alice")
            val settings = Settings(characters = listOf(character))
            val messages = listOf(UIMessage.system("You are {{char}}."), UIMessage.user("hello"))
            val registry = MacroStoreRegistry(ScopeVariableWriter(scope) { _, _ -> })
            val turn = CharacterStTurn(character, settings, Uuid.random(), registry, messages)
            val result = turn.transformMessages(messages)
            assertEquals("You are Alice.", result.first().toText())
            assertEquals("hello", result.last().toText())
        } finally {
            scope.cancel()
        }
    }
}
