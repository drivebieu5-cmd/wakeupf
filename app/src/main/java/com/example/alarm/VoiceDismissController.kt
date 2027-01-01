package com.example.alarm

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface VoiceListenState {
  data object Idle : VoiceListenState
  data object Listening : VoiceListenState
  data class Heard(val text: String) : VoiceListenState
  data object DismissMatched : VoiceListenState
  data object PermissionMissing : VoiceListenState
  data object Unavailable : VoiceListenState
  data class Error(val messageVi: String) : VoiceListenState
}

class VoiceDismissController(
  private val context: Context,
  private val onDismissPhraseDetected: () -> Unit,
) {
  private val mainHandler = Handler(Looper.getMainLooper())
  private var speechRecognizer: SpeechRecognizer? = null
  private var shouldKeepListening = false
  private var restartRunnable: Runnable? = null
  private var speechConfirmationRunnable: Runnable? = null
  private var speechCandidate = false

  private val _state = MutableStateFlow<VoiceListenState>(VoiceListenState.Idle)
  val state: StateFlow<VoiceListenState> = _state.asStateFlow()

  fun startListening() {
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
      _state.value = VoiceListenState.Unavailable
      return
    }
    if (!AlarmScheduler.getPermissionStatus(context).hasMicrophonePermission) {
      _state.value = VoiceListenState.PermissionMissing
      return
    }
    shouldKeepListening = true
    mainHandler.post { beginSession() }
  }

  fun stopListening() {
    shouldKeepListening = false
    restartRunnable?.let { mainHandler.removeCallbacks(it) }
    restartRunnable = null
    speechConfirmationRunnable?.let { mainHandler.removeCallbacks(it) }
    speechConfirmationRunnable = null
    speechCandidate = false
    mainHandler.post {
      speechRecognizer?.let { recognizer ->
        runCatching { recognizer.stopListening() }
        runCatching { recognizer.cancel() }
        runCatching { recognizer.destroy() }
      }
      speechRecognizer = null
      if (_state.value !is VoiceListenState.DismissMatched) {
        _state.value = VoiceListenState.Idle
      }
    }
  }

  private fun beginSession() {
    if (!shouldKeepListening) return

    speechRecognizer?.let { old ->
      runCatching { old.cancel() }
      runCatching { old.destroy() }
    }

    val recognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
    if (recognizer == null) {
      _state.value = VoiceListenState.Unavailable
      return
    }
    speechRecognizer = recognizer

    recognizer.setRecognitionListener(object : RecognitionListener {
      override fun onReadyForSpeech(params: Bundle?) {
        if (shouldKeepListening) {
          _state.value = VoiceListenState.Listening
        }
      }

      override fun onBeginningOfSpeech() {
        if (!shouldKeepListening || speechCandidate) return
        // Do not dismiss just because the recognizer/microphone became active.
        // Wait briefly after a genuine speech-start callback to filter startup
        // noise and short audio glitches. No keyword or transcript is required.
        speechCandidate = true
        val confirmation = Runnable {
          if (shouldKeepListening && speechCandidate) {
            confirmSpeechAndDismiss()
          }
        }
        speechConfirmationRunnable = confirmation
        mainHandler.postDelayed(confirmation, 650L)
      }

      override fun onRmsChanged(rmsdB: Float) = Unit
      override fun onBufferReceived(buffer: ByteArray?) = Unit
      override fun onEndOfSpeech() {
        if (shouldKeepListening && speechCandidate) {
          confirmSpeechAndDismiss()
        }
      }

      override fun onError(error: Int) {
        if (!shouldKeepListening) return
        speechConfirmationRunnable?.let { mainHandler.removeCallbacks(it) }
        speechConfirmationRunnable = null
        speechCandidate = false
        when (error) {
          SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
            shouldKeepListening = false
            _state.value = VoiceListenState.PermissionMissing
          }
          SpeechRecognizer.ERROR_NO_MATCH,
          SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
          -> {
            scheduleRestart(450L)
          }
          SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
            scheduleRestart(900L)
          }
          SpeechRecognizer.ERROR_AUDIO,
          SpeechRecognizer.ERROR_CLIENT,
          -> {
            _state.value = VoiceListenState.Error("Đang khởi động lại micro...")
            scheduleRestart(1_000L)
          }
          SpeechRecognizer.ERROR_NETWORK,
          SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
          -> {
            _state.value = VoiceListenState.Error("Nhận diện giọng nói ngoại tuyến không sẵn sàng")
            scheduleRestart(1_800L)
          }
          else -> {
            scheduleRestart(1_000L)
          }
        }
      }

      override fun onResults(results: Bundle?) {
        handleMatches(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION), isFinal = true)
      }

      override fun onPartialResults(partialResults: Bundle?) {
        handleMatches(
          partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION),
          isFinal = false,
        )
      }

      override fun onEvent(eventType: Int, params: Bundle?) = Unit
    })

    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "vi-VN")
      putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
      putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
    }

    runCatching {
      recognizer.startListening(intent)
      _state.value = VoiceListenState.Listening
    }.onFailure {
      scheduleRestart(1_200L)
    }
  }

  private fun confirmSpeechAndDismiss() {
    if (!shouldKeepListening) return
    shouldKeepListening = false
    speechCandidate = false
    speechConfirmationRunnable?.let { mainHandler.removeCallbacks(it) }
    speechConfirmationRunnable = null
    _state.value = VoiceListenState.DismissMatched
    stopListening()
    onDismissPhraseDetected()
  }

  private fun handleMatches(matches: List<String>?, isFinal: Boolean) {
    if (!shouldKeepListening) return
    val list = matches.orEmpty()
    if (list.isNotEmpty()) {
      _state.value = VoiceListenState.Heard(list.first())
      // Speech onset is handled by onBeginningOfSpeech(). Do not require
      // any transcript or recognized keyword to dismiss the alarm.
    }
    if (isFinal && shouldKeepListening) {
      scheduleRestart(400L)
    }
  }

  private fun scheduleRestart(delayMs: Long) {
    restartRunnable?.let { mainHandler.removeCallbacks(it) }
    val runnable = Runnable { beginSession() }
    restartRunnable = runnable
    mainHandler.postDelayed(runnable, delayMs)
  }
}
