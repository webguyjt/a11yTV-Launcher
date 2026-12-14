package com.shiftout.a11ytv.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.shiftout.a11ytv.data.AppsDirection
import com.shiftout.a11ytv.data.ClockSide
import com.shiftout.a11ytv.data.DisplayMode
import com.shiftout.a11ytv.data.LauncherSettings
import com.shiftout.a11ytv.data.LayoutCounts
import com.shiftout.a11ytv.data.TextSize
import com.shiftout.a11ytv.data.TileSize
import com.shiftout.a11ytv.ui.components.TextButton
import com.shiftout.a11ytv.ui.components.ToggleButton
import com.shiftout.a11ytv.ui.components.rememberInitialFocus
import com.shiftout.a11ytv.ui.home.FullAppAreaWidth
import com.shiftout.a11ytv.ui.home.imageSizeApplies
import com.shiftout.a11ytv.ui.home.maxColumnsFor
import com.shiftout.a11ytv.ui.settings.HelpText
import com.shiftout.a11ytv.ui.settings.OptionGroup
import com.shiftout.a11ytv.ui.settings.ThemeChooser
import com.shiftout.a11ytv.ui.settings.SettingsActions

private enum class Step(val title: String) {
    WELCOME("Welcome to a11yTV Launcher"),
    THEME("Colour theme"),
    TEXT_SIZE("Text size"),
    LAYOUT("Layout"),
    APP_TILES("App tiles"),
    APP_ACTIONS("a11yTV app actions"),
    NOTIFICATIONS("Notifications"),
    HOME("The Home button"),
    DONE("You're all set"),
}

/** What the permission steps show as On/Off. Re-checked each time a11yTV comes back to the front. */
class OnboardingStatus(
    val automationEnabled: Boolean,
    val notificationAccess: Boolean,
    val isDefaultHome: Boolean,
    val homeTakeover: Boolean,
) {
    /** The remote's Home button opens a11yTV. */
    val homeReady: Boolean get() = isDefaultHome || (automationEnabled && homeTakeover)
}

class OnboardingActions(
    val settings: SettingsActions,
    val onOpenHomeSettings: () -> Unit,
    /** Setup finished or skipped. */
    val onFinish: () -> Unit,
)

/**
 * First-time setup, one step per screen.
 *
 * Every choice applies straight away, so the walkthrough itself changes colour and size
 * as you go. Back on the remote goes to the previous step. Each step announces itself
 * to TalkBack as a pane ("Step 3 of 7: Text size"), and focus starts on the current
 * choice or the step's main button.
 */
@Composable
fun OnboardingScreen(
    settings: LauncherSettings,
    status: OnboardingStatus,
    actions: OnboardingActions,
) {
    val steps = Step.entries
    var index by rememberSaveable { mutableIntStateOf(0) }
    val step = steps[index]
    val numbered = steps.size - 2 // Welcome and Done aren't counted
    val p = settings.palette

    // Back goes to the previous step. On the first step it does nothing: there's nowhere
    // to go back to, and leaving would drop the person out of their Home screen.
    BackHandler { if (index > 0) index-- }
    val next: () -> Unit = { if (index < steps.lastIndex) index++ else actions.onFinish() }

    // A fresh composition per step, so focus lands in the right place each time.
    key(step) {
        val first = rememberInitialFocus()
        val granted = when (step) {
            Step.APP_ACTIONS -> status.automationEnabled
            Step.NOTIFICATIONS -> status.notificationAccess
            Step.HOME -> status.homeReady
            else -> null
        }
        // Where focus starts: the main button for steps with nothing to choose (or that are already done).
        val focusOnNext = step == Step.WELCOME || step == Step.DONE || granted == true
        val stepLabel = if (step == Step.WELCOME || step == Step.DONE) null else "Step $index of $numbered"

        Column(
            Modifier
                .fillMaxSize()
                .background(p.background)
                .padding(horizontal = 48.dp, vertical = 27.dp)
                .semantics { paneTitle = listOfNotNull(stepLabel, step.title).joinToString(": ") }
        ) {
            if (stepLabel != null) {
                Text(stepLabel, color = p.onTile, fontSize = settings.textSize.body, modifier = Modifier.padding(start = 10.dp))
            }
            Text(
                text = step.title,
                color = p.onTile,
                fontSize = settings.textSize.heading,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(start = 10.dp, bottom = 8.dp)
                    .semantics { heading() },
            )

            // The step's content scrolls if it's taller than the screen; buttons stay put below.
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StepContent(step, settings, status, actions, if (focusOnNext) null else first)
            }

            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (index > 0 && step != Step.DONE) TextButton("Back", onClick = { index-- })
                if (step == Step.WELCOME) TextButton("Skip setup", onClick = actions.onFinish, spokenLabel = "Skip setup and use the defaults")
                Spacer(Modifier.weight(1f))
                TextButton(
                    text = when {
                        step == Step.WELCOME -> "Get started"
                        step == Step.DONE -> "Start using a11yTV"
                        granted == false -> "Skip for now"
                        else -> "Next"
                    },
                    onClick = next,
                    modifier = if (focusOnNext) Modifier.focusRequester(first) else Modifier,
                )
            }
        }
    }
}

