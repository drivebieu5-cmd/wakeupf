package com.example.display

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.ClockDisplayMode
import com.example.data.ClockDisplaySettings

object ClockDisplayScheduler {
  const val REQUEST_CODE_START = 5001
  const val REQUEST_CODE_END = 5002
  const val DISPLAY_NOTIFICATION_ID = 7050
  const val DISPLAY_CHANNEL_ID = "wakeup_display_channel_v1"

  const val ACTION_START_DISPLAY = "com.example.display.ACTION_START_DISPLAY"
  const val ACTION_END_DISPLAY = "com.example.display.ACTION_END_DISPLAY"

  const val EXTRA_END_MILLIS = "extra_end_millis"
  const val EXTRA_IS_PREVIEW = "extra_is_preview"
  const val EXTRA_WINDOW_RANGE = "extra_window_range"

  fun reschedule(context: Context, settings: ClockDisplaySettings, nowMillis: Long = System.currentTimeMillis()) {
    cancelAll(context)
    if (!settings.enabled || settings.mode == ClockDisplayMode.ALWAYS_ON) return

    val activeEnd = ClockDisplayScheduleCalculator.findNextEndEvent(settings, nowMillis)
    if (activeEnd != null) {
      // Currently inside an active window: schedule the auto-off end boundary
      scheduleBoundary(
        context = context,
        action = ACTION_END_DISPLAY,
        requestCode = REQUEST_CODE_END,
        triggerAtMillis = activeEnd.triggerMillis,
        endMillis = activeEnd.triggerMillis,
        windowRange = activeEnd.window.formattedRange,
      )
      return
    }

    val nextStart = ClockDisplayScheduleCalculator.findNextStartEvent(settings, nowMillis)
    if (nextStart != null) {
      scheduleBoundary(
        context = context,
        action = ACTION_START_DISPLAY,
        requestCode = REQUEST_CODE_START,
        triggerAtMillis = nextStart.triggerMillis,
        endMillis = ClockDisplayScheduleCalculator.computeCurrentEndMillis(
          nextStart.window,
          nextStart.triggerMillis,
        ),
        windowRange = nextStart.window.formattedRange,
      )
    }
  }

  fun cancelAll(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    listOf(
      ACTION_START_DISPLAY to REQUEST_CODE_START,
      ACTION_END_DISPLAY to REQUEST_CODE_END,
    ).forEach { (action, code) ->
      val pi = PendingIntent.getBroadcast(
        context,
        code,
        Intent(context, ClockDisplayReceiver::class.java).apply { this.action = action },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      alarmManager.cancel(pi)
      pi.cancel()
    }
    dismissNotification(context)
  }

  fun scheduleEndOnly(context: Context, endMillis: Long, windowRange: String) {
    scheduleBoundary(
      context = context,
      action = ACTION_END_DISPLAY,
      requestCode = REQUEST_CODE_END,
      triggerAtMillis = endMillis,
      endMillis = endMillis,
      windowRange = windowRange,
    )
  }

  fun dismissNotification(context: Context) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.cancel(DISPLAY_NOTIFICATION_ID)
  }

  fun launchDisplayActivity(
    context: Context,
    endMillis: Long = 0L,
    windowRange: String = "",
    isPreview: Boolean = false,
  ) {
    val intent = Intent(context, ClockDisplayActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or
        Intent.FLAG_ACTIVITY_CLEAR_TOP or
        Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_END_MILLIS, endMillis)
      putExtra(EXTRA_WINDOW_RANGE, windowRange)
      putExtra(EXTRA_IS_PREVIEW, isPreview)
    }
    runCatching { context.startActivity(intent) }
  }

  private fun scheduleBoundary(
    context: Context,
    action: String,
    requestCode: Int,
    triggerAtMillis: Long,
    endMillis: Long,
    windowRange: String,
  ) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, ClockDisplayReceiver::class.java).apply {
      this.action = action
      putExtra(EXTRA_END_MILLIS, endMillis)
      putExtra(EXTRA_WINDOW_RANGE, windowRange)
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      alarmManager.canScheduleExactAlarms()
    } else {
      true
    }

    try {
      if (canExact) {
        alarmManager.setExactAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          triggerAtMillis,
          pendingIntent,
        )
      } else {
        alarmManager.setAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          triggerAtMillis,
          pendingIntent,
        )
      }
    } catch (_: SecurityException) {
      alarmManager.setAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        triggerAtMillis,
        pendingIntent,
      )
    }
  }
}
