package com.example.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.data.AlarmConfig
import com.example.data.RingtonePlaybackMode
import com.example.data.VolumeSettings
import com.example.data.WakeUpRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AlarmForegroundService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var mediaPlayer: MediaPlayer? = null
  private var toneGenerator: ToneGenerator? = null
  private var wakeLock: PowerManager.WakeLock? = null
  private var audioFocusRequest: AudioFocusRequest? = null
  private var crescendoJob: Job? = null
  private var snippetLoopJob: Job? = null
  private var toneLoopJob: Job? = null
  private var autoStopJob: Job? = null
  private var activeAlarmId: Int = 0
  private var currentGain: Float = 0.1f

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    ensureNotificationChannel()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_DISMISS_ALARM -> {
        dismissAndStop()
        return START_NOT_STICKY
      }
      ACTION_START_ALARM, null -> {
        val alarmId = intent?.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, 1) ?: 1
        val fallbackLabel = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "Báo thức"
        val fallbackHour = intent?.getIntExtra(AlarmScheduler.EXTRA_ALARM_HOUR, 6) ?: 6
        val fallbackMinute = intent?.getIntExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, 0) ?: 0
        val isTest = intent?.getBooleanExtra(AlarmScheduler.EXTRA_IS_TEST, false) ?: false

        startAlarmFlow(alarmId, fallbackLabel, fallbackHour, fallbackMinute, isTest)
        return START_STICKY
      }
      else -> return START_NOT_STICKY
    }
  }

  private fun startAlarmFlow(
    alarmId: Int,
    fallbackLabel: String,
    fallbackHour: Int,
    fallbackMinute: Int,
    isTest: Boolean,
  ) {
    stopPlaybackResources()
    activeAlarmId = alarmId
    acquireWakeLock()

    val formattedFallbackTime = "%02d:%02d".format(fallbackHour, fallbackMinute)
    // Must call startForeground quickly on Android 8+
    val initialNotification = buildAlarmNotification(
      alarmId = alarmId,
      label = fallbackLabel,
      scheduledTime = formattedFallbackTime,
      isTest = isTest,
    )
    startForeground(NOTIFICATION_ID, initialNotification)

    // Launch AlarmActivity immediately for immediate visual takeover
    launchAlarmActivity(alarmId, fallbackLabel, formattedFallbackTime, isTest)

    serviceScope.launch {
      val repository = WakeUpRepository(applicationContext)
      val state = runCatching { repository.getCurrentState() }.getOrNull()

      val alarmConfig = state?.alarmById(alarmId) ?: AlarmConfig(
        id = alarmId,
        label = fallbackLabel,
        hour = fallbackHour,
        minute = fallbackMinute,
        enabled = true,
      )
      val volumeSettings = (state?.volumeSettings ?: VolumeSettings()).normalized()

      // Reschedule the next daily ring immediately for real alarms
      if (!isTest && alarmConfig.enabled) {
        AlarmScheduler.scheduleAlarm(applicationContext, alarmConfig)
      }

      val initialVolumePercent = if (volumeSettings.crescendoEnabled) {
        volumeSettings.startVolumePercent
      } else {
        100
      }
      currentGain = (initialVolumePercent / 100f).coerceIn(0.05f, 1.0f)

      AlarmRuntimeState.updateRinging(
        alarmId = alarmConfig.id,
        label = alarmConfig.label,
        scheduledTime = alarmConfig.formattedTime,
        volumePercent = initialVolumePercent,
        crescendoEnabled = volumeSettings.crescendoEnabled,
        isTest = isTest,
      )

      // Refresh notification with real label/time from DataStore
      val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      manager.notify(
        NOTIFICATION_ID,
        buildAlarmNotification(
          alarmId = alarmConfig.id,
          label = alarmConfig.label,
          scheduledTime = alarmConfig.formattedTime,
          isTest = isTest,
        ),
      )

      requestAudioFocus()
      startVibration()
      startAudioPlayback(alarmConfig.ringtoneUri, alarmConfig.playbackMode)
      startCrescendoRamp(volumeSettings)
      autoStopJob?.cancel()
      if (alarmConfig.autoDismissAfterSeconds > 0) {
        autoStopJob = serviceScope.launch {
          delay(alarmConfig.autoDismissAfterSeconds * 1_000L)
          dismissAndStop()
        }
      }
    }
  }

  private fun launchAlarmActivity(
    alarmId: Int,
    label: String,
    scheduledTime: String,
    isTest: Boolean,
  ) {
    val activityIntent = Intent(this, AlarmActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or
        Intent.FLAG_ACTIVITY_CLEAR_TOP or
        Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
      putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
      putExtra(EXTRA_SCHEDULED_TIME, scheduledTime)
      putExtra(AlarmScheduler.EXTRA_IS_TEST, isTest)
    }
    runCatching { startActivity(activityIntent) }
  }

  private fun startAudioPlayback(uriString: String, mode: RingtonePlaybackMode) {
    val targetUri = RingtonePreviewPlayer.resolvePlayableUri(uriString)
    val started = tryPlayUri(targetUri, mode)
    if (!started && uriString.isNotBlank()) {
      // Fallback to system default alarm tone if custom file was deleted/unreadable
      val defaultUri = RingtonePreviewPlayer.resolvePlayableUri("")
      if (!tryPlayUri(defaultUri, mode)) {
        startFallbackToneGenerator()
      }
    } else if (!started) {
      startFallbackToneGenerator()
    }
  }

  private fun tryPlayUri(uri: android.net.Uri, mode: RingtonePlaybackMode): Boolean {
    return try {
      val player = MediaPlayer().apply {
        setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build(),
        )
        setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
        setDataSource(applicationContext, uri)
        isLooping = true
        setVolume(currentGain, currentGain)
        setOnErrorListener { _, _, _ ->
          startFallbackToneGenerator()
          true
        }
        prepare()
        start()
      }
      mediaPlayer = player

      if (mode == RingtonePlaybackMode.FIRST_10_SECONDS) {
        snippetLoopJob?.cancel()
        snippetLoopJob = serviceScope.launch {
          while (isActive) {
            delay(10_000L)
            runCatching {
              mediaPlayer?.takeIf { it.isPlaying }?.seekTo(0)
            }
          }
        }
      }
      true
    } catch (_: Exception) {
      mediaPlayer?.release()
      mediaPlayer = null
      false
    }
  }

  private fun startFallbackToneGenerator() {
    toneLoopJob?.cancel()
    runCatching {
      toneGenerator?.release()
      val gen = ToneGenerator(AudioManager.STREAM_ALARM, (currentGain * 100).toInt().coerceIn(10, 100))
      toneGenerator = gen
      toneLoopJob = serviceScope.launch {
        while (isActive) {
          runCatching {
            gen.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 600)
          }
          delay(1_100L)
        }
      }
    }
  }

  private fun startCrescendoRamp(settings: VolumeSettings) {
    crescendoJob?.cancel()
    if (!settings.crescendoEnabled) {
      applyGain(1.0f, 100)
      return
    }

    crescendoJob = serviceScope.launch {
      var elapsedSeconds = 0
      while (isActive) {
        val percent = AlarmTimeCalculator.computeVolumePercentAt(elapsedSeconds, settings)
        val gain = (percent / 100f).coerceIn(0.05f, 1.0f)
        applyGain(gain, percent)
        if (percent >= 100) break
        delay(settings.intervalSeconds * 1_000L)
        elapsedSeconds += settings.intervalSeconds
      }
    }
  }

  private fun applyGain(gain: Float, percent: Int) {
    currentGain = gain
    runCatching { mediaPlayer?.setVolume(gain, gain) }
    AlarmRuntimeState.updateVolume(percent)
  }

  private fun acquireWakeLock() {
    val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
    if (wakeLock?.isHeld == true) return
    wakeLock = pm.newWakeLock(
      PowerManager.PARTIAL_WAKE_LOCK,
      "WakeUp:AlarmServiceWakeLock",
    ).apply {
      acquire(15 * 60 * 1000L) // Max 15 minutes safety cap
    }
  }

  private fun releaseWakeLock() {
    wakeLock?.let { wl ->
      if (wl.isHeld) runCatching { wl.release() }
    }
    wakeLock = null
  }

  private fun requestAudioFocus() {
    val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build(),
        )
        .setAcceptsDelayedFocusGain(false)
        .setOnAudioFocusChangeListener { /* Keep alarm audible */ }
        .build()
      audioFocusRequest = request
      audioManager.requestAudioFocus(request)
    } else {
      @Suppress("DEPRECATION")
      audioManager.requestAudioFocus(
        null,
        AudioManager.STREAM_ALARM,
        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT,
      )
    }
  }

  private fun abandonAudioFocus() {
    val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
      audioFocusRequest = null
    } else {
      @Suppress("DEPRECATION")
      audioManager.abandonAudioFocus(null)
    }
  }

  private fun startVibration() {
    val vibrator = getVibrator()
    if (!vibrator.hasVibrator()) return
    val pattern = longArrayOf(0, 600, 400, 600, 800)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
    } else {
      @Suppress("DEPRECATION")
      vibrator.vibrate(pattern, 0)
    }
  }

  private fun stopVibration() {
    runCatching { getVibrator().cancel() }
  }

  private fun getVibrator(): Vibrator {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
      manager.defaultVibrator
    } else {
      @Suppress("DEPRECATION")
      getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
  }

  private fun ensureNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val channel = NotificationChannel(
        CHANNEL_ID,
        getString(R.string.alarm_channel_name),
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = getString(R.string.alarm_channel_desc)
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        setBypassDnd(true)
        enableVibration(false)
        setSound(null, null) // Service manages crescendo audio directly
      }
      manager.createNotificationChannel(channel)
    }
  }

  private fun buildAlarmNotification(
    alarmId: Int,
    label: String,
    scheduledTime: String,
    isTest: Boolean,
  ): Notification {
    val fullScreenIntent = Intent(this, AlarmActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or
        Intent.FLAG_ACTIVITY_CLEAR_TOP or
        Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
      putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
      putExtra(EXTRA_SCHEDULED_TIME, scheduledTime)
      putExtra(AlarmScheduler.EXTRA_IS_TEST, isTest)
    }
    val fullScreenPendingIntent = PendingIntent.getActivity(
      this,
      2000 + alarmId,
      fullScreenIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val dismissIntent = Intent(this, AlarmForegroundService::class.java).apply {
      action = ACTION_DISMISS_ALARM
    }
    val dismissPendingIntent = PendingIntent.getService(
      this,
      3000 + alarmId,
      dismissIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val title = if (isTest) "Thử báo thức • $scheduledTime" else "$scheduledTime • $label"
    val body = getString(R.string.alarm_dismiss_button)

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(title)
      .setContentText(body)
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setPriority(NotificationCompat.PRIORITY_MAX)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setOngoing(true)
      .setAutoCancel(false)
      .setContentIntent(fullScreenPendingIntent)
      .setFullScreenIntent(fullScreenPendingIntent, true)
      .addAction(
        android.R.drawable.ic_lock_idle_alarm,
        "Tắt chuông",
        dismissPendingIntent,
      )
      .build()
  }

  private fun stopPlaybackResources() {
    autoStopJob?.cancel()
    autoStopJob = null
    crescendoJob?.cancel()
    crescendoJob = null
    snippetLoopJob?.cancel()
    snippetLoopJob = null
    toneLoopJob?.cancel()
    toneLoopJob = null

    mediaPlayer?.let { player ->
      runCatching { if (player.isPlaying) player.stop() }
      runCatching { player.release() }
    }
    mediaPlayer = null

    toneGenerator?.let { gen -> runCatching { gen.release() } }
    toneGenerator = null

    stopVibration()
    abandonAudioFocus()
    releaseWakeLock()
  }

  private fun dismissAndStop() {
    stopPlaybackResources()
    AlarmRuntimeState.markDismissed()
    stopForeground(STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  override fun onDestroy() {
    stopPlaybackResources()
    if (AlarmRuntimeState.activeAlarm.value.isRinging) {
      AlarmRuntimeState.markDismissed()
    }
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    const val CHANNEL_ID = "wakeup_alarm_channel_v1"
    const val NOTIFICATION_ID = 7001
    const val ACTION_START_ALARM = "com.example.alarm.ACTION_START_ALARM"
    const val ACTION_DISMISS_ALARM = "com.example.alarm.ACTION_DISMISS_ALARM"
    const val EXTRA_SCHEDULED_TIME = "extra_scheduled_time"

    fun dismiss(context: Context) {
      val intent = Intent(context, AlarmForegroundService::class.java).apply {
        action = ACTION_DISMISS_ALARM
      }
      runCatching { context.startService(intent) }
    }
  }
}
