package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CompanionInfo
import com.example.data.ModuleConfig
import com.example.data.ModuleId
import com.example.ui.HomeDroidUiState
import com.example.ui.components.EndpointBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MonoFontFamily

@Composable
fun ModulesScreen(
  uiState: HomeDroidUiState,
  companionModules: List<CompanionInfo>,
  onToggleModule: (ModuleId) -> Unit,
  onShowToast: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val port = if (uiState.server.isRunning) uiState.server.port else uiState.configuredPort
  val baseUrl = "http://${uiState.vitals.ipAddress}:$port"

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        SectionHeader(
          title = "Built-in Modules",
          subtitle = "All run natively on Android 5.1+ without root or Termux",
        )
      }

      items(uiState.modules, key = { it.id.key }) { mod ->
        ModuleCard(
          module = mod,
          onToggle = { onToggleModule(mod.id) },
          onOpenEndpoint = {
            if (!uiState.server.isRunning) {
              onShowToast("Start the server first to test this endpoint")
            } else if (!mod.enabled) {
              onShowToast("Enable ${mod.name} first")
            } else {
              val path = mod.endpoint.substringAfter(":$port", "/")
              val url = "$baseUrl$path"
              runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
              }.onFailure {
                onShowToast("No browser available")
              }
            }
          },
        )
      }

      item {
        Spacer(Modifier.height(6.dp))
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Filled.Info,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column {
              Text(
                text = "Android 5.1+ Compatibility Note",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = "Heavy Linux containers (Alpine proot, Jellyfin, Immich, llama.cpp) require Android 9+ with 64-bit ARM64 binaries. On Android 5.1+, Homedroid runs the lightweight HTTP server, NAS, Web Host, API, Clipboard Relay, Deck & OLED Clock natively — and lets you bookmark those heavier apps running on a PC or Raspberry Pi on the Server tab.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      item {
        Spacer(Modifier.height(4.dp))
        SectionHeader(
          title = "Ecosystem Reference",
          subtitle = "Popular Homedroid companion ports for your LAN",
        )
      }

      items(companionModules, key = { it.name }) { comp ->
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = comp.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = comp.role,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = comp.requirement,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
              )
            }
            Spacer(Modifier.width(10.dp))
            EndpointBadge(text = ":${comp.defaultPort}", active = false)
          }
        }
      }

      item { Spacer(Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun ModuleCard(
  module: ModuleConfig,
  onToggle: () -> Unit,
  onOpenEndpoint: () -> Unit,
) {
  val icon = when (module.iconName) {
    "dashboard" -> Icons.Filled.Dashboard
    "folder" -> Icons.Filled.FolderCopy
    "globe" -> Icons.Filled.Public
    "sensors" -> Icons.Filled.Sensors
    else -> Icons.Filled.ContentPaste
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .border(
        width = 1.dp,
        color = if (module.enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline,
        shape = RoundedCornerShape(18.dp),
      ),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
              if (module.enabled) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceVariant
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (module.enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = module.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = module.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
          checked = module.enabled,
          onCheckedChange = { onToggle() },
          modifier = Modifier.testTag("module_switch_${module.id.key}"),
        )
      }

      Spacer(Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          EndpointBadge(text = module.endpoint, active = module.enabled)
          Text(
            text = module.category.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onOpenEndpoint) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = "Open ${module.name}",
            tint = if (module.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}
