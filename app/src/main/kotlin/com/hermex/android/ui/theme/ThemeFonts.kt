package com.hermex.android.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import com.hermex.android.R
import com.hermex.android.core.storage.HermexFont

internal val LocalHermexFont = staticCompositionLocalOf { HermexFont.SYSTEM_SANS }

private val HermexFont.resources: Pair<Int, Int>?
    get() = when (this) {
        HermexFont.JETBRAINS_MONO -> R.font.jetbrains_mono_regular to R.font.jetbrains_mono_bold
        HermexFont.PLEX_MONO -> R.font.ibm_plex_mono_regular to R.font.ibm_plex_mono_bold
        HermexFont.PLEX_SERIF -> R.font.ibm_plex_serif_regular to R.font.ibm_plex_serif_bold
        else -> null
    }

internal fun HermexFont.composeFamily(): FontFamily = resources?.let { (regular, bold) ->
    FontFamily(Font(regular, FontWeight.Normal), Font(bold, FontWeight.Bold))
} ?: when (this) {
    HermexFont.SYSTEM_MONO -> FontFamily.Monospace
    HermexFont.SYSTEM_CONDENSED -> FontFamily(android.graphics.Typeface.create("sans-serif-condensed", Typeface.NORMAL))
    else -> FontFamily.SansSerif
}

internal fun HermexFont.androidTypeface(context: Context): Typeface = resources?.let { (regular, _) ->
    ResourcesCompat.getFont(context, regular)
} ?: when (this) {
    HermexFont.SYSTEM_MONO -> Typeface.MONOSPACE
    HermexFont.SYSTEM_CONDENSED -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
    else -> Typeface.SANS_SERIF
}
