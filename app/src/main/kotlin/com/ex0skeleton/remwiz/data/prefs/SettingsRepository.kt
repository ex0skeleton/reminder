package com.ex0skeleton.remwiz.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "remwiz_settings")

data class AppSettings(
  val defaultNagMinutes: Int = 10,
  val defaultSnoozeMinutes: Int = 15,
  val defaultSoundUri: String? = null,
  val defaultSoundLabel: String = "Default (Beep)",
  val vibrateOnAlarm: Boolean = true,
  val useFloatingOverlay: Boolean = true,
  val showBottomAdBanner: Boolean = true,
)

class SettingsRepository(private val context: Context) {
  private object Keys {
    val DEFAULT_NAG_MINUTES = intPreferencesKey("default_nag_minutes")
    val DEFAULT_SNOOZE_MINUTES = intPreferencesKey("default_snooze_minutes")
    val DEFAULT_SOUND_URI = stringPreferencesKey("default_sound_uri")
    val DEFAULT_SOUND_LABEL = stringPreferencesKey("default_sound_label")
    val VIBRATE_ON_ALARM = booleanPreferencesKey("vibrate_on_alarm")
    val USE_FLOATING_OVERLAY = booleanPreferencesKey("use_floating_overlay")
    val SHOW_BOTTOM_AD_BANNER = booleanPreferencesKey("show_bottom_ad_banner")
  }

  val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
    AppSettings(
      defaultNagMinutes = (prefs[Keys.DEFAULT_NAG_MINUTES] ?: 10).coerceIn(1, 120),
      defaultSnoozeMinutes = (prefs[Keys.DEFAULT_SNOOZE_MINUTES] ?: 15).coerceIn(1, 180),
      defaultSoundUri = prefs[Keys.DEFAULT_SOUND_URI],
      defaultSoundLabel = prefs[Keys.DEFAULT_SOUND_LABEL] ?: "Default (Beep)",
      vibrateOnAlarm = prefs[Keys.VIBRATE_ON_ALARM] ?: true,
      useFloatingOverlay = prefs[Keys.USE_FLOATING_OVERLAY] ?: true,
      showBottomAdBanner = prefs[Keys.SHOW_BOTTOM_AD_BANNER] ?: true,
    )
  }

  suspend fun getCurrent(): AppSettings = settingsFlow.first()

  suspend fun setDefaultNagMinutes(minutes: Int) {
    context.settingsDataStore.edit { it[Keys.DEFAULT_NAG_MINUTES] = minutes.coerceIn(1, 120) }
  }

  suspend fun setDefaultSnoozeMinutes(minutes: Int) {
    context.settingsDataStore.edit { it[Keys.DEFAULT_SNOOZE_MINUTES] = minutes.coerceIn(1, 180) }
  }

  suspend fun setDefaultSound(uri: String?, label: String) {
    context.settingsDataStore.edit {
      if (uri == null) {
        it.remove(Keys.DEFAULT_SOUND_URI)
      } else {
        it[Keys.DEFAULT_SOUND_URI] = uri
      }
      it[Keys.DEFAULT_SOUND_LABEL] = label
    }
  }

  suspend fun setVibrateOnAlarm(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.VIBRATE_ON_ALARM] = enabled }
  }

  suspend fun setUseFloatingOverlay(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.USE_FLOATING_OVERLAY] = enabled }
  }
}
