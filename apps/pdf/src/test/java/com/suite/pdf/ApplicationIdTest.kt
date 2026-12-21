package com.suite.pdf

import org.junit.Assert.assertEquals
import org.junit.Test

class ApplicationIdTest {
    @Test
    fun applicationIdIsPdf() {
        assertEquals("com.suite.pdf", BuildConfig.APPLICATION_ID)
    }
}
