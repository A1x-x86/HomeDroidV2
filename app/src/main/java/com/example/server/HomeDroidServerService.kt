package com.example.server

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.LogLevel
import com.example.data.PreferencesStore
import com.example.storage.LocalStorageManager
import com.example.system.DeviceVitalsReader

class HomeDroidServerService : Service() {

  private var httpServer: EmbeddedHttpServer? = null
  private var wakeLock: PowerManager.WakeLock? = null
  private var wifiLock: WifiManager.WifiLock? = null
  private lateinit var prefs: PreferencesStore
  private lateinit var vitalsReader: DeviceVitalsReader
  private lateinit var storage: LocalStorageManager

  override fun onCreate() {
    super.onCreate()
    prefs = PreferencesStore(this)
    vitalsReader = DeviceVitalsReader(this)
    storage = LocalStorageManager(this)
    createNotificationChannelIfNeeded()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        stopServer()
        stopSelf()
        return START_NOT_STICKY
      }
      ACTION_RESTART -> {
        stopServer()
        startServer()
      }
      else -> {
        startServer()
      }
    }
    return START_STICKY
  }

  private fun startServer() {
    val port = prefs.serverPort
    val ip = vitalsReader.read().ipAddress
    val notif = buildNotification("http://$ip:$port")

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
    } else {
      startForeground(NOTIF_ID, notif)
    }

    if (httpServer != null) return
    HomeDroidServerState.setStarting(port)
    acquireLocksIfEnabled()

    try {
      val server = EmbeddedHttpServer(
        port = port,
        vitalsReader = vitalsReader,
        storage = storage,
        prefs = prefs,
        onClipboardUpdated = { text ->
          HomeDroidServerState.addLog(LogLevel.SYSTEM, "Clipboard updated (${text.length} chars)")
        },
      )
      server.start()
      httpServer = server
      HomeDroidServerState.setRunning(
        port = port,
        modules = prefs.getEnabledModules(),
        clipboard = prefs.clipboardText,
      )
    } catch (e: Exception) {
      releaseLocks()
      val msg = e.message ?: "Could not bind port $port"
      HomeDroidServerState.addLog(LogLevel.ERROR, "Failed to start server: $msg")
      HomeDroidServerState.setStopped(error = msg)
      stopSelf()
    }
  }

  private fun stopServer() {
    httpServer?.stop()
    httpServer = null
    releaseLocks()
    HomeDroidServerState.setStopped(error = null)
  }

  private fun acquireLocksIfEnabled() {
    if (!prefs.useWakeLock) return
    try {
      val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
      wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Homedroid::ServerLock").apply {
        setReferenceCounted(false)
        acquire()
      }
      val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
      @Suppress("DEPRECATION")
      val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        WifiManager.WIFI_MODE_FULL_LOW_LATENCY
      } else {
        WifiManager.WIFI_MODE_FULL_HIGH_PERF
      }
      wifiLock = wm.createWifiLock(mode, "Homedroid::WifiLock").apply {
        setReferenceCounted(false)
        acquire()
      }
    } catch (_: Exception) {
      // Optional lock best effort
    }
  }

  private fun releaseLocks() {
    try {
      if (wakeLock?.isHeld == true) wakeLock?.release()
    } catch (_: Exception) {}
    wakeLock = null
    try {
      if (wifiLock?.isHeld == true) wifiLock?.release()
    } catch (_: Exception) {}
    wifiLock = null
  }

  private fun createNotificationChannelIfNeeded() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val channel = NotificationChannel(
        CHANNEL_ID,
        getString(R.string.notif_channel_name),
        NotificationManager.IMPORTANCE_LOW,
      ).apply {
        description = getString(R.string.notif_channel_desc)
      }
      manager.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(url: String): Notification {
    val openIntent = Intent(this, MainActivity::class.java)
    val piFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    } else {
      PendingIntent.FLAG_UPDATE_CURRENT
    }
    val contentPending = PendingIntent.getActivity(this, 0, openIntent, piFlags)

    val stopIntent = Intent(this, HomeDroidServerService::class.java).apply {
      action = ACTION_STOP
    }
    val stopPending = PendingIntent.getService(this, 1, stopIntent, piFlags)

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(getString(R.string.notif_server_running))
      .setContentText("Dashboard at $url")
      .setContentIntent(contentPending)
      .setOngoing(true)
      .addAction(0, getString(R.string.notif_action_stop), stopPending)
      .build()
  }

  override fun onDestroy() {
    stopServer()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  companion object {
    const val CHANNEL_ID = "homedroid_server_channel"
    const val NOTIF_ID = 8800
    const val ACTION_START = "com.example.action.START_SERVER"
    const val ACTION_STOP = "com.example.action.STOP_SERVER"
    const val ACTION_RESTART = "com.example.action.RESTART_SERVER"

    fun start(context: Context) {
      val intent = Intent(context, HomeDroidServerService::class.java).apply {
        action = ACTION_START
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun stop(context: Context) {
      val intent = Intent(context, HomeDroidServerService::class.java).apply {
        action = ACTION_STOP
      }
      context.startService(intent)
    }

    fun restart(context: Context) {
      val intent = Intent(context, HomeDroidServerService::class.java).apply {
        action = ACTION_RESTART
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }
  }
}
