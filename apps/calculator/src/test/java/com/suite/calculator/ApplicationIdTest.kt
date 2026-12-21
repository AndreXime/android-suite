package com.suite.calculator

import org.junit.Assert.assertEquals
import org.junit.Test

class ApplicationIdTest {
    @Test
    fun applicationIdIsCalculator() {
        assertEquals("com.suite.calculator", BuildConfig.APPLICATION_ID)
    }
}
