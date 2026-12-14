package com.uzairansar.hermex.data.preferences

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.uzairansar.hermex.core.model.ModelSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

private val Context.localSettingsDataStore by preferencesDataStore(
    name = "hermex_local_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    produceMigrations = { context ->
        listOf(LegacyAppearanceMigration { context.legacyAppearanceDataStore.data.first() })
    },
)

private val Context.legacyAppearanceDataStore by preferencesDataStore(name = "hermex_appearance_preferences")

internal class LegacyAppearanceMigration(private val readLegacy: suspend () -> Preferences) : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences): Boolean = currentData[COMPLETE] != true

    override suspend fun migrate(currentData: Preferences): Preferences {
        val legacy = try {
            readLegacy()
        } catch (_: androidx.datastore.core.CorruptionException) {
            // A corrupt legacy appearance file must not prevent the new app from starting.
            emptyPreferences()
        }
        val result = currentData.toMutablePreferences()
        fun <T> copy(old: Preferences.Key<T>, target: Preferences.Key<T>, convert: (T) -> T? = { it }) {
            if (currentData[target] == null) legacy[old]?.let(convert)?.let { result[target] = it }
        }
        fun option(old: String, target: Preferences.Key<String>, names: Set<String>) {
            copy(stringPreferencesKey(old), target) { it.takeIf { name -> name in names } }
        }
        copy(stringPreferencesKey("theme_mode"), AppearanceKeys.THEME_MODE) {
            when (it) {
                "SYSTEM" -> AppThemeMode.System.storageValue
                "LIGHT" -> AppThemeMode.Light.storageValue
                "DARK" -> AppThemeMode.Dark.storageValue
                else -> null
            }
        }
        option("theme_style", AppearanceKeys.SQUARE_PALETTE, SquarePalette.entries.map { it.name }.toSet())
        option("theme_font", AppearanceKeys.SQUARE_FONT, SquareFont.entries.map { it.name }.toSet())
        option("theme_font_size", AppearanceKeys.SQUARE_FONT_SIZE, SquareFontSize.entries.map { it.name }.toSet())
        copy(booleanPreferencesKey("hide_status_bar"), AppearanceKeys.HIDE_STATUS_BAR)
        copy(booleanPreferencesKey("terminal_scanlines"), AppearanceKeys.CRT_SCANLINES)
        copy(booleanPreferencesKey("terminal_phosphor_glow"), AppearanceKeys.CRT_GLOW)
        result[COMPLETE] = true
        return result.toPreferences()
    }

    override suspend fun cleanUp() = Unit // Keep the old store intact for rollback.

    private companion object {
        val COMPLETE = booleanPreferencesKey("migration.legacyAppearanceV1")
    }
}

private object AppearanceKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val HIDE_STATUS_BAR = booleanPreferencesKey("appearance.hideStatusBar")
    val SQUARE_PALETTE = stringPreferencesKey("appearance.squarePalette")
    val SQUARE_FONT = stringPreferencesKey("appearance.squareFont")
    val SQUARE_FONT_SIZE = stringPreferencesKey("appearance.squareFontSize")
    val CRT_SCANLINES = booleanPreferencesKey("appearance.crtScanlines")
    val CRT_GLOW = booleanPreferencesKey("appearance.crtGlow")
    val CRT_SCANLINE_SCALE = intPreferencesKey("appearance.crtScanlineScale")
    val CRT_GLOW_STRENGTH = intPreferencesKey("appearance.crtGlowStrength")
    val CUSTOM_FOREGROUND = stringPreferencesKey("appearance.customForeground")
    val CUSTOM_BACKGROUND = stringPreferencesKey("appearance.customBackground")
    val CUSTOM_INTERLACE = stringPreferencesKey("appearance.customInterlace")
}

fun defaultRtlChatLayoutEnabled(locale: Locale = Locale.getDefault()): Boolean =
    locale.language.lowercase(Locale.US) in setOf("ar", "fa", "he", "iw", "ps", "sd", "ug", "ur", "yi")

