package com.uzairansar.hermex.data.repository

import com.uzairansar.hermex.core.model.ChatMessage
import org.junit.Assert.assertEquals
import org.junit.Test

class ActiveUserPromptTest {
    @Test fun appendsOnlyAnAvailableMissingPrompt() {
        val history = listOf(ChatMessage(role = "assistant", content = "Previous reply"))
        val active = withActiveUserPrompt(history, "s1", "Current prompt")
        assertEquals(history + ChatMessage(id = "active-user-s1", role = "user", content = "Current prompt"), active)
        assertEquals(active, withActiveUserPrompt(active, "s1", "Current prompt"))
        assertEquals(history, withActiveUserPrompt(history, "s1", null))
        assertEquals(history, withActiveUserPrompt(history, null, "Current prompt"))
    }
}
