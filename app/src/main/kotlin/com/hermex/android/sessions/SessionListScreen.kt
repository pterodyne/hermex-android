package com.hermex.android.sessions

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.foundation.layout.widthIn
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hermex.android.core.network.dto.SessionSummary
import com.hermex.android.core.notifications.HermexNotificationRoutes
import com.hermex.android.ui.theme.HermexErrorBanner
import com.hermex.android.ui.theme.HermexRadii
import com.hermex.android.ui.theme.HermexSpacing
import com.hermex.android.ui.theme.toComposeColor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.PopupPositionProvider

/**
 * Identifies one of the leading nav rows for selected-state highlighting in the wide-layout left
 * pane. Deliberately nav-graph-agnostic -- callers (e.g. HermexNavGraph) map their own route
 * constants onto this rather than this file knowing route strings.
 */
enum class SessionListNavItem { TASKS, SKILLS, MEMORY, INSIGHTS, PROFILES, PROJECTS }

/** Clears the floating New Chat button at the bottom of the list, independent of the
 * system navigation bar inset (added separately via `navigationBarsPadding()` where this is used). */
private val SessionListBottomControlsHeight = 96.dp

/**
 * The nav destinations that live above the session list are now accessed via a slide-out drawer
 * (hamburger menu), mirroring the Claude iOS app layout. The drawer contains nav items, recents,
 * and a New Chat button. The session list itself shows only chats grouped by date.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionListScreen(
    viewModel: SessionListViewModel,
    onOpenSession: (String) -> Unit,
    onOpenSkills: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    // Only meaningful in the wide-layout left pane, where this screen stays resident while the
    // right pane's route changes -- compact callers never pass these, so nothing here is ever
    // "selected" there, matching today's behavior exactly.
    selectedNavItem: SessionListNavItem? = null,
    selectedSessionId: String? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isSearchActive by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) searchFocusRequester.requestFocus()
    }

    Scaffold(
    modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    if (isSearchActive) {
                        TextField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::onSearchQueryChanged,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester),
                            placeholder = { Text("Search sessions") },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(percent = 50),
                            colors = TextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                            ),
                        )
                    } else {
                        // Minimal top bar: title only. Section navigation moved to the
                        // bottom toolbar below (the hamburger/drawer it opened is no longer
                        // reachable from home -- sub-screens keep theirs).
                        Text(
                            text = "Hermex",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = uiState.headerLogoColor.toComposeColor(),
                        )
                    }
                },
                actions = {
                    if (isSearchActive) {
                        IconButton(onClick = {
                            isSearchActive = false
                            viewModel.onSearchQueryChanged("")
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close search")
                        }
                    } else {
                        // Refresh removed: pull-to-refresh below covers it. Settings moved to
                        // the bottom toolbar. Search stays -- it has no other entry point.
                        IconButton(onClick = { isSearchActive = true }) {
                            Icon(Icons.Filled.Search, contentDescription = "Search sessions")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
            floatingActionButton = {
                // BoxWithConstraints reports the width Scaffold gives this slot (effectively the
                // screen width), so narrow devices fall back to an icon-only pill rather than
                // clipping or crowding a "New Chat" label.
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val useCompactFab = maxWidth < 360.dp
                    val onNewChat = { viewModel.createSession(onOpenSession) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        if (useCompactFab) {
                            FloatingActionButton(
                                onClick = onNewChat,
                                shape = RoundedCornerShape(HermexRadii.Dialog),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ) {
                                if (uiState.isCreatingSession) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                } else {
                                    Icon(Icons.Filled.Edit, contentDescription = "New chat")
                                }
                            }
                        } else {
                            ExtendedFloatingActionButton(
                                onClick = onNewChat,
                                shape = RoundedCornerShape(HermexRadii.Dialog),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                icon = {
                                    if (uiState.isCreatingSession) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    } else {
                                        Icon(Icons.Filled.Edit, contentDescription = null)
                                    }
                                },
                                text = { Text("New Chat", fontWeight = FontWeight.SemiBold) },
                            )
                        }
                    }
                }
            },
            bottomBar = {
                HermexBottomToolbar(
                    onNewChat = { viewModel.createSession(onOpenSession) },
                    onOpenTasks = onOpenTasks,
                    onOpenSkills = onOpenSkills,
                    onOpenMemory = onOpenMemory,
                    onOpenInsights = onOpenInsights,
                    onOpenProjects = onOpenProjects,
                    onOpenProfiles = onOpenProfiles,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier.navigationBarsPadding(),
                )
            },
        ) { innerPadding ->
            SessionListBody(
                viewModel = viewModel,
                onOpenSession = onOpenSession,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                selectedSessionId = selectedSessionId,
            )
        }
}

/**
 * The scrollable body of the session list screen (session list + status/error banners), extracted
 * from [SessionListScreen] so it can be reused as the persistent left-pane content once the
 * adaptive two-pane shell lands. Nav items now live in the slide-out drawer owned by
 * [SessionListScreen].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SessionListBody(
    viewModel: SessionListViewModel,
    onOpenSession: (String) -> Unit,
    modifier: Modifier = Modifier,
    selectedSessionId: String? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingRenameSession by remember { mutableStateOf<SessionSummary?>(null) }
    var pendingDeleteSession by remember { mutableStateOf<SessionSummary?>(null) }
    var pendingMoveSession by remember { mutableStateOf<SessionSummary?>(null) }

    pendingRenameSession?.let { session ->
        RenameSessionDialog(
            currentName = session.title ?: "",
            onConfirm = { newTitle ->
                session.sessionId?.let { viewModel.renameSession(it, newTitle) }
                pendingRenameSession = null
            },
            onDismiss = { pendingRenameSession = null },
        )
    }
    pendingDeleteSession?.let { session ->
        DeleteSessionDialog(
            sessionTitle = session.title ?: "this session",
            onConfirm = {
                session.sessionId?.let { viewModel.deleteSession(it) }
                pendingDeleteSession = null
            },
            onDismiss = { pendingDeleteSession = null },
        )
    }
    pendingMoveSession?.let { session ->
        MoveToProjectDialog(
            projects = uiState.projects,
            currentProjectId = session.projectId,
            onConfirm = { projectId ->
                session.sessionId?.let { viewModel.moveSessionToProject(it, projectId) }
                pendingMoveSession = null
            },
            onDismiss = { pendingMoveSession = null },
            isLoadingProjects = uiState.isLoadingProjects,
            projectsErrorMessage = uiState.projectsErrorMessage,
        )
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = viewModel::refresh,
        modifier = modifier,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
        ) {
            uiState.cacheStatusMessage?.let { message ->
                item(key = "cache-status-banner") {
                    Surface(
                        shape = RoundedCornerShape(HermexRadii.Accessory),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            item(key = "sessions-header") {
                Text(
                    text = "Sessions",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = HermexSpacing.LG, bottom = HermexSpacing.SM),
                )
            }
            when {
                uiState.isLoading -> item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                uiState.sessions.isEmpty() -> item(key = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.List,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("No sessions yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tap + to start one.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                uiState.groupedSessions.isEmpty() && (uiState.searchQuery.isBlank() || uiState.filteredSessions.isEmpty()) -> item(key = "no-search-matches") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("No matching sessions.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                else -> {
                    // Groups by day bucket without touching sort order: the server's
                    // existing ordering in filteredSessions is walked as-is, and a header
                    // is inserted only when the bucket changes from the previous row.
                    var previousBucket: String? = null
                    uiState.groupedSessions.forEach { group ->
                        val parent = group.parent
                        val bucket = (parent.lastMessageAt ?: parent.createdAt)?.let(::sessionDateBucket)
                        if (bucket != null && bucket != previousBucket) {
                            item(key = "date-header-$bucket-${parent.sessionId ?: parent.hashCode()}") {
                                Text(
                                    text = bucket,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                                )
                            }
                            previousBucket = bucket
                        }
                        item(key = parent.sessionId ?: parent.hashCode()) {
                            Box {
                                var showMenu by remember { mutableStateOf(false) }
                                SessionRow(
                                    session = parent,
                                    onClick = { parent.sessionId?.let(onOpenSession) },
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                        .combinedClickable(
                                            onClick = { parent.sessionId?.let(onOpenSession) },
                                            onLongClick = { showMenu = true },
                                        ),
                                    isSelected = parent.sessionId != null && parent.sessionId == selectedSessionId,
                                )
                                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Rename") },
                                        onClick = { showMenu = false; pendingRenameSession = parent },
                                        leadingIcon = { Icon(Icons.Filled.Edit, null) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Move to Project") },
                                        onClick = {
                                            showMenu = false
                                            pendingMoveSession = parent
                                            viewModel.loadProjects()
                                        },
                                        leadingIcon = { Icon(Icons.Filled.Folder, null) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share") },
                                        onClick = {
                                            showMenu = false
                                            parent.sessionId?.let { shareSession(context, it, parent.title ?: "Session") }
                                        },
                                        leadingIcon = { Icon(Icons.Filled.Share, null) },
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                        onClick = { showMenu = false; pendingDeleteSession = parent },
                                        leadingIcon = { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                    )
                                }
                            }
                        }
                        group.children.forEach { child ->
                            item(key = child.sessionId ?: child.hashCode()) {
                                SessionRow(
                                    session = child,
                                    onClick = { child.sessionId?.let(onOpenSession) },
                                    isNested = true,
                                    isSelected = child.sessionId != null && child.sessionId == selectedSessionId,
                                )
                            }
                        }
                    }
                }
            }
            item(key = "bottom-controls-clearance") {
                // The FAB (New Chat) floats over this list and isn't otherwise accounted for by
                // Scaffold's innerPadding, so the last session row would otherwise be permanently
                // stuck behind it. navigationBarsPadding() stacks the system nav bar inset on top
                // of that fixed clearance -- both compact and wide layouts draw edge-to-edge.
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(SessionListBottomControlsHeight),
                )
            }
        }

        uiState.errorMessage?.let { message ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                HermexErrorBanner(message = message, onRetry = { viewModel.load() })
            }
        }
    }
}

private fun shareSession(context: Context, sessionId: String, sessionTitle: String) {
    val uri = HermexNotificationRoutes.session(sessionId)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, uri)
        putExtra(Intent.EXTRA_SUBJECT, sessionTitle)
    }
    context.startActivity(Intent.createChooser(intent, "Share Session"))
}

/** Buckets a session's most-recent-activity timestamp into "TODAY" / "YESTERDAY" / a short date
 * string, purely for display grouping -- callers must not use this for sorting or filtering. */
