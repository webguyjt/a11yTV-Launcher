package com.shiftout.a11ytv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import com.shiftout.a11ytv.ui.theme.LocalLauncherSettings

private val TileShape = RoundedCornerShape(16.dp)
private val RingShape = RoundedCornerShape(26.dp)
private val RingWidth = 6.dp
private val RingGap = 4.dp

/**
 * The one focusable building block used everywhere in a11yTV.
 *
 * Focus is shown three ways at once, so it never depends on colour alone:
 *  1. A thick ring drawn *outside* the tile, on the background colour, with a gap.
 *     That keeps the ring at 3:1+ against what it actually touches (WCAG 1.4.11),
 *     whatever colour the tile turns.
 *  2. The tile inverts (light on dark becomes dark on light).
 *  3. A small size bump.
 *
 * The ring's space is always reserved, so focusing a tile never shifts the layout.
 * Children are merged into one screen-reader node.
 */
@Composable
fun ChunkySurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    fillWidth: Boolean = false,
    /** Quiet: no fill or outline until focused (used for group headings). */
    quiet: Boolean = false,
    extraSemantics: SemanticsPropertyReceiver.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalLauncherSettings.current.palette
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier
            .graphicsLayer {
                val s = if (focused) 1.03f else 1f
                scaleX = s
                scaleY = s
            }
            .then(if (focused) Modifier.border(RingWidth, palette.focusRing, RingShape) else Modifier)
            .padding(RingWidth + RingGap)
    ) {
        Surface(
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = (if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .semantics(mergeDescendants = true, properties = extraSemantics),
            interactionSource = interactionSource,
            shape = ClickableSurfaceDefaults.shape(shape = TileShape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = if (quiet) palette.background else palette.tile,
                contentColor = palette.onTile,
                focusedContainerColor = palette.focusedTile,
                focusedContentColor = palette.onFocusedTile,
                pressedContainerColor = palette.focusedTile,
                pressedContentColor = palette.onFocusedTile,
            ),
            // We scale the whole box (ring included) ourselves, so turn off Surface's own scale.
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            border = ClickableSurfaceDefaults.border(
                border = if (quiet) Border.None else Border(border = BorderStroke(2.dp, palette.tileOutline), shape = TileShape),
            ),
            content = content,
        )
    }
}
