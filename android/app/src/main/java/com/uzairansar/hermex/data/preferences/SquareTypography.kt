package com.uzairansar.hermex.data.preferences

enum class SquareFont(val label: String) {
    THEME("Theme default"), JETBRAINS_MONO("JetBrains Mono"), PLEX_MONO("IBM Plex Mono"),
    SYSTEM_MONO("System monospace"), PLEX_SERIF("IBM Plex Serif"), SYSTEM_SANS("System sans"),
    SYSTEM_CONDENSED("System sans condensed");

    fun resolve(terminal: Boolean) = if (this != THEME) this else if (terminal) JETBRAINS_MONO else SYSTEM_SANS
}

enum class SquareFontSize(val percent: Int) {
    COMPACT(85), SMALL(92), STANDARD(100), LARGE(112), EXTRA_LARGE(125);

    val factor: Float get() = percent / 100f
}

data class SquareTypography(val font: SquareFont = SquareFont.THEME, val size: SquareFontSize = SquareFontSize.STANDARD)