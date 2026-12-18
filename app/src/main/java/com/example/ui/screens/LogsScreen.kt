package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LogLevel
import com.example.ui.HomeDroidUiState
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning

@Composable
fun LogsScreen(
  uiState: HomeDroidUiState,
  onSetFilter: (LogLevel?) -> Unit,
  onClearLogs: () -> Unit,
  onShowToast: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboard = LocalClipboardManager.current
  val filtered = remember(uiState.logs, uiState.logFilter) {
    if (uiState.logFilter == null) uiState.logs
    else uiState.logs.filter { it.level == uiState.logFilter }
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp)
        .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
      SectionHeader(
        title = "Server Logs",
        subtitle = "${filtered.size} entries • stored locally in memory",
        action = {
          Row {
            IconButton(
              onClick = {
                val dump = filtered.joinToString("\n") { "[${it.timestamp}] [${it.level.label}] ${it.message}" }
                clipboard.setText(AnnotatedString(dump))
                onShowToast("Copied ${filtered.size} log lines")
              },
              modifier = Modifier.testTag("copy_logs_button"),
            ) {
              Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.cd_copy_logs))
            }
            IconButton(
              onClick = onClearLogs,
              modifier = Modifier.testTag("clear_logs_button"),
            ) {
              Icon(Icons.Filled.DeleteSweep, contentDescription = stringResource(R.string.cd_clear_logs))
            }
          }
        },
      )

      Spacer(Modifier.height(8.dp))

      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = uiState.logFilter == null,
          onClick = { onSetFilter(null) },
          label = { Text("All") },
        )
        LogLevel.entries.forEach { lvl ->
          FilterChip(
            selected = uiState.logFilter == lvl,
            onClick = { onSetFilter(lvl) },
            label = { Text(lvl.label) },
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
      ) {
        if (filtered.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
              text = "No matching logs yet",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(filtered, key = { it.id }) { entry ->
              val tagColor = when (entry.level) {
                LogLevel.HTTP -> StatusOnline
                LogLevel.SYSTEM -> StatusInfo
                LogLevel.WARN -> StatusWarning
                LogLevel.ERROR -> StatusError
              }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    RoundedCornerShape(8.dp),
                  )
                  .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Text(
                  text = entry.level.label,
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = tagColor,
                  modifier = Modifier.width(38.dp),
                )
                Text(
                  text = entry.timestamp,
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.width(62.dp),
                )
                Text(
                  text = entry.message,
                  style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                  ),
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }

      Spacer(Modifier.height(10.dp))
    }
  }
}