enum class DictationProviderPreference(val storageValue: String, val settingsDescription: String) {
    ServerFirst("serverFirst", "Server first"),
    OnDeviceFirst("onDeviceFirst", "On-device first"),
    OnDeviceOnly("onDeviceOnly", "On-device only"),
    ;

    companion object {
        fun fromStorageValue(value: String?): DictationProviderPreference =
            entries.firstOrNull { it.storageValue == value } ?: ServerFirst
    }
}

data class ChatDisplaySettings(
    val showThinkingAndToolCards: Boolean = true,
    val thinkingCardsStartExpanded: Boolean = false,
    val toolCardsStartExpanded: Boolean = false,
    val hidesAttachmentPaths: Boolean = true,
    val showsAssistantTurnTimestamps: Boolean = false,
    val rtlChatLayoutEnabled: Boolean = defaultRtlChatLayoutEnabled(),
    val wrapsCodeBlockLines: Boolean = false,
    val streamedTextAnimationEnabled: Boolean = true,
    val showsStatusNotificationResponseExcerpts: Boolean = false,
    val showsResponseSpeed: Boolean = false,
    val showsChatFilesButton: Boolean = true,
    val showsChatGitControls: Boolean = true,
)

data class SessionRowDisplaySettings(
    val showMessageCount: Boolean = true,
    val showWorkspace: Boolean = true,
    val showCronSessions: Boolean = true,
    val showSubagentSessions: Boolean = false,
)

data class MainPageDisplaySettings(
    val showTasks: Boolean = true,
    val showKanban: Boolean = true,
    val showSkills: Boolean = true,
    val showMemory: Boolean = true,
    val showInsights: Boolean = true,
    val showActiveProfile: Boolean = true,
    val showProjects: Boolean = true,
)

data class SessionIdentitySettings(
    val displayName: String = "Mobile User",
    val initials: String = "MU",
)

class LocalSettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.localSettingsDataStore

    val hideStatusBar: Flow<Boolean> = dataStore.data.map { it[HIDE_STATUS_BAR] ?: false }
    val themeColors: Flow<ThemeColors> = dataStore.data.map { prefs ->
        ThemeColors(
            normalizeThemeHex(prefs[AppearanceKeys.CUSTOM_FOREGROUND]),
            normalizeThemeHex(prefs[AppearanceKeys.CUSTOM_BACKGROUND]),
            normalizeThemeHex(prefs[AppearanceKeys.CUSTOM_INTERLACE]),
        )
    }

    suspend fun setThemeColors(colors: ThemeColors) {
        dataStore.edit { prefs ->
            listOf(
                AppearanceKeys.CUSTOM_FOREGROUND to colors.foreground,
                AppearanceKeys.CUSTOM_BACKGROUND to colors.background,
                AppearanceKeys.CUSTOM_INTERLACE to colors.interlace,
            ).forEach { (key, value) ->
                val hex = normalizeThemeHex(value)
                if (hex == null) prefs.remove(key) else prefs[key] = hex
            }
        }
    }
    val squarePalette: Flow<SquarePalette> = dataStore.data.map { SquarePalette.fromStorage(it[SQUARE_PALETTE]) }
    val squareTypography: Flow<SquareTypography> = dataStore.data.map { prefs ->
        SquareTypography(
            SquareFont.entries.firstOrNull { it.name == prefs[SQUARE_FONT] } ?: SquareFont.THEME,
            SquareFontSize.entries.firstOrNull { it.name == prefs[SQUARE_FONT_SIZE] } ?: SquareFontSize.STANDARD,
        )
    }

    suspend fun setSquareFont(font: SquareFont) { dataStore.edit { it[SQUARE_FONT] = font.name } }
    suspend fun setSquareFontSize(size: SquareFontSize) { dataStore.edit { it[SQUARE_FONT_SIZE] = size.name } }
    val crtEffects: Flow<CrtEffects> = dataStore.data.map {
        CrtEffects.fromStorage(
            it[AppearanceKeys.CRT_SCANLINE_SCALE], it[AppearanceKeys.CRT_GLOW_STRENGTH],
            it[CRT_SCANLINES] ?: false, it[CRT_GLOW] ?: false,
        )
    }

    suspend fun setCrtScanlineScale(level: Int) {
        dataStore.edit { it[AppearanceKeys.CRT_SCANLINE_SCALE] = level.coerceIn(0, 100) }
    }
    suspend fun setCrtGlowStrength(level: Int) {
        dataStore.edit { it[AppearanceKeys.CRT_GLOW_STRENGTH] = level.coerceIn(0, 100) }
    }

    suspend fun setSquarePalette(palette: SquarePalette) {
        dataStore.edit {
            it[SQUARE_PALETTE] = palette.name
            it.remove(AppearanceKeys.CUSTOM_FOREGROUND)
            it.remove(AppearanceKeys.CUSTOM_BACKGROUND)
            it.remove(AppearanceKeys.CUSTOM_INTERLACE)
        }
    }

    suspend fun setHideStatusBar(hidden: Boolean) {
        dataStore.edit { it[HIDE_STATUS_BAR] = hidden }
    }

    val themeMode: Flow<AppThemeMode> = dataStore.data.map { preferences ->
        AppThemeMode.fromStorageValue(preferences[THEME_MODE])
    }

    val streamingSendBehavior: Flow<StreamingSendBehavior> = dataStore.data.map { preferences ->
        StreamingSendBehavior.fromStorageValue(preferences[STREAMING_SEND_BEHAVIOR])
    }

    val dictationProviderPreference: Flow<DictationProviderPreference> = dataStore.data.map { preferences ->
        DictationProviderPreference.fromStorageValue(preferences[DICTATION_PROVIDER_PREFERENCE])
    }

    val tintPrimaryActionsWithThemeColor: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[TINTS_PRIMARY_ACTIONS_WITH_THEME_COLOR] ?: false
    }

    val hapticsEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[HAPTICS_ENABLED] ?: true
    }

    val sessionIdentitySettings: Flow<SessionIdentitySettings> = dataStore.data.map { preferences ->
        SessionIdentitySettings(
            displayName = preferences[SESSION_IDENTITY_DISPLAY_NAME] ?: "Mobile User",
            initials = preferences[SESSION_IDENTITY_INITIALS] ?: "MU",
        )
    }

    val headerLogoColorHex: Flow<String> = dataStore.data.map { preferences ->
        preferences[HEADER_LOGO_COLOR_HEX] ?: "#FFD700"
    }

    val chatDisplaySettings: Flow<ChatDisplaySettings> = dataStore.data.map { preferences ->
        ChatDisplaySettings(
            showThinkingAndToolCards = preferences[SHOW_THINKING_AND_TOOL_CARDS] ?: true,
            thinkingCardsStartExpanded = preferences[THINKING_CARDS_START_EXPANDED] ?: false,
            toolCardsStartExpanded = preferences[TOOL_CARDS_START_EXPANDED] ?: false,
            hidesAttachmentPaths = preferences[HIDES_ATTACHMENT_PATHS] ?: true,
            showsAssistantTurnTimestamps = preferences[SHOWS_ASSISTANT_TURN_TIMESTAMPS] ?: false,
            rtlChatLayoutEnabled = preferences[RTL_CHAT_LAYOUT_ENABLED] ?: defaultRtlChatLayoutEnabled(),
            wrapsCodeBlockLines = preferences[WRAPS_CODE_BLOCK_LINES] ?: false,
            streamedTextAnimationEnabled = preferences[STREAMED_TEXT_ANIMATION_ENABLED] ?: true,
            showsStatusNotificationResponseExcerpts = preferences[SHOWS_STATUS_NOTIFICATION_RESPONSE_EXCERPTS] ?: false,
            showsResponseSpeed = preferences[SHOWS_RESPONSE_SPEED] ?: false,
            showsChatFilesButton = preferences[SHOWS_CHAT_FILES_BUTTON] ?: true,
            showsChatGitControls = preferences[SHOWS_CHAT_GIT_CONTROLS] ?: true,
        )
    }

    val sessionRowDisplaySettings: Flow<SessionRowDisplaySettings> = dataStore.data.map { preferences ->
        SessionRowDisplaySettings(
            showMessageCount = preferences[SESSION_ROW_SHOW_MESSAGE_COUNT] ?: true,
            showWorkspace = preferences[SESSION_ROW_SHOW_WORKSPACE] ?: true,
            showCronSessions = preferences[SESSION_ROW_SHOW_CRON_SESSIONS] ?: true,
            showSubagentSessions = preferences[SESSION_ROW_SHOW_SUBAGENT_SESSIONS] ?: false,
        )
    }

    val mainPageDisplaySettings: Flow<MainPageDisplaySettings> = dataStore.data.map { preferences ->
        MainPageDisplaySettings(
            showTasks = preferences[MAIN_PAGE_SHOW_TASKS] ?: true,
            showKanban = preferences[MAIN_PAGE_SHOW_KANBAN] ?: true,
            showSkills = preferences[MAIN_PAGE_SHOW_SKILLS] ?: true,
            showMemory = preferences[MAIN_PAGE_SHOW_MEMORY] ?: true,
            showInsights = preferences[MAIN_PAGE_SHOW_INSIGHTS] ?: true,
            showActiveProfile = preferences[MAIN_PAGE_SHOW_ACTIVE_PROFILE] ?: true,
            showProjects = preferences[MAIN_PAGE_SHOW_PROJECTS] ?: true,
        )
    }

    val responseCompletionNotificationsEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[RESPONSE_COMPLETION_NOTIFICATIONS_ENABLED] ?: false
    }

    val hasRequestedResponseCompletionNotificationPermission: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[RESPONSE_COMPLETION_NOTIFICATION_PERMISSION_REQUESTED] ?: false
    }

    val favoriteModelKeys: Flow<List<ModelFavoriteKey>> = dataStore.data.map { preferences ->
        decodeModelKeys(preferences[FAVORITE_MODEL_KEYS]).deduplicatedModelKeys()
    }

    val recentModelKeys: Flow<List<ModelFavoriteKey>> = dataStore.data.map { preferences ->
        decodeModelKeys(preferences[RECENT_MODEL_KEYS]).limitedDeduplicatedModelKeys()
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { preferences ->
            preferences[THEME_MODE] = mode.storageValue
        }
    }

    suspend fun setStreamingSendBehavior(behavior: StreamingSendBehavior) {
        dataStore.edit { preferences ->
            preferences[STREAMING_SEND_BEHAVIOR] = behavior.storageValue
        }
    }

    suspend fun setTintPrimaryActionsWithThemeColor(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[TINTS_PRIMARY_ACTIONS_WITH_THEME_COLOR] = enabled
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setSessionIdentityDisplayName(displayName: String) {
        dataStore.edit { preferences ->
            preferences[SESSION_IDENTITY_DISPLAY_NAME] = displayName.take(80)
        }
    }

    suspend fun setSessionIdentityInitials(initials: String) {
        val normalized = initials
            .filter { it.isLetterOrDigit() }
            .take(3)
            .uppercase(Locale.US)
        dataStore.edit { preferences ->
            preferences[SESSION_IDENTITY_INITIALS] = normalized
        }
    }

    suspend fun setHeaderLogoColorHex(colorHex: String) {
        dataStore.edit { preferences ->
            preferences[HEADER_LOGO_COLOR_HEX] = colorHex
        }
    }

    suspend fun setSessionIdentity(
        displayName: String,
        initials: String,
        headerLogoColorHex: String,
    ) {
        val normalizedInitials = initials
            .filter { it.isLetterOrDigit() }
            .take(3)
            .uppercase(Locale.US)
        dataStore.edit { preferences ->
            preferences[SESSION_IDENTITY_DISPLAY_NAME] = displayName.take(80)
            preferences[SESSION_IDENTITY_INITIALS] = normalizedInitials
            preferences[HEADER_LOGO_COLOR_HEX] = headerLogoColorHex
        }
    }

    fun showCliSessions(serverId: String): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[showCliSessionsKey(serverId)] ?: true
        }

    suspend fun currentShowCliSessions(serverId: String): Boolean =
        showCliSessions(serverId).first()

    suspend fun setShowCliSessions(serverId: String, enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[showCliSessionsKey(serverId)] = enabled
        }
    }

    suspend fun setDictationProviderPreference(preference: DictationProviderPreference) {
        dataStore.edit { preferences ->
            preferences[DICTATION_PROVIDER_PREFERENCE] = preference.storageValue
        }
    }

    fun showClaudeCodeSessions(serverId: String): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[showClaudeCodeSessionsKey(serverId)] ?: true
        }

    suspend fun currentShowClaudeCodeSessions(serverId: String): Boolean =
        showClaudeCodeSessions(serverId).first()

    suspend fun setShowClaudeCodeSessions(serverId: String, enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[showClaudeCodeSessionsKey(serverId)] = enabled
        }
    }

    suspend fun setShowThinkingAndToolCards(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SHOW_THINKING_AND_TOOL_CARDS] = enabled
        }
    }

    suspend fun setThinkingCardsStartExpanded(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[THINKING_CARDS_START_EXPANDED] = enabled
        }
    }

    suspend fun setToolCardsStartExpanded(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[TOOL_CARDS_START_EXPANDED] = enabled
        }
    }

    suspend fun setHidesAttachmentPaths(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[HIDES_ATTACHMENT_PATHS] = enabled
        }
    }

    suspend fun setShowsAssistantTurnTimestamps(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SHOWS_ASSISTANT_TURN_TIMESTAMPS] = enabled
        }
    }

    suspend fun setRtlChatLayoutEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[RTL_CHAT_LAYOUT_ENABLED] = enabled
        }
    }

    suspend fun setWrapsCodeBlockLines(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[WRAPS_CODE_BLOCK_LINES] = enabled
        }
    }

    suspend fun setStreamedTextAnimationEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[STREAMED_TEXT_ANIMATION_ENABLED] = enabled
        }
    }

    suspend fun setShowsStatusNotificationResponseExcerpts(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SHOWS_STATUS_NOTIFICATION_RESPONSE_EXCERPTS] = enabled
        }
    }

    suspend fun setShowsResponseSpeed(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SHOWS_RESPONSE_SPEED] = enabled
        }
    }

    suspend fun setShowsChatFilesButton(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SHOWS_CHAT_FILES_BUTTON] = enabled
        }
    }

    suspend fun setShowsChatGitControls(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SHOWS_CHAT_GIT_CONTROLS] = enabled
        }
    }

    suspend fun setSessionRowShowMessageCount(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SESSION_ROW_SHOW_MESSAGE_COUNT] = enabled
        }
    }

    suspend fun setSessionRowShowWorkspace(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SESSION_ROW_SHOW_WORKSPACE] = enabled
        }
    }

    suspend fun setShowCronSessions(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SESSION_ROW_SHOW_CRON_SESSIONS] = enabled
        }
    }

    suspend fun setShowSubagentSessions(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SESSION_ROW_SHOW_SUBAGENT_SESSIONS] = enabled
        }
    }

    suspend fun setShowTasksSection(enabled: Boolean) = setBoolean(MAIN_PAGE_SHOW_TASKS, enabled)

    suspend fun setShowKanbanSection(enabled: Boolean) = setBoolean(MAIN_PAGE_SHOW_KANBAN, enabled)

    suspend fun setShowSkillsSection(enabled: Boolean) = setBoolean(MAIN_PAGE_SHOW_SKILLS, enabled)

    suspend fun setShowMemorySection(enabled: Boolean) = setBoolean(MAIN_PAGE_SHOW_MEMORY, enabled)

    suspend fun setShowInsightsSection(enabled: Boolean) = setBoolean(MAIN_PAGE_SHOW_INSIGHTS, enabled)

    suspend fun setShowActiveProfileSection(enabled: Boolean) = setBoolean(MAIN_PAGE_SHOW_ACTIVE_PROFILE, enabled)

    suspend fun setShowProjectsSection(enabled: Boolean) = setBoolean(MAIN_PAGE_SHOW_PROJECTS, enabled)

    suspend fun setResponseCompletionNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[RESPONSE_COMPLETION_NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setHasRequestedResponseCompletionNotificationPermission(requested: Boolean) {
        dataStore.edit { preferences ->
            preferences[RESPONSE_COMPLETION_NOTIFICATION_PERMISSION_REQUESTED] = requested
        }
    }

    suspend fun toggleFavoriteModel(model: ModelSummary) {
        val key = model.favoriteKeyOrNull() ?: return
        dataStore.edit { preferences ->
            val keys = decodeModelKeys(preferences[FAVORITE_MODEL_KEYS])
            val next = if (key in keys) {
                keys.filter { it != key }
            } else {
                keys + key
            }
            preferences[FAVORITE_MODEL_KEYS] = encodeModelKeys(next.deduplicatedModelKeys())
        }
    }

    suspend fun removeFavoriteModel(model: ModelSummary) {
        val key = model.favoriteKeyOrNull() ?: return
        dataStore.edit { preferences ->
            preferences[FAVORITE_MODEL_KEYS] = encodeModelKeys(
                decodeModelKeys(preferences[FAVORITE_MODEL_KEYS])
                    .filter { it != key }
                    .deduplicatedModelKeys(),
            )
        }
    }

    suspend fun recordRecentModel(model: ModelSummary) {
        val key = model.favoriteKeyOrNull() ?: return
        dataStore.edit { preferences ->
            preferences[RECENT_MODEL_KEYS] = encodeModelKeys(
                (listOf(key) + decodeModelKeys(preferences[RECENT_MODEL_KEYS]))
                    .limitedDeduplicatedModelKeys(),
            )
        }
    }

    suspend fun removeRecentModel(model: ModelSummary) {
        val key = model.favoriteKeyOrNull() ?: return
        dataStore.edit { preferences ->
            preferences[RECENT_MODEL_KEYS] = encodeModelKeys(
                decodeModelKeys(preferences[RECENT_MODEL_KEYS])
                    .filter { it != key }
                    .limitedDeduplicatedModelKeys(),
            )
        }
    }

    private suspend fun setBoolean(key: androidx.datastore.preferences.core.Preferences.Key<Boolean>, enabled: Boolean) {
        dataStore.edit { preferences -> preferences[key] = enabled }
    }

    private companion object {
        val MODEL_KEY_JSON = Json { ignoreUnknownKeys = true }
        val THEME_MODE = AppearanceKeys.THEME_MODE
        val HIDE_STATUS_BAR = AppearanceKeys.HIDE_STATUS_BAR
        val SQUARE_PALETTE = AppearanceKeys.SQUARE_PALETTE
        val SQUARE_FONT = AppearanceKeys.SQUARE_FONT
        val SQUARE_FONT_SIZE = AppearanceKeys.SQUARE_FONT_SIZE
        val CRT_SCANLINES = AppearanceKeys.CRT_SCANLINES
        val CRT_GLOW = AppearanceKeys.CRT_GLOW
        val STREAMING_SEND_BEHAVIOR = stringPreferencesKey("streamingSendBehavior")
        val DICTATION_PROVIDER_PREFERENCE = stringPreferencesKey("composerSTTProviderPreference")
        val TINTS_PRIMARY_ACTIONS_WITH_THEME_COLOR = booleanPreferencesKey("appearance.tintsPrimaryActionsWithThemeColor")
        val HAPTICS_ENABLED = booleanPreferencesKey("appHaptics.isEnabled")
        val SESSION_IDENTITY_DISPLAY_NAME = stringPreferencesKey("sessionIdentity.displayName")
        val SESSION_IDENTITY_INITIALS = stringPreferencesKey("sessionIdentity.initials")
        val HEADER_LOGO_COLOR_HEX = stringPreferencesKey("appearance.headerLogoColorHex")
        val SHOW_THINKING_AND_TOOL_CARDS = booleanPreferencesKey("chatTranscript.showsThinkingAndToolCards")
        val THINKING_CARDS_START_EXPANDED = booleanPreferencesKey("chatTranscript.thinkingCardsStartExpanded")
        val TOOL_CARDS_START_EXPANDED = booleanPreferencesKey("chatTranscript.toolCardsStartExpanded")
        val HIDES_ATTACHMENT_PATHS = booleanPreferencesKey("chatTranscript.hidesAttachmentPaths")
        val SHOWS_ASSISTANT_TURN_TIMESTAMPS = booleanPreferencesKey("chatTranscript.showsAssistantTurnTimestamps")
        val RTL_CHAT_LAYOUT_ENABLED = booleanPreferencesKey("chatTranscript.rtlChatLayoutEnabled")
        val WRAPS_CODE_BLOCK_LINES = booleanPreferencesKey("chatTranscript.wrapsCodeBlockLines")
        val STREAMED_TEXT_ANIMATION_ENABLED = booleanPreferencesKey("chatTranscript.streamedTextAnimationEnabled")
        val SHOWS_STATUS_NOTIFICATION_RESPONSE_EXCERPTS = booleanPreferencesKey("chatTranscript.showsStatusNotificationResponseExcerpts")
        val SHOWS_RESPONSE_SPEED = booleanPreferencesKey("chatTranscript.showsResponseSpeed")
        val SHOWS_CHAT_FILES_BUTTON = booleanPreferencesKey("chatToolbar.showsFilesButton")
        val SHOWS_CHAT_GIT_CONTROLS = booleanPreferencesKey("chatToolbar.showsGitControls")
        val SESSION_ROW_SHOW_MESSAGE_COUNT = booleanPreferencesKey("sessionRow.showMessageCount")
        val SESSION_ROW_SHOW_WORKSPACE = booleanPreferencesKey("sessionRow.showWorkspace")
        val SESSION_ROW_SHOW_CRON_SESSIONS = booleanPreferencesKey("sessionRow.showCronSessions")
        val SESSION_ROW_SHOW_SUBAGENT_SESSIONS = booleanPreferencesKey("sessionRow.showSubagentSessions")
        val MAIN_PAGE_SHOW_TASKS = booleanPreferencesKey("mainPage.showTasks")
        val MAIN_PAGE_SHOW_KANBAN = booleanPreferencesKey("mainPage.showKanban")
        val MAIN_PAGE_SHOW_SKILLS = booleanPreferencesKey("mainPage.showSkills")
        val MAIN_PAGE_SHOW_MEMORY = booleanPreferencesKey("mainPage.showMemory")
        val MAIN_PAGE_SHOW_INSIGHTS = booleanPreferencesKey("mainPage.showInsights")
        val MAIN_PAGE_SHOW_ACTIVE_PROFILE = booleanPreferencesKey("mainPage.showActiveProfile")
        val MAIN_PAGE_SHOW_PROJECTS = booleanPreferencesKey("mainPage.showProjects")
        val RESPONSE_COMPLETION_NOTIFICATIONS_ENABLED = booleanPreferencesKey("responseCompletionNotifications.isEnabled")
        val RESPONSE_COMPLETION_NOTIFICATION_PERMISSION_REQUESTED = booleanPreferencesKey("responseCompletionNotifications.hasRequestedPermission")
        val FAVORITE_MODEL_KEYS = stringPreferencesKey("chatComposer.favoriteModels")
        val RECENT_MODEL_KEYS = stringPreferencesKey("chatComposer.recentModels")

        fun showCliSessionsKey(serverId: String) = booleanPreferencesKey("show_cli_sessions::$serverId")

        fun showClaudeCodeSessionsKey(serverId: String) = booleanPreferencesKey("show_claude_code_sessions::$serverId")

        fun decodeModelKeys(value: String?): List<ModelFavoriteKey> =
            value
                ?.takeIf { it.isNotBlank() }
                ?.let { raw -> runCatching { MODEL_KEY_JSON.decodeFromString<List<ModelFavoriteKey>>(raw) }.getOrNull() }
                .orEmpty()

        fun encodeModelKeys(keys: List<ModelFavoriteKey>): String =
            MODEL_KEY_JSON.encodeToString(keys)
    }
}
