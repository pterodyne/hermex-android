package com.hermex.android.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.hermex.android.R
import com.hermex.android.core.storage.HeaderLogoColor

@Composable
internal fun HermesPortrait(color: HeaderLogoColor, modifier: Modifier = Modifier) {
    val accent = if (color == HeaderLogoColor.DEFAULT) Modifier else {
        Modifier.border(1.dp, color.toComposeColor(), RoundedCornerShape(7.dp)).padding(2.dp)
    }
    Image(painterResource(R.drawable.hermes_lady), contentDescription = "Hermes", modifier = modifier.then(accent))
}
