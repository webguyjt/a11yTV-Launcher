package com.shiftout.a11ytv.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.shiftout.a11ytv.data.AppsDirection
import com.shiftout.a11ytv.data.ClockSide
import com.shiftout.a11ytv.data.DisplayApp
import com.shiftout.a11ytv.data.DisplayMode
import com.shiftout.a11ytv.data.LauncherSettings
import com.shiftout.a11ytv.data.ResolvedGroup
import com.shiftout.a11ytv.data.TextOnlyTile
import com.shiftout.a11ytv.data.TextSize
import kotlin.math.floor

/** Width of the clock column when the clock is on the left or right. */
private val SidePanelWidth = 340.dp
/** Gap between tiles (the focus ring already adds space around each one). */
private val TileGap = 2.dp
/** Space taken by the focus ring (10dp each side) plus the tile's 2dp border on each side. */
private val TileChrome = 24.dp

/**
 * How a tile is drawn and how Move mode's arrow keys move it.
 * [card] null = a list row. [moveDeltas] maps each arrow to how far it moves the app;
 * arrows not listed are swallowed in Move mode so focus can't wander off.
 */
class TileSpec(val card: CardSize?, val moveDeltas: Map<Key, Int>)

private val ListSpec = TileSpec(null, mapOf(Key.DirectionUp to -1, Key.DirectionDown to 1))

private fun gridDeltas(perRow: Int) = mapOf(
    Key.DirectionLeft to -1, Key.DirectionRight to 1,
    Key.DirectionUp to -perRow, Key.DirectionDown to perRow,
)

/** Narrowest a column can be and still show an app's name at this text size. */
fun minColumnWidth(textSize: TextSize, mode: DisplayMode): Dp =
    if (mode == DisplayMode.IMAGES_ONLY) 150.dp else when (textSize) {
        TextSize.SMALL -> 170.dp
        TextSize.MEDIUM -> 190.dp
        TextSize.DEFAULT -> 210.dp
        TextSize.LARGER -> 250.dp
        TextSize.LARGEST -> 290.dp
    }

/** Most columns that fit in [width] at this text size (1-4). */
fun maxColumnsFor(width: Dp, textSize: TextSize, mode: DisplayMode): Int =
    floor((width + TileGap) / (minColumnWidth(textSize, mode) + TileGap)).toInt().coerceIn(1, 4)

/** Full width of the app area when the clock is at the top or bottom (960dp screen minus safe area). */
val FullAppAreaWidth: Dp = 864.dp

/** Whether App image size applies in the current layout (it doesn't where tiles are sized automatically). */
fun imageSizeApplies(s: LauncherSettings): Boolean = s.displayMode != DisplayMode.TEXT_ONLY && (
    s.clockSide.isSide ||
        (s.appsDirection == AppsDirection.VERTICAL && s.columns == 1) ||
        (s.appsDirection == AppsDirection.HORIZONTAL && s.rows == 1)
    )

typealias AppItem = @Composable (DisplayApp, Int, Int, TileSpec) -> Unit
typealias GroupHeaderItem = @Composable (ResolvedGroup, Boolean) -> Unit

// ---------------------------------------------------------------------------
// Clock on the left or right: apps in a vertical list on the other side.
// ---------------------------------------------------------------------------

@Composable
fun SideLayout(
    groups: List<ResolvedGroup>,
    loading: Boolean,
    settings: LauncherSettings,
    info: InfoPanelUi,
    collapsed: Set<String>,
    listState: LazyListState,
    appItem: AppItem,
    groupHeader: GroupHeaderItem,
) {
    val clockLeft = settings.clockSide == ClockSide.LEFT
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        if (clockLeft) SidePanel(info, alignEnd = false, Modifier.width(SidePanelWidth).fillMaxHeight())
        Box(Modifier.weight(1f).fillMaxHeight()) {
            AppsOrMessage(groups, loading, settings) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(TileGap),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    groupedRows(groups, collapsed, groupHeader) { g ->
                        itemsIndexed(g.apps, key = { _, a -> a.key }) { i, a -> appItem(a, i, g.apps.size, ListSpec) }
                    }
                }
            }
        }
        if (!clockLeft) SidePanel(info, alignEnd = true, Modifier.width(SidePanelWidth).fillMaxHeight())
    }
}

// ---------------------------------------------------------------------------
// Clock at the top or bottom: apps get the full width, in columns or rows.
// ---------------------------------------------------------------------------

