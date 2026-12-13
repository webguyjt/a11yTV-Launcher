package com.shiftout.a11ytv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text
import com.shiftout.a11ytv.ui.theme.LocalLauncherSettings

/**
 * A big, high-contrast dialog. It's a separate window, so focus is trapped inside it
 * and Back closes it. TalkBack announces [title] as the pane title when it opens.
 */
@Composable
fun ChunkyDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val settings = LocalLauncherSettings.current
    val p = settings.palette
    val shape = RoundedCornerShape(24.dp)
    // Ignore OK until it's pressed fresh inside this dialog. Without this, a long-press
    // that opened the dialog keeps sending repeat presses, and letting go of the button
    // "clicks" whatever option has focus.
    var armed by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .onPreviewKeyEvent { e ->
                    val isSelect = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                    when {
                        !isSelect || armed -> false
                        e.type == KeyEventType.KeyDown && e.nativeKeyEvent.repeatCount == 0 -> {
                            armed = true
                            false
                        }
                        else -> true // a held-over repeat or release: swallow it
                    }
                }
                .fillMaxWidth(0.62f)
                .heightIn(max = 480.dp)
                .background(p.background, shape)
                .border(3.dp, p.tileOutline, shape)
                .padding(24.dp)
                .semantics { paneTitle = title }
        ) {
            Text(
                text = title,
                color = p.onTile,
                fontSize = settings.textSize.heading,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(start = 10.dp, bottom = 8.dp)
                    .semantics { heading() },
            )
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                content = content,
            )
        }
    }
}

/**
 * Dialog with one text field, for naming apps and groups. On the TV, pressing OK on the
 * field opens the on-screen keyboard; Done on the keyboard saves.
 */
@Composable
fun NameDialog(
    title: String,
    initial: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
    resetLabel: String? = null,
    onReset: (() -> Unit)? = null,
) {
    val settings = LocalLauncherSettings.current
    val p = settings.palette
    var text by remember { mutableStateOf(initial) }
    var focused by remember { mutableStateOf(false) }
    val fieldFocus = rememberInitialFocus()
    val save = { if (text.isNotBlank()) onSave(text.trim()) }

    ChunkyDialog(title = title, onDismiss = onDismiss) {
        Text(
            "Name",
            color = p.onTile,
            fontSize = settings.textSize.body,
            modifier = Modifier.padding(start = 10.dp, top = 4.dp),
        )
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            singleLine = true,
            textStyle = TextStyle(color = p.onTile, fontSize = settings.textSize.body, fontWeight = FontWeight.Bold),
            cursorBrush = SolidColor(p.onTile),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { save() }),
            modifier = Modifier
                .padding(10.dp)
                .fillMaxWidth()
                .focusRequester(fieldFocus)
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = "Name" },
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(p.tile, RoundedCornerShape(12.dp))
                        // Same ring colour and weight as every other focus state.
                        .border(
                            if (focused) 6.dp else 2.dp,
                            if (focused) p.focusRing else p.tileOutline,
                            RoundedCornerShape(12.dp),
                        )
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) { inner() }
            },
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton("Save", onClick = save)
            Spacer(Modifier.width(4.dp))
            TextButton("Cancel", onClick = onDismiss)
        }
        if (resetLabel != null && onReset != null) {
            TextButton(resetLabel, onClick = onReset)
        }
    }
}

/**
 * Yes/no confirmation. Focus starts on [cancelLabel], so a stray OK press never
 * triggers the destructive choice.
 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    cancelLabel: String = "Cancel",
) {
    val settings = LocalLauncherSettings.current
    val cancelFocus = rememberInitialFocus()
    ChunkyDialog(title = title, onDismiss = onDismiss) {
        Text(
            message,
            color = settings.palette.onTile,
            fontSize = settings.textSize.body,
            modifier = Modifier.padding(10.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(cancelLabel, onClick = onDismiss, modifier = Modifier.focusRequester(cancelFocus))
            Spacer(Modifier.width(4.dp))
            TextButton(confirmLabel, onClick = onConfirm)
        }
    }
}
