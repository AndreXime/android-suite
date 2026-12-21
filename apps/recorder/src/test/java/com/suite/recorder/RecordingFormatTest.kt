package com.suite.recorder

import org.junit.Assert.assertEquals
import org.junit.Test

class RecordingFormatTest {
    @Test
    fun formatsMinutesAndSeconds() {
        assertEquals("00:05", formatElapsed(5_000))
        assertEquals("01:01", formatElapsed(61_000))
        assertEquals("1:00:00", formatElapsed(3_600_000))
    }

    @Test
    fun sanitizesFileName() {
        assertEquals("reuniao.m4a", recordingFileName("reuniao"))
        assertEquals("reuniao_casa.m4a", recordingFileName("reuniao/casa"))
        assertEquals("Gravação.m4a", recordingFileName("   "))
    }
}

class ApplicationIdTest {
    @Test
    fun applicationIdIsRecorder() {
        assertEquals("com.suite.recorder", BuildConfig.APPLICATION_ID)
    }
}
