package com.uzairansar.hermex.data.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class LegacyAppearanceMigrationTest {
    @Test fun migratesRecognizedChoicesWithoutOverwritingNewPreferences() = runBlocking {
        val legacy = preferencesOf(
            stringPreferencesKey("theme_mode") to "DARK",
            stringPreferencesKey("theme_style") to "TERMINAL_AMBER",
            stringPreferencesKey("theme_font") to "PLEX_SERIF",
            stringPreferencesKey("theme_font_size") to "LARGE",
            booleanPreferencesKey("hide_status_bar") to true,
            booleanPreferencesKey("terminal_scanlines") to true,
            booleanPreferencesKey("terminal_phosphor_glow") to true,
        )
        val fullscreen = booleanPreferencesKey("appearance.hideStatusBar")
        val migration = LegacyAppearanceMigration { legacy }
        val current = preferencesOf(fullscreen to false)
        assertTrue(migration.shouldMigrate(current))
        val result = migration.migrate(current)
        assertFalse(migration.shouldMigrate(result))
        assertEquals("dark", result[stringPreferencesKey("theme_mode")])
        assertEquals("TERMINAL_AMBER", result[stringPreferencesKey("appearance.squarePalette")])
        assertEquals("PLEX_SERIF", result[stringPreferencesKey("appearance.squareFont")])
        assertEquals("LARGE", result[stringPreferencesKey("appearance.squareFontSize")])
        assertEquals(false, result[fullscreen])
        assertEquals(true, result[booleanPreferencesKey("appearance.crtScanlines")])
        assertEquals(true, result[booleanPreferencesKey("appearance.crtGlow")])
        assertEquals(true, legacy[booleanPreferencesKey("hide_status_bar")])
    }

    @Test fun ignoresUnknownLegacyValues() = runBlocking {
        val migration = LegacyAppearanceMigration {
            preferencesOf(stringPreferencesKey("theme_style") to "unknown")
        }
        val result = migration.migrate(preferencesOf())
        assertNull(result[stringPreferencesKey("appearance.squarePalette")])
        assertFalse(migration.shouldMigrate(result))
    }
}