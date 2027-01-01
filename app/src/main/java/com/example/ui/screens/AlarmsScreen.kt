package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RingVolume
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.AlarmTimeCalculator
import com.example.alarm.SystemPermissionStatus
import com.example.data.AlarmConfig
import com.example.data.RingtonePlaybackMode
import com.example.data.WakeUpState
import com.example.ui.theme.toFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmsScreen(
  state: WakeUpState,
  nowMillis: Long,
  previewingAlarmId: Int?,
  permissionStatus: SystemPermissionStatus,
  onToggleAlarm: (Int, Boolean) -> Unit,
  onUpdateTime: (Int, Int, Int) -> Unit,
  onPickRingtone: (Int, Uri) -> Unit,
  onClearRingtone: (Int) -> Unit,
  onUpdatePlaybackMode: (Int, RingtonePlaybackMode) -> Unit,
  onUpdateAutoStop: (Int, Int) -> Unit,
  onTogglePreview: (AlarmConfig) -> Unit,
  onTestAlarm: (AlarmConfig) -> Unit,
  onToggleVoiceDismiss: (Boolean) -> Unit,
  onRequestMicrophonePermission: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var editingAlarm by remember { mutableStateOf<AlarmConfig?>(null) }
  var pendingPickerAlarmId by remember { mutableStateOf<Int?>(null) }

  val audioPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    val targetId = pendingPickerAlarmId
    pendingPickerAlarmId = null
    if (uri != null && targetId != null) {
      onPickRingtone(targetId, uri)
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp)
        .widthIn(max = 600.dp)
        .align(Alignment.TopCenter),
    ) {
      Text(
        text = "Báo thức",
        style = MaterialTheme.typography.headlineMedium.copy(
          color = state.appearanceSettings.textColor,
          fontWeight = FontWeight.Bold,
        ),
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Hai báo thức hoạt động độc lập, tự động lặp lại mỗi ngày.",
        style = MaterialTheme.typography.bodyMedium.copy(
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
      )

      Spacer(modifier = Modifier.height(20.dp))

      state.allAlarms.forEachIndexed { index, alarm ->
        AlarmEditorCard(
          alarm = alarm,
          nowMillis = nowMillis,
          isPreviewing = previewingAlarmId == alarm.id,
          clockFont = state.appearanceSettings.clockFont.toFontFamily(),
          onToggleEnabled = { onToggleAlarm(alarm.id, it) },
          onEditTime = { editingAlarm = alarm },
          onSelectAudioFile = {
            pendingPickerAlarmId = alarm.id
            audioPickerLauncher.launch(arrayOf("audio/*"))
          },
          onClearAudioFile = { onClearRingtone(alarm.id) },
          onSelectPlaybackMode = { mode -> onUpdatePlaybackMode(alarm.id, mode) },
          onUpdateAutoStop = { seconds -> onUpdateAutoStop(alarm.id, seconds) },
          onTogglePreview = { onTogglePreview(alarm) },
          onTestAlarm = { onTestAlarm(alarm) },
        )
        if (index == 0) Spacer(modifier = Modifier.height(16.dp))
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Voice dismissal control card
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                  if (state.voiceDismissEnabled) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (state.voiceDismissEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                contentDescription = null,
                tint = if (state.voiceDismissEnabled) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Tắt chuông bằng giọng nói",
                style = MaterialTheme.typography.titleMedium.copy(
                  color = MaterialTheme.colorScheme.onSurface,
                ),
              )
              Text(
                text = "Chỉ cần phát hiện tiếng nói là dừng chuông, không cần nhận dạng từ",
                style = MaterialTheme.typography.bodyMedium.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
              )
            }
            Switch(
              checked = state.voiceDismissEnabled,
              onCheckedChange = { enabled ->
                onToggleVoiceDismiss(enabled)
                if (enabled && !permissionStatus.hasMicrophonePermission) {
                  onRequestMicrophonePermission()
                }
              },
              modifier = Modifier.testTag("voice_dismiss_switch"),
              colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
              ),
            )
          }

          if (state.voiceDismissEnabled && !permissionStatus.hasMicrophonePermission) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
              onClick = onRequestMicrophonePermission,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("request_mic_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Cấp quyền Micro để nhận lệnh giọng nói")
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }

  // TimePicker dialog for editing hour & minute
  editingAlarm?.let { alarm ->
    val pickerState = rememberTimePickerState(
      initialHour = alarm.hour,
      initialMinute = alarm.minute,
      is24Hour = true,
    )
    AlertDialog(
      onDismissRequest = { editingAlarm = null },
      title = {
        Text(
          text = "Chọn giờ • ${alarm.label}",
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.Center,
        ) {
          TimePicker(state = pickerState)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateTime(alarm.id, pickerState.hour, pickerState.minute)
            editingAlarm = null
          },
          modifier = Modifier.testTag("confirm_time_picker_button"),
        ) {
          Text("Lưu giờ")
        }
      },
      dismissButton = {
        TextButton(onClick = { editingAlarm = null }) {
          Text("Hủy")
        }
      },
    )
  }
}

