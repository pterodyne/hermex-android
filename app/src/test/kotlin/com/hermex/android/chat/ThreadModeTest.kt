package com.hermex.android.chat

import org.junit.Assert.assertEquals
import org.junit.Test

class ThreadModeTest {
    @Test fun `drag enters reading mode`() {
        assertEquals(ThreadMode.READING, ThreadMode.COMPOSING.onUserDrag())
    }

    @Test fun `transcript taps reveal the composer and leave it open`() {
        val composing = ThreadMode.READING.onTranscriptTap()
        assertEquals(ThreadMode.COMPOSING, composing)
        assertEquals(ThreadMode.COMPOSING, composing.onTranscriptTap())
    }
}
