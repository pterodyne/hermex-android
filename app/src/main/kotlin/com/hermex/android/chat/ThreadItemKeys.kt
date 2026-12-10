package com.hermex.android.chat

import com.hermex.android.core.network.dto.ChatMessage

internal fun threadMessageKeys(messages: List<ChatMessage>): List<String> =
    buildList(messages.size) {
        val occurrences = mutableMapOf<String, Int>()
        for (message in messages) {
            val id = message.stableId
            val occurrence = occurrences.getOrDefault(id, 0)
            occurrences[id] = occurrence + 1
            add("message:$occurrence:$id")
        }
    }
