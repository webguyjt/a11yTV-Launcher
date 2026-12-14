package com.shiftout.a11ytv.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.shiftout.a11ytv.data.AppAction
import com.shiftout.a11ytv.data.AppGroup
import com.shiftout.a11ytv.data.AppsDirection
import com.shiftout.a11ytv.data.ClockSide
import com.shiftout.a11ytv.data.DisplayMode
import com.shiftout.a11ytv.data.HomeLayout
import com.shiftout.a11ytv.data.LayoutCounts
import com.shiftout.a11ytv.data.LauncherSettings
import com.shiftout.a11ytv.data.MenuEntry
import com.shiftout.a11ytv.data.Seasons
import com.shiftout.a11ytv.data.TextSize
import com.shiftout.a11ytv.data.TileSize
import com.shiftout.a11ytv.ui.components.AccordionHeader
import com.shiftout.a11ytv.ui.components.ChunkySurface
import com.shiftout.a11ytv.ui.components.NameDialog
import com.shiftout.a11ytv.ui.components.RadioIndicator
import com.shiftout.a11ytv.ui.components.TextButton
import com.shiftout.a11ytv.ui.components.ToggleButton
import com.shiftout.a11ytv.ui.components.rememberInitialFocus
import com.shiftout.a11ytv.ui.home.FullAppAreaWidth
import com.shiftout.a11ytv.ui.home.imageSizeApplies
import com.shiftout.a11ytv.ui.home.maxColumnsFor
import com.shiftout.a11ytv.ui.theme.A11yPalette
import java.time.LocalDate

class SettingsActions(
    val onAppsDirection: (AppsDirection) -> Unit,
    val onColumns: (Int) -> Unit,
    val onRows: (Int) -> Unit,
    val onClockSide: (ClockSide) -> Unit,
    val onPalette: (A11yPalette) -> Unit,
    val onSeasonal: (Boolean) -> Unit,
    val onDisplayMode: (DisplayMode) -> Unit,
    val onTileSize: (TileSize) -> Unit,
    val onTextSize: (TextSize) -> Unit,
    val onAddGroup: (String) -> Unit,
    val onRenameGroup: (id: String, name: String) -> Unit,
    val onToggleGroupName: (String) -> Unit,
    val onToggleGroupStartCollapsed: (String) -> Unit,
    val onMoveGroup: (id: String, delta: Int) -> Unit,
    val onDeleteGroup: (String) -> Unit,
    val onToggleMenu: (AppAction) -> Unit,
    val onMoveMenu: (AppAction, Int) -> Unit,
    val onOpenAccessibilitySettings: () -> Unit,
    val onHomeTakeover: (Boolean) -> Unit,
    val onShowNotifications: (Boolean) -> Unit,
    val onShowTime: (Boolean) -> Unit,
    val onShowDate: (Boolean) -> Unit,
    val onOpenNotificationAccess: () -> Unit,
    val onRunSetup: () -> Unit,
    val onDone: () -> Unit,
)

