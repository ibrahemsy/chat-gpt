package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppPreferences
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "controller_preferences")

interface AccountMetaStore {
  suspend fun saveGitHubAccountMeta(
    username: String?,
    avatarUrl: String?,
    authMethod: String?,
    scopes: String?,
  )
}

class AppPreferencesDataStore(private val context: Context) : AccountMetaStore {
  private val dataStore: DataStore<Preferences>
    get() = context.applicationContext.appDataStore

  val preferences: Flow<AppPreferences> =
    dataStore.data.map { prefs ->
      AppPreferences(
        hasCompletedOnboarding = prefs[KEY_ONBOARDING] ?: false,
        language =
          prefs[KEY_LANGUAGE]?.let { code ->
            AppLanguage.entries.firstOrNull { it.code == code }
          } ?: AppLanguage.ENGLISH,
        themeMode =
          prefs[KEY_THEME]?.let { name ->
            runCatching { ThemeMode.valueOf(name) }.getOrNull()
          } ?: ThemeMode.SYSTEM,
        globalNotifyFailedActions = prefs[KEY_NOTIFY_ACTIONS] ?: true,
        globalNotifyNewCommits = prefs[KEY_NOTIFY_COMMITS] ?: true,
        globalNotifyNewPrs = prefs[KEY_NOTIFY_PRS] ?: true,
        globalNotifyPrStatus = prefs[KEY_NOTIFY_PR_STATUS] ?: true,
        globalNotifyScheduler = prefs[KEY_NOTIFY_SCHEDULER] ?: true,
        globalNotifyConnection = prefs[KEY_NOTIFY_CONNECTION] ?: true,
        defaultPollingIntervalMinutes = prefs[KEY_POLLING_INTERVAL] ?: 30,
        githubUsername = prefs[KEY_GH_USER],
        githubAvatarUrl = prefs[KEY_GH_AVATAR],
        githubAuthMethod = prefs[KEY_GH_AUTH_METHOD],
        githubScopes = prefs[KEY_GH_SCOPES],
      )
    }

  suspend fun setOnboardingCompleted(completed: Boolean) {
    dataStore.edit { it[KEY_ONBOARDING] = completed }
  }

  suspend fun setLanguage(language: AppLanguage) {
    dataStore.edit { it[KEY_LANGUAGE] = language.code }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    dataStore.edit { it[KEY_THEME] = mode.name }
  }

  suspend fun setDefaultPollingInterval(minutes: Int) {
    dataStore.edit { it[KEY_POLLING_INTERVAL] = minutes.coerceAtLeast(15) }
  }

  suspend fun updateNotificationSetting(key: String, enabled: Boolean) {
    dataStore.edit { prefs ->
      when (key) {
        "failed_actions" -> prefs[KEY_NOTIFY_ACTIONS] = enabled
        "new_commits" -> prefs[KEY_NOTIFY_COMMITS] = enabled
        "new_prs" -> prefs[KEY_NOTIFY_PRS] = enabled
        "pr_status" -> prefs[KEY_NOTIFY_PR_STATUS] = enabled
        "scheduler" -> prefs[KEY_NOTIFY_SCHEDULER] = enabled
        "connection" -> prefs[KEY_NOTIFY_CONNECTION] = enabled
      }
    }
  }

  override suspend fun saveGitHubAccountMeta(
    username: String?,
    avatarUrl: String?,
    authMethod: String?,
    scopes: String?,
  ) {
    dataStore.edit { prefs ->
      if (username == null) prefs.remove(KEY_GH_USER) else prefs[KEY_GH_USER] = username
      if (avatarUrl == null) prefs.remove(KEY_GH_AVATAR) else prefs[KEY_GH_AVATAR] = avatarUrl
      if (authMethod == null) prefs.remove(KEY_GH_AUTH_METHOD)
      else prefs[KEY_GH_AUTH_METHOD] = authMethod
      if (scopes == null) prefs.remove(KEY_GH_SCOPES) else prefs[KEY_GH_SCOPES] = scopes
    }
  }

  suspend fun resetPreferences() {
    dataStore.edit { it.clear() }
  }

  companion object {
    private val KEY_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
    private val KEY_LANGUAGE = stringPreferencesKey("app_language")
    private val KEY_THEME = stringPreferencesKey("theme_mode")
    private val KEY_NOTIFY_ACTIONS = booleanPreferencesKey("notify_failed_actions")
    private val KEY_NOTIFY_COMMITS = booleanPreferencesKey("notify_new_commits")
    private val KEY_NOTIFY_PRS = booleanPreferencesKey("notify_new_prs")
    private val KEY_NOTIFY_PR_STATUS = booleanPreferencesKey("notify_pr_status")
    private val KEY_NOTIFY_SCHEDULER = booleanPreferencesKey("notify_scheduler")
    private val KEY_NOTIFY_CONNECTION = booleanPreferencesKey("notify_connection")
    private val KEY_POLLING_INTERVAL = intPreferencesKey("default_polling_interval")
    private val KEY_GH_USER = stringPreferencesKey("github_username")
    private val KEY_GH_AVATAR = stringPreferencesKey("github_avatar")
    private val KEY_GH_AUTH_METHOD = stringPreferencesKey("github_auth_method")
    private val KEY_GH_SCOPES = stringPreferencesKey("github_scopes")
  }
}
