package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.alarm.AlarmTimeCalculator
import com.example.alarm.SystemPermissionStatus
import com.example.data.VolumeSettings
import com.example.ui.theme.WakeUpSuccess
import kotlin.math.roundToInt

@Composable
fun SettingsVolumeTab(
  volumeSettings: VolumeSettings,
  alarmStreamVolumePercent: Int,
  onUpdateVolumeSettings: (VolumeSettings) -> Unit,
  onBoostSystemVolume: () -> Unit,
) {
  val timeline = AlarmTimeCalculator.buildCrescendoTimeline(volumeSettings)
  val totalRampSeconds = timeline.lastOrNull()?.elapsedSeconds ?: 0

  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    // Master Crescendo toggle card
    SectionCard(title = "Âm lượng tăng dần") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
              if (volumeSettings.crescendoEnabled) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.TrendingUp,
            contentDescription = null,
            tint = if (volumeSettings.crescendoEnabled) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Bật tăng âm lượng từ từ",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = if (volumeSettings.crescendoEnabled) {
              "Từ ${volumeSettings.startVolumePercent}% lên 100% trong $totalRampSeconds giây"
            } else {
              "Phát ngay ở mức âm lượng tối đa 100%"
            },
            style = MaterialTheme.typography.bodyMedium.copy(
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
          )
        }
        Switch(
          checked = volumeSettings.crescendoEnabled,
          onCheckedChange = {
            onUpdateVolumeSettings(volumeSettings.copy(crescendoEnabled = it))
          },
          modifier = Modifier.testTag("crescendo_enabled_switch"),
          colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
          ),
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Visual ramp bar chart preview
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = "Biểu đồ tăng âm lượng",
            style = MaterialTheme.typography.labelLarge.copy(
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
          )
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(84.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom,
          ) {
            timeline.take(12).forEach { step ->
              val fraction = (step.volumePercent / 100f).coerceIn(0.08f, 1f)
              Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height((60f * fraction).dp)
                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                    .background(
                      if (step.volumePercent >= 100) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f + fraction * 0.45f),
                    ),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "${step.elapsedSeconds}s",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }

    // Fine controls card
    SectionCard(title = "Tùy chỉnh thông số tăng dần") {
      val enabled = volumeSettings.crescendoEnabled

      SliderRowHeader(
        label = "Âm lượng bắt đầu",
        valueText = "${volumeSettings.startVolumePercent}%",
      )
      Slider(
        value = volumeSettings.startVolumePercent.toFloat(),
        onValueChange = { value ->
          val snapped = ((value / 5f).roundToInt() * 5).coerceIn(10, 100)
          onUpdateVolumeSettings(volumeSettings.copy(startVolumePercent = snapped))
        },
        valueRange = 10f..100f,
        steps = 17,
        enabled = enabled,
        modifier = Modifier.testTag("start_volume_slider"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      SliderRowHeader(
        label = "Khoảng thời gian mỗi lần tăng",
        valueText = "${volumeSettings.intervalSeconds} giây",
      )
      Slider(
        value = volumeSettings.intervalSeconds.toFloat(),
        onValueChange = { value ->
          onUpdateVolumeSettings(volumeSettings.copy(intervalSeconds = value.roundToInt().coerceIn(1, 60)))
        },
        valueRange = 1f..60f,
        enabled = enabled,
        modifier = Modifier.testTag("interval_seconds_slider"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      SliderRowHeader(
        label = "Mức tăng mỗi lần",
        valueText = "+${volumeSettings.stepPercent}%",
      )
      Slider(
        value = volumeSettings.stepPercent.toFloat(),
        onValueChange = { value ->
          val snapped = ((value / 5f).roundToInt() * 5).coerceIn(5, 50)
          onUpdateVolumeSettings(volumeSettings.copy(stepPercent = snapped))
        },
        valueRange = 5f..50f,
        steps = 8,
        enabled = enabled,
        modifier = Modifier.testTag("step_percent_slider"),
      )

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedButton(
        onClick = { onUpdateVolumeSettings(VolumeSettings()) },
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("reset_volume_defaults_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Text("Khôi phục mặc định (10% · mỗi 5 giây · +10%)")
      }
    }

    // System alarm volume indicator
    SectionCard(title = "Âm lượng báo thức thiết bị") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = if (alarmStreamVolumePercent < 30) Icons.Rounded.WarningAmber else Icons.Rounded.VolumeUp,
          contentDescription = null,
          tint = if (alarmStreamVolumePercent < 30) MaterialTheme.colorScheme.error
          else MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Mức hiện tại: $alarmStreamVolumePercent%",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = if (alarmStreamVolumePercent < 30) {
              "Âm lượng hệ thống đang thấp, có thể khó nghe khi thức dậy."
            } else {
              "Sẵn sàng phát âm thanh báo thức rõ ràng."
            },
            style = MaterialTheme.typography.bodyMedium.copy(
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
          )
        }
      }

      if (alarmStreamVolumePercent < 70) {
        Spacer(modifier = Modifier.height(12.dp))
        Button(
          onClick = onBoostSystemVolume,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("boost_system_volume_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text("Tăng âm lượng thiết bị lên 80%")
        }
      }
    }
  }
}

