package com.shiftout.a11ytv.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.tv.material3.LocalContentColor
import com.shiftout.a11ytv.ui.components.ChunkySurface
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.shiftout.a11ytv.data.AppAction
import com.shiftout.a11ytv.data.AppsDirection
import com.shiftout.a11ytv.data.ClockSide
import com.shiftout.a11ytv.data.DisplayApp
import com.shiftout.a11ytv.data.InfoSection
import com.shiftout.a11ytv.data.LauncherSettings
import com.shiftout.a11ytv.data.MenuEntry
import com.shiftout.a11ytv.data.NetworkStatus
import com.shiftout.a11ytv.data.ResolvedGroup
import com.shiftout.a11ytv.notifications.TvNotification
import com.shiftout.a11ytv.ui.components.ConfirmDialog
import com.shiftout.a11ytv.ui.components.NameDialog
import kotlinx.coroutines.delay


/** Everything the home screen can ask for. Built by the app from the ViewModel. */
class HomeActions(
    val launch: (DisplayApp) -> Unit,
    val perform: (AppAction, DisplayApp) -> Unit,
    val openTvSettings: () -> Unit,
    val openLauncherSettings: () -> Unit,
    val moveApp: (key: String, delta: Int) -> Int?,
    val moveToGroup: (key: String, groupId: String) -> Unit,
    val createGroupAndMove: (key: String, name: String) -> Unit,
    val rename: (DisplayApp, String?) -> Unit,
    val announce: (String) -> Unit,
    val statusShown: () -> Unit,
    val tileFocused: (String) -> Unit,
    val toggleGroup: (String) -> Unit,
    val openNotification: (TvNotification) -> Unit,
    val dismissNotification: (TvNotification) -> Unit,
    val dismissAllNotifications: () -> Unit,
    val toggleInfoSection: (InfoSection) -> Unit,
    val openNetworkSettings: () -> Unit,
    val openVpnSettings: () -> Unit,
)

