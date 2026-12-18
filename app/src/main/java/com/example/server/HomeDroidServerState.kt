package com.example.server

import com.example.data.LogLevel
import com.example.data.ModuleId
import com.example.data.ServerLogEntry
import com.example.data.ServerRuntimeState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

object HomeDroidServerState {
  private const val MAX_LOGS = 250
  private val logCounter = AtomicLong(1L)
  private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

  private val _state = MutableStateFlow(ServerRuntimeState())
  val state: StateFlow<ServerRuntimeState> = _state.asStateFlow()

  private val _logs = MutableStateFlow<List<ServerLogEntry>>(emptyList())
  val logs: StateFlow<List<ServerLogEntry>> = _logs.asStateFlow()

  fun setStarting(port: Int) {
    _state.update {
      it.copy(isStarting = true, port = port, lastError = null)
    }
  }

  fun setRunning(port: Int, modules: Set<ModuleId>, clipboard: String) {
    _state.update {
      it.copy(
        isRunning = true,
        isStarting = false,
        port = port,
        startedAtMs = System.currentTimeMillis(),
        lastError = null,
        enabledModules = modules,
        clipboardText = clipboard,
      )
    }
  }

  fun setStopped(error: String? = null) {
    _state.update {
      it.copy(
        isRunning = false,
        isStarting = false,
        startedAtMs = 0L,
        activeConnections = 0,
        lastError = error,
      )
    }
  }

  fun updateModules(modules: Set<ModuleId>) {
    _state.update { it.copy(enabledModules = modules) }
  }

  fun updateClipboard(text: String) {
    _state.update { it.copy(clipboardText = text) }
  }

  fun onConnectionOpened() {
    _state.update {
      it.copy(
        activeConnections = it.activeConnections + 1,
        requestCount = it.requestCount + 1,
      )
    }
  }

  fun onConnectionClosed() {
    _state.update {
      it.copy(activeConnections = (it.activeConnections - 1).coerceAtLeast(0))
    }
  }

  fun addLog(level: LogLevel, message: String) {
    val stamp = synchronized(timeFormat) { timeFormat.format(Date()) }
    val entry = ServerLogEntry(
      id = logCounter.getAndIncrement(),
      timestamp = stamp,
      level = level,
      message = message,
    )
    _logs.update { current ->
      val next = listOf(entry) + current
      if (next.size > MAX_LOGS) next.subList(0, MAX_LOGS) else next
    }
  }

  fun clearLogs() {
    _logs.value = emptyList()
    addLog(LogLevel.SYSTEM, "Log buffer cleared")
  }
}