@Composable
fun StackedLayout(
    groups: List<ResolvedGroup>,
    loading: Boolean,
    settings: LauncherSettings,
    info: InfoPanelUi,
    collapsed: Set<String>,
    listState: LazyListState,
    appItem: AppItem,
    groupHeader: GroupHeaderItem,
) {
    val top = settings.clockSide == ClockSide.TOP
    Column(Modifier.fillMaxSize()) {
        if (top) {
            ClockStrip(info, alignBottom = false)
            Spacer(Modifier.height(12.dp))
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AppsOrMessage(groups, loading, settings) {
                when {
                    settings.appsDirection == AppsDirection.VERTICAL ->
                        ColumnsGrid(groups, settings, collapsed, listState, appItem, groupHeader)
                    settings.rows == 1 ->
                        Carousels(groups, settings, collapsed, listState, appItem, groupHeader)
                    else ->
                        WrappedRows(groups, settings, collapsed, listState, appItem, groupHeader)
                }
            }
        }
        if (!top) {
            Spacer(Modifier.height(12.dp))
            ClockStrip(info, alignBottom = true)
        }
    }
}

/**
 * One slim row: the clock, then the bell, gear, Wi-Fi and lock buttons. Each button
 * opens its own menu, so nothing here grows and pushes the apps around.
 */
@Composable
private fun ClockStrip(info: InfoPanelUi, alignBottom: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Clock(Modifier.padding(horizontal = 10.dp), alignEnd = false)
        IconStrip(info)
    }
}

/**
 * 1-4 columns that scroll down. The count is capped by what fits at the current text
 * size, so names never get squeezed. One column is the same list as the side layouts.
 */
@Composable
private fun ColumnsGrid(
    groups: List<ResolvedGroup>,
    settings: LauncherSettings,
    collapsed: Set<String>,
    listState: LazyListState,
    appItem: AppItem,
    groupHeader: GroupHeaderItem,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = minOf(settings.columns, maxColumnsFor(maxWidth, settings.textSize, settings.displayMode))
        val textOnly = settings.displayMode == DisplayMode.TEXT_ONLY
        val spec = if (columns == 1) ListSpec else TileSpec(
            card = CardSize(
                width = null,
                contentHeight = null,
                minContentHeight = if (textOnly) TextOnlyTile.cardMinHeight else 0.dp,
                imageHeight = null,
                labelLines = 2,
            ),
            moveDeltas = gridDeltas(columns),
        )
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(TileGap),
            modifier = Modifier.fillMaxSize(),
        ) {
            groupedRows(groups, collapsed, groupHeader) { g -> chunkedRows(g, columns, spec, appItem) }
        }
    }
}

