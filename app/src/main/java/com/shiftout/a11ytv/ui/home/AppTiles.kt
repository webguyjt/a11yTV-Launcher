package com.shiftout.a11ytv.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Text
import com.shiftout.a11ytv.data.DisplayApp
import com.shiftout.a11ytv.data.DisplayMode
import com.shiftout.a11ytv.data.TextOnlyTile
import com.shiftout.a11ytv.ui.components.ChunkySurface
import com.shiftout.a11ytv.ui.theme.LocalLauncherSettings

/**
 * Shared behaviour for an app tile.
 *
 * [movingText] is non-null while this app is in Move mode ("Moving. 3 of 12"). It is a
 * polite live region, so TalkBack announces each new position.
 *
 * TalkBack users get "Move up/down" (or left/right) as accessibility actions, so
 * reordering never depends on Move mode's raw D-pad handling.
 */
private fun appTileSemantics(
    vertical: Boolean,
    showOptions: () -> Unit,
    onMove: (Int) -> Unit,
    spokenLabel: String?,
): SemanticsPropertyReceiver.() -> Unit = {
    role = Role.Button
    // Images only: the name isn't on screen, so give TalkBack the name directly.
    if (spokenLabel != null) contentDescription = spokenLabel
    onLongClick(label = "App options") { showOptions(); true }
    customActions = listOf(
        CustomAccessibilityAction(if (vertical) "Move up" else "Move left") { onMove(-1); true },
        CustomAccessibilityAction(if (vertical) "Move down" else "Move right") { onMove(1); true },
    )
}

/**
 * How big a card is. [width] null = fill the column. [contentHeight] null = as tall as
 * it needs ([minContentHeight] at least). [imageHeight] null = image fills the width (16:9).
 */
data class CardSize(
    val width: Dp?,
    val contentHeight: Dp?,
    val minContentHeight: Dp,
    val imageHeight: Dp?,
    val labelLines: Int,
)

/** What a tile shows, from the "App tiles" setting. An app with no image always shows its name. */
private class TileContent(app: DisplayApp, mode: DisplayMode) {
    val showImage = mode != DisplayMode.TEXT_ONLY && app.app.image != null
    val showName = mode != DisplayMode.IMAGES_ONLY || app.app.image == null
    val imageOnly = showImage && !showName
    /** Text-only tiles size from the text; App image size doesn't apply to them. */
    val textOnly = mode == DisplayMode.TEXT_ONLY
}

/**
 * One app in a list: optional banner, then the name. With Images only, the tile shrinks
 * to fit the image instead of stretching across the list.
 */
@Composable
fun AppRow(
    app: DisplayApp,
    movingText: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMove: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = LocalLauncherSettings.current
    val content = TileContent(app, settings.displayMode)
    val stretch = !content.imageOnly

    ChunkySurface(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = if (stretch) modifier.fillMaxWidth() else modifier,
        fillWidth = stretch,
        extraSemantics = appTileSemantics(
            vertical = true, onLongClick, onMove, spokenLabel = if (content.showName) null else app.label,
        ),
    ) {
        Row(
            (if (stretch) Modifier.fillMaxWidth() else Modifier)
                .heightIn(min = if (content.textOnly) TextOnlyTile.rowMinHeight else settings.tileSize.minHeight)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (content.showImage) {
                // Images only: a bigger banner fills the row's height.
                val imageHeight = if (content.imageOnly) settings.tileSize.minHeight - 24.dp else settings.tileSize.thumbHeight
                Box(
                    Modifier
                        .height(imageHeight)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    // Decorative: the name (shown, or spoken) is the accessible name.
                    Image(bitmap = app.app.image!!, contentDescription = null, contentScale = ContentScale.Fit)
                }
                if (content.showName || movingText != null) Spacer(Modifier.width(20.dp))
            }
            val textModifier = if (stretch) Modifier.weight(1f) else Modifier
            Column(textModifier) {
                if (content.showName) {
                    Text(
                        text = app.label,
                        fontSize = settings.textSize.body,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                MovingText(movingText)
            }
            if (movingText != null) MoveIcon(vertical = true)
        }
    }
}

/**
 * One app as a card: banner on top (if shown), name underneath. The layout decides the
 * size ([size]): fixed width in a carousel, the column's width in a grid, or a size
 * worked out so a set number of rows fill the screen. [listActions] picks "Move up/down"
 * vs "Move left/right" for TalkBack.
 */
@Composable
fun AppCard(
    app: DisplayApp,
    movingText: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMove: (Int) -> Unit,
    size: CardSize,
    modifier: Modifier = Modifier,
) {
    val settings = LocalLauncherSettings.current
    val content = TileContent(app, settings.displayMode)

    ChunkySurface(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = if (size.width != null) modifier.width(size.width) else modifier.fillMaxWidth(),
        fillWidth = true,
        extraSemantics = appTileSemantics(
            vertical = false, onLongClick, onMove, spokenLabel = if (content.showName) null else app.label,
        ),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .then(if (size.contentHeight != null) Modifier.height(size.contentHeight) else Modifier.heightIn(min = size.minContentHeight))
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (content.showImage) {
                Box(
                    (if (size.imageHeight != null) Modifier.height(size.imageHeight) else Modifier.fillMaxWidth())
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(bitmap = app.app.image!!, contentDescription = null, contentScale = ContentScale.Fit)
                }
                if (content.showName || movingText != null) Spacer(Modifier.height(10.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (movingText != null) MoveIcon(vertical = false)
                if (content.showName) {
                    Text(
                        text = app.label,
                        fontSize = settings.textSize.body,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = size.labelLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            MovingText(movingText)
        }
    }
}

@Composable
private fun MovingText(text: String?) {
    if (text == null) return
    Text(
        text = text,
        fontSize = LocalLauncherSettings.current.textSize.body * 0.8f,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Arrows shown while moving, so the state is visible as well as spoken. */
@Composable
private fun MoveIcon(vertical: Boolean) {
    Image(
        imageVector = if (vertical) Icons.Filled.SwapVert else Icons.Filled.SwapHoriz,
        contentDescription = null,
        colorFilter = ColorFilter.tint(LocalContentColor.current),
        modifier = Modifier.padding(horizontal = 8.dp).size(40.dp),
    )
}
