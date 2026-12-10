package com.hermex.android.core.storage

/** Shared in-memory [AppearancePreferencesStore] test double -- avoids needing a real Android
 * Context/DataStore. */
internal class FakeAppearancePreferencesStore(
    initialHeaderLogoColor: HeaderLogoColor = HeaderLogoColor.DEFAULT,
    initialAppIconVariant: AppIconVariant = AppIconVariant.SYSTEM,
    initialUserInitials: String = "BD",
    initialThemeStyle: HermexThemeStyle = HermexThemeStyle.AURORA,
    initialThemeMode: HermexThemeMode = HermexThemeMode.SYSTEM,
    initialTerminalScanlines: Boolean = false,
) : AppearancePreferencesStore {
    var stored: HeaderLogoColor = initialHeaderLogoColor
    var storedIcon: AppIconVariant = initialAppIconVariant
    var storedInitials: String = initialUserInitials
    var storedThemeStyle: HermexThemeStyle = initialThemeStyle
    var storedThemeMode: HermexThemeMode = initialThemeMode
    var storedHideStatusBar = false
    override suspend fun setHideStatusBar(hidden: Boolean) { storedHideStatusBar = hidden }

    var storedTypography = HermexTypographySettings()
    override suspend fun setTypography(typography: HermexTypographySettings) { storedTypography = typography }

    var storedGlow = false
    var storedTerminalScanlines: Boolean = initialTerminalScanlines

    override suspend fun loadHeaderLogoColor(): HeaderLogoColor = stored

    override suspend fun setHeaderLogoColor(color: HeaderLogoColor) {
        stored = color
    }

    override suspend fun loadAppIconVariant(): AppIconVariant = storedIcon

    override suspend fun setAppIconVariant(variant: AppIconVariant) {
        storedIcon = variant
    }

    override suspend fun loadUserInitials(): String = storedInitials

    override suspend fun setUserInitials(initials: String) {
        storedInitials = initials
    }

    override suspend fun loadThemeStyle(): HermexThemeStyle = storedThemeStyle

    override suspend fun setThemeStyle(style: HermexThemeStyle) {
        storedThemeStyle = style
    }

    override suspend fun loadThemeMode(): HermexThemeMode = storedThemeMode

    override suspend fun setThemeMode(mode: HermexThemeMode) {
        storedThemeMode = mode
    }

    override suspend fun loadPhosphorGlow() = storedGlow

    override suspend fun setPhosphorGlow(enabled: Boolean) { storedGlow = enabled }

    override suspend fun loadTerminalScanlines(): Boolean = storedTerminalScanlines

    override suspend fun setTerminalScanlines(enabled: Boolean) {
        storedTerminalScanlines = enabled
    }

    /** In-memory analogue of the DataStore flow: emits the current value on collect. */
    override fun observeThemeSettings(): kotlinx.coroutines.flow.Flow<HermexThemeSettings> =
        kotlinx.coroutines.flow.flowOf(
            HermexThemeSettings(
                style = storedThemeStyle,
                mode = storedThemeMode,
                scanlines = storedTerminalScanlines,
                phosphorGlow = storedGlow,
                hideStatusBar = storedHideStatusBar,
                typography = storedTypography,
            )
        )
}
