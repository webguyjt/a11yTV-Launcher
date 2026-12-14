package com.shiftout.a11ytv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shiftout.a11ytv.ui.home.HomeActions
import com.shiftout.a11ytv.ui.home.HomeScreen
import com.shiftout.a11ytv.ui.onboarding.OnboardingActions
import com.shiftout.a11ytv.ui.onboarding.OnboardingScreen
import com.shiftout.a11ytv.ui.onboarding.OnboardingStatus
import com.shiftout.a11ytv.ui.settings.SettingsActions
import com.shiftout.a11ytv.ui.settings.SettingsScreen
import com.shiftout.a11ytv.ui.theme.A11yTvTheme

@Composable
fun A11yTvApp(viewModel: LauncherViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val layout by viewModel.layout.collectAsStateWithLifecycle()
    val groups by viewModel.home.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val network by viewModel.network.collectAsStateWithLifecycle()
    val automationEnabled by viewModel.automationEnabled.collectAsStateWithLifecycle()
    val collapsed by viewModel.collapsed.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val notificationAccess by viewModel.notificationAccess.collectAsStateWithLifecycle()
    val infoExpanded by viewModel.infoExpanded.collectAsStateWithLifecycle()
    val isDefaultHome by viewModel.isDefaultHome.collectAsStateWithLifecycle()
    val homeTakeover by viewModel.homeTakeover.collectAsStateWithLifecycle()

    // Hoisted so scroll position and the last focused app survive a trip to Settings.
    val listState = rememberLazyListState()
    var lastFocusedKey by rememberSaveable { mutableStateOf<String?>(null) }

    val homeActions = remember(viewModel) {
        HomeActions(
            launch = viewModel::launch,
            perform = viewModel::perform,
            openTvSettings = viewModel::openTvSettings,
            openLauncherSettings = viewModel::openSettings,
            moveApp = viewModel::moveApp,
            moveToGroup = viewModel::moveAppToGroup,
            createGroupAndMove = viewModel::createGroupAndMove,
            rename = viewModel::renameApp,
            announce = viewModel::announce,
            statusShown = viewModel::clearStatus,
            tileFocused = { lastFocusedKey = it },
            toggleGroup = viewModel::toggleGroupCollapsed,
            openNotification = viewModel::openNotification,
            dismissNotification = viewModel::dismissNotification,
            dismissAllNotifications = viewModel::dismissAllNotifications,
            toggleInfoSection = viewModel::toggleInfoSection,
            openNetworkSettings = viewModel::openNetworkSettings,
            openVpnSettings = viewModel::openVpnSettings,
        )
    }
    val settingsActions = remember(viewModel) {
        SettingsActions(
            onAppsDirection = { viewModel.setAppsDirection(it) },
            onColumns = { viewModel.setColumns(it) },
            onRows = { viewModel.setRows(it) },
            onClockSide = { viewModel.setClockSide(it) },
            onPalette = { viewModel.setPalette(it) },
            onSeasonal = { viewModel.setSeasonal(it) },
            onDisplayMode = { viewModel.setDisplayMode(it) },
            onTileSize = { viewModel.setTileSize(it) },
            onTextSize = { viewModel.setTextSize(it) },
            onAddGroup = viewModel::addGroup,
            onRenameGroup = viewModel::renameGroup,
            onToggleGroupName = viewModel::toggleGroupName,
            onToggleGroupStartCollapsed = viewModel::toggleGroupStartCollapsed,
            onMoveGroup = viewModel::moveGroup,
            onDeleteGroup = viewModel::deleteGroup,
            onToggleMenu = viewModel::toggleMenu,
            onMoveMenu = viewModel::moveMenu,
            onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
            onHomeTakeover = viewModel::setHomeTakeover,
            onShowNotifications = { viewModel.setShowNotifications(it) },
            onShowTime = { viewModel.setShowTime(it) },
            onShowDate = { viewModel.setShowDate(it) },
            onOpenNotificationAccess = viewModel::openNotificationAccess,
            onRunSetup = {
                viewModel.setOnboardingDone(false)
                viewModel.goHome()
            },
            onDone = viewModel::goHome,
        )
    }

    val current = settings
    val currentLayout = layout
    if (current == null || currentLayout == null) {
        // Saved settings are still loading (a few ms). Plain black, no flash of a wrong theme.
        Box(Modifier.fillMaxSize().background(Color.Black))
        return
    }

    A11yTvTheme(current) {
        // First-time setup comes before everything else, until it's finished or skipped.
        if (!current.onboardingDone) {
            OnboardingScreen(
                settings = current,
                status = OnboardingStatus(
                    automationEnabled = automationEnabled,
                    notificationAccess = notificationAccess,
                    isDefaultHome = isDefaultHome,
                    homeTakeover = homeTakeover,
                ),
                actions = OnboardingActions(
                    settings = settingsActions,
                    onOpenHomeSettings = viewModel::openHomeSettings,
                    onFinish = { viewModel.setOnboardingDone(true) },
                ),
            )
            return@A11yTvTheme
        }
        when (screen) {
            Screen.HOME -> {
                // A launcher has nowhere to go "back" to, so swallow Back here.
                // (Move mode registers its own Back handler on top of this one.)
                BackHandler { }
                HomeScreen(
                    groups = groups,
                    loading = loading,
                    settings = current,
                    network = network,
                    status = status,
                    menu = currentLayout.menu,
                    collapsed = collapsed,
                    notifications = notifications,
                    notificationAccess = notificationAccess,
                    infoExpanded = infoExpanded,
                    listState = listState,
                    initialFocusKey = lastFocusedKey,
                    actions = homeActions,
                )
            }
            Screen.SETTINGS -> {
                BackHandler { viewModel.goHome() }
                SettingsScreen(
                    settings = current,
                    layout = currentLayout,
                    automationEnabled = automationEnabled,
                    homeTakeover = homeTakeover,
                    notificationAccess = notificationAccess,
                    actions = settingsActions,
                )
            }
        }
    }
}
