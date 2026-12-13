package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "detox_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val biometricEnabled: Boolean = false,
    val dailyReminderEnabled: Boolean = true,
    val dailyReminderHour: Int = 20,
    val dailyReminderMinute: Int = 0,
    val voteAlertsEnabled: Boolean = true,
    val doomscrollAlertsEnabled: Boolean = true,
    val languageTag: String = "en"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val DAILY_REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")
        val VOTE_ALERTS_ENABLED = booleanPreferencesKey("vote_alerts_enabled")
        val DOOMSCROLL_ALERTS_ENABLED = booleanPreferencesKey("doomscroll_alerts_enabled")
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeRaw = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val themeMode = enumValues<ThemeMode>().firstOrNull { it.name == themeRaw } ?: ThemeMode.DARK
        UserPreferences(
            themeMode = themeMode,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: true,
            dailyReminderHour = prefs[Keys.DAILY_REMINDER_HOUR] ?: 20,
            dailyReminderMinute = prefs[Keys.DAILY_REMINDER_MINUTE] ?: 0,
            voteAlertsEnabled = prefs[Keys.VOTE_ALERTS_ENABLED] ?: true,
            doomscrollAlertsEnabled = prefs[Keys.DOOMSCROLL_ALERTS_ENABLED] ?: true,
            languageTag = prefs[Keys.LANGUAGE_TAG] ?: "en"
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.DAILY_REMINDER_ENABLED] = enabled
            it[Keys.DAILY_REMINDER_HOUR] = hour
            it[Keys.DAILY_REMINDER_MINUTE] = minute
        }
    }

    suspend fun setVoteAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VOTE_ALERTS_ENABLED] = enabled }
    }

    suspend fun setDoomscrollAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DOOMSCROLL_ALERTS_ENABLED] = enabled }
    }

    suspend fun setLanguageTag(tag: String) {
        context.dataStore.edit { it[Keys.LANGUAGE_TAG] = tag }
    }
}
