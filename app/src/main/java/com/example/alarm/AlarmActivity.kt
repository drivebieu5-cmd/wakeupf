package com.example.alarm

import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.MainActivity
import com.example.display.ClockDisplayRuntimeState
import com.example.data.AppearanceSettings
import com.example.data.WakeUpRepository
import com.example.ui.components.DigitalClockDisplay
import com.example.ui.theme.WakeUpTheme
import com.example.ui.theme.contrastTextColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AlarmActivity : ComponentActivity() {

  private var voiceController: VoiceDismissController? = null
  private var isDismissing = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureLockScreenWindow()
    enableEdgeToEdge()

    val fallbackLabel = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "Báo thức"
    val fallbackTime = intent.getStringExtra(AlarmForegroundService.EXTRA_SCHEDULED_TIME) ?: "06:00"
    val fallbackIsTest = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_TEST, false)

    val controller = VoiceDismissController(
      context = this,
      onDismissPhraseDetected = { dismissAlarm() },
    )
    voiceController = controller

    val repository = WakeUpRepository(applicationContext)

    setContent {
      var appearance by remember { mutableStateOf(AppearanceSettings()) }
      var voiceEnabled by remember { mutableStateOf(true) }

      LaunchedEffect(Unit) {
        val loaded = runCatching { repository.getCurrentState() }.getOrNull()
        if (loaded != null) {
          appearance = loaded.appearanceSettings
          voiceEnabled = loaded.voiceDismissEnabled
          if (loaded.voiceDismissEnabled) {
            controller.startListening()
          }
        }
      }

      val activeAlarm by AlarmRuntimeState.activeAlarm.collectAsStateWithLifecycle()
      val voiceState by controller.state.collectAsStateWithLifecycle()
      var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

      // Precise second-aligned clock tick
      LaunchedEffect(Unit) {
        while (isActive) {
          val now = System.currentTimeMillis()
          nowMillis = now
          delay((1000L - (now % 1000L)).coerceIn(50L, 1000L))
        }
      }

      // Close automatically if dismissed via notification action button
      val initialDismissCount = remember { activeAlarm.dismissCount }
      LaunchedEffect(activeAlarm.dismissCount, activeAlarm.isRinging) {
        if (activeAlarm.dismissCount > initialDismissCount && !activeAlarm.isRinging) {
          finishAndReturnToClock()
        }
      }

      DisposableEffect(Unit) {
        onDispose { controller.stopListening() }
      }

      // Prevent accidental back button from leaving alarm silently ringing
      BackHandler { /* Require explicit dismiss */ }

      WakeUpTheme(appearance = appearance) {
        AlarmRingingScreen(
          nowMillis = nowMillis,
          appearance = appearance,
          label = activeAlarm.label.ifBlank { fallbackLabel },
          scheduledTime = activeAlarm.scheduledTime.ifBlank { fallbackTime },
          isTest = activeAlarm.isTest || fallbackIsTest,
          volumePercent = activeAlarm.currentVolumePercent,
          crescendoEnabled = activeAlarm.crescendoEnabled,
          voiceEnabled = voiceEnabled,
          voiceState = voiceState,
          onDismissClick = { dismissAlarm() },
          onRetryVoice = { controller.startListening() },
        )
      }
    }
  }

  private fun configureLockScreenWindow() {
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      setShowWhenLocked(true)
      setTurnScreenOn(true)
      val keyguardManager = getSystemService(KeyguardManager::class.java)
      runCatching { keyguardManager?.requestDismissKeyguard(this, null) }
    } else {
      @Suppress("DEPRECATION")
      window.addFlags(
        WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
          WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
          WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD,
      )
    }
  }

  private fun dismissAlarm() {
    if (isDismissing) return
    isDismissing = true
    voiceController?.stopListening()
    AlarmForegroundService.dismiss(applicationContext)
    lifecycleScope.launch {
      delay(120L)
      finishAndReturnToClock()
    }
  }

  private fun finishAndReturnToClock() {
    // If the dedicated always-on clock screen is already underneath this alarm,
    // simply close the alarm activity and reveal it again. Do not replace it
    // with MainActivity or stop the clock display.
    if (ClockDisplayRuntimeState.isDisplayOpen.value) {
      finish()
      return
    }

    val homeIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    runCatching { startActivity(homeIntent) }
    finish()
  }

  override fun onDestroy() {
    voiceController?.stopListening()
    super.onDestroy()
  }
}

