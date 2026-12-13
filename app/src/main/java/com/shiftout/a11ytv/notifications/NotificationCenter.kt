package com.shiftout.a11ytv.notifications

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One notification as a11yTV shows it. */
data class TvNotification(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val clearable: Boolean,
    val autoCancel: Boolean,
    val contentIntent: PendingIntent?,
)

/**
 * Hub between [NotificationService] and the UI. The service publishes the current list;
 * the UI opens and dismisses through here.
 */
object NotificationCenter {

    private val _items = MutableStateFlow<List<TvNotification>>(emptyList())
    val items: StateFlow<List<TvNotification>> = _items.asStateFlow()

    /** Set while the system has the listener connected. */
    internal var service: NotificationService? = null

    internal fun publish(list: List<TvNotification>) { _items.value = list }

    fun isAccessGranted(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    fun listenerComponent(context: Context) = ComponentName(context, NotificationService::class.java)

    /** Opens what the notification points to (or the app itself). Returns false if nothing opened. */
    fun open(context: Context, n: TvNotification): Boolean {
        val opened = n.contentIntent?.let { sendFromForeground(context, it) } == true ||
            openApp(context, n.packageName)
        if (opened && n.autoCancel) dismiss(n)
        return opened
    }

    fun dismiss(n: TvNotification) { service?.cancelNotification(n.key) }

    /** Clears every notification that can be cleared (ongoing ones like media stay). */
    fun dismissAll() { service?.cancelAllNotifications() }

    private fun sendFromForeground(context: Context, intent: PendingIntent): Boolean = try {
        // Android 14+ only lets a PendingIntent start an activity for us if we say so.
        val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                .toBundle()
        } else null
        intent.send(context, 0, null, null, null, null, options)
        true
    } catch (e: PendingIntent.CanceledException) {
        false
    }

    private fun openApp(context: Context, packageName: String): Boolean {
        val pm = context.packageManager
        val launch = pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: pm.getLaunchIntentForPackage(packageName)
            ?: return false
        return try {
            context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }
}
