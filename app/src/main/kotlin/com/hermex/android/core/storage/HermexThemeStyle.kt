package com.hermex.android.core.storage

/** The overall visual identity of the app, independent of light/dark mode. [CLASSIC] is the
 * original gold/neutral design; [TERMINAL] is a phosphor-green-on-black terminal look (with an
 * optional CRT scanline overlay, see [HermexThemeSettings.scanlines]). */
enum class HermexThemeStyle(val displayName: String) {
    CLASSIC("Classic"),
    TERMINAL("Terminal");

    companion object {
        /** Falls back to [CLASSIC] for anything that isn't an exact, current enum name -- covers
         * a never-saved preference, a corrupted value, and a name from a future/older app version
         * this build doesn't recognize. */
        fun fromStoredNameOrDefault(name: String?): HermexThemeStyle = entries.find { it.name == name } ?: CLASSIC
    }
}
