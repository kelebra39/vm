package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.obd.ConnectionStatus
import com.example.ui.screens.ConnectionScreen
import com.example.ui.screens.ConsoleScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DtcScreen
import com.example.ui.theme.LocalDiagColors
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

private data class NavItem(
  val tab: AppTab,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val navItems =
  listOf(
    NavItem(
      tab = AppTab.DASHBOARD,
      label = "Приборы",
      selectedIcon = Icons.Rounded.Speed,
      unselectedIcon = Icons.Outlined.Speed,
      testTag = "nav_dashboard",
    ),
    NavItem(
      tab = AppTab.DTC,
      label = "Ошибки",
      selectedIcon = Icons.Rounded.ReportProblem,
      unselectedIcon = Icons.Outlined.ReportProblem,
      testTag = "nav_dtc",
    ),
    NavItem(
      tab = AppTab.CONNECTION,
      label = "ELM327",
      selectedIcon = Icons.Rounded.Bluetooth,
      unselectedIcon = Icons.Outlined.Bluetooth,
      testTag = "nav_connection",
    ),
    NavItem(
      tab = AppTab.CONSOLE,
      label = "Терминал",
      selectedIcon = Icons.Rounded.Terminal,
      unselectedIcon = Icons.Outlined.Terminal,
      testTag = "nav_console",
    ),
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: DiagnosticViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  // Return to main Dashboard when pressing Back on secondary tabs
  BackHandler(enabled = state.currentTab != AppTab.DASHBOARD) {
    viewModel.selectTab(AppTab.DASHBOARD)
  }

  LaunchedEffect(state.bannerNotice) {
    val msg = state.bannerNotice ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.dismissBannerNotice()
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 700.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        TopAppBar(
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface,
              titleContentColor = MaterialTheme.colorScheme.onSurface,
            ),
          title = {
            Column {
              Text(
                text = "VM Диагност",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
              )
              Text(
                text = "Dodge Caravan '98 • 2.5 TD",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          },
          actions = {
            ConnectionHeaderBadge(
              status = state.connectionStatus,
              voltage = state.telemetry.batteryVoltage,
              onClick = { viewModel.selectTab(AppTab.CONNECTION) },
            )
            Spacer(modifier = Modifier.width(8.dp))
          },
        )
      },
      bottomBar = {
        if (!useNavigationRail) {
          NavigationBar {
            navItems.forEach { item ->
              val selected = state.currentTab == item.tab
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectTab(item.tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                  )
                },
                label = { Text(item.label) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      ) {
        if (useNavigationRail) {
          NavigationRail(modifier = Modifier.fillMaxHeight()) {
            Spacer(modifier = Modifier.weight(0.2f))
            navItems.forEach { item ->
              val selected = state.currentTab == item.tab
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(item.tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                  )
                },
                label = { Text(item.label) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
            Spacer(modifier = Modifier.weight(1f))
          }
        }

        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.TopCenter,
        ) {
          val contentModifier = Modifier.widthIn(max = 880.dp).fillMaxSize()
          when (state.currentTab) {
            AppTab.DASHBOARD ->
              DashboardScreen(
                state = state,
                onTogglePolling = viewModel::togglePolling,
                onNavigateToConnection = { viewModel.selectTab(AppTab.CONNECTION) },
                onNavigateToDtc = { viewModel.selectTab(AppTab.DTC) },
                modifier = contentModifier,
              )
            AppTab.DTC ->
              DtcScreen(
                state = state,
                onScanDtc = viewModel::scanDtcCodes,
                onClearDtc = viewModel::clearDtcCodes,
                onSearchQueryChange = viewModel::updateDtcSearch,
                modifier = contentModifier,
              )
            AppTab.CONNECTION ->
              ConnectionScreen(
                state = state,
                onPermissionsUpdated = viewModel::refreshBluetoothState,
                onRefreshDevices = viewModel::refreshBluetoothState,
                onStartDiscovery = viewModel::startDeviceDiscovery,
                onConnectDevice = viewModel::connectToDevice,
                onDisconnect = viewModel::disconnect,
                onSelectProtocol = viewModel::setPreferredProtocol,
                onSelectBoostUnit = viewModel::setBoostUnit,
                onSelectPollingInterval = viewModel::setPollingInterval,
                onToggleSlowTiming = viewModel::setSlowKLineTiming,
                onSelectPollingProfile = viewModel::setPollingProfile,
                modifier = contentModifier,
              )
            AppTab.CONSOLE ->
              ConsoleScreen(
                state = state,
                onSendCommand = viewModel::sendManualCommand,
                onClearConsole = viewModel::clearConsole,
                onToggleLogPolling = viewModel::toggleLogPollingToConsole,
                modifier = contentModifier,
              )
          }
        }
      }
    }
  }
}

@Composable
private fun ConnectionHeaderBadge(
  status: ConnectionStatus,
  voltage: Float?,
  onClick: () -> Unit,
) {
  val diagColors = LocalDiagColors.current
  val (dotColor, label) =
    when (status) {
      ConnectionStatus.Disconnected ->
        MaterialTheme.colorScheme.onSurfaceVariant to "Нет связи"
      is ConnectionStatus.Connecting,
      is ConnectionStatus.Initializing ->
        MaterialTheme.colorScheme.primary to "Иниц…"
      is ConnectionStatus.Connected ->
        if (status.ecuResponding) {
          diagColors.ok to (voltage?.let { String.format(Locale.US, "%.1fВ", it) } ?: "ЭБУ ОК")
        } else {
          diagColors.warning to "Без ЭБУ"
        }
      is ConnectionStatus.Error -> diagColors.fault to "Ошибка"
    }

  Surface(
    onClick = onClick,
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(50),
    modifier = Modifier.testTag("header_connection_badge"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
      Text(
        text = label,
        fontFamily = MonoFontFamily,
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
