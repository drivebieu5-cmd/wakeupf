package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.alarm.SystemPermissionStatus
import com.example.data.AppearanceSettings
import com.example.data.ClockDisplaySettings
import com.example.data.VolumeSettings
import com.example.data.WakeUpState

enum class SettingsSection(val labelVi: String) {
  DISPLAY("Hiển thị"),
  APPEARANCE("Giao diện"),
  VOLUME("Âm lượng"),
  SYSTEM("Hệ thống"),
}

@Composable
fun SettingsScreen(
  state: WakeUpState,
  nowMillis: Long,
  permissionStatus: SystemPermissionStatus,
  alarmStreamVolumePercent: Int,
  initialSection: SettingsSection = SettingsSection.DISPLAY,
  onApplyAppearance: (AppearanceSettings) -> Unit,
  onResetAppearance: () -> Unit,
  onUpdateClockDisplaySettings: (ClockDisplaySettings) -> Unit,
  onOpenDisplayPreview: () -> Unit,
  onUpdateVolumeSettings: (VolumeSettings) -> Unit,
  onBoostSystemVolume: () -> Unit,
  onRequestExactAlarm: () -> Unit,
  onRequestFullScreenIntent: () -> Unit,
  onRequestNotifications: () -> Unit,
  onRequestMicrophone: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var activeSection by remember(initialSection) { mutableStateOf(initialSection) }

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
        text = "Cài đặt",
        style = MaterialTheme.typography.headlineMedium.copy(
          color = state.appearanceSettings.textColor,
          fontWeight = FontWeight.Bold,
        ),
      )
      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SettingsSection.entries.forEach { section ->
          val selected = activeSection == section
          FilterChip(
            selected = selected,
            onClick = { activeSection = section },
            modifier = Modifier.testTag("settings_tab_${section.name.lowercase()}"),
            shape = RoundedCornerShape(14.dp),
            label = {
              Text(
                text = section.labelVi,
                maxLines = 1,
                style = MaterialTheme.typography.labelLarge,
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.primary,
            ),
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      when (activeSection) {
        SettingsSection.DISPLAY -> SettingsDisplayTab(
          settings = state.clockDisplaySettings,
          nowMillis = nowMillis,
          onUpdateSettings = onUpdateClockDisplaySettings,
          onOpenDisplayPreview = onOpenDisplayPreview,
        )
        SettingsSection.APPEARANCE -> SettingsAppearanceTab(
          savedAppearance = state.appearanceSettings,
          nowMillis = nowMillis,
          onApply = onApplyAppearance,
          onResetDefault = onResetAppearance,
        )
        SettingsSection.VOLUME -> SettingsVolumeTab(
          volumeSettings = state.volumeSettings,
          alarmStreamVolumePercent = alarmStreamVolumePercent,
          onUpdateVolumeSettings = onUpdateVolumeSettings,
          onBoostSystemVolume = onBoostSystemVolume,
        )
        SettingsSection.SYSTEM -> SettingsSystemTab(
          permissionStatus = permissionStatus,
          onRequestExactAlarm = onRequestExactAlarm,
          onRequestFullScreenIntent = onRequestFullScreenIntent,
          onRequestNotifications = onRequestNotifications,
          onRequestMicrophone = onRequestMicrophone,
        )
      }

      Spacer(modifier = Modifier.height(28.dp))
    }
  }
}
