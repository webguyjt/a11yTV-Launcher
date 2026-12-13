package com.shiftout.a11ytv.data

import org.json.JSONArray
import org.json.JSONObject

/** Everything the long-press menu can offer, in its default order. */
enum class AppAction(val label: String) {
    OPEN("Open"),
    RENAME("Rename"),
    MOVE("Move"),
    MOVE_TO_GROUP("Move to group"),
    APP_INFO("App info"),
    FORCE_STOP("Force stop"),
    CLEAR_CACHE("Clear cache"),
    CLEAR_DATA("Clear data"),
    NOTIFICATIONS("Notifications"),
    UNINSTALL("Uninstall"),
}

data class MenuEntry(val action: AppAction, val enabled: Boolean)

const val DEFAULT_GROUP_ID = "default"

/**
 * A named group of apps. [appKeys] is the saved order. The default group also picks up
 * every installed app that isn't saved anywhere (new installs land there, sorted by name).
 */
data class AppGroup(
    val id: String,
    val name: String,
    val showName: Boolean = true,
    val appKeys: List<String> = emptyList(),
    /** Whether the group starts collapsed. Only groups with their name shown can collapse. */
    val startCollapsed: Boolean = false,
) {
    val isDefault: Boolean get() = id == DEFAULT_GROUP_ID
    val canCollapse: Boolean get() = showName
}

/** The user's arrangement of the home screen: groups, custom names, and the long-press menu. */
data class HomeLayout(
    val groups: List<AppGroup>,
    val labels: Map<String, String>,
    val menu: List<MenuEntry>,
) {
    companion object {
        val Default = HomeLayout(
            groups = listOf(AppGroup(DEFAULT_GROUP_ID, "Apps")),
            labels = emptyMap(),
            menu = AppAction.entries.map { MenuEntry(it, enabled = true) },
        )
    }
}

/** An installed app with the name to show (custom or original). */
data class DisplayApp(val app: LaunchableApp, val label: String) {
    val key: String get() = app.key
}

data class ResolvedGroup(val group: AppGroup, val apps: List<DisplayApp>)

/** Combine what's installed with the saved layout. Uninstalled apps are skipped, not deleted. */
fun resolve(apps: List<LaunchableApp>, layout: HomeLayout): List<ResolvedGroup> {
    val byKey = apps.associateBy { it.key }
    val placed = mutableSetOf<String>()
    fun display(app: LaunchableApp) = DisplayApp(app, layout.labels[app.key] ?: app.label)

    val saved = layout.groups.map { group ->
        group to group.appKeys.mapNotNull { key -> byKey[key]?.takeIf { placed.add(key) } }
    }
    val unplaced = apps.filter { it.key !in placed }
    return saved.map { (group, list) ->
        val all = if (group.isDefault) list + unplaced else list
        ResolvedGroup(group, all.map(::display))
    }
}

// ---- Edits. Each returns a new layout; callers save it. ----

fun HomeLayout.normalized(): HomeLayout {
    val withDefault = if (groups.none { it.isDefault }) listOf(HomeLayout.Default.groups.first()) + groups else groups
    val known = menu.distinctBy { it.action }
    val missing = AppAction.entries.filter { a -> known.none { it.action == a } }.map { MenuEntry(it, true) }
    return copy(groups = withDefault.distinctBy { it.id }, menu = known + missing)
}

/** Save [keys] as the full order for a group (used after reordering what's on screen). */
fun HomeLayout.withGroupOrder(groupId: String, keys: List<String>) =
    copy(groups = groups.map { if (it.id == groupId) it.copy(appKeys = keys) else it })

/** Take an app out of whatever group it's in and add it to the end of [groupId]. */
fun HomeLayout.moveAppToGroup(key: String, groupId: String, targetVisibleKeys: List<String>) =
    copy(groups = groups.map { group ->
        when (group.id) {
            groupId -> group.copy(appKeys = (targetVisibleKeys - key) + key)
            else -> group.copy(appKeys = group.appKeys - key)
        }
    })

/** Null, blank, or the original name all clear the custom name. */
fun HomeLayout.renameApp(key: String, label: String?, originalLabel: String) =
    copy(labels = if (label.isNullOrBlank() || label.trim() == originalLabel) labels - key else labels + (key to label.trim()))

