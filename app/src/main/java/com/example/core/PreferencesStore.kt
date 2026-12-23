package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aboyPrefs by preferencesDataStore(name = "aboy_trader_prefs")

data class LocalPreferences(
    val darkTheme: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val experienceLevel: String = "BEGINNER",
    val notifyEconomicEvents: Boolean = true,
    val notifyResearchReports: Boolean = true,
    val notifyLessonReminders: Boolean = false,
    val downloadedVolumes: Set<String> = setOf("1", "2")
)

class PreferencesStore(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val EXPERIENCE_LEVEL = stringPreferencesKey("experience_level")
        val NOTIFY_ECON = booleanPreferencesKey("notify_econ")
        val NOTIFY_REPORTS = booleanPreferencesKey("notify_reports")
        val NOTIFY_LESSONS = booleanPreferencesKey("notify_lessons")
        val DOWNLOADED_VOLUMES = stringSetPreferencesKey("downloaded_volumes")
    }

    val preferences: Flow<LocalPreferences> = context.aboyPrefs.data.map { prefs ->
        LocalPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            experienceLevel = prefs[Keys.EXPERIENCE_LEVEL] ?: "BEGINNER",
            notifyEconomicEvents = prefs[Keys.NOTIFY_ECON] ?: true,
            notifyResearchReports = prefs[Keys.NOTIFY_REPORTS] ?: true,
            notifyLessonReminders = prefs[Keys.NOTIFY_LESSONS] ?: false,
            downloadedVolumes = prefs[Keys.DOWNLOADED_VOLUMES] ?: setOf("1", "2")
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.aboyPrefs.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.aboyPrefs.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setExperienceLevel(level: String) {
        context.aboyPrefs.edit { it[Keys.EXPERIENCE_LEVEL] = level }
    }

    suspend fun setNotifyEconomicEvents(enabled: Boolean) {
        context.aboyPrefs.edit { it[Keys.NOTIFY_ECON] = enabled }
    }

    suspend fun setNotifyResearchReports(enabled: Boolean) {
        context.aboyPrefs.edit { it[Keys.NOTIFY_REPORTS] = enabled }
    }

    suspend fun setNotifyLessonReminders(enabled: Boolean) {
        context.aboyPrefs.edit { it[Keys.NOTIFY_LESSONS] = enabled }
    }

    suspend fun toggleDownloadedVolume(volumeNumber: Int) {
        val key = volumeNumber.toString()
        context.aboyPrefs.edit { prefs ->
            val current = (prefs[Keys.DOWNLOADED_VOLUMES] ?: setOf("1", "2")).toMutableSet()
            if (current.contains(key)) current.remove(key) else current.add(key)
            prefs[Keys.DOWNLOADED_VOLUMES] = current
        }
    }
}
