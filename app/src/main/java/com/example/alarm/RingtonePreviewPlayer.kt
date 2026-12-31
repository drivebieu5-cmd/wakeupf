package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import com.example.data.RingtonePlaybackMode

class RingtonePreviewPlayer(private val context: Context) {
  private var mediaPlayer: MediaPlayer? = null
  private val handler = Handler(Looper.getMainLooper())
  private var stopRunnable: Runnable? = null

  fun playPreview(
    uriString: String,
    mode: RingtonePlaybackMode,
    onCompleted: () -> Unit,
  ) {
    stop()
    val targetUri = resolvePlayableUri(uriString)
    try {
      val player = MediaPlayer().apply {
        setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build(),
        )
        setDataSource(context, targetUri)
        isLooping = false
        setVolume(0.75f, 0.75f)
        setOnCompletionListener {
          stop()
          onCompleted()
        }
        setOnErrorListener { _, _, _ ->
          stop()
          onCompleted()
          true
        }
        prepare()
        start()
      }
      mediaPlayer = player

      if (mode == RingtonePlaybackMode.FIRST_10_SECONDS) {
        val runnable = Runnable {
          stop()
          onCompleted()
        }
        stopRunnable = runnable
        handler.postDelayed(runnable, 10_000L)
      }
    } catch (_: Exception) {
      // Try default system alarm URI if custom file became unavailable
      if (uriString.isNotBlank()) {
        playPreview("", mode, onCompleted)
      } else {
        stop()
        onCompleted()
      }
    }
  }

  fun stop() {
    stopRunnable?.let { handler.removeCallbacks(it) }
    stopRunnable = null
    mediaPlayer?.let { player ->
      runCatching {
        if (player.isPlaying) player.stop()
      }
      runCatching { player.release() }
    }
    mediaPlayer = null
  }

  companion object {
    fun resolvePlayableUri(uriString: String): Uri {
      if (uriString.isNotBlank()) {
        return Uri.parse(uriString)
      }
      return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    fun queryDisplayName(context: Context, uri: Uri): String {
      return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
          ?.use { cursor ->
            if (cursor.moveToFirst()) {
              val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
              if (index >= 0) cursor.getString(index) else null
            } else {
              null
            }
          }
      }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Nhạc chuông đã chọn"
    }
  }
}
