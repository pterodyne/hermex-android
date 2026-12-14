package com.uzairansar.hermex.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import com.uzairansar.hermex.R
import com.uzairansar.hermex.data.preferences.SquareFont

internal val LocalSquareFont = staticCompositionLocalOf { SquareFont.SYSTEM_SANS }
internal val LocalSquareFontScale = staticCompositionLocalOf { 1f }

private val SquareFont.resources: Pair<Int, Int>?
    get() = when (this) {
        SquareFont.JETBRAINS_MONO -> R.font.jetbrains_mono_regular to R.font.jetbrains_mono_bold
        SquareFont.PLEX_MONO -> R.font.ibm_plex_mono_regular to R.font.ibm_plex_mono_bold
        SquareFont.PLEX_SERIF -> R.font.ibm_plex_serif_regular to R.font.ibm_plex_serif_bold
        else -> null
    }

internal fun SquareFont.composeFamily(): FontFamily = resources?.let { (regular, bold) ->
    FontFamily(Font(regular, FontWeight.Normal), Font(bold, FontWeight.Bold))
} ?: when (this) {
    SquareFont.SYSTEM_MONO -> FontFamily.Monospace
    SquareFont.SYSTEM_CONDENSED -> FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL))
    else -> FontFamily.SansSerif
}

internal fun SquareFont.androidTypeface(context: Context): Typeface = resources?.let { (regular, _) ->
    ResourcesCompat.getFont(context, regular)
} ?: when (this) {
    SquareFont.SYSTEM_MONO -> Typeface.MONOSPACE
    SquareFont.SYSTEM_CONDENSED -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
    else -> Typeface.SANS_SERIF
}