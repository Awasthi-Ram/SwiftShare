package com.swiftshare.core.data.preferences

import android.content.Context
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "swiftshare_settings")

class AppPreferences(
    private val context: Context
) {
    private val KEY_DEVICE_NAME = stringPreferencesKey("device_name")
    private val KEY_FORCE_5GHZ = booleanPreferencesKey("force_5ghz")
    private val KEY_PARALLEL_STREAMS = intPreferencesKey("parallel_streams")
    private val KEY_AUTO_ACCEPT_TRUSTED = booleanPreferencesKey("auto_accept_trusted")
    private val KEY_SAVE_PATH = stringPreferencesKey("save_path")
    private val KEY_DARK_THEME = booleanPreferencesKey("dark_theme")

    val deviceName: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_DEVICE_NAME] ?: "${Build.MANUFACTURER} ${Build.MODEL}".trim()
    }

    val force5Ghz: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_FORCE_5GHZ] ?: true
    }

    val parallelStreams: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_PARALLEL_STREAMS] ?: 4
    }

    val autoAcceptTrusted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_AUTO_ACCEPT_TRUSTED] ?: true
    }

    val savePath: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SAVE_PATH] ?: "Download/SwiftShare"
    }

    val darkTheme: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_DARK_THEME] ?: true
    }

    suspend fun setDeviceName(name: String) {
        context.dataStore.edit { it[KEY_DEVICE_NAME] = name }
    }

    suspend fun setForce5Ghz(force: Boolean) {
        context.dataStore.edit { it[KEY_FORCE_5GHZ] = force }
    }

    suspend fun setParallelStreams(count: Int) {
        context.dataStore.edit { it[KEY_PARALLEL_STREAMS] = count }
    }

    suspend fun setAutoAcceptTrusted(auto: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_ACCEPT_TRUSTED] = auto }
    }

    suspend fun setSavePath(path: String) {
        context.dataStore.edit { it[KEY_SAVE_PATH] = path }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.dataStore.edit { it[KEY_DARK_THEME] = dark }
    }
}
