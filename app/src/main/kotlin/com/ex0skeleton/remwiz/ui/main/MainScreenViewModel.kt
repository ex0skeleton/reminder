package com.ex0skeleton.remwiz.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ex0skeleton.remwiz.AppContainer
import com.ex0skeleton.remwiz.data.model.ReminderEntity
import com.ex0skeleton.remwiz.data.prefs.AppSettings
import com.ex0skeleton.remwiz.domain.OfflineVoiceCommandParser
import com.ex0skeleton.remwiz.domain.ParsedVoiceReminder
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class MainScreenViewModel(private val container: AppContainer) : ViewModel() {

  val activeReminders: StateFlow<List<ReminderEntity>> =
    container.reminderRepository.activeReminders.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000L),
      initialValue = emptyList(),
    )

  val finishedReminders: StateFlow<List<ReminderEntity>> =
    container.reminderRepository.finishedReminders.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000L),
      initialValue = emptyList(),
    )

  val settings: StateFlow<AppSettings> =
    container.settingsRepository.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000L),
      initialValue = AppSettings(),
    )

  fun parseVoiceCommand(transcript: String): ParsedVoiceReminder {
    return container.voiceParser.parse(transcript)
  }

  fun saveReminder(entity: ReminderEntity) {
    viewModelScope.launch {
      container.reminderRepository.saveReminder(entity)
    }
  }

  fun saveParsedVoiceReminder(parsed: ParsedVoiceReminder) {
    val pmFlag = parsed.isPm ?: return
    val h12 = parsed.hour12 ?: return
    val min = parsed.minute ?: 0
    val h24 = OfflineVoiceCommandParser.to24Hour(h12, pmFlag)
    val triggerMs = ZonedDateTime.of(parsed.date, LocalTime.of(h24, min), ZoneId.systemDefault())
      .toInstant()
      .toEpochMilli()

    val currentSettings = settings.value
    viewModelScope.launch {
      container.reminderRepository.saveReminder(
        ReminderEntity(
          title = parsed.title.ifBlank { "Voice Reminder" },
          triggerAtMillis = triggerMs,
          createdAtMillis = System.currentTimeMillis(),
          repeatMode = parsed.repeatMode,
          weekDaysMask = parsed.weekDaysMask,
          customIntervalValue = parsed.customValue,
          customIntervalUnit = parsed.customUnit,
          snoozeEnabled = false,
          snoozeMinutes = currentSettings.defaultSnoozeMinutes,
          soundUri = currentSettings.defaultSoundUri,
          soundLabel = currentSettings.defaultSoundLabel,
        )
      )
    }
  }

  fun markDone(id: Long) {
    viewModelScope.launch {
      container.reminderRepository.markDone(id)
    }
  }

  fun markRepeatNext(id: Long) {
    viewModelScope.launch {
      container.reminderRepository.markRepeatNext(id)
    }
  }

  fun deleteReminder(id: Long) {
    viewModelScope.launch {
      container.reminderRepository.deleteReminder(id)
    }
  }

  fun clearFinished() {
    viewModelScope.launch {
      container.reminderRepository.clearFinished()
    }
  }

  fun updateDefaultNagMinutes(minutes: Int) {
    viewModelScope.launch { container.settingsRepository.setDefaultNagMinutes(minutes) }
  }

  fun updateDefaultSound(uri: String?, label: String) {
    viewModelScope.launch { container.settingsRepository.setDefaultSound(uri, label) }
  }

  fun updateVibrateOnAlarm(enabled: Boolean) {
    viewModelScope.launch { container.settingsRepository.setVibrateOnAlarm(enabled) }
  }

  fun updateUseFloatingOverlay(enabled: Boolean) {
    viewModelScope.launch { container.settingsRepository.setUseFloatingOverlay(enabled) }
  }

  class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return MainScreenViewModel(container) as T
    }
  }
}
