package com.uzairansar.hermex.ui.theme

import androidx.compose.ui.graphics.Color
import com.uzairansar.hermex.data.preferences.SquarePalette
import org.junit.Assert.assertEquals
import org.junit.Test

class GreenPhosphorTest {
    @Test fun terminalGreenUsesFullGreenForeground() {
        for (dark in listOf(false, true)) {
            val scheme = squareColorScheme(SquarePalette.TERMINAL, dark)
            val green = Color(0xFF00FF00)
            assertEquals(green, scheme.onBackground)
            assertEquals(green, scheme.onSurface)
            assertEquals(green, scheme.primary)
        }
    }
}
