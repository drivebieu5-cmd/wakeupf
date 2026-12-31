package com.example.ui

import android.app.Application
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.AlarmScheduler
import com.example.alarm.RingtonePreviewPlayer
import com.example.alarm.SystemPermissionStatus
import com.example.data.AlarmConfig
import com.example.data.AppearanceSettings
import com.example.data.ClockDisplaySettings
import com.example.data.RingtonePlaybackMode
import com.example.data.VolumeSettings
import com.example.data.WakeUpRepository
import com.example.data.WakeUpState
import com.example.display.ClockDisplayScheduler
import java.util.Calendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class WakeUpViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = WakeUpRepository(application)
  private val previewPlayer = RingtonePreviewPlayer(application)

  val uiState: StateFlow<WakeUpState> = repository.stateFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = WakeUpState(),
  )

  private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
  val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

  private val _previewingAlarmId = MutableStateFlow<Int?>(null)
  val previewingAlarmId: StateFlow<Int?> = _previewingAlarmId.asStateFlow()

  private val _permissionStatus = MutableStateFlow(AlarmScheduler.getPermissionStatus(application))
  val permissionStatus: StateFlow<SystemPermissionStatus> = _permissionStatus.asStateFlow()

  private val _alarmStreamVolumePercent = MutableStateFlow(readAlarmStreamVolumePercent())
  val alarmStreamVolumePercent: StateFlow<Int> = _alarmStreamVolumePercent.asStateFlow()

  init {
    startSecondAlignedClock()
    // Ensure alarms are scheduled right away when the app initializes
    viewModelScope.launch {
      val initial = repository.getCurrentState()
      AlarmScheduler.rescheduleAll(getApplication(), initial)
      ClockDisplayScheduler.reschedule(getApplication(), initial.clockDisplaySettings)
    }
  }

  private fun startSecondAlignedClock() {
    viewModelScope.launch {
      while (isActive) {
        val now = System.currentTimeMillis()
        _nowMillis.value = now
        val delayMs = (1000L - (now % 1000L)).coerceIn(50L, 1000L)
        delay(delayMs)
      }
    }
  }

  fun refreshSystemStatus() {
    _permissionStatus.value = AlarmScheduler.getPermissionStatus(getApplication())
    _alarmStreamVolumePercent.value = readAlarmStreamVolumePercent()
  }

  private fun readAlarmStreamVolumePercent(): Int {
    val audioManager = getApplication<Application>().getSystemService(AudioManager::class.java)
      ?: return 100
    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
    val current = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
    return ((current * 100f) / max).toInt().coerceIn(0, 100)
  }

  fun boostSystemAlarmVolume() {
    val audioManager = getApplication<Application>().getSystemService(AudioManager::class.java)
      ?: return
    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
    val target = (max * 0.8f).toInt().coerceAtLeast(1)
    runCatching {
      audioManager.setStreamVolume(AudioManager.STREAM_ALARM, target, 0)
    }
    _alarmStreamVolumePercent.value = readAlarmStreamVolumePercent()
  }

  fun toggleAlarm(alarmId: Int, enabled: Boolean) {
    viewModelScope.launch {
      val current = repository.getCurrentState().alarmById(alarmId)
      val updated = current.copy(enabled = enabled)
      repository.saveAlarm(updated)
      if (enabled) {
        AlarmScheduler.scheduleAlarm(getApplication(), updated)
      } else {
        AlarmScheduler.cancelAlarm(getApplication(), updated.id)
      }
    }
  }

  fun updateAlarmTime(alarmId: Int, hour: Int, minute: Int) {
    viewModelScope.launch {
      val current = repository.getCurrentState().alarmById(alarmId)
      val updated = current.copy(
        hour = hour.coerceIn(0, 23),
        minute = minute.coerceIn(0, 59),
      )
      repository.saveAlarm(updated)
      if (updated.enabled) {
        AlarmScheduler.scheduleAlarm(getApplication(), updated)
      }
    }
  }

  fun updateAlarmRingtone(alarmId: Int, uri: Uri) {
    val app = getApplication<Application>()
    // Persist read permission so AlarmForegroundService can still play after reboot
    runCatching {
      app.contentResolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    }
    val displayName = RingtonePreviewPlayer.queryDisplayName(app, uri)
    viewModelScope.launch {
      val current = repository.getCurrentState().alarmById(alarmId)
      val updated = current.copy(
        ringtoneUri = uri.toString(),
        ringtoneName = displayName,
      )
      repository.saveAlarm(updated)
    }
  }

  fun clearAlarmRingtoneToDefault(alarmId: Int) {
    stopPreview()
    viewModelScope.launch {
      val current = repository.getCurrentState().alarmById(alarmId)
      val updated = current.copy(
        ringtoneUri = "",
        ringtoneName = "",
      )
      repository.saveAlarm(updated)
    }
  }

  fun updateAlarmPlaybackMode(alarmId: Int, mode: RingtonePlaybackMode) {
    viewModelScope.launch {
      val current = repository.getCurrentState().alarmById(alarmId)
      val updated = current.copy(playbackMode = mode)
      repository.saveAlarm(updated)
      if (_previewingAlarmId.value == alarmId) {
        previewPlayer.playPreview(updated.ringtoneUri, mode) {
          _previewingAlarmId.value = null
        }
      }
    }
  }

  fun togglePreviewRingtone(alarm: AlarmConfig) {
    if (_previewingAlarmId.value == alarm.id) {
      stopPreview()
    } else {
      _previewingAlarmId.value = alarm.id
      previewPlayer.playPreview(alarm.ringtoneUri, alarm.playbackMode) {
        _previewingAlarmId.value = null
      }
    }
  }

  fun stopPreview() {
    previewPlayer.stop()
    _previewingAlarmId.value = null
  }

  fun saveVolumeSettings(settings: VolumeSettings) {
    viewModelScope.launch {
      repository.saveVolumeSettings(settings)
    }
  }

  fun saveAppearanceSettings(settings: AppearanceSettings) {
    viewModelScope.launch {
      repository.saveAppearanceSettings(settings)
    }
  }

  fun resetAppearanceToDefault() {
    viewModelScope.launch {
      repository.saveAppearanceSettings(AppearanceSettings())
    }
  }

  fun setVoiceDismissEnabled(enabled: Boolean) {
    viewModelScope.launch {
      repository.setVoiceDismissEnabled(enabled)
    }
  }

  fun saveClockDisplaySettings(settings: ClockDisplaySettings) {
    viewModelScope.launch {
      repository.saveClockDisplaySettings(settings)
      ClockDisplayScheduler.reschedule(getApplication(), settings)
    }
  }

  fun openClockDisplayPreview() {
    val now = System.currentTimeMillis()
    val calendar = Calendar.getInstance().apply { timeInMillis = now }
    val minutesNow = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    val endMillis = if (minutesNow in (5 * 60) until (7 * 60)) {
      calendar.set(Calendar.HOUR_OF_DAY, 7)
      calendar.set(Calendar.MINUTE, 0)
      calendar.set(Calendar.SECOND, 0)
      calendar.set(Calendar.MILLISECOND, 0)
      calendar.timeInMillis
    } else {
      now + 30 * 60 * 1000L
    }
    ClockDisplayScheduler.launchDisplayActivity(
      context = getApplication(),
      endMillis = endMillis,
      windowRange = if (minutesNow in (5 * 60) until (7 * 60)) "05:00 – 07:00" else "Tự tắt sau 30 phút",
      isPreview = true,
    )
  }

  fun testAlarm(alarm: AlarmConfig) {
    stopPreview()
    AlarmScheduler.triggerTestAlarmNow(getApplication(), alarm)
  }

  override fun onCleared() {
    previewPlayer.stop()
    super.onCleared()
  }
}
