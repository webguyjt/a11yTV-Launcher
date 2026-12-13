package com.shiftout.a11ytv.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val Context.layoutStore: DataStore<Preferences> by preferencesDataStore(name = "a11ytv_layout")

/**
 * Holds the home layout in memory and saves it in the background.
 *
 * Edits apply to memory immediately, so holding the D-pad down in Move mode always
 * works from the latest order instead of racing the disk.
 */
class LayoutRepository(context: Context, private val scope: CoroutineScope) {

    private val store = context.applicationContext.layoutStore
    private val key = stringPreferencesKey("home_layout")

    private val _layout = MutableStateFlow<HomeLayout?>(null)
    val layout: StateFlow<HomeLayout?> = _layout.asStateFlow()

    init {
        scope.launch {
            val prefs = store.data.catch { emit(emptyPreferences()) }.first()
            _layout.value = prefs[key]?.let(::homeLayoutFromJson) ?: HomeLayout.Default
        }
    }

    fun update(transform: (HomeLayout) -> HomeLayout) {
        val current = _layout.value ?: return
        val next = transform(current).normalized()
        if (next == current) return
        _layout.value = next
        scope.launch {
            // Always write the newest value, even if edits arrive quickly.
            store.edit { prefs -> _layout.value?.let { prefs[key] = it.toJson() } }
        }
    }
}
