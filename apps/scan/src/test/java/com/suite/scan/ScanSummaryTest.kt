package com.suite.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanSummaryTest {
    @Test
    fun labelsKnownFormats() {
        assertEquals("QR Code", formatLabel(256))
        assertEquals("EAN-13", formatLabel(32))
        assertEquals("Data Matrix", formatLabel(16))
        assertEquals("PDF417", formatLabel(2048))
        assertEquals("Aztec", formatLabel(4096))
    }

    @Test
    fun detectsBrazilianPixPayload() {
        assertTrue(looksLikePix("00020126580014br.gov.bcb.pix0136abc"))
        assertFalse(looksLikePix("https://example.com"))
    }

    @Test
    fun addsHttpsWhenSchemeIsMissing() {
        assertEquals("https://suite.local", openableUrl("suite.local"))
        assertEquals("https://suite.local", openableUrl("https://suite.local"))
    }
}
