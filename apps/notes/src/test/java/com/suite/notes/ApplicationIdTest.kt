package com.suite.notes

import org.junit.Assert.assertEquals
import org.junit.Test

class ApplicationIdTest {
    @Test
    fun applicationIdIsNotes() {
        assertEquals("com.suite.notes", BuildConfig.APPLICATION_ID)
    }
}
