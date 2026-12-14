package me.rerere.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class SearchOptionFactoriesTest {
    @Test
    fun everySelectableSearchTypeHasAMatchingDefaultFactory() {
        SearchServiceOptions.TYPES.keys.forEach { type ->
            val factory = SearchServiceOptions.FACTORIES[type]
            assertNotNull("No factory for $type", factory)
            assertEquals(type, factory!!()::class)
        }
    }
}
