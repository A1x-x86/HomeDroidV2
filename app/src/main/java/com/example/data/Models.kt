package com.example.data

enum class AppTab(val label: String) {
  DASHBOARD("Server"),
  MODULES("Modules"),
  FILES("Files"),
  MACROPAD("Deck"),
  LOGS("Logs"),
}

enum class ServerTheme(val id: String, val label: String, val description: String) {
  EMERALD("emerald", "Forest", "Charcoal & emerald"),
  OLED("oled", "OLED Black", "Pure black for AMOLED"),
  OCEAN("ocean", "Ocean", "Deep navy & cyan"),
  LIGHT("light", "Light", "Clean alabaster"),
}

enum class ModuleId(val key: String) {
  WEB_DASHBOARD("web_dashboard"),
  FILE_NAS("file_nas"),
  WEB_HOST("web_host"),
  VITALS_API("vitals_api"),
  CLIPBOARD_RELAY("clipboard_relay"),
}

data class ModuleConfig(
  val id: ModuleId,
  val name: String,
  val subtitle: String,
  val endpoint: String,
  val enabled: Boolean,
  val category: String,
  val iconName: String,
)

enum class LogLevel(val label: String) {
  SYSTEM("SYS"),
  HTTP("HTTP"),
  WARN("WARN"),
  ERROR("ERR"),
}

data class ServerLogEntry(
  val id: Long,
  val timestamp: String,
  val level: LogLevel,
  val message: String,
)

data class DeviceVitals(
  val ipAddress: String = "127.0.0.1",
  val isWifiConnected: Boolean = false,
  val networkLabel: String = "No Wi-Fi",
  val ramUsedMb: Long = 0L,
  val ramTotalMb: Long = 1L,
  val storageUsedMb: Long = 0L,
  val storageTotalMb: Long = 1L,
  val batteryPercent: Int = 0,
  val batteryTempC: Float = 0f,
  val batteryVoltageMv: Int = 0,
  val isCharging: Boolean = false,
  val cpuCores: Int = 1,
  val cpuAbi: String = "",
  val androidVersion: String = "",
  val apiLevel: Int = 22,
  val deviceModel: String = "",
) {
  val ramPercent: Float
    get() = if (ramTotalMb > 0) (ramUsedMb.toFloat() / ramTotalMb.toFloat()).coerceIn(0f, 1f) else 0f

  val storagePercent: Float
    get() = if (storageTotalMb > 0) {
      (storageUsedMb.toFloat() / storageTotalMb.toFloat()).coerceIn(0f, 1f)
    } else 0f
}

data class SharedFileItem(
  val name: String,
  val relativePath: String,
  val isDirectory: Boolean,
  val sizeBytes: Long,
  val lastModifiedMs: Long,
  val isTextEditable: Boolean,
)

enum class FileRoot(val label: String, val folderName: String, val urlPrefix: String) {
  NAS("Shared NAS", "shared", "/files"),
  WWW("Web Host", "www", "/site"),
}

data class MacroButton(
  val id: String,
  val label: String,
  val sublabel: String,
  val method: String,
  val pathOrUrl: String,
  val iconName: String,
  val accentHex: Long,
)

data class ServiceBookmark(
  val id: String,
  val name: String,
  val port: Int,
  val url: String,
  val category: String,
  val isOnline: Boolean? = null,
  val latencyMs: Long? = null,
)

data class CompanionInfo(
  val name: String,
  val defaultPort: Int,
  val role: String,
  val requirement: String,
)

data class ServerRuntimeState(
  val isRunning: Boolean = false,
  val isStarting: Boolean = false,
  val port: Int = 8800,
  val startedAtMs: Long = 0L,
  val requestCount: Long = 0L,
  val activeConnections: Int = 0,
  val lastError: String? = null,
  val enabledModules: Set<ModuleId> = ModuleId.entries.toSet(),
  val clipboardText: String = "",
)