fun HomeLayout.addGroup(name: String): Pair<HomeLayout, String> {
    val id = "g" + System.currentTimeMillis()
    return copy(groups = groups + AppGroup(id, name.trim().ifBlank { "New group" })) to id
}

fun HomeLayout.renameGroup(id: String, name: String) =
    copy(groups = groups.map { if (it.id == id && name.isNotBlank()) it.copy(name = name.trim()) else it })

fun HomeLayout.toggleGroupStartCollapsed(id: String) =
    copy(groups = groups.map { if (it.id == id) it.copy(startCollapsed = !it.startCollapsed) else it })

/** Groups that start collapsed. */
fun HomeLayout.defaultCollapsed(): Set<String> =
    groups.filter { it.startCollapsed && it.canCollapse }.map { it.id }.toSet()

fun HomeLayout.toggleGroupName(id: String) =
    copy(groups = groups.map { if (it.id == id) it.copy(showName = !it.showName) else it })

fun HomeLayout.moveGroup(id: String, delta: Int) =
    copy(groups = groups.moved(groups.indexOfFirst { it.id == id }, delta))

/** Deleting a group keeps its apps: they go to the end of the default group. */
fun HomeLayout.deleteGroup(id: String): HomeLayout {
    val doomed = groups.firstOrNull { it.id == id && !it.isDefault } ?: return this
    return copy(groups = groups.filter { it.id != id }.map {
        if (it.isDefault) it.copy(appKeys = it.appKeys + doomed.appKeys) else it
    })
}

fun HomeLayout.toggleMenu(action: AppAction) =
    copy(menu = menu.map { if (it.action == action) it.copy(enabled = !it.enabled) else it })

fun HomeLayout.moveMenu(action: AppAction, delta: Int) =
    copy(menu = menu.moved(menu.indexOfFirst { it.action == action }, delta))

fun <T> List<T>.moved(index: Int, delta: Int): List<T> {
    if (index !in indices) return this
    val target = (index + delta).coerceIn(0, lastIndex)
    if (target == index) return this
    return toMutableList().apply { add(target, removeAt(index)) }
}

// ---- JSON (org.json is built into Android, so no extra dependency) ----

fun HomeLayout.toJson(): String = JSONObject().apply {
    put("groups", JSONArray().apply {
        groups.forEach { g ->
            put(JSONObject()
                .put("id", g.id)
                .put("name", g.name)
                .put("showName", g.showName)
                .put("startCollapsed", g.startCollapsed)
                .put("apps", JSONArray(g.appKeys)))
        }
    })
    put("labels", JSONObject(labels))
    put("menu", JSONArray().apply {
        menu.forEach { put(JSONObject().put("action", it.action.name).put("enabled", it.enabled)) }
    })
}.toString()

fun homeLayoutFromJson(json: String): HomeLayout = runCatching {
    val root = JSONObject(json)
    val groups = root.optJSONArray("groups")?.let { arr ->
        (0 until arr.length()).map { i ->
            val g = arr.getJSONObject(i)
            val apps = g.optJSONArray("apps")
            AppGroup(
                id = g.getString("id"),
                name = g.optString("name", "Group"),
                showName = g.optBoolean("showName", true),
                startCollapsed = g.optBoolean("startCollapsed", false),
                appKeys = if (apps == null) emptyList() else (0 until apps.length()).map { apps.getString(it) },
            )
        }
    } ?: HomeLayout.Default.groups
    val labels = root.optJSONObject("labels")?.let { obj ->
        obj.keys().asSequence().associateWith { obj.getString(it) }
    } ?: emptyMap()
    val menu = root.optJSONArray("menu")?.let { arr ->
        (0 until arr.length()).mapNotNull { i ->
            val m = arr.getJSONObject(i)
            AppAction.entries.firstOrNull { it.name == m.optString("action") }
                ?.let { MenuEntry(it, m.optBoolean("enabled", true)) }
        }
    } ?: HomeLayout.Default.menu
    HomeLayout(groups, labels, menu).normalized()
}.getOrDefault(HomeLayout.Default)
