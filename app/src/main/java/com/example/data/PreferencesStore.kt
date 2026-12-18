package com.example.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class PreferencesStore(context: Context) {
  private val prefs: SharedPreferences =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  var serverPort: Int
    get() = prefs.getInt(KEY_PORT, DEFAULT_PORT).coerceIn(1024, 65535)
    set(value) = prefs.edit().putInt(KEY_PORT, value.coerceIn(1024, 65535)).apply()

  var theme: ServerTheme
    get() {
      val id = prefs.getString(KEY_THEME, ServerTheme.EMERALD.id)
      return ServerTheme.entries.firstOrNull { it.id == id } ?: ServerTheme.EMERALD
    }
    set(value) = prefs.edit().putString(KEY_THEME, value.id).apply()

  var useWakeLock: Boolean
    get() = prefs.getBoolean(KEY_WAKE_LOCK, true)
    set(value) = prefs.edit().putBoolean(KEY_WAKE_LOCK, value).apply()

  var keepScreenAwake: Boolean
    get() = prefs.getBoolean(KEY_KEEP_SCREEN_ON, false)
    set(value) = prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, value).apply()

  var companionBaseUrl: String
    get() = prefs.getString(KEY_COMPANION_URL, "http://192.168.1.100:8810") ?: ""
    set(value) = prefs.edit().putString(KEY_COMPANION_URL, value.trim()).apply()

  var clipboardText: String
    get() = prefs.getString(KEY_CLIPBOARD, "Hello from Homedroid LAN relay!") ?: ""
    set(value) = prefs.edit().putString(KEY_CLIPBOARD, value).apply()

  fun getEnabledModules(): Set<ModuleId> {
    val saved = prefs.getStringSet(KEY_MODULES, null) ?: return ModuleId.entries.toSet()
    val parsed = saved.mapNotNull { key -> ModuleId.entries.firstOrNull { it.key == key } }.toSet()
    return if (parsed.isEmpty()) setOf(ModuleId.WEB_DASHBOARD) else parsed
  }

  fun setEnabledModules(modules: Set<ModuleId>) {
    prefs.edit().putStringSet(KEY_MODULES, modules.map { it.key }.toSet()).apply()
  }

  fun getMacroButtons(): List<MacroButton> {
    val raw = prefs.getString(KEY_MACROS, null) ?: return defaultMacros()
    return try {
      val arr = JSONArray(raw)
      val list = mutableListOf<MacroButton>()
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        list.add(
          MacroButton(
            id = obj.getString("id"),
            label = obj.getString("label"),
            sublabel = obj.optString("sublabel", ""),
            method = obj.optString("method", "POST"),
            pathOrUrl = obj.getString("pathOrUrl"),
            iconName = obj.optString("iconName", "bolt"),
            accentHex = obj.optLong("accentHex", 0xFF2DD4A0L),
          )
        )
      }
      if (list.isEmpty()) defaultMacros() else list
    } catch (_: Exception) {
      defaultMacros()
    }
  }

  fun saveMacroButtons(buttons: List<MacroButton>) {
    val arr = JSONArray()
    buttons.forEach { btn ->
      val obj = JSONObject()
        .put("id", btn.id)
        .put("label", btn.label)
        .put("sublabel", btn.sublabel)
        .put("method", btn.method)
        .put("pathOrUrl", btn.pathOrUrl)
        .put("iconName", btn.iconName)
        .put("accentHex", btn.accentHex)
      arr.put(obj)
    }
    prefs.edit().putString(KEY_MACROS, arr.toString()).apply()
  }

  fun getBookmarks(): List<ServiceBookmark> {
    val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return defaultBookmarks()
    return try {
      val arr = JSONArray(raw)
      val list = mutableListOf<ServiceBookmark>()
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        list.add(
          ServiceBookmark(
            id = obj.getString("id"),
            name = obj.getString("name"),
            port = obj.optInt("port", 80),
            url = obj.getString("url"),
            category = obj.optString("category", "LAN"),
          )
        )
      }
      list
    } catch (_: Exception) {
      defaultBookmarks()
    }
  }

  fun saveBookmarks(bookmarks: List<ServiceBookmark>) {
    val arr = JSONArray()
    bookmarks.forEach { item ->
      val obj = JSONObject()
        .put("id", item.id)
        .put("name", item.name)
        .put("port", item.port)
        .put("url", item.url)
        .put("category", item.category)
      arr.put(obj)
    }
    prefs.edit().putString(KEY_BOOKMARKS, arr.toString()).apply()
  }

  private fun defaultMacros(): List<MacroButton> = listOf(
    MacroButton(
      id = "play_pause",
      label = "Play / Pause",
      sublabel = "Media toggle",
      method = "POST",
      pathOrUrl = "/macro/media/playpause",
      iconName = "play",
      accentHex = 0xFF2DD4A0L,
    ),
    MacroButton(
      id = "mute",
      label = "Mute Audio",
      sublabel = "System sound",
      method = "POST",
      pathOrUrl = "/macro/media/mute",
      iconName = "mute",
      accentHex = 0xFFF5B942L,
    ),
    MacroButton(
      id = "next_track",
      label = "Next Track",
      sublabel = "Skip forward",
      method = "POST",
      pathOrUrl = "/macro/media/next",
      iconName = "next",
      accentHex = 0xFF38BDF8L,
    ),
    MacroButton(
      id = "vol_up",
      label = "Volume +",
      sublabel = "Increase 5%",
      method = "POST",
      pathOrUrl = "/macro/volume/up",
      iconName = "vol_up",
      accentHex = 0xFF34D399L,
    ),
    MacroButton(
      id = "vol_down",
      label = "Volume -",
      sublabel = "Decrease 5%",
      method = "POST",
      pathOrUrl = "/macro/volume/down",
      iconName = "vol_down",
      accentHex = 0xFF60A5FAL,
    ),
    MacroButton(
      id = "lock_pc",
      label = "Lock PC",
      sublabel = "Secure screen",
      method = "POST",
      pathOrUrl = "/macro/system/lock",
      iconName = "lock",
      accentHex = 0xFFF06464L,
    ),
  )

  private fun defaultBookmarks(): List<ServiceBookmark> = listOf(
    ServiceBookmark(
      id = "ha_lan",
      name = "Home Assistant",
      port = 8123,
      url = "http://192.168.1.100:8123",
      category = "Automation",
    ),
    ServiceBookmark(
      id = "jf_lan",
      name = "Jellyfin Media",
      port = 8096,
      url = "http://192.168.1.100:8096",
      category = "Media",
    ),
    ServiceBookmark(
      id = "qb_lan",
      name = "qBittorrent",
      port = 8081,
      url = "http://192.168.1.100:8081",
      category = "Downloads",
    ),
  )

  companion object {
    private const val PREFS_NAME = "homedroid_prefs"
    private const val KEY_PORT = "server_port"
    private const val KEY_THEME = "server_theme"
    private const val KEY_WAKE_LOCK = "wake_lock"
    private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
    private const val KEY_COMPANION_URL = "companion_url"
    private const val KEY_CLIPBOARD = "clipboard_text"
    private const val KEY_MODULES = "enabled_modules"
    private const val KEY_MACROS = "macro_buttons_json"
    private const val KEY_BOOKMARKS = "bookmarks_json"
    const val DEFAULT_PORT = 8800
  }
}
