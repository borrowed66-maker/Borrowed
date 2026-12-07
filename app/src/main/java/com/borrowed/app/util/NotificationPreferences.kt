package com.borrowed.app.util

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "borrowed_settings")

object NotificationPreferences {

    private val notificationsKey = booleanPreferencesKey("notifications_enabled")

    // Notifications stay enabled by default to keep the current reminder behaviour.
    fun getNotificationsEnabled(context: Context): Flow<Boolean> {
        return context.settingsDataStore.data.map { settings ->
            settings[notificationsKey] ?: true
        }
    }

    suspend fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        context.settingsDataStore.edit { settings ->
            settings[notificationsKey] = enabled
        }
    }
}
