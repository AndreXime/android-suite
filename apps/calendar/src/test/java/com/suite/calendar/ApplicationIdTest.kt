package com.suite.calendar

import org.junit.Assert.assertEquals
import org.junit.Test

class ApplicationIdTest {
    @Test
    fun applicationIdIsCalendar() {
        assertEquals("com.suite.calendar", BuildConfig.APPLICATION_ID)
    }
}
