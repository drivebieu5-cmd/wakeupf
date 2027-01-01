package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.AlarmTimeCalculator
import com.example.alarm.SystemPermissionStatus
import com.example.data.AlarmConfig
import com.example.data.WakeUpState
import com.example.ui.components.DigitalClockDisplay
import com.example.ui.theme.toFontFamily

@Composable
fun ClockHomeScreen(
  state: WakeUpState,
  nowMillis: Long,
  permissionStatus: SystemPermissionStatus,
  onToggleAlarm: (Int, Boolean) -> Unit,
  onOpenAlarms: () -> Unit,
  onOpenPermissions: () -> Unit,
  onIncreaseClockSize: () -> Unit,
  onDecreaseClockSize: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val appearance = state.appearanceSettings
  val nextAlarm = AlarmTimeCalculator.findNextEnabledAlarm(state.allAlarms, nowMillis)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(appearance.backgroundColor),
  ) {
    // Subtle luminous halo centered behind the clock
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height * 0.36f)
      val radius = size.minDimension * 0.72f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            appearance.accentColor.copy(alpha = if (appearance.isDarkTheme) 0.14f else 0.10f),
            Color.Transparent,
          ),
          center = center,
          radius = radius,
        ),
        radius = radius,
        center = center,
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp)
        .widthIn(max = 600.dp)
        .align(Alignment.TopCenter),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top minimal header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(appearance.accentColor),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "WAKE UP",
            style = MaterialTheme.typography.labelLarge.copy(
              letterSpacing = 2.4.sp,
              fontWeight = FontWeight.Bold,
              color = appearance.textColor.copy(alpha = 0.82f),
            ),
          )
        }

        if (nextAlarm != null) {
          Surface(
            shape = RoundedCornerShape(50),
            color = appearance.accentColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, appearance.accentColor.copy(alpha = 0.28f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = appearance.accentColor,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = AlarmTimeCalculator.formatCountdownVi(nextAlarm.second, nowMillis),
                style = MaterialTheme.typography.labelMedium.copy(
                  color = appearance.accentColor,
                  fontWeight = FontWeight.SemiBold,
                ),
              )
            }
          }
        }
      }

      if (!permissionStatus.allBackgroundReady) {
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("permission_warning_banner")
            .clickable(onClick = onOpenPermissions),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          border = BorderStroke(1.dp, appearance.accentColor.copy(alpha = 0.45f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = "Cần cấp quyền báo thức",
              tint = appearance.accentColor,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = "Cần cấp thêm quyền để báo thức reo ổn định khi khóa màn hình.",
              style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
              ),
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(64.dp))

      // Primary Hero Digital Clock (accurate to the second)
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val fitScale = (maxWidth.value / (appearance.clockSizeSp * 3.8f)).coerceAtMost(1f)
        DigitalClockDisplay(
          nowMillis = nowMillis,
          appearance = appearance,
          sizeScale = fitScale,
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .testTag("main_clock_display"),
        )
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          onClick = onDecreaseClockSize,
          shape = CircleShape,
          color = appearance.accentColor.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, appearance.accentColor.copy(alpha = 0.38f)),
          modifier = Modifier
            .size(58.dp)
            .testTag("decrease_clock_size_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.Remove,
              contentDescription = "Thu nhỏ đồng hồ",
              tint = appearance.accentColor,
              modifier = Modifier.size(30.dp),
            )
          }
        }
        Surface(
          onClick = onIncreaseClockSize,
          shape = CircleShape,
          color = appearance.accentColor.copy(alpha = 0.18f),
          border = BorderStroke(1.dp, appearance.accentColor.copy(alpha = 0.5f)),
          modifier = Modifier
            .size(68.dp)
            .testTag("increase_clock_size_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = "Phóng to đồng hồ",
              tint = appearance.accentColor,
              modifier = Modifier.size(38.dp),
            )
          }
        }
      }
      Text(
        text = "Điều chỉnh cỡ số đồng hồ",
        style = MaterialTheme.typography.labelMedium.copy(color = appearance.textColor.copy(alpha = 0.7f)),
      )

      Spacer(modifier = Modifier.height(56.dp))

      // Section label for alarm status cards
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Báo thức đang cài",
          style = MaterialTheme.typography.titleMedium.copy(
            color = appearance.textColor.copy(alpha = 0.85f),
            fontWeight = FontWeight.SemiBold,
          ),
        )
        Text(
          text = "Chỉnh sửa",
          style = MaterialTheme.typography.labelLarge.copy(
            color = appearance.accentColor,
          ),
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onOpenAlarms)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("edit_alarms_link"),
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      state.allAlarms.forEachIndexed { index, alarm ->
        HomeAlarmStatusCard(
          alarm = alarm,
          nowMillis = nowMillis,
          accentColor = appearance.accentColor,
          clockFont = appearance.clockFont.toFontFamily(),
          onToggle = { enabled -> onToggleAlarm(alarm.id, enabled) },
          onClick = onOpenAlarms,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("home_alarm_card_${alarm.id}"),
        )
        if (index == 0) {
          Spacer(modifier = Modifier.height(12.dp))
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
private fun HomeAlarmStatusCard(
  alarm: AlarmConfig,
  nowMillis: Long,
  accentColor: Color,
  clockFont: androidx.compose.ui.text.font.FontFamily,
  onToggle: (Boolean) -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val triggerMillis = AlarmTimeCalculator.computeNextTriggerMillis(
    hour = alarm.hour,
    minute = alarm.minute,
    nowMillis = nowMillis,
  )
  val countdown = AlarmTimeCalculator.formatCountdownVi(triggerMillis, nowMillis)
  val onSurface = MaterialTheme.colorScheme.onSurface
  val muted = MaterialTheme.colorScheme.onSurfaceVariant

  Surface(
    modifier = modifier.clickable(onClick = onClick),
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(
      width = 1.dp,
      color = if (alarm.enabled) accentColor.copy(alpha = 0.32f) else MaterialTheme.colorScheme.outline,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp, vertical = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(
            if (alarm.enabled) accentColor.copy(alpha = 0.16f)
            else onSurface.copy(alpha = 0.06f),
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (alarm.enabled) Icons.Rounded.Alarm else Icons.Rounded.AlarmOff,
          contentDescription = if (alarm.enabled) "Báo thức đang bật" else "Báo thức đang tắt",
          tint = if (alarm.enabled) accentColor else muted,
          modifier = Modifier.size(22.dp),
        )
      }

      Spacer(modifier = Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = alarm.formattedTime,
          style = MaterialTheme.typography.headlineMedium.copy(
            fontFamily = clockFont,
            fontSize = 30.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
            color = if (alarm.enabled) onSurface else onSurface.copy(alpha = 0.45f),
          ),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = if (alarm.enabled) "${alarm.label} • $countdown" else "${alarm.label} • Đã tắt",
          style = MaterialTheme.typography.bodyMedium.copy(color = muted),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (alarm.ringtoneName.isNotBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.MusicNote,
              contentDescription = null,
              tint = accentColor.copy(alpha = if (alarm.enabled) 0.9f else 0.4f),
              modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "${alarm.ringtoneName} · ${alarm.playbackMode.shortLabelVi}",
              style = MaterialTheme.typography.labelMedium.copy(color = muted),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      Switch(
        checked = alarm.enabled,
        onCheckedChange = onToggle,
        modifier = Modifier.testTag("home_alarm_switch_${alarm.id}"),
        colors = SwitchDefaults.colors(
          checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
          checkedTrackColor = accentColor,
          uncheckedThumbColor = muted,
          uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
      )
    }
  }
}
