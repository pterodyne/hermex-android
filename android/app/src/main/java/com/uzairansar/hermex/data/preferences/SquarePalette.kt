package com.uzairansar.hermex.data.preferences

enum class SquarePalette(val label: String, val terminal: Boolean = false) {
    AURORA("Aurora"), EMBER("Ember"), GLACIER("Glacier"), CLASSIC("Classic"),
    TERMINAL("Terminal Green", true), TERMINAL_AMBER("Terminal Amber", true),
    TERMINAL_WHITE("Terminal White", true);

    companion object {
        fun fromStorage(value: String?): SquarePalette = entries.firstOrNull { it.name == value } ?: AURORA
    }
}