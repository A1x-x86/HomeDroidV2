package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MacroButton
import com.example.ui.HomeDroidUiState
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MacroPadScreen(
  uiState: HomeDroidUiState,
  onTriggerMacro: (MacroButton) -> Unit,
  onUpdateCompanionUrl: (String) -> Unit,
  onAddMacro: (label: String, sublabel: String, pathOrUrl: String, method: String, accentHex: Long) -> Unit,
  onDeleteMacro: (String) -> Unit,
  onShowToast: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  var showAddDialog by remember { mutableStateOf(false) }
  var showHostDialog by remember { mutableStateOf(false) }
  var deleteTarget by remember { mutableStateOf<MacroButton?>(null) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp)
        .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
      SectionHeader(
        title = "MacroPad Deck",
        subtitle = "Tap to send HTTP triggers • Long-press to delete",
        action = {
          IconButton(
            onClick = { showAddDialog = true },
            modifier = Modifier.testTag("add_macro_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add_macro))
          }
        },
      )

      Spacer(Modifier.height(10.dp))

      // Companion PC / Webhook target bar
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
            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "TARGET HOST (COMPANION / WEBHOOK)",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = uiState.companionBaseUrl.ifBlank { "Not configured" },
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          TextButton(onClick = { showHostDialog = true }) {
            Text("Edit")
          }
        }
      }

      AnimatedVisibility(visible = !uiState.lastMacroStatus.isNullOrBlank()) {
        Text(
          text = "Last: ${uiState.lastMacroStatus.orEmpty()}",
          style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(top = 8.dp, start = 4.dp),
        )
      }

      Spacer(Modifier.height(14.dp))

      LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.weight(1f),
      ) {
        items(uiState.macroButtons, key = { it.id }) { btn ->
          val accent = Color(btn.accentHex)
          val icon = when (btn.iconName) {
            "play" -> Icons.Filled.PlayArrow
            "mute" -> Icons.AutoMirrored.Filled.VolumeOff
            "next" -> Icons.Filled.SkipNext
            "vol_up" -> Icons.AutoMirrored.Filled.VolumeUp
            "vol_down" -> Icons.AutoMirrored.Filled.VolumeDown
            "lock" -> Icons.Filled.Lock
            else -> Icons.Filled.Bolt
          }

          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .aspectRatio(1.22f)
              .clip(RoundedCornerShape(20.dp))
              .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(20.dp))
              .combinedClickable(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  onTriggerMacro(btn)
                },
                onLongClick = { deleteTarget = btn },
              )
              .testTag("macro_btn_${btn.id}"),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                  )
                }
                Text(
                  text = btn.method,
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Column {
                Text(
                  text = btn.label,
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = btn.sublabel.ifBlank { btn.pathOrUrl },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }

  if (showHostDialog) {
    var host by remember(uiState.companionBaseUrl) { mutableStateOf(uiState.companionBaseUrl) }
    AlertDialog(
      onDismissRequest = { showHostDialog = false },
      title = { Text("Companion Host URL") },
      text = {
        OutlinedTextField(
          value = host,
          onValueChange = { host = it },
          label = { Text("Base URL") },
          placeholder = { Text("http://192.168.1.100:8810") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(onClick = {
          onUpdateCompanionUrl(host)
          showHostDialog = false
          onShowToast("Companion host updated")
        }) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { showHostDialog = false }) { Text("Cancel") } },
    )
  }

  if (showAddDialog) {
    var label by remember { mutableStateOf("") }
    var sublabel by remember { mutableStateOf("") }
    var pathOrUrl by remember { mutableStateOf("/macro/custom") }
    var method by remember { mutableStateOf("POST") }
    AlertDialog(
      onDismissRequest = { showAddDialog = false },
      title = { Text("Add Deck Button") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            label = { Text("Label") },
            placeholder = { Text("e.g. Toggle Lights") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = sublabel,
            onValueChange = { sublabel = it },
            label = { Text("Subtitle (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = pathOrUrl,
            onValueChange = { pathOrUrl = it },
            label = { Text("Path or full URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = method,
            onValueChange = { method = it },
            label = { Text("HTTP Method (POST / GET)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          if (label.isNotBlank() && pathOrUrl.isNotBlank()) {
            onAddMacro(label, sublabel, pathOrUrl, if (method.equals("GET", true)) "GET" else "POST", 0xFF2DD4A0L)
            showAddDialog = false
          }
        }) { Text("Add Button") }
      },
      dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } },
    )
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete '${target.label}'?") },
      text = { Text("This removes the button from your MacroPad deck.") },
      confirmButton = {
        Button(onClick = {
          onDeleteMacro(target.id)
          deleteTarget = null
        }) { Text("Delete") }
      },
      dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
    )
  }
}
