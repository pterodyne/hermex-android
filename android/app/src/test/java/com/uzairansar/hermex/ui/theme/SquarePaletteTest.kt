package com.uzairansar.hermex.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.uzairansar.hermex.data.preferences.SquarePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SquarePaletteTest {
    @Test fun savedPaletteNamesRoundTripAndUnknownNamesUseAurora() {
        SquarePalette.entries.forEach { assertEquals(it, SquarePalette.fromStorage(it.name)) }
        assertEquals(SquarePalette.AURORA, SquarePalette.fromStorage(null))
        assertEquals(SquarePalette.AURORA, SquarePalette.fromStorage("future"))
    }

    @Test fun terminalPalettesStayBlackAndLegibleInEitherMode() {
        SquarePalette.entries.filter { it.terminal }.forEach { palette ->
            for (dark in listOf(false, true)) {
                val scheme = squareColorScheme(palette, dark)
                assertEquals(Color.Black, scheme.background)
                assertTrue(contrast(scheme.onBackground, scheme.background) >= 4.5f)
                assertTrue(contrast(scheme.onPrimary, scheme.primary) >= 4.5f)
                assertTrue(contrast(scheme.onSurface, scheme.surfaceContainerHighest) >= 4.5f)
            }
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val l = a.luminance()
        val r = b.luminance()
        return (maxOf(l, r) + 0.05f) / (minOf(l, r) + 0.05f)
    }
}