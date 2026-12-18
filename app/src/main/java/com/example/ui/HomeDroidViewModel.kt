package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppTab
import com.example.data.CompanionInfo
import com.example.data.DeviceVitals
import com.example.data.FileRoot
import com.example.data.LogLevel
import com.example.data.MacroButton
import com.example.data.ModuleConfig
import com.example.data.ModuleId
import com.example.data.PreferencesStore
import com.example.data.ServerLogEntry
import com.example.data.ServerRuntimeState
import com.example.data.ServerTheme
import com.example.data.ServiceBookmark
import com.example.data.SharedFileItem
import com.example.server.HomeDroidServerService
import com.example.server.HomeDroidServerState
import com.example.storage.LocalStorageManager
import com.example.system.DeviceVitalsReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class TextEditorState(
  val root: FileRoot,
  val relativePath: String,
  val fileName: String,
  val content: String,
)

data class HomeDroidUiState(
  val activeTab: AppTab = AppTab.DASHBOARD,
  val theme: ServerTheme = ServerTheme.EMERALD,
  val configuredPort: Int = PreferencesStore.DEFAULT_PORT,
  val useWakeLock: Boolean = true,
  val keepScreenAwake: Boolean = false,
  val companionBaseUrl: String = "",
  val showSettings: Boolean = false,
  val showStandbyClock: Boolean = false,
  val vitals: DeviceVitals = DeviceVitals(),
  val server: ServerRuntimeState = ServerRuntimeState(),
  val modules: List<ModuleConfig> = emptyList(),
  val fileRoot: FileRoot = FileRoot.NAS,
  val currentDir: String = "",
  val files: List<SharedFileItem> = emptyList(),
  val editorState: TextEditorState? = null,
  val macroButtons: List<MacroButton> = emptyList(),
  val lastMacroStatus: String? = null,
  val bookmarks: List<ServiceBookmark> = emptyList(),
  val isPingingBookmarks: Boolean = false,
  val logs: List<ServerLogEntry> = emptyList(),
  val logFilter: LogLevel? = null,
  val toastMessage: String? = null,
)

class HomeDroidViewModel(application: Application) : AndroidViewModel(application) {
  private val prefs = PreferencesStore(application)
  private val vitalsReader = DeviceVitalsReader(application)
  val storage = LocalStorageManager(application)

  private val _uiState = MutableStateFlow(
    HomeDroidUiState(
      theme = prefs.theme,
      configuredPort = prefs.serverPort,
      useWakeLock = prefs.useWakeLock,
      keepScreenAwake = prefs.keepScreenAwake,
      companionBaseUrl = prefs.companionBaseUrl,
      vitals = vitalsReader.read(),
      server = HomeDroidServerState.state.value.copy(
        port = prefs.serverPort,
        enabledModules = prefs.getEnabledModules(),
        clipboardText = prefs.clipboardText,
      ),
      modules = buildModulesList(prefs.getEnabledModules(), prefs.serverPort),
      macroButtons = prefs.getMacroButtons(),
      bookmarks = prefs.getBookmarks(),
    )
  )
  val uiState: StateFlow<HomeDroidUiState> = _uiState.asStateFlow()

  val desktopCompanionModules: List<CompanionInfo> = listOf(
    CompanionInfo("Jellyfin", 8096, "Media streaming & hardware transcoding", "Android 9+ / ARM64 or PC"),
    CompanionInfo("Home Assistant", 8123, "Smart home automation hub", "Android 9+ / ARM64 or Pi"),
    CompanionInfo("Immich", 2283, "Self-hosted photo & video backup", "Android 9+ / ARM64 or NAS"),
    CompanionInfo("qBittorrent", 8081, "Torrent downloads manager", "Android 9+ / ARM64 or PC"),
    CompanionInfo("llama.cpp AI", 8090, "Local LLM chat & OpenAI API", "ARM64 6GB+ RAM recommended"),
    CompanionInfo("AdGuard Home", 3000, "Network-wide DNS ad blocking", "Android 9+ / Root or Pi"),
  )

