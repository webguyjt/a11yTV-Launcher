package com.shiftout.a11ytv.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Text
import com.shiftout.a11ytv.ui.theme.LocalLauncherSettings

/**
 * Header for a section that opens and closes. OK toggles it.
 *
 * Arrow right = closed, arrow down = open, and TalkBack hears a heading and a button
 * with "Expanded" or "Collapsed". [summary] (shown only while closed) gives a glance
 * at what's inside, such as "Wi-Fi connected, VPN on".
 */
@Composable
fun AccordionHeader(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    /** False: only as wide as its text (used when headers sit side by side). */
    fill: Boolean = true,
) {
    val settings = LocalLauncherSettings.current
    ChunkySurface(
        onClick = onToggle,
        modifier = if (fill) modifier.fillMaxWidth() else modifier,
        fillWidth = fill,
        extraSemantics = {
            heading()
            role = Role.Button
            stateDescription = if (expanded) "Expanded" else "Collapsed"
            onClick(label = if (expanded) "Collapse" else "Expand") { onToggle(); true }
        },
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                imageVector = if (expanded) Icons.Filled.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                colorFilter = ColorFilter.tint(LocalContentColor.current),
                modifier = Modifier.size(36.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(if (fill) Modifier.weight(1f) else Modifier) {
                Text(title, fontSize = settings.textSize.body, fontWeight = FontWeight.Bold)
                if (summary != null && !expanded) {
                    Text(summary, fontSize = settings.textSize.body * 0.8f)
                }
            }
        }
    }
}
