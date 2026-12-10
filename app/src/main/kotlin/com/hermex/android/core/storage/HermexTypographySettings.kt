package com.hermex.android.core.storage

enum class HermexFont(val displayName: String, val monospace: Boolean = false) {
    THEME("Theme default"),
    JETBRAINS_MONO("JetBrains Mono", true),
    PLEX_MONO("IBM Plex Mono", true),
    SYSTEM_MONO("System monospace", true),
    PLEX_SERIF("IBM Plex Serif"),
    SYSTEM_SANS("System sans"),
    SYSTEM_CONDENSED("System sans condensed");

    fun resolve(style: HermexThemeStyle): HermexFont = when {
        this != THEME -> this
        style.isTerminal -> JETBRAINS_MONO
        else -> SYSTEM_SANS
    }
}

enum class HermexFontSize(val percent: Int) {
    COMPACT(85), SMALL(92), STANDARD(100), LARGE(112), EXTRA_LARGE(125);

    val displayName: String get() = "$percent%"
    val factor: Float get() = percent / 100f
}

data class HermexTypographySettings(
    val font: HermexFont = HermexFont.THEME,
    val size: HermexFontSize = HermexFontSize.STANDARD,
)