@Composable
fun HomeScreen(
    groups: List<ResolvedGroup>,
    loading: Boolean,
    settings: LauncherSettings,
    network: NetworkStatus?,
    status: String?,
    menu: List<MenuEntry>,
    collapsed: Set<String>,
    notifications: List<TvNotification>,
    notificationAccess: Boolean,
    infoExpanded: Set<InfoSection>,
    listState: LazyListState,
    initialFocusKey: String?,
    actions: HomeActions,
) {
    val p = settings.palette

    fun isCollapsed(g: ResolvedGroup) = g.group.canCollapse && g.group.id in collapsed

    // ---- Focus: land on the last app you were on (or the first one showing), and follow an
    // app after it changes group. If every group is collapsed, land on the first heading.
    val visibleApps = groups.filterNot(::isCollapsed).flatMap { it.apps }
    val targetKey = initialFocusKey?.takeIf { k -> visibleApps.any { it.key == k } }
        ?: visibleApps.firstOrNull()?.key
        ?: groups.firstOrNull { it.apps.isNotEmpty() && it.group.showName }?.let { "h:${it.group.id}" }
    var initialFocusDone by remember { mutableStateOf(false) }
    var pendingFocusKey by remember { mutableStateOf<String?>(null) }
    val focusKey = if (!initialFocusDone) targetKey else pendingFocusKey

    // ---- Move mode and dialogs
    var movingKey by remember { mutableStateOf<String?>(null) }
    var menuFor by remember { mutableStateOf<DisplayApp?>(null) }
    var renameFor by remember { mutableStateOf<DisplayApp?>(null) }
    var pickGroupFor by remember { mutableStateOf<DisplayApp?>(null) }
    var newGroupFor by remember { mutableStateOf<DisplayApp?>(null) }
    var clearDataFor by remember { mutableStateOf<DisplayApp?>(null) }
    var notificationOptionsFor by remember { mutableStateOf<TvNotification?>(null) }
    var showAllNotifications by remember { mutableStateOf(false) }
    var stripMenu by remember { mutableStateOf<StripMenu?>(null) }

    // Show apps by the name A11yTV uses (including renames) in notifications too.
    val labelByPackage = remember(groups) {
        groups.flatMap { it.apps }.associate { it.app.packageName to it.label }
    }
    val notificationsUi = NotificationsUi(
        show = settings.showNotifications,
        accessGranted = notificationAccess,
        items = notifications,
        labelFor = { n -> labelByPackage[n.packageName] ?: n.appLabel },
        onOpen = actions.openNotification,
        onOptions = { notificationOptionsFor = it },
        onDismiss = actions.dismissNotification,
        onShowAll = { showAllNotifications = true },
    )
    val infoUi = InfoPanelUi(
        network = network,
        notifications = notificationsUi,
        expanded = infoExpanded,
        onToggle = actions.toggleInfoSection,
        onOpenTvSettings = actions.openTvSettings,
        onOpenLauncherSettings = actions.openLauncherSettings,
        onOpenNetworkSettings = actions.openNetworkSettings,
        onOpenVpnSettings = actions.openVpnSettings,
        onOpenMenu = { menu ->
            if (menu == StripMenu.NOTIFICATIONS) {
                showAllNotifications = true
            } else {
                stripMenu = menu
            }
        },
    )

    // Back drops the app where it is, same as OK.
    BackHandler(enabled = movingKey != null) { movingKey = null }

    val appItem: AppItem = { app, index, count, spec ->
        HomeAppItem(
            app = app,
            index = index,
            count = count,
            spec = spec,
            moving = movingKey == app.key,
            requestFocus = focusKey == app.key,
            onFocusTaken = {
                initialFocusDone = true
                pendingFocusKey = null
            },
            onFocused = { actions.tileFocused(app.key) },
            onClick = { actions.launch(app) },
            onLongClick = { menuFor = app },
            onMove = { delta ->
                val newIndex = actions.moveApp(app.key, delta)
                // In a grid, moving past the end of a row puts the app in a different row,
                // which is a new tile on screen. Point focus back at it.
                if (movingKey == app.key) pendingFocusKey = app.key
                // Outside Move mode (TalkBack actions), say where it went.
                if (movingKey != app.key && newIndex != null) {
                    actions.announce("${app.label} moved to ${newIndex + 1} of $count.")
                }
            },
            onDrop = { movingKey = null },
        )
    }

    val groupHeader: GroupHeaderItem = { g, first ->
        GroupHeader(
            name = g.group.name,
            count = g.apps.size,
            collapsed = isCollapsed(g),
            settings = settings,
            first = first,
            requestFocus = focusKey == "h:${g.group.id}",
            onFocusTaken = {
                initialFocusDone = true
                pendingFocusKey = null
            },
            onToggle = { actions.toggleGroup(g.group.id) },
        )
    }

    Box(Modifier.fillMaxSize().background(p.background)) {
        Column(
            Modifier
                .fillMaxSize()
                // Roughly the TV overscan-safe area (5% of 960x540dp).
                .padding(horizontal = 48.dp, vertical = 27.dp)
        ) {
            if (settings.clockSide.isSide) {
                SideLayout(groups, loading, settings, infoUi, collapsed, listState, appItem, groupHeader)
            } else {
                StackedLayout(groups, loading, settings, infoUi, collapsed, listState, appItem, groupHeader)
            }
        }

        if (status != null) {
            LaunchedEffect(status) {
                delay(6_000)
                actions.statusShown()
            }
            val shape = RoundedCornerShape(12.dp)
            Text(
                text = status,
                color = p.onTile,
                fontSize = settings.textSize.body,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 27.dp, start = 48.dp, end = 48.dp)
                    .background(p.tile, shape)
                    .border(2.dp, p.tileOutline, shape)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }

    // ---- Dialogs
    menuFor?.let { app ->
        AppMenuDialog(
            app = app,
            entries = menu,
            onAction = { action ->
                menuFor = null
                when (action) {
                    AppAction.RENAME -> renameFor = app
                    AppAction.MOVE -> movingKey = app.key
                    AppAction.MOVE_TO_GROUP -> pickGroupFor = app
                    // A11yTV app actions skips the system's own confirmation, so ask here.
                    AppAction.CLEAR_DATA -> clearDataFor = app
                    else -> actions.perform(action, app)
                }
            },
            onDismiss = { menuFor = null },
        )
    }
    renameFor?.let { app ->
        val custom = app.label != app.app.label
        NameDialog(
            title = "Rename",
            initial = app.label,
            onSave = { actions.rename(app, it); renameFor = null },
            onDismiss = { renameFor = null },
            resetLabel = if (custom) "Use original name: ${app.app.label}" else null,
            onReset = { actions.rename(app, null); renameFor = null },
        )
    }
    pickGroupFor?.let { app ->
        GroupPickerDialog(
            app = app,
            groups = groups,
            onPick = { id ->
                actions.moveToGroup(app.key, id)
                pendingFocusKey = app.key
                pickGroupFor = null
            },
            onNewGroup = { pickGroupFor = null; newGroupFor = app },
            onDismiss = { pickGroupFor = null },
        )
    }
    clearDataFor?.let { app ->
        ConfirmDialog(
            title = "Clear data for ${app.label}?",
            message = "This deletes everything ${app.label} has saved on the TV, including sign-ins, settings and downloads.",
            confirmLabel = "Clear data",
            onConfirm = { clearDataFor = null; actions.perform(AppAction.CLEAR_DATA, app) },
            onDismiss = { clearDataFor = null },
        )
    }
    if (showAllNotifications) {
        AllNotificationsDialog(
            ui = notificationsUi.copyClosingAll { showAllNotifications = false },
            onDismissAll = { actions.dismissAllNotifications(); showAllNotifications = false },
            onClose = { showAllNotifications = false },
        )
    }
    when (stripMenu) {
        StripMenu.SETTINGS -> SettingsMenuDialog(infoUi, onClose = { stripMenu = null })
        StripMenu.WIFI -> NetworkDialog(infoUi, onClose = { stripMenu = null })
        StripMenu.VPN -> VpnDialog(infoUi, onClose = { stripMenu = null })
        else -> Unit
    }
    notificationOptionsFor?.let { n ->
        NotificationOptionsDialog(n, notificationsUi, onClose = { notificationOptionsFor = null })
    }
    newGroupFor?.let { app ->
        NameDialog(
            title = "New group",
            initial = "",
            onSave = { name ->
                actions.createGroupAndMove(app.key, name)
                pendingFocusKey = app.key
                newGroupFor = null
            },
            onDismiss = { newGroupFor = null },
        )
    }
}

/**
 * One app tile plus its Move-mode key handling.
 *
 * In Move mode, the arrows move the app as [TileSpec.moveDeltas] says (one place along a
 * list or row, or a whole row up/down in a grid), other arrows are swallowed so focus
 * can't wander off, and OK (or Back) drops it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeAppItem(
    app: DisplayApp,
    index: Int,
    count: Int,
    spec: TileSpec,
    moving: Boolean,
    requestFocus: Boolean,
    onFocusTaken: () -> Unit,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMove: (Int) -> Unit,
    onDrop: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val bringIntoView = remember { BringIntoViewRequester() }

    val modifier = Modifier
        .focusRequester(focusRequester)
        .bringIntoViewRequester(bringIntoView)
        .onFocusChanged { if (it.hasFocus) onFocused() }
        .onPreviewKeyEvent { e ->
            if (!moving) return@onPreviewKeyEvent false
            val delta = spec.moveDeltas[e.key]
            when {
                delta != null -> {
                    if (e.type == KeyEventType.KeyDown) onMove(delta)
                    true
                }
                e.key == Key.DirectionUp || e.key == Key.DirectionDown ||
                    e.key == Key.DirectionLeft || e.key == Key.DirectionRight -> true
                e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter -> {
                    if (e.type == KeyEventType.KeyUp) onDrop()
                    true
                }
                else -> false
            }
        }

    val movingText = if (moving) "Moving: ${index + 1} of $count. Press OK to drop." else null
    val card = spec.card
    if (card == null) {
        AppRow(app, movingText, onClick, onLongClick, onMove, modifier)
    } else {
        AppCard(app, movingText, onClick, onLongClick, onMove, card, modifier)
    }

    if (requestFocus) {
        LaunchedEffect(Unit) {
            if (runCatching { focusRequester.requestFocus() }.isSuccess) onFocusTaken()
        }
    }
    // Keep the app on screen as it moves.
    if (moving) LaunchedEffect(index) { bringIntoView.bringIntoView() }
}

/**
 * A group's name, which is also its expand/collapse button. It looks like a heading until
 * it has focus, then gets the same ring and inverted colours as everything else.
 * TalkBack hears it as a heading and a button, with "Expanded" or "Collapsed".
 */
@Composable
private fun GroupHeader(
    name: String,
    count: Int,
    collapsed: Boolean,
    settings: LauncherSettings,
    first: Boolean,
    requestFocus: Boolean,
    onFocusTaken: () -> Unit,
    onToggle: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val countText = if (count == 1) "1 app" else "$count apps"
    ChunkySurface(
        onClick = onToggle,
        quiet = true,
        modifier = Modifier
            .padding(top = if (first) 0.dp else 8.dp)
            .focusRequester(focusRequester),
        extraSemantics = {
            heading()
            role = Role.Button
            stateDescription = if (collapsed) "Collapsed, $countText" else "Expanded"
            onClick(label = if (collapsed) "Expand" else "Collapse") { onToggle(); true }
        },
    ) {
        Row(
            Modifier.padding(start = 4.dp, end = 16.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                imageVector = if (collapsed) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                colorFilter = ColorFilter.tint(LocalContentColor.current),
                modifier = Modifier.size(48.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(name, fontSize = settings.textSize.heading, fontWeight = FontWeight.Bold)
            if (collapsed) {
                // Visible too, so a collapsed group says how much is in it.
                Text("  ·  $countText", fontSize = settings.textSize.body)
            }
        }
    }
    if (requestFocus) {
        LaunchedEffect(Unit) {
            if (runCatching { focusRequester.requestFocus() }.isSuccess) onFocusTaken()
        }
    }
}


/** Same callbacks, but opening a notification from the full list also closes the list. */
private fun NotificationsUi.copyClosingAll(close: () -> Unit) = NotificationsUi(
    show = show,
    accessGranted = accessGranted,
    items = items,
    labelFor = labelFor,
    onOpen = { close(); onOpen(it) },
    onOptions = onOptions,
    onDismiss = onDismiss,
    onShowAll = onShowAll,
)
