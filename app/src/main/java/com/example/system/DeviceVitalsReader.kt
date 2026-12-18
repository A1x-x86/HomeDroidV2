package com.example.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.example.data.DeviceVitals
import java.net.Inet4Address
import java.net.NetworkInterface

class DeviceVitalsReader(private val context: Context) {

  fun read(): DeviceVitals {
    val (ip, netLabel, wifiConnected) = readNetworkInfo()
    val (ramUsedMb, ramTotalMb) = readMemoryInfo()
    val (storageUsedMb, storageTotalMb) = readStorageInfo()
    val battery = readBatteryInfo()
    val abi = if (Build.SUPPORTED_ABIS.isNotEmpty()) Build.SUPPORTED_ABIS[0] else "armeabi-v7a"
    val manufacturer = Build.MANUFACTURER?.replaceFirstChar { it.uppercase() } ?: "Android"
    val model = Build.MODEL ?: "Device"
    val fullModel = if (model.startsWith(manufacturer, ignoreCase = true)) model else "$manufacturer $model"

    return DeviceVitals(
      ipAddress = ip,
      isWifiConnected = wifiConnected,
      networkLabel = netLabel,
      ramUsedMb = ramUsedMb,
      ramTotalMb = ramTotalMb,
      storageUsedMb = storageUsedMb,
      storageTotalMb = storageTotalMb,
      batteryPercent = battery.percent,
      batteryTempC = battery.tempC,
      batteryVoltageMv = battery.voltageMv,
      isCharging = battery.isCharging,
      cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
      cpuAbi = abi,
      androidVersion = Build.VERSION.RELEASE ?: "5.1",
      apiLevel = Build.VERSION.SDK_INT,
      deviceModel = fullModel,
    )
  }

  private fun readNetworkInfo(): Triple<String, String, Boolean> {
    var bestIp: String? = null
    var interfaceName = ""
    try {
      val interfaces = NetworkInterface.getNetworkInterfaces()
      if (interfaces != null) {
        while (interfaces.hasMoreElements()) {
          val nif = interfaces.nextElement()
          if (!nif.isUp || nif.isLoopback) continue
          val addrs = nif.inetAddresses
          while (addrs.hasMoreElements()) {
            val addr = addrs.nextElement()
            if (addr is Inet4Address && !addr.isLoopbackAddress) {
              val host = addr.hostAddress ?: continue
              val name = nif.name.lowercase()
              if (name.contains("wlan") || name.contains("ap") || name.contains("eth")) {
                bestIp = host
                interfaceName = nif.name
                break
              }
              if (bestIp == null) {
                bestIp = host
                interfaceName = nif.name
              }
            }
          }
          if (interfaceName.contains("wlan", ignoreCase = true)) break
        }
      }
    } catch (_: Exception) {
      // Fallback below
    }

    val isConnected = checkConnected()
    return when {
      bestIp != null && interfaceName.contains("wlan", ignoreCase = true) ->
        Triple(bestIp, "Wi-Fi ($interfaceName)", true)
      bestIp != null && interfaceName.contains("ap", ignoreCase = true) ->
        Triple(bestIp, "Hotspot ($interfaceName)", true)
      bestIp != null ->
        Triple(bestIp, "LAN ($interfaceName)", isConnected)
      else ->
        Triple("127.0.0.1", "Local only", false)
    }
  }

  @Suppress("DEPRECATION")
  private fun checkConnected(): Boolean {
    return try {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      val info = cm?.activeNetworkInfo
      info != null && info.isConnected
    } catch (_: Exception) {
      false
    }
  }

  private fun readMemoryInfo(): Pair<Long, Long> {
    return try {
      val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
      val info = ActivityManager.MemoryInfo()
      am.getMemoryInfo(info)
      val totalMb = (info.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
      val availMb = (info.availMem / (1024L * 1024L)).coerceAtLeast(0L)
      val usedMb = (totalMb - availMb).coerceAtLeast(0L)
      usedMb to totalMb
    } catch (_: Exception) {
      0L to 1L
    }
  }

  private fun readStorageInfo(): Pair<Long, Long> {
    return try {
      val dir = Environment.getDataDirectory()
      val stat = StatFs(dir.path)
      val blockSize = stat.blockSizeLong
      val totalBytes = stat.blockCountLong * blockSize
      val availBytes = stat.availableBlocksLong * blockSize
      val totalMb = (totalBytes / (1024L * 1024L)).coerceAtLeast(1L)
      val usedMb = ((totalBytes - availBytes) / (1024L * 1024L)).coerceAtLeast(0L)
      usedMb to totalMb
    } catch (_: Exception) {
      0L to 1L
    }
  }

  private data class BatteryReading(
    val percent: Int,
    val tempC: Float,
    val voltageMv: Int,
    val isCharging: Boolean,
  )

  private fun readBatteryInfo(): BatteryReading {
    return try {
      val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
      val intent = context.registerReceiver(null, filter)
      if (intent == null) {
        BatteryReading(0, 0f, 0, false)
      } else {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val percent = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 0
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
          status == BatteryManager.BATTERY_STATUS_FULL
        BatteryReading(percent, tempTenths / 10f, voltage, charging)
      }
    } catch (_: Exception) {
      BatteryReading(0, 0f, 0, false)
    }
  }
}
