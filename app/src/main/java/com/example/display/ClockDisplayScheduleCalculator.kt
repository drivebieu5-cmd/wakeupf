package com.example.display

import com.example.alarm.AlarmTimeCalculator
import com.example.data.ClockDisplayMode
import com.example.data.ClockDisplaySettings
import com.example.data.DisplayTimeWindow
import java.util.Calendar

data class ScheduledWindowEvent(
  val window: DisplayTimeWindow,
  val triggerMillis: Long,
  val isStart: Boolean,
)

object ClockDisplayScheduleCalculator {

  fun isMinuteInsideWindow(window: DisplayTimeWindow, minutesOfDay: Int): Boolean {
    if (!window.enabled) return false
    val start = window.startMinutesOfDay
    val end = window.endMinutesOfDay
    if (start == end) return true // Full 24h window
    return if (end > start) {
      minutesOfDay in start until end
    } else {
      // Spans midnight (e.g., 22:00 -> 06:00)
      minutesOfDay >= start || minutesOfDay < end
    }
  }

  fun findActiveWindow(settings: ClockDisplaySettings, nowMillis: Long): DisplayTimeWindow? {
    if (!settings.enabled || settings.mode == ClockDisplayMode.ALWAYS_ON) return null
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val minutesOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    return settings.activeWindows().firstOrNull { isMinuteInsideWindow(it, minutesOfDay) }
  }

  fun isDisplayActiveNow(settings: ClockDisplaySettings, nowMillis: Long): Boolean {
    if (!settings.enabled) return false
    if (settings.mode == ClockDisplayMode.ALWAYS_ON) return true
    return findActiveWindow(settings, nowMillis) != null
  }

  /**
   * Computes the next start epoch millis strictly after [nowMillis] for a given window.
   */
  fun computeNextStartMillis(window: DisplayTimeWindow, nowMillis: Long): Long =
    AlarmTimeCalculator.computeNextTriggerMillis(window.startHour, window.startMinute, nowMillis)

  /**
   * Computes the end epoch millis corresponding to a window currently active at [nowMillis].
   */
  fun computeCurrentEndMillis(window: DisplayTimeWindow, nowMillis: Long): Long {
    if (window.startMinutesOfDay == window.endMinutesOfDay) {
      // 24h window: next end boundary is tomorrow at same minute
      return AlarmTimeCalculator.computeNextTriggerMillis(window.endHour, window.endMinute, nowMillis)
    }
    return AlarmTimeCalculator.computeNextTriggerMillis(window.endHour, window.endMinute, nowMillis)
  }

  /**
   * Finds the soonest start event across all enabled windows for SINGLE_WINDOW / MULTIPLE_WINDOWS.
   */
  fun findNextStartEvent(
    settings: ClockDisplaySettings,
    nowMillis: Long,
  ): ScheduledWindowEvent? {
    if (!settings.enabled || settings.mode == ClockDisplayMode.ALWAYS_ON) return null
    return settings.activeWindows()
      .map { window ->
        ScheduledWindowEvent(
          window = window,
          triggerMillis = computeNextStartMillis(window, nowMillis),
          isStart = true,
        )
      }
      .minByOrNull { it.triggerMillis }
  }

  /**
   * Computes the next end event when inside an active window (handling back-to-back overlapping windows).
   */
  fun findNextEndEvent(
    settings: ClockDisplaySettings,
    nowMillis: Long,
  ): ScheduledWindowEvent? {
    val active = findActiveWindow(settings, nowMillis) ?: return null
    var endMillis = computeCurrentEndMillis(active, nowMillis)
    var currentWindow = active
    val activeWindows = settings.activeWindows()

    // Chain contiguous/overlapping windows up to 8 hops so display stays open seamlessly
    repeat(8) {
      val checkCal = Calendar.getInstance().apply { timeInMillis = endMillis }
      val checkMinutes = checkCal.get(Calendar.HOUR_OF_DAY) * 60 + checkCal.get(Calendar.MINUTE)
      val overlapping = activeWindows.firstOrNull { candidate ->
        candidate.id != currentWindow.id && isMinuteInsideWindow(candidate, checkMinutes)
      } ?: return ScheduledWindowEvent(currentWindow, endMillis, isStart = false)
      currentWindow = overlapping
      endMillis = computeCurrentEndMillis(overlapping, endMillis)
    }
    return ScheduledWindowEvent(currentWindow, endMillis, isStart = false)
  }

  fun formatStatusSummaryVi(settings: ClockDisplaySettings, nowMillis: Long): String {
    if (!settings.enabled) return "Đang tắt tự động hiển thị"
    if (settings.mode == ClockDisplayMode.ALWAYS_ON) return "Luôn hiển thị 24/24 giờ"
    if (settings.activeWindows().isEmpty()) return "Chưa có khung giờ nào được bật"

    val activeEnd = findNextEndEvent(settings, nowMillis)
    if (activeEnd != null) {
      val endText = activeEnd.window.endFormatted
      val remaining = AlarmTimeCalculator.formatCountdownVi(activeEnd.triggerMillis, nowMillis)
      return "Đang trong khung giờ · Tắt lúc $endText ($remaining)"
    }

    val nextStart = findNextStartEvent(settings, nowMillis)
    return if (nextStart != null) {
      val remaining = AlarmTimeCalculator.formatCountdownVi(nextStart.triggerMillis, nowMillis)
      "Tự động bật lúc ${nextStart.window.startFormatted} · $remaining"
    } else {
      "Chưa có khung giờ hoạt động"
    }
  }
}