  init {
    HomeDroidServerState.updateModules(prefs.getEnabledModules())
    HomeDroidServerState.updateClipboard(prefs.clipboardText)
    refreshFiles()
    if (HomeDroidServerState.logs.value.isEmpty()) {
      val v = _uiState.value.vitals
      HomeDroidServerState.addLog(
        LogLevel.SYSTEM,
        "Homedroid ready on ${v.deviceModel} (Android ${v.androidVersion}, API ${v.apiLevel})",
      )
    }

    viewModelScope.launch {
      HomeDroidServerState.state.collect { serverState ->
        _uiState.update { current ->
          current.copy(
            server = serverState,
            modules = buildModulesList(serverState.enabledModules, serverState.port),
          )
        }
      }
    }

    viewModelScope.launch {
      HomeDroidServerState.logs.collect { logs ->
        _uiState.update { it.copy(logs = logs) }
      }
    }

    // Periodic real vitals polling every 2.5s
    viewModelScope.launch {
      while (true) {
        val reading = withContext(Dispatchers.IO) { vitalsReader.read() }
        _uiState.update { it.copy(vitals = reading) }
        delay(2500L)
      }
    }
  }

  fun selectTab(tab: AppTab) {
    _uiState.update { it.copy(activeTab = tab) }
    if (tab == AppTab.FILES) refreshFiles()
  }

  fun setShowSettings(show: Boolean) {
    _uiState.update { it.copy(showSettings = show) }
  }

  fun setShowStandbyClock(show: Boolean) {
    _uiState.update { it.copy(showStandbyClock = show) }
  }

  fun clearToast() {
    _uiState.update { it.copy(toastMessage = null) }
  }

  fun showToast(message: String) {
    _uiState.update { it.copy(toastMessage = message) }
  }

  fun toggleServer() {
    val ctx = getApplication<Application>()
    if (_uiState.value.server.isRunning || _uiState.value.server.isStarting) {
      HomeDroidServerService.stop(ctx)
      showToast("Stopping server…")
    } else {
      HomeDroidServerService.start(ctx)
      showToast("Starting server on port ${prefs.serverPort}…")
    }
  }

  fun setTheme(theme: ServerTheme) {
    prefs.theme = theme
    _uiState.update { it.copy(theme = theme) }
  }

  fun updatePort(portText: String) {
    val parsed = portText.toIntOrNull()
    if (parsed == null || parsed !in 1024..65535) {
      showToast("Enter a valid port between 1024 and 65535")
      return
    }
    prefs.serverPort = parsed
    _uiState.update {
      it.copy(
        configuredPort = parsed,
        modules = buildModulesList(it.server.enabledModules, parsed),
      )
    }
    if (_uiState.value.server.isRunning) {
      HomeDroidServerService.restart(getApplication())
      showToast("Restarting server on port $parsed")
    } else {
      showToast("Port saved: $parsed")
    }
  }

  fun setUseWakeLock(enabled: Boolean) {
    prefs.useWakeLock = enabled
    _uiState.update { it.copy(useWakeLock = enabled) }
    if (_uiState.value.server.isRunning) {
      HomeDroidServerService.restart(getApplication())
    }
  }

  fun setKeepScreenAwake(enabled: Boolean) {
    prefs.keepScreenAwake = enabled
    _uiState.update { it.copy(keepScreenAwake = enabled) }
  }

  fun updateCompanionUrl(url: String) {
    val cleaned = url.trim().trimEnd('/')
    prefs.companionBaseUrl = cleaned
    _uiState.update { it.copy(companionBaseUrl = cleaned) }
  }

  fun toggleModule(id: ModuleId) {
    val current = prefs.getEnabledModules().toMutableSet()
    if (id in current) {
      current.remove(id)
      HomeDroidServerState.addLog(LogLevel.SYSTEM, "Module disabled: ${id.key}")
    } else {
      current.add(id)
      HomeDroidServerState.addLog(LogLevel.SYSTEM, "Module enabled: ${id.key}")
    }
    prefs.setEnabledModules(current)
    HomeDroidServerState.updateModules(current)
  }

