package com.suite.pdf

import org.junit.Assert.assertEquals
import org.junit.Test

class PageFitTest {
    @Test
    fun scalesPageToScreenWidth() {
        assertEquals(1528, fittedPageHeight(595, 842, 1080))
    }
}
