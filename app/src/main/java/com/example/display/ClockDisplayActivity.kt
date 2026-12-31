package com.example.display

import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alarm.AlarmTimeCalculator
import com.example.data.ClockDisplaySettings
import com.example.data.WakeUpRepository
import com.example.data.WakeUpState
import com.example.ui.components.DigitalClockDisplay
import com.example.ui.theme.WakeUpTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

class ClockDisplayActivity : ComponentActivity() {

  private var endMillis: Long = 0L
  private var isPreview: Boolean = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    endMillis = intent.getLongExtra(ClockDisplayScheduler.EXTRA_END_MILLIS, 0L)
    isPreview = intent.getBooleanExtra(ClockDisplayScheduler.EXTRA_IS_PREVIEW, false)
    val initialRange = intent.getStringExtra(ClockDisplayScheduler.EXTRA_WINDOW_RANGE).orEmpty()

    configureDisplayWindow()
    enableEdgeToEdge()
    hideSystemBars()
    ClockDisplayRuntimeState.setDisplayOpen(true)

    val repository = WakeUpRepository(applicationContext)

    setContent {
      val state by repository.stateFlow.collectAsStateWithLifecycle(initialValue = WakeUpState())
      val displaySettings = state.clockDisplaySettings
      LaunchedEffect(displaySettings.landscapeMode) {
        requestedOrientation = if (displaySettings.landscapeMode) {
          ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
          ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
      }
      val stopSignal by ClockDisplayRuntimeState.stopSignal.collectAsStateWithLifecycle()
      val initialStopSignal = remember { stopSignal }

      // Apply user's dedicated display brightness dynamically
      LaunchedEffect(displaySettings.brightnessPercent) {
        applyScreenBrightness(displaySettings.brightnessPercent)
      }

      // Close cleanly when scheduled end broadcast arrives
      LaunchedEffect(stopSignal) {
        if (stopSignal > initialStopSignal) {
          dimAndReleaseDisplay()
        }
      }

      var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
      LaunchedEffect(endMillis, isPreview) {
        while (isActive) {
          val now = System.currentTimeMillis()
          nowMillis = now
          if (!isPreview && endMillis > 0L && now >= endMillis) {
            dimAndReleaseDisplay()
            break
          }
          delay((1000L - (now % 1000L)).coerceIn(50L, 1000L))
        }
      }

      val displayAppearance = remember(displaySettings, state.appearanceSettings) {
        displaySettings.toAppearanceSettings(state.appearanceSettings)
      }

      WakeUpTheme(appearance = displayAppearance) {
        ClockDisplayFullScreen(
          nowMillis = nowMillis,
          displaySettings = displaySettings,
          state = state,
          windowRange = initialRange,
          isPreview = isPreview,
          onExit = { finish() },
        )
      }
    }
  }

  private fun configureDisplayWindow() {
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      setShowWhenLocked(true)
      setTurnScreenOn(true)
    } else {
      @Suppress("DEPRECATION")
      window.addFlags(
        WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
          WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
      )
    }
  }

  private fun hideSystemBars() {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior =
      WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.systemBars())
  }

  private fun applyScreenBrightness(percent: Int) {
    val params = window.attributes
    params.screenBrightness = (percent.coerceIn(1, 100) / 100f)
    window.attributes = params
  }

  private fun dimAndReleaseDisplay() {
    // Release keep-screen-on and dim screen so Android's system timeout powers off the display cleanly
    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    val params = window.attributes
    params.screenBrightness = 0.0f
    window.attributes = params
    ClockDisplayScheduler.dismissNotification(applicationContext)
    finish()
  }

  override fun onDestroy() {
    ClockDisplayRuntimeState.setDisplayOpen(false)
    super.onDestroy()
  }
}

@Composable
private fun ClockDisplayFullScreen(
  nowMillis: Long,
  displaySettings: ClockDisplaySettings,
  state: WakeUpState,
  windowRange: String,
  isPreview: Boolean,
  onExit: () -> Unit,
) {
  var showControls by remember { mutableStateOf(isPreview) }
  val appearance = remember(displaySettings, state.appearanceSettings) {
    displaySettings.toAppearanceSettings(state.appearanceSettings)
  }
  val nextAlarm = AlarmTimeCalculator.findNextEnabledAlarm(state.allAlarms, nowMillis)

  // Auto-hide controls after 5 seconds when tapped outside preview mode
  LaunchedEffect(showControls, isPreview) {
    if (showControls && !isPreview) {
      delay(5_000L)
      showControls = false
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(displaySettings.backgroundColor)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
      ) { showControls = !showControls }
      .testTag("clock_display_fullscreen"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      DigitalClockDisplay(
        nowMillis = nowMillis,
        appearance = appearance,
        sizeScale = 1.18f,
        modifier = Modifier.fillMaxWidth(),
      )

      if (nextAlarm != null) {
        Spacer(modifier = Modifier.height(28.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Alarm,
            contentDescription = null,
            tint = displaySettings.accentColor.copy(alpha = 0.72f),
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "${nextAlarm.first.formattedTime} · ${nextAlarm.first.label}",
            style = MaterialTheme.typography.labelLarge.copy(
              color = displaySettings.textColor.copy(alpha = 0.62f),
            ),
          )
        }
      }
    }

    // Subtle top/bottom controls shown on tap or in preview mode
    AnimatedVisibility(
      visible = showControls,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier
        .align(Alignment.TopCenter)
        .safeDrawingPadding()
        .padding(top = 16.dp, start = 20.dp, end = 20.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(50),
        color = displaySettings.textColor.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, displaySettings.textColor.copy(alpha = 0.16f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = null,
              tint = displaySettings.accentColor,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = when {
                isPreview -> "Xem trước hiển thị"
                windowRange.isNotBlank() -> windowRange
                else -> "Cả ngày 24/24"
              },
              style = MaterialTheme.typography.labelMedium.copy(
                color = displaySettings.textColor.copy(alpha = 0.85f),
              ),
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.BrightnessLow,
              contentDescription = null,
              tint = displaySettings.textColor.copy(alpha = 0.7f),
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "${displaySettings.brightnessPercent}%",
              style = MaterialTheme.typography.labelMedium.copy(
                color = displaySettings.textColor.copy(alpha = 0.8f),
              ),
            )
          }
        }
      }
    }

    AnimatedVisibility(
      visible = showControls,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .safeDrawingPadding()
        .padding(bottom = 24.dp),
    ) {
      Surface(
        onClick = onExit,
        shape = RoundedCornerShape(50),
        color = displaySettings.accentColor.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, displaySettings.accentColor.copy(alpha = 0.45f)),
        modifier = Modifier.testTag("close_clock_display_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Đóng chế độ hiển thị",
            tint = displaySettings.accentColor,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Đóng hiển thị",
            style = MaterialTheme.typography.labelLarge.copy(
              color = displaySettings.accentColor,
            ),
          )
        }
      }
    }
  }
}
