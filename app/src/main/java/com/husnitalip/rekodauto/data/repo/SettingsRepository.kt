package com.husnitalip.rekodauto.data.repo

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore("settings")

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext private val context: Context) {
    private val selectedVehicleKey = longPreferencesKey("selected_vehicle")
    private val proCacheKey = booleanPreferencesKey("pro_cache")
    private val debugProKey = booleanPreferencesKey("debug_pro")
    private val notificationsKey = booleanPreferencesKey("notifications")
    private val savesSinceAdKey = intPreferencesKey("saves_since_ad")

    val selectedVehicleId: Flow<Long?> = context.dataStore.data.map { it[selectedVehicleKey] }
    val proCache: Flow<Boolean> = context.dataStore.data.map { it[proCacheKey] ?: false }
    val debugPro: Flow<Boolean> = context.dataStore.data.map { it[debugProKey] ?: false }
    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { it[notificationsKey] ?: true }

    suspend fun selectVehicle(id: Long) = context.dataStore.edit { it[selectedVehicleKey] = id }
    suspend fun setProCache(v: Boolean) = context.dataStore.edit { it[proCacheKey] = v }
    suspend fun setDebugPro(v: Boolean) = context.dataStore.edit { it[debugProKey] = v }
    suspend fun setNotifications(v: Boolean) = context.dataStore.edit { it[notificationsKey] = v }
    suspend fun notificationsOn(): Boolean = notificationsEnabled.first()

    /** Returns true when an interstitial may be shown (every 3rd save). */
    suspend fun registerSaveForAd(): Boolean {
        var show = false
        context.dataStore.edit {
            val n = (it[savesSinceAdKey] ?: 0) + 1
            show = n >= 3
            it[savesSinceAdKey] = if (show) 0 else n
        }
        return show
    }
}
