package com.example.display

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ClockDisplayRuntimeState {
  private val _stopSignal = MutableStateFlow(0)
  val stopSignal: StateFlow<Int> = _stopSignal.asStateFlow()

  private val _isDisplayOpen = MutableStateFlow(false)
  val isDisplayOpen: StateFlow<Boolean> = _isDisplayOpen.asStateFlow()

  fun setDisplayOpen(open: Boolean) {
    _isDisplayOpen.value = open
  }

  fun requestStop() {
    _stopSignal.value = _stopSignal.value + 1
  }
}
