package com.example.display

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.data.WakeUpRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ClockDisplayReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    if (action != ClockDisplayScheduler.ACTION_START_DISPLAY &&
      action != ClockDisplayScheduler.ACTION_END_DISPLAY
    ) {
      return
    }

    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val wakeLock = powerManager.newWakeLock(
      PowerManager.PARTIAL_WAKE_LOCK,
      "WakeUp:DisplayWindowWakeLock",
    )
    wakeLock.acquire(8_000L)

    val pendingResult = goAsync()
    val appContext = context.applicationContext

    CoroutineScope(Dispatchers.IO).launch {
      try {
        val repository = WakeUpRepository(appContext)
        val state = repository.getCurrentState()
        val displaySettings = state.clockDisplaySettings
        val now = System.currentTimeMillis()

        when (action) {
          ClockDisplayScheduler.ACTION_START_DISPLAY -> {
            if (!displaySettings.enabled) return@launch
            val endEvent = ClockDisplayScheduleCalculator.findNextEndEvent(displaySettings, now)
            val endMillis = endEvent?.triggerMillis
              ?: intent.getLongExtra(ClockDisplayScheduler.EXTRA_END_MILLIS, 0L)
            val windowRange = endEvent?.window?.formattedRange
              ?: intent.getStringExtra(ClockDisplayScheduler.EXTRA_WINDOW_RANGE).orEmpty()

            if (endMillis > now) {
              ClockDisplayScheduler.scheduleEndOnly(appContext, endMillis, windowRange)
            } else {
              ClockDisplayScheduler.reschedule(appContext, displaySettings, now + 60_000L)
            }

            postDisplayWakeNotification(appContext, endMillis, windowRange)
            ClockDisplayScheduler.launchDisplayActivity(
              context = appContext,
              endMillis = endMillis,
              windowRange = windowRange,
              isPreview = false,
            )
          }

          ClockDisplayScheduler.ACTION_END_DISPLAY -> {
            ClockDisplayRuntimeState.requestStop()
            ClockDisplayScheduler.dismissNotification(appContext)
            // Schedule the next upcoming start window after this end boundary
            ClockDisplayScheduler.reschedule(appContext, displaySettings, now + 1_000L)
          }
        }
      } finally {
        if (wakeLock.isHeld) runCatching { wakeLock.release() }
        pendingResult.finish()
      }
    }
  }

  private fun postDisplayWakeNotification(
    context: Context,
    endMillis: Long,
    windowRange: String,
  ) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        ClockDisplayScheduler.DISPLAY_CHANNEL_ID,
        "Hiển thị đồng hồ tự động",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "Tự động bật màn hình đồng hồ theo khung giờ đã chọn"
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        enableVibration(false)
        setSound(null, null)
      }
      nm.createNotificationChannel(channel)
    }

    val fullScreenIntent = Intent(context, ClockDisplayActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or
        Intent.FLAG_ACTIVITY_CLEAR_TOP or
        Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(ClockDisplayScheduler.EXTRA_END_MILLIS, endMillis)
      putExtra(ClockDisplayScheduler.EXTRA_WINDOW_RANGE, windowRange)
      putExtra(ClockDisplayScheduler.EXTRA_IS_PREVIEW, false)
    }
    val pi = PendingIntent.getActivity(
      context,
      ClockDisplayScheduler.REQUEST_CODE_START + 100,
      fullScreenIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(context, ClockDisplayScheduler.DISPLAY_CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle("WAKE UP • Chế độ đồng hồ")
      .setContentText(
        if (windowRange.isNotBlank()) "Đang hiển thị khung giờ $windowRange"
        else "Chạm để mở đồng hồ toàn màn hình",
      )
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setAutoCancel(true)
      .setContentIntent(pi)
      .setFullScreenIntent(pi, true)
      .build()

    runCatching { nm.notify(ClockDisplayScheduler.DISPLAY_NOTIFICATION_ID, notification) }
  }
}
