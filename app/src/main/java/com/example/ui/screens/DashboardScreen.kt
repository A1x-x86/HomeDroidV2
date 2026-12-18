package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppTab
import com.example.data.FileRoot
import com.example.data.ServiceBookmark
import com.example.ui.HomeDroidUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPulseDot
import com.example.ui.components.VitalMetricCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun DashboardScreen(
  uiState: HomeDroidUiState,
  onToggleServer: () -> Unit,
  onOpenStandbyClock: () -> Unit,
  onOpenFilesTab: (FileRoot) -> Unit,
  onUpdateClipboard: (String) -> Unit,
  onAddBookmark: (name: String, url: String, category: String) -> Unit,
  onDeleteBookmark: (String) -> Unit,
  onPingBookmarks: () -> Unit,
  onNavigateTab: (AppTab) -> Unit,
  onShowToast: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val server = uiState.server
  val vitals = uiState.vitals
  val activePort = if (server.isRunning) server.port else uiState.configuredPort
  val dashboardUrl = "http://${vitals.ipAddress}:$activePort"

  var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(server.isRunning) {
    while (server.isRunning) {
      nowMs = System.currentTimeMillis()
      delay(1000L)
    }
  }

  var showAddBookmark by remember { mutableStateOf(false) }
  var showClipboardDialog by remember { mutableStateOf(false) }

  val uptimeText = remember(server.isRunning, server.startedAtMs, nowMs) {
    if (!server.isRunning || server.startedAtMs <= 0L) "Stopped"
    else {
      val totalSec = ((nowMs - server.startedAtMs) / 1000L).coerceAtLeast(0L)
      val h = totalSec / 3600L
      val m = (totalSec % 3600L) / 60L
      val s = totalSec % 60L
      String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Hero Server Control Card
      item {
        ServerHeroCard(
          isRunning = server.isRunning,
          isStarting = server.isStarting,
          dashboardUrl = dashboardUrl,
          networkLabel = vitals.networkLabel,
          uptimeText = uptimeText,
          requestCount = server.requestCount,
          lastError = server.lastError,
          onToggle = onToggleServer,
          onCopyUrl = {
            clipboardManager.setText(AnnotatedString(dashboardUrl))
            onShowToast("Copied $dashboardUrl")
          },
          onOpenBrowser = {
            if (!server.isRunning) {
              onShowToast("Start the server first to open the dashboard")
            } else {
              runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(dashboardUrl)))
              }.onFailure {
                onShowToast("No browser found on this device")
              }
            }
          },
          onShareUrl = {
            val send = Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(Intent.EXTRA_TEXT, "Homedroid Dashboard: $dashboardUrl")
            }
            runCatching {
              context.startActivity(Intent.createChooser(send, "Share Server URL"))
            }
          },
        )
      }

      // Live Device Vitals Grid (2x2)
      item {
        SectionHeader(
          title = "Device Vitals",
          subtitle = "${vitals.deviceModel} • Android ${vitals.androidVersion} (API ${vitals.apiLevel})",
        )
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            val ramPct = (vitals.ramPercent * 100).toInt()
            VitalMetricCard(
              title = "Memory",
              valueText = "$ramPct%",
              detailText = "${vitals.ramUsedMb} / ${vitals.ramTotalMb} MB",
              progress = vitals.ramPercent,
              icon = Icons.Filled.Memory,
              accentColor = if (ramPct > 85) StatusWarning else MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            val diskPct = (vitals.storagePercent * 100).toInt()
            val usedGb = vitals.storageUsedMb / 1024.0
            val totalGb = vitals.storageTotalMb / 1024.0
            VitalMetricCard(
              title = "Storage",
              valueText = "$diskPct%",
              detailText = String.format(Locale.US, "%.1f / %.1f GB", usedGb, totalGb),
              progress = vitals.storagePercent,
              icon = Icons.Filled.Storage,
              accentColor = if (diskPct > 90) StatusError else StatusInfo,
              modifier = Modifier.weight(1f),
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            VitalMetricCard(
              title = "Battery",
              valueText = "${vitals.batteryPercent}%",
              detailText = "${if (vitals.isCharging) "Charging" else "On battery"} • ${vitals.batteryTempC}°C",
              progress = vitals.batteryPercent / 100f,
              icon = if (vitals.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
              accentColor = when {
                vitals.batteryTempC >= 42f -> StatusError
                vitals.batteryPercent <= 20 && !vitals.isCharging -> StatusWarning
                else -> StatusOnline
              },
              modifier = Modifier.weight(1f),
            )
            VitalMetricCard(
              title = "Hardware",
              valueText = "${vitals.cpuCores} Cores",
              detailText = "${vitals.cpuAbi} • ${server.enabledModules.size} mods on",
              progress = null,
              icon = Icons.Filled.SwapHoriz,
              accentColor = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Quick Desk Actions
      item {
        SectionHeader(
          title = "Desk Companion",
          subtitle = "Repurpose this spare phone as an always-on tool",
        )
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          QuickActionTile(
            icon = Icons.Filled.NightlightRound,
            title = "OLED Clock",
            subtitle = "Standby desk",
            onClick = onOpenStandbyClock,
            tag = "quick_clock_button",
            modifier = Modifier.weight(1f),
          )
          QuickActionTile(
            icon = Icons.Filled.Language,
            title = "Web Host",
            subtitle = "Edit www/",
            onClick = { onOpenFilesTab(FileRoot.WWW) },
            tag = "quick_webhost_button",
            modifier = Modifier.weight(1f),
          )
          QuickActionTile(
            icon = Icons.Filled.FolderOpen,
            title = "LAN Relay",
            subtitle = "Clipboard",
            onClick = { showClipboardDialog = true },
            tag = "quick_clipboard_button",
            modifier = Modifier.weight(1f),
          )
        }
      }

      // LAN Service Bookmarks with real reachability check
      item {
        SectionHeader(
          title = "LAN Services",
          subtitle = "Reachability check for PC / Pi services on your Wi-Fi",
          action = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = onPingBookmarks,
                modifier = Modifier.testTag("ping_bookmarks_button"),
              ) {
                if (uiState.isPingingBookmarks) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                  Icon(Icons.Filled.Refresh, contentDescription = "Ping LAN services")
                }
              }
              IconButton(
                onClick = { showAddBookmark = true },
                modifier = Modifier.testTag("add_bookmark_button"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add_bookmark))
              }
            }
          },
        )
      }

      if (uiState.bookmarks.isEmpty()) {
        item {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
          ) {
            Text(
              text = "No LAN bookmarks yet. Tap + to link Home Assistant, Jellyfin, or qBittorrent running on your PC or Pi.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      } else {
        items(uiState.bookmarks, key = { it.id }) { item ->
          BookmarkCard(
            bookmark = item,
            onOpen = {
              runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)))
              }.onFailure {
                onShowToast("Cannot open ${item.url}")
              }
            },
            onDelete = { onDeleteBookmark(item.id) },
          )
        }
      }

      // Active Modules Shortcut
      item {
        OutlinedButton(
          onClick = { onNavigateTab(AppTab.MODULES) },
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("manage_modules_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text("Manage Built-in Modules (${server.enabledModules.size}/5 Active)")
        }
      }

      item { Spacer(Modifier.height(12.dp)) }
    }
  }

  if (showClipboardDialog) {
    var text by remember(uiState.server.clipboardText) { mutableStateOf(uiState.server.clipboardText) }
    AlertDialog(
      onDismissRequest = { showClipboardDialog = false },
      title = { Text("LAN Clipboard Relay") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "Shared live at /api/clipboard and in the browser dashboard.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Note or URL") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("clipboard_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateClipboard(text)
            showClipboardDialog = false
          },
          modifier = Modifier.testTag("save_clipboard_button"),
        ) {
          Text("Save & Relay")
        }
      },
      dismissButton = {
        TextButton(onClick = { showClipboardDialog = false }) { Text("Cancel") }
      },
    )
  }

  if (showAddBookmark) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("http://192.168.1.") }
    var category by remember { mutableStateOf("LAN") }
    AlertDialog(
      onDismissRequest = { showAddBookmark = false },
      title = { Text("Add LAN Service Link") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Service Name") },
            placeholder = { Text("e.g. Jellyfin") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = category,
            onValueChange = { category = it },
            label = { Text("Category") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (name.isNotBlank() && url.startsWith("http")) {
              onAddBookmark(name, url, category)
              showAddBookmark = false
            } else {
              onShowToast("Enter a name and valid http(s) URL")
            }
          },
        ) {
          Text("Add")
        }
      },
      dismissButton = {
        TextButton(onClick = { showAddBookmark = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun ServerHeroCard(
  isRunning: Boolean,
  isStarting: Boolean,
  dashboardUrl: String,
  networkLabel: String,
  uptimeText: String,
  requestCount: Long,
  lastError: String?,
  onToggle: () -> Unit,
  onCopyUrl: () -> Unit,
  onOpenBrowser: () -> Unit,
  onShareUrl: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .border(
        width = 1.dp,
        color = if (isRunning) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
        shape = RoundedCornerShape(24.dp),
      ),
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_server_hero_bg_1797617612410),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
        alpha = if (isRunning) 0.85f else 0.45f,
      )
      Box(
        modifier = Modifier
          .matchParentSize()
          .background(
            Brush.verticalGradient(
              listOf(
                Color(0xCC0A1210),
                Color(0xEE0A1210),
              )
            )
          ),
      )

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(18.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            StatusPulseDot(isOnline = isRunning)
            Spacer(Modifier.width(8.dp))
            Text(
              text = when {
                isStarting -> "STARTING..."
                isRunning -> "SERVER ONLINE"
                else -> "SERVER STOPPED"
              },
              style = MaterialTheme.typography.labelMedium,
              color = if (isRunning) StatusOnline else Color(0xFFB5C7C0),
              fontWeight = FontWeight.Bold,
            )
          }
          Surface(
            shape = RoundedCornerShape(99.dp),
            color = Color.White.copy(alpha = 0.1f),
          ) {
            Text(
              text = networkLabel,
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFFE7F3EE),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              maxLines = 1,
            )
          }
        }

        Spacer(Modifier.height(14.dp))

        Text(
          text = dashboardUrl,
          style = MaterialTheme.typography.headlineSmall.copy(
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.SemiBold,
          ),
          color = Color(0xFFF1FAF6),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(4.dp))
        Text(
          text = if (isRunning) {
            "Uptime $uptimeText  •  $requestCount requests served"
          } else {
            "Tap Start Server to launch your local Wi-Fi dashboard & NAS"
          },
          style = MaterialTheme.typography.bodySmall,
          color = Color(0xFFA9BFB6),
        )

        AnimatedVisibility(visible = !lastError.isNullOrBlank()) {
          Text(
            text = "Error: $lastError",
            style = MaterialTheme.typography.bodySmall,
            color = StatusError,
            modifier = Modifier.padding(top = 6.dp),
          )
        }

        Spacer(Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = onToggle,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("toggle_server_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isRunning) StatusError else MaterialTheme.colorScheme.primary,
              contentColor = if (isRunning) Color.White else MaterialTheme.colorScheme.onPrimary,
            ),
          ) {
            Icon(
              imageVector = Icons.Filled.PowerSettingsNew,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (isRunning) "Stop Server" else "Start Server",
              fontWeight = FontWeight.Bold,
            )
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White.copy(alpha = 0.1f),
          ) {
            IconButton(
              onClick = onCopyUrl,
              modifier = Modifier.testTag("copy_url_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = stringResource(R.string.cd_copy_url),
                tint = Color(0xFFEAF4F0),
                modifier = Modifier.size(19.dp),
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White.copy(alpha = 0.1f),
          ) {
            IconButton(
              onClick = onOpenBrowser,
              modifier = Modifier.testTag("open_browser_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = stringResource(R.string.cd_open_browser),
                tint = Color(0xFFEAF4F0),
                modifier = Modifier.size(19.dp),
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White.copy(alpha = 0.1f),
          ) {
            IconButton(
              onClick = onShareUrl,
              modifier = Modifier.testTag("share_url_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = stringResource(R.string.cd_share_url),
                tint = Color(0xFFEAF4F0),
                modifier = Modifier.size(19.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickActionTile(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  tag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag(tag),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.Start,
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(Modifier.height(10.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun BookmarkCard(
  bookmark: ServiceBookmark,
  onOpen: () -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
      .clickable(onClick = onOpen),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val dotColor = when (bookmark.isOnline) {
        true -> StatusOnline
        false -> StatusError
        null -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
      }
      Box(
        modifier = Modifier
          .size(10.dp)
          .clip(RoundedCornerShape(99.dp))
          .background(dotColor),
      )
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = bookmark.name,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = bookmark.category,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Text(
          text = buildString {
            append(bookmark.url)
            if (bookmark.isOnline == true && bookmark.latencyMs != null) {
              append(" • ${bookmark.latencyMs}ms")
            } else if (bookmark.isOnline == false) {
              append(" • offline")
            }
          },
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Filled.DeleteOutline,
          contentDescription = stringResource(R.string.cd_delete),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(19.dp),
        )
      }
    }
  }
}
