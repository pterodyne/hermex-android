package com.hermex.android.core.storage

/** Light/dark preference, orthogonal to [HermexThemeStyle]. [SYSTEM] follows the Android
 * system setting; [LIGHT] and [DARK] force a mode regardless of the system. */
enum class HermexThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        /** Falls back to [SYSTEM] for anything that isn't an exact, current enum name. */
        fun fromStoredNameOrDefault(name: String?): HermexThemeMode = entries.find { it.name == name } ?: SYSTEM
    }
}
