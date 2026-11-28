package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.MainViewModel
import com.example.ui.screens.AndroidLauncherScreen
import com.example.ui.screens.BootSelectorScreen
import com.example.ui.screens.DexDesktopScreen
import com.example.ui.screens.LinuxTab
import com.example.ui.screens.LinuxWorkspaceScreen
import com.example.ui.theme.DualBootTheme
import com.example.vnc.VncConnectionState

object Routes {
  const val BOOT_SELECTOR = "boot_selector"
  const val ANDROID_LAUNCHER = "android_launcher"
  const val DEX_DESKTOP = "dex_desktop"
  const val LINUX_WORKSPACE_VNC = "linux_workspace_vnc"
  const val LINUX_WORKSPACE_INSTALLER = "linux_workspace_installer"
  const val LINUX_WORKSPACE_ARCH = "linux_workspace_arch"
}

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      DualBootTheme {
        DualBootRootApp(viewModel = viewModel)
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshTelemetryOnly()
    viewModel.scanLocalVncPorts()
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    viewModel.refreshAll()
  }
}

@Composable
private fun DualBootRootApp(viewModel: MainViewModel) {
  val navController = rememberNavController()
  val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
  val preferences by viewModel.preferences.collectAsStateWithLifecycle()
  val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
  val appsLoading by viewModel.appsLoading.collectAsStateWithLifecycle()
  val activeVncPorts by viewModel.activeLocalVncPorts.collectAsStateWithLifecycle()
  val vncConnectionState by viewModel.vncConnectionState.collectAsStateWithLifecycle()
  val vncFrameState by viewModel.vncFrameState.collectAsStateWithLifecycle()
  val installOptions by viewModel.installOptions.collectAsStateWithLifecycle()
  val watchingForVnc by viewModel.watchingForVnc.collectAsStateWithLifecycle()
  val detectedLinuxApps by viewModel.detectedLinuxApps.collectAsStateWithLifecycle()
  val shellOutput by viewModel.shellOutput.collectAsStateWithLifecycle()
  val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(statusBanner) {
    val msg = statusBanner
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearBanner()
    }
  }

  val startDest =
    if (preferences.askOnBoot) Routes.BOOT_SELECTOR else Routes.ANDROID_LAUNCHER

  Box(modifier = Modifier.fillMaxSize()) {
    NavHost(navController = navController, startDestination = startDest) {
      composable(Routes.BOOT_SELECTOR) {
        BootSelectorScreen(
          telemetry = telemetry,
          preferences = preferences,
          installedAppsCount = installedApps.size,
          activeVncPorts = activeVncPorts,
          onBootAndroidLauncher = {
            navController.navigate(Routes.ANDROID_LAUNCHER) {
              launchSingleTop = true
            }
          },
          onBootDexDesktop = {
            navController.navigate(Routes.DEX_DESKTOP) {
              launchSingleTop = true
            }
          },
          onBootLinuxVnc = {
            navController.navigate(Routes.LINUX_WORKSPACE_VNC) {
              launchSingleTop = true
            }
          },
          onOpenArchitecture = {
            navController.navigate(Routes.LINUX_WORKSPACE_ARCH) {
              launchSingleTop = true
            }
          },
          onOpenDefaultHomeSettings = { viewModel.openDefaultHomeSettings() },
          onToggleAskOnBoot = { viewModel.setAskOnBoot(it) },
          onToggleLowRamMode = { viewModel.setLowRamSmoothMode(it) },
        )
      }

      composable(Routes.ANDROID_LAUNCHER) {
        AndroidLauncherScreen(
          telemetry = telemetry,
          installedApps = installedApps,
          pinnedPackages = preferences.pinnedPackages,
          appsLoading = appsLoading,
          detectedLinuxApps = detectedLinuxApps,
          activeVncPorts = activeVncPorts,
          isVncConnected = vncConnectionState is VncConnectionState.Connected,
          onPickDefaultDock = viewModel::pickDefaultDockApps,
          onFilterApps = viewModel::filterApps,
          onLaunchApp = { pkg, activity -> viewModel.launchApp(pkg, activity) },
          onTogglePinApp = { pkg -> viewModel.togglePinApp(pkg) },
          onOpenAppInfo = { pkg -> viewModel.openAppDetails(pkg) },
          onOpenSystemSettings = { action -> viewModel.openSystemSettings(action) },
          onRefreshApps = { viewModel.refreshAll() },
          onRescanLinuxApps = { viewModel.scanLocalVncPorts() },
          onQuickLaunchLinuxApp = { linuxApp ->
            viewModel.quickLaunchLinuxAppFromAndroid(
              app = linuxApp,
              onOpenVncViewer = {
                navController.navigate(Routes.LINUX_WORKSPACE_VNC) {
                  launchSingleTop = true
                }
              },
              onOpenLinuxInstaller = {
                navController.navigate(Routes.LINUX_WORKSPACE_INSTALLER) {
                  launchSingleTop = true
                }
              },
            )
          },
          onSwitchToDex = {
            navController.navigate(Routes.DEX_DESKTOP) {
              launchSingleTop = true
            }
          },
          onSwitchToDualBoot = {
            navController.navigate(Routes.BOOT_SELECTOR) {
              popUpTo(Routes.BOOT_SELECTOR) { inclusive = true }
              launchSingleTop = true
            }
          },
          onSwitchToLinuxVnc = {
            navController.navigate(Routes.LINUX_WORKSPACE_VNC) {
              launchSingleTop = true
            }
          },
        )
      }

      composable(Routes.DEX_DESKTOP) {
        DexDesktopScreen(
          telemetry = telemetry,
          installedApps = installedApps,
          detectedLinuxApps = detectedLinuxApps,
          shellOutput = shellOutput,
          onRunShellCommand = { cmd -> viewModel.runShellCommand(cmd) },
          onLaunchAndroidAppFreeform = { pkg, act, bounds ->
            viewModel.launchAppInFreeformBounds(pkg, act, bounds)
          },
          onQuickLaunchLinuxApp = { linuxApp ->
            viewModel.quickLaunchLinuxAppFromAndroid(
              app = linuxApp,
              onOpenVncViewer = {
                navController.navigate(Routes.LINUX_WORKSPACE_VNC) {
                  launchSingleTop = true
                }
              },
              onOpenLinuxInstaller = {
                navController.navigate(Routes.LINUX_WORKSPACE_INSTALLER) {
                  launchSingleTop = true
                }
              },
            )
          },
          onOpenSystemSettings = { action -> viewModel.openSystemSettings(action) },
          onOpenVncWorkspace = {
            navController.navigate(Routes.LINUX_WORKSPACE_VNC) {
              launchSingleTop = true
            }
          },
          onExitToLauncher = {
            navController.navigate(Routes.ANDROID_LAUNCHER) {
              launchSingleTop = true
            }
          },
          onOpenBootMenu = {
            navController.navigate(Routes.BOOT_SELECTOR) {
              popUpTo(Routes.BOOT_SELECTOR) { inclusive = true }
              launchSingleTop = true
            }
          },
        )
      }

      composable(Routes.LINUX_WORKSPACE_VNC) {
        LinuxWorkspaceScreen(
          initialTab = LinuxTab.VNC_VIEWER,
          telemetry = telemetry,
          preferences = preferences,
          installOptions = installOptions,
          watchingForVnc = watchingForVnc,
          activeVncPorts = activeVncPorts,
          vncConnectionState = vncConnectionState,
          vncFrameState = vncFrameState,
          vncClient = viewModel.vncClient,
          shellOutput = shellOutput,
          onScanPorts = { viewModel.scanLocalVncPorts() },
          onSelectProfile = { viewModel.selectVncProfile(it) },
          onSaveProfile = { viewModel.saveVncProfile(it) },
          onDeleteProfile = { viewModel.deleteVncProfile(it) },
          onConnectVnc = { viewModel.connectVnc(it) },
          onDisconnectVnc = { viewModel.disconnectVnc() },
          onUpdateInstallOptions = { viewModel.updateInstallOptions(it) },
          onStartLinuxInstall = { viewModel.startLinuxInstallInTermux() },
          onToggleWatchForVnc = {
            if (watchingForVnc) viewModel.stopWatchingForVnc() else viewModel.startWatchingForVncAndAutoConnect()
          },
          onLaunchLinuxAppInVnc = { cmd -> viewModel.launchLinuxAppInVnc(cmd) },
          onCopyText = { label, text -> viewModel.copyToClipboard(label, text) },
          onOpenTermux = { viewModel.openTermuxOrInstallPage() },
          onOpenSafeBrowser = { url -> viewModel.openSafeBrowserUrl(url) },
          onRunShellCommand = { cmd -> viewModel.runShellCommand(cmd) },
          onBackToBootSelector = {
            navController.navigate(Routes.BOOT_SELECTOR) {
              popUpTo(Routes.BOOT_SELECTOR) { inclusive = true }
              launchSingleTop = true
            }
          },
        )
      }

      composable(Routes.LINUX_WORKSPACE_INSTALLER) {
        LinuxWorkspaceScreen(
          initialTab = LinuxTab.DISTRO_INSTALLER,
          telemetry = telemetry,
          preferences = preferences,
          installOptions = installOptions,
          watchingForVnc = watchingForVnc,
          activeVncPorts = activeVncPorts,
          vncConnectionState = vncConnectionState,
          vncFrameState = vncFrameState,
          vncClient = viewModel.vncClient,
          shellOutput = shellOutput,
          onScanPorts = { viewModel.scanLocalVncPorts() },
          onSelectProfile = { viewModel.selectVncProfile(it) },
          onSaveProfile = { viewModel.saveVncProfile(it) },
          onDeleteProfile = { viewModel.deleteVncProfile(it) },
          onConnectVnc = { viewModel.connectVnc(it) },
          onDisconnectVnc = { viewModel.disconnectVnc() },
          onUpdateInstallOptions = { viewModel.updateInstallOptions(it) },
          onStartLinuxInstall = { viewModel.startLinuxInstallInTermux() },
          onToggleWatchForVnc = {
            if (watchingForVnc) viewModel.stopWatchingForVnc() else viewModel.startWatchingForVncAndAutoConnect()
          },
          onLaunchLinuxAppInVnc = { cmd -> viewModel.launchLinuxAppInVnc(cmd) },
          onCopyText = { label, text -> viewModel.copyToClipboard(label, text) },
          onOpenTermux = { viewModel.openTermuxOrInstallPage() },
          onOpenSafeBrowser = { url -> viewModel.openSafeBrowserUrl(url) },
          onRunShellCommand = { cmd -> viewModel.runShellCommand(cmd) },
          onBackToBootSelector = {
            navController.navigate(Routes.BOOT_SELECTOR) {
              popUpTo(Routes.BOOT_SELECTOR) { inclusive = true }
              launchSingleTop = true
            }
          },
        )
      }

      composable(Routes.LINUX_WORKSPACE_ARCH) {
        LinuxWorkspaceScreen(
          initialTab = LinuxTab.BOOTLOADER_ARCH,
          telemetry = telemetry,
          preferences = preferences,
          installOptions = installOptions,
          watchingForVnc = watchingForVnc,
          activeVncPorts = activeVncPorts,
          vncConnectionState = vncConnectionState,
          vncFrameState = vncFrameState,
          vncClient = viewModel.vncClient,
          shellOutput = shellOutput,
          onScanPorts = { viewModel.scanLocalVncPorts() },
          onSelectProfile = { viewModel.selectVncProfile(it) },
          onSaveProfile = { viewModel.saveVncProfile(it) },
          onDeleteProfile = { viewModel.deleteVncProfile(it) },
          onConnectVnc = { viewModel.connectVnc(it) },
          onDisconnectVnc = { viewModel.disconnectVnc() },
          onUpdateInstallOptions = { viewModel.updateInstallOptions(it) },
          onStartLinuxInstall = { viewModel.startLinuxInstallInTermux() },
          onToggleWatchForVnc = {
            if (watchingForVnc) viewModel.stopWatchingForVnc() else viewModel.startWatchingForVncAndAutoConnect()
          },
          onLaunchLinuxAppInVnc = { cmd -> viewModel.launchLinuxAppInVnc(cmd) },
          onCopyText = { label, text -> viewModel.copyToClipboard(label, text) },
          onOpenTermux = { viewModel.openTermuxOrInstallPage() },
          onOpenSafeBrowser = { url -> viewModel.openSafeBrowserUrl(url) },
          onRunShellCommand = { cmd -> viewModel.runShellCommand(cmd) },
          onBackToBootSelector = {
            navController.navigate(Routes.BOOT_SELECTOR) {
              popUpTo(Routes.BOOT_SELECTOR) { inclusive = true }
              launchSingleTop = true
            }
          },
        )
      }
    }

    SnackbarHost(
      hostState = snackbarHostState,
      modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
    )
  }
}
