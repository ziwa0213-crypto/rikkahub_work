package me.rerere.rikkahub.ui.context

import androidx.navigation3.runtime.NavKey
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.UiMode
import me.rerere.rikkahub.ui.components.group.shouldEnterImHome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigatorImTest {
    @Test
    fun workReturnsToImWhenPreferenceRemainsEnabled() {
        assertTrue(shouldEnterImHome(UiMode.CHAT, true))
        assertFalse(shouldEnterImHome(UiMode.CHAT, false))
    }

    @Test
    fun nonWorkModesNeverEnterImEvenWhenPreferenceIsRetained() {
        for (mode in listOf(UiMode.ROLE, UiMode.GROUP, UiMode.PULSE)) {
            assertFalse(shouldEnterImHome(mode, true))
            assertFalse(shouldEnterImHome(mode, false))
        }
    }

    @Test
    fun changingConversationKeepsHomeAndDropsIntermediatePages() {
        val stack = mutableListOf<NavKey>(Screen.Home, Screen.Profile, Screen.Setting)
        val nav = Navigator(stack)
        val chat = Screen.Chat("chat", assistantId = "assistant")
        nav.navigateToChat(chat)
        assertTrue(nav.isImMode)
        assertEquals(listOf(Screen.Home, chat), stack)
        nav.popBackStack()
        assertEquals(listOf(Screen.Home), stack)
        nav.popBackStack()
        assertEquals(listOf(Screen.Home), stack)
    }

    @Test
    fun leavingImAndSwitchingModeDoesNotRetainTheHomeRoot() {
        val stack = mutableListOf<NavKey>(Screen.Home, Screen.Profile)
        val nav = Navigator(stack)
        nav.applyImMode(false)
        nav.clearAndNavigate(Screen.CharacterList)
        assertFalse(nav.isImMode)
        assertEquals(listOf(Screen.CharacterList), stack)
    }

    @Test
    fun classicNavigationStillReplacesTheRoot() {
        val stack = mutableListOf<NavKey>(Screen.Chat("old"), Screen.Setting)
        val chat = Screen.Chat("new")
        Navigator(stack).navigateToChat(chat)
        assertEquals(listOf(chat), stack)
    }
}
