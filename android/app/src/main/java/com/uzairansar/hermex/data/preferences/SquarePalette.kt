package com.uzairansar.hermex.data.preferences

data class CrtEffects(val scanlines: Boolean = false, val glow: Boolean = false)

enum class SquarePalette(val label: String, val terminal: Boolean = false) {
    AURORA("Aurora"), EMBER("Ember"), GLACIER("Glacier"), CLASSIC("Classic"),
    TERMINAL("Terminal Green", true), TERMINAL_AMBER("Terminal Amber", true),
    TERMINAL_WHITE("Terminal White", true);

    companion object {
        fun fromStorage(value: String?): SquarePalette = entries.firstOrNull { it.name == value } ?: AURORA
    }
}