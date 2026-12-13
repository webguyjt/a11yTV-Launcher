package com.shiftout.a11ytv.data

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shiftout.a11ytv.ui.theme.A11yPalette

enum class DisplayMode(val label: String) {
    TEXT_ONLY("Text only"),
    TEXT_AND_IMAGE("Text and images"),
    /** Banners only. The name is still the spoken label, and apps with no image show their name. */
    IMAGES_ONLY("Images only"),
}

/**
 * How apps are arranged when the clock is at the top or bottom.
 * (Names are kept from earlier versions so saved settings still load.)
 */
enum class AppsDirection(val label: String) {
    /** A grid of 1-4 columns that scrolls down. */
    VERTICAL("Columns"),
    /** 1 row: a carousel per group. 2-4 rows: tiles sized so that many rows fill the screen, wrapping. */
    HORIZONTAL("Rows"),
}

/**
 * Where the clock and the sections under it sit. Left or Right puts the apps in a
 * vertical list on the other side; Top or Bottom gives the apps the full width.
 */
enum class ClockSide(val label: String) {
    LEFT("Left"),
    RIGHT("Right"),
    TOP("Top"),
    BOTTOM("Bottom");

    val isSide: Boolean get() = this == LEFT || this == RIGHT
}

/** Choices for the column and row counts. */
val LayoutCounts = listOf(1, 2, 3, 4)

/**
 * App image size (shown as "App image size"; hidden when tiles are text only).
 * Vertical list uses [minHeight] and [thumbHeight] per row; horizontal rows use [cardWidth].
 * Text-only tiles ignore this and size themselves from the text: see [TextOnlyTile].
 */
enum class TileSize(val label: String, val minHeight: Dp, val thumbHeight: Dp, val cardWidth: Dp) {
    SMALL("Small", minHeight = 56.dp, thumbHeight = 40.dp, cardWidth = 150.dp),
    MEDIUM("Medium", minHeight = 68.dp, thumbHeight = 48.dp, cardWidth = 176.dp),
    LARGE("Large", minHeight = 80.dp, thumbHeight = 56.dp, cardWidth = 200.dp),
    EXTRA_LARGE("Extra large", minHeight = 104.dp, thumbHeight = 72.dp, cardWidth = 240.dp),
    HUGE("Huge", minHeight = 132.dp, thumbHeight = 96.dp, cardWidth = 300.dp),
}

/** Fixed sizes for text-only tiles, which grow with the text rather than an image size. */
object TextOnlyTile {
    val rowMinHeight: Dp = 64.dp
    val cardWidth: Dp = 240.dp
    val cardMinHeight: Dp = 96.dp
}

/** The sections under the clock. All start closed, and close again when you press Home. */
enum class InfoSection { NOTIFICATIONS, SETTINGS, INTERNET }

/**
 * Sizes are in sp, so the system font-size setting still scales on top of these.
 * DEFAULT keeps its name so saved settings still load; it's shown as "Large".
 */
enum class TextSize(val label: String, val body: TextUnit, val heading: TextUnit, val clock: TextUnit) {
    SMALL("Small", body = 20.sp, heading = 30.sp, clock = 72.sp),
    MEDIUM("Medium", body = 23.sp, heading = 34.sp, clock = 80.sp),
    DEFAULT("Large (default)", body = 26.sp, heading = 40.sp, clock = 88.sp),
    LARGER("Larger", body = 32.sp, heading = 46.sp, clock = 100.sp),
    LARGEST("Largest", body = 40.sp, heading = 54.sp, clock = 112.sp),
}

data class LauncherSettings(
    /** The palette showing right now. With [seasonal] on, it's the one for today's date. */
    val palette: A11yPalette = A11yPalette.HIGH_CONTRAST_DARK,
    /** The fixed theme the person picked (used when [seasonal] is off). */
    val chosenPalette: A11yPalette = A11yPalette.HIGH_CONTRAST_DARK,
    /** Seasonal theme: changes by date (Christmas, Halloween, seasons and more). */
    val seasonal: Boolean = false,
    val displayMode: DisplayMode = DisplayMode.TEXT_AND_IMAGE,
    val tileSize: TileSize = TileSize.EXTRA_LARGE,
    val textSize: TextSize = TextSize.DEFAULT,
    val appsDirection: AppsDirection = AppsDirection.VERTICAL,
    val clockSide: ClockSide = ClockSide.RIGHT,
    val showNotifications: Boolean = true,
    val showTime: Boolean = true,
    val showDate: Boolean = true,
    /** Columns, when the clock is top/bottom and apps are in columns. May be capped by text size. */
    val columns: Int = 2,
    /** Rows on screen, when the clock is top/bottom and apps are in rows. 1 = carousel. */
    val rows: Int = 1,
    /** False until the first-time setup walkthrough is finished or skipped. */
    val onboardingDone: Boolean = false,
)
