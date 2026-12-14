package com.uzairansar.hermex.data.preferences

data class ThemeColors(val foreground: String? = null, val background: String? = null, val interlace: String? = null)

private val rgbHex = Regex("[0-9a-fA-F]{6}")
internal fun normalizeThemeHex(value: String?): String? = value?.trim()?.removePrefix("#")
    ?.takeIf(rgbHex::matches)?.let { "#${it.uppercase()}" }

data class CrtEffects(val scanlineScale: Int = 0, val glowStrength: Int = 0) {
    val scanlinePitchDp: Float get() = if (scanlineScale == 0) 0f else 2f + scanlineScale * 0.08f
    val glowRadiusDp: Float get() = glowStrength * 0.06f
    val glowOpacity: Float get() = (glowStrength / 50f).coerceIn(0f, 1f)

    companion object {
        fun fromStorage(scanlineScale: Int?, glowStrength: Int?, legacyScanlines: Boolean, legacyGlow: Boolean) =
            CrtEffects(
                (scanlineScale ?: if (legacyScanlines) 50 else 0).coerceIn(0, 100),
                (glowStrength ?: if (legacyGlow) 50 else 0).coerceIn(0, 100),
            )
    }
}

enum class SquarePalette(val label: String, val terminal: Boolean = false) {
    AURORA("Aurora"), EMBER("Ember"), GLACIER("Glacier"), CLASSIC("Classic"),
    TERMINAL("Terminal Green", true), TERMINAL_AMBER("Terminal Amber", true),
    TERMINAL_WHITE("Terminal White", true);

    companion object {
        fun fromStorage(value: String?): SquarePalette = entries.firstOrNull { it.name == value } ?: AURORA
    }
}