private fun sessionDateBucket(epochSeconds: Double): String {
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochSecond(epochSeconds.toLong()).atZone(zone).toLocalDate()
    val today = LocalDate.now(zone)
    return when (date) {
        today -> "TODAY"
        today.minusDays(1) -> "YESTERDAY"
        else -> date.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
    }
}

/**
 * Home bottom toolbar: five icon buttons replacing the old top hamburger + drawer as the home
 * screen's navigation surface. Tapping an icon pops up that section's options *above* the icon
 * (there is no room below the bar); only one menu is open at a time, and tapping the open
 * icon's button again closes it.
 */
@Composable
private fun HermexBottomToolbar(
    onNewChat: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenSkills: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var openSection by remember { mutableStateOf<ToolbarSection?>(null) }
    fun select(action: () -> Unit): () -> Unit = {
        openSection = null
        action()
    }
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                ToolbarMenuButton(
                    section = ToolbarSection.CHAT,
                    icon = Icons.Filled.Forum,
                    openSection = openSection,
                    onToggle = { openSection = if (openSection == ToolbarSection.CHAT) null else ToolbarSection.CHAT },
                    onMenuDismiss = { openSection = null },
                    modifier = Modifier.weight(1f),
                    anchorAlignment = Alignment.Start,
                ) {
                    ToolbarMenuItem("New Chat", Icons.Filled.Edit, select(onNewChat))
                }
                ToolbarMenuButton(
                    section = ToolbarSection.TASKS,
                    icon = Icons.Filled.DateRange,
                    openSection = openSection,
                    onToggle = { openSection = if (openSection == ToolbarSection.TASKS) null else ToolbarSection.TASKS },
                    onMenuDismiss = { openSection = null },
                    modifier = Modifier.weight(1f),
                    anchorAlignment = Alignment.Start,
                ) {
                    ToolbarMenuItem("Tasks", Icons.Filled.DateRange, select(onOpenTasks))
                }
                ToolbarMenuButton(
                    section = ToolbarSection.TOOLS,
                    icon = Icons.Filled.Build,
                    openSection = openSection,
                    onToggle = { openSection = if (openSection == ToolbarSection.TOOLS) null else ToolbarSection.TOOLS },
                    onMenuDismiss = { openSection = null },
                    modifier = Modifier.weight(1f),
                    anchorAlignment = Alignment.Start,
                ) {
                    ToolbarMenuItem("Skills", Icons.Filled.Build, select(onOpenSkills))
                    ToolbarMenuItem("Memory", Icons.Filled.Face, select(onOpenMemory))
                    ToolbarMenuItem("Insights", Icons.Filled.Info, select(onOpenInsights))
                }
                ToolbarMenuButton(
                    section = ToolbarSection.WORKSPACES,
                    icon = Icons.Filled.Folder,
                    openSection = openSection,
                    onToggle = { openSection = if (openSection == ToolbarSection.WORKSPACES) null else ToolbarSection.WORKSPACES },
                    onMenuDismiss = { openSection = null },
                    modifier = Modifier.weight(1f),
                    anchorAlignment = Alignment.End,
                ) {
                    ToolbarMenuItem("Projects", Icons.AutoMirrored.Filled.List, select(onOpenProjects))
                    ToolbarMenuItem("Profiles", Icons.Filled.Person, select(onOpenProfiles))
                }
                ToolbarMenuButton(
                    section = ToolbarSection.SETTINGS,
                    icon = Icons.Filled.Settings,
                    openSection = openSection,
                    onToggle = { openSection = if (openSection == ToolbarSection.SETTINGS) null else ToolbarSection.SETTINGS },
                    onMenuDismiss = { openSection = null },
                    modifier = Modifier.weight(1f),
                    anchorAlignment = Alignment.End,
                ) {
                    ToolbarMenuItem("Settings", Icons.Filled.Settings, select(onOpenSettings))
                }
            }
        }
    }
}

