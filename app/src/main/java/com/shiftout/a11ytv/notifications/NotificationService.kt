package com.shiftout.a11ytv.notifications

import android.app.Notification
import android.content.pm.ApplicationInfo
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.os.BundleCompat

/**
 * "A11yTV notifications". Keeps [NotificationCenter] up to date with what's on the TV.
 * Skips A11yTV's own notifications, group summaries, and anything with no title or text.
 */
class NotificationService : NotificationListenerService() {

    override fun onListenerConnected() {
        NotificationCenter.service = this
        publish()
    }

    override fun onListenerDisconnected() {
        if (NotificationCenter.service === this) NotificationCenter.service = null
        NotificationCenter.publish(emptyList())
    }

    override fun onDestroy() {
        if (NotificationCenter.service === this) NotificationCenter.service = null
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = publish()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = publish()

    private fun publish() {
        val active = runCatching { activeNotifications }.getOrNull().orEmpty()
        NotificationCenter.publish(
            active.asSequence()
                .filter { it.packageName != packageName }
                .filter { (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 }
                .map { it.toTvNotification() }
                .filter { it.title.isNotBlank() || it.text.isNotBlank() }
                .sortedByDescending { it.postTime }
                .toList()
        )
    }

    private fun StatusBarNotification.toTvNotification(): TvNotification {
        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        // The system attaches the posting app's info, which avoids package-visibility limits.
        // (The UI prefers A11yTV's own name for the app, including renames, when it has one.)
        val appLabel = runCatching {
            BundleCompat.getParcelable(extras, "android.appInfo", ApplicationInfo::class.java)
                ?.loadLabel(packageManager)?.toString()
        }.getOrNull() ?: runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
        }.getOrDefault(packageName)

        return TvNotification(
            key = key,
            packageName = packageName,
            appLabel = appLabel,
            title = title.trim(),
            text = text.trim(),
            postTime = postTime,
            clearable = isClearable,
            autoCancel = (notification.flags and Notification.FLAG_AUTO_CANCEL) != 0,
            contentIntent = notification.contentIntent,
        )
    }
}
