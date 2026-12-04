package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gridmindDataStore: DataStore<Preferences> by preferencesDataStore(name = "gridmind_prefs")

data class UserPreferences(
    val language: AppLanguage = AppLanguage.EN,
    val reducedMotion: Boolean = false,
    val workspaceLockEnabled: Boolean = false,
    val workspacePin: String = "",
    val onboardingCompleted: Boolean = false,
    val cloudSyncConsented: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val WORKSPACE_LOCK = booleanPreferencesKey("workspace_lock_enabled")
        val WORKSPACE_PIN = stringPreferencesKey("workspace_pin")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val CLOUD_SYNC_CONSENTED = booleanPreferencesKey("cloud_sync_consented")
    }

    val preferences: Flow<UserPreferences> = context.gridmindDataStore.data.map { prefs ->
        UserPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            workspaceLockEnabled = prefs[Keys.WORKSPACE_LOCK] ?: false,
            workspacePin = prefs[Keys.WORKSPACE_PIN] ?: "",
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            cloudSyncConsented = prefs[Keys.CLOUD_SYNC_CONSENTED] ?: false
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.gridmindDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.gridmindDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setWorkspaceLock(enabled: Boolean, pin: String? = null) {
        context.gridmindDataStore.edit { prefs ->
            prefs[Keys.WORKSPACE_LOCK] = enabled
            if (pin != null) prefs[Keys.WORKSPACE_PIN] = pin
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.gridmindDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setCloudSyncConsented(consented: Boolean) {
        context.gridmindDataStore.edit { it[Keys.CLOUD_SYNC_CONSENTED] = consented }
    }
}
