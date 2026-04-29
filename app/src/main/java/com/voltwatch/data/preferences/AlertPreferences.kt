package com.voltwatch.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "voltwatch_prefs"
)

/**
 * DataStore-backed preferences for alert configuration.
 * Exposes reactive Flows for all preference values.
 */
class AlertPreferences(private val context: Context) {

    companion object {
        private val TARGET_PERCENTAGE = intPreferencesKey("target_percentage")
        private val ALERT_ENABLED = booleanPreferencesKey("alert_enabled")
        private val ALERT_TRIGGERED = booleanPreferencesKey("alert_triggered")
        private val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        private val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    }

    val targetPercentage: Flow<Int> = context.dataStore.data.map { it[TARGET_PERCENTAGE] ?: -1 }
    val alertEnabled: Flow<Boolean> = context.dataStore.data.map { it[ALERT_ENABLED] ?: false }
    val alertTriggered: Flow<Boolean> = context.dataStore.data.map { it[ALERT_TRIGGERED] ?: false }
    val hapticEnabled: Flow<Boolean> = context.dataStore.data.map { it[HAPTIC_ENABLED] ?: true }
    val soundEnabled: Flow<Boolean> = context.dataStore.data.map { it[SOUND_ENABLED] ?: true }

    suspend fun setTargetPercentage(percentage: Int) {
        context.dataStore.edit { prefs ->
            prefs[TARGET_PERCENTAGE] = percentage
            prefs[ALERT_ENABLED] = true
            prefs[ALERT_TRIGGERED] = false
        }
    }

    suspend fun setAlertTriggered(triggered: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[ALERT_TRIGGERED] = triggered
        }
    }

    suspend fun clearAlert() {
        context.dataStore.edit { prefs ->
            prefs[TARGET_PERCENTAGE] = -1
            prefs[ALERT_ENABLED] = false
            prefs[ALERT_TRIGGERED] = false
        }
    }

    suspend fun setHapticEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[HAPTIC_ENABLED] = enabled
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[SOUND_ENABLED] = enabled
        }
    }
}
