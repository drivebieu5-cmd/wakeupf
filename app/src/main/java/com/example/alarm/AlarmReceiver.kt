package com.example.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R

/**
 * AlarmManager delivers this receiver even when the app process was removed from Recents.
 * Keep a notification/full-screen fallback in case MIUI or Android rejects the foreground
 * service start. The service will replace this notification when it starts successfully.
 */
class AlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    if (intent?.action != ACTION_ALARM_TRIGGER) return

    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val wakeLock = powerManager.newWakeLock(
      PowerManager.PARTIAL_WAKE_LOCK,
      "WakeUp:AlarmReceiverWakeLock",
    )
    runCatching { wakeLock.acquire(10_000L) }

    val alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, 1)
    val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "Báo thức"
    val hour = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_HOUR, 6)
    val minute = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, 0)
    val isTest = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_TEST, false)

    // Post the fallback first. If service startup is accepted, the foreground service
    // updates the same notification ID with its richer notification.
    postFallbackNotification(context, alarmId, label, hour, minute, isTest)

    val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
      action = AlarmForegroundService.ACTION_START_ALARM
      putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
      putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
      putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, hour)
      putExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, minute)
      putExtra(AlarmScheduler.EXTRA_IS_TEST, isTest)
    }

    try {
      ContextCompat.startForegroundService(context, serviceIntent)
    } catch (_: Exception) {
      // The full-screen notification remains available as a fallback.
    }
  }

  private fun postFallbackNotification(
    context: Context,
    alarmId: Int,
    label: String,
    hour: Int,
    minute: Int,
    isTest: Boolean,
  ) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        AlarmForegroundService.CHANNEL_ID,
        context.getString(R.string.alarm_channel_name),
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = context.getString(R.string.alarm_channel_desc)
        lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        setBypassDnd(true)
        setSound(null, null)
      }
      manager.createNotificationChannel(channel)
    }

    val time = "%02d:%02d".format(hour, minute)
    val activityIntent = Intent(context, AlarmActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or
        Intent.FLAG_ACTIVITY_CLEAR_TOP or
        Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
      putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
      putExtra(AlarmForegroundService.EXTRA_SCHEDULED_TIME, time)
      putExtra(AlarmScheduler.EXTRA_IS_TEST, isTest)
    }
    val fullScreenPendingIntent = PendingIntent.getActivity(
      context,
      2000 + alarmId,
      activityIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val title = if (isTest) "Thử báo thức • $time" else "$time • $label"
    val notification = NotificationCompat.Builder(context, AlarmForegroundService.CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(title)
      .setContentText("Báo thức đang đến giờ")
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setPriority(NotificationCompat.PRIORITY_MAX)
      .setVisibility(android.app.Notification.VISIBILITY_PUBLIC)
      .setOngoing(true)
      .setAutoCancel(false)
      .setContentIntent(fullScreenPendingIntent)
      .setFullScreenIntent(fullScreenPendingIntent, true)
      .build()

    runCatching { manager.notify(AlarmForegroundService.NOTIFICATION_ID, notification) }
  }

  companion object {
    const val ACTION_ALARM_TRIGGER = "com.example.alarm.ACTION_ALARM_TRIGGER"
  }
}
