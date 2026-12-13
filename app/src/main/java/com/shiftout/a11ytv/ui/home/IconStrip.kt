package com.shiftout.a11ytv.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Text
import com.shiftout.a11ytv.ui.components.ChunkyDialog
import com.shiftout.a11ytv.ui.components.ChunkySurface
import com.shiftout.a11ytv.ui.components.TextButton
import com.shiftout.a11ytv.ui.components.rememberInitialFocus
import com.shiftout.a11ytv.ui.theme.LocalLauncherSettings

/** The menus the icon row opens (clock at the top or bottom). */
enum class StripMenu { NOTIFICATIONS, SETTINGS, WIFI, VPN }

/**
 * Bell, gear, Wi-Fi and lock in a row beside the clock. Each opens its own menu.
 *
 * The icons are the visible labels, so each button has a spoken name with its state
 * ("Notifications, 3", "Wi-Fi connected", "VPN off"). The Wi-Fi and lock icons change
 * with the state (crossed-out Wi-Fi, open lock), and the bell shows its count as text.
 */
@Composable
fun IconStrip(info: InfoPanelUi, modifier: Modifier = Modifier) {
    val n = info.notifications
    val count = n.items.size
    val (netIcon, netText) = internetStatusOf(info.network)
    val (vpnIcon, vpnText) = vpnStatusOf(info.network)

    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (n.show) {
            StripIconButton(
                icon = Icons.Filled.Notifications,
                spokenLabel = when {
                    !n.accessGranted -> "Notifications, access off"
                    count == 0 -> "Notifications, none"
                    else -> "Notifications, $count"
                },
                badge = if (n.accessGranted && count > 0) "$count" else null,
                onClick = { info.onOpenMenu(StripMenu.NOTIFICATIONS) },
            )
        }
        StripIconButton(Icons.Filled.Settings, "Settings", onClick = { info.onOpenMenu(StripMenu.SETTINGS) })
        StripIconButton(netIcon, netText, onClick = { info.onOpenMenu(StripMenu.WIFI) })
        StripIconButton(vpnIcon, vpnText, onClick = { info.onOpenMenu(StripMenu.VPN) })
    }
}

@Composable
private fun StripIconButton(
    icon: ImageVector,
    spokenLabel: String,
    onClick: () -> Unit,
    badge: String? = null,
) {
    val settings = LocalLauncherSettings.current
    ChunkySurface(
        onClick = onClick,
        extraSemantics = {
            role = Role.Button
            contentDescription = spokenLabel
        },
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(
                imageVector = icon,
                contentDescription = null,
                colorFilter = ColorFilter.tint(LocalContentColor.current),
                modifier = Modifier.size(44.dp),
            )
            if (badge != null) {
                Spacer(Modifier.width(8.dp))
                Text(badge, fontSize = settings.textSize.body, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Gear: TV settings and A11yTV settings. */
@Composable
fun SettingsMenuDialog(info: InfoPanelUi, onClose: () -> Unit) {
    val first = rememberInitialFocus()
    ChunkyDialog(title = "Settings", onDismiss = onClose) {
        TvSettingsButton({ onClose(); info.onOpenTvSettings() }, Modifier.fillMaxWidth().focusRequester(first), fillWidth = true)
        LauncherSettingsButton({ onClose(); info.onOpenLauncherSettings() }, Modifier.fillMaxWidth(), fillWidth = true)
    }
}

/** Wi-Fi: connection status, and the TV's network settings. */
@Composable
fun NetworkDialog(info: InfoPanelUi, onClose: () -> Unit) {
    val (icon, text) = internetStatusOf(info.network)
    StatusDialog("Internet", icon, text, "Open network settings", { onClose(); info.onOpenNetworkSettings() }, onClose)
}

/** Lock: VPN status, and the TV's VPN settings. */
@Composable
fun VpnDialog(info: InfoPanelUi, onClose: () -> Unit) {
    val (icon, text) = vpnStatusOf(info.network)
    StatusDialog("VPN", icon, text, "Open VPN settings", { onClose(); info.onOpenVpnSettings() }, onClose)
}

@Composable
private fun StatusDialog(
    title: String,
    icon: ImageVector,
    status: String,
    actionLabel: String,
    onAction: () -> Unit,
    onClose: () -> Unit,
) {
    val first = rememberInitialFocus()
    ChunkyDialog(title = title, onDismiss = onClose) {
        Box(Modifier.padding(bottom = 8.dp)) { StatusRow(icon, status, Modifier.padding(horizontal = 10.dp)) }
        TextButton(actionLabel, onClick = onAction, fillWidth = true, modifier = Modifier.fillMaxWidth().focusRequester(first))
        TextButton("Close", onClick = onClose, fillWidth = true, modifier = Modifier.fillMaxWidth())
    }
}