@Composable
private fun AlarmRingingScreen(
  nowMillis: Long,
  appearance: AppearanceSettings,
  label: String,
  scheduledTime: String,
  isTest: Boolean,
  volumePercent: Int,
  crescendoEnabled: Boolean,
  voiceEnabled: Boolean,
  voiceState: VoiceListenState,
  onDismissClick: () -> Unit,
  onRetryVoice: () -> Unit,
) {
  val accent = appearance.accentColor
  val transition = rememberInfiniteTransition(label = "alarm_pulse")
  val pulse by transition.animateFloat(
    initialValue = 0.85f,
    targetValue = 1.18f,
    animationSpec = infiniteRepeatable(
      animation = tween(1100, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulse_scale",
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(appearance.backgroundColor),
  ) {
    // Pulsing sunrise glow
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height * 0.34f)
      val baseRadius = size.minDimension * 0.56f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            accent.copy(alpha = 0.30f),
            accent.copy(alpha = 0.08f),
            Color.Transparent,
          ),
          center = center,
          radius = baseRadius * pulse,
        ),
        radius = baseRadius * pulse,
        center = center,
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .padding(horizontal = 24.dp, vertical = 20.dp)
        .widthIn(max = 560.dp)
        .align(Alignment.Center),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top ringing badge
      Surface(
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.AlarmOn,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (isTest) "THỬ BÁO THỨC • $scheduledTime" else "BÁO THỨC $scheduledTime • $label",
            style = MaterialTheme.typography.labelLarge.copy(
              color = accent,
              letterSpacing = 0.8.sp,
            ),
          )
        }
      }

      // Live giant clock
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        DigitalClockDisplay(
          nowMillis = nowMillis,
          appearance = appearance,
          sizeScale = 1.05f,
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Live crescendo volume indicator
        Surface(
          modifier = Modifier.fillMaxWidth(0.85f),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.VolumeUp,
                  contentDescription = null,
                  tint = accent,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (crescendoEnabled) "Âm lượng tăng dần" else "Âm lượng báo thức",
                  style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                )
              }
              Text(
                text = "$volumePercent%",
                style = MaterialTheme.typography.labelLarge.copy(
                  color = accent,
                  fontWeight = FontWeight.Bold,
                ),
                modifier = Modifier.testTag("alarm_live_volume_text"),
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
              progress = { (volumePercent / 100f).coerceIn(0f, 1f) },
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
              color = accent,
              trackColor = accent.copy(alpha = 0.18f),
            )
          }
        }
      }

      // Bottom huge dismiss button + voice status
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (voiceEnabled) {
          val (icon, text) = when (voiceState) {
            VoiceListenState.Listening -> Icons.Rounded.Mic to "Đang nghe... Hãy nói \"Tôi biết rồi\""
            is VoiceListenState.Heard -> Icons.Rounded.Mic to "Đã nghe: \"${voiceState.text}\""
            VoiceListenState.DismissMatched -> Icons.Rounded.Mic to "Đã nhận lệnh! Đang tắt chuông..."
            VoiceListenState.PermissionMissing -> Icons.Rounded.MicOff to "Chưa cấp quyền Micro — hãy nhấn nút bên dưới"
            VoiceListenState.Unavailable -> Icons.Rounded.MicOff to "Thiết bị không hỗ trợ nhận diện giọng nói"
            is VoiceListenState.Error -> Icons.Rounded.Mic to voiceState.messageVi
            VoiceListenState.Idle -> Icons.Rounded.MicOff to "Nói \"Tôi biết rồi\" để tắt chuông"
          }
          Surface(
            onClick = {
              if (voiceState is VoiceListenState.Idle || voiceState is VoiceListenState.Error) {
                onRetryVoice()
              }
            },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
            modifier = Modifier.padding(bottom = 16.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(
                  color = MaterialTheme.colorScheme.onSurface,
                ),
                maxLines = 2,
              )
            }
          }
        }

        Button(
          onClick = onDismissClick,
          modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .testTag("dismiss_alarm_button"),
          shape = RoundedCornerShape(28.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = accent.contrastTextColor(),
          ),
          elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
        ) {
          Text(
            text = "TÔI BIẾT RỒI – TẮT CHUÔNG",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge.copy(
              fontSize = 21.sp,
              lineHeight = 26.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 0.5.sp,
            ),
          )
        }
      }
    }
  }
}