/** One sideways carousel per group (Rows = 1). Apps past the edge scroll into view. */
@Composable
private fun Carousels(
    groups: List<ResolvedGroup>,
    settings: LauncherSettings,
    collapsed: Set<String>,
    listState: LazyListState,
    appItem: AppItem,
    groupHeader: GroupHeaderItem,
) {
    val textOnly = settings.displayMode == DisplayMode.TEXT_ONLY
    val spec = TileSpec(
        card = CardSize(
            width = if (textOnly) TextOnlyTile.cardWidth else settings.tileSize.cardWidth,
            contentHeight = null,
            minContentHeight = if (textOnly) TextOnlyTile.cardMinHeight else settings.tileSize.minHeight,
            imageHeight = null,
            labelLines = 3,
        ),
        moveDeltas = mapOf(Key.DirectionLeft to -1, Key.DirectionRight to 1),
    )
    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        visibleGroups(groups).forEachIndexed { gi, g ->
            item(key = g.group.id) {
                Column {
                    if (g.group.showName) groupHeader(g, gi == 0)
                    if (!isCollapsed(g, collapsed)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                            itemsIndexed(g.apps, key = { _, a -> a.key }) { i, a -> appItem(a, i, g.apps.size, spec) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Rows = 2-4: tiles are sized so that many rows fill the app area, and apps wrap onto
 * the next row instead of going off screen. Scroll down for more.
 *
 * Group names take some height too, so with names shown it's "about" that many rows.
 */
@Composable
private fun WrappedRows(
    groups: List<ResolvedGroup>,
    settings: LauncherSettings,
    collapsed: Set<String>,
    listState: LazyListState,
    appItem: AppItem,
    groupHeader: GroupHeaderItem,
) {
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val mode = settings.displayMode
        val textOnly = mode == DisplayMode.TEXT_ONLY
        val showsName = mode != DisplayMode.IMAGES_ONLY
        val headingAllowance = if (groups.any { it.group.showName }) with(density) { (settings.textSize.heading * 1.5f).toDp() } else 0.dp
        val rowHeight = ((maxHeight - headingAllowance) / settings.rows - TileGap).coerceAtLeast(72.dp)
        val contentHeight = rowHeight - TileChrome
        val labelHeight = if (showsName) with(density) { (settings.textSize.body * 1.3f).toDp() } + 10.dp else 0.dp
        val imageHeight = (contentHeight - 28.dp - labelHeight).coerceAtLeast(32.dp)
        // With names shown, cards are at least wide enough for a name at this text size.
        val imageWidth = imageHeight * (16f / 9f) + 28.dp + TileChrome
        val cardWidth = when {
            textOnly -> TextOnlyTile.cardWidth
            showsName -> maxOf(imageWidth, minColumnWidth(settings.textSize, mode))
            else -> imageWidth
        }
        val perRow = floor((maxWidth + TileGap) / (cardWidth + TileGap)).toInt().coerceAtLeast(1)
        val spec = TileSpec(
            card = CardSize(
                width = cardWidth, // outer width, ring space included
                contentHeight = contentHeight,
                minContentHeight = 0.dp,
                imageHeight = if (textOnly) null else imageHeight,
                labelLines = if (textOnly) 2 else 1,
            ),
            moveDeltas = gridDeltas(perRow),
        )
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(TileGap),
            modifier = Modifier.fillMaxSize(),
        ) {
            groupedRows(groups, collapsed, groupHeader) { g -> chunkedRows(g, perRow, spec, appItem, fill = false) }
        }
    }
}

// ---------------------------------------------------------------------------
// Shared pieces
// ---------------------------------------------------------------------------

private fun isCollapsed(g: ResolvedGroup, collapsed: Set<String>) = g.group.canCollapse && g.group.id in collapsed
private fun visibleGroups(groups: List<ResolvedGroup>) = groups.filter { it.apps.isNotEmpty() }

/** For each group with apps: its heading (or a gap if the name is hidden), then its apps unless collapsed. */
private fun LazyListScope.groupedRows(
    groups: List<ResolvedGroup>,
    collapsed: Set<String>,
    groupHeader: GroupHeaderItem,
    apps: LazyListScope.(ResolvedGroup) -> Unit,
) {
    visibleGroups(groups).forEachIndexed { gi, g ->
        if (g.group.showName) {
            item(key = "h:${g.group.id}") { groupHeader(g, gi == 0) }
        } else if (gi > 0) {
            // Hidden names still get a gap, so groups stay visually separate.
            item(key = "s:${g.group.id}") { Spacer(Modifier.height(20.dp)) }
        }
        if (!isCollapsed(g, collapsed)) apps(g)
    }
}

/** A group's apps, [perRow] to a row. [fill] stretches tiles to share the row's width equally. */
private fun LazyListScope.chunkedRows(
    g: ResolvedGroup,
    perRow: Int,
    spec: TileSpec,
    appItem: AppItem,
    fill: Boolean = true,
) {
    if (perRow == 1 && spec.card == null) {
        itemsIndexed(g.apps, key = { _, a -> a.key }) { i, a -> appItem(a, i, g.apps.size, spec) }
        return
    }
    g.apps.chunked(perRow).forEachIndexed { row, chunk ->
        item(key = "r:${g.group.id}:$row") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                chunk.forEachIndexed { j, a ->
                    val index = row * perRow + j
                    if (fill) {
                        Box(Modifier.weight(1f)) { appItem(a, index, g.apps.size, spec) }
                    } else {
                        appItem(a, index, g.apps.size, spec)
                    }
                }
                // Keep the last row's tiles the same width as the rows above.
                if (fill) repeat(perRow - chunk.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun AppsOrMessage(
    groups: List<ResolvedGroup>,
    loading: Boolean,
    settings: LauncherSettings,
    content: @Composable () -> Unit,
) {
    if (groups.all { it.apps.isEmpty() }) {
        Text(
            text = if (loading) "Loading apps…" else "No apps found.",
            color = settings.palette.onTile,
            fontSize = settings.textSize.body,
            modifier = Modifier
                .padding(start = 10.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    } else {
        content()
    }
}
