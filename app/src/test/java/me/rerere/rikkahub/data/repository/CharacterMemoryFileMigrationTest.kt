package me.rerere.rikkahub.data.repository

import me.rerere.rikkahub.data.model.RowMemory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CharacterMemoryFileMigrationTest {
    @Test
    fun `creates markdown file from legacy rows without changing row text`() {
        val rows = listOf(RowMemory(1, "Likes tea"), RowMemory(2, "Lives in Kyoto"))

        assertEquals(
            "# 记忆\n\n- Likes tea\n- Lives in Kyoto\n",
            migratedRowMemoryFileContent(existing = null, rows = rows),
        )
    }

    @Test
    fun `appends legacy rows to existing memory instead of replacing it`() {
        val rows = listOf(RowMemory(4, "Prefers quiet places"))

        assertEquals(
            "# 记忆\n\nExisting note\n\n- Prefers quiet places\n",
            migratedRowMemoryFileContent("# 记忆\n\nExisting note\n", rows),
        )
    }

    @Test
    fun `a retry after file commit does not append the same batch twice`() {
        val rows = listOf(RowMemory(1, "Likes tea"), RowMemory(2, "Lives in Kyoto"))
        val committed = migratedRowMemoryFileContent(null, rows)!!

        assertNull(migratedRowMemoryFileContent(committed, rows))
    }

    @Test
    fun `multiline legacy rows remain a single markdown list item`() {
        assertEquals(
            "# 记忆\n\n- first line second line\n",
            migratedRowMemoryFileContent(null, listOf(RowMemory(1, "first line\nsecond line"))),
        )
    }
}
