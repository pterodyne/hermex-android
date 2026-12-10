package com.hermex.android.settings

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.hermex.android.auth.AuthRepository
import com.hermex.android.auth.AuthState
import com.hermex.android.core.appicon.AppIconAliasWriter
import com.hermex.android.core.appicon.AppIconSwitcher
import com.hermex.android.core.appicon.ConcreteAppIcon
import com.hermex.android.core.network.FakeCookieStore
import com.hermex.android.core.network.NetworkModule
import com.hermex.android.core.storage.AppIconVariant
import com.hermex.android.core.storage.ChatPreferencesStore
import com.hermex.android.core.storage.CustomHttpHeader
import com.hermex.android.core.storage.FakeAppearancePreferencesStore
import com.hermex.android.core.storage.FakeServerStore
import com.hermex.android.core.storage.HeaderLogoColor
import com.hermex.android.core.storage.HermexThemeMode
import com.hermex.android.core.storage.HermexFont
import com.hermex.android.core.storage.HermexFontSize
import com.hermex.android.core.storage.HermexTypographySettings
import com.hermex.android.core.storage.HermexThemeStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeChatPreferencesStore(
    private var expandThinkingByDefault: Boolean = false,
    private var expandToolCallsByDefault: Boolean = false,
    private var notificationsEnabled: Boolean = false,
) : ChatPreferencesStore {
    override suspend fun loadExpandThinkingByDefault(): Boolean = expandThinkingByDefault
    override suspend fun setExpandThinkingByDefault(value: Boolean) { expandThinkingByDefault = value }
    override suspend fun loadExpandToolCallsByDefault(): Boolean = expandToolCallsByDefault
    override suspend fun setExpandToolCallsByDefault(value: Boolean) { expandToolCallsByDefault = value }
    override suspend fun loadNotificationsEnabled(): Boolean = notificationsEnabled
    override suspend fun setNotificationsEnabled(value: Boolean) { notificationsEnabled = value }
    override suspend fun loadShowSubagentSessions(): Boolean = true
    override suspend fun setShowSubagentSessions(value: Boolean) {}
}

