package com.uzairansar.hermex.data.repository

import com.uzairansar.hermex.core.model.ChatMessage

internal fun withActiveUserPrompt(messages: List<ChatMessage>, streamId: String?, pending: String?): List<ChatMessage> {
    if (streamId.isNullOrBlank() || pending.isNullOrBlank()) return messages
    if (messages.lastOrNull { it.role == "user" }?.content == pending) return messages
    return messages + ChatMessage(id = "active-user-$streamId", role = "user", content = pending)
}
