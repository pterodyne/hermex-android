package com.uzairansar.hermex.data.preferences

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegacyServerSuggestionTest {
    @Test fun choosesActiveServerNotFirstEntry() {
        val collection = """{"servers":[{"id":"a","baseUrl":"https://a.example/"},{"id":"b","baseUrl":"https://b.example/webui","name":"Review"}],"activeServerId":"b"}"""
        assertEquals("https://b.example/webui", legacyServerSuggestion(collection, null))
        assertNull(legacyServerSuggestion(collection.replace("\"b\"}", "\"missing\"}"), null))
    }

    @Test fun rejectsCredentialsQueryAndPublicCleartext() {
        listOf("https://user:secret@a.example", "https://a.example/?token=secret", "http://a.example").forEach {
            assertNull(legacyServerSuggestion(null, it))
        }
        assertEquals("http://127.0.0.1:18743/", legacyServerSuggestion(null, "http://127.0.0.1:18743"))
        assertNull(legacyServerSuggestion("not json", "https://stale.example/"))
    }
}