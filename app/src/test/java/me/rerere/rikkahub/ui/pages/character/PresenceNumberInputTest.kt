package me.rerere.rikkahub.ui.pages.character

import org.junit.Assert.assertEquals
import org.junit.Test

class PresenceNumberInputTest {
    @Test fun `numeric input accepts zero expanded limits and clamps pasted overflow`() {
        assertEquals(0, parsePresenceNumber("0", 1000))
        assertEquals(1000, parsePresenceNumber("1000", 1000))
        assertEquals(1440, parsePresenceNumber("1440", 10080))
        assertEquals(10080, parsePresenceNumber("10080", 10080))
        assertEquals(1000, parsePresenceNumber("12345", 1000))
        assertEquals(100, parsePresenceNumber("9999999999999999999999999", 100))
        assertEquals(0, parsePresenceNumber("-9999999999999999999999999", 1000))
        assertEquals(0, parsePresenceNumber("invalid", 1000))
        assertEquals(0, parsePresenceNumber("", 1000))
    }
}
