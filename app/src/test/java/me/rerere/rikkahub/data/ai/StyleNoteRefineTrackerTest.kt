package me.rerere.rikkahub.data.ai

import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ProviderSetting
import me.rerere.rikkahub.data.datastore.Settings
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class StyleNoteRefineTrackerTest {
    @Test fun intervalsArePerConversationAndRetryOrCompressionIsNotANewTurn() {
        val tracker = StyleNoteRefineTracker()
        val first = Uuid.random(); val second = Uuid.random(); val user = Uuid.random()
        assertFalse(tracker.onCompleted(first, user, 2))
        assertFalse(tracker.onCompleted(first, user, 2))
        assertFalse(tracker.onCompleted(second, user, 2))
        assertTrue(tracker.onCompleted(first, Uuid.random(), 2))
        tracker.finished(first)
        assertFalse(tracker.onCompleted(first, user, 2))
        assertTrue(tracker.onCompleted(second, Uuid.random(), 2))
    }
    @Test fun disabledResetsAndFailureDoesNotSelfRetryOrBlockLaterTurns() {
        val tracker = StyleNoteRefineTracker(); val conversation = Uuid.random(); val user = Uuid.random()
        assertTrue(tracker.onCompleted(conversation, user, 1))
        tracker.finished(conversation)
        assertFalse(tracker.onCompleted(conversation, user, 1))
        assertTrue(tracker.onCompleted(conversation, Uuid.random(), 1))
        assertFalse(tracker.onCompleted(conversation, Uuid.random(), 0))
        assertFalse(tracker.onCompleted(conversation, Uuid.random(), 2))
    }
    @Test fun inFlightRequestsNeverOverlap() {
        val tracker = StyleNoteRefineTracker(); val conversation = Uuid.random()
        assertTrue(tracker.onCompleted(conversation, Uuid.random(), 1))
        assertFalse(tracker.onCompleted(conversation, Uuid.random(), 1))
        tracker.finished(conversation)
        assertTrue(tracker.onCompleted(conversation, Uuid.random(), 1))
    }
    @Test fun fastModelIsPreferredAndMissingFastModelFallsBackToChatModel() {
        val fast = Model(modelId = "fast"); val chat = Model(modelId = "chat")
        val settings = Settings(providers = listOf(ProviderSetting.OpenAI(models = listOf(fast, chat))), fastModelId = fast.id, chatModelId = chat.id)
        assertEquals(fast, settings.styleNoteRefineModel())
        assertEquals(chat, settings.copy(fastModelId = Uuid.random()).styleNoteRefineModel())
        assertNull(settings.copy(fastModelId = Uuid.random(), chatModelId = Uuid.random()).styleNoteRefineModel())
    }
    @Test fun strictJsonParsingLimitsAndCleansRules() {
        assertEquals(listOf("Natural", "concise", "third"), parseStyleNoteCandidates("[\" Natural \",\"natural!\",\"concise\",\"third\",\"fourth\"]"))
        listOf("not json", "{}", "[42]", "[\"ok\",null]", "```json\n[]\n```").forEach { assertTrue(it, parseStyleNoteCandidates(it).isEmpty()) }
        assertTrue(parseStyleNoteCandidates("[]").isEmpty())
    }
}
