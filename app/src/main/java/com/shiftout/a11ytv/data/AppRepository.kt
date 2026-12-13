package com.shiftout.a11ytv.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LaunchableApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    /** The app's TV banner (16:9), or its icon if it has no banner. Null if neither loads. */
    val image: ImageBitmap?,
    /** False for apps built into the system image, which can't be uninstalled. */
    val canUninstall: Boolean,
) {
    val key: String get() = "$packageName/$activityName"
}

class AppRepository(context: Context) {

    private val appContext = context.applicationContext

    /** Every app with a TV launcher entry, minus A11yTV itself, sorted by name. */
    suspend fun loadApps(): List<LaunchableApp> = withContext(Dispatchers.IO) {
        val pm = appContext.packageManager
        queryLeanbackActivities(pm)
            .asSequence()
            .map { it.activityInfo }
            .filter { it.packageName != appContext.packageName }
            .distinctBy { "${it.packageName}/${it.name}" }
            .map { info ->
                LaunchableApp(
                    packageName = info.packageName,
                    activityName = info.name,
                    label = info.loadLabel(pm).toString(),
                    image = loadImage(pm, info),
                    canUninstall = (info.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0,
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    /** Returns false if the app couldn't be opened (for example, it was just uninstalled). */
    fun launch(app: LaunchableApp): Boolean = try {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
            .setClassName(app.packageName, app.activityName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        appContext.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    /** System App info screen: force stop, clear cache/data, permissions, storage live here. */
    fun openAppInfo(packageName: String): Boolean = start(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
    )

    /** Per-app notification settings. Some TV builds lack this screen, so fall back to App info. */
    fun openNotificationSettings(packageName: String): Boolean = start(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    ) || openAppInfo(packageName)

    /** Opens the system's own uninstall confirmation. */
    fun uninstall(packageName: String): Boolean = start(
        Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null))
    )

    /** Where the user turns on "A11yTV app actions". */
    fun openAccessibilitySettings(): Boolean = start(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

    /**
     * Notification access for A11yTV. Google TV often hides this screen, so try the
     * direct page, then the list, and report false if neither exists.
     */
    fun openNotificationAccessSettings(listener: android.content.ComponentName): Boolean =
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && start(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listener.flattenToString())
        )) || start(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

    /** The TV's network (Wi-Fi / Ethernet) settings, falling back to the main settings. */
    fun openNetworkSettings(): Boolean =
        start(Intent(Settings.ACTION_WIFI_SETTINGS)) ||
            start(Intent(Settings.ACTION_WIRELESS_SETTINGS)) ||
            openTvSettings()

    /** The TV's VPN settings. Many TVs don't have this screen, so fall back to network settings. */
    fun openVpnSettings(): Boolean =
        start(Intent(Settings.ACTION_VPN_SETTINGS)) || openNetworkSettings()

    /** True when A11yTV is what the Home button opens. */
    fun isDefaultHome(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val pm = appContext.packageManager
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved?.activityInfo?.packageName == appContext.packageName
    }

    /** The system "Home app" chooser. Google TV usually doesn't have one, so this often returns false. */
    fun openHomeSettings(): Boolean = start(Intent(Settings.ACTION_HOME_SETTINGS))

    /** The Google TV Settings app. */
    fun openTvSettings(): Boolean = start(Intent(Settings.ACTION_SETTINGS))

    private fun start(intent: Intent): Boolean = try {
        appContext.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    private fun queryLeanbackActivities(pm: PackageManager): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
    }

    private fun loadImage(pm: PackageManager, info: ActivityInfo): ImageBitmap? = runCatching {
        val banner = info.loadBanner(pm) ?: info.applicationInfo.loadBanner(pm)
        if (banner != null) {
            banner.toBitmap(BANNER_WIDTH, BANNER_HEIGHT).asImageBitmap()
        } else {
            info.loadIcon(pm).toBitmap(ICON_SIZE, ICON_SIZE).asImageBitmap()
        }
    }.getOrNull()

    private companion object {
        const val BANNER_WIDTH = 320
        const val BANNER_HEIGHT = 180
        const val ICON_SIZE = 180
    }
}
