package com.uzairansar.hermex.ui.chat

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Test

class ImageZoomTest {
    private val viewport = IntSize(300, 300)
    private val wide = IntSize(600, 300)

    @Test fun pinchAnchorsAtGestureAndPanStopsAtImageEdges() {
        val zoom = ImageZoom().transform(viewport, wide, Offset(200f, 150f), Offset.Zero, 2f)
        assertEquals(ImageZoom(2f, Offset(-50f, 0f)), zoom)
        assertEquals(ImageZoom(2f, Offset(150f, 0f)), zoom.transform(viewport, wide, Offset.Zero, Offset(500f, 500f), 1f))
    }

    @Test fun zoomIsBoundedAndReturningToFitRecentersImage() {
        val zoom = ImageZoom().transform(viewport, wide, Offset(150f, 150f), Offset.Zero, 20f)
        assertEquals(5f, zoom.scale, 0f)
        assertEquals(ImageZoom(), zoom.transform(viewport, wide, Offset.Zero, Offset(50f, 50f), .1f))
    }
}
