package com.shiftout.a11ytv.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.tv.material3.Text
import com.shiftout.a11ytv.data.TextSize
import com.shiftout.a11ytv.ui.theme.LocalLauncherSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Big clock with the date underneath. It follows the TV's 12/24-hour setting and locale.
 *
 * It ticks with the system's once-a-minute broadcast (no polling). It is deliberately
 * NOT a live region: TalkBack would otherwise announce the time every minute. People
 * reach it with TalkBack like any other text, and it reads as one phrase,
 * e.g. "8:34 AM, Monday, November 23".
 */
@Composable
fun Clock(modifier: Modifier = Modifier, alignEnd: Boolean = true) {
    val settings = LocalLauncherSettings.current
    val p = settings.palette
    val context = LocalContext.current
    val now by rememberNow()

    val locale = Locale.getDefault()
    val is24 = DateFormat.is24HourFormat(context)
    val fullTimePattern = DateFormat.getBestDateTimePattern(locale, if (is24) "Hm" else "hm")
    // Show AM/PM smaller, beside the digits, so the clock stays big without overflowing.
    val digitsPattern = fullTimePattern.replace("a", "").trim()
    // At the largest text size the long date wraps and crowds the panel, so shorten it
    // on screen ("Mon, Nov 23"). TalkBack always gets the full date.
    val shortDate = settings.textSize == TextSize.LARGEST
    val datePattern = DateFormat.getBestDateTimePattern(locale, if (shortDate) "EEEMMMd" else "EEEEMMMMd")
    val fullDatePattern = DateFormat.getBestDateTimePattern(locale, "EEEEMMMMd")

    val date = Date(now)
    val digits = SimpleDateFormat(digitsPattern, locale).format(date)
    val amPm = if (is24) null else SimpleDateFormat("a", locale).format(date)
    val dateText = SimpleDateFormat(datePattern, locale).format(date)
    val spokenTime = SimpleDateFormat(fullTimePattern, locale).format(date)
    val spokenDate = SimpleDateFormat(fullDatePattern, locale).format(date)
    val spoken = listOfNotNull(
        spokenTime.takeIf { settings.showTime },
        spokenDate.takeIf { settings.showDate },
    ).joinToString(", ")

    // Both hidden in A11yTV settings: no clock at all.
    if (!settings.showTime && !settings.showDate) return

    Column(
        modifier.clearAndSetSemantics { contentDescription = spoken },
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        if (settings.showTime) Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = digits,
                color = p.onTile,
                fontSize = settings.textSize.clock,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            if (amPm != null) {
                Text(
                    text = amPm,
                    color = p.onTile,
                    fontSize = settings.textSize.body,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 8.dp, bottom = 14.dp),
                )
            }
        }
        if (settings.showDate) Text(text = dateText, color = p.onTile, fontSize = settings.textSize.body)
    }
}

/** Current time in millis, refreshed every minute and whenever the time or time zone changes. */
@Composable
private fun rememberNow(): State<Long> {
    val context = LocalContext.current
    val now = remember { mutableLongStateOf(System.currentTimeMillis()) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                now.longValue = System.currentTimeMillis()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        // System broadcasts still reach a not-exported receiver.
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        now.longValue = System.currentTimeMillis()
        onDispose { context.unregisterReceiver(receiver) }
    }
    return now
}
