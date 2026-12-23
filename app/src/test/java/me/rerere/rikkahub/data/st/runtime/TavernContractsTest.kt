package me.rerere.rikkahub.data.st.runtime

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.serialization.json.*
import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.*
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.tavernActive
import me.rerere.rikkahub.data.st.preset.*
import me.rerere.rikkahub.data.model.*
import me.rerere.rikkahub.ui.components.richtext.MvuStore
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import kotlin.uuid.Uuid

class TavernContractsTest {
    @Before fun reset() { TavernVariableStore.clearForTest(); InjectedPromptStore.clearAll() }

    @Test fun importsStayDisabledAndOffIsLossless() {
        val source = Json.parseToJsonElement("""{"id":"x","type":"script","content":"throw Error('must not run')","enabled":true}""")
        val imported = Settings().importTavernScripts(source)
        assertFalse(imported.tavernActive)
        assertFalse(listGlobalScripts(imported.tavernGlobalScripts).single().enabled)
        val root = Json.parseToJsonElement("""{"name":"P","prompts":[{"identifier":"main","content":"Hello","role":"system"}]}""") as JsonObject
        val preset = imported.importTavernPreset(root, "preset.json")
        assertEquals("", preset.tavernSelectedPreset)
        assertEquals(root, preset.tavernPresets["P"])
        val disabled = preset.copy(experimentalTavernRuntime = true, enableTavernMode = true).copy(experimentalTavernRuntime = false)
        assertEquals(preset.tavernPresets, disabled.tavernPresets)
    }

    @Test fun importRejectsDepthAndSize() {
        assertThrows(IllegalArgumentException::class.java) {
            readTavernJson(("[".repeat(60) + "0" + "]".repeat(60)).byteInputStream())
        }
        assertThrows(IllegalArgumentException::class.java) { readTavernJson(ByteArray(4 * 1024 * 1024 + 1).inputStream()) }
    }

    @Test fun promptOrderRespectsDisabledRowsAndDepth() {
        val parsed = parseStPresetBundleCompat("""{"prompts":[
            {"identifier":"a","content":"A","role":"system"},{"identifier":"b","content":"B","role":"user","injection_position":1}],
            "prompt_order":[{"order":[{"identifier":"b","enabled":true},{"identifier":"a","enabled":false}]}]}""", "P")!!
        assertEquals(listOf("B"), parsed.injections.map { it.content })
        assertEquals(InjectionPosition.AT_DEPTH, parsed.injections.single().position)
    }

    @Test fun sharedVariablesCannotResurrectDeletedKeysOrCrossChats() {
        TavernVariableStore.importLegacy(mapOf("global" to "1"), mapOf("a" to mapOf("x" to "old")))
        val local = TavernMacroStore("a")
        local.del("x")
        TavernVariableStore.importLegacy(mapOf("global" to "old"), mapOf("a" to mapOf("x" to "old")))
        assertNull(local.get("x"))
        local.inc("count"); local.inc("count")
        assertEquals("2", local.get("count"))
        assertNull(TavernMacroStore("b").get("count"))
        assertThrows(IllegalArgumentException::class.java) { local.set("oversize", "x".repeat(600 * 1024)) }
        assertNull(local.get("oversize"))
    }

    @Test fun pendingInjectionsAreBoundedAndOnceIsScoped() {
        fun prompt(id: String) = InjectedPromptStore.InjectedPrompt(id, "in_chat", 0, "system", "text", false, true)
        InjectedPromptStore.inject("a", listOf(prompt("x")))
        InjectedPromptStore.inject("b", listOf(prompt("x")))
        InjectedPromptStore.consumeOnce("a", listOf("x"))
        assertTrue(InjectedPromptStore.snapshot("a").isEmpty())
        assertEquals(1, InjectedPromptStore.snapshot("b").size)
        assertThrows(IllegalArgumentException::class.java) { InjectedPromptStore.inject("a", (0..256).map { prompt(it.toString()) }) }
    }

    @Test fun hooksOnlyReplaceTextAndPreserveMessageFacts() {
        val tool = UIMessagePart.Tool(toolCallId = "t", toolName = "ask_user", input = "{}")
        val source = UIMessage(role = MessageRole.ASSISTANT, parts = listOf(UIMessagePart.Text("old"), tool, UIMessagePart.Image("file://image")))
        val changed = mergeTavernTextChanges(listOf(source), listOf(UIMessage.assistant("new"))).single()
        assertEquals(source.id, changed.id)
        assertEquals("new", changed.parts.filterIsInstance<UIMessagePart.Text>().single().text)
        assertEquals(tool, changed.parts.filterIsInstance<UIMessagePart.Tool>().single())
        assertEquals(source.parts.last(), changed.parts.last())
        val interleaved = source.copy(parts = listOf(UIMessagePart.Text("before"), tool, UIMessagePart.Text("after")))
        assertEquals(interleaved, interleaved.withTavernText("flattened"))
        assertEquals(listOf(source), mergeTavernTextChanges(listOf(source), emptyList()))
        assertEquals(listOf(source), mergeTavernTextChanges(listOf(source), listOf(UIMessage.user("wrong role"))))
    }

