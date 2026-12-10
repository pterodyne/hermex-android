package com.hermex.android.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp

@Composable
internal fun CompactDrawerButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val opacity by animateFloatAsState(if (pressed) 1f else 0.62f, label = "menu opacity")
    val scale by animateFloatAsState(if (pressed) 0.86f else 1f, label = "menu scale")
    IconButton(onClick = onClick, interactionSource = interaction) {
        Icon(
            Icons.Filled.Menu,
            contentDescription = "Open menu",
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = opacity),
            modifier = Modifier.size(18.dp).scale(scale),
        )
    }
}
