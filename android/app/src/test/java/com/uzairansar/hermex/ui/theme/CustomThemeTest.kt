package com.uzairansar.hermex.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.uzairansar.hermex.data.preferences.SquarePalette
import com.uzairansar.hermex.data.preferences.ThemeColors
import com.uzairansar.hermex.data.preferences.normalizeThemeHex
import org.junit.Assert.*
import org.junit.Test

class CustomThemeTest {
    @Test fun redOnCharcoalRemainsRedAndReadable() {
        val scheme = squareColorScheme(SquarePalette.TERMINAL_WHITE, true, ThemeColors("#FF0000", "#333333"))
        val fg = scheme.onBackground
        assertTrue(fg.red > fg.green && fg.red > fg.blue)
        assertTrue((fg.luminance() + .05f) / (scheme.background.luminance() + .05f) >= 4.5f)
    }
    @Test fun acceptsOnlyOpaqueRgbHex() {
        assertEquals("#00FF00", normalizeThemeHex(" 00ff00 "))
        assertNull(normalizeThemeHex("#8000ff00"))
        assertNull(normalizeThemeHex("invalid"))
    }

    @Test fun customColorsReachTranscriptAndControls() {
        val scheme = squareColorScheme(SquarePalette.AURORA, false, ThemeColors("#00FF00", "#101010", "#AA0000"))
        assertEquals(Color(0xFF101010), scheme.background)
        assertEquals(Color.Green, scheme.onSurface)
        assertEquals(Color.Green, scheme.primary)
        assertEquals(scheme.background, scheme.onPrimary)
    }
}
