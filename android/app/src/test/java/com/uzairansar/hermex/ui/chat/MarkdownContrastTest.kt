package com.uzairansar.hermex.ui.chat

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownContrastTest {
    @Test fun tableStripesStayReadableWithLightDarkAndColoredText() {
        for ((background, foreground) in listOf(Color.White to Color.Black, Color.Black to Color.White, Color.Black to Color.Green)) {
            val rows = markdownTableRows(background, foreground)
            assertEquals(background, rows.base)
            assertTrue(rows.alternate != rows.base && rows.header != rows.alternate)
            for (row in listOf(rows.base, rows.alternate, rows.header)) {
                assertEquals(1f, row.alpha, 0f)
                assertEquals(foreground, readableMarkdownForeground(foreground, row))
            }
        }
    }
    @Test fun mismatchedForegroundIsReplacedForEitherBackgroundPolarity() {
        for (background in listOf(Color.Black, Color.White)) {
            val foreground = readableMarkdownForeground(background, background)
            val a = foreground.luminance()
            val b = background.luminance()
            assertTrue((maxOf(a, b) + .05f) / (minOf(a, b) + .05f) >= 4.5f)
        }
    }

    @Test fun readableTerminalTextRetainsItsTint() {
        assertEquals(Color.Green, readableMarkdownForeground(Color.Green, Color.Black))
    }
}
