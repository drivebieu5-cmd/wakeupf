package com.example.alarm

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveAlarmSnapshot(
  val isRinging: Boolean = false,
  val alarmId: Int = 0,
  val label: String = "",
  val scheduledTime: String = "",
  val currentVolumePercent: Int = 10,
  val crescendoEnabled: Boolean = true,
  val isTest: Boolean = false,
  val dismissCount: Int = 0,
)

object AlarmRuntimeState {
  private val _activeAlarm = MutableStateFlow(ActiveAlarmSnapshot())
  val activeAlarm: StateFlow<ActiveAlarmSnapshot> = _activeAlarm.asStateFlow()

  fun updateRinging(
    alarmId: Int,
    label: String,
    scheduledTime: String,
    volumePercent: Int,
    crescendoEnabled: Boolean,
    isTest: Boolean,
  ) {
    _activeAlarm.value = _activeAlarm.value.copy(
      isRinging = true,
      alarmId = alarmId,
      label = label,
      scheduledTime = scheduledTime,
      currentVolumePercent = volumePercent,
      crescendoEnabled = crescendoEnabled,
      isTest = isTest,
    )
  }

  fun updateVolume(volumePercent: Int) {
    if (_activeAlarm.value.isRinging) {
      _activeAlarm.value = _activeAlarm.value.copy(currentVolumePercent = volumePercent)
    }
  }

  fun markDismissed() {
    _activeAlarm.value = _activeAlarm.value.copy(
      isRinging = false,
      dismissCount = _activeAlarm.value.dismissCount + 1,
    )
  }
}
