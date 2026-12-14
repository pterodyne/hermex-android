package com.uzairansar.hermex.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.uzairansar.hermex.core.network.HermesJson
import com.uzairansar.hermex.core.network.requireAllowedServerTransport
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

private val Context.legacyServers by preferencesDataStore(name = "hermex_server")

internal suspend fun Context.readLegacyServerSuggestion(): String? {
    val preferences = try {
        legacyServers.data.first()
    } catch (_: java.io.IOException) {
        return null
    }
    return legacyServerSuggestion(
        preferences[stringPreferencesKey("server_collection_json")],
        preferences[stringPreferencesKey("server_url")],
    )
}

@Serializable
private data class LegacyServers(val servers: List<LegacyServer> = emptyList(), val activeServerId: String? = null)

@Serializable
private data class LegacyServer(val id: String, val baseUrl: String)

internal fun legacyServerSuggestion(collection: String?, legacyUrl: String?): String? {
    val candidate = if (collection == null) legacyUrl else {
        val saved = runCatching { HermesJson.decodeFromString<LegacyServers>(collection) }.getOrNull() ?: return null
        saved.servers.firstOrNull { it.id == saved.activeServerId }?.baseUrl
            ?: saved.servers.singleOrNull()?.baseUrl
    }
    // An onboarding hint only. Never read legacy cookies, headers, or URL credentials.
    val url = candidate?.toHttpUrlOrNull() ?: return null
    if (url.username.isNotEmpty() || url.password.isNotEmpty() || url.query != null || url.fragment != null) return null
    if (runCatching { requireAllowedServerTransport(url) }.isFailure) return null
    return url.toString()
}