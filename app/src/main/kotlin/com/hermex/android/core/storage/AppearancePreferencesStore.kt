package com.hermex.android.core.storage

/** Local appearance preferences -- distinct from [ServerStore]/[CookieStore], which persist
 * auth/connection state. See [CookieStore] for why this is plain DataStore rather than
 * EncryptedSharedPreferences (nothing here is sensitive either). Mirrors [ChatPreferencesStore]. */
interface AppearancePreferencesStore {
    suspend fun loadHeaderLogoColor(): HeaderLogoColor
    suspend fun setHeaderLogoColor(color: HeaderLogoColor)
    suspend fun loadAppIconVariant(): AppIconVariant
    suspend fun setAppIconVariant(variant: AppIconVariant)
    suspend fun loadUserInitials(): String
    suspend fun setUserInitials(initials: String)
    suspend fun loadThemeStyle(): HermexThemeStyle
    suspend fun setThemeStyle(style: HermexThemeStyle)
    suspend fun loadThemeMode(): HermexThemeMode
    suspend fun setThemeMode(mode: HermexThemeMode)
    suspend fun loadTerminalScanlines(): Boolean
    suspend fun setHideStatusBar(hidden: Boolean)
    suspend fun setTypography(typography: HermexTypographySettings)
    suspend fun loadPhosphorGlow(): Boolean
    suspend fun setPhosphorGlow(enabled: Boolean)
    suspend fun setTerminalScanlines(enabled: Boolean)
    /** Live stream of the theme preferences so the app shell (MainActivity) re-themes without a
     * process restart or a manual refresh round-trip. Implementations without real persistence
     * (see [NoOpAppearancePreferencesStore]) emit defaults once. */
    fun observeThemeSettings(): kotlinx.coroutines.flow.Flow<HermexThemeSettings>
}

/** Default used wherever no real store is wired in -- mirrors [NoOpCustomHeadersStore]. Always
 * the default value for each preference; every write is a no-op. */
object NoOpAppearancePreferencesStore : AppearancePreferencesStore {
    override suspend fun loadHeaderLogoColor(): HeaderLogoColor = HeaderLogoColor.DEFAULT
    override suspend fun setHeaderLogoColor(color: HeaderLogoColor) = Unit
    override suspend fun loadAppIconVariant(): AppIconVariant = AppIconVariant.SYSTEM
    override suspend fun setAppIconVariant(variant: AppIconVariant) = Unit
    override suspend fun loadUserInitials(): String = "BD"
    override suspend fun setUserInitials(initials: String) = Unit
    override suspend fun loadThemeStyle(): HermexThemeStyle = HermexThemeStyle.AURORA
    override suspend fun setThemeStyle(style: HermexThemeStyle) = Unit
    override suspend fun loadThemeMode(): HermexThemeMode = HermexThemeMode.SYSTEM
    override suspend fun setThemeMode(mode: HermexThemeMode) = Unit
    override suspend fun setHideStatusBar(hidden: Boolean) = Unit
    override suspend fun setTypography(typography: HermexTypographySettings) = Unit
    override suspend fun loadPhosphorGlow() = false
    override suspend fun setPhosphorGlow(enabled: Boolean) = Unit
    override suspend fun loadTerminalScanlines(): Boolean = false
    override suspend fun setTerminalScanlines(enabled: Boolean) = Unit
    override fun observeThemeSettings(): kotlinx.coroutines.flow.Flow<HermexThemeSettings> =
        kotlinx.coroutines.flow.flowOf(HermexThemeSettings())
}
