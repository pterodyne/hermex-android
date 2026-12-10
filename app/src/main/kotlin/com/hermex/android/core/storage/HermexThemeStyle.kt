package com.hermex.android.core.storage

/** The overall visual identity of the app, independent of light/dark mode. [CLASSIC] is the
 * original gold/neutral design; [TERMINAL] is a phosphor-green-on-black terminal look (with an
 * optional CRT scanline overlay, see [HermexThemeSettings.scanlines]). */
enum class HermexThemeStyle(val displayName: String) {
    AURORA("Aurora"),
    EMBER("Ember"),
    GLACIER("Glacier"),
    CLASSIC("Classic"),
    TERMINAL("Terminal"),
    TERMINAL_AMBER("Terminal Amber"),
    TERMINAL_WHITE("Terminal White");

    val isTerminal: Boolean get() = this == TERMINAL || this == TERMINAL_AMBER || this == TERMINAL_WHITE

    companion object {
        /** Falls back to [AURORA] for anything that isn't an exact, current enum name -- covers
         * a never-saved preference, a corrupted value, and a name from a future/older app version
         * this build doesn't recognize. */
        fun fromStoredNameOrDefault(name: String?): HermexThemeStyle = entries.find { it.name == name } ?: AURORA
    }
}
