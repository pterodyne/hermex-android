package com.uzairansar.hermex.ui.theme

import com.uzairansar.hermex.data.preferences.CrtEffects
import org.junit.Assert.assertEquals
import org.junit.Test

class CrtEffectsTest {
    @Test fun legacyEnabledRetainsPreviousRenderingScale() {
        val effects = CrtEffects.fromStorage(null, null, true, true)
        assertEquals(6f, effects.scanlinePitchDp, 0.001f)
        assertEquals(3f, effects.glowRadiusDp, 0.001f)
    }

    @Test fun explicitOffOverridesLegacyEnabled() {
        val effects = CrtEffects.fromStorage(0, 0, true, true)
        assertEquals(0f, effects.scanlinePitchDp, 0f)
        assertEquals(0f, effects.glowRadiusDp, 0f)
    }

    @Test fun storedLevelsAreBoundedIndependently() {
        val effects = CrtEffects.fromStorage(140, -1, false, true)
        assertEquals(100, effects.scanlineScale)
        assertEquals(0, effects.glowStrength)
    }
}
