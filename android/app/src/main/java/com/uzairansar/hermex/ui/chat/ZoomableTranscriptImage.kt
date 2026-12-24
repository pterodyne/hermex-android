package com.uzairansar.hermex.ui.chat

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

internal data class ImageZoom(val scale: Float = 1f, val offset: Offset = Offset.Zero) {
    fun transform(viewport: IntSize, image: IntSize, anchor: Offset, pan: Offset, zoom: Float): ImageZoom {
        if (viewport.width <= 0 || viewport.height <= 0) return ImageZoom()
        val next = (scale * zoom).coerceIn(1f, 5f)
        if (next == 1f) return ImageZoom()
        val fit = minOf(viewport.width.toFloat() / image.width, viewport.height.toFloat() / image.height)
        val x = ((image.width * fit * next - viewport.width) / 2).coerceAtLeast(0f)
        val y = ((image.height * fit * next - viewport.height) / 2).coerceAtLeast(0f)
        val relative = anchor - Offset(viewport.width / 2f, viewport.height / 2f)
        val moved = relative + (offset - relative) * (next / scale) + pan
        return ImageZoom(next, Offset(moved.x.coerceIn(-x, x), moved.y.coerceIn(-y, y)))
    }
}

@Composable
internal fun ZoomableTranscriptImage(bitmap: ImageBitmap, description: String, modifier: Modifier = Modifier) {
    var zoom by remember(bitmap) { mutableStateOf(ImageZoom()) }
    val image = IntSize(bitmap.width, bitmap.height)
    Box(
        modifier.clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .pointerInput(bitmap) {
                detectTapGestures(onDoubleTap = { point ->
                    zoom = if (zoom.scale > 1f) ImageZoom() else zoom.transform(size, image, point, Offset.Zero, 2f)
                })
            }
            .pointerInput(bitmap) {
                detectTransformGestures { centroid, pan, scale, _ ->
                    zoom = zoom.transform(size, image, centroid, pan, scale)
                }
            },
    ) {
        Image(bitmap, description, Modifier.fillMaxSize().graphicsLayer {
            scaleX = zoom.scale
            scaleY = zoom.scale
            translationX = zoom.offset.x
            translationY = zoom.offset.y
        }, contentScale = ContentScale.Fit)
    }
}
