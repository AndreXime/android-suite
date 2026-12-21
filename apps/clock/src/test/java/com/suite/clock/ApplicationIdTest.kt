package com.suite.clock

import org.junit.Assert.assertEquals
import org.junit.Test

class ApplicationIdTest {
    @Test
    fun applicationIdIsClock() {
        assertEquals("com.suite.clock", BuildConfig.APPLICATION_ID)
    }
}