@Composable
private fun SliderRowHeader(label: String, valueText: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodyLarge)
    Text(
      text = valueText,
      style = MaterialTheme.typography.labelLarge.copy(
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
      ),
    )
  }
}

@Composable
fun SettingsSystemTab(
  permissionStatus: SystemPermissionStatus,
  onRequestExactAlarm: () -> Unit,
  onRequestFullScreenIntent: () -> Unit,
  onRequestNotifications: () -> Unit,
  onRequestMicrophone: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    PermissionStatusRow(
      title = "Báo thức chính xác",
      description = "Đảm bảo báo thức reo đúng giây ngay cả khi máy ngủ sâu.",
      granted = permissionStatus.canScheduleExactAlarm,
      actionLabel = "Cấp quyền",
      onAction = onRequestExactAlarm,
    )
    PermissionStatusRow(
      title = "Hiển thị trên màn hình khóa",
      description = "Bật sáng màn hình và mở giao diện tắt chuông khi khóa máy.",
      granted = permissionStatus.canUseFullScreenIntent,
      actionLabel = "Cho phép",
      onAction = onRequestFullScreenIntent,
    )
    PermissionStatusRow(
      title = "Thông báo ưu tiên cao",
      description = "Cho phép chạy dịch vụ báo thức nền và hiển thị thông báo.",
      granted = permissionStatus.hasNotificationPermission,
      actionLabel = "Cho phép",
      onAction = onRequestNotifications,
    )
    PermissionStatusRow(
      title = "Micro nhận diện giọng nói",
      description = "Cho phép nói \"Tôi biết rồi\" để tắt chuông không cần chạm.",
      granted = permissionStatus.hasMicrophonePermission,
      actionLabel = "Cho phép",
      onAction = onRequestMicrophone,
    )

    Spacer(modifier = Modifier.height(4.dp))

    SectionCard(title = "Lưu ý hoạt động nền") {
      Text(
        text = "• WAKE UP tự động đặt lại báo thức sau khi bạn khởi động lại điện thoại hoặc đổi múi giờ.\n" +
          "• Nếu thiết bị có chế độ tiết kiệm pin mạnh, hãy đặt WAKE UP thành \"Không hạn chế\" trong cài đặt Pin để báo thức luôn ổn định.",
        style = MaterialTheme.typography.bodyMedium.copy(
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
      )
    }
  }
}

@Composable
private fun PermissionStatusRow(
  title: String,
  description: String,
  granted: Boolean,
  actionLabel: String,
  onAction: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(
      width = 1.dp,
      color = if (granted) WakeUpSuccess.copy(alpha = 0.35f)
      else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
        contentDescription = if (granted) "Đã cấp quyền" else "Chưa cấp quyền",
        tint = if (granted) WakeUpSuccess else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(24.dp),
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          ),
        )
      }
      if (!granted) {
        Spacer(modifier = Modifier.width(8.dp))
        Button(
          onClick = onAction,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.height(48.dp),
        ) {
          Text(actionLabel)
        }
      }
    }
  }
}