  fun updateClipboard(text: String) {
    prefs.clipboardText = text
    HomeDroidServerState.updateClipboard(text)
    HomeDroidServerState.addLog(LogLevel.SYSTEM, "Clipboard relay saved (${text.length} chars)")
    showToast("Clipboard relay updated")
  }

  // --- Files / NAS operations ---
  fun selectFileRoot(root: FileRoot) {
    _uiState.update { it.copy(fileRoot = root, currentDir = "") }
    refreshFiles()
  }

  fun openDirectory(relativePath: String) {
    _uiState.update { it.copy(currentDir = relativePath) }
    refreshFiles()
  }

  fun goUpDirectory() {
    val cur = _uiState.value.currentDir
    if (cur.isEmpty()) return
    val parent = cur.substringBeforeLast('/', missingDelimiterValue = "")
    _uiState.update { it.copy(currentDir = parent) }
    refreshFiles()
  }

  fun refreshFiles() {
    viewModelScope.launch {
      val root = _uiState.value.fileRoot
      val dir = _uiState.value.currentDir
      val list = withContext(Dispatchers.IO) { storage.listFiles(root, dir) }
      _uiState.update { it.copy(files = list) }
    }
  }

  fun createFolder(name: String) {
    viewModelScope.launch {
      val root = _uiState.value.fileRoot
      val dir = _uiState.value.currentDir
      val result = withContext(Dispatchers.IO) { storage.createFolder(root, dir, name) }
      if (result.isSuccess) {
        HomeDroidServerState.addLog(LogLevel.SYSTEM, "Created folder '${name.trim()}' in ${root.folderName}")
        refreshFiles()
      } else {
        showToast(result.exceptionOrNull()?.message ?: "Could not create folder")
      }
    }
  }

  fun createTextFile(name: String, initialContent: String) {
    viewModelScope.launch {
      val root = _uiState.value.fileRoot
      val dir = _uiState.value.currentDir
      val safe = storage.sanitizeName(name)
      if (safe.isEmpty()) {
        showToast("Enter a valid file name")
        return@launch
      }
      val rel = if (dir.isEmpty()) safe else "$dir/$safe"
      val result = withContext(Dispatchers.IO) { storage.createOrUpdateTextFile(root, rel, initialContent) }
      if (result.isSuccess) {
        HomeDroidServerState.addLog(LogLevel.SYSTEM, "Saved file '$safe'")
        refreshFiles()
        openEditor(SharedFileItem(safe, rel, false, initialContent.length.toLong(), System.currentTimeMillis(), true))
      } else {
        showToast(result.exceptionOrNull()?.message ?: "Failed to create file")
      }
    }
  }

  fun importUri(uri: Uri) {
    viewModelScope.launch {
      val root = _uiState.value.fileRoot
      val dir = _uiState.value.currentDir
      val result = withContext(Dispatchers.IO) { storage.importFromUri(root, dir, uri) }
      if (result.isSuccess) {
        val item = result.getOrThrow()
        HomeDroidServerState.addLog(LogLevel.SYSTEM, "Imported '${item.name}' into ${root.folderName}")
        showToast("Imported ${item.name}")
        refreshFiles()
      } else {
        showToast(result.exceptionOrNull()?.message ?: "Import failed")
      }
    }
  }

  fun deleteFile(item: SharedFileItem) {
    viewModelScope.launch {
      val root = _uiState.value.fileRoot
      val ok = withContext(Dispatchers.IO) { storage.deleteEntry(root, item.relativePath) }
      if (ok) {
        HomeDroidServerState.addLog(LogLevel.WARN, "Deleted '${item.name}'")
        showToast("Deleted ${item.name}")
        refreshFiles()
      } else {
        showToast("Could not delete ${item.name}")
      }
    }
  }