/** The sections of a11yTV settings. Each opens and closes; all start closed. */
private enum class SettingsSection(val title: String) {
    LAYOUT("Layout"),
    LOOK("Look"),
    GROUPS("Groups"),
    MENU("Long-press menu"),
    HOME_BUTTON("Home button"),
    APP_ACTIONS("App actions"),
    NOTIFICATIONS("Notifications"),
    SETUP("Setup"),
}

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    layout: HomeLayout,
    automationEnabled: Boolean,
    homeTakeover: Boolean,
    notificationAccess: Boolean,
    actions: SettingsActions,
) {
    val p = settings.palette
    val firstFocus = rememberInitialFocus()
    val addGroupFocus = remember { FocusRequester() }
    var renaming by remember { mutableStateOf<AppGroup?>(null) }

    // Every section starts closed each time settings opens, so the whole list fits on one
    // screen and any section is a few presses away. Focus starts on the first heading.
    var open by remember { mutableStateOf(emptySet<SettingsSection>()) }

    /** One line under a closed heading, so you can see the current state without opening it. */
    fun summaryFor(section: SettingsSection): String = when (section) {
        SettingsSection.LAYOUT -> {
            val where = when (settings.clockSide) {
                ClockSide.LEFT -> "Clock on the left"
                ClockSide.RIGHT -> "Clock on the right"
                ClockSide.TOP -> "Clock at the top"
                ClockSide.BOTTOM -> "Clock at the bottom"
            }
            val arrange = when {
                settings.clockSide.isSide -> "apps in a list"
                settings.appsDirection == AppsDirection.VERTICAL -> "${settings.columns} " + if (settings.columns == 1) "column" else "columns"
                settings.rows == 1 -> "1 row, scrolls sideways"
                else -> "${settings.rows} rows"
            }
            "$where, $arrange"
        }
        SettingsSection.LOOK -> {
            val theme = if (settings.seasonal) "Seasonal (today: ${settings.palette.label})" else settings.chosenPalette.label
            "$theme, ${settings.textSize.label} text, ${settings.displayMode.label.lowercase()}"
        }
        SettingsSection.GROUPS -> layout.groups.size.let { if (it == 1) "1 group" else "$it groups" }
        SettingsSection.MENU -> "${layout.menu.count { it.enabled }} of ${layout.menu.size} options shown"
        SettingsSection.HOME_BUTTON -> when {
            !homeTakeover -> "Opens Google TV"
            automationEnabled -> "Opens a11yTV"
            else -> "Needs a11yTV app actions turned on"
        }
        SettingsSection.APP_ACTIONS -> if (automationEnabled) "a11yTV app actions is on" else "a11yTV app actions is off"
        SettingsSection.NOTIFICATIONS -> when {
            !settings.showNotifications -> "Hidden from the home screen"
            notificationAccess -> "Shown, access is on"
            else -> "Notification access is off"
        }
        SettingsSection.SETUP -> "Run the first-time setup again"
    }

    fun LazyListScope.sectionHeader(section: SettingsSection) {
        item(key = "sec:${section.name}") {
            AccordionHeader(
                title = section.title,
                expanded = section in open,
                onToggle = { open = if (section in open) open - section else open + section },
                summary = summaryFor(section),
                modifier = Modifier
                    .padding(top = 4.dp)
                    .fillMaxWidth(0.8f)
                    .then(if (section == SettingsSection.LAYOUT) Modifier.focusRequester(firstFocus) else Modifier),
            )
        }
    }
    var adding by remember { mutableStateOf(false) }

    // The header stays put; only the options scroll, so the title and Done never scroll away.
    Column(
        Modifier
            .fillMaxSize()
            .background(p.background)
            .padding(horizontal = 48.dp, vertical = 27.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "a11yTV settings",
                color = p.onTile,
                fontSize = settings.textSize.heading,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            TextButton("Done", onClick = actions.onDone)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // ---- Layout
            sectionHeader(SettingsSection.LAYOUT)
            if (SettingsSection.LAYOUT in open) {
                item {
                    OptionGroup(
                        title = "Clock and sections position",
                        options = ClockSide.entries,
                        selected = settings.clockSide,
                        label = {
                            when (it) {
                                ClockSide.LEFT -> "Left (apps on the right)"
                                ClockSide.RIGHT -> "Right (apps on the left)"
                                ClockSide.TOP -> "Top (apps below)"
                                ClockSide.BOTTOM -> "Bottom (apps above)"
                            }
                        },
                        onSelect = actions.onClockSide,
                        settings = settings,
                    )
                }
                // Columns and rows only apply when the apps have the full width.
                if (!settings.clockSide.isSide) {
                    item(key = "arrange") {
                        OptionGroup(
                            title = "Arrange apps in",
                            options = AppsDirection.entries,
                            selected = settings.appsDirection,
                            label = { it.label },
                            onSelect = actions.onAppsDirection,
                            settings = settings,
                        )
                    }
                    if (settings.appsDirection == AppsDirection.VERTICAL) {
                        val fit = maxColumnsFor(FullAppAreaWidth, settings.textSize, settings.displayMode)
                        item(key = "columns") {
                            OptionGroup(
                                title = "Number of columns",
                                options = LayoutCounts,
                                selected = settings.columns,
                                label = { n -> if (n > fit) "$n (only $fit fit at this text size)" else "$n" },
                                onSelect = actions.onColumns,
                                settings = settings,
                            )
                        }
                        if (settings.columns > fit) {
                            item(key = "columnsHelp") {
                                HelpText(
                                    "At ${settings.textSize.label} text, up to $fit columns fit, so a11yTV shows $fit. " +
                                        "Pick a smaller text size to get more.",
                                    settings,
                                )
                            }
                        }
                    } else {
                        item(key = "rows") {
                            OptionGroup(
                                title = "Rows on screen",
                                options = LayoutCounts,
                                selected = settings.rows,
                                label = { n -> if (n == 1) "1 (scrolls sideways)" else "$n (apps wrap to fit)" },
                                onSelect = actions.onRows,
                                settings = settings,
                            )
                        }
                    }
                }

                item {
                    Column {
                        Text(
                            "Clock",
                            color = p.onTile,
                            fontSize = settings.textSize.body,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(start = 10.dp, bottom = 2.dp)
                                .semantics { heading() },
                        )
                        ToggleButton("Show time", checked = settings.showTime, onToggle = { actions.onShowTime(!settings.showTime) })
                        ToggleButton("Show date", checked = settings.showDate, onToggle = { actions.onShowDate(!settings.showDate) })
                    }
                }
            }
            // ---- Look
            sectionHeader(SettingsSection.LOOK)
            if (SettingsSection.LOOK in open) {
                item { ThemeChooser(settings, actions) }
                item {
                    OptionGroup(
                        title = "App tiles",
                        options = DisplayMode.entries,
                        selected = settings.displayMode,
                        label = { it.label },
                        onSelect = actions.onDisplayMode,
                        settings = settings,
                    )
                }
                // Image size only applies where tiles show images at a set size. Grids of 2+
                // columns or rows size their tiles automatically to fit.
                if (imageSizeApplies(settings)) {
                    item(key = "imageSize") {
                        OptionGroup(
                            title = "App image size",
                            options = TileSize.entries,
                            selected = settings.tileSize,
                            label = { it.label },
                            onSelect = actions.onTileSize,
                            settings = settings,
                        )
                    }
                }
                item {
                    OptionGroup(
                        title = "Text size",
                        options = TextSize.entries,
                        selected = settings.textSize,
                        label = { it.label },
                        onSelect = actions.onTextSize,
                        settings = settings,
                    )
                }
            }
            // ---- Groups
            sectionHeader(SettingsSection.GROUPS)
            if (SettingsSection.GROUPS in open) {
                item {
                    HelpText(
                        "New apps go into ${layout.groups.first { it.isDefault }.name}. " +
                            "Deleting a group keeps its apps; they move there too. " +
                            "On the home screen, press OK on a group's name to open or close it. " +
                            "Start collapsed sets how it looks when you press Home. " +
                            "A group with its name hidden always stays open.",
                        settings,
                    )
                }
                items(layout.groups, key = { "group:${it.id}" }) { group ->
                    GroupEditor(
                        group = group,
                        settings = settings,
                        onRename = { renaming = group },
                        onToggleName = { actions.onToggleGroupName(group.id) },
                        onToggleStartCollapsed = { actions.onToggleGroupStartCollapsed(group.id) },
                        onMove = { actions.onMoveGroup(group.id, it) },
                        onDelete = {
                            actions.onDeleteGroup(group.id)
                            // The focused button is about to disappear; put focus somewhere sensible.
                            runCatching { addGroupFocus.requestFocus() }
                        },
                    )
                }
                item {
                    TextButton("Add group", onClick = { adding = true }, modifier = Modifier.focusRequester(addGroupFocus))
                }
            }
            // ---- Long-press menu
            sectionHeader(SettingsSection.MENU)
            if (SettingsSection.MENU in open) {
                item {
                    HelpText(
                        "Hold OK on an app to open its menu. Choose what's in it and in what order. " +
                            "Force stop, Clear cache and Clear data use a11yTV app actions (below).",
                        settings,
                    )
                }
                items(layout.menu, key = { "menu:${it.action.name}" }) { entry ->
                    MenuEntryEditor(
                        entry = entry,
                        onToggle = { actions.onToggleMenu(entry.action) },
                        onMove = { actions.onMoveMenu(entry.action, it) },
                    )
                }
            }
            // ---- Home button
            sectionHeader(SettingsSection.HOME_BUTTON)
            if (SettingsSection.HOME_BUTTON in open) {
                item {
                    ToggleButton(
                        "Home button opens a11yTV",
                        checked = homeTakeover,
                        onToggle = { actions.onHomeTakeover(!homeTakeover) },
                    )
                }
                item {
                    HelpText(
                        when {
                            !homeTakeover -> "Off: the Home button opens Google TV's own home screen."
                            automationEnabled -> "On: when Google TV's home screen opens, a11yTV opens on top of it straight away."
                            else -> "This needs a11yTV app actions, which is off. Turn it on in Accessibility settings."
                        },
                        settings,
                    )
                }
                if (homeTakeover && !automationEnabled) {
                    item { TextButton("Open Accessibility settings", onClick = actions.onOpenAccessibilitySettings) }
                }
            }
            // ---- App actions
            sectionHeader(SettingsSection.APP_ACTIONS)
            if (SettingsSection.APP_ACTIONS in open) {
                item {
                    HelpText(
                        if (automationEnabled) {
                            "a11yTV app actions is on. Force stop, Clear cache and Clear data happen " +
                                "automatically: a11yTV opens App info, presses the button and OK, then brings you back."
                        } else {
                            "a11yTV app actions is off. Force stop, Clear cache and Clear data will open App info " +
                                "and you press the button yourself. To automate them, turn on a11yTV app actions " +
                                "in Accessibility settings."
                        },
                        settings,
                    )
                }
                item {
                    TextButton("Open Accessibility settings", onClick = actions.onOpenAccessibilitySettings)
                }
            }
            // ---- Notifications
            sectionHeader(SettingsSection.NOTIFICATIONS)
            if (SettingsSection.NOTIFICATIONS in open) {
                item {
                    ToggleButton(
                        "Show notifications on the home screen",
                        checked = settings.showNotifications,
                        onToggle = { actions.onShowNotifications(!settings.showNotifications) },
                    )
                }
                item {
                    HelpText(
                        if (notificationAccess) {
                            "Notification access is on. Notifications are in their own section under the clock. " +
                                "Press OK to open one; hold OK to dismiss it."
                        } else {
                            "Notification access is off, so a11yTV can't show notifications. Turn on " +
                                "a11yTV notifications under Notification access. Some Google TV versions hide " +
                                "that screen; it can then be turned on over ADB."
                        },
                        settings,
                    )
                }
                item {
                    TextButton("Open Notification access", onClick = actions.onOpenNotificationAccess)
                }
            }
            // ---- Setup
            sectionHeader(SettingsSection.SETUP)
            if (SettingsSection.SETUP in open) {
                item {
                    HelpText("Go through the first-time setup again: colours, text, layout and permissions.", settings)
                }
                item {
                    TextButton("Run setup again", onClick = actions.onRunSetup)
                }
            }

        }
    }

    renaming?.let { group ->
        NameDialog(
            title = "Rename group",
            initial = group.name,
            onSave = { actions.onRenameGroup(group.id, it); renaming = null },
            onDismiss = { renaming = null },
        )
    }
    if (adding) {
        NameDialog(
            title = "New group",
            initial = "",
            onSave = { actions.onAddGroup(it); adding = false },
            onDismiss = { adding = false },
        )
    }
}

