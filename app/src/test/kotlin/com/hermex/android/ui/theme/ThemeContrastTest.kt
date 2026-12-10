package com.hermex.android.ui.theme

import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.hermex.android.core.storage.HermexThemeStyle

class ThemeContrastTest {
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
