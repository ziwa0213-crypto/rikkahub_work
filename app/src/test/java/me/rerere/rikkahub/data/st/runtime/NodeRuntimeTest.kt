package me.rerere.rikkahub.data.st.runtime

import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.UiMode
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.Group
import me.rerere.rikkahub.data.model.GROUP_CHAT_ASSISTANT_ID
import me.rerere.rikkahub.data.model.WorkspaceOwnerScope
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.net.ServerSocket
import kotlin.uuid.Uuid

class NodeRuntimeTest {
    @Test
    fun workspaceFollowsActorAndGroupConversation() {
        val a = Assistant(workspaceId = Uuid.random())
        val c = Character(workspaceId = Uuid.random())
        val g = Group(workspaceId = Uuid.random(), conversationIds = listOf(Uuid.random()))
        val s = Settings(assistants = listOf(a), assistantId = a.id, characters = listOf(c),
            characterId = c.id, groups = listOf(g, Group()))
        assertEquals(a.workspaceId.toString(), s.copy(uiMode = UiMode.CHAT).nodeBinding()?.id)
        assertEquals(c.workspaceId.toString(), s.copy(uiMode = UiMode.ROLE).nodeBinding()?.id)
        assertNull(s.copy(uiMode = UiMode.GROUP).nodeBinding())
        val bound = s.nodeBinding(GROUP_CHAT_ASSISTANT_ID.toString(), g.conversationIds.single().toString())
        assertEquals(WorkspaceOwnerScope.GROUP, bound?.scope)
        assertEquals(g.workspaceId.toString(), bound?.id)
        assertNull(s.nodeBinding(Uuid.random().toString()))
    }

    @Test
    fun companionIsAuthenticatedAndSessionsDoNotMix() {
        val port = ServerSocket(0).use { it.localPort }
        val service = BuiltinNodeCompanionServer(port, "test-token")
        service.start()
        try {
            fun call(method: String, path: String, token: String, body: String = "", id: String = "c") =
                JSONObject(TavernNodeServiceManager.executeLoopbackRequest(
                    port, method, path, """{"Authorization":"other","X-Rikka-Conversation-Id":"evil"}""",
                    body, "a", id, token, 3000))
            assertEquals(200, call("GET", "/health", "").getInt("status"))
            val path = "/api/host/context"
            assertEquals(401, call("GET", path, "bad").getInt("status"))
            assertEquals(403, call("POST", path, "test-token", """{"assistantId":"other"}""").getInt("status"))
            assertEquals(200, call("POST", path, "test-token", """{"variables":{"x":123}}""").getInt("status"))
            val current = JSONObject(call("GET", path, "test-token").getString("body"))
            assertEquals("c", current.getString("conversationId"))
            assertEquals(123, current.getJSONObject("variables").getInt("x"))
            val other = JSONObject(call("GET", path, "test-token", id = "b").getString("body"))
            assertFalse(other.getJSONObject("variables").has("x"))
            assertThrows(IllegalArgumentException::class.java) { call("GET", "/api/host/reload-plugins", "test-token") }
        } finally {
            service.stop()
        }
    }
}