  fun openEditor(item: SharedFileItem) {
    viewModelScope.launch {
      val root = _uiState.value.fileRoot
      val content = withContext(Dispatchers.IO) { storage.readTextFile(root, item.relativePath) } ?: ""
      _uiState.update {
        it.copy(
          editorState = TextEditorState(
            root = root,
            relativePath = item.relativePath,
            fileName = item.name,
            content = content,
          )
        )
      }
    }
  }

  fun closeEditor() {
    _uiState.update { it.copy(editorState = null) }
  }

  fun saveEditorContent(newContent: String) {
    val editor = _uiState.value.editorState ?: return
    viewModelScope.launch {
      val result = withContext(Dispatchers.IO) {
        storage.createOrUpdateTextFile(editor.root, editor.relativePath, newContent)
      }
      if (result.isSuccess) {
        HomeDroidServerState.addLog(LogLevel.SYSTEM, "Updated '${editor.fileName}'")
        showToast("Saved ${editor.fileName}")
        _uiState.update { it.copy(editorState = null) }
        refreshFiles()
      } else {
        showToast("Failed to save file")
      }
    }
  }

  fun resolveActualFile(relativePath: String): File? {
    return storage.resolveSafe(_uiState.value.fileRoot, relativePath)
  }

  // --- MacroPad real HTTP webhook triggers ---
  fun triggerMacro(button: MacroButton) {
    val base = _uiState.value.companionBaseUrl.trimEnd('/')
    val fullUrl = if (button.pathOrUrl.startsWith("http://") || button.pathOrUrl.startsWith("https://")) {
      button.pathOrUrl
    } else {
      "$base${if (button.pathOrUrl.startsWith("/")) button.pathOrUrl else "/${button.pathOrUrl}"}"
    }
    _uiState.update { it.copy(lastMacroStatus = "Sending ${button.label}…") }

    viewModelScope.launch {
      val outcome = withContext(Dispatchers.IO) { sendHttpRequest(button.method, fullUrl) }
      if (outcome.isSuccess) {
        val code = outcome.getOrThrow()
        val msg = "${button.label} → HTTP $code"
        _uiState.update { it.copy(lastMacroStatus = msg) }
        HomeDroidServerState.addLog(LogLevel.HTTP, "Macro $msg ($fullUrl)")
      } else {
        val err = outcome.exceptionOrNull()?.message ?: "Unreachable"
        val msg = "${button.label} failed: $err"
        _uiState.update { it.copy(lastMacroStatus = msg) }
        HomeDroidServerState.addLog(LogLevel.WARN, "Macro $msg ($fullUrl)")
      }
    }
  }

  fun addMacroButton(label: String, sublabel: String, pathOrUrl: String, method: String, accentHex: Long) {
    val newBtn = MacroButton(
      id = UUID.randomUUID().toString(),
      label = label.trim(),
      sublabel = sublabel.trim().ifEmpty { method },
      method = method.uppercase(),
      pathOrUrl = pathOrUrl.trim(),
      iconName = "bolt",
      accentHex = accentHex,
    )
    val updated = _uiState.value.macroButtons + newBtn
    prefs.saveMacroButtons(updated)
    _uiState.update { it.copy(macroButtons = updated) }
    showToast("Added '${newBtn.label}' button")
  }

  fun deleteMacroButton(id: String) {
    val updated = _uiState.value.macroButtons.filterNot { it.id == id }
    prefs.saveMacroButtons(updated)
    _uiState.update { it.copy(macroButtons = updated) }
  }

  // --- LAN Service Bookmarks + real HTTP ping ---
  fun addBookmark(name: String, url: String, category: String) {
    val cleanedUrl = url.trim()
    val parsedPort = try {
      val u = URL(cleanedUrl)
      if (u.port > 0) u.port else if (u.protocol == "https") 443 else 80
    } catch (_: Exception) {
      80
    }
    val bookmark = ServiceBookmark(
      id = UUID.randomUUID().toString(),
      name = name.trim(),
      port = parsedPort,
      url = cleanedUrl,
      category = category.trim().ifEmpty { "LAN" },
    )
    val updated = _uiState.value.bookmarks + bookmark
    prefs.saveBookmarks(updated)
    _uiState.update { it.copy(bookmarks = updated) }
    pingBookmarks()
  }

