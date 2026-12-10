package com.hermex.android.core.storage

/** Everything the app shell needs to render the current theme, as a single unit so the
 * [AppearancePreferencesStore.observeThemeSettings] flow emits one coherent value per change.
 * [scanlines] only has a visible effect for terminal themes (the CRT interlacing
 * overlay); it is stored unconditionally so the Settings toggle keeps a stable position. */
data class HermexThemeSettings(
    val style: HermexThemeStyle = HermexThemeStyle.AURORA,
    val mode: HermexThemeMode = HermexThemeMode.SYSTEM,
    val scanlines: Boolean = false,
    val phosphorGlow: Boolean = false,
    val hideStatusBar: Boolean = false,
    val typography: HermexTypographySettings = HermexTypographySettings(),
)
