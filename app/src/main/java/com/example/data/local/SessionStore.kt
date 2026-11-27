package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AuthSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bocha_prefs")

class SessionStore(private val context: Context) {
  private object Keys {
    val EMAIL = stringPreferencesKey("auth_email")
    val ACCESS_TOKEN = stringPreferencesKey("auth_access_token")
    val REFRESH_TOKEN = stringPreferencesKey("auth_refresh_token")
    val PROMO_DISMISSED = booleanPreferencesKey("promo_dismissed")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("tip_notifications_enabled")
    val LAST_SEEN_TIP_ID = longPreferencesKey("last_seen_tip_id")
    val LAST_SEEN_SURE_CODE_ID = longPreferencesKey("last_seen_sure_code_id")
    val LAST_SEEN_BROADCAST_ID = stringPreferencesKey("last_seen_broadcast_id")
  }

  val sessionFlow: Flow<AuthSession?> = context.dataStore.data.map { prefs ->
    val email = prefs[Keys.EMAIL]
    val access = prefs[Keys.ACCESS_TOKEN]
    val refresh = prefs[Keys.REFRESH_TOKEN].orEmpty()
    if (!email.isNullOrBlank() && !access.isNullOrBlank()) {
      AuthSession(email = email, accessToken = access, refreshToken = refresh)
    } else {
      null
    }
  }

  val promoDismissedFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[Keys.PROMO_DISMISSED] ?: false
  }

  val notificationsEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[Keys.NOTIFICATIONS_ENABLED] ?: false
  }

  suspend fun currentSession(): AuthSession? = sessionFlow.first()

  suspend fun isNotificationsEnabled(): Boolean = notificationsEnabledFlow.first()

  suspend fun getLastSeenIds(): Pair<Long, Long> {
    val prefs = context.dataStore.data.first()
    return (prefs[Keys.LAST_SEEN_TIP_ID] ?: 0L) to (prefs[Keys.LAST_SEEN_SURE_CODE_ID] ?: 0L)
  }

  suspend fun setLastSeenIds(tipId: Long, sureCodeId: Long) {
    context.dataStore.edit { prefs ->
      prefs[Keys.LAST_SEEN_TIP_ID] = tipId
      prefs[Keys.LAST_SEEN_SURE_CODE_ID] = sureCodeId
    }
  }

  suspend fun getLastSeenBroadcastId(): String {
    val prefs = context.dataStore.data.first()
    return prefs[Keys.LAST_SEEN_BROADCAST_ID].orEmpty()
  }

  suspend fun setLastSeenBroadcastId(id: String) {
    context.dataStore.edit { prefs ->
      prefs[Keys.LAST_SEEN_BROADCAST_ID] = id
    }
  }

  suspend fun saveSession(session: AuthSession) {
    context.dataStore.edit { prefs ->
      prefs[Keys.EMAIL] = session.email
      prefs[Keys.ACCESS_TOKEN] = session.accessToken
      prefs[Keys.REFRESH_TOKEN] = session.refreshToken
    }
  }

  suspend fun clearSession() {
    context.dataStore.edit { prefs ->
      prefs.remove(Keys.EMAIL)
      prefs.remove(Keys.ACCESS_TOKEN)
      prefs.remove(Keys.REFRESH_TOKEN)
    }
  }

  suspend fun setPromoDismissed(dismissed: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[Keys.PROMO_DISMISSED] = dismissed
    }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
    }
  }
}
