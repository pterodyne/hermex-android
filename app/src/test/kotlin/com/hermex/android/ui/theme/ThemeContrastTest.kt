package com.hermex.android.ui.theme

import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.hermex.android.core.storage.HermexThemeStyle

class ThemeContrastTest {
    @Test fun `green terminal uses one phosphor hue for controls and text`() {
        val green = HermexThemes.getValue(HermexThemeStyle.TERMINAL).dark
        assertEquals(green.onSurface, green.primary)
        assertEquals(green.onSurface, green.secondary)
        assertEquals(green.onSurface, green.tertiary)
        assertEquals(green.onSurface, green.onSecondaryContainer)
        assertEquals(green.onSurface, green.onTertiaryContainer)
    }

    @Test fun `terminal palettes keep their phosphor on black even under a light preference`() {
        for (style in HermexThemeStyle.entries.filter { it.isTerminal }) {
            val definition = HermexThemes.getValue(style)
            assertEquals(androidx.compose.ui.graphics.Color.Black, definition.light.background)
            assertEquals(definition.dark.onSurface, definition.light.onSurface)
        }
        val amber = HermexThemes.getValue(HermexThemeStyle.TERMINAL_AMBER).dark.onSurface
        assertTrue(amber.red > amber.green && amber.green > amber.blue)
    }

    @Test fun `each theme supports readable code in light and dark`() {
        assertEquals(HermexThemeStyle.entries.toSet(), HermexThemes.keys)
        for ((style, definition) in HermexThemes) {
            for (scheme in listOf(definition.light, definition.dark)) {
                val pair = markdownCodePalette(scheme)
                val levels = listOf(pair.foreground.luminance(), pair.background.luminance()).sorted()
                val contrast = (levels[1] + 0.05f) / (levels[0] + 0.05f)
                assertTrue("$style code contrast: $contrast", contrast >= 4.5f)
            }
        }
    }
}
