package com.example.server

import com.example.data.FileRoot
import com.example.data.LogLevel
import com.example.data.ModuleId
import com.example.data.PreferencesStore
import com.example.storage.LocalStorageManager
import com.example.system.DeviceVitalsReader
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class EmbeddedHttpServer(
  private val port: Int,
  private val vitalsReader: DeviceVitalsReader,
  private val storage: LocalStorageManager,
  private val prefs: PreferencesStore,
  private val onClipboardUpdated: (String) -> Unit,
) {
  private val running = AtomicBoolean(false)
  private var serverSocket: ServerSocket? = null
  private val pool = Executors.newCachedThreadPool()

  fun start() {
    if (!running.compareAndSet(false, true)) return
    val socket = ServerSocket()
    socket.reuseAddress = true
    socket.bind(InetSocketAddress("0.0.0.0", port))
    serverSocket = socket

    HomeDroidServerState.addLog(LogLevel.SYSTEM, "HTTP server listening on 0.0.0.0:$port")

    pool.execute {
      while (running.get()) {
        try {
          val client = socket.accept()
          pool.execute { handleClient(client) }
        } catch (e: Exception) {
          if (running.get()) {
            HomeDroidServerState.addLog(LogLevel.ERROR, "Accept error: ${e.message}")
          }
        }
      }
    }
  }

  fun stop() {
    if (!running.compareAndSet(true, false)) return
    try {
      serverSocket?.close()
    } catch (_: Exception) {
    }
    serverSocket = null
    pool.shutdownNow()
    HomeDroidServerState.addLog(LogLevel.SYSTEM, "HTTP server stopped")
  }

  private fun handleClient(socket: Socket) {
    HomeDroidServerState.onConnectionOpened()
    val clientIp = socket.inetAddress?.hostAddress ?: "unknown"
    try {
      socket.soTimeout = 15_000
      val input = BufferedInputStream(socket.getInputStream())
      val out = socket.getOutputStream()

      val requestLine = readLineAscii(input) ?: return
      val parts = requestLine.split(" ")
      if (parts.size < 2) return
      val method = parts[0].uppercase(Locale.ROOT)
      val rawTarget = parts[1]

      val headers = mutableMapOf<String, String>()
      while (true) {
        val line = readLineAscii(input) ?: break
        if (line.isEmpty()) break
        val idx = line.indexOf(':')
        if (idx > 0) {
          val key = line.substring(0, idx).trim().lowercase(Locale.ROOT)
          val value = line.substring(idx + 1).trim()
          headers[key] = value
        }
      }

      val qIdx = rawTarget.indexOf('?')
      val path = if (qIdx >= 0) rawTarget.substring(0, qIdx) else rawTarget
      val query = if (qIdx >= 0) rawTarget.substring(qIdx + 1) else ""
      val params = parseQuery(query)
      val contentLength = headers["content-length"]?.toLongOrNull() ?: 0L
      val enabled = HomeDroidServerState.state.value.enabledModules

      if (method == "OPTIONS") {
        sendResponse(out, 204, "No Content", "text/plain", ByteArray(0))
        return
      }

      val statusCode = when {
        path == "/api/health" -> {
          val body = JSONObject()
            .put("status", "ok")
            .put("app", "Homedroid")
            .put("port", port)
            .toString()
          sendJson(out, 200, body)
          200
        }

        path == "/" || path == "/index.html" -> {
          if (ModuleId.WEB_DASHBOARD !in enabled) {
            val body = JSONObject().put("status", "online").put("note", "Web Dashboard module disabled").toString()
            sendJson(out, 200, body)
          } else {
            val v = vitalsReader.read()
            val html = WebDashboardHtml.build(port, v.deviceModel, v.androidVersion)
            sendResponse(out, 200, "OK", "text/html; charset=utf-8", html.toByteArray(Charsets.UTF_8))
          }
          200
        }

        path == "/api/vitals" -> {
          if (ModuleId.VITALS_API !in enabled) {
            sendJson(out, 403, """{"error":"Vitals API module disabled"}""")
            403
          } else {
            val v = vitalsReader.read()
            val st = HomeDroidServerState.state.value
            val uptimeSec = if (st.startedAtMs > 0) (System.currentTimeMillis() - st.startedAtMs) / 1000L else 0L
            val json = JSONObject()
              .put("ipAddress", v.ipAddress)
              .put("networkLabel", v.networkLabel)
              .put("ramUsedMb", v.ramUsedMb)
              .put("ramTotalMb", v.ramTotalMb)
              .put("storageUsedMb", v.storageUsedMb)
              .put("storageTotalMb", v.storageTotalMb)
              .put("batteryPercent", v.batteryPercent)
              .put("batteryTempC", v.batteryTempC.toDouble())
              .put("batteryVoltageMv", v.batteryVoltageMv)
              .put("isCharging", v.isCharging)
              .put("cpuCores", v.cpuCores)
              .put("cpuAbi", v.cpuAbi)
              .put("androidVersion", v.androidVersion)
              .put("apiLevel", v.apiLevel)
              .put("deviceModel", v.deviceModel)
              .put("requestCount", st.requestCount)
              .put("uptimeSeconds", uptimeSec)
            sendJson(out, 200, json.toString())
            200
          }
        }

        path == "/api/modules" -> {
          val arr = JSONArray()
          listOf(
            ModuleId.WEB_DASHBOARD to "Web Dashboard",
            ModuleId.FILE_NAS to "Home NAS",
            ModuleId.WEB_HOST to "Web Host",
            ModuleId.VITALS_API to "Vitals API",
            ModuleId.CLIPBOARD_RELAY to "Clipboard Relay",
          ).forEach { (id, name) ->
            arr.put(JSONObject().put("id", id.key).put("name", name).put("enabled", id in enabled))
          }
          sendJson(out, 200, JSONObject().put("modules", arr).toString())
          200
        }

        path == "/api/logs" -> {
          val arr = JSONArray()
          HomeDroidServerState.logs.value.take(60).forEach { entry ->
            arr.put(
              JSONObject()
                .put("timestamp", entry.timestamp)
                .put("level", entry.level.label)
                .put("message", entry.message)
            )
          }
          sendJson(out, 200, JSONObject().put("logs", arr).toString())
          200
        }

        path == "/api/clipboard" && method == "GET" -> {
          if (ModuleId.CLIPBOARD_RELAY !in enabled) {
            sendJson(out, 403, """{"error":"Clipboard relay disabled"}""")
            403
          } else {
            sendJson(out, 200, JSONObject().put("text", HomeDroidServerState.state.value.clipboardText).toString())
            200
          }
        }

        path == "/api/clipboard" && method == "POST" -> {
          if (ModuleId.CLIPBOARD_RELAY !in enabled) {
            sendJson(out, 403, """{"error":"Clipboard relay disabled"}""")
            403
          } else {
            val bytes = readBodyBytes(input, contentLength.coerceAtMost(64 * 1024L).toInt())
            val text = bytes.toString(Charsets.UTF_8)
            prefs.clipboardText = text
            HomeDroidServerState.updateClipboard(text)
            onClipboardUpdated(text)
            sendJson(out, 200, """{"saved":true}""")
            200
          }
        }

        path == "/api/files" && method == "GET" -> {
          if (ModuleId.FILE_NAS !in enabled) {
            sendJson(out, 403, """{"error":"Home NAS module disabled"}""")
            403
          } else {
            val rel = params["path"].orEmpty()
            val items = storage.listFiles(FileRoot.NAS, rel)
            val arr = JSONArray()
            items.forEach { item ->
              arr.put(
                JSONObject()
                  .put("name", item.name)
                  .put("relativePath", item.relativePath)
                  .put("isDirectory", item.isDirectory)
                  .put("sizeBytes", item.sizeBytes)
                  .put("lastModifiedMs", item.lastModifiedMs)
              )
            }
            sendJson(out, 200, JSONObject().put("path", rel).put("files", arr).toString())
            200
          }
        }

        path == "/api/upload" && method == "POST" -> {
          if (ModuleId.FILE_NAS !in enabled) {
            sendJson(out, 403, """{"error":"Home NAS module disabled"}""")
            403
          } else {
            val dirRel = params["path"].orEmpty()
            val name = params["name"] ?: "upload_${System.currentTimeMillis()}.bin"
            val result = storage.saveStream(FileRoot.NAS, dirRel, name, input, contentLength)
            if (result.isSuccess) {
              val saved = result.getOrThrow()
              HomeDroidServerState.addLog(LogLevel.SYSTEM, "Uploaded ${saved.name} from $clientIp")
              sendJson(out, 201, JSONObject().put("saved", saved.name).toString())
              201
            } else {
              sendJson(out, 400, JSONObject().put("error", result.exceptionOrNull()?.message ?: "Upload failed").toString())
              400
            }
          }
        }

        path == "/api/files" && method == "DELETE" -> {
          if (ModuleId.FILE_NAS !in enabled) {
            sendJson(out, 403, """{"error":"Home NAS module disabled"}""")
            403
          } else {
            val rel = params["path"].orEmpty()
            val ok = storage.deleteEntry(FileRoot.NAS, rel)
            if (ok) {
              HomeDroidServerState.addLog(LogLevel.WARN, "Deleted $rel via $clientIp")
              sendJson(out, 200, """{"deleted":true}""")
              200
            } else {
              sendJson(out, 404, """{"error":"File not found"}""")
              404
            }
          }
        }

        path.startsWith("/files/") -> {
          if (ModuleId.FILE_NAS !in enabled) {
            sendJson(out, 403, """{"error":"Home NAS module disabled"}""")
            403
          } else {
            val rel = decodePath(path.removePrefix("/files/"))
            val target = storage.resolveSafe(FileRoot.NAS, rel)
            if (target != null && target.exists() && target.isFile) {
              streamFile(out, target, asAttachment = true)
              200
            } else {
              sendJson(out, 404, """{"error":"File not found"}""")
              404
            }
          }
        }

        path == "/site" || path == "/site/" || path.startsWith("/site/") -> {
          if (ModuleId.WEB_HOST !in enabled) {
            sendJson(out, 403, """{"error":"Web Host module disabled"}""")
            403
          } else {
            val rawRel = path.removePrefix("/site").removePrefix("/")
            val rel = if (rawRel.isEmpty()) "index.html" else decodePath(rawRel)
            val resolved = storage.resolveSafe(FileRoot.WWW, rel)
            val target = when {
              resolved != null && resolved.isFile -> resolved
              resolved != null && resolved.isDirectory -> File(resolved, "index.html")
              else -> null
            }
            if (target != null && target.exists() && target.isFile) {
              streamFile(out, target, asAttachment = false)
              200
            } else {
              sendResponse(out, 404, "Not Found", "text/html; charset=utf-8", "<h2>404 — Page not found in /www</h2>".toByteArray())
              404
            }
          }
        }

        else -> {
          sendJson(out, 404, """{"error":"Endpoint not found"}""")
          404
        }
      }

      if (path != "/api/vitals" && path != "/api/logs") {
        HomeDroidServerState.addLog(LogLevel.HTTP, "$clientIp $method $path → $statusCode")
      }
    } catch (e: Exception) {
      if (running.get()) {
        HomeDroidServerState.addLog(LogLevel.WARN, "$clientIp request closed: ${e.message ?: "error"}")
      }
    } finally {
      try {
        socket.close()
      } catch (_: Exception) {
      }
      HomeDroidServerState.onConnectionClosed()
    }
  }

  private fun readLineAscii(input: BufferedInputStream): String? {
    val baos = ByteArrayOutputStream()
    var prev = -1
    var count = 0
    while (count < 8192) {
      val b = input.read()
      if (b == -1) return if (baos.size() == 0) null else baos.toString("ISO-8859-1")
      if (b == '\n'.code) {
        val bytes = baos.toByteArray()
        val end = if (prev == '\r'.code && bytes.isNotEmpty()) bytes.size - 1 else bytes.size
        return String(bytes, 0, end, Charsets.ISO_8859_1)
      }
      baos.write(b)
      prev = b
      count++
    }
    return baos.toString("ISO-8859-1")
  }

  private fun readBodyBytes(input: BufferedInputStream, length: Int): ByteArray {
    if (length <= 0) return ByteArray(0)
    val buffer = ByteArray(length)
    var offset = 0
    while (offset < length) {
      val read = input.read(buffer, offset, length - offset)
      if (read <= 0) break
      offset += read
    }
    return if (offset == length) buffer else buffer.copyOf(offset)
  }

  private fun parseQuery(query: String): Map<String, String> {
    if (query.isEmpty()) return emptyMap()
    val map = mutableMapOf<String, String>()
    query.split('&').forEach { pair ->
      val idx = pair.indexOf('=')
      if (idx > 0) {
        val k = decodePath(pair.substring(0, idx))
        val v = decodePath(pair.substring(idx + 1))
        map[k] = v
      }
    }
    return map
  }

  private fun decodePath(raw: String): String {
    return try {
      URLDecoder.decode(raw, "UTF-8")
    } catch (_: Exception) {
      raw
    }
  }

  private fun sendJson(out: OutputStream, status: Int, body: String) {
    val label = when (status) {
      200 -> "OK"
      201 -> "Created"
      400 -> "Bad Request"
      403 -> "Forbidden"
      404 -> "Not Found"
      else -> "OK"
    }
    sendResponse(out, status, label, "application/json; charset=utf-8", body.toByteArray(Charsets.UTF_8))
  }

  private fun sendResponse(
    out: OutputStream,
    code: Int,
    reason: String,
    contentType: String,
    body: ByteArray,
  ) {
    val header = buildString {
      append("HTTP/1.1 $code $reason\r\n")
      append("Content-Type: $contentType\r\n")
      append("Content-Length: ${body.size}\r\n")
      append("Connection: close\r\n")
      append("Access-Control-Allow-Origin: *\r\n")
      append("Access-Control-Allow-Methods: GET, POST, DELETE, OPTIONS\r\n")
      append("Cache-Control: no-store\r\n\r\n")
    }
    out.write(header.toByteArray(Charsets.ISO_8859_1))
    if (body.isNotEmpty()) out.write(body)
    out.flush()
  }

  private fun streamFile(out: OutputStream, file: File, asAttachment: Boolean) {
    val mime = LocalStorageManager.mimeTypeFor(file.name)
    val safeName = file.name.replace("\"", "_")
    val header = buildString {
      append("HTTP/1.1 200 OK\r\n")
      append("Content-Type: $mime\r\n")
      append("Content-Length: ${file.length()}\r\n")
      if (asAttachment) {
        append("Content-Disposition: attachment; filename=\"$safeName\"\r\n")
      }
      append("Connection: close\r\n\r\n")
    }
    out.write(header.toByteArray(Charsets.ISO_8859_1))
    FileInputStream(file).use { fis ->
      val buf = ByteArray(16 * 1024)
      while (true) {
        val read = fis.read(buf)
        if (read <= 0) break
        out.write(buf, 0, read)
      }
    }
    out.flush()
  }
}
