package com.suite.files

import org.junit.Assert.assertEquals
import org.junit.Test

class ApplicationIdTest {
    @Test
    fun applicationIdIsFiles() {
        assertEquals("com.suite.files", BuildConfig.APPLICATION_ID)
    }
}
