package com.suite.design

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class SuiteColorSourceTest {
    @Test
    fun lightThemeUsesSuiteLight() {
        assertEquals(SuiteColorSource.Light, selectSuiteColorSource(darkTheme = false))
    }

    @Test
    fun darkThemeUsesSuiteDark() {
        assertEquals(SuiteColorSource.Dark, selectSuiteColorSource(darkTheme = true))
    }

    @Test
    fun suitePaletteUsesApprovedPrimaryAndSurfaces() {
        assertEquals(Color(0xFF1B4D3E), suiteLightColorScheme().primary)
        assertEquals(Color(0xFFF6F3EE), suiteLightColorScheme().surface)
        assertEquals(Color(0xFF9DCFBE), suiteDarkColorScheme().primary)
        assertEquals(Color(0xFF121614), suiteDarkColorScheme().surface)
    }
}
