package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.WakeUpRepository
import com.example.display.ClockDisplayScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    val supportedActions = setOf(
      Intent.ACTION_BOOT_COMPLETED,
      Intent.ACTION_LOCKED_BOOT_COMPLETED,
      Intent.ACTION_TIME_CHANGED,
      Intent.ACTION_TIMEZONE_CHANGED,
      Intent.ACTION_MY_PACKAGE_REPLACED,
    )
    if (action !in supportedActions) return

    val pendingResult = goAsync()
    val appContext = context.applicationContext
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val repository = WakeUpRepository(appContext)
        val state = repository.getCurrentState()
        AlarmScheduler.rescheduleAll(appContext, state)
        ClockDisplayScheduler.reschedule(appContext, state.clockDisplaySettings)
      } catch (_: Exception) {
        // Ignore storage unavailable during early direct boot; normal BOOT_COMPLETED will retry
      } finally {
        pendingResult.finish()
      }
    }
  }
}
