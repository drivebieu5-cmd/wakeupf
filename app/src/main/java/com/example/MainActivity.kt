package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alarm.AlarmScheduler
import com.example.data.ClockDisplayMode
import com.example.ui.WakeUpViewModel
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.ClockHomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsSection
import com.example.ui.theme.WakeUpTheme

enum class WakeUpTab(
  val labelVi: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  CLOCK("Đồng hồ", Icons.Rounded.Schedule, Icons.Outlined.Schedule, "nav_clock"),
  ALARMS("Báo thức", Icons.Rounded.Alarm, Icons.Outlined.Alarm, "nav_alarms"),
  SETTINGS("Cài đặt", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
}

class MainActivity : ComponentActivity() {

  private val viewModel: WakeUpViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      val state by viewModel.uiState.collectAsStateWithLifecycle()
      val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
      val previewingAlarmId by viewModel.previewingAlarmId.collectAsStateWithLifecycle()
      val permissionStatus by viewModel.permissionStatus.collectAsStateWithLifecycle()
      val alarmStreamVolumePercent by viewModel.alarmStreamVolumePercent.collectAsStateWithLifecycle()

      val context = LocalContext.current
      val lifecycleOwner = LocalLifecycleOwner.current

      // Keep system status/nav bars matching the user's dark or light theme
      val isDark = state.appearanceSettings.isDarkTheme
      LaunchedEffect(isDark) {
        enableEdgeToEdge(
          statusBarStyle = if (isDark) {
            SystemBarStyle.dark(Color.Transparent.toArgb())
          } else {
            SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
          },
          navigationBarStyle = if (isDark) {
            SystemBarStyle.dark(Color.Transparent.toArgb())
          } else {
            SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
          },
        )
      }

      // Keep MainActivity screen on when "Cả ngày" 24/24 mode is enabled
      val keepScreenOn = state.clockDisplaySettings.enabled &&
        state.clockDisplaySettings.mode == ClockDisplayMode.ALWAYS_ON
      DisposableEffect(keepScreenOn) {
        if (keepScreenOn) {
          window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
          window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
      }

      // Refresh permissions whenever returning from Android System Settings
      DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
          if (event == Lifecycle.Event.ON_RESUME) {
            viewModel.refreshSystemStatus()
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
      }

      val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
      ) {
        viewModel.refreshSystemStatus()
      }

      val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
      ) {
        viewModel.refreshSystemStatus()
      }

      var currentTab by remember { mutableStateOf(WakeUpTab.CLOCK) }
      var settingsInitialSection by remember { mutableStateOf(SettingsSection.DISPLAY) }

      BackHandler(enabled = currentTab != WakeUpTab.CLOCK) {
        viewModel.stopPreview()
        currentTab = WakeUpTab.CLOCK
      }

      WakeUpTheme(appearance = state.appearanceSettings) {
        Scaffold(
          modifier = Modifier.fillMaxSize(),
          containerColor = state.appearanceSettings.backgroundColor,
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
          bottomBar = {
            WakeUpBottomBar(
              currentTab = currentTab,
              onSelectTab = { next ->
                if (currentTab == WakeUpTab.ALARMS && next != WakeUpTab.ALARMS) {
                  viewModel.stopPreview()
                }
                if (next == WakeUpTab.SETTINGS && currentTab != WakeUpTab.SETTINGS) {
                  settingsInitialSection = SettingsSection.DISPLAY
                }
                currentTab = next
              },
            )
          },
        ) { innerPadding ->
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding)
              .statusBarsPadding(),
          ) {
            Crossfade(
              targetState = currentTab,
              animationSpec = tween(180),
              label = "tab_crossfade",
            ) { tab ->
              when (tab) {
                WakeUpTab.CLOCK -> ClockHomeScreen(
                  state = state,
                  nowMillis = nowMillis,
                  permissionStatus = permissionStatus,
                  onToggleAlarm = viewModel::toggleAlarm,
                  onOpenAlarms = { currentTab = WakeUpTab.ALARMS },
                  onOpenPermissions = {
                    settingsInitialSection = SettingsSection.SYSTEM
                    currentTab = WakeUpTab.SETTINGS
                  },
                  onIncreaseClockSize = {
                    val currentSize = state.appearanceSettings.clockSizeSp
                    viewModel.saveAppearanceSettings(
                      state.appearanceSettings.copy(
                        clockSizeSp = (currentSize + 12f).coerceAtMost(180f),
                      ),
                    )
                  },
                  onDecreaseClockSize = {
                    val currentSize = state.appearanceSettings.clockSizeSp
                    viewModel.saveAppearanceSettings(
                      state.appearanceSettings.copy(
                        clockSizeSp = (currentSize - 12f).coerceAtLeast(40f),
                      ),
                    )
                  },
                )
                WakeUpTab.ALARMS -> AlarmsScreen(
                  state = state,
                  nowMillis = nowMillis,
                  previewingAlarmId = previewingAlarmId,
                  permissionStatus = permissionStatus,
                  onToggleAlarm = viewModel::toggleAlarm,
                  onUpdateTime = viewModel::updateAlarmTime,
                  onPickRingtone = viewModel::updateAlarmRingtone,
                  onClearRingtone = viewModel::clearAlarmRingtoneToDefault,
                  onUpdatePlaybackMode = viewModel::updateAlarmPlaybackMode,
                  onUpdateAutoStop = viewModel::updateAlarmAutoStop,
                  onTogglePreview = viewModel::togglePreviewRingtone,
                  onTestAlarm = viewModel::testAlarm,
                  onToggleVoiceDismiss = viewModel::setVoiceDismissEnabled,
                  onRequestMicrophonePermission = {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                  },
                )
                WakeUpTab.SETTINGS -> SettingsScreen(
                  state = state,
                  nowMillis = nowMillis,
                  permissionStatus = permissionStatus,
                  alarmStreamVolumePercent = alarmStreamVolumePercent,
                  initialSection = settingsInitialSection,
                  onApplyAppearance = viewModel::saveAppearanceSettings,
                  onResetAppearance = viewModel::resetAppearanceToDefault,
                  onUpdateClockDisplaySettings = viewModel::saveClockDisplaySettings,
                  onOpenDisplayPreview = viewModel::openClockDisplayPreview,
                  onUpdateVolumeSettings = viewModel::saveVolumeSettings,
                  onBoostSystemVolume = viewModel::boostSystemAlarmVolume,
                  onRequestExactAlarm = { AlarmScheduler.openExactAlarmSettings(context) },
                  onRequestFullScreenIntent = { AlarmScheduler.openFullScreenIntentSettings(context) },
                  onRequestNotifications = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                      AlarmScheduler.openAppNotificationSettings(context)
                    }
                  },
                  onRequestMicrophone = {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                  },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WakeUpBottomBar(
  currentTab: WakeUpTab,
  onSelectTab: (WakeUpTab) -> Unit,
) {
  NavigationBar(
    containerColor = MaterialTheme.colorScheme.surfaceContainer,
    tonalElevation = 0.dp,
  ) {
    WakeUpTab.entries.forEach { tab ->
      val selected = tab == currentTab
      NavigationBarItem(
        selected = selected,
        onClick = { onSelectTab(tab) },
        modifier = Modifier.testTag(tab.testTag),
        icon = {
          Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = tab.labelVi,
          )
        },
        label = { Text(tab.labelVi) },
        colors = NavigationBarItemDefaults.colors(
          selectedIconColor = MaterialTheme.colorScheme.primary,
          selectedTextColor = MaterialTheme.colorScheme.primary,
          indicatorColor = MaterialTheme.colorScheme.primaryContainer,
          unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
          unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
      )
    }
  }
}
