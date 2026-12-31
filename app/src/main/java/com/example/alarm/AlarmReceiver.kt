package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    if (intent?.action != ACTION_ALARM_TRIGGER) return

    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val wakeLock = powerManager.newWakeLock(
      PowerManager.PARTIAL_WAKE_LOCK,
      "WakeUp:AlarmReceiverWakeLock",
    )
    wakeLock.acquire(10_000L)

    val alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, 1)
    val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "Báo thức"
    val hour = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_HOUR, 6)
    val minute = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, 0)
    val isTest = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_TEST, false)

    val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
      action = AlarmForegroundService.ACTION_START_ALARM
      putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
      putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
      putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, hour)
      putExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, minute)
      putExtra(AlarmScheduler.EXTRA_IS_TEST, isTest)
    }

    runCatching {
      ContextCompat.startForegroundService(context, serviceIntent)
    }
  }

  companion object {
    const val ACTION_ALARM_TRIGGER = "com.example.alarm.ACTION_ALARM_TRIGGER"
  }
}