@Composable
private fun AlarmEditorCard(
  alarm: AlarmConfig,
  nowMillis: Long,
  isPreviewing: Boolean,
  clockFont: androidx.compose.ui.text.font.FontFamily,
  onToggleEnabled: (Boolean) -> Unit,
  onEditTime: () -> Unit,
  onSelectAudioFile: () -> Unit,
  onClearAudioFile: () -> Unit,
  onSelectPlaybackMode: (RingtonePlaybackMode) -> Unit,
  onUpdateAutoStop: (Int) -> Unit,
  onTogglePreview: () -> Unit,
  onTestAlarm: () -> Unit,
) {
  val accent = MaterialTheme.colorScheme.primary
  val onSurface = MaterialTheme.colorScheme.onSurface
  val muted = MaterialTheme.colorScheme.onSurfaceVariant
  val nextTrigger = AlarmTimeCalculator.computeNextTriggerMillis(alarm.hour, alarm.minute, nowMillis)
  val countdown = AlarmTimeCalculator.formatCountdownVi(nextTrigger, nowMillis)

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("alarm_editor_card_${alarm.id}"),
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(
      width = 1.dp,
      color = if (alarm.enabled) accent.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline,
    ),
  ) {
    Column(modifier = Modifier.padding(20.dp)) {
      // Top row: label + countdown + toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Alarm,
          contentDescription = null,
          tint = if (alarm.enabled) accent else muted,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = alarm.label,
            style = MaterialTheme.typography.titleMedium.copy(
              color = onSurface,
              fontWeight = FontWeight.SemiBold,
            ),
          )
          Text(
            text = if (alarm.enabled) countdown else "Đang tắt",
            style = MaterialTheme.typography.labelMedium.copy(
              color = if (alarm.enabled) accent else muted,
            ),
          )
        }
        Switch(
          checked = alarm.enabled,
          onCheckedChange = onToggleEnabled,
          modifier = Modifier.testTag("alarm_switch_${alarm.id}"),
          colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = accent,
          ),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Big tappable time row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .clickable(onClick = onEditTime)
          .padding(vertical = 8.dp, horizontal = 4.dp)
          .testTag("edit_time_button_${alarm.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = alarm.formattedTime,
          style = MaterialTheme.typography.displayLarge.copy(
            fontFamily = clockFont,
            fontSize = 52.sp,
            lineHeight = 56.sp,
            fontFeatureSettings = "tnum",
            color = if (alarm.enabled) onSurface else onSurface.copy(alpha = 0.45f),
          ),
        )
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Edit,
              contentDescription = "Chỉnh sửa giờ báo thức",
              tint = accent,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Đổi giờ",
              style = MaterialTheme.typography.labelLarge.copy(color = onSurface),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(14.dp))

      // Ringtone picker section
      Text(
        text = "Nhạc chuông",
        style = MaterialTheme.typography.labelLarge.copy(color = muted),
      )
      Spacer(modifier = Modifier.height(8.dp))

      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(onClick = onSelectAudioFile)
          .testTag("pick_ringtone_button_${alarm.id}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.AudioFile,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = alarm.ringtoneName.ifBlank { "Nhạc chuông mặc định hệ thống" },
              style = MaterialTheme.typography.bodyLarge.copy(
                color = onSurface,
                fontWeight = FontWeight.Medium,
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Chạm để chọn file âm thanh từ điện thoại",
              style = MaterialTheme.typography.labelMedium.copy(color = muted),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (alarm.ringtoneUri.isNotBlank()) {
            IconButton(
              onClick = onClearAudioFile,
              modifier = Modifier.testTag("clear_ringtone_button_${alarm.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Dùng nhạc mặc định",
                tint = muted,
                modifier = Modifier.size(18.dp),
              )
            }
          } else {
            Spacer(modifier = Modifier.width(10.dp))
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Playback mode chips (10s vs full file)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        RingtonePlaybackMode.entries.forEach { mode ->
          val selected = alarm.playbackMode == mode
          FilterChip(
            selected = selected,
            onClick = { onSelectPlaybackMode(mode) },
            modifier = Modifier
              .weight(1f)
              .testTag("mode_chip_${alarm.id}_${mode.key}"),
            label = {
              Text(
                text = mode.shortLabelVi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge,
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = accent,
            ),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      Text("Tự tắt chuông sau", style = MaterialTheme.typography.labelLarge.copy(color = muted))
      Spacer(modifier = Modifier.height(8.dp))
      val autoStopOptions = listOf(0, 15, 30, 60, 120, 300, 600)
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        autoStopOptions.chunked(4).forEach { rowOptions ->
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            rowOptions.forEach { seconds ->
              FilterChip(
                selected = alarm.autoDismissAfterSeconds == seconds,
                onClick = { onUpdateAutoStop(seconds) },
                modifier = Modifier.testTag("auto_stop_${alarm.id}_$seconds"),
                label = { Text(if (seconds == 0) "Không tự tắt" else if (seconds < 60) "$seconds giây" else "${seconds / 60} phút") },
              )
            }
          }
        }
      }
      Text(
        if (alarm.autoDismissAfterSeconds == 0) "Chuông chỉ dừng khi có tiếng nói hoặc bạn bấm tắt."
        else "Chuông tự dừng sau ${if (alarm.autoDismissAfterSeconds < 60) "${alarm.autoDismissAfterSeconds} giây" else "${alarm.autoDismissAfterSeconds / 60} phút"}.",
        style = MaterialTheme.typography.bodySmall.copy(color = muted),
      )

      Spacer(modifier = Modifier.height(12.dp))

      // Preview & Test alarm buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onTogglePreview,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("preview_ringtone_button_${alarm.id}"),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isPreviewing) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.primaryContainer,
            contentColor = if (isPreviewing) MaterialTheme.colorScheme.onError
            else accent,
          ),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (isPreviewing) "Dừng thử" else "Nghe thử",
            maxLines = 1,
          )
        }

        OutlinedButton(
          onClick = onTestAlarm,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("test_alarm_button_${alarm.id}"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Icon(
            imageVector = Icons.Rounded.RingVolume,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Thử reo",
            maxLines = 1,
          )
        }
      }
    }
  }
}