  fun deleteBookmark(id: String) {
    val updated = _uiState.value.bookmarks.filterNot { it.id == id }
    prefs.saveBookmarks(updated)
    _uiState.update { it.copy(bookmarks = updated) }
  }

  fun pingBookmarks() {
    val current = _uiState.value.bookmarks
    if (current.isEmpty() || _uiState.value.isPingingBookmarks) return
    _uiState.update { it.copy(isPingingBookmarks = true) }

    viewModelScope.launch {
      val checked = withContext(Dispatchers.IO) {
        current.map { b ->
          val start = System.currentTimeMillis()
          val res = sendHttpRequest("GET", b.url, timeoutMs = 1800)
          val elapsed = System.currentTimeMillis() - start
          if (res.isSuccess) {
            b.copy(isOnline = true, latencyMs = elapsed)
          } else {
            b.copy(isOnline = false, latencyMs = null)
          }
        }
      }
      _uiState.update { it.copy(bookmarks = checked, isPingingBookmarks = false) }
    }
  }

  fun setLogFilter(filter: LogLevel?) {
    _uiState.update { it.copy(logFilter = filter) }
  }

  fun clearLogs() {
    HomeDroidServerState.clearLogs()
  }

  private fun sendHttpRequest(method: String, targetUrl: String, timeoutMs: Int = 2500): Result<Int> {
    return try {
      val url = URL(targetUrl)
      val conn = url.openConnection() as HttpURLConnection
      conn.requestMethod = method
      conn.connectTimeout = timeoutMs
      conn.readTimeout = timeoutMs
      conn.instanceFollowRedirects = true
      if (method == "POST") {
        conn.doOutput = true
        conn.outputStream.use { it.write(ByteArray(0)) }
      }
      val code = conn.responseCode
      conn.disconnect()
      Result.success(code)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun buildModulesList(enabled: Set<ModuleId>, port: Int): List<ModuleConfig> = listOf(
    ModuleConfig(
      id = ModuleId.WEB_DASHBOARD,
      name = "Web Dashboard",
      subtitle = "Browser control panel with live vitals, modules & logs",
      endpoint = ":$port/",
      enabled = ModuleId.WEB_DASHBOARD in enabled,
      category = "Core",
      iconName = "dashboard",
    ),
    ModuleConfig(
      id = ModuleId.FILE_NAS,
      name = "Home NAS",
      subtitle = "Browse, upload, and download shared files over Wi-Fi",
      endpoint = ":$port/files",
      enabled = ModuleId.FILE_NAS in enabled,
      category = "Storage",
      iconName = "folder",
    ),
    ModuleConfig(
      id = ModuleId.WEB_HOST,
      name = "Static Web Host",
      subtitle = "Host custom HTML, CSS & JS pages from www/",
      endpoint = ":$port/site",
      enabled = ModuleId.WEB_HOST in enabled,
      category = "Hosting",
      iconName = "globe",
    ),
    ModuleConfig(
      id = ModuleId.VITALS_API,
      name = "Vitals JSON API",
      subtitle = "Live RAM, storage, battery & uptime for Home Assistant",
      endpoint = ":$port/api/vitals",
      enabled = ModuleId.VITALS_API in enabled,
      category = "Automation",
      iconName = "sensors",
    ),
    ModuleConfig(
      id = ModuleId.CLIPBOARD_RELAY,
      name = "Clipboard Relay",
      subtitle = "Share notes and URLs instantly between phone & PC",
      endpoint = ":$port/api/clipboard",
      enabled = ModuleId.CLIPBOARD_RELAY in enabled,
      category = "Desk",
      iconName = "clipboard",
    ),
  )
}
