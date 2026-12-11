package me.rerere.rikkahub.data.ai

import me.rerere.rikkahub.data.ai.prompts.buildCompressPrompt
import org.junit.Assert.*
import org.junit.Test

class CompressionPromptTest {
    @Test fun `work summary preserves concrete work and continuation details`() {
        val prompt = buildCompressPrompt("Keep the deployment path", "zh-CN")
        assertTrue(prompt.contains("file paths, commands, code"))
        assertTrue(prompt.contains("What is still unfinished"))
        assertTrue(prompt.contains("Additional instructions from user: Keep the deployment path"))
        assertTrue(prompt.contains("zh-CN"))
        assertFalse(prompt.contains("no engineering report"))
    }

    @Test fun `role summary preserves relationship and voice without a report template`() {
        val prompt = buildCompressPrompt("Keep our nickname", "zh-TW", roleMode = true)
        assertTrue(prompt.contains("how you address each other"))
        assertTrue(prompt.contains("Your own way of speaking"))
        assertTrue(prompt.contains("no headings, no engineering report"))
        assertTrue(prompt.contains("Additional instructions from user: Keep our nickname"))
        assertTrue(prompt.contains("zh-TW"))
    }

    @Test fun `mid turn in either mode carries done remaining and next step`() {
        for (roleMode in listOf(false, true)) {
            val prompt = buildCompressPrompt("", "en", midTurn = true, roleMode = roleMode)
            assertTrue(prompt.contains("which steps are already done"))
            assertTrue(prompt.contains("which remain"))
            assertTrue(prompt.contains("the very next action to take"))
        }
    }

    @Test fun `manual summary does not claim an interrupted generation`() {
        for (roleMode in listOf(false, true)) {
            val prompt = buildCompressPrompt("", "en", roleMode = roleMode)
            assertFalse(prompt.contains("in the middle of your work"))
            assertFalse(prompt.contains("Additional instructions from user:"))
        }
    }
}
