package com.hermex.android.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

internal data class MarkdownCodePalette(val foreground: Color, val background: Color)

internal fun markdownCodePalette(scheme: ColorScheme) =
    MarkdownCodePalette(scheme.onSurface, scheme.surfaceContainerHighest)
