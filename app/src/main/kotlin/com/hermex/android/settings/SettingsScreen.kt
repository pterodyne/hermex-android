package com.hermex.android.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import com.hermex.android.ui.theme.LocalHermexDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import coil3.compose.AsyncImage
import com.hermex.android.BuildConfig
import com.hermex.android.PRIVACY_POLICY_URL
import com.hermex.android.R
import com.hermex.android.core.storage.AppIconVariant
import com.hermex.android.core.storage.HeaderLogoColor
import com.hermex.android.core.storage.HermexFont
import com.hermex.android.core.storage.HermexFontSize
import com.hermex.android.core.storage.HermexThemeMode
import com.hermex.android.core.storage.HermexThemeStyle
import com.hermex.android.ui.theme.HermexReadableContent
import com.hermex.android.ui.theme.HermexRadii
import com.hermex.android.ui.theme.HermexThemes
import com.hermex.android.navigation.LocalHermexDrawerOpener
import com.hermex.android.ui.theme.toComposeColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenDefaultModel: () -> Unit,
    onOpenCustomHeaders: () -> Unit,
    onOpenServers: () -> Unit,
    modifier: Modifier = Modifier,
    // True only in the wide-layout right pane, where the persistent left pane already shows
    // "Settings" is the open section -- the top bar's own literal title adds nothing there, so
    // it's dropped rather than shown redundantly. The back button stays exactly as it is either way.
    isPaneMode: Boolean = false,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // There's no in-app back arrow here (the top bar's nav icon opens the drawer instead, see
    // below) -- system/gesture back is the only way out, so it must go through [onBack] itself
    // rather than falling through to NavHost's default pop, or the refresh signals onBack sets
    // (e.g. refreshHeaderLogoColor, refreshShowSubagentSessions) never fire.
    BackHandler(onBack = onBack)
    val openDrawer = LocalHermexDrawerOpener.current
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showAppIconPicker by remember { mutableStateOf(false) }
    var showInitialsDialog by remember { mutableStateOf(false) }
    var showNotificationEducation by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showThemeModePicker by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                viewModel.setNotificationsEnabled(true)
            } else {
                viewModel.setNotificationsEnabled(false)
                showNotificationEducation = true
            }
        },
    )

    if (showNotificationEducation) {
        AlertDialog(
            onDismissRequest = { showNotificationEducation = false },
            shape = RoundedCornerShape(HermexRadii.Dialog),
            title = { Text("Notifications") },
            text = {
                Text("Notifications are disabled. Enable them in Settings → Apps → Hermex → Notifications.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showNotificationEducation = false
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:${BuildConfig.APPLICATION_ID}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        // If the settings intent fails, just dismiss
                    }
                }) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotificationEducation = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showColorPicker) {
        HeaderLogoColorDialog(
            selected = uiState.headerLogoColor,
            onSelect = {
                viewModel.setHeaderLogoColor(it)
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false },
        )
    }

    if (showInitialsDialog) {
        var draftInitials by remember { mutableStateOf(uiState.userInitials) }
        AlertDialog(
            onDismissRequest = { showInitialsDialog = false },
            shape = RoundedCornerShape(HermexRadii.Dialog),
            title = { Text("Set initials") },
            text = {
                TextField(
                    value = draftInitials,
                    onValueChange = { if (it.length <= 4) draftInitials = it.uppercase() },
                    singleLine = true,
                    label = { Text("Initials (max 4 chars)") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showInitialsDialog = false
                    viewModel.setUserInitials(draftInitials)
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showInitialsDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showAppIconPicker) {
        AppIconVariantDialog(
            selected = uiState.appIconVariant,
            onSelect = {
                viewModel.setAppIconVariant(it)
                showAppIconPicker = false
            },
            onDismiss = { showAppIconPicker = false },
        )
    }

    var showFontPicker by remember { mutableStateOf(false) }
    var showFontSizePicker by remember { mutableStateOf(false) }
    if (showFontPicker) {
        TypographyPicker("Font", HermexFont.entries, uiState.typography.font, { it.displayName },
            onSelect = { viewModel.setFont(it); showFontPicker = false },
            onDismiss = { showFontPicker = false })
    }
    if (showFontSizePicker) {
        TypographyPicker("Font size", HermexFontSize.entries, uiState.typography.size, { it.displayName },
            onSelect = { viewModel.setFontSize(it); showFontSizePicker = false },
            onDismiss = { showFontSizePicker = false })
    }

    if (showThemePicker) {
        ThemeStyleDialog(
            selected = uiState.themeStyle,
            onSelect = {
                viewModel.setThemeStyle(it)
                showThemePicker = false
            },
            onDismiss = { showThemePicker = false },
        )
    }

    if (showThemeModePicker) {
        ThemeModeDialog(
            selected = uiState.themeMode,
            onSelect = {
                viewModel.setThemeMode(it)
                showThemeModePicker = false
            },
            onDismiss = { showThemeModePicker = false },
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            shape = RoundedCornerShape(HermexRadii.Dialog),
            title = { Text("Sign out?") },
            text = { Text("Signs out of the active server and returns to onboarding.") },
            confirmButton = {
                TextButton(onClick = {
                    showSignOutConfirm = false
                    viewModel.signOut()
                }) {
                    Text("Sign Out", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") }
            },
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    if (!isPaneMode) {
                        Text(
                            "Settings",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { openDrawer() }) {
                        Icon(Icons.Filled.Menu, contentDescription = "Open menu")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
    ) { innerPadding ->
        HermexReadableContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                if (uiState.isLoading) {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                SectionLabel("Active Server")
                Card {
                    SettingsRow(
                        "Server",
                        uiState.activeServerName?.let { "$it — ${uiState.serverUrl}" } ?: (uiState.serverUrl ?: "--"),
                        onClick = onOpenServers,
                    )
                    SettingsRow("Status", if (uiState.serverUrl != null) "Connected" else "Not signed in")
                    SettingsRow("Default Model", uiState.defaultModel ?: "--", onClick = onOpenDefaultModel)
                    SettingsRow(
                        "Connection Headers",
                        if (uiState.customHeaderCount == 0) "None" else "${uiState.customHeaderCount} configured",
                        onClick = onOpenCustomHeaders,
                    )
                    SettingsRow("Version", uiState.serverVersion ?: "--", showDivider = false)
                }

                Spacer(Modifier.height(24.dp))
                SectionLabel("Chat")
                Card {
                    SettingsSwitchRow(
                        label = "Expand Thinking by Default",
                        description = "Thinking blocks start expanded instead of collapsed. Tapping a block still toggles it.",
                        checked = uiState.expandThinkingByDefault,
                        onCheckedChange = viewModel::setExpandThinkingByDefault,
                    )
                    SettingsSwitchRow(
                        label = "Expand Tool Calls by Default",
                        description = "Tool call blocks start expanded instead of collapsed. Tapping a block still toggles it.",
                        checked = uiState.expandToolCallsByDefault,
                        onCheckedChange = viewModel::setExpandToolCallsByDefault,
                        showDivider = false,
                    )
                }

                Spacer(Modifier.height(24.dp))
                SectionLabel("Notifications")
                Card {
                    SettingsSwitchRow(
                        label = "Response completion notifications",
                        description = "Notify me when a response finishes while Hermex is in the background.",
                        checked = uiState.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val permission = Manifest.permission.POST_NOTIFICATIONS
                                    if (androidx.core.content.ContextCompat.checkSelfPermission(context, permission)
                                        == android.content.pm.PackageManager.PERMISSION_GRANTED
                                    ) {
                                        viewModel.setNotificationsEnabled(true)
                                    } else {
                                        notificationPermissionLauncher.launch(permission)
                                    }
                                } else {
                                    viewModel.setNotificationsEnabled(true)
                                }
                            } else {
                                viewModel.setNotificationsEnabled(false)
                            }
                        },
                        showDivider = false,
                    )
                }

                Spacer(Modifier.height(24.dp))
                SectionLabel("Session List")
                Card {
                    SettingsSwitchRow(
                        label = "Subagent Sessions",
                        description = "Show sessions created by subagents in the session list.",
                        checked = uiState.showSubagentSessions,
                        onCheckedChange = viewModel::setShowSubagentSessions,
                        showDivider = false,
                    )
                }

                Spacer(Modifier.height(24.dp))
                SectionLabel("Appearance")
                Card {
                    SettingsRow(
                        "Theme",
                        uiState.themeStyle.displayName,
                        onClick = { showThemePicker = true },
                    )
                    if (uiState.themeStyle.isTerminal) {
                        ListItem(
                            headlineContent = { Text("Theme Mode") },
                            supportingContent = { Text("Terminal themes always use a black background") },
                        )
                    } else {
                        SettingsRow("Theme Mode", uiState.themeMode.displayName, onClick = { showThemeModePicker = true })
                    }
                    SettingsSwitchRow(
                        label = "Fullscreen",
                        description = "Hide the phone’s status bar. Swipe from the top to show it briefly.",
                        checked = uiState.hideStatusBar,
                        onCheckedChange = viewModel::setHideStatusBar,
                    )
                    SettingsRow("Font", uiState.typography.font.displayName, onClick = { showFontPicker = true })
                    SettingsRow("Font size", uiState.typography.size.displayName, onClick = { showFontSizePicker = true })
                    if (uiState.themeStyle.isTerminal) {
                        SettingsSwitchRow(
                            label = "Terminal Scanlines",
                            description = "Faint CRT interlacing over the Terminal theme.",
                            checked = uiState.terminalScanlines,
                            onCheckedChange = viewModel::setTerminalScanlines,
                        )
                        SettingsSwitchRow(
                            label = "Phosphor Glow",
                            description = "A soft halo around terminal text.",
                            checked = uiState.phosphorGlow,
                            onCheckedChange = viewModel::setPhosphorGlow,
                        )
                    }
                    SettingsRow(
                        "Header Logo Accent",
                        uiState.headerLogoColor.displayName,
                        onClick = { showColorPicker = true },
                    )
                    ListItem(
                        headlineContent = { Text("User Name") },
                        supportingContent = { Text(uiState.userInitials) },
                        trailingContent = {
                            TextButton(onClick = { showInitialsDialog = true }) { Text("Edit") }
                        },
                    )
                    SettingsDivider()
                    SettingsRow(
                        "App Icon",
                        uiState.appIconVariant.displayName,
                        onClick = { showAppIconPicker = true },
                        showDivider = false,
                    )
                }

                Spacer(Modifier.height(24.dp))
                SectionLabel("App")
                Card {
                    SettingsRow("Version", BuildConfig.VERSION_NAME)
                    SettingsRow("Build", BuildConfig.VERSION_CODE.toString())
                    SettingsRow(
                        "Privacy Policy",
                        "View online",
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL)),
                                )
                            }
                        },
                    )
                    SettingsRow(
                        "Copy Diagnostics",
                        "Version, server, headers",
                        onClick = { viewModel.copyDiagnostics(context) },
                        showDivider = false,
                    )
                }

                Spacer(Modifier.height(24.dp))
                SectionLabel("Account")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(HermexRadii.SettingsCard))
                        .padding(16.dp),
                ) {
                    Text(
                        "Signs out of the active server and returns to onboarding.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { showSignOutConfirm = true },
                        enabled = !uiState.isSigningOut,
                        shape = RoundedCornerShape(HermexRadii.Cell),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (uiState.isSigningOut) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Sign Out of This Server")
                        }
                    }
                }

                uiState.errorMessage?.let { message ->
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(HermexRadii.Accessory),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(HermexRadii.SettingsCard))
            .padding(horizontal = 16.dp),
    ) {
        content()
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
}

