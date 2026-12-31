package com.example.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.net.Uri
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.AlarmConfig
import com.example.data.WakeUpState

data class SystemPermissionStatus(
  val canScheduleExactAlarm: Boolean,
  val canUseFullScreenIntent: Boolean,
  val hasNotificationPermission: Boolean,
  val hasMicrophonePermission: Boolean,
) {
  val allBackgroundReady: Boolean
    get() = canScheduleExactAlarm && canUseFullScreenIntent && hasNotificationPermission
}

object AlarmScheduler {
  const val EXTRA_ALARM_ID = "extra_alarm_id"
  const val EXTRA_ALARM_LABEL = "extra_alarm_label"
  const val EXTRA_ALARM_HOUR = "extra_alarm_hour"
  const val EXTRA_ALARM_MINUTE = "extra_alarm_minute"
  const val EXTRA_IS_TEST = "extra_is_test"

  fun getPermissionStatus(context: Context): SystemPermissionStatus {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val notificationManager =
      context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val exactAlarm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      alarmManager.canScheduleExactAlarms()
    } else {
      true
    }

    val fullScreenIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      notificationManager.canUseFullScreenIntent()
    } else {
      true
    }

    val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      notificationManager.areNotificationsEnabled()
    }

    val microphone = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.RECORD_AUDIO,
    ) == PackageManager.PERMISSION_GRANTED

    return SystemPermissionStatus(
      canScheduleExactAlarm = exactAlarm,
      canUseFullScreenIntent = fullScreenIntent,
      hasNotificationPermission = notifications,
      hasMicrophonePermission = microphone,
    )
  }

  fun scheduleAlarm(context: Context, alarm: AlarmConfig): Long? {
    cancelAlarm(context, alarm.id)
    if (!alarm.enabled) return null

    val triggerAtMillis = AlarmTimeCalculator.computeNextTriggerMillis(
      hour = alarm.hour,
      minute = alarm.minute,
      nowMillis = System.currentTimeMillis(),
    )

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val triggerPendingIntent = createAlarmPendingIntent(context, alarm)

    val showIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val showPendingIntent = PendingIntent.getActivity(
      context,
      1000 + alarm.id,
      showIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      alarmManager.canScheduleExactAlarms()
    } else {
      true
    }

    try {
      if (canExact) {
        val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showPendingIntent)
        alarmManager.setAlarmClock(info, triggerPendingIntent)
      } else {
        alarmManager.setAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          triggerAtMillis,
          triggerPendingIntent,
        )
      }
    } catch (_: SecurityException) {
      alarmManager.setAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        triggerAtMillis,
        triggerPendingIntent,
      )
    }

    return triggerAtMillis
  }

  fun cancelAlarm(context: Context, alarmId: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pendingIntent = createCancelPendingIntent(context, alarmId)
    alarmManager.cancel(pendingIntent)
    pendingIntent.cancel()
  }

  fun rescheduleAll(context: Context, state: WakeUpState) {
    state.allAlarms.forEach { alarm ->
      if (alarm.enabled) {
        scheduleAlarm(context, alarm)
      } else {
        cancelAlarm(context, alarm.id)
      }
    }
  }

  fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
        data = Uri.parse("package:${context.packageName}")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      runCatching { context.startActivity(intent) }
    }
  }

  fun openFullScreenIntentSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
        data = Uri.parse("package:${context.packageName}")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      runCatching { context.startActivity(intent) }
    }
  }

  fun openAppNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
      putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }
  }

  fun triggerTestAlarmNow(context: Context, alarm: AlarmConfig) {
    val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
      action = AlarmForegroundService.ACTION_START_ALARM
      putExtra(EXTRA_ALARM_ID, alarm.id)
      putExtra(EXTRA_ALARM_LABEL, alarm.label)
      putExtra(EXTRA_ALARM_HOUR, alarm.hour)
      putExtra(EXTRA_ALARM_MINUTE, alarm.minute)
      putExtra(EXTRA_IS_TEST, true)
    }
    ContextCompat.startForegroundService(context, serviceIntent)
  }

  private fun createAlarmPendingIntent(context: Context, alarm: AlarmConfig): PendingIntent {
    val intent = Intent(context, AlarmReceiver::class.java).apply {
      action = AlarmReceiver.ACTION_ALARM_TRIGGER
      putExtra(EXTRA_ALARM_ID, alarm.id)
      putExtra(EXTRA_ALARM_LABEL, alarm.label)
      putExtra(EXTRA_ALARM_HOUR, alarm.hour)
      putExtra(EXTRA_ALARM_MINUTE, alarm.minute)
      putExtra(EXTRA_IS_TEST, false)
    }
    return PendingIntent.getBroadcast(
      context,
      alarm.id,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun createCancelPendingIntent(context: Context, alarmId: Int): PendingIntent {
    val intent = Intent(context, AlarmReceiver::class.java).apply {
      action = AlarmReceiver.ACTION_ALARM_TRIGGER
    }
    return PendingIntent.getBroadcast(
      context,
      alarmId,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}
