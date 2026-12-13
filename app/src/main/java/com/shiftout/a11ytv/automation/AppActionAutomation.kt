package com.shiftout.a11ytv.automation

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import com.shiftout.a11ytv.data.AppAction

/**
 * Hand-off between A11yTV and [AppActionService].
 *
 * A11yTV registers a [Job] and then opens the app's App info screen. The service only
 * acts while a job is pending, only in the Settings app that handles App info, and gives
 * up after [TIMEOUT_MS]. Everything runs on the main thread.
 */
object AppActionAutomation {

    const val TIMEOUT_MS = 12_000L
    private const val MAX_SCROLLS = 6

    enum class Step { PRESS_ACTION, PRESS_CONFIRM }

    class Job(
        val action: AppAction,
        val packageName: String,
        val appLabel: String,
        /** The Settings app that shows App info. We ignore every other app. */
        val settingsPackage: String,
        /** What the button might be called, most specific first. */
        val actionLabels: List<String>,
        val confirmLabels: List<String>,
    ) {
        private val startedAt = SystemClock.uptimeMillis()
        var step = Step.PRESS_ACTION
        var stepStartedAt = startedAt
        var scrolls = 0

        fun expired() = SystemClock.uptimeMillis() - startedAt > TIMEOUT_MS
        fun canScrollMore() = scrolls < MAX_SCROLLS

        val doneMessage: String get() = when (action) {
            AppAction.FORCE_STOP -> "Stopped $appLabel."
            AppAction.CLEAR_CACHE -> "Cleared the cache for $appLabel."
            else -> "Cleared the data for $appLabel."
        }
        val unavailableMessage: String get() = when (action) {
            AppAction.FORCE_STOP -> "$appLabel isn't running, so there was nothing to stop."
            AppAction.CLEAR_CACHE -> "$appLabel has no cache to clear."
            else -> "$appLabel has no data to clear."
        }
        val failedMessage: String get() =
            "Couldn't find ${actionLabels.last()} for $appLabel. You can finish it on this screen."
    }

    var current: Job? = null
        private set

    fun isSupported(action: AppAction) =
        action == AppAction.FORCE_STOP || action == AppAction.CLEAR_CACHE || action == AppAction.CLEAR_DATA

    /** Whether the user has turned on "A11yTV app actions" in Accessibility settings. */
    fun isServiceEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val me = ComponentName(context, AppActionService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    /** Register a job. Returns false if we can't work out which Settings app shows App info. */
    @SuppressLint("DiscouragedApi") // getIdentifier: we're reading another app's strings on purpose.
    fun start(context: Context, action: AppAction, packageName: String, appLabel: String): Boolean {
        if (!isSupported(action)) return false
        val pm = context.packageManager
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
        @Suppress("DEPRECATION")
        val settingsPackage = pm.resolveActivity(intent, 0)?.activityInfo?.packageName ?: return false

        // Read the button labels from the Settings app itself, so this works in any language.
        // These resource names are from Android TV Settings; English fallbacks follow.
        val res = runCatching { pm.getResourcesForApplication(settingsPackage) }.getOrNull()
        fun fromSettings(vararg names: String): List<String> = names.mapNotNull { name ->
            val id = res?.getIdentifier(name, "string", settingsPackage) ?: 0
            if (id == 0) null else runCatching { res!!.getString(id) }.getOrNull()
        }

        val actionLabels = when (action) {
            AppAction.FORCE_STOP ->
                fromSettings("device_apps_app_management_force_stop", "force_stop") + "Force stop"
            AppAction.CLEAR_CACHE ->
                fromSettings("device_apps_app_management_clear_cache", "clear_cache_btn_text") + "Clear cache"
            else ->
                fromSettings("device_apps_app_management_clear_data", "clear_user_data_text") +
                    listOf("Clear storage", "Clear data")
        }
        val confirmLabels = fromSettings("settings_ok", "dlg_ok") + context.getString(android.R.string.ok) + "OK"

        current = Job(
            action = action,
            packageName = packageName,
            appLabel = appLabel,
            settingsPackage = settingsPackage,
            actionLabels = actionLabels.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
            confirmLabels = confirmLabels.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
        )
        return true
    }

    fun clear() { current = null }
}