private enum class ToolbarSection(val label: String) {
    CHAT("Chat"), TASKS("Tasks"), TOOLS("Tools"), WORKSPACES("Workspaces"), SETTINGS("Settings"),
}

@Composable
private fun ToolbarMenuButton(
    section: ToolbarSection,
    icon: ImageVector,
    openSection: ToolbarSection?,
    onToggle: () -> Unit,
    onMenuDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    // Left-anchored menus grow rightward (safe for the left/center icons); right-anchored
    // ones grow leftward (safe for the two rightmost icons, which would otherwise clip the
    // screen edge on a ~500dp-wide display).
    anchorAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    menuContent: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        IconButton(onClick = onToggle) {
            Icon(
                icon,
                contentDescription = section.label,
                tint = if (openSection == section) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (openSection == section) {
            val gapPx = with(LocalDensity.current) { 8.dp.roundToPx() }
            val positionProvider = remember(anchorAlignment, gapPx) {
                object : PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: IntRect,
                        windowSize: IntSize,
                        layoutDirection: LayoutDirection,
                        popupContentSize: IntSize,
                    ): IntOffset {
                        val x = anchorBounds.left + anchorAlignment.align(
                            popupContentSize.width, anchorBounds.width, layoutDirection,
                        )
                        val y = anchorBounds.top - popupContentSize.height - gapPx
                        return IntOffset(
                            x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
                            y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)),
                        )
                    }
                }
            }
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = onMenuDismiss,
                properties = PopupProperties(focusable = true),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 3.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(min = 160.dp)
                            .padding(vertical = 8.dp),
                    ) {
                        menuContent()
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolbarMenuItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.titleSmall)
    }
}