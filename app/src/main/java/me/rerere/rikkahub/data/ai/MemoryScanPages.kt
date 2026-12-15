package me.rerere.rikkahub.data.ai

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Per-owner, process-local cursor. A changing sort order may defer an item, never mark it done. */
internal class MemoryScanPages {
    private val mutex = Mutex()
    private val offsets = mutableMapOf<String, Int>()

    suspend fun <T> next(key: String, size: Int, load: suspend (Int) -> List<T>): List<T> = mutex.withLock {
        val offset = offsets[key] ?: 0
        val page = load(offset)
        offsets[key] = if (page.size < size || offset > Int.MAX_VALUE - size) 0 else offset + size
        page
    }
}
