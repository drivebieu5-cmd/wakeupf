package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClockDisplayMode
import com.example.data.ClockDisplaySettings
import com.example.data.ClockFontOption
import com.example.data.DisplayTimeWindow
import com.example.data.ThemePresets
import com.example.display.ClockDisplayScheduleCalculator
import com.example.ui.components.DigitalClockDisplay
import com.example.ui.theme.toFontFamily
import kotlin.math.roundToInt

private data class PendingWindowTimeEdit(
  val isSingle: Boolean,
  val windowId: Int,
  val isStart: Boolean,
  val initialHour: Int,
  val initialMinute: Int,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsDisplayTab(
  settings: ClockDisplaySettings,
  nowMillis: Long,
  onUpdateSettings: (ClockDisplaySettings) -> Unit,
  onOpenDisplayPreview: () -> Unit,
) {
  var editingTime by remember { mutableStateOf<PendingWindowTimeEdit?>(null) }
  var clockSizeText by remember(settings.clockSizeSp) { mutableStateOf(settings.clockSizeSp.toInt().toString()) }
  val statusText = ClockDisplayScheduleCalculator.formatStatusSummaryVi(settings, nowMillis)
  val previewAppearance = remember(settings) { settings.toAppearanceSettings() }

  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    // Master toggle & live status card
    SectionCard(title = "Thời gian hiển thị đồng hồ") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
              if (settings.enabled) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = if (settings.enabled) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Kích hoạt chế độ hiển thị",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium.copy(
              color = if (settings.enabled) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            ),
          )
        }
        Switch(
          checked = settings.enabled,
          onCheckedChange = { onUpdateSettings(settings.copy(enabled = it)) },
          modifier = Modifier.testTag("display_schedule_enabled_switch"),
          colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
          ),
        )
      }

      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = "Ngoài khung giờ đã chọn, điện thoại hoạt động bình thường. Chế độ này không ảnh hưởng đến báo thức 05:30 và 06:00.",
        style = MaterialTheme.typography.bodyMedium.copy(
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
      )
    }

    // 3 mode options
    SectionCard(title = "Chọn chế độ") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ClockDisplayMode.entries.forEach { mode ->
          val selected = settings.mode == mode
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onUpdateSettings(settings.copy(mode = mode)) }
              .testTag("display_mode_${mode.key}"),
            shape = RoundedCornerShape(16.dp),
            color = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
              width = if (selected) 1.5.dp else 1.dp,
              color = if (selected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outline,
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = if (selected) Icons.Rounded.RadioButtonChecked
                else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = mode.labelVi,
                  style = MaterialTheme.typography.titleMedium.copy(
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                  ),
                )
                Text(
                  text = mode.descriptionVi,
                  style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                )
              }
            }
          }
        }
      }
    }

    // Mode-specific time window editors
    when (settings.mode) {
      ClockDisplayMode.ALWAYS_ON -> {
        SectionCard(title = "Hiển thị 24/24 giờ") {
          Text(
            text = "Khi mở ứng dụng WAKE UP hoặc chế độ đồng hồ toàn màn hình, màn hình sẽ luôn sáng liên tục theo độ sáng riêng bạn chọn bên dưới.",
            style = MaterialTheme.typography.bodyMedium.copy(
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
          )
        }
      }

      ClockDisplayMode.SINGLE_WINDOW -> {
        SectionCard(title = "Khung giờ hiển thị") {
          WindowEditorRow(
            window = settings.singleWindow,
            showToggle = false,
            showDelete = false,
            onToggle = {},
            onEditStart = {
              editingTime = PendingWindowTimeEdit(
                isSingle = true,
                windowId = settings.singleWindow.id,
                isStart = true,
                initialHour = settings.singleWindow.startHour,
                initialMinute = settings.singleWindow.startMinute,
              )
            },
            onEditEnd = {
              editingTime = PendingWindowTimeEdit(
                isSingle = true,
                windowId = settings.singleWindow.id,
                isStart = false,
                initialHour = settings.singleWindow.endHour,
                initialMinute = settings.singleWindow.endMinute,
              )
            },
            onDelete = {},
          )
          if (settings.singleWindow.spansMidnight) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Khung giờ này kéo dài qua nửa đêm sang ngày hôm sau.",
              style = MaterialTheme.typography.labelMedium.copy(
                color = MaterialTheme.colorScheme.primary,
              ),
            )
          }
        }
      }

      ClockDisplayMode.MULTIPLE_WINDOWS -> {
        SectionCard(title = "Các khung giờ trong ngày") {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            settings.multipleWindows.forEachIndexed { index, window ->
              WindowEditorRow(
                window = window,
                showToggle = true,
                showDelete = settings.multipleWindows.size > 1,
                onToggle = { enabled ->
                  val updated = settings.multipleWindows.map {
                    if (it.id == window.id) it.copy(enabled = enabled) else it
                  }
                  onUpdateSettings(settings.copy(multipleWindows = updated))
                },
                onEditStart = {
                  editingTime = PendingWindowTimeEdit(
                    isSingle = false,
                    windowId = window.id,
                    isStart = true,
                    initialHour = window.startHour,
                    initialMinute = window.startMinute,
                  )
                },
                onEditEnd = {
                  editingTime = PendingWindowTimeEdit(
                    isSingle = false,
                    windowId = window.id,
                    isStart = false,
                    initialHour = window.endHour,
                    initialMinute = window.endMinute,
                  )
                },
                onDelete = {
                  val updated = settings.multipleWindows.filterNot { it.id == window.id }
                  if (updated.isNotEmpty()) {
                    onUpdateSettings(settings.copy(multipleWindows = updated))
                  }
                },
              )
              if (index < settings.multipleWindows.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              }
            }

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedButton(
              onClick = {
                val nextId = (settings.multipleWindows.maxOfOrNull { it.id } ?: 0) + 1
                val newWindow = DisplayTimeWindow(
                  id = nextId,
                  startHour = 12,
                  startMinute = 0,
                  endHour = 13,
                  endMinute = 30,
                  enabled = true,
                )
                onUpdateSettings(
                  settings.copy(multipleWindows = settings.multipleWindows + newWindow),
                )
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("add_display_window_button"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Thêm khung giờ")
            }
          }
        }
      }
    }

    // Separate visual style & brightness for Display Clock Mode
    SectionCard(title = "Giao diện và độ sáng riêng") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Chế độ xem ngang", style = MaterialTheme.typography.bodyLarge)
          Text(
            "Xoay đồng hồ nằm ngang khi đặt điện thoại nằm ngang.",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
          )
        }
        Switch(
          checked = settings.landscapeMode,
          onCheckedChange = { onUpdateSettings(settings.copy(landscapeMode = it)) },
          modifier = Modifier.testTag("display_landscape_switch"),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))
      Text("Kích thước số đồng hồ (sp)", style = MaterialTheme.typography.bodyLarge)
      Text(
        "Nhập trực tiếp cỡ chữ từ 40 đến 220. Thay đổi sẽ áp dụng ngay cho đồng hồ toàn màn hình.",
        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
      )
      Spacer(modifier = Modifier.height(8.dp))
      OutlinedTextField(
        value = clockSizeText,
        onValueChange = { raw ->
          val digits = raw.filter(Char::isDigit).take(3)
          clockSizeText = digits
          digits.toIntOrNull()?.takeIf { it in 40..220 }?.let { size ->
            onUpdateSettings(settings.copy(clockSizeSp = size.toFloat()))
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("display_clock_size_input"),
        label = { Text("Cỡ chữ (sp)") },
        suffix = { Text("sp") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      )
      Spacer(modifier = Modifier.height(14.dp))
      Text("Màu số đồng hồ", style = MaterialTheme.typography.bodyLarge)
      Spacer(modifier = Modifier.height(8.dp))
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ThemePresets.textColors.forEach { (label, argb) ->
          val selected = settings.textColorArgb == argb
          Box(
            modifier = Modifier
              .size(42.dp)
              .clip(RoundedCornerShape(50))
              .background(Color(argb))
              .clickable { onUpdateSettings(settings.copy(textColorArgb = argb)) }
              .testTag("display_digit_color_$label"),
            contentAlignment = Alignment.Center,
          ) {
            if (selected) {
              Icon(Icons.Rounded.Check, contentDescription = label, tint = Color(argb).let { if (it.red + it.green + it.blue > 1.5f) Color.Black else Color.White })
            }
          }
        }
      }
      Text(
        "Ưu tiên màu dịu như vàng hổ phách hoặc xanh bạc hà để tránh ánh trắng chói.",
        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
      )
      // Live mini preview
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("display_mode_live_preview"),
        shape = RoundedCornerShape(18.dp),
        color = settings.backgroundColor,
        border = BorderStroke(1.dp, settings.accentColor.copy(alpha = 0.45f)),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "XEM TRƯỚC • ĐỘ SÁNG ${settings.brightnessPercent}%",
            style = MaterialTheme.typography.labelMedium.copy(
              color = settings.accentColor,
              letterSpacing = 1.sp,
            ),
          )
          Spacer(modifier = Modifier.height(8.dp))
          DigitalClockDisplay(
            nowMillis = nowMillis,
            appearance = previewAppearance,
            sizeScale = 0.62f,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Dedicated brightness slider
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.BrightnessLow,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Độ sáng màn hình đồng hồ", style = MaterialTheme.typography.bodyLarge)
        }
        Text(
          text = "${settings.brightnessPercent}%",
          style = MaterialTheme.typography.labelLarge.copy(
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          ),
        )
      }
      Slider(
        value = settings.brightnessPercent.toFloat(),
        onValueChange = { value ->
          val snapped = ((value / 5f).roundToInt() * 5).coerceIn(1, 100)
          onUpdateSettings(settings.copy(brightnessPercent = snapped))
        },
        valueRange = 1f..100f,
        steps = 19,
        modifier = Modifier.testTag("display_brightness_slider"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      // Dedicated background color presets
      Text("Màu nền riêng", style = MaterialTheme.typography.bodyLarge)
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ThemePresets.backgrounds.forEach { preset ->
          val selected = settings.backgroundPresetId == preset.id
          Surface(
            modifier = Modifier
              .width(86.dp)
              .height(54.dp)
              .clickable {
                onUpdateSettings(
                  settings.copy(
                    backgroundPresetId = preset.id,
                    backgroundColorArgb = preset.bgColorArgb,
                    textColorArgb = preset.suggestedTextArgb,
                    accentColorArgb = preset.accentArgb,
                    isDarkTheme = preset.isDark,
                  ),
                )
              }
              .testTag("display_bg_${preset.id}"),
            shape = RoundedCornerShape(12.dp),
            color = Color(preset.bgColorArgb),
            border = BorderStroke(
              width = if (selected) 2.5.dp else 1.dp,
              color = if (selected) Color(preset.accentArgb) else MaterialTheme.colorScheme.outline,
            ),
          ) {
            Box(modifier = Modifier.padding(6.dp)) {
              Text(
                text = preset.nameVi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = Color(preset.suggestedTextArgb),
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                modifier = Modifier.align(Alignment.BottomStart),
              )
              if (selected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = "Đang chọn",
                  tint = Color(preset.accentArgb),
                  modifier = Modifier
                    .size(14.dp)
                    .align(Alignment.TopEnd),
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Dedicated clock font selector
      Text("Phông chữ riêng", style = MaterialTheme.typography.bodyLarge)
      Spacer(modifier = Modifier.height(8.dp))
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ClockFontOption.entries.forEach { fontOpt ->
          val selected = settings.clockFontId == fontOpt.id
          Surface(
            modifier = Modifier
              .clickable { onUpdateSettings(settings.copy(clockFontId = fontOpt.id)) }
              .testTag("display_font_${fontOpt.id}"),
            shape = RoundedCornerShape(12.dp),
            color = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
              width = 1.dp,
              color = if (selected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outline,
            ),
          ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
              Text(
                text = "05:30",
                style = MaterialTheme.typography.titleMedium.copy(
                  fontFamily = fontOpt.toFontFamily(),
                  fontFeatureSettings = "tnum",
                  color = if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurface,
                ),
              )
              Text(
                text = fontOpt.styleNote,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Button(
        onClick = onOpenDisplayPreview,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("open_display_preview_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.OpenInFull,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("Mở thử màn hình đồng hồ")
      }
    }
  }

  // TimePicker dialog for start / end hour & minute
  editingTime?.let { edit ->
    val pickerState = rememberTimePickerState(
      initialHour = edit.initialHour,
      initialMinute = edit.initialMinute,
      is24Hour = true,
    )
    AlertDialog(
      onDismissRequest = { editingTime = null },
      title = {
        Text(
          text = if (edit.isStart) "Chọn giờ bắt đầu" else "Chọn giờ kết thúc",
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
            if (edit.isSingle) {
              val updated = if (edit.isStart) {
                settings.singleWindow.copy(startHour = pickerState.hour, startMinute = pickerState.minute)
              } else {
                settings.singleWindow.copy(endHour = pickerState.hour, endMinute = pickerState.minute)
              }
              onUpdateSettings(settings.copy(singleWindow = updated))
            } else {
              val updatedList = settings.multipleWindows.map { w ->
                if (w.id != edit.windowId) w
                else if (edit.isStart) w.copy(startHour = pickerState.hour, startMinute = pickerState.minute)
                else w.copy(endHour = pickerState.hour, endMinute = pickerState.minute)
              }
              onUpdateSettings(settings.copy(multipleWindows = updatedList))
            }
            editingTime = null
          },
          modifier = Modifier.testTag("confirm_display_window_time"),
        ) {
          Text("Lưu giờ")
        }
      },
      dismissButton = {
        TextButton(onClick = { editingTime = null }) {
          Text("Hủy")
        }
      },
    )
  }
}

@Composable
private fun WindowEditorRow(
  window: DisplayTimeWindow,
  showToggle: Boolean,
  showDelete: Boolean,
  onToggle: (Boolean) -> Unit,
  onEditStart: () -> Unit,
  onEditEnd: () -> Unit,
  onDelete: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    TimeChipButton(
      label = "Bắt đầu",
      time = window.startFormatted,
      enabled = window.enabled || !showToggle,
      onClick = onEditStart,
      modifier = Modifier
        .weight(1f)
        .testTag("window_start_${window.id}"),
    )
    Text(
      text = "–",
      style = MaterialTheme.typography.titleLarge.copy(
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      ),
    )
    TimeChipButton(
      label = "Kết thúc",
      time = window.endFormatted,
      enabled = window.enabled || !showToggle,
      onClick = onEditEnd,
      modifier = Modifier
        .weight(1f)
        .testTag("window_end_${window.id}"),
    )

    if (showToggle) {
      Switch(
        checked = window.enabled,
        onCheckedChange = onToggle,
        modifier = Modifier.testTag("window_switch_${window.id}"),
        colors = SwitchDefaults.colors(
          checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
          checkedTrackColor = MaterialTheme.colorScheme.primary,
        ),
      )
    }
    if (showDelete) {
      IconButton(
        onClick = onDelete,
        modifier = Modifier.testTag("window_delete_${window.id}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = "Xóa khung giờ",
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun TimeChipButton(
  label: String,
  time: String,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.clickable(onClick = onClick),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(
      1.dp,
      if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
      else MaterialTheme.colorScheme.outline,
    ),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
      )
      Text(
        text = time,
        style = MaterialTheme.typography.titleLarge.copy(
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          fontFeatureSettings = "tnum",
          color = if (enabled) MaterialTheme.colorScheme.onSurface
          else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
        ),
      )
    }
  }
}