@Composable
internal fun HelpText(text: String, settings: LauncherSettings) {
    Text(
        text = text,
        color = settings.palette.onTile,
        fontSize = settings.textSize.body,
        modifier = Modifier.fillMaxWidth(0.85f),
    )
}

/** One group: its name, then its controls. Buttons wrap onto more lines at large text sizes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupEditor(
    group: AppGroup,
    settings: LauncherSettings,
    onRename: () -> Unit,
    onToggleName: () -> Unit,
    onToggleStartCollapsed: () -> Unit,
    onMove: (Int) -> Unit,
    onDelete: () -> Unit,
) {
    Column {
        Text(
            text = if (group.isDefault) "${group.name} (new apps go here)" else group.name,
            color = settings.palette.onTile,
            fontSize = settings.textSize.body,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 10.dp),
        )
        FlowRow {
            TextButton("Rename", onClick = onRename, spokenLabel = "Rename ${group.name}")
            ToggleButton("Show name", checked = group.showName, onToggle = onToggleName)
            ToggleButton("Start collapsed", checked = group.startCollapsed, onToggle = onToggleStartCollapsed)
            TextButton("Move up", onClick = { onMove(-1) }, spokenLabel = "Move ${group.name} up")
            TextButton("Move down", onClick = { onMove(1) }, spokenLabel = "Move ${group.name} down")
            if (!group.isDefault) {
                TextButton("Delete", onClick = onDelete, spokenLabel = "Delete ${group.name}")
            }
        }
    }
}

/** One long-press menu item: shown or not, and its position. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MenuEntryEditor(entry: MenuEntry, onToggle: () -> Unit, onMove: (Int) -> Unit) {
    val name = entry.action.label
    FlowRow(verticalArrangement = Arrangement.Center) {
        ToggleButton(name, checked = entry.enabled, onToggle = onToggle, modifier = Modifier.width(380.dp), fillWidth = true)
        TextButton("Move up", onClick = { onMove(-1) }, spokenLabel = "Move $name up")
        TextButton("Move down", onClick = { onMove(1) }, spokenLabel = "Move $name down")
    }
}

/** A group of single-choice options, exposed to TalkBack as radio buttons. */
@Composable
internal fun <T> OptionGroup(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    settings: LauncherSettings,
    selectedModifier: Modifier = Modifier,
    trailing: (@Composable (T) -> Unit)? = null,
    /** How much of the available width each option takes. */
    widthFraction: Float = 0.75f,
) {
    Column {
        Text(
            text = title,
            color = settings.palette.onTile,
            fontSize = settings.textSize.body,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .padding(start = 10.dp, bottom = 2.dp)
                .semantics { heading() },
        )
        Column(Modifier.selectableGroup()) {
            options.forEach { option ->
                val isSelected = option == selected
                ChunkySurface(
                    onClick = { onSelect(option) },
                    modifier = Modifier
                        .fillMaxWidth(widthFraction)
                        .then(if (isSelected) selectedModifier else Modifier),
                    fillWidth = true,
                    extraSemantics = {
                        role = Role.RadioButton
                        this.selected = isSelected
                    },
                ) {
                    Row(
                        Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioIndicator(isSelected)
                        Spacer(Modifier.width(20.dp))
                        Text(
                            text = label(option),
                            fontSize = settings.textSize.body,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        trailing?.invoke(option)
                    }
                }
            }
        }
    }
}

/** A choice in the Colour theme list: one of the fixed themes, or Seasonal. */
sealed interface ThemeOption {
    data class Fixed(val palette: A11yPalette) : ThemeOption
    data object Seasonal : ThemeOption
}

/**
 * Colour theme: the four fixed themes, then Seasonal. With Seasonal picked, a line says
 * which theme is showing today and when the others appear. Used in settings and setup.
 */
@Composable
internal fun ThemeChooser(
    settings: LauncherSettings,
    actions: SettingsActions,
    selectedModifier: Modifier = Modifier,
) {
    val options: List<ThemeOption> =
        A11yPalette.entries.filterNot { it.isSeasonal }.map { ThemeOption.Fixed(it) } + ThemeOption.Seasonal
    val selected: ThemeOption = if (settings.seasonal) ThemeOption.Seasonal else ThemeOption.Fixed(settings.chosenPalette)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OptionGroup(
            title = "Colour theme",
            options = options,
            selected = selected,
            label = { o ->
                when (o) {
                    is ThemeOption.Fixed -> o.palette.label
                    ThemeOption.Seasonal -> "Seasonal (changes through the year)"
                }
            },
            onSelect = { o ->
                when (o) {
                    is ThemeOption.Fixed -> actions.onPalette(o.palette)
                    ThemeOption.Seasonal -> actions.onSeasonal(true)
                }
            },
            settings = settings,
            selectedModifier = selectedModifier,
            // Seasonal's swatch shows today's theme.
            trailing = { o ->
                PaletteSwatch(
                    when (o) {
                        is ThemeOption.Fixed -> o.palette
                        ThemeOption.Seasonal -> if (settings.seasonal) settings.palette else Seasons.themeFor(LocalDate.now())
                    }
                )
            },
        )
        if (settings.seasonal) {
            HelpText(
                "Today: ${settings.palette.label}. Christmas all December, Halloween all October, " +
                    "Valentine's Day all February, Saint Patrick's Day March 14 to 17, Easter week, and " +
                    "Global Accessibility Awareness Day week in May. The rest of the year follows the seasons.",
                settings,
            )
        }
    }
}

/** Mini preview of a palette. Decorative, hidden from TalkBack. */
@Composable
internal fun PaletteSwatch(palette: A11yPalette) {
    Box(
        Modifier
            .clearAndSetSemantics { }
            .background(palette.background, RoundedCornerShape(10.dp))
            .border(2.dp, palette.tileOutline, RoundedCornerShape(10.dp))
            .padding(6.dp)
    ) {
        Box(
            Modifier
                .background(palette.tile, RoundedCornerShape(6.dp))
                .padding(horizontal = 14.dp, vertical = 2.dp)
        ) {
            Text(text = "Aa", color = palette.onTile, fontWeight = FontWeight.Bold)
        }
    }
}
