package me.rerere.rikkahub.service.character

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PresenceForegroundProbeTest {
    @Test
    fun `parses the user package from the resumed activity record`() {
        assertEquals(
            "com.android.settings",
            parseResumedPackage(
                "topResumedActivity=ActivityRecord{6a2b u0 com.android.settings/.Settings t42}"
            ),
        )
        assertEquals(
            "org.example.reader",
            parseResumedPackage(
                "mResumedActivity: ActivityRecord{61d3 u10 org.example.reader/org.example.reader.ReaderActivity t9}"
            ),
        )
    }

    @Test
    fun `does not infer a foreground package from unrelated or malformed output`() {
        assertNull(parseResumedPackage("Task{42 com.example.reader/.MainActivity}"))
        assertNull(parseResumedPackage("topResumedActivity=none"))
        assertNull(parseResumedPackage("topResumedActivity=ActivityRecord{com.example.reader/.MainActivity}"))
        assertNull(
            parseResumedPackage(
                "topResumedActivity=ActivityRecord{untrusted com.sensitive.app/.FakeActivity}"
            ),
        )
    }
}
