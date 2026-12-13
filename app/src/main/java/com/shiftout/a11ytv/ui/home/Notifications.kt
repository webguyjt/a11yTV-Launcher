package com.shiftout.a11ytv.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.shiftout.a11ytv.notifications.TvNotification
import com.shiftout.a11ytv.ui.components.ChunkyDialog
import com.shiftout.a11ytv.ui.components.ChunkySurface
import com.shiftout.a11ytv.ui.components.TextButton
import com.shiftout.a11ytv.ui.components.rememberInitialFocus
import com.shiftout.a11ytv.ui.theme.LocalLauncherSettings

/** Everything the notifications area needs, built once by the home screen. */
class NotificationsUi(
    val show: Boolean,
    val accessGranted: Boolean,
    val items: List<TvNotification>,
    /** The app's name as A11yTV shows it (custom names included). */
    val labelFor: (TvNotification) -> String,
    val onOpen: (TvNotification) -> Unit,
    val onOptions: (TvNotification) -> Unit,
    val onDismiss: (TvNotification) -> Unit,
    val onShowAll: () -> Unit,
)

/**
 * What's inside the Notifications section: the newest [maxItems], then
 * "All notifications (n)" if there are more. OK opens one; long-press (or TalkBack's
 * actions) offers Dismiss.
 */
@Composable
fun NotificationsContent(ui: NotificationsUi, maxItems: Int, modifier: Modifier = Modifier) {
    val count = ui.items.size
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        when {
            !ui.accessGranted -> InfoText("Notification access is off. You can turn it on in A11yTV settings.")
            count == 0 -> InfoText("No notifications")
            else -> {
                ui.items.take(maxItems).forEach { NotificationTile(it, ui, Modifier.fillMaxWidth()) }
                if (count > maxItems) {
                    TextButton(
                        "All notifications ($count)",
                        onClick = ui.onShowAll,
                        fillWidth = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** [lines]: how many lines the title and the message each get (1 on the home screen, more in the full list). */
@Composable
fun NotificationTile(n: TvNotification, ui: NotificationsUi, modifier: Modifier = Modifier, lines: Int = 1) {
    val settings = LocalLauncherSettings.current
    ChunkySurface(
        onClick = { ui.onOpen(n) },
        onLongClick = { ui.onOptions(n) },
        modifier = modifier,
        fillWidth = true,
        extraSemantics = {
            role = Role.Button
            onLongClick(label = "Notification options") { ui.onOptions(n); true }
            if (n.clearable) customActions = listOf(CustomAccessibilityAction("Dismiss") { ui.onDismiss(n); true })
        },
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(ui.labelFor(n), fontSize = settings.textSize.body * 0.8f, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (n.title.isNotBlank()) {
                Text(n.title, fontSize = settings.textSize.body, fontWeight = FontWeight.Bold, maxLines = lines, overflow = TextOverflow.Ellipsis)
            }
            if (n.text.isNotBlank()) {
                Text(n.text, fontSize = settings.textSize.body * 0.85f, maxLines = lines, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Long-press menu for one notification. */
@Composable
fun NotificationOptionsDialog(
    n: TvNotification,
    ui: NotificationsUi,
    onClose: () -> Unit,
) {
    val first = rememberInitialFocus()
    ChunkyDialog(title = n.title.ifBlank { ui.labelFor(n) }, onDismiss = onClose) {
        TextButton("Open", onClick = { onClose(); ui.onOpen(n) }, fillWidth = true,
            modifier = Modifier.fillMaxWidth().focusRequester(first))
        if (n.clearable) {
            TextButton("Dismiss", onClick = { onClose(); ui.onDismiss(n) }, fillWidth = true, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Every notification, with Dismiss all at the end. */
@Composable
fun AllNotificationsDialog(
    ui: NotificationsUi,
    onDismissAll: () -> Unit,
    onClose: () -> Unit,
) {
    val first = rememberInitialFocus()
    ChunkyDialog(title = "Notifications", onDismiss = onClose) {
        if (!ui.accessGranted || ui.items.isEmpty()) {
            InfoText(
                if (!ui.accessGranted) "Notification access is off. You can turn it on in A11yTV settings."
                else "No notifications"
            )
            TextButton("Close", onClick = onClose, modifier = Modifier.focusRequester(first))
        }
        ui.items.forEachIndexed { i, n ->
            NotificationTile(
                n, ui,
                Modifier
                    .fillMaxWidth()
                    .then(if (i == 0) Modifier.focusRequester(first) else Modifier),
                lines = 3,
            )
        }
        if (ui.items.any { it.clearable }) {
            TextButton("Dismiss all", onClick = onDismissAll, fillWidth = true, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun InfoText(text: String) {
    val settings = LocalLauncherSettings.current
    Text(
        text = text,
        color = settings.palette.onTile,
        fontSize = settings.textSize.body,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