    @Test fun yamlRejectsTagsAndExcessiveNesting() {
        assertNull(MvuStore.parseInitVar("!!java.net.URL ['https://example.invalid']"))
        assertNull(MvuStore.parseInitVar("x: " + "[".repeat(60) + "1" + "]".repeat(60)))
        assertEquals(JsonPrimitive(1), MvuStore.parseInitVar("hp: 1")!!["hp"])
    }

    @Test fun asyncPresetReturnsFulfilledValueAndDoesNotSwallowCancellation() = runBlocking {
        val result = withSpresetQuickJs {
            installSpresetFunction("f", "async ({x}) => ({n: x + 1})")
            callSpresetFunction("f", "{\"x\":2}")
        }
        assertEquals(JsonPrimitive(3), (Json.parseToJsonElement(result!!) as JsonObject)["n"])
        assertNull(presetRunCatching<String?>(null) { withSpresetQuickJs {
            installSpresetFunction("f", "async () => { throw Error('bad') }")
            callSpresetFunction("f", "{}")
        } })
        var canceled = false
        val job = launch { try { presetRunCatching("") { delay(10000); "" } } finally { canceled = true } }
        delay(20); job.cancelAndJoin()
        assertTrue(canceled)
    }

    @Test fun floorVariablesFollowNodeIdentityInsteadOfListPosition() {
        val initial = buildJsonObject { put("hp", 10) }
        TavernVariableStore.projectMessageVars("chat", listOf("old", "new"), initial)
        TavernVariableStore.updateProjectedMessageVars("chat", listOf("old", "new"), Json.parseToJsonElement(
            "[[{\"hp\":2}],[{\"hp\":8}]]"
        ) as JsonArray)
        val afterDelete = TavernVariableStore.projectMessageVars("chat", listOf("new"), initial)
        assertEquals(JsonPrimitive(8), (afterDelete[0] as JsonArray)[0].jsonObject["hp"])
    }

    @Test fun finishOnlyTransformsNewPartsAndNeverReplaysOldVariables() = runBlocking {
        val turn = TavernTurn(Settings(), Assistant(), "chat") { true }
        val historical = UIMessagePart.Text("<UpdateVariable>[{\"op\":\"add\",\"path\":\"/old\",\"value\":1}]</UpdateVariable>")
        val tool = UIMessagePart.Tool(toolCallId = "t", toolName = "ask_user", input = "{}")
        val fresh = UIMessagePart.Text("hello<UpdateVariable>[{\"op\":\"add\",\"path\":\"/fresh\",\"value\":2}]</UpdateVariable>")
        val message = UIMessage(role = MessageRole.ASSISTANT, parts = listOf(historical, tool, fresh))
        val result = turn.finish(message, 2)
        assertEquals(historical, result.parts[0])
        assertEquals(tool, result.parts[1])
        assertEquals(UIMessagePart.Text("hello"), result.parts[2])
        assertFalse(TavernVariableStore.getChat("chat").containsKey("old"))
        assertEquals(JsonPrimitive(2), TavernVariableStore.getChat("chat")["fresh"])
        TavernVariableStore.macroSet("chat", "fresh", "changed")
        assertEquals(result, turn.finish(message, 2))
        assertEquals("changed", TavernVariableStore.macroGet("chat", "fresh"))
    }
    @Test fun combinedInjectedPromptLimitCannotBeBypassedBySeparateBatches() {
        fun item(id: String) = InjectedPromptStore.InjectedPrompt(id, "in_chat", 0, "system", "x".repeat(160000), false, false)
        InjectedPromptStore.inject("a", listOf(item("one")))
        assertThrows(IllegalArgumentException::class.java) { InjectedPromptStore.inject("a", listOf(item("two"))) }
        assertEquals(listOf("one"), InjectedPromptStore.snapshot("a").map { it.id })
    }

    @Test fun extensionsDoNotEnterGroupPulseBackgroundOrVoiceRequests() {
        for (mode in AssistantMode.entries) {
            assertEquals(mode in setOf(AssistantMode.WORK, AssistantMode.ROLE),
                me.rerere.rikkahub.data.ai.tools.permitsRuntimeExtensions(mode, true, true))
            assertFalse(me.rerere.rikkahub.data.ai.tools.permitsRuntimeExtensions(mode, false, true))
            assertFalse(me.rerere.rikkahub.data.ai.tools.permitsRuntimeExtensions(mode, true, false))
        }
    }
}
