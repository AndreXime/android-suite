package com.suite.calendar

import org.junit.Assert.assertEquals
import org.junit.Test

class EventFormatTest {
    @Test
    fun formatsMorningAndAfternoon() {
        assertEquals("09:05", formatEventClock(9 * 60 + 5))
        assertEquals("00:00", formatEventClock(0))
        assertEquals("23:59", formatEventClock(23 * 60 + 59))
    }
}
