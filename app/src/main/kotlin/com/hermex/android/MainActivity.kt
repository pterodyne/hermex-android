package com.hermex.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.graphics.luminance
import com.hermex.android.core.storage.DataStoreAppearancePreferencesStore
import com.hermex.android.core.storage.HermexThemeSettings
import com.hermex.android.navigation.HermexNavGraph
import com.hermex.android.navigation.HermexIntentDestination
import com.hermex.android.navigation.hermexDestination
import com.hermex.android.ui.theme.HermexTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val externalIntentDestination = MutableStateFlow<HermexIntentDestination?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        externalIntentDestination.value = intent?.hermexDestination()
        enableEdgeToEdge()
        val appContainer = (application as HermexApplication).appContainer
        setContent {
            // Reactive so a theme change made on the Settings screen re-themes the whole app
            // (including this shell) without a process restart. Defaults apply only until the
            // first DataStore emission, which is a local read (milliseconds).
            val themeStore = remember { DataStoreAppearancePreferencesStore(appContainer.context) }
            val themeSettings by themeStore.observeThemeSettings()
                .collectAsStateWithLifecycle(initialValue = HermexThemeSettings())
            HermexTheme(
                style = themeSettings.style,
                themeMode = themeSettings.mode,
                scanlines = themeSettings.scanlines,
                phosphorGlow = themeSettings.phosphorGlow,
                typographySettings = themeSettings.typography,
            ) {
                val lightBackground = MaterialTheme.colorScheme.background.luminance() > 0.5f
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = lightBackground
                        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        if (themeSettings.hideStatusBar) hide(WindowInsetsCompat.Type.statusBars())
                        else show(WindowInsetsCompat.Type.statusBars())
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Box(Modifier.fillMaxSize().statusBarsPadding()) {
                        HermexNavGraph(
                            appContainer = appContainer,
                            externalIntentDestination = externalIntentDestination,
                            onExternalIntentConsumed = { externalIntentDestination.value = null },
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as HermexApplication).appContainer.setAppInForeground(true)
    }

    override fun onStop() {
        super.onStop()
        (application as HermexApplication).appContainer.setAppInForeground(false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        externalIntentDestination.value = intent.hermexDestination()
    }
}
