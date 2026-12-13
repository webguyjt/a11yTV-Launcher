package com.shiftout.a11ytv.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shiftout.a11ytv.ui.theme.A11yPalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "a11ytv_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val PALETTE = stringPreferencesKey("palette")
        val DISPLAY_MODE = stringPreferencesKey("display_mode")
        val TILE_SIZE = stringPreferencesKey("tile_size")
        val TEXT_SIZE = stringPreferencesKey("text_size")
        val APPS_DIRECTION = stringPreferencesKey("apps_direction")
        val CLOCK_SIDE = stringPreferencesKey("clock_side")
        val SHOW_NOTIFICATIONS = booleanPreferencesKey("show_notifications")
        val SHOW_TIME = booleanPreferencesKey("show_time")
        val SHOW_DATE = booleanPreferencesKey("show_date")
        val COLUMNS = intPreferencesKey("columns")
        val ROWS = intPreferencesKey("rows")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val SEASONAL = booleanPreferencesKey("seasonal")
    }

    val settings: Flow<LauncherSettings> = context.dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs ->
            val defaults = LauncherSettings()
            // Only the four fixed themes can be saved as a choice.
            val chosen = prefs[Keys.PALETTE].toEnum(defaults.chosenPalette).takeUnless { it.isSeasonal } ?: defaults.chosenPalette
            LauncherSettings(
                palette = chosen,
                chosenPalette = chosen,
                seasonal = prefs[Keys.SEASONAL] ?: defaults.seasonal,
                displayMode = prefs[Keys.DISPLAY_MODE].toEnum(defaults.displayMode),
                tileSize = prefs[Keys.TILE_SIZE].toEnum(defaults.tileSize),
                textSize = prefs[Keys.TEXT_SIZE].toEnum(defaults.textSize),
                appsDirection = prefs[Keys.APPS_DIRECTION].toEnum(defaults.appsDirection),
                clockSide = prefs[Keys.CLOCK_SIDE].toEnum(defaults.clockSide),
                showNotifications = prefs[Keys.SHOW_NOTIFICATIONS] ?: defaults.showNotifications,
                showTime = prefs[Keys.SHOW_TIME] ?: defaults.showTime,
                showDate = prefs[Keys.SHOW_DATE] ?: defaults.showDate,
                columns = (prefs[Keys.COLUMNS] ?: defaults.columns).coerceIn(1, 4),
                rows = (prefs[Keys.ROWS] ?: defaults.rows).coerceIn(1, 4),
                onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: defaults.onboardingDone,
            )
        }

    suspend fun setPalette(value: A11yPalette) = save(Keys.PALETTE, value.name)
    suspend fun setDisplayMode(value: DisplayMode) = save(Keys.DISPLAY_MODE, value.name)
    suspend fun setTileSize(value: TileSize) = save(Keys.TILE_SIZE, value.name)
    suspend fun setTextSize(value: TextSize) = save(Keys.TEXT_SIZE, value.name)
    suspend fun setAppsDirection(value: AppsDirection) = save(Keys.APPS_DIRECTION, value.name)
    suspend fun setClockSide(value: ClockSide) = save(Keys.CLOCK_SIDE, value.name)
    suspend fun setShowNotifications(value: Boolean) = saveFlag(Keys.SHOW_NOTIFICATIONS, value)
    suspend fun setShowTime(value: Boolean) = saveFlag(Keys.SHOW_TIME, value)
    suspend fun setSeasonal(value: Boolean) = saveFlag(Keys.SEASONAL, value)
    suspend fun setOnboardingDone(value: Boolean) = saveFlag(Keys.ONBOARDING_DONE, value)
    suspend fun setShowDate(value: Boolean) = saveFlag(Keys.SHOW_DATE, value)

    suspend fun setColumns(value: Int) { context.dataStore.edit { it[Keys.COLUMNS] = value.coerceIn(1, 4) } }
    suspend fun setRows(value: Int) { context.dataStore.edit { it[Keys.ROWS] = value.coerceIn(1, 4) } }

    private suspend fun saveFlag(key: Preferences.Key<Boolean>, value: Boolean) {
        context.dataStore.edit { it[key] = value }
    }

    private suspend fun save(key: Preferences.Key<String>, value: String) {
        context.dataStore.edit { it[key] = value }
    }
}

private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
    this?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default
