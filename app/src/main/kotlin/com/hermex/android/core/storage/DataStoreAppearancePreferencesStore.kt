package com.hermex.android.core.storage

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

private val Context.appearancePreferencesDataStore by preferencesDataStore(name = "hermex_appearance_preferences")

class DataStoreAppearancePreferencesStore(private val context: Context) : AppearancePreferencesStore {
    private val headerLogoColorKey = stringPreferencesKey("header_logo_color")
    private val appIconVariantKey = stringPreferencesKey("app_icon_variant")
    private val userInitialsKey = stringPreferencesKey("user_initials")
    private val themeStyleKey = stringPreferencesKey("theme_style")
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val hideStatusBarKey = booleanPreferencesKey("hide_status_bar")
    private val fontKey = stringPreferencesKey("theme_font")
    private val fontSizeKey = stringPreferencesKey("theme_font_size")
    private val phosphorGlowKey = booleanPreferencesKey("terminal_phosphor_glow")
    private val terminalScanlinesKey = booleanPreferencesKey("terminal_scanlines")

    override suspend fun loadHeaderLogoColor(): HeaderLogoColor {
        val stored = context.appearancePreferencesDataStore.data.firstOrNull()?.get(headerLogoColorKey)
        return HeaderLogoColor.fromStoredNameOrDefault(stored)
    }

    override suspend fun setHeaderLogoColor(color: HeaderLogoColor) {
        context.appearancePreferencesDataStore.edit { prefs -> prefs[headerLogoColorKey] = color.name }
    }

    override suspend fun loadAppIconVariant(): AppIconVariant {
        val stored = context.appearancePreferencesDataStore.data.firstOrNull()?.get(appIconVariantKey)
        return AppIconVariant.fromStoredNameOrDefault(stored)
    }

    override suspend fun setAppIconVariant(variant: AppIconVariant) {
        context.appearancePreferencesDataStore.edit { prefs -> prefs[appIconVariantKey] = variant.name }
    }

    override suspend fun loadUserInitials(): String {
        return context.appearancePreferencesDataStore.data.firstOrNull()
            ?.get(userInitialsKey) ?: "BD"
    }

    override suspend fun setUserInitials(initials: String) {
        context.appearancePreferencesDataStore.edit { prefs -> prefs[userInitialsKey] = initials }
    }

    override suspend fun loadThemeStyle(): HermexThemeStyle {
        val stored = context.appearancePreferencesDataStore.data.firstOrNull()?.get(themeStyleKey)
        return HermexThemeStyle.fromStoredNameOrDefault(stored)
    }

    override suspend fun setThemeStyle(style: HermexThemeStyle) {
        context.appearancePreferencesDataStore.edit { prefs -> prefs[themeStyleKey] = style.name }
    }

    override suspend fun loadThemeMode(): HermexThemeMode {
        val stored = context.appearancePreferencesDataStore.data.firstOrNull()?.get(themeModeKey)
        return HermexThemeMode.fromStoredNameOrDefault(stored)
    }

    override suspend fun setThemeMode(mode: HermexThemeMode) {
        context.appearancePreferencesDataStore.edit { prefs -> prefs[themeModeKey] = mode.name }
    }

    override suspend fun setHideStatusBar(hidden: Boolean) {
        context.appearancePreferencesDataStore.edit { it[hideStatusBarKey] = hidden }
    }

    override suspend fun setTypography(typography: HermexTypographySettings) {
        context.appearancePreferencesDataStore.edit {
            it[fontKey] = typography.font.name
            it[fontSizeKey] = typography.size.name
        }
    }

    override suspend fun loadPhosphorGlow(): Boolean = observeThemeSettings().firstOrNull()?.phosphorGlow ?: false

    override suspend fun setPhosphorGlow(enabled: Boolean) {
        context.appearancePreferencesDataStore.edit { it[phosphorGlowKey] = enabled }
    }

    override suspend fun loadTerminalScanlines(): Boolean {
        return context.appearancePreferencesDataStore.data.firstOrNull()
            ?.get(terminalScanlinesKey) ?: false
    }

    override suspend fun setTerminalScanlines(enabled: Boolean) {
        context.appearancePreferencesDataStore.edit { prefs -> prefs[terminalScanlinesKey] = enabled }
    }

    override fun observeThemeSettings(): Flow<HermexThemeSettings> {
        return context.appearancePreferencesDataStore.data.map { prefs ->
            HermexThemeSettings(
                style = HermexThemeStyle.fromStoredNameOrDefault(prefs[themeStyleKey]),
                mode = HermexThemeMode.fromStoredNameOrDefault(prefs[themeModeKey]),
                scanlines = prefs[terminalScanlinesKey] ?: false,
                phosphorGlow = prefs[phosphorGlowKey] ?: false,
                hideStatusBar = prefs[hideStatusBarKey] ?: false,
                typography = HermexTypographySettings(
                    HermexFont.entries.firstOrNull { it.name == prefs[fontKey] } ?: HermexFont.THEME,
                    HermexFontSize.entries.firstOrNull { it.name == prefs[fontSizeKey] } ?: HermexFontSize.STANDARD,
                ),
            )
        }
    }
}
