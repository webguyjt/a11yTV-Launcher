package com.shiftout.a11ytv.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Text
import com.shiftout.a11ytv.ui.theme.LocalLauncherSettings

/**
 * A FocusRequester that grabs focus once the composable is on screen. Waits a frame
 * first, because a just-opened dialog window isn't ready to take focus immediately.
 */
@Composable
fun rememberInitialFocus(): FocusRequester {
    val requester = remember { FocusRequester() }
    LaunchedEffect(requester) {
        repeat(3) {
            withFrameNanos { }
            if (runCatching { requester.requestFocus() }.isSuccess) return@LaunchedEffect
        }
    }
    return requester
}

/** A plain text button. [spokenLabel] gives screen readers more context when the visible text is short. */
@Composable
fun TextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    spokenLabel: String? = null,
    fillWidth: Boolean = false,
) {
    val settings = LocalLauncherSettings.current
    ChunkySurface(
        onClick = onClick,
        modifier = modifier,
        fillWidth = fillWidth,
        extraSemantics = {
            role = Role.Button
            if (spokenLabel != null) contentDescription = spokenLabel
        },
    ) {
        Text(
            text = text,
            fontSize = settings.textSize.body,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        )
    }
}

/** An on/off option with a visible check box, exposed to TalkBack as a check box. */
@Composable
fun ToggleButton(
    text: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
) {
    val settings = LocalLauncherSettings.current
    ChunkySurface(
        onClick = onToggle,
        modifier = modifier,
        fillWidth = fillWidth,
        extraSemantics = {
            role = Role.Checkbox
            toggleableState = ToggleableState(checked)
        },
    ) {
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CheckIndicator(checked)
            Spacer(Modifier.width(16.dp))
            Text(text, fontSize = settings.textSize.body, fontWeight = FontWeight.Bold)
        }
    }
}

/** Box with a tick vs. an empty box: on/off never relies on colour. */
@Composable
fun CheckIndicator(checked: Boolean) {
    val color = LocalContentColor.current
    Box(
        Modifier
            .size(32.dp)
            .border(4.dp, color, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Image(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                colorFilter = ColorFilter.tint(color),
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

/** Filled vs. empty circle for single-choice options. */
@Composable
fun RadioIndicator(selected: Boolean) {
    val color = LocalContentColor.current
    Box(
        Modifier
            .size(32.dp)
            .border(4.dp, color, CircleShape)
            .padding(8.dp)
    ) {
        if (selected) Box(Modifier.fillMaxSize().background(color, CircleShape))
    }
}
