package com.ex0skeleton.remwiz

import android.app.Application
import com.ex0skeleton.remwiz.alarm.ReminderScheduler
import com.ex0skeleton.remwiz.data.ReminderRepository
import com.ex0skeleton.remwiz.data.local.RemWizDatabase
import com.ex0skeleton.remwiz.data.prefs.SettingsRepository
import com.ex0skeleton.remwiz.domain.OfflineVoiceCommandParser
import com.ex0skeleton.remwiz.domain.VoiceCommandParser
import com.ex0skeleton.remwiz.notification.RemWizNotifier
import com.google.android.gms.ads.MobileAds

class AppContainer(application: Application) {
  val database: RemWizDatabase by lazy { RemWizDatabase.getInstance(application) }
  val settingsRepository: SettingsRepository by lazy { SettingsRepository(application) }
  val scheduler: ReminderScheduler by lazy { ReminderScheduler(application) }
  val voiceParser: VoiceCommandParser by lazy { OfflineVoiceCommandParser() }
  val reminderRepository: ReminderRepository by lazy {
    ReminderRepository(
      context = application,
      dao = database.reminderDao(),
      scheduler = scheduler,
      settingsRepository = settingsRepository,
    )
  }
}

class RemWizApp : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    RemWizNotifier.createChannels(this)
    runCatching { MobileAds.initialize(this) }
  }
}
