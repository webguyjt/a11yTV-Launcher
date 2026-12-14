package com.shiftout.a11ytv

import android.app.Application
import android.widget.Toast
import java.time.LocalDate
import com.shiftout.a11ytv.automation.AppActionAutomation
import com.shiftout.a11ytv.automation.HomeButton
import com.shiftout.a11ytv.notifications.NotificationCenter
import com.shiftout.a11ytv.notifications.TvNotification
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shiftout.a11ytv.data.AppAction
import com.shiftout.a11ytv.data.AppRepository
import com.shiftout.a11ytv.data.AppsDirection
import com.shiftout.a11ytv.data.ClockSide
import com.shiftout.a11ytv.data.DisplayApp
import com.shiftout.a11ytv.data.DisplayMode
import com.shiftout.a11ytv.data.HomeLayout
import com.shiftout.a11ytv.data.InfoSection
import com.shiftout.a11ytv.data.LaunchableApp
import com.shiftout.a11ytv.data.LauncherSettings
import com.shiftout.a11ytv.data.LayoutRepository
import com.shiftout.a11ytv.data.NetworkStatus
import com.shiftout.a11ytv.data.ResolvedGroup
import com.shiftout.a11ytv.data.Seasons
import com.shiftout.a11ytv.data.SettingsRepository
import com.shiftout.a11ytv.data.TextSize
import com.shiftout.a11ytv.data.TileSize
import com.shiftout.a11ytv.data.addGroup
import com.shiftout.a11ytv.data.defaultCollapsed
import com.shiftout.a11ytv.data.deleteGroup
import com.shiftout.a11ytv.data.moveAppToGroup
import com.shiftout.a11ytv.data.moveGroup
import com.shiftout.a11ytv.data.moveMenu
import com.shiftout.a11ytv.data.moved
import com.shiftout.a11ytv.data.networkStatusFlow
import com.shiftout.a11ytv.data.renameApp
import com.shiftout.a11ytv.data.renameGroup
import com.shiftout.a11ytv.data.resolve
import com.shiftout.a11ytv.data.toggleGroupName
import com.shiftout.a11ytv.data.toggleGroupStartCollapsed
import com.shiftout.a11ytv.data.toggleMenu
import com.shiftout.a11ytv.data.withGroupOrder
import com.shiftout.a11ytv.ui.theme.A11yPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Screen { HOME, SETTINGS }

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepository = AppRepository(application)
    private val settingsRepository = SettingsRepository(application)
    private val layoutRepository = LayoutRepository(application, viewModelScope)

    private val _apps = MutableStateFlow<List<LaunchableApp>>(emptyList())
    private val _appsLoaded = MutableStateFlow(false)

    private val _screen = MutableStateFlow(Screen.HOME)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    /** Short message announced to screen readers (for example, when an app fails to open). */
    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    /** Today's date, re-read every minute so the Seasonal theme changes at midnight. */
    private val today = flow {
        while (true) {
            emit(LocalDate.now())
            delay(60_000)
        }
    }.distinctUntilChanged()

    /**
     * Null until saved settings load, so we never flash the wrong colour theme.
     * With Seasonal on, [LauncherSettings.palette] is the theme for today.
     */
    val settings: StateFlow<LauncherSettings?> = combine(settingsRepository.settings, today) { s, date ->
        if (s.seasonal) s.copy(palette = Seasons.themeFor(date)) else s
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Null until the first reading arrives, so we show "Checking" instead of a false "Not connected". */
    val network: StateFlow<NetworkStatus?> = application.networkStatusFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val layout: StateFlow<HomeLayout?> = layoutRepository.layout

    /** Groups with their installed apps, in the user's order. */
    val home: StateFlow<List<ResolvedGroup>> = combine(_apps, layout) { apps, l ->
        if (l == null) emptyList() else resolve(apps, l)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * Which groups are collapsed right now. Null means "use each group's default", which
     * is how it starts, and what pressing Home on the remote goes back to.
     */
    private val _collapsed = MutableStateFlow<Set<String>?>(null)
    val collapsed: StateFlow<Set<String>> = combine(_collapsed, layout) { c, l ->
        c ?: l?.defaultCollapsed() ?: emptySet()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    fun toggleGroupCollapsed(id: String) {
        val current = _collapsed.value ?: layout.value?.defaultCollapsed() ?: emptySet()
        _collapsed.value = if (id in current) current - id else current + id
    }

    /** Open sections under the clock (Notifications, Settings, Internet). All start closed. */
    private val _infoExpanded = MutableStateFlow<Set<InfoSection>>(emptySet())
    val infoExpanded: StateFlow<Set<InfoSection>> = _infoExpanded.asStateFlow()

    fun toggleInfoSection(section: InfoSection) {
        val current = _infoExpanded.value
        _infoExpanded.value = if (section in current) current - section else current + section
    }

    /** Pressing Home: groups go back to their defaults, and the sections under the clock close. */
    fun resetGroupExpansion() {
        _collapsed.value = null
        _infoExpanded.value = emptySet()
    }

    val loading: StateFlow<Boolean> = combine(_appsLoaded, layout) { loaded, l -> !loaded || l == null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** Resolved synchronously from the latest state, so rapid edits never use a stale order. */
    private fun currentGroups(): List<ResolvedGroup> =
        layout.value?.let { resolve(_apps.value, it) } ?: emptyList()

    /** Whether "a11yTV app actions" is turned on. Re-checked every time a11yTV comes back to the front. */
    private val _automationEnabled = MutableStateFlow(false)
    val automationEnabled: StateFlow<Boolean> = _automationEnabled.asStateFlow()

    // ---- Notifications
    val notifications: StateFlow<List<TvNotification>> = NotificationCenter.items

    /** Whether a11yTV has Notification access. Re-checked whenever a11yTV comes back to the front. */
    private val _notificationAccess = MutableStateFlow(false)
    val notificationAccess: StateFlow<Boolean> = _notificationAccess.asStateFlow()

    fun openNotification(n: TvNotification) {
        if (!NotificationCenter.open(getApplication<Application>(), n)) _status.value = "Couldn't open that notification."
    }

    fun dismissNotification(n: TvNotification) = NotificationCenter.dismiss(n)
    fun dismissAllNotifications() = NotificationCenter.dismissAll()

    fun openNotificationAccess() {
        val context = getApplication<Application>()
        if (!appRepository.openNotificationAccessSettings(NotificationCenter.listenerComponent(context))) {
            Toast.makeText(
                context,
                "This TV doesn't show the Notification access screen. It can be turned on over ADB; see the a11yTV README.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    /** Whether a11yTV is the Home app. Re-checked whenever a11yTV comes back to the front. */
    private val _homeTakeover = MutableStateFlow(HomeButton.isEnabled(application))
    /** Whether "Home button opens a11yTV" is on (it also needs a11yTV app actions). */
    val homeTakeover: StateFlow<Boolean> = _homeTakeover.asStateFlow()
    fun setHomeTakeover(on: Boolean) {
        HomeButton.setEnabled(getApplication(), on)
        _homeTakeover.value = on
    }

    /** True when the Home button reaches a11yTV with no help: it's the Home app and no stock home screen is on. */
    private val _isDefaultHome = MutableStateFlow(false)
    val isDefaultHome: StateFlow<Boolean> = _isDefaultHome.asStateFlow()

    fun openHomeSettings() {
        if (!appRepository.openHomeSettings()) {
            Toast.makeText(
                getApplication<Application>(),
                "This TV doesn't have a Home app setting. Use the computer steps on this screen instead.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun setOnboardingDone(value: Boolean) = viewModelScope.launch { settingsRepository.setOnboardingDone(value) }

    fun refreshApps() {
        _isDefaultHome.value = appRepository.isDefaultHome() && !HomeButton.stockLauncherActive(getApplication())
        _automationEnabled.value = AppActionAutomation.isServiceEnabled(getApplication<Application>())
        _notificationAccess.value = NotificationCenter.isAccessGranted(getApplication<Application>())
        viewModelScope.launch {
            _apps.value = appRepository.loadApps()
            _appsLoaded.value = true
        }
    }

    fun clearStatus() { _status.value = null }
    fun announce(message: String) { _status.value = message }
    fun openSettings() { _screen.value = Screen.SETTINGS }
    fun goHome() { _screen.value = Screen.HOME }

    // ---- Home actions ----

    fun launch(app: DisplayApp) {
        if (!appRepository.launch(app.app)) {
            _status.value = "Couldn't open ${app.label}."
            refreshApps()
        }
    }

    fun openTvSettings() {
        if (!appRepository.openTvSettings()) _status.value = "Couldn't open TV settings."
    }

    /** System-screen actions from the long-press menu. Launcher actions are handled by the UI. */
    fun perform(action: AppAction, app: DisplayApp) {
        val pkg = app.app.packageName
        val ok = when (action) {
            AppAction.OPEN -> { launch(app); true }
            AppAction.APP_INFO -> appRepository.openAppInfo(pkg)
            AppAction.FORCE_STOP, AppAction.CLEAR_CACHE, AppAction.CLEAR_DATA -> runOnAppInfo(action, app)
            AppAction.NOTIFICATIONS -> appRepository.openNotificationSettings(pkg)
            AppAction.UNINSTALL -> appRepository.uninstall(pkg)
            else -> true
        }
        if (!ok) _status.value = "Couldn't open ${action.label} for ${app.label}."
    }

    /**
     * Android only lets system apps force stop or clear another app directly. With
     * "a11yTV app actions" on, the service presses the button on App info for us.
     * Without it, App info still opens, and a toast (read by TalkBack, shown over App
     * info) says what to press and how to automate it.
     */
    private fun runOnAppInfo(action: AppAction, app: DisplayApp): Boolean {
        val context = getApplication<Application>()
        val pkg = app.app.packageName
        val automated = AppActionAutomation.isServiceEnabled(context) &&
            AppActionAutomation.start(context, action, pkg, app.label)
        val opened = appRepository.openAppInfo(pkg)
        if (!opened) {
            AppActionAutomation.clear()
            return false
        }
        if (!automated) {
            Toast.makeText(
                context,
                "Choose ${action.label} on this screen. To have a11yTV do it for you, turn on a11yTV app actions in a11yTV settings.",
                Toast.LENGTH_LONG,
            ).show()
        }
        return true
    }

    fun openNetworkSettings() {
        if (!appRepository.openNetworkSettings()) _status.value = "Couldn't open network settings."
    }

    fun openVpnSettings() {
        if (!appRepository.openVpnSettings()) _status.value = "Couldn't open VPN settings."
    }

    fun openAccessibilitySettings() {
        if (!appRepository.openAccessibilitySettings()) _status.value = "Couldn't open Accessibility settings."
    }

    /** Move an app within its group. Returns its new position (0-based), or null. */
    fun moveApp(key: String, delta: Int): Int? {
        val group = currentGroups().firstOrNull { g -> g.apps.any { it.key == key } } ?: return null
        val keys = group.apps.map { it.key }
        val from = keys.indexOf(key)
        val reordered = keys.moved(from, delta)
        if (reordered !== keys) layoutRepository.update { it.withGroupOrder(group.group.id, reordered) }
        return reordered.indexOf(key)
    }

    fun moveAppToGroup(key: String, groupId: String) {
        val target = currentGroups().firstOrNull { it.group.id == groupId } ?: return
        layoutRepository.update { it.moveAppToGroup(key, groupId, target.apps.map { a -> a.key }) }
    }

    fun createGroupAndMove(key: String, name: String) {
        layoutRepository.update { l ->
            val (withGroup, id) = l.addGroup(name)
            withGroup.moveAppToGroup(key, id, emptyList())
        }
    }

    fun renameApp(app: DisplayApp, label: String?) {
        layoutRepository.update { it.renameApp(app.key, label, app.app.label) }
    }

    // ---- Settings: groups and menu ----

    fun addGroup(name: String) = layoutRepository.update { it.addGroup(name).first }
    fun renameGroup(id: String, name: String) = layoutRepository.update { it.renameGroup(id, name) }
    fun toggleGroupName(id: String) = layoutRepository.update { it.toggleGroupName(id) }

    /** Change a group's default, and apply it right away so the change is visible. */
    fun toggleGroupStartCollapsed(id: String) {
        layoutRepository.update { it.toggleGroupStartCollapsed(id) }
        val starts = layout.value?.groups?.firstOrNull { it.id == id }?.startCollapsed ?: return
        val current = _collapsed.value ?: layout.value?.defaultCollapsed() ?: emptySet()
        _collapsed.value = if (starts) current + id else current - id
    }
    fun moveGroup(id: String, delta: Int) = layoutRepository.update { it.moveGroup(id, delta) }
    fun deleteGroup(id: String) = layoutRepository.update { it.deleteGroup(id) }
    fun toggleMenu(action: AppAction) = layoutRepository.update { it.toggleMenu(action) }
    fun moveMenu(action: AppAction, delta: Int) = layoutRepository.update { it.moveMenu(action, delta) }

    // ---- Settings: look and layout ----

    /** Picking a fixed theme turns Seasonal off. */
    fun setPalette(value: A11yPalette) = viewModelScope.launch {
        settingsRepository.setPalette(value)
        settingsRepository.setSeasonal(false)
    }
    fun setSeasonal(value: Boolean) = viewModelScope.launch { settingsRepository.setSeasonal(value) }
    fun setDisplayMode(value: DisplayMode) = viewModelScope.launch { settingsRepository.setDisplayMode(value) }
    fun setTileSize(value: TileSize) = viewModelScope.launch { settingsRepository.setTileSize(value) }
    fun setTextSize(value: TextSize) = viewModelScope.launch { settingsRepository.setTextSize(value) }
    fun setAppsDirection(value: AppsDirection) = viewModelScope.launch { settingsRepository.setAppsDirection(value) }
    fun setClockSide(value: ClockSide) = viewModelScope.launch { settingsRepository.setClockSide(value) }
    fun setShowNotifications(value: Boolean) = viewModelScope.launch { settingsRepository.setShowNotifications(value) }
    fun setColumns(value: Int) = viewModelScope.launch { settingsRepository.setColumns(value) }
    fun setRows(value: Int) = viewModelScope.launch { settingsRepository.setRows(value) }
    fun setShowTime(value: Boolean) = viewModelScope.launch { settingsRepository.setShowTime(value) }
    fun setShowDate(value: Boolean) = viewModelScope.launch { settingsRepository.setShowDate(value) }
}
