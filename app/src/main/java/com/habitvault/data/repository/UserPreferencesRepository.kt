package com.habitvault.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.habitvault.presentation.common.theme.AppThemeChoice
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "user_preferences")

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val THEME_KEY = stringPreferencesKey("app_theme_choice")
    private val CARD_DENSITY_KEY = stringPreferencesKey("card_density")
    private val DEFAULT_TAB_KEY = stringPreferencesKey("default_tab")
    private val REMINDER_TIME_KEY = stringPreferencesKey("reminder_time")
    private val ONBOARDING_COMPLETED_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("onboarding_completed")

    val hasCompletedOnboarding: Flow<Boolean> = context.dataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs -> prefs[ONBOARDING_COMPLETED_KEY] ?: false }

    val selectedTheme: Flow<AppThemeChoice> = context.dataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs ->
            val themeName = prefs[THEME_KEY] ?: AppThemeChoice.EMERALD.name
            try {
                AppThemeChoice.valueOf(themeName)
            } catch (e: Exception) {
                AppThemeChoice.EMERALD
            }
        }

    val cardDensity: Flow<String> = context.dataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs -> prefs[CARD_DENSITY_KEY] ?: "NORMAL" }

    val defaultTab: Flow<String> = context.dataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs -> prefs[DEFAULT_TAB_KEY] ?: "home" }

    private val DAILY_SUMMARY_ENABLED_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("daily_summary_enabled")
    private val DAILY_SUMMARY_TIME_KEY = stringPreferencesKey("daily_summary_time")

    val dailySummaryEnabled: Flow<Boolean> = context.dataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs -> prefs[DAILY_SUMMARY_ENABLED_KEY] ?: false }

    val dailySummaryTime: Flow<String> = context.dataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs -> prefs[DAILY_SUMMARY_TIME_KEY] ?: "20:00" }

    val reminderTime: Flow<String> = context.dataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs -> prefs[REMINDER_TIME_KEY] ?: "20:00" }

    suspend fun setCompletedOnboarding(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[ONBOARDING_COMPLETED_KEY] = completed
        }
    }

    suspend fun setTheme(themeChoice: AppThemeChoice) {
        context.dataStore.edit { prefs ->
            prefs[THEME_KEY] = themeChoice.name
        }
    }

    suspend fun setCardDensity(density: String) {
        context.dataStore.edit { prefs ->
            prefs[CARD_DENSITY_KEY] = density
        }
    }

    suspend fun setDefaultTab(tab: String) {
        context.dataStore.edit { prefs ->
            prefs[DEFAULT_TAB_KEY] = tab
        }
    }

    suspend fun setDailySummaryEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[DAILY_SUMMARY_ENABLED_KEY] = enabled
        }
    }

    suspend fun setDailySummaryTime(time: String) {
        context.dataStore.edit { prefs ->
            prefs[DAILY_SUMMARY_TIME_KEY] = time
        }
    }

    suspend fun setReminderTime(time: String) {
        context.dataStore.edit { prefs ->
            prefs[REMINDER_TIME_KEY] = time
        }
    }
}
