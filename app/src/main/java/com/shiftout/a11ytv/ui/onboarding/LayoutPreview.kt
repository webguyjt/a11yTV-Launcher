package com.shiftout.a11ytv.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.shiftout.a11ytv.data.AppsDirection
import com.shiftout.a11ytv.data.ClockSide
import com.shiftout.a11ytv.data.LauncherSettings
import com.shiftout.a11ytv.ui.home.FullAppAreaWidth
import com.shiftout.a11ytv.ui.home.maxColumnsFor

/**
 * A small sketch of the chosen layout: a filled block for the clock and sections,
 * outlined boxes for apps. Decorative (the options already say what they do), so it's
 * hidden from TalkBack.
 */
@Composable
fun LayoutPreview(settings: LauncherSettings, modifier: Modifier = Modifier) {
    val p = settings.palette
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier
            .clearAndSetSemantics { }
            .size(320.dp, 180.dp)
            .border(3.dp, p.tileOutline, shape)
            .padding(10.dp)
            .clipToBounds()
    ) {
        val clock = @Composable { m: Modifier -> Box(m.background(p.onTile, RoundedCornerShape(4.dp))) }
        val tile = @Composable { m: Modifier -> Box(m.background(p.tile, RoundedCornerShape(4.dp)).border(2.dp, p.tileOutline, RoundedCornerShape(4.dp))) }

        when (settings.clockSide) {
            ClockSide.LEFT, ClockSide.RIGHT -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (settings.clockSide == ClockSide.LEFT) clock(Modifier.width(80.dp).height(50.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(5) { tile(Modifier.fillMaxWidth().height(22.dp)) }
                }
                if (settings.clockSide == ClockSide.RIGHT) clock(Modifier.width(80.dp).height(50.dp))
            }
            else -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val top = settings.clockSide == ClockSide.TOP
                if (top) clock(Modifier.width(140.dp).height(22.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) { AppsSketch(settings, tile) }
                if (!top) clock(Modifier.width(140.dp).height(22.dp))
            }
        }
    }
}

@Composable
private fun AppsSketch(settings: LauncherSettings, tile: @Composable (Modifier) -> Unit) {
    if (settings.appsDirection == AppsDirection.VERTICAL) {
        val columns = minOf(settings.columns, maxColumnsFor(FullAppAreaWidth, settings.textSize, settings.displayMode))
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(columns) { tile(Modifier.weight(1f).height(if (columns == 1) 22.dp else 30.dp)) }
                }
            }
        }
    } else if (settings.rows == 1) {
        // One row that runs off the edge: the carousel.
        Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(6) { tile(Modifier.width(70.dp).height(50.dp)) }
        }
    } else {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(settings.rows) {
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(5) { tile(Modifier.weight(1f).fillMaxHeight()) }
                }
            }
        }
    }
}