@Composable
private fun SettingsRow(label: String, value: String, showDivider: Boolean = true, onClick: (() -> Unit)? = null) {
    Column {
        Column(
            modifier = Modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(vertical = 14.dp),
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
        if (showDivider) {
            SettingsDivider()
        }
    }
}

@Composable
private fun HeaderLogoColorDialog(
    selected: HeaderLogoColor,
    onSelect: (HeaderLogoColor) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(HermexRadii.Dialog),
        title = { Text("Header Logo Color") },
        text = {
            Column {
                HeaderLogoColor.entries.forEach { color ->
                    ListItem(
                        modifier = Modifier.clickable { onSelect(color) },
                        leadingContent = {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .background(color.toComposeColor(), CircleShape),
                            )
                        },
                        headlineContent = { Text(color.displayName) },
                        trailingContent = {
                            if (color == selected) {
                                Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun AppIconVariantDialog(
    selected: AppIconVariant,
    onSelect: (AppIconVariant) -> Unit,
    onDismiss: () -> Unit,
) {
    val isDarkTheme = LocalHermexDarkTheme.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(HermexRadii.Dialog),
        title = { Text("App Icon") },
        text = {
            Column {
                AppIconVariant.entries.forEach { variant ->
                    ListItem(
                        modifier = Modifier.clickable { onSelect(variant) },
                        leadingContent = {
                            // painterResource() only supports VectorDrawable and rasterized
                            // (PNG/JPG/WEBP) resources -- it throws IllegalArgumentException on
                            // an <adaptive-icon> mipmap (our ic_launcher_* resources, once
                            // mipmap-anydpi-v26 was added). AsyncImage's Coil-backed pipeline
                            // loads AdaptiveIconDrawable correctly, same as the OS launcher does.
                            AsyncImage(
                                model = variant.previewMipmapRes(isDarkTheme),
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                            )
                        },
                        headlineContent = { Text(variant.displayName) },
                        supportingContent = { Text(variant.description) },
                        trailingContent = {
                            if (variant == selected) {
                                Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

/** SYSTEM has no launcher icon of its own (see [AppIconVariant]) -- shown here as whichever of
 * Light/Dark it currently resolves to, matching [com.hermex.android.core.appicon.AppIconResolver]. */
private fun AppIconVariant.previewMipmapRes(isDarkTheme: Boolean): Int = when (this) {
    AppIconVariant.SYSTEM -> if (isDarkTheme) R.mipmap.ic_launcher_dark else R.mipmap.ic_launcher_light
    AppIconVariant.LIGHT -> R.mipmap.ic_launcher_light
    AppIconVariant.DARK -> R.mipmap.ic_launcher_dark
    AppIconVariant.DISCO -> R.mipmap.ic_launcher_disco
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showDivider: Boolean = true,
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
        if (showDivider) {
            SettingsDivider()
        }
    }
}

/** Swatch preview for a theme style: its dark scheme's background with the accent color's
 * "Aa", so the phosphor look is visible at a glance without rendering a full screen. */
@Composable
private fun ThemeStyleDialog(
    selected: HermexThemeStyle,
    onSelect: (HermexThemeStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(HermexRadii.Dialog),
        title = { Text("Theme") },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                HermexThemeStyle.entries.forEach { style ->
                    val def = HermexThemes.getValue(style)
                    ListItem(
                        modifier = Modifier.clickable { onSelect(style) },
                        leadingContent = {
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(def.dark.background),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "Aa",
                                    color = def.dark.primary,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        },
                        headlineContent = { Text(style.displayName) },
                        supportingContent = { Text(themeStyleDescription(style)) },
                        trailingContent = {
                            if (style == selected) {
                                Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

private fun themeStyleDescription(style: HermexThemeStyle): String = when (style) {
    HermexThemeStyle.AURORA -> "Indigo with mint accents."
    HermexThemeStyle.EMBER -> "Copper and warm terracotta."
    HermexThemeStyle.GLACIER -> "Ice blue and deep slate."
    HermexThemeStyle.CLASSIC -> "Gold accent, standard light and dark."
    HermexThemeStyle.TERMINAL_AMBER -> "Warm amber phosphor and monospace type."
    HermexThemeStyle.TERMINAL_WHITE -> "Cool white phosphor and monospace type."
    HermexThemeStyle.TERMINAL -> "Phosphor green on black, monospace type."
}

@Composable
private fun ThemeModeDialog(
    selected: HermexThemeMode,
    onSelect: (HermexThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(HermexRadii.Dialog),
        title = { Text("Theme Mode") },
        text = {
            Column {
                HermexThemeMode.entries.forEach { mode ->
                    ListItem(
                        modifier = Modifier.clickable { onSelect(mode) },
                        headlineContent = { Text(mode.displayName) },
                        supportingContent = { Text(themeModeDescription(mode)) },
                        trailingContent = {
                            if (mode == selected) {
                                Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

private fun themeModeDescription(mode: HermexThemeMode): String = when (mode) {
    HermexThemeMode.SYSTEM -> "Follow the system dark mode setting."
    HermexThemeMode.LIGHT -> "Always the light variant."
    HermexThemeMode.DARK -> "Always the dark variant."
}

@Composable
private fun <T> TypographyPicker(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                options.forEach { option ->
                    ListItem(
                        headlineContent = { Text(label(option)) },
                        modifier = Modifier.clickable { onSelect(option) },
                        trailingContent = {
                            if (option == selected) Icon(Icons.Filled.Check, contentDescription = "Selected")
                        },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
