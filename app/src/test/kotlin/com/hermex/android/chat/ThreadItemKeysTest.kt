package com.hermex.android.chat

import com.hermex.android.core.network.dto.ChatMessage
import org.junit.Assert.assertEquals
import org.junit.Test

class ThreadItemKeysTest {
    @Test fun `legacy duplicate messages get distinct keys without renumbering earlier rows`() {
        val message = ChatMessage(role = "user", content = "Continue")
        val messages = listOf(message, message.copy(), ChatMessage(role = "assistant", content = "OK"))
        val keys = threadMessageKeys(messages)
        assertEquals(messages.size, keys.toSet().size)
        assertEquals(keys, threadMessageKeys(messages + message).take(keys.size))
    }
}