/** [focus] goes on the step's current choice or main action; null means the Next button has it. */
@Composable
private fun ColumnScope.StepContent(
    step: Step,
    settings: LauncherSettings,
    status: OnboardingStatus,
    actions: OnboardingActions,
    focus: FocusRequester?,
) {
    val a = actions.settings
    val focusMod = if (focus != null) Modifier.focusRequester(focus) else Modifier
    when (step) {
        Step.WELCOME -> {
            HelpText(
                "a11yTV Launcher is a home screen built to be easy to see and easy to use with the remote. " +
                    "This setup takes a few minutes: you'll pick colours, text size and layout, then turn on " +
                    "a few permissions so everything works.",
                settings,
            )
            HelpText("You can change all of this later in a11yTV settings, and run this setup again from there.", settings)
        }

        Step.THEME -> {
            HelpText(
                "Pick the colours that are easiest for you to see. The screen changes as soon as you choose. " +
                    "Seasonal changes on its own through the year, for holidays and seasons.",
                settings,
            )
            ThemeChooser(settings, a, selectedModifier = focusMod)
        }

        Step.TEXT_SIZE -> {
            HelpText("Pick a size you can read comfortably from where you sit.", settings)
            OptionGroup(
                title = "Text size",
                options = TextSize.entries,
                selected = settings.textSize,
                label = { it.label },
                onSelect = a.onTextSize,
                settings = settings,
                selectedModifier = focusMod,
            )
        }

        Step.LAYOUT -> {
            HelpText("Choose where the clock goes. The apps fill the rest of the screen.", settings)
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        onSelect = a.onClockSide,
                        settings = settings,
                        selectedModifier = focusMod,
                        widthFraction = 1f,
                    )
                    if (!settings.clockSide.isSide) {
                        OptionGroup(
                            title = "Arrange apps in",
                            options = AppsDirection.entries,
                            selected = settings.appsDirection,
                            label = { it.label },
                            onSelect = a.onAppsDirection,
                            settings = settings,
                            widthFraction = 1f,
                        )
                        if (settings.appsDirection == AppsDirection.VERTICAL) {
                            val fit = maxColumnsFor(FullAppAreaWidth, settings.textSize, settings.displayMode)
                            OptionGroup(
                                title = "Number of columns",
                                options = LayoutCounts,
                                selected = settings.columns,
                                label = { n -> if (n > fit) "$n (only $fit fit at this text size)" else "$n" },
                                onSelect = a.onColumns,
                                settings = settings,
                                widthFraction = 1f,
                            )
                        } else {
                            OptionGroup(
                                title = "Rows on screen",
                                options = LayoutCounts,
                                selected = settings.rows,
                                label = { n -> if (n == 1) "1 (scrolls sideways)" else "$n (apps wrap to fit)" },
                                onSelect = a.onRows,
                                settings = settings,
                                widthFraction = 1f,
                            )
                        }
                    }
                }
                LayoutPreview(settings, Modifier.padding(top = 40.dp))
            }
        }

        Step.APP_TILES -> {
            HelpText("Choose how each app looks. With images only, TalkBack still says each app's name.", settings)
            OptionGroup(
                title = "App tiles",
                options = DisplayMode.entries,
                selected = settings.displayMode,
                label = { it.label },
                onSelect = a.onDisplayMode,
                settings = settings,
                selectedModifier = focusMod,
            )
            if (imageSizeApplies(settings)) {
                OptionGroup(
                    title = "App image size",
                    options = TileSize.entries,
                    selected = settings.tileSize,
                    label = { it.label },
                    onSelect = a.onTileSize,
                    settings = settings,
                )
            }
        }

        // Permission steps: all the reading comes before the button. A TV only scrolls when
        // focus moves, so text after the last button could never be scrolled into view.
        Step.APP_ACTIONS -> {
            HelpText(
                "Turn on a11yTV app actions in the TV's Accessibility settings. It makes the remote's " +
                    "Home button open a11yTV, and lets a11yTV force stop apps and clear their cache or data for you.",
                settings,
            )
            StatusLine(status.automationEnabled, "a11yTV app actions is on", "a11yTV app actions is off", settings)
            if (!status.automationEnabled) {
                HelpText("Find a11yTV app actions, turn it on, then press Back to return here.", settings)
                TextButton("Open Accessibility settings", onClick = a.onOpenAccessibilitySettings, modifier = focusMod)
            }
        }

        Step.NOTIFICATIONS -> {
            HelpText("a11yTV can show your notifications next to the clock. It needs Notification access to read them.", settings)
            StatusLine(status.notificationAccess, "Notification access is on", "Notification access is off", settings)
            if (!status.notificationAccess) {
                HelpText(
                    "Turn on a11yTV notifications, then press Back. If your TV doesn't have that screen, " +
                        "it can be turned on once from a computer:",
                    settings,
                )
                CodeText("adb shell cmd notification allow_listener com.shiftout.a11ytv/com.shiftout.a11ytv.notifications.NotificationService", settings)
                TextButton("Open Notification access", onClick = a.onOpenNotificationAccess, modifier = focusMod)
            }
            ToggleButton(
                "Show notifications on the home screen",
                checked = settings.showNotifications,
                onToggle = { a.onShowNotifications(!settings.showNotifications) },
            )
        }

        Step.HOME -> {
            // Kept short so it all fits without scrolling (the heading already says what this is).
            StatusLine(status.homeReady, "The Home button opens a11yTV", "The Home button still opens Google TV", settings)
            when {
                status.homeReady -> Unit
                !status.automationEnabled -> {
                    HelpText(
                        "Google TV keeps the Home button for its own home screen. a11yTV takes it back using " +
                            "a11yTV app actions. Turn it on, then press Back to return here.",
                        settings,
                    )
                    TextButton("Open Accessibility settings", onClick = a.onOpenAccessibilitySettings, modifier = focusMod)
                }
                else -> {
                    HelpText("a11yTV app actions is on, but Home button takeover is off.", settings)
                    TextButton("Make the Home button open a11yTV", onClick = { a.onHomeTakeover(true) }, modifier = focusMod)
                }
            }
        }

        Step.DONE -> {
            HelpText("a11yTV is ready. A few things to remember:", settings)
            HelpText("• Hold OK on an app for its options: rename, move, group, and more.", settings)
            HelpText("• Press OK on a group's name to open or close it.", settings)
            HelpText("• Everything you just chose is in a11yTV settings, under Settings next to the clock.", settings)
        }
    }
}

/** On/off with an icon and words, so it never relies on colour. */
@Composable
private fun StatusLine(on: Boolean, onText: String, offText: String, settings: LauncherSettings) {
    val color = settings.palette.onTile
    Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(
            imageVector = if (on) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
            contentDescription = null,
            colorFilter = ColorFilter.tint(color),
            modifier = Modifier.size(40.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(if (on) onText else offText, color = color, fontSize = settings.textSize.body, fontWeight = FontWeight.Bold)
    }
}

/** A command to type on a computer, in a monospace box. */
@Composable
private fun CodeText(text: String, settings: LauncherSettings) {
    Text(
        text = text,
        color = settings.palette.onTile,
        fontSize = settings.textSize.body * 0.75f,
        fontFamily = FontFamily.Monospace,
        modifier = Modifier
            .padding(horizontal = 10.dp)
            .background(settings.palette.tile, RoundedCornerShape(8.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
    )
}
