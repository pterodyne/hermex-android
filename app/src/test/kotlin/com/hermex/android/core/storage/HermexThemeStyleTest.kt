package com.hermex.android.core.storage

import org.junit.Assert.assertEquals
import org.junit.Test

class HermexThemeStyleTest {
    @Test
    fun `a valid stored name resolves to the matching style`() {
        assertEquals(HermexThemeStyle.CLASSIC, HermexThemeStyle.fromStoredNameOrDefault("CLASSIC"))
        assertEquals(HermexThemeStyle.TERMINAL, HermexThemeStyle.fromStoredNameOrDefault("TERMINAL"))
    }

    @Test
    fun `a null stored name falls back to CLASSIC`() {
        assertEquals(HermexThemeStyle.CLASSIC, HermexThemeStyle.fromStoredNameOrDefault(null))
    }

    @Test
    fun `an unrecognized stored name falls back to CLASSIC rather than crashing`() {
        assertEquals(HermexThemeStyle.CLASSIC, HermexThemeStyle.fromStoredNameOrDefault("PHOSPHOR"))
        assertEquals(HermexThemeStyle.CLASSIC, HermexThemeStyle.fromStoredNameOrDefault(""))
        assertEquals(HermexThemeStyle.CLASSIC, HermexThemeStyle.fromStoredNameOrDefault("terminal")) // case-sensitive by design
    }
}

class HermexThemeModeTest {
    @Test
    fun `a valid stored name resolves to the matching mode`() {
        assertEquals(HermexThemeMode.SYSTEM, HermexThemeMode.fromStoredNameOrDefault("SYSTEM"))
        assertEquals(HermexThemeMode.LIGHT, HermexThemeMode.fromStoredNameOrDefault("LIGHT"))
        assertEquals(HermexThemeMode.DARK, HermexThemeMode.fromStoredNameOrDefault("DARK"))
    }

    @Test
    fun `a null stored name falls back to SYSTEM`() {
        assertEquals(HermexThemeMode.SYSTEM, HermexThemeMode.fromStoredNameOrDefault(null))
    }

    @Test
    fun `an unrecognized stored name falls back to SYSTEM rather than crashing`() {
        assertEquals(HermexThemeMode.SYSTEM, HermexThemeMode.fromStoredNameOrDefault("AUTO"))
        assertEquals(HermexThemeMode.SYSTEM, HermexThemeMode.fromStoredNameOrDefault(""))
        assertEquals(HermexThemeMode.SYSTEM, HermexThemeMode.fromStoredNameOrDefault("dark")) // case-sensitive by design
    }
}
