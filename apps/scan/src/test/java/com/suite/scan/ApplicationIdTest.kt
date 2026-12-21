package com.suite.scan

import org.junit.Assert.assertEquals
import org.junit.Test

class ApplicationIdTest {
    @Test
    fun applicationIdIsScan() {
        assertEquals("com.suite.scan", BuildConfig.APPLICATION_ID)
    }
}
