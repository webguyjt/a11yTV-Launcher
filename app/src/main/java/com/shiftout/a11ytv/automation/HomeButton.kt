package com.shiftout.a11ytv.automation

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.shiftout.a11ytv.MainActivity

/**
 * Making the remote's Home button open a11yTV.
 *
 * Google TV ignores the default Home app setting: the Home button always opens Google TV's
 * own home screen. So, like other TV launchers, a11yTV watches (through its accessibility
 * service) for Google TV's home screen to appear and opens itself on top straight away.
 *
 * The on/off choice is kept in plain SharedPreferences so the accessibility service can read
 * it instantly on every event.
 */
object HomeButton {
    /** Stock home screens a11yTV replaces. */
    val STOCK_LAUNCHERS = setOf(
        "com.google.android.apps.tv.launcherx", // Google TV
        "com.google.android.tvlauncher",        // Android TV
        "com.google.android.leanbacklauncher",  // older Android TV
    )

    private const val PREFS = "a11ytv_home_button"
    private const val KEY_ON = "take_over"
    private const val DEBOUNCE_MS = 1_000L
    private var lastLaunch = 0L

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ON, true)

    fun setEnabled(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ON, on).apply()
    }

    /** True if a stock home screen is installed and turned on (so it, not a11yTV, owns the Home button). */
    fun stockLauncherActive(context: Context): Boolean = STOCK_LAUNCHERS.any { pkg ->
        runCatching { context.packageManager.getApplicationInfo(pkg, 0).enabled }
            .getOrDefault(false)
    }

    /** Called by the accessibility service when a window from [packageName] comes to the front. */
    fun onWindowShown(context: Context, packageName: String?) {
        if (packageName !in STOCK_LAUNCHERS || !isEnabled(context)) return
        val now = SystemClock.uptimeMillis()
        if (now - lastLaunch < DEBOUNCE_MS) return
        lastLaunch = now
        context.startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .setClass(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
        )
    }
}
