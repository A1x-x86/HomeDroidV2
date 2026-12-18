package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppTab
import com.example.ui.HomeDroidViewModel
import com.example.ui.components.StatusPulseDot
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.LogsScreen
import com.example.ui.screens.MacroPadScreen
import com.example.ui.screens.ModulesScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.StandbyClockScreen
import com.example.ui.theme.HomedroidTheme

class MainActivity : ComponentActivity() {
  private val viewModel: HomeDroidViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      HomedroidTheme(serverTheme = uiState.theme) {
        HomeDroidApp(viewModel = viewModel)
      }
    }
  }
}

private data class TabNavItem(
  val tab: AppTab,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val navItems = listOf(
  TabNavItem(AppTab.DASHBOARD, "Server", Icons.Filled.Dns, Icons.Outlined.Dns),
  TabNavItem(AppTab.MODULES, "Modules", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
  TabNavItem(AppTab.FILES, "Files", Icons.Filled.Folder, Icons.Outlined.Folder),
  TabNavItem(AppTab.MACROPAD, "Deck", Icons.Filled.Gamepad, Icons.Outlined.Gamepad),
  TabNavItem(AppTab.LOGS, "Logs", Icons.Filled.Terminal, Icons.Outlined.Terminal),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDroidApp(viewModel: HomeDroidViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val view = LocalView.current
  val snackbarHostState = remember { SnackbarHostState() }

  // Graceful Android 13+ notification permission request (not needed on Android 5.1)
  val notifLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { _ ->
    viewModel.toggleServer()
  }

  val onToggleServerClick = {
    val isStartingNow = !uiState.server.isRunning && !uiState.server.isStarting
    if (isStartingNow && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      } else {
        viewModel.toggleServer()
      }
    } else {
      viewModel.toggleServer()
    }
  }

  DisposableEffect(view, uiState.keepScreenAwake) {
    val prev = view.keepScreenOn
    if (uiState.keepScreenAwake) {
      view.keepScreenOn = true
    }
    onDispose {
      view.keepScreenOn = prev
    }
  }

  LaunchedEffect(uiState.toastMessage) {
    uiState.toastMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearToast()
    }
  }

  if (uiState.showStandbyClock) {
    StandbyClockScreen(
      uiState = uiState,
      onExit = { viewModel.setShowStandbyClock(false) },
    )
    return
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        TopAppBar(
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
          ),
          title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Image(
                painter = painterResource(id = R.drawable.ic_homedroid_fg_1797617612261),
                contentDescription = "Homedroid logo",
                modifier = Modifier
                  .size(30.dp)
                  .clip(RoundedCornerShape(8.dp)),
              )
              Spacer(Modifier.width(10.dp))
              Column {
                Text(
                  text = stringResource(R.string.app_name),
                  style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
              }
              Spacer(Modifier.width(8.dp))
              StatusPulseDot(isOnline = uiState.server.isRunning)
            }
          },
          actions = {
            IconButton(
              onClick = { viewModel.setShowStandbyClock(true) },
              modifier = Modifier.testTag("topbar_clock_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.NightlightRound,
                contentDescription = stringResource(R.string.cd_open_clock),
              )
            }
            IconButton(
              onClick = { viewModel.setShowSettings(true) },
              modifier = Modifier.testTag("topbar_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = stringResource(R.string.cd_open_settings),
              )
            }
          },
        )
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
          ) {
            navItems.forEach { item ->
              val selected = uiState.activeTab == item.tab
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectTab(item.tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                  )
                },
                label = { Text(item.label, maxLines = 1) },
                modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
            Spacer(Modifier.weight(1f))
            navItems.forEach { item ->
              val selected = uiState.activeTab == item.tab
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(item.tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                  )
                },
                label = { Text(item.label, maxLines = 1) },
                modifier = Modifier.testTag("rail_${item.tab.name.lowercase()}"),
              )
            }
            Spacer(Modifier.weight(1f))
          }
        }

        Crossfade(
          targetState = uiState.activeTab,
          label = "tabCrossfade",
          modifier = Modifier.weight(1f),
        ) { tab ->
          when (tab) {
            AppTab.DASHBOARD -> DashboardScreen(
              uiState = uiState,
              onToggleServer = onToggleServerClick,
              onOpenStandbyClock = { viewModel.setShowStandbyClock(true) },
              onOpenFilesTab = { root ->
                viewModel.selectFileRoot(root)
                viewModel.selectTab(AppTab.FILES)
              },
              onUpdateClipboard = viewModel::updateClipboard,
              onAddBookmark = viewModel::addBookmark,
              onDeleteBookmark = viewModel::deleteBookmark,
              onPingBookmarks = viewModel::pingBookmarks,
              onNavigateTab = viewModel::selectTab,
              onShowToast = viewModel::showToast,
            )

            AppTab.MODULES -> ModulesScreen(
              uiState = uiState,
              companionModules = viewModel.desktopCompanionModules,
              onToggleModule = viewModel::toggleModule,
              onShowToast = viewModel::showToast,
            )

            AppTab.FILES -> FilesScreen(
              uiState = uiState,
              onSelectRoot = viewModel::selectFileRoot,
              onOpenDir = viewModel::openDirectory,
              onGoUp = viewModel::goUpDirectory,
              onImportUri = viewModel::importUri,
              onCreateFolder = viewModel::createFolder,
              onCreateTextFile = viewModel::createTextFile,
              onDeleteItem = viewModel::deleteFile,
              onOpenEditor = viewModel::openEditor,
              onSaveEditor = viewModel::saveEditorContent,
              onCloseEditor = viewModel::closeEditor,
              resolveActualFile = viewModel::resolveActualFile,
              onShowToast = viewModel::showToast,
            )

            AppTab.MACROPAD -> MacroPadScreen(
              uiState = uiState,
              onTriggerMacro = viewModel::triggerMacro,
              onUpdateCompanionUrl = viewModel::updateCompanionUrl,
              onAddMacro = viewModel::addMacroButton,
              onDeleteMacro = viewModel::deleteMacroButton,
              onShowToast = viewModel::showToast,
            )

            AppTab.LOGS -> LogsScreen(
              uiState = uiState,
              onSetFilter = viewModel::setLogFilter,
              onClearLogs = viewModel::clearLogs,
              onShowToast = viewModel::showToast,
            )
          }
        }
      }
    }
  }

  if (uiState.showSettings) {
    SettingsDialog(
      uiState = uiState,
      onSelectTheme = viewModel::setTheme,
      onUpdatePort = viewModel::updatePort,
      onSetWakeLock = viewModel::setUseWakeLock,
      onSetKeepScreenAwake = viewModel::setKeepScreenAwake,
      onDismiss = { viewModel.setShowSettings(false) },
    )
  }
}
