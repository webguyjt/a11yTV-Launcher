package com.shiftout.a11ytv.ui.home

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.shiftout.a11ytv.data.AppAction
import com.shiftout.a11ytv.data.DisplayApp
import com.shiftout.a11ytv.data.MenuEntry
import com.shiftout.a11ytv.data.ResolvedGroup
import com.shiftout.a11ytv.ui.components.ChunkyDialog
import com.shiftout.a11ytv.ui.components.ChunkySurface
import com.shiftout.a11ytv.ui.components.RadioIndicator
import com.shiftout.a11ytv.ui.components.TextButton
import com.shiftout.a11ytv.ui.components.rememberInitialFocus
import com.shiftout.a11ytv.ui.theme.LocalLauncherSettings

/**
 * The long-press menu. Shows the actions turned on in A11yTV settings, in that order.
 * Uninstall is left out for built-in apps, which can't be removed.
 */
@Composable
fun AppMenuDialog(
    app: DisplayApp,
    entries: List<MenuEntry>,
    onAction: (AppAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val actions = entries
        .filter { it.enabled }
        .map { it.action }
        .filter { it != AppAction.UNINSTALL || app.app.canUninstall }
    val first = rememberInitialFocus()

    ChunkyDialog(title = app.label, onDismiss = onDismiss) {
        if (actions.isEmpty()) {
            val settings = LocalLauncherSettings.current
            Text(
                "No options are turned on. Choose them under Long-press menu in A11yTV settings.",
                color = settings.palette.onTile,
                fontSize = settings.textSize.body,
                modifier = Modifier.padding(10.dp),
            )
            TextButton("Close", onClick = onDismiss, modifier = Modifier.focusRequester(first))
        }
        actions.forEachIndexed { i, action ->
            TextButton(
                text = action.label,
                onClick = { onAction(action) },
                fillWidth = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (i == 0) Modifier.focusRequester(first) else Modifier),
            )
        }
    }
}

/** Pick which group an app belongs to, or start a new one. */
@Composable
fun GroupPickerDialog(
    app: DisplayApp,
    groups: List<ResolvedGroup>,
    onPick: (String) -> Unit,
    onNewGroup: () -> Unit,
    onDismiss: () -> Unit,
) {
    val settings = LocalLauncherSettings.current
    val currentId = groups.firstOrNull { g -> g.apps.any { it.key == app.key } }?.group?.id
    val first = rememberInitialFocus()

    ChunkyDialog(title = "Move ${app.label} to", onDismiss = onDismiss) {
        groups.forEach { g ->
            val isCurrent = g.group.id == currentId
            ChunkySurface(
                onClick = { onPick(g.group.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isCurrent) Modifier.focusRequester(first) else Modifier),
                fillWidth = true,
                extraSemantics = {
                    role = Role.RadioButton
                    selected = isCurrent
                },
            ) {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioIndicator(isCurrent)
                    Spacer(Modifier.width(16.dp))
                    Text(g.group.name, fontSize = settings.textSize.body, fontWeight = FontWeight.Bold)
                }
            }
        }
        TextButton("New group…", onClick = onNewGroup, fillWidth = true, modifier = Modifier.fillMaxWidth())
    }
}