private suspend fun <T> ReceiveTurbine<T>.awaitUntil(predicate: (T) -> Boolean): T {
    var item = awaitItem()
    while (!predicate(item)) item = awaitItem()
    return item
}

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
        Dispatchers.resetMain()
    }

    private suspend fun loggedInRepository(): AuthRepository {
        lateinit var repo: AuthRepository
        val networkModule = NetworkModule(FakeCookieStore()) { repo.handleUnauthorized() }
        repo = AuthRepository(networkModule, FakeServerStore(server.url("/").toString()))
        repo.restoreSavedServer()
        return repo
    }

    @Test
    fun `loads the server url, version, and default model`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}""")) // GET /api/settings
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}""")) // GET /api/models

        val viewModel = SettingsViewModel(repo, FakeChatPreferencesStore(), FakeCustomHeadersStore())

        viewModel.uiState.test {
            val loaded = awaitUntil { !it.isLoading }
            assertEquals(server.url("/").toString(), loaded.serverUrl)
            assertEquals("v0.51.766", loaded.serverVersion)
            assertEquals("gpt-5.5", loaded.defaultModel)
            assertNull(loaded.errorMessage)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `surfaces an error without crashing when the server settings call fails`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setResponseCode(500)) // GET /api/settings
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}""")) // GET /api/models

        val viewModel = SettingsViewModel(repo, FakeChatPreferencesStore(), FakeCustomHeadersStore())

        viewModel.uiState.test {
            val loaded = awaitUntil { !it.isLoading }
            assertTrue(loaded.errorMessage != null)
            // the server URL still shows even though the version lookup failed, and the
            // independent /api/models call still succeeds
            assertEquals(server.url("/").toString(), loaded.serverUrl)
            assertEquals("gpt-5.5", loaded.defaultModel)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signOut clears the session and demotes to LoggedOut, keeping the server configured`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}""")) // GET /api/settings
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}""")) // GET /api/models
        val viewModel = SettingsViewModel(repo, FakeChatPreferencesStore(), FakeCustomHeadersStore())
        viewModel.uiState.test { awaitUntil { !it.isLoading }; cancelAndIgnoreRemainingEvents() }

        server.enqueue(MockResponse().setBody("""{"ok":true}""")) // /api/auth/logout

        // isSigningOut is never flipped back to false (HermexNavGraph unmounts this screen once
        // AuthRepository.state leaves LoggedIn), so assert completion on the repository's own
        // state flow rather than waiting on SettingsUiState for a signal that never comes.
        repo.state.test {
            val loggedIn = awaitItem() as AuthState.LoggedIn
            assertEquals(server.url("/").toString(), loggedIn.serverUrl)
            viewModel.signOut()
            // Multi-server: signing out only clears this server's session -- it stays configured
            // (still shows in the server list) rather than being fully forgotten, mirroring how a
            // 401 already demotes to LoggedOut without discarding the server URL.
            assertEquals(AuthState.LoggedOut(loggedIn.serverId, loggedIn.serverUrl), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `load reads the persisted expandThinkingByDefault preference`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))

        val viewModel = SettingsViewModel(repo, FakeChatPreferencesStore(expandThinkingByDefault = true), FakeCustomHeadersStore())

        viewModel.uiState.test {
            val loaded = awaitUntil { !it.isLoading }
            assertTrue(loaded.expandThinkingByDefault)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setExpandThinkingByDefault updates state immediately and persists to the store`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))
        val store = FakeChatPreferencesStore()
        val viewModel = SettingsViewModel(repo, store, FakeCustomHeadersStore())
        viewModel.uiState.test { awaitUntil { !it.isLoading }; cancelAndIgnoreRemainingEvents() }

        viewModel.uiState.test {
            viewModel.setExpandThinkingByDefault(true)
            val afterToggle = awaitUntil { it.expandThinkingByDefault }
            assertTrue(afterToggle.expandThinkingByDefault)
            cancelAndIgnoreRemainingEvents()
        }
        assertTrue(store.loadExpandThinkingByDefault())
    }

    @Test
    fun `load reads the persisted expandToolCallsByDefault preference`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))

        val viewModel = SettingsViewModel(repo, FakeChatPreferencesStore(expandToolCallsByDefault = true), FakeCustomHeadersStore())

        viewModel.uiState.test {
            val loaded = awaitUntil { !it.isLoading }
            assertTrue(loaded.expandToolCallsByDefault)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setExpandToolCallsByDefault updates state immediately and persists to the store`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))
        val store = FakeChatPreferencesStore()
        val viewModel = SettingsViewModel(repo, store, FakeCustomHeadersStore())
        viewModel.uiState.test { awaitUntil { !it.isLoading }; cancelAndIgnoreRemainingEvents() }

        viewModel.uiState.test {
            viewModel.setExpandToolCallsByDefault(true)
            val afterToggle = awaitUntil { it.expandToolCallsByDefault }
            assertTrue(afterToggle.expandToolCallsByDefault)
            cancelAndIgnoreRemainingEvents()
        }
        assertTrue(store.loadExpandToolCallsByDefault())
    }

    @Test
    fun `load reflects the saved custom header count`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))
        val headersStore = FakeCustomHeadersStore(
            listOf(CustomHttpHeader(name = "X-Api-Key", value = "secret"), CustomHttpHeader(name = "Authorization", value = "Bearer x")),
        )

        val viewModel = SettingsViewModel(repo, FakeChatPreferencesStore(), headersStore)

        viewModel.uiState.test {
            val loaded = awaitUntil { !it.isLoading }
            assertEquals(2, loaded.customHeaderCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `customHeaderCount is 0 when no headers are saved`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))

        val viewModel = SettingsViewModel(repo, FakeChatPreferencesStore(), FakeCustomHeadersStore())

        viewModel.uiState.test {
            val loaded = awaitUntil { !it.isLoading }
            assertEquals(0, loaded.customHeaderCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `load reads the persisted header logo color`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))

        val viewModel = SettingsViewModel(
            repo,
            FakeChatPreferencesStore(),
            FakeCustomHeadersStore(),
            appearancePreferencesStore = FakeAppearancePreferencesStore(HeaderLogoColor.BLUE),
        )

        viewModel.uiState.test {
            val loaded = awaitUntil { !it.isLoading }
            assertEquals(HeaderLogoColor.BLUE, loaded.headerLogoColor)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `headerLogoColor defaults to DEFAULT when nothing is saved`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))

        val viewModel = SettingsViewModel(repo, FakeChatPreferencesStore(), FakeCustomHeadersStore())

        viewModel.uiState.test {
            val loaded = awaitUntil { !it.isLoading }
            assertEquals(HeaderLogoColor.DEFAULT, loaded.headerLogoColor)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setHeaderLogoColor updates state immediately and persists to the store`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))
        val store = FakeAppearancePreferencesStore()
        val viewModel = SettingsViewModel(
            repo,
            FakeChatPreferencesStore(),
            FakeCustomHeadersStore(),
            appearancePreferencesStore = store,
        )
        viewModel.uiState.test { awaitUntil { !it.isLoading }; cancelAndIgnoreRemainingEvents() }

        viewModel.uiState.test {
            viewModel.setHeaderLogoColor(HeaderLogoColor.PURPLE)
            val afterChange = awaitUntil { it.headerLogoColor == HeaderLogoColor.PURPLE }
            assertEquals(HeaderLogoColor.PURPLE, afterChange.headerLogoColor)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(HeaderLogoColor.PURPLE, store.loadHeaderLogoColor())
    }

    @Test
    fun `load reads the persisted notificationsEnabled preference`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))

        val viewModel = SettingsViewModel(repo, FakeChatPreferencesStore(notificationsEnabled = true), FakeCustomHeadersStore())

        viewModel.uiState.test {
            val loaded = awaitUntil { !it.isLoading }
            assertTrue(loaded.notificationsEnabled)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setNotificationsEnabled updates state immediately and persists to the store`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))
        val store = FakeChatPreferencesStore()
        val viewModel = SettingsViewModel(repo, store, FakeCustomHeadersStore())
        viewModel.uiState.test { awaitUntil { !it.isLoading }; cancelAndIgnoreRemainingEvents() }

        viewModel.uiState.test {
            viewModel.setNotificationsEnabled(true)
            val afterToggle = awaitUntil { it.notificationsEnabled }
            assertTrue(afterToggle.notificationsEnabled)
            cancelAndIgnoreRemainingEvents()
        }
        assertTrue(store.loadNotificationsEnabled())
    }

    @Test
    fun `notificationsEnabled defaults to false`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))

        val viewModel = SettingsViewModel(repo, FakeChatPreferencesStore(), FakeCustomHeadersStore())

        viewModel.uiState.test {
            val loaded = awaitUntil { !it.isLoading }
            assertFalse(loaded.notificationsEnabled)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setNotificationsEnabled invokes the onNotificationsChanged callback`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))
        var callbackValue: Boolean? = null
        val viewModel = SettingsViewModel(repo, FakeChatPreferencesStore(), FakeCustomHeadersStore())
        viewModel.onNotificationsChanged = { callbackValue = it }
        viewModel.uiState.test { awaitUntil { !it.isLoading }; cancelAndIgnoreRemainingEvents() }

        viewModel.setNotificationsEnabled(true)
        assertEquals(true, callbackValue)

        viewModel.setNotificationsEnabled(false)
        assertEquals(false, callbackValue)
    }

    @Test
    fun `appIconVariant defaults to SYSTEM when nothing is saved`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))

        val viewModel = SettingsViewModel(repo, FakeChatPreferencesStore(), FakeCustomHeadersStore())

        viewModel.uiState.test {
            val loaded = awaitUntil { !it.isLoading }
            assertEquals(AppIconVariant.SYSTEM, loaded.appIconVariant)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setAppIconVariant updates state immediately, persists, and applies the switcher`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))
        val store = FakeAppearancePreferencesStore()
        val writer = FakeAppIconAliasWriter()
        val switcher = AppIconSwitcher(writer, isDarkModeProvider = { false })
        val viewModel = SettingsViewModel(
            repo,
            FakeChatPreferencesStore(),
            FakeCustomHeadersStore(),
            appearancePreferencesStore = store,
            appIconSwitcher = switcher,
        )
        viewModel.uiState.test { awaitUntil { !it.isLoading }; cancelAndIgnoreRemainingEvents() }

        viewModel.uiState.test {
            viewModel.setAppIconVariant(AppIconVariant.DARK)
            val afterChange = awaitUntil { it.appIconVariant == AppIconVariant.DARK }
            assertEquals(AppIconVariant.DARK, afterChange.appIconVariant)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(AppIconVariant.DARK, store.loadAppIconVariant())
        assertEquals(true, writer.enabledState[ConcreteAppIcon.DARK])
        assertEquals(false, writer.enabledState[ConcreteAppIcon.LIGHT] ?: false)
    }

    @Test
    fun `themeStyle and themeMode default to AURORA and SYSTEM when nothing is saved`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))

        val viewModel = SettingsViewModel(repo, FakeChatPreferencesStore(), FakeCustomHeadersStore())

        viewModel.uiState.test {
            val loaded = awaitUntil { !it.isLoading }
            assertEquals(HermexThemeStyle.AURORA, loaded.themeStyle)
            assertEquals(HermexThemeMode.SYSTEM, loaded.themeMode)
            assertFalse(loaded.terminalScanlines)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `load reads the persisted theme style, mode, and scanlines`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))

        val viewModel = SettingsViewModel(
            repo,
            FakeChatPreferencesStore(),
            FakeCustomHeadersStore(),
            appearancePreferencesStore = FakeAppearancePreferencesStore(
                initialThemeStyle = HermexThemeStyle.TERMINAL,
                initialThemeMode = HermexThemeMode.DARK,
                initialTerminalScanlines = true,
            ),
        )

        viewModel.uiState.test {
            val loaded = awaitUntil { !it.isLoading }
            assertEquals(HermexThemeStyle.TERMINAL, loaded.themeStyle)
            assertEquals(HermexThemeMode.DARK, loaded.themeMode)
            assertTrue(loaded.terminalScanlines)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setThemeStyle updates state immediately and persists to the store`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))
        val store = FakeAppearancePreferencesStore()
        val viewModel = SettingsViewModel(
            repo,
            FakeChatPreferencesStore(),
            FakeCustomHeadersStore(),
            appearancePreferencesStore = store,
        )
        viewModel.uiState.test { awaitUntil { !it.isLoading }; cancelAndIgnoreRemainingEvents() }

        viewModel.uiState.test {
            viewModel.setThemeStyle(HermexThemeStyle.TERMINAL)
            val afterChange = awaitUntil { it.themeStyle == HermexThemeStyle.TERMINAL }
            assertEquals(HermexThemeStyle.TERMINAL, afterChange.themeStyle)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(HermexThemeStyle.TERMINAL, store.loadThemeStyle())
    }

    @Test
    fun `setThemeMode updates state immediately and persists to the store`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))
        val store = FakeAppearancePreferencesStore()
        val viewModel = SettingsViewModel(
            repo,
            FakeChatPreferencesStore(),
            FakeCustomHeadersStore(),
            appearancePreferencesStore = store,
        )
        viewModel.uiState.test { awaitUntil { !it.isLoading }; cancelAndIgnoreRemainingEvents() }

        viewModel.uiState.test {
            viewModel.setThemeMode(HermexThemeMode.DARK)
            val afterChange = awaitUntil { it.themeMode == HermexThemeMode.DARK }
            assertEquals(HermexThemeMode.DARK, afterChange.themeMode)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(HermexThemeMode.DARK, store.loadThemeMode())
    }

    @Test
    fun `setTerminalScanlines updates state immediately and persists to the store`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))
        val store = FakeAppearancePreferencesStore()
        val viewModel = SettingsViewModel(
            repo,
            FakeChatPreferencesStore(),
            FakeCustomHeadersStore(),
            appearancePreferencesStore = store,
        )
        viewModel.uiState.test { awaitUntil { !it.isLoading }; cancelAndIgnoreRemainingEvents() }

        viewModel.uiState.test {
            viewModel.setTerminalScanlines(true)
            val afterChange = awaitUntil { it.terminalScanlines }
            assertTrue(afterChange.terminalScanlines)
            cancelAndIgnoreRemainingEvents()
        }
        assertTrue(store.loadTerminalScanlines())
    }
    @Test
    fun `font size and fullscreen changes reach appearance storage`() = runTest {
        val repo = loggedInRepository()
        server.enqueue(MockResponse().setBody("""{"version":"v0.51.766"}"""))
        server.enqueue(MockResponse().setBody("""{"default_model":"gpt-5.5"}"""))
        val store = FakeAppearancePreferencesStore()
        val viewModel = SettingsViewModel(repo, FakeChatPreferencesStore(), FakeCustomHeadersStore(),
            appearancePreferencesStore = store)
        val expected = HermexTypographySettings(HermexFont.PLEX_SERIF, HermexFontSize.LARGE)
        viewModel.uiState.test {
            awaitUntil { !it.isLoading }
            assertFalse(viewModel.uiState.value.hideStatusBar)
            viewModel.setHideStatusBar(true)
            viewModel.setFont(HermexFont.PLEX_SERIF)
            viewModel.setFontSize(HermexFontSize.LARGE)
            assertEquals(expected, awaitUntil { it.typography.size == HermexFontSize.LARGE }.typography)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(expected, store.storedTypography)
        assertTrue(store.storedHideStatusBar)
    }
}

private class FakeAppIconAliasWriter : AppIconAliasWriter {
    val enabledState = mutableMapOf<ConcreteAppIcon, Boolean>()

    override fun setEnabled(alias: ConcreteAppIcon, enabled: Boolean) {
        enabledState[alias] = enabled
    }
}
