package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ServerTheme
import com.example.ui.HomeDroidUiState
import com.example.ui.theme.MonoFontFamily

@Composable
fun SettingsDialog(
  uiState: HomeDroidUiState,
  onSelectTheme: (ServerTheme) -> Unit,
  onUpdatePort: (String) -> Unit,
  onSetWakeLock: (Boolean) -> Unit,
  onSetKeepScreenAwake: (Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  var portText by remember(uiState.configuredPort) { mutableStateOf(uiState.configuredPort.toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Homedroid Settings") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "SERVER PORT",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = portText,
            onValueChange = { portText = it.filter { ch -> ch.isDigit() }.take(5) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
              .weight(1f)
              .testTag("settings_port_input"),
            label = { Text("Port (1024–65535)") },
          )
          Button(
            onClick = { onUpdatePort(portText) },
            modifier = Modifier.height(52.dp),
          ) {
            Text("Apply")
          }
        }

        Text(
          text = "APPEARANCE THEME",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          ServerTheme.entries.forEach { t ->
            val selected = uiState.theme == t
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(
                  1.dp,
                  if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                  RoundedCornerShape(12.dp),
                )
                .clickable { onSelectTheme(t) }
                .testTag("theme_option_${t.id}"),
              shape = RoundedCornerShape(12.dp),
              color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
              else MaterialTheme.colorScheme.surface,
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                RadioButton(selected = selected, onClick = { onSelectTheme(t) })
                Spacer(Modifier.width(4.dp))
                Column {
                  Text(t.label, style = MaterialTheme.typography.titleSmall)
                  Text(
                    t.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Keep Wi-Fi & CPU Awake", style = MaterialTheme.typography.titleSmall)
            Text(
              "Uses partial WakeLock when server runs",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(checked = uiState.useWakeLock, onCheckedChange = onSetWakeLock)
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Keep Screen On", style = MaterialTheme.typography.titleSmall)
            Text(
              "Helpful when docked on a desk",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(checked = uiState.keepScreenAwake, onCheckedChange = onSetKeepScreenAwake)
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text(
              text = "Homedroid v1.0 • Android 5.1+ (API 22+)",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Running on ${uiState.vitals.deviceModel} (Android ${uiState.vitals.androidVersion}, API ${uiState.vitals.apiLevel})",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Done") }
    },
  )
}
