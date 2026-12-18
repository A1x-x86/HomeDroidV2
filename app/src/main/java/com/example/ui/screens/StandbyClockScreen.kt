package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.HomeDroidUiState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusOnline
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StandbyClockScreen(
  uiState: HomeDroidUiState,
  onExit: () -> Unit,
) {
  BackHandler { onExit() }

  val view = LocalView.current
  DisposableEffect(view) {
    val prev = view.keepScreenOn
    view.keepScreenOn = true
    onDispose { view.keepScreenOn = prev }
  }

  var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(Unit) {
    while (true) {
      nowMs = System.currentTimeMillis()
      delay(1000L)
    }
  }

  val hhmm = remember(nowMs / 1000L) {
    SimpleDateFormat("HH:mm", Locale.US).format(Date(nowMs))
  }
  val sec = remember(nowMs / 1000L) {
    SimpleDateFormat("ss", Locale.US).format(Date(nowMs))
  }
  val dateStr = remember(nowMs / 60_000L) {
    SimpleDateFormat("EEEE, MMM d", Locale.US).format(Date(nowMs))
  }

  // Subtle pixel shift every minute for OLED burn-in protection
  val minuteSlot = ((nowMs / 60_000L) % 6L).toInt()
  val offsetX = when (minuteSlot) { 0 -> (-6).dp; 1 -> 0.dp; 2 -> 6.dp; 3 -> 4.dp; 4 -> (-4).dp; else -> 0.dp }
  val offsetY = when (minuteSlot) { 0 -> (-5).dp; 1 -> 6.dp; 2 -> (-3).dp; 3 -> 5.dp; 4 -> 2.dp; else -> (-6).dp }

  val port = if (uiState.server.isRunning) uiState.server.port else uiState.configuredPort

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onExit,
      )
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.offset(x = offsetX, y = offsetY),
    ) {
      Row(verticalAlignment = Alignment.Bottom) {
        Text(
          text = hhmm,
          fontFamily = MonoFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 86.sp,
          letterSpacing = (-3).sp,
          color = Color(0xFFE3F5EE),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = sec,
          fontFamily = MonoFontFamily,
          fontSize = 30.sp,
          color = StatusOnline.copy(alpha = 0.85f),
          modifier = Modifier.padding(bottom = 14.dp),
        )
      }

      Spacer(Modifier.height(6.dp))
      Text(
        text = dateStr.uppercase(Locale.US),
        fontFamily = MonoFontFamily,
        fontSize = 14.sp,
        letterSpacing = 2.sp,
        color = Color(0xFF7B948B),
      )

      Spacer(Modifier.height(34.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(if (uiState.server.isRunning) StatusOnline else Color(0xFF475751)),
        )
        Text(
          text = if (uiState.server.isRunning) {
            "http://${uiState.vitals.ipAddress}:$port"
          } else {
            "Server stopped"
          },
          fontFamily = MonoFontFamily,
          fontSize = 13.sp,
          color = if (uiState.server.isRunning) StatusOnline else Color(0xFF667871),
        )
        Text(
          text = "•  ${uiState.vitals.batteryPercent}%",
          fontFamily = MonoFontFamily,
          fontSize = 13.sp,
          color = Color(0xFF7B948B),
        )
      }
    }

    Text(
      text = "OLED Standby • Tap anywhere to exit",
      fontSize = 11.sp,
      color = Color(0xFF3E4E48),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 20.dp),
    )
  }
}
