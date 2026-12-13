package com.shiftout.a11ytv.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Text
import com.shiftout.a11ytv.data.ConnectionType
import com.shiftout.a11ytv.data.InfoSection
import com.shiftout.a11ytv.data.NetworkStatus
import com.shiftout.a11ytv.data.TextSize
import com.shiftout.a11ytv.ui.components.AccordionHeader
import com.shiftout.a11ytv.ui.components.ChunkySurface
import com.shiftout.a11ytv.ui.theme.LocalLauncherSettings

/**
 * Clock side of the vertical layout: time and date, then the Notifications, Settings and
 * Internet sections. It scrolls when open sections make it taller than the screen; moving
 * focus down scrolls things into view.
 */
@Composable
fun SidePanel(
    info: InfoPanelUi,
    alignEnd: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Clock(Modifier.fillMaxWidth().padding(horizontal = 10.dp), alignEnd = alignEnd)
        InfoSections(info, maxNotifications = 3, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
    }
}

/** Everything the sections under the clock need. */
class InfoPanelUi(
    val network: NetworkStatus?,
    val notifications: NotificationsUi,
    val expanded: Set<InfoSection>,
    val onToggle: (InfoSection) -> Unit,
    val onOpenTvSettings: () -> Unit,
    val onOpenLauncherSettings: () -> Unit,
    val onOpenNetworkSettings: () -> Unit,
    val onOpenVpnSettings: () -> Unit,
    /** Opens a menu from the icon row (clock at the top or bottom). */
    val onOpenMenu: (StripMenu) -> Unit,
)

/**
 * Notifications, Settings and Internet. Each opens and closes; all start closed, and
 * close again when you press Home. Notifications is left out if it's turned off in
 * A11yTV settings.
 * (With the clock at the top or bottom, an icon row replaces these: see [IconStrip].)
 */
@Composable
fun InfoSections(
    info: InfoPanelUi,
    maxNotifications: Int,
    modifier: Modifier = Modifier,
) {
    val n = info.notifications
    val (netIcon, netText) = internetStatusOf(info.network)
    val (vpnIcon, vpnText) = vpnStatusOf(info.network)
    val count = n.items.size

    // Each section: what its heading says, and what it shows when open.
    val sections = buildList<Section> {
        if (n.show) add(Section(
            id = InfoSection.NOTIFICATIONS,
            title = if (n.accessGranted && count > 0) "Notifications ($count)" else "Notifications",
            summary = null,
        ) { m -> NotificationsContent(n, maxNotifications, m) })
        add(Section(InfoSection.SETTINGS, "Settings", null) { m ->
            Column(m) {
                TvSettingsButton(info.onOpenTvSettings, Modifier.fillMaxWidth(), fillWidth = true)
                LauncherSettingsButton(info.onOpenLauncherSettings, Modifier.fillMaxWidth(), fillWidth = true)
            }
        })
        add(Section(InfoSection.INTERNET, "Internet", "$netText, $vpnText") { m ->
            Column(m) {
                StatusRow(netIcon, netText, Modifier.padding(start = 12.dp, top = 8.dp, end = 10.dp))
                StatusRow(vpnIcon, vpnText, Modifier.padding(start = 12.dp, top = 8.dp, end = 10.dp))
            }
        })
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        sections.forEach { sec ->
            val open = sec.id in info.expanded
            AccordionHeader(
                title = sec.title,
                expanded = open,
                onToggle = { info.onToggle(sec.id) },
                summary = sec.summary,
            )
            if (open) sec.content(Modifier.fillMaxWidth().padding(start = 24.dp))
        }
    }
}

private class Section(
    val id: InfoSection,
    val title: String,
    val summary: String?,
    val content: @Composable (Modifier) -> Unit,
)

/** Opens the Google TV Settings app (not A11yTV's own settings). */
@Composable
fun TvSettingsButton(onClick: () -> Unit, modifier: Modifier = Modifier, fillWidth: Boolean = false) {
    val settings = LocalLauncherSettings.current
    ChunkySurface(
        onClick = onClick,
        modifier = modifier,
        fillWidth = fillWidth,
        extraSemantics = { role = Role.Button },
    ) {
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PanelIcon(Icons.Filled.Tv, LocalContentColor.current)
            Spacer(Modifier.width(16.dp))
            Text("TV settings", fontSize = settings.textSize.body, fontWeight = FontWeight.Bold)
        }
    }
}

/** A11yTV's own settings. */
@Composable
fun LauncherSettingsButton(onClick: () -> Unit, modifier: Modifier = Modifier, fillWidth: Boolean = false) {
    val settings = LocalLauncherSettings.current
    ChunkySurface(
        onClick = onClick,
        modifier = modifier,
        fillWidth = fillWidth,
        extraSemantics = { role = Role.Button },
    ) {
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PanelIcon(Icons.Filled.Settings, LocalContentColor.current)
            Spacer(Modifier.width(16.dp))
            Text("A11yTV settings", fontSize = settings.textSize.body, fontWeight = FontWeight.Bold)
        }
    }
}

fun internetStatusOf(network: NetworkStatus?): Pair<ImageVector, String> = when {
    network == null -> Icons.Filled.Wifi to "Checking connection"
    network.connection == ConnectionType.NONE -> Icons.Filled.WifiOff to "Not connected"
    !network.hasInternet -> Icons.Filled.CloudOff to "Connected, no internet"
    network.connection == ConnectionType.ETHERNET -> Icons.Filled.Lan to "Ethernet connected"
    network.connection == ConnectionType.WIFI -> Icons.Filled.Wifi to "Wi-Fi connected"
    else -> Icons.Filled.Wifi to "Connected"
}

fun vpnStatusOf(network: NetworkStatus?): Pair<ImageVector, String> {
    val on = network?.vpnActive == true
    return (if (on) Icons.Filled.VpnLock else Icons.Filled.LockOpen) to when {
        network == null -> "Checking VPN"
        on -> "VPN on"
        else -> "VPN off"
    }
}

@Composable
fun StatusRow(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    val settings = LocalLauncherSettings.current
    val color = settings.palette.onTile
    // At the largest size, status text steps down one size so the panel still fits.
    val size = if (settings.textSize == TextSize.LARGEST) TextSize.LARGER.body else settings.textSize.body
    Row(
        modifier.semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PanelIcon(icon, color)
        Spacer(Modifier.width(16.dp))
        Text(text, color = color, fontSize = size, fontWeight = FontWeight.Bold)
    }
}

/** Icons are decorative: the words next to them carry the meaning. */
@Composable
private fun PanelIcon(icon: ImageVector, color: Color, size: Dp = 40.dp) {
    Image(
        imageVector = icon,
        contentDescription = null,
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(size),
    )
}
