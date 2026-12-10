package com.hermex.android.chat

internal enum class ThreadMode {
    READING, COMPOSING;

    fun onUserDrag() = READING
    fun onTranscriptTap() = COMPOSING
}